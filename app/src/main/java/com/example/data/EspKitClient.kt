package com.example.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.LinkProperties
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.SystemClock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.IOException
import java.io.InputStreamReader
import java.net.ConnectException
import java.net.InetSocketAddress
import java.net.NoRouteToHostException
import java.net.Socket
import java.net.SocketTimeoutException
import java.net.URLEncoder
import java.net.UnknownHostException
import java.util.concurrent.atomic.AtomicInteger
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
    val statusCode: Int?,
    val errorMessage: String? = null,
    val savedLocallyOnly: Boolean = false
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
    var lastCommandLatencyMs: Long? = null
        private set

    @Volatile
    var lastErrorReason: String? = null
        private set

    private val failureCounter = AtomicInteger(0)
    val consecutiveFailures: Int
        get() = failureCounter.get()

    @Volatile
    private var cachedWifiNetwork: Network? = null

    private val wifiNetworksLock = Any()
    private val trackedWifiNetworks = LinkedHashSet<Network>()
    private var networkCallbackRegistered = false

    @Volatile
    private var activeSocket: Socket? = null

    @Volatile
    private var onWifiChangedListener: ((connected: Boolean) -> Unit)? = null

    private val wifiNetworkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            synchronized(wifiNetworksLock) {
                trackedWifiNetworks.add(network)
                if (isValidWifiNetwork(network)) {
                    cachedWifiNetwork = network
                }
            }
            onWifiChangedListener?.invoke(isWifiConnected())
        }

        override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
            val usable = networkCapabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) &&
                networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)
            synchronized(wifiNetworksLock) {
                if (usable) {
                    trackedWifiNetworks.add(network)
                    if (cachedWifiNetwork == null) {
                        cachedWifiNetwork = network
                    }
                } else {
                    trackedWifiNetworks.remove(network)
                    if (cachedWifiNetwork == network) {
                        cachedWifiNetwork = null
                    }
                }
            }
        }

        override fun onLinkPropertiesChanged(network: Network, linkProperties: LinkProperties) {
            synchronized(wifiNetworksLock) {
                if (isValidWifiNetwork(network)) {
                    trackedWifiNetworks.add(network)
                    // Prefer the network that matches the default ESP AP subnet if present
                    val hasEspSubnet = linkProperties.linkAddresses.any { addr ->
                        addr.address.hostAddress?.startsWith("192.168.4.") == true
                    }
                    if (hasEspSubnet || cachedWifiNetwork == null) {
                        cachedWifiNetwork = network
                    }
                }
            }
            onWifiChangedListener?.invoke(isWifiConnected())
        }

        override fun onLost(network: Network) {
            synchronized(wifiNetworksLock) {
                trackedWifiNetworks.remove(network)
                if (cachedWifiNetwork == network) {
                    cachedWifiNetwork = trackedWifiNetworks.firstOrNull { isValidWifiNetwork(it) }
                }
            }
            onWifiChangedListener?.invoke(isWifiConnected())
        }
    }

    init {
        registerWifiCallbackIfNeeded()
    }

    fun setOnWifiChangedListener(listener: ((connected: Boolean) -> Unit)?) {
        onWifiChangedListener = listener
    }

    private fun registerWifiCallbackIfNeeded() {
        val cm = connectivityManager ?: return
        if (networkCallbackRegistered) return
        runCatching {
            val request = NetworkRequest.Builder()
                .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
                .build()
            cm.registerNetworkCallback(request, wifiNetworkCallback)
            networkCallbackRegistered = true
        }
    }

    fun release() {
        onWifiChangedListener = null
        runCatching { activeSocket?.close() }
        activeSocket = null
        val cm = connectivityManager ?: return
        if (networkCallbackRegistered) {
            runCatching { cm.unregisterNetworkCallback(wifiNetworkCallback) }
            networkCallbackRegistered = false
        }
        synchronized(wifiNetworksLock) {
            trackedWifiNetworks.clear()
            cachedWifiNetwork = null
        }
    }

    fun refreshWifiNetwork() {
        synchronized(wifiNetworksLock) {
            cachedWifiNetwork = null
        }
        findWifiNetwork()
    }

    private fun isValidWifiNetwork(network: Network): Boolean {
        val cm = connectivityManager ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)
    }

    fun isWifiConnected(): Boolean = findWifiNetwork() != null

    private fun findAllWifiNetworks(): List<Network> {
        val cm = connectivityManager ?: return emptyList()
        val result = LinkedHashSet<Network>()
        synchronized(wifiNetworksLock) {
            cachedWifiNetwork?.let { if (isValidWifiNetwork(it)) result.add(it) else cachedWifiNetwork = null }
            val iter = trackedWifiNetworks.iterator()
            while (iter.hasNext()) {
                val n = iter.next()
                if (isValidWifiNetwork(n)) result.add(n) else iter.remove()
            }
        }
        if (result.isEmpty()) {
            @Suppress("DEPRECATION")
            cm.allNetworks.forEach { n ->
                if (isValidWifiNetwork(n)) result.add(n)
            }
        }
        // Sort so networks on the ESP AP subnet (192.168.4.x) are tried first when multiple exist.
        return result.sortedByDescending { net ->
            val lp = cm.getLinkProperties(net)
            lp?.linkAddresses?.any { it.address.hostAddress?.startsWith("192.168.4.") == true } == true
        }
    }

    private fun findWifiNetwork(): Network? {
        val best = findAllWifiNetworks().firstOrNull()
        cachedWifiNetwork = best
        return best
    }

    private fun parseHostPort(ip: String): Pair<String, Int> {
        val clean = ip.trim().removePrefix("http://").removePrefix("https://").substringBefore('/')
        val host = clean.substringBefore(':').ifBlank { "192.168.4.1" }
        val port = clean.substringAfter(':', "").toIntOrNull()?.coerceIn(1, 65535) ?: 80
        return host to port
    }

    private fun recordOutcome(ok: Boolean, errorReason: String? = null) {
        if (ok) {
            failureCounter.set(0)
            lastErrorReason = null
        } else {
            failureCounter.incrementAndGet()
            if (!errorReason.isNullOrBlank()) {
                lastErrorReason = errorReason
            }
        }
    }

    private fun describeNetworkError(t: Throwable): String = when (t) {
        is SocketTimeoutException -> "تایم‌اوت در پاسخ‌گویی برد"
        is ConnectException -> "رد اتصال توسط برد (احتمال پر شدن وب‌سرور یا ریست)"
        is NoRouteToHostException, is UnknownHostException -> "مسیر شبکه به آدرس برد در دسترس نیست"
        is IOException -> "قطع سوکت حین ارسال/دریافت"
        else -> "خطای ارتباط با برد"
    }

    /**
     * Ultra-low-latency raw TCP HTTP GET for ESP-07 (/fx, /set, /stop, /ping).
     * Disables Nagle buffering (TCP_NODELAY) and drains headers/short body cleanly so
     * ESP8266WebServer never gets hit by premature RST packets that leak LwIP PCBs.
     * Closes the socket immediately if the calling coroutine is cancelled so blocking
     * I/O never leaks orphaned TCP connections against the single-threaded ESP-07.
     */
    private suspend fun executeFastGetTimed(
        ip: String,
        path: String,
        bindWifi: Boolean,
        connectTimeoutMs: Int,
        readTimeoutMs: Int,
        drainTimeoutMs: Int = readTimeoutMs.coerceIn(100, 320),
        singleAttemptOnly: Boolean = false
    ): FastGetResponse? {
        val (host, port) = parseHostPort(ip)
        val cleanPath = if (path.startsWith("/")) path else "/$path"
        val payload = "GET $cleanPath HTTP/1.1\r\nHost: $host\r\nConnection: close\r\n\r\n"
            .toByteArray(Charsets.US_ASCII)
        val callingJob = currentCoroutineContext()[Job]

        var lastAttemptError: String? = null

        fun trySocket(socketFactory: SocketFactory?): FastGetResponse? {
            val socket = socketFactory?.createSocket() ?: Socket()
            activeSocket = socket
            val cancelHandle = callingJob?.invokeOnCompletion { cause ->
                if (cause != null) {
                    runCatching { socket.close() }
                }
            }
            return try {
                socket.use { s ->
                    s.tcpNoDelay = true
                    s.soTimeout = readTimeoutMs
                    s.connect(InetSocketAddress(host, port), connectTimeoutMs)
                    val out = s.getOutputStream()
                    val sentAt = SystemClock.elapsedRealtime()
                    out.write(payload)
                    out.flush()
                    val input = s.getInputStream()
                    val reader = BufferedReader(InputStreamReader(input, Charsets.US_ASCII), 512)
                    val statusLine = reader.readLine()
                    if (statusLine == null) {
                        lastAttemptError = "پاسخ خالی از برد (احتمال ریست یا بسته‌شدن ناگهانی)"
                        return null
                    }
                    val ackAt = SystemClock.elapsedRealtime()
                    val rttMs = (ackAt - sentAt).coerceAtLeast(1L)
                    val prevRtt = lastCommandLatencyMs
                    lastCommandLatencyMs = if (prevRtt == null) rttMs else ((prevRtt * 3L + rttMs) / 4L).coerceAtLeast(1L)
                    val estimatedExecMs = sentAt + (rttMs / 2L)
                    // Parse "HTTP/1.1 200 OK" -> 200
                    val code = statusLine.split(' ').getOrNull(1)?.toIntOrNull()
                    if (code == null) {
                        lastAttemptError = "پاسخ نامعتبر HTTP از برد"
                        return null
                    }

                    // Cleanly drain response headers and a tiny body within a bounded timeout
                    // so the ESP8266 LwIP stack closes the PCB cleanly instead of receiving an RST.
                    runCatching {
                        s.soTimeout = drainTimeoutMs.coerceIn(60, 320)
                        var contentLength = -1
                        var linesRead = 0
                        while (linesRead < 16) {
                            val headerLine = reader.readLine() ?: break
                            if (headerLine.isEmpty()) break
                            if (headerLine.startsWith("content-length:", ignoreCase = true)) {
                                contentLength = headerLine.substringAfter(':').trim().toIntOrNull() ?: -1
                            }
                            linesRead++
                        }
                        if (contentLength != 0) {
                            val toRead = if (contentLength > 0) contentLength.coerceAtMost(512) else 256
                            if (contentLength > 0 || reader.ready()) {
                                val charBuf = CharArray(toRead)
                                var remaining = toRead
                                var offset = 0
                                while (remaining > 0) {
                                    val read = reader.read(charBuf, offset, remaining)
                                    if (read <= 0) break
                                    offset += read
                                    remaining -= read
                                    if (contentLength < 0 && !reader.ready()) break
                                }
                            }
                        }
                    }

                    FastGetResponse(statusCode = code, estimatedDeviceExecMs = estimatedExecMs)
                }
            } finally {
                cancelHandle?.dispose()
                if (activeSocket === socket) {
                    activeSocket = null
                }
            }
        }

        val response = if (bindWifi) {
            val candidates = findAllWifiNetworks()
            if (candidates.isEmpty()) {
                lastAttemptError = "شبکه وای‌فای فعال پیدا نشد"
                null
            } else {
                val networksToTry = if (singleAttemptOnly) candidates.take(1) else candidates
                var found: FastGetResponse? = null
                for (wifiNet in networksToTry) {
                    val attempt = runCatching { trySocket(wifiNet.socketFactory) }
                    val res = attempt.getOrNull()
                    if (res != null) {
                        cachedWifiNetwork = wifiNet
                        found = res
                        break
                    } else {
                        attempt.exceptionOrNull()?.let { lastAttemptError = describeNetworkError(it) }
                        if (cachedWifiNetwork == wifiNet) {
                            cachedWifiNetwork = null
                        }
                    }
                }
                found
            }
        } else {
            val attempt = runCatching { trySocket(null) }
            attempt.exceptionOrNull()?.let { lastAttemptError = describeNetworkError(it) }
            attempt.getOrNull()
        }

        lastRequestAtMs = SystemClock.elapsedRealtime()
        val ok = response != null && response.statusCode in 200..499
        recordOutcome(
            ok = ok,
            errorReason = if (!ok) lastAttemptError ?: "عدم پاسخ از برد" else null
        )
        return response
    }

    private suspend fun executeFastGet(
        ip: String,
        path: String,
        bindWifi: Boolean,
        connectTimeoutMs: Int,
        readTimeoutMs: Int,
        drainTimeoutMs: Int = readTimeoutMs.coerceIn(100, 320),
        singleAttemptOnly: Boolean = false
    ): Int? = executeFastGetTimed(
        ip = ip,
        path = path,
        bindWifi = bindWifi,
        connectTimeoutMs = connectTimeoutMs,
        readTimeoutMs = readTimeoutMs,
        drainTimeoutMs = drainTimeoutMs,
        singleAttemptOnly = singleAttemptOnly
    )?.statusCode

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
                recordOutcome(false, "وای‌فای گوشی متصل نیست")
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
                    val code = executeFastGet(ip, "/ping", bindWifi, connectTimeoutMs = 550, readTimeoutMs = 550)
                    val ok = code != null && code in 200..499
                    val latency = if (ok) (SystemClock.elapsedRealtime() - start).coerceAtLeast(1) else null
                    EspPingResult(
                        online = ok,
                        wifiConnected = isWifiConnected(),
                        latencyMs = latency,
                        endpoint = url
                    )
                } finally {
                    requestMutex.unlock()
                }
            } else {
                requestMutex.withLock {
                    val start = SystemClock.elapsedRealtime()
                    val code = executeFastGet(ip, "/ping", bindWifi, connectTimeoutMs = 700, readTimeoutMs = 700)
                    val ok = code != null && code in 200..499
                    val latency = if (ok) (SystemClock.elapsedRealtime() - start).coerceAtLeast(1) else null
                    EspPingResult(
                        online = ok,
                        wifiConnected = isWifiConnected(),
                        latencyMs = latency,
                        endpoint = url
                    )
                }
            }
        }

    /**
     * Lightweight reconnect probe used by the music command queue with short timeouts.
     * Serialized on [requestMutex] so it never collides with an active HTTP command.
     */
    suspend fun pingReconnect(ip: String, bindWifi: Boolean): EspPingResult =
        withContext(Dispatchers.IO) {
            val url = buildUrl(ip, "/ping")
            if (bindWifi && !isWifiConnected()) {
                recordOutcome(false, "وای‌فای گوشی متصل نیست")
                return@withContext EspPingResult(
                    online = false,
                    wifiConnected = false,
                    latencyMs = null,
                    endpoint = url
                )
            }
            requestMutex.withLock {
                val start = SystemClock.elapsedRealtime()
                val code = executeFastGet(
                    ip = ip,
                    path = "/ping",
                    bindWifi = bindWifi,
                    connectTimeoutMs = MUSIC_RECONNECT_CONNECT_TIMEOUT_MS,
                    readTimeoutMs = MUSIC_RECONNECT_READ_TIMEOUT_MS,
                    drainTimeoutMs = MUSIC_DRAIN_TIMEOUT_MS,
                    singleAttemptOnly = false
                )
                val ok = code != null && code in 200..499
                val latency = if (ok) (SystemClock.elapsedRealtime() - start).coerceAtLeast(1) else null
                if (!ok) {
                    refreshWifiNetwork()
                }
                EspPingResult(
                    online = ok,
                    wifiConnected = isWifiConnected(),
                    latencyMs = latency,
                    endpoint = url
                )
            }
        }

    /**
     * Sends a single atomic music light command using short timeouts and single-network
     * fast-path so the ESP-07 is never blocked behind multi-second retries or stale sockets.
     */
    suspend fun sendMusicState(
        ip: String,
        hw0On: Boolean,
        hw1On: Boolean,
        bindWifi: Boolean,
        demoMode: Boolean
    ): Boolean {
        if (demoMode) return true
        val path = when {
            !hw0On && !hw1On -> "/stop"
            hw0On && !hw1On -> PATH_MUSIC_FX_10
            !hw0On && hw1On -> PATH_MUSIC_FX_01
            else -> PATH_MUSIC_FX_11
        }
        return withContext(Dispatchers.IO) {
            requestMutex.withLock {
                lastRequestAtMs = SystemClock.elapsedRealtime()
                val code = executeFastGet(
                    ip = ip,
                    path = path,
                    bindWifi = bindWifi,
                    connectTimeoutMs = MUSIC_CONNECT_TIMEOUT_MS,
                    readTimeoutMs = MUSIC_READ_TIMEOUT_MS,
                    drainTimeoutMs = MUSIC_DRAIN_TIMEOUT_MS,
                    singleAttemptOnly = true
                )
                code != null && code in 200..299
            }
        }
    }

    suspend fun sendFastPath(
        ip: String,
        path: String,
        bindWifi: Boolean,
        demoMode: Boolean,
        connectTimeoutMs: Int = 450,
        readTimeoutMs: Int = 450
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

    companion object {
        const val MUSIC_CONNECT_TIMEOUT_MS = 250
        const val MUSIC_READ_TIMEOUT_MS = 300
        const val MUSIC_DRAIN_TIMEOUT_MS = 90
        const val MUSIC_RECONNECT_CONNECT_TIMEOUT_MS = 300
        const val MUSIC_RECONNECT_READ_TIMEOUT_MS = 350

        private const val PATH_MUSIC_FX_10 = "/fx?d=1000%0A1%2C0"
        private const val PATH_MUSIC_FX_01 = "/fx?d=1000%0A0%2C1"
        private const val PATH_MUSIC_FX_11 = "/fx?d=1000%0A1%2C1"
    }

    suspend fun setChannel(
        ip: String,
        channel: Int,
        on: Boolean,
        bindWifi: Boolean,
        demoMode: Boolean,
        connectTimeoutMs: Int = 500,
        readTimeoutMs: Int = 500
    ): Boolean {
        val v = if (on) 1 else 0
        return sendFastPath(
            ip,
            "/set?c=$channel&v=$v",
            bindWifi,
            demoMode,
            connectTimeoutMs = connectTimeoutMs,
            readTimeoutMs = readTimeoutMs
        )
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
        demoMode: Boolean,
        connectTimeoutMs: Int = 600,
        readTimeoutMs: Int = 700
    ): EspCommandResult {
        if (demoMode) {
            return EspCommandResult(ok = true, estimatedDeviceStartMs = SystemClock.elapsedRealtime())
        }
        return withContext(Dispatchers.IO) {
            val encoded = URLEncoder.encode(csv, "UTF-8").replace("+", "%20")
            requestMutex.withLock {
                lastRequestAtMs = SystemClock.elapsedRealtime()
                val response = executeFastGetTimed(
                    ip = ip,
                    path = "/fx?d=$encoded",
                    bindWifi = bindWifi,
                    connectTimeoutMs = connectTimeoutMs,
                    readTimeoutMs = readTimeoutMs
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
        demoMode: Boolean,
        connectTimeoutMs: Int = 600,
        readTimeoutMs: Int = 700
    ): Boolean = sendEffectCsvWithTiming(ip, csv, bindWifi, demoMode, connectTimeoutMs, readTimeoutMs).ok

    suspend fun stop(
        ip: String,
        bindWifi: Boolean,
        demoMode: Boolean,
        connectTimeoutMs: Int = 450,
        readTimeoutMs: Int = 450
    ): Boolean {
        return sendFastPath(ip, "/stop", bindWifi, demoMode, connectTimeoutMs = connectTimeoutMs, readTimeoutMs = readTimeoutMs)
    }

    private fun executeFormPost(
        ip: String,
        path: String,
        body: String,
        bindWifi: Boolean,
        connectTimeoutMs: Int,
        readTimeoutMs: Int
    ): Int? {
        val (host, port) = parseHostPort(ip)
        val cleanPath = if (path.startsWith("/")) path else "/$path"
        val bodyBytes = body.toByteArray(Charsets.UTF_8)
        val header = buildString {
            append("POST $cleanPath HTTP/1.1\r\n")
            append("Host: $host\r\n")
            append("Content-Type: application/x-www-form-urlencoded\r\n")
            append("Content-Length: ${bodyBytes.size}\r\n")
            append("Connection: close\r\n\r\n")
        }.toByteArray(Charsets.US_ASCII)

        fun trySocket(socketFactory: SocketFactory?): Int? {
            val socket = socketFactory?.createSocket() ?: Socket()
            return socket.use { s ->
                s.tcpNoDelay = true
                s.soTimeout = readTimeoutMs
                s.connect(InetSocketAddress(host, port), connectTimeoutMs)
                val out = s.getOutputStream()
                out.write(header)
                out.write(bodyBytes)
                out.flush()
                val reader = BufferedReader(InputStreamReader(s.getInputStream(), Charsets.US_ASCII), 512)
                val statusLine = reader.readLine() ?: return null
                statusLine.split(' ').getOrNull(1)?.toIntOrNull()
            }
        }

        return if (bindWifi) {
            val candidates = findAllWifiNetworks()
            var code: Int? = null
            for (wifiNet in candidates) {
                val res = runCatching { trySocket(wifiNet.socketFactory) }.getOrNull()
                if (res != null) {
                    cachedWifiNetwork = wifiNet
                    code = res
                    break
                }
            }
            code
        } else {
            runCatching { trySocket(null) }.getOrNull()
        }
    }

    suspend fun setWifiConfig(
        ip: String,
        ssid: String,
        password: String,
        maxUsers: Int,
        bindWifi: Boolean,
        demoMode: Boolean
    ): EspWifiConfigResult {
        if (demoMode) {
            return EspWifiConfigResult(ok = true, statusCode = 200)
        }
        return withContext(Dispatchers.IO) {
            val cleanSsid = ssid.trim()
            val encSsid = URLEncoder.encode(cleanSsid, "UTF-8").replace("+", "%20")
            val encPass = URLEncoder.encode(password, "UTF-8").replace("+", "%20")
            val clampedMax = maxUsers.coerceIn(1, 8)
            val query = "ssid=$encSsid&pass=$encPass&max=$clampedMax"
            val primaryPath = "/wifi?$query"
            requestMutex.withLock {
                lastRequestAtMs = SystemClock.elapsedRealtime()
                var code = executeFastGet(
                    ip = ip,
                    path = primaryPath,
                    bindWifi = bindWifi,
                    connectTimeoutMs = 2000,
                    readTimeoutMs = 3500
                )
                // Some ESP-07 firmware builds expect POST /wifi or GET /setwifi
                if (code == 405) {
                    code = executeFormPost(
                        ip = ip,
                        path = "/wifi",
                        body = query,
                        bindWifi = bindWifi,
                        connectTimeoutMs = 2000,
                        readTimeoutMs = 3500
                    )
                } else if (code == 404) {
                    val altCode = executeFastGet(
                        ip = ip,
                        path = "/setwifi?$query",
                        bindWifi = bindWifi,
                        connectTimeoutMs = 1500,
                        readTimeoutMs = 2500
                    )
                    if (altCode != null && altCode in 200..299) {
                        code = altCode
                    }
                }
                val errMsg = when {
                    code != null && code in 200..299 -> null
                    code == 404 -> "فریمور کیت از مسیر تنظیم وای‌فای (/wifi) پشتیبانی نمی‌کند"
                    code == 400 -> "کیت مقادیر وای‌فای ارسالی را نامعتبر اعلام کرد (خطای ۴۰۰)"
                    code != null -> "خطای پاسخ از کیت (کد $code)"
                    !isWifiConnected() -> "وای‌فای گوشی به شبکه کیت متصل نیست"
                    else -> lastErrorReason ?: "عدم پاسخ از کیت هنگام ارسال تنظیمات وای‌فای"
                }
                EspWifiConfigResult(
                    ok = code != null && code in 200..299,
                    statusCode = code,
                    errorMessage = errMsg,
                    savedLocallyOnly = code == null || code !in 200..299
                )
            }
        }
    }
}
