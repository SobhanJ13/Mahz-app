package com.example.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import javax.net.SocketFactory

data class EspPingResult(
    val online: Boolean,
    val latencyMs: Long?,
    val endpoint: String
)

class EspKitClient(context: Context) {
    private val appContext = context.applicationContext
    private val connectivityManager =
        appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager

    private val defaultClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(2200, TimeUnit.MILLISECONDS)
        .readTimeout(2200, TimeUnit.MILLISECONDS)
        .writeTimeout(2200, TimeUnit.MILLISECONDS)
        .build()

    @Volatile
    private var cachedWifiNetwork: Network? = null

    @Volatile
    private var wifiBoundClient: OkHttpClient? = null

    private fun findWifiNetwork(): Network? {
        val cm = connectivityManager ?: return null
        @Suppress("DEPRECATION")
        return cm.allNetworks.firstOrNull { network ->
            val caps = cm.getNetworkCapabilities(network)
            caps != null && caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
        }
    }

    private fun clientFor(bindWifi: Boolean): OkHttpClient {
        if (!bindWifi) return defaultClient
        val wifiNet = findWifiNetwork() ?: return defaultClient
        if (wifiNet == cachedWifiNetwork && wifiBoundClient != null) {
            return wifiBoundClient!!
        }
        val factory: SocketFactory = wifiNet.socketFactory
        val built = defaultClient.newBuilder()
            .socketFactory(factory)
            .build()
        cachedWifiNetwork = wifiNet
        wifiBoundClient = built
        return built
    }

    private fun buildUrl(ip: String, path: String): String {
        val cleanIp = ip.trim().removePrefix("http://").removePrefix("https://").trimEnd('/')
        val cleanPath = if (path.startsWith("/")) path else "/$path"
        return "http://$cleanIp$cleanPath"
    }

    suspend fun ping(ip: String, bindWifi: Boolean): EspPingResult = withContext(Dispatchers.IO) {
        val url = buildUrl(ip, "/ping")
        val start = System.currentTimeMillis()
        val ok = runCatching {
            val req = Request.Builder().url(url).get().build()
            clientFor(bindWifi).newCall(req).execute().use { resp ->
                resp.isSuccessful || resp.code in 200..499
            }
        }.getOrDefault(false)
        val latency = if (ok) (System.currentTimeMillis() - start).coerceAtLeast(1) else null
        EspPingResult(online = ok, latencyMs = latency, endpoint = url)
    }

    suspend fun sendPath(ip: String, path: String, bindWifi: Boolean, demoMode: Boolean): Boolean {
        if (demoMode) return true
        return withContext(Dispatchers.IO) {
            runCatching {
                val req = Request.Builder().url(buildUrl(ip, path)).get().build()
                clientFor(bindWifi).newCall(req).execute().use { it.isSuccessful }
            }.getOrDefault(false)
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
        return sendPath(ip, "/set?c=$channel&v=$v", bindWifi, demoMode)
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
        return sendPath(ip, "/stop", bindWifi, demoMode)
    }
}
