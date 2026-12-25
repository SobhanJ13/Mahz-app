package com.example.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.SystemClock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URLEncoder
import javax.net.SocketFactory

data class EspPingResult(
    val online: Boolean,
    val wifiConnected: Boolean,
    val latencyMs: Long?,
    val endpoint: String
)

data class EspCommandResult(
    val ok: Boolean,
    val estimatedDeviceStartMs: Long
)

data class EspWifiConfigResult(
    val ok: Boolean,
    val statusCode: Int?
)

private data class FastGetResponse(
    val statusCode: Int,
    val estimatedDeviceExecMs: Long
)

class EspKitClient(context: Context) {
    private val appContext = context.applicationContext
    private val connectivityManager =
        appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager

    // ESP-07 / ESP8266WebServer is single-threaded; serialize active commands cleanly.
    private val requestMutex = Mutex()

    @Volatile
    var lastRequestAtMs: Long = 0L
        private set

    @Volatile
    private var cachedWifiNetwork: Network? = null

    fun isWifiConnected(): Boolean = findWifiNetwork() != null

    private fun findWifiNetwork(): Network? {
        val cached = cachedWifiNetwork
        val cm = connectivityManager ?: return null
        if (cached != null) {
            val caps = cm.getNetworkCapabilities(cached)
            if (caps != null &&
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) &&
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)
            ) {
                return cached
            }
            cachedWifiNetwork = null
        }

        @Suppress("DEPRECATION")
        val found = cm.allNetworks.firstOrNull { network ->
            val caps = cm.getNetworkCapabilities(network)
            caps != null &&
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) &&
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)
        }
        cachedWifiNetwork = found
        return found
    }

    private fun parseHostPort(ip: String): Pair<String, Int> {
        val clean = ip.trim().removePrefix("http://").removePrefix("https://").substringBefore('/')
        val host = clean.substringBefore(':').ifBlank { "192.168.4.1" }
        val port = clean.substringAfter(':', "").toIntOrNull()?.coerceIn(1, 65535) ?: 80
        return host to port
    }

    /**
     * Ultra-low-latency raw TCP HTTP GET for ESP-07 (/fx, /set, /stop, /ping).
     * Disables Nagle buffering (TCP_NODELAY), avoids OkHttp retry/pool teardown stalls,
     * and never wastes seconds falling back to cellular when Wi-Fi binding is active.
     */
    private fun executeFastGetTimed(
        ip: String,
        path: String,
        bindWifi: Boolean,
        connectTimeoutMs: Int,
        readTimeoutMs: Int
    ): FastGetResponse? {
        val (host, port) = parseHostPort(ip)
        val cleanPath = if (path.startsWith("/")) path else "/$path"
        val payload = "GET $cleanPath HTTP/1.1\r\nHost: $host\r\nConnection: close\r\n\r\n"
            .toByteArray(Charsets.US_ASCII)

        fun trySocket(socketFactory: SocketFactory?): FastGetResponse? {
            val socket = socketFactory?.createSocket() ?: Socket()
            return socket.use { s ->
                s.tcpNoDelay = true
                s.soTimeout = readTimeoutMs
                s.connect(InetSocketAddress(host, port), connectTimeoutMs)
                val out = s.getOutputStream()
                val sentAt = SystemClock.elapsedRealtime()
                out.write(payload)
                out.flush()
                val reader = BufferedReader(InputStreamReader(s.getInputStream(), Charsets.US_ASCII))
                val statusLine = reader.readLine() ?: return null
                val ackAt = SystemClock.elapsedRealtime()
                val estimatedExecMs = sentAt + ((ackAt - sentAt) / 2L)
                // Parse "HTTP/1.1 200 OK" -> 200
                val code = statusLine.split(' ').getOrNull(1)?.toIntOrNull() ?: return null
                // Drain headers & exact Content-Length body without blocking on a 100ms timeout
                runCatching {
                    s.soTimeout = 35
                    var contentLength = -1
                    var headerCount = 0
                    while (headerCount < 24) {
                        val line = reader.readLine() ?: break
                        if (line.isEmpty()) break
                        headerCount++
                        if (line.startsWith("content-length:", ignoreCase = true)) {
                            contentLength = line.substringAfter(':').trim().toIntOrNull() ?: -1
                        }
                    }
                    if (contentLength > 0) {
                        val toRead = contentLength.coerceAtMost(512)
                        val buf = CharArray(toRead)
                        var readTotal = 0
                        while (readTotal < toRead) {
                            val n = reader.read(buf, readTotal, toRead - readTotal)
                            if (n <= 0) break
                            readTotal += n
                        }
                    } else if (contentLength < 0) {
                        // Unknown length: do a single short non-blocking-style drain attempt
                        s.soTimeout = 20
                        val buf = CharArray(128)
                        reader.read(buf, 0, buf.size)
                    }
                }
                FastGetResponse(statusCode = code, estimatedDeviceExecMs = estimatedExecMs)
            }
        }

        if (bindWifi) {
            val wifiNet = findWifiNetwork() ?: return null
            val attempt = runCatching { trySocket(wifiNet.socketFactory) }
            if (attempt.isFailure) {
                cachedWifiNetwork = null
            }
            return attempt.getOrNull()
        }

        return runCatching { trySocket(null) }.getOrNull()
    }

    private fun executeFastGet(
        ip: String,
        path: String,
        bindWifi: Boolean,
        connectTimeoutMs: Int,
        readTimeoutMs: Int
    ): Int? = executeFastGetTimed(ip, path, bindWifi, connectTimeoutMs, readTimeoutMs)?.statusCode

    private fun buildUrl(ip: String, path: String): String {
        val cleanIp = ip.trim().removePrefix("http://").removePrefix("https://").trimEnd('/')
        val cleanPath = if (path.startsWith("/")) path else "/$path"
        return "http://$cleanIp$cleanPath"
    }

    /**
     * Non-blocking background health probe: if a real light command is currently
     * using the ESP-07 socket, skip immediately instead of queuing behind it.
     */
    suspend fun ping(ip: String, bindWifi: Boolean, force: Boolean = false): EspPingResult? =
        withContext(Dispatchers.IO) {
            val wifiConnected = isWifiConnected()
            val url = buildUrl(ip, "/ping")
            if (bindWifi && !wifiConnected) {
                return@withContext EspPingResult(
                    online = false,
                    wifiConnected = false,
                    latencyMs = null,
                    endpoint = url
                )
            }

            if (!force) {
                if (!requestMutex.tryLock()) return@withContext null
                try {
                    val start = SystemClock.elapsedRealtime()
                    val code = executeFastGet(ip, "/ping", bindWifi, connectTimeoutMs = 450, readTimeoutMs = 450)
                    val ok = code != null && code in 200..499
                    val latency = if (ok) (SystemClock.elapsedRealtime() - start).coerceAtLeast(1) else null
                    EspPingResult(
                        online = ok,
                        wifiConnected = wifiConnected,
                        latencyMs = latency,
                        endpoint = url
                    )
                } finally {
                    requestMutex.unlock()
                }
            } else {
                requestMutex.withLock {
                    val start = SystemClock.elapsedRealtime()
                    val code = executeFastGet(ip, "/ping", bindWifi, connectTimeoutMs = 600, readTimeoutMs = 600)
                    val ok = code != null && code in 200..499
                    val latency = if (ok) (SystemClock.elapsedRealtime() - start).coerceAtLeast(1) else null
                    EspPingResult(
                        online = ok,
                        wifiConnected = wifiConnected,
                        latencyMs = latency,
                        endpoint = url
                    )
                }
            }
        }

    suspend fun sendFastPath(
        ip: String,
        path: String,
        bindWifi: Boolean,
        demoMode: Boolean,
        connectTimeoutMs: Int = 350,
        readTimeoutMs: Int = 350
    ): Boolean {
        if (demoMode) return true
        return withContext(Dispatchers.IO) {
            requestMutex.withLock {
                lastRequestAtMs = SystemClock.elapsedRealtime()
                val code = executeFastGet(ip, path, bindWifi, connectTimeoutMs, readTimeoutMs)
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
        return sendFastPath(ip, "/set?c=$channel&v=$v", bindWifi, demoMode, connectTimeoutMs = 450, readTimeoutMs = 450)
    }

    suspend fun setBothChannels(
        ip: String,
        on: Boolean,
        bindWifi: Boolean,
        demoMode: Boolean,
        stopActiveEffectFirst: Boolean = false
    ): Boolean {
        if (demoMode) return true
        return withContext(Dispatchers.IO) {
            requestMutex.withLock {
                lastRequestAtMs = SystemClock.elapsedRealtime()
                if (!on) {
                    var stopOk = executeFastGet(ip, "/stop", bindWifi, connectTimeoutMs = 700, readTimeoutMs = 700)
                        ?.let { it in 200..299 } ?: false
                    if (!stopOk) {
                        delay(90)
                        stopOk = executeFastGet(ip, "/stop", bindWifi, connectTimeoutMs = 700, readTimeoutMs = 700)
                            ?.let { it in 200..299 } ?: false
                    }
                    if (stopOk) return@withLock true

                    var off0 = executeFastGet(ip, "/set?c=0&v=0", bindWifi, connectTimeoutMs = 700, readTimeoutMs = 700)
                        ?.let { it in 200..299 } ?: false
                    delay(90)
                    var off1 = executeFastGet(ip, "/set?c=1&v=0", bindWifi, connectTimeoutMs = 700, readTimeoutMs = 700)
                        ?.let { it in 200..299 } ?: false
                    if (!off0) {
                        delay(90)
                        off0 = executeFastGet(ip, "/set?c=0&v=0", bindWifi, connectTimeoutMs = 700, readTimeoutMs = 700)
                            ?.let { it in 200..299 } ?: false
                    }
                    if (!off1) {
                        delay(90)
                        off1 = executeFastGet(ip, "/set?c=1&v=0", bindWifi, connectTimeoutMs = 700, readTimeoutMs = 700)
                            ?.let { it in 200..299 } ?: false
                    }
                    return@withLock off0 && off1
                }

                // Turn both channels ON atomically in one /fx request so ESP8266 never drops a second back-to-back /set socket
                val bothFxPath = "/fx?d=" + URLEncoder.encode("1000\n1,1", "UTF-8").replace("+", "%20")
                var fxOk = executeFastGet(ip, bothFxPath, bindWifi, connectTimeoutMs = 700, readTimeoutMs = 750)
                    ?.let { it in 200..299 } ?: false
                if (!fxOk) {
                    delay(90)
                    fxOk = executeFastGet(ip, bothFxPath, bindWifi, connectTimeoutMs = 700, readTimeoutMs = 750)
                        ?.let { it in 200..299 } ?: false
                }
                if (fxOk) return@withLock true

                if (stopActiveEffectFirst) {
                    executeFastGet(ip, "/stop", bindWifi, connectTimeoutMs = 700, readTimeoutMs = 700)
                    delay(90)
                }

                var ok0 = executeFastGet(ip, "/set?c=0&v=1", bindWifi, connectTimeoutMs = 700, readTimeoutMs = 700)
                    ?.let { it in 200..299 } ?: false
                delay(90)
                var ok1 = executeFastGet(ip, "/set?c=1&v=1", bindWifi, connectTimeoutMs = 700, readTimeoutMs = 700)
                    ?.let { it in 200..299 } ?: false
                if (!ok0) {
                    delay(90)
                    ok0 = executeFastGet(ip, "/set?c=0&v=1", bindWifi, connectTimeoutMs = 700, readTimeoutMs = 700)
                        ?.let { it in 200..299 } ?: false
                }
                if (!ok1) {
                    delay(90)
                    ok1 = executeFastGet(ip, "/set?c=1&v=1", bindWifi, connectTimeoutMs = 700, readTimeoutMs = 700)
                        ?.let { it in 200..299 } ?: false
                }
                ok0 && ok1
            }
        }
    }

    suspend fun sendEffectCsvWithTiming(
        ip: String,
        csv: String,
        bindWifi: Boolean,
        demoMode: Boolean
    ): EspCommandResult {
        if (demoMode) {
            return EspCommandResult(ok = true, estimatedDeviceStartMs = SystemClock.elapsedRealtime())
        }
        val encoded = URLEncoder.encode(csv, "UTF-8").replace("+", "%20")
        return withContext(Dispatchers.IO) {
            requestMutex.withLock {
                lastRequestAtMs = SystemClock.elapsedRealtime()
                val response = executeFastGetTimed(
                    ip = ip,
                    path = "/fx?d=$encoded",
                    bindWifi = bindWifi,
                    connectTimeoutMs = 450,
                    readTimeoutMs = 500
                )
                EspCommandResult(
                    ok = response != null && response.statusCode in 200..299,
                    estimatedDeviceStartMs = response?.estimatedDeviceExecMs ?: SystemClock.elapsedRealtime()
                )
            }
        }
    }

    suspend fun sendEffectCsv(
        ip: String,
        csv: String,
        bindWifi: Boolean,
        demoMode: Boolean
    ): Boolean = sendEffectCsvWithTiming(ip, csv, bindWifi, demoMode).ok

    suspend fun stop(ip: String, bindWifi: Boolean, demoMode: Boolean): Boolean {
        return sendFastPath(ip, "/stop", bindWifi, demoMode, connectTimeoutMs = 350, readTimeoutMs = 350)
    }

    suspend fun setWifiConfig(
        ip: String,
        ssid: String,
        password: String,
        maxUsers: Int,
        bindWifi: Boolean,
        demoMode: Boolean
    ): EspWifiConfigResult {
        if (demoMode) return EspWifiConfigResult(ok = true, statusCode = 200)
        val encSsid = URLEncoder.encode(ssid.trim(), "UTF-8").replace("+", "%20")
        val encPass = URLEncoder.encode(password, "UTF-8").replace("+", "%20")
        val clampedMax = maxUsers.coerceIn(1, 8)
        val path = "/wifi?ssid=$encSsid&pass=$encPass&max=$clampedMax"
        return withContext(Dispatchers.IO) {
            requestMutex.withLock {
                lastRequestAtMs = SystemClock.elapsedRealtime()
                val code = executeFastGet(
                    ip = ip,
                    path = path,
                    bindWifi = bindWifi,
                    connectTimeoutMs = 1000,
                    readTimeoutMs = 1500
                )
                EspWifiConfigResult(
                    ok = code != null && code in 200..299,
                    statusCode = code
                )
            }
        }
    }
}
