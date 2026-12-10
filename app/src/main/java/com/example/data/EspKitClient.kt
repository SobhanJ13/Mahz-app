package com.example.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.SystemClock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.ConnectionPool
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import javax.net.SocketFactory

data class EspPingResult(
    val online: Boolean,
    val wifiConnected: Boolean,
    val latencyMs: Long?,
    val endpoint: String
)

class EspKitClient(context: Context) {
    private val appContext = context.applicationContext
    private val connectivityManager =
        appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager

    // ESP-07 / ESP8266WebServer is single-threaded; serialize all requests to prevent socket collisions.
    private val requestMutex = Mutex()

    @Volatile
    var lastRequestAtMs: Long = 0L
        private set

    private val defaultClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(1500, TimeUnit.MILLISECONDS)
        .readTimeout(1500, TimeUnit.MILLISECONDS)
        .writeTimeout(1500, TimeUnit.MILLISECONDS)
        .connectionPool(ConnectionPool(0, 1, TimeUnit.MILLISECONDS))
        .retryOnConnectionFailure(true)
        .build()

    @Volatile
    private var cachedWifiNetwork: Network? = null

    @Volatile
    private var wifiBoundClient: OkHttpClient? = null

    fun isWifiConnected(): Boolean = findWifiNetwork() != null

    private fun findWifiNetwork(): Network? {
        val cm = connectivityManager ?: return null
        @Suppress("DEPRECATION")
        return cm.allNetworks.firstOrNull { network ->
            val caps = cm.getNetworkCapabilities(network)
            caps != null &&
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) &&
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)
        }
    }

    private fun wifiClientOrNull(): OkHttpClient? {
        val wifiNet = findWifiNetwork() ?: return null
        if (wifiNet == cachedWifiNetwork && wifiBoundClient != null) {
            return wifiBoundClient
        }
        val factory: SocketFactory = wifiNet.socketFactory
        val built = defaultClient.newBuilder()
            .socketFactory(factory)
            .build()
        cachedWifiNetwork = wifiNet
        wifiBoundClient = built
        return built
    }

    private fun parseHostPort(ip: String): Pair<String, Int> {
        val clean = ip.trim().removePrefix("http://").removePrefix("https://").substringBefore('/')
        val host = clean.substringBefore(':').ifBlank { "192.168.4.1" }
        val port = clean.substringAfter(':', "").toIntOrNull()?.coerceIn(1, 65535) ?: 80
        return host to port
    }

    /**
     * Ultra-low-latency TCP HTTP GET for real-time /set and /stop commands.
     * Uses TCP_NODELAY (disabling Nagle buffering) and returns as soon as the
     * HTTP status line arrives without waiting for slow ESP8266 TCP FIN teardown.
     */
    private fun executeFastGet(ip: String, path: String, bindWifi: Boolean): Boolean {
        val (host, port) = parseHostPort(ip)
        val cleanPath = if (path.startsWith("/")) path else "/$path"
        val payload = "GET $cleanPath HTTP/1.1\r\nHost: $host\r\nConnection: close\r\n\r\n"
            .toByteArray(Charsets.US_ASCII)

        fun trySocket(socketFactory: SocketFactory?): Boolean {
            val socket = socketFactory?.createSocket() ?: Socket()
            return socket.use { s ->
                s.tcpNoDelay = true
                s.soTimeout = 450
                s.connect(InetSocketAddress(host, port), 650)
                val out = s.getOutputStream()
                out.write(payload)
                out.flush()
                val reader = BufferedReader(InputStreamReader(s.getInputStream(), Charsets.US_ASCII))
                val statusLine = reader.readLine() ?: return false
                // Accept 2xx/3xx status codes
                statusLine.contains(" 2") || statusLine.contains(" 3")
            }
        }

        if (bindWifi) {
            val wifiNet = findWifiNetwork()
            if (wifiNet != null) {
                val wifiAttempt = runCatching { trySocket(wifiNet.socketFactory) }
                if (wifiAttempt.isSuccess) {
                    return wifiAttempt.getOrDefault(false)
                }
                cachedWifiNetwork = null
                wifiBoundClient = null
            }
        }

        return runCatching { trySocket(null) }.getOrDefault(false)
    }

    private fun executeOkHttpGet(url: String, bindWifi: Boolean): Int? {
        val request = Request.Builder()
            .url(url)
            .header("Connection", "close")
            .get()
            .build()

        if (bindWifi) {
            val wifiClient = wifiClientOrNull()
            if (wifiClient != null) {
                val wifiResult = runCatching {
                    wifiClient.newCall(request).execute().use { resp ->
                        resp.body?.close()
                        resp.code
                    }
                }
                if (wifiResult.isSuccess) {
                    return wifiResult.getOrNull()
                }
                cachedWifiNetwork = null
                wifiBoundClient = null
            }
        }

        return runCatching {
            defaultClient.newCall(request).execute().use { resp ->
                resp.body?.close()
                resp.code
            }
        }.getOrNull()
    }

    private fun buildUrl(ip: String, path: String): String {
        val cleanIp = ip.trim().removePrefix("http://").removePrefix("https://").trimEnd('/')
        val cleanPath = if (path.startsWith("/")) path else "/$path"
        return "http://$cleanIp$cleanPath"
    }

    suspend fun ping(ip: String, bindWifi: Boolean): EspPingResult = withContext(Dispatchers.IO) {
        requestMutex.withLock {
            val wifiConnected = isWifiConnected()
            val url = buildUrl(ip, "/ping")
            val start = System.currentTimeMillis()
            val code = executeOkHttpGet(url, bindWifi)
            val ok = code != null && code in 200..499
            val latency = if (ok) (System.currentTimeMillis() - start).coerceAtLeast(1) else null
            EspPingResult(
                online = ok,
                wifiConnected = wifiConnected,
                latencyMs = latency,
                endpoint = url
            )
        }
    }

    suspend fun sendFastPath(ip: String, path: String, bindWifi: Boolean, demoMode: Boolean): Boolean {
        if (demoMode) return true
        return withContext(Dispatchers.IO) {
            requestMutex.withLock {
                lastRequestAtMs = SystemClock.elapsedRealtime()
                executeFastGet(ip, path, bindWifi)
            }
        }
    }

    suspend fun sendPath(ip: String, path: String, bindWifi: Boolean, demoMode: Boolean): Boolean {
        if (demoMode) return true
        return withContext(Dispatchers.IO) {
            requestMutex.withLock {
                lastRequestAtMs = SystemClock.elapsedRealtime()
                val code = executeOkHttpGet(buildUrl(ip, path), bindWifi)
                code != null && code in 200..299
            }
        }
    }

    suspend fun setChannel(
        ip: String,
        channel: Int,
        on: Boolean,
        bindWifi: Boolean,
        demoMode: Boolean
    ): Boolean {
        val v = if (on) 1 else 0
        return sendFastPath(ip, "/set?c=$channel&v=$v", bindWifi, demoMode)
    }

    suspend fun sendEffectCsv(
        ip: String,
        csv: String,
        bindWifi: Boolean,
        demoMode: Boolean
    ): Boolean {
        val encoded = withContext(Dispatchers.IO) {
            URLEncoder.encode(csv, "UTF-8").replace("+", "%20")
        }
        return sendPath(ip, "/fx?d=$encoded", bindWifi, demoMode)
    }

    suspend fun stop(ip: String, bindWifi: Boolean, demoMode: Boolean): Boolean {
        return sendFastPath(ip, "/stop", bindWifi, demoMode)
    }
}
