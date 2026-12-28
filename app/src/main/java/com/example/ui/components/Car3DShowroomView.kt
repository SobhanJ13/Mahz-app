package com.example.ui.components

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.LruCache
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.model.BikeModel
import com.example.model.CarBodyColor
import com.example.model.CarModel
import com.example.model.ShowroomLightState
import com.example.model.TurnSignalColor
import com.example.ui.ActiveEffectPattern
import com.example.ui.theme.LedAmber
import com.example.ui.theme.LedCyan
import com.example.ui.theme.StatusOffline
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.util.zip.GZIPInputStream

private const val SHOWROOM_HOST = "appassets.androidplatform.net"
private const val SHOWROOM_ENTRY_URL = "https://$SHOWROOM_HOST/assets/showroom/index.html"
private const val BIKE_SHOWROOM_ENTRY_URL = "https://$SHOWROOM_HOST/assets/showroom/bikes.html"

/**
 * In-memory LRU cache for Three.js scripts, HTML, and active GLB models so
 * the 3D showroom renders dramatically faster without repeatedly reading or
 * decompressing APK assets.
 */
object ShowroomAssetCache {
    // 14 MB cap (enough for Three.js bundle + 2-3 active vehicle models)
    private const val MAX_CACHE_BYTES = 14 * 1024 * 1024
    private const val MAX_SINGLE_ITEM_BYTES = 6 * 1024 * 1024

    private val cache = object : LruCache<String, ByteArray>(MAX_CACHE_BYTES) {
        override fun sizeOf(key: String, value: ByteArray): Int = value.size
    }

    private val commonScripts = listOf(
        "showroom/index.html",
        "showroom/three/three.min.js",
        "showroom/three/GLTFLoader.js",
        "showroom/three/OrbitControls.js",
        "showroom/three/meshopt_decoder.js",
        "showroom/three/UnrealBloomPass.js",
        "showroom/three/EffectComposer.js",
        "showroom/three/RenderPass.js",
        "showroom/three/ShaderPass.js",
        "showroom/three/LuminosityHighPassShader.js",
        "showroom/three/CopyShader.js"
    )

    fun readBytes(context: Context, assetPath: String): ByteArray? {
        cache.get(assetPath)?.let { return it }
        val appCtx = context.applicationContext
        val bytes = runCatching {
            if (assetPath.equals("showroom/models/sh150.bin", ignoreCase = true)) {
                runCatching {
                    appCtx.assets.open("showroom/models/sh150.bin").use { it.readBytes() }
                }.getOrElse {
                    appCtx.assets.open("showroom/models/sh150.bin.gz").use { raw ->
                        GZIPInputStream(raw.buffered(32768)).use { it.readBytes() }
                    }
                }
            } else {
                appCtx.assets.open(assetPath).use { it.readBytes() }
            }
        }.getOrNull() ?: return null
        if (bytes.size <= MAX_SINGLE_ITEM_BYTES) {
            cache.put(assetPath, bytes)
        }
        return bytes
    }

    fun preload(
        context: Context,
        isCar: Boolean,
        carModel: CarModel,
        bikeModel: BikeModel
    ) {
        val appCtx = context.applicationContext
        val entry = if (isCar) "showroom/index.html" else "showroom/bikes.html"
        readBytes(appCtx, entry)
        commonScripts.forEach { if (it != "showroom/index.html") readBytes(appCtx, it) }
        if (isCar) {
            readBytes(appCtx, "showroom/models/${carModel.glbKey}.glb")
        } else {
            val bikeKey = bikeModel.glbKey
            if (bikeKey.equals("sh150", ignoreCase = true)) {
                readBytes(appCtx, "showroom/models/sh150.bin")
            } else if (bikeKey.isNotBlank()) {
                readBytes(appCtx, "showroom/models/$bikeKey.glb")
            }
        }
    }
}

private class ShowroomJsBridge(
    private val mainHandler: Handler,
    private val onReady: () -> Unit,
    private val onLoading: (String) -> Unit,
    private val onLoaded: (String) -> Unit,
    private val onError: (String, String) -> Unit
) {
    @JavascriptInterface
    fun onEngineReady() {
        mainHandler.post { onReady() }
    }

    @JavascriptInterface
    fun onModelLoading(key: String) {
        mainHandler.post { onLoading(key) }
    }

    @JavascriptInterface
    fun onModelLoaded(key: String) {
        mainHandler.post { onLoaded(key) }
    }

    @JavascriptInterface
    fun onModelError(key: String, message: String) {
        mainHandler.post { onError(key, message) }
    }
}

@Composable
fun Car3DShowroomView(
    carModel: CarModel,
    bodyColor: CarBodyColor,
    signalColor: TurnSignalColor,
    lamp0On: Boolean,
    lamp1On: Boolean,
    showroomLight: ShowroomLightState,
    activeEffectPattern: ActiveEffectPattern? = null,
    isCompact: Boolean = true,
    modifier: Modifier = Modifier
) {
    key(SHOWROOM_ENTRY_URL) {
        ShowroomWebView(
            entryUrl = SHOWROOM_ENTRY_URL,
            isBike = false,
            modelKey = carModel.glbKey,
            paintKey = bodyColor.id,
            hasFog = carModel.hasFog,
            signalColor = signalColor,
            lamp0On = lamp0On,
            lamp1On = lamp1On,
            showroomLight = showroomLight,
            activeEffectPattern = activeEffectPattern,
            isCompact = isCompact,
            modifier = modifier
        )
    }
}

@Composable
fun Bike3DShowroomView(
    bikeModel: BikeModel,
    paintKey: String,
    signalColor: TurnSignalColor,
    lamp0On: Boolean,
    lamp1On: Boolean,
    showroomLight: ShowroomLightState,
    activeEffectPattern: ActiveEffectPattern? = null,
    isCompact: Boolean = true,
    modifier: Modifier = Modifier
) {
    val modelKey = bikeModel.glbKey
    key(BIKE_SHOWROOM_ENTRY_URL) {
        ShowroomWebView(
            entryUrl = BIKE_SHOWROOM_ENTRY_URL,
            isBike = true,
            modelKey = modelKey,
            paintKey = paintKey.ifBlank { "orig" },
            hasFog = false,
            signalColor = signalColor,
            lamp0On = lamp0On,
            lamp1On = lamp1On,
            showroomLight = showroomLight,
            activeEffectPattern = activeEffectPattern,
            isCompact = isCompact,
            modifier = modifier
        )
    }
}

@SuppressLint("SetJavaScriptEnabled", "ClickableViewAccessibility")
@Composable
private fun ShowroomWebView(
    entryUrl: String,
    isBike: Boolean,
    modelKey: String,
    paintKey: String,
    hasFog: Boolean,
    signalColor: TurnSignalColor,
    lamp0On: Boolean,
    lamp1On: Boolean,
    showroomLight: ShowroomLightState,
    activeEffectPattern: ActiveEffectPattern? = null,
    isCompact: Boolean = true,
    modifier: Modifier = Modifier
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val mainHandler = remember { Handler(Looper.getMainLooper()) }

    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var engineReady by remember { mutableStateOf(false) }
    var isModelLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    var lastHandledFlashNonce by remember { mutableIntStateOf(showroomLight.flashNonce) }
    var lastHandledShowNonce by remember { mutableIntStateOf(showroomLight.welcomeShowNonce) }
    var lastPushedLampKey by remember { mutableIntStateOf(-1) }

    val latestEngineReady by rememberUpdatedState(engineReady)
    val latestLamp0 by rememberUpdatedState(lamp0On)
    val latestLamp1 by rememberUpdatedState(lamp1On)
    val latestAutoRotate by rememberUpdatedState(showroomLight.autoRotate)

    // Build initial URL with query params so the WebView starts fetching the GLB immediately
    val initialUrl = remember(entryUrl) {
        Uri.parse(entryUrl).buildUpon()
            .appendQueryParameter("model", modelKey)
            .appendQueryParameter("paint", paintKey)
            .appendQueryParameter("signalColor", signalColor.id)
            .appendQueryParameter("env", showroomLight.env.id)
            .appendQueryParameter("kitL", if (lamp0On) "1" else "0")
            .appendQueryParameter("kitR", if (lamp1On) "1" else "0")
            .build()
            .toString()
    }

    Box(
        modifier = modifier.background(Color(0xFF050810)),
        contentAlignment = Alignment.Center
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                val appCtx = ctx.applicationContext
                WebView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    setBackgroundColor(AndroidColor.parseColor("#050810"))
                    // Avoid extra offscreen GPU layer copy; Chromium already composites with hardware acceleration.
                    setLayerType(View.LAYER_TYPE_NONE, null)
                    isVerticalScrollBarEnabled = false
                    isHorizontalScrollBarEnabled = false
                    overScrollMode = View.OVER_SCROLL_NEVER

                    settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        mediaPlaybackRequiresUserGesture = false
                        allowFileAccess = false
                        allowContentAccess = false
                        useWideViewPort = true
                        loadWithOverviewMode = true
                        cacheMode = WebSettings.LOAD_CACHE_ELSE_NETWORK
                    }

                    setOnTouchListener { v, event ->
                        when (event.actionMasked) {
                            MotionEvent.ACTION_DOWN,
                            MotionEvent.ACTION_POINTER_DOWN,
                            MotionEvent.ACTION_MOVE -> {
                                v.parent?.requestDisallowInterceptTouchEvent(true)
                            }
                            MotionEvent.ACTION_UP,
                            MotionEvent.ACTION_CANCEL -> {
                                v.parent?.requestDisallowInterceptTouchEvent(false)
                            }
                        }
                        false
                    }

                    val bridge = ShowroomJsBridge(
                        mainHandler = mainHandler,
                        onReady = {
                            engineReady = true
                            errorMessage = null
                            lastPushedLampKey = -1
                        },
                        onLoading = {
                            isModelLoading = true
                            errorMessage = null
                        },
                        onLoaded = {
                            isModelLoading = false
                            errorMessage = null
                            val l0 = latestLamp0
                            val l1 = latestLamp1
                            lastPushedLampKey = (if (l0) 1 else 0) or (if (l1) 2 else 0)
                            webViewRef?.evaluateJavascript("window.mahzSetKitLamps($l0, $l1);", null)
                        },
                        onError = { _, msg ->
                            isModelLoading = false
                            errorMessage = msg
                        }
                    )
                    addJavascriptInterface(bridge, "MahzBridge")

                    webChromeClient = WebChromeClient()
                    webViewClient = object : WebViewClient() {
                        override fun shouldInterceptRequest(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): WebResourceResponse? {
                            val url = request?.url ?: return null
                            if (url.host != SHOWROOM_HOST) return null
                            val rawPath = url.path ?: return null
                            if (!rawPath.startsWith("/assets/")) return null
                            val assetPath = rawPath.removePrefix("/assets/")
                            if (assetPath.contains("..")) return null

                            val bytes = ShowroomAssetCache.readBytes(appCtx, assetPath)
                            return if (bytes != null) {
                                val mime = guessAssetMimeType(assetPath)
                                val encoding = if (isTextMimeType(mime)) "UTF-8" else null
                                val headers = mapOf(
                                    "Access-Control-Allow-Origin" to "*",
                                    "Cache-Control" to "private, max-age=86400, immutable"
                                )
                                WebResourceResponse(
                                    mime,
                                    encoding,
                                    200,
                                    "OK",
                                    headers,
                                    ByteArrayInputStream(bytes)
                                )
                            } else {
                                WebResourceResponse(
                                    "text/plain",
                                    "UTF-8",
                                    404,
                                    "Not Found",
                                    emptyMap(),
                                    ByteArrayInputStream(ByteArray(0))
                                )
                            }
                        }
                    }

                    loadUrl(initialUrl)
                    webViewRef = this
                }
            }
        )

        // Sleek animated showroom skeleton while the 3D scene/model initializes
        AnimatedVisibility(
            visible = isModelLoading && errorMessage == null,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(340)),
            modifier = Modifier.fillMaxSize()
        ) {
            ShowroomLoadingSkeleton(isBike = isBike)
        }

        AnimatedVisibility(
            visible = !errorMessage.isNullOrBlank(),
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(99.dp),
                color = Color(0xDC1B0D12),
                border = BorderStroke(1.dp, StatusOffline.copy(alpha = 0.65f))
            ) {
                Text(
                    text = "خطا در بارگذاری مدل سه‌بعدی",
                    style = MaterialTheme.typography.labelSmall,
                    color = StatusOffline,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
    }

    LaunchedEffect(engineReady, isCompact) {
        val webView = webViewRef ?: return@LaunchedEffect
        if (!engineReady) return@LaunchedEffect
        webView.evaluateJavascript("window.mahzSetCompactMode && window.mahzSetCompactMode($isCompact);", null)
    }

    LaunchedEffect(
        engineReady,
        modelKey,
        paintKey,
        hasFog,
        signalColor,
        showroomLight.headMode,
        showroomLight.fogOn,
        showroomLight.brakeOn,
        showroomLight.reverseOn,
        showroomLight.driveOn,
        showroomLight.autoRotate,
        showroomLight.env,
        showroomLight.camera
    ) {
        val webView = webViewRef ?: return@LaunchedEffect
        if (!engineReady) return@LaunchedEffect
        val payload = JSONObject().apply {
            put("model", modelKey)
            put("paint", paintKey)
            put("signalColor", signalColor.id)
            put("headMode", showroomLight.headMode)
            put("fogOn", showroomLight.fogOn && hasFog)
            put("brakeOn", showroomLight.brakeOn)
            put("revOn", showroomLight.reverseOn)
            put("driveOn", showroomLight.driveOn)
            put("autoRotate", showroomLight.autoRotate)
            put("env", showroomLight.env.id)
            put("camera", showroomLight.camera.id)
            put("kitL", latestLamp0)
            put("kitR", latestLamp1)
        }.toString()
        webView.evaluateJavascript("window.mahzApplyState($payload);", null)
    }

    // Drive the 3D showroom directly from lamp0On/lamp1On (same single source of truth as the status chips)
    // synchronously on the exact frame Compose commits so there is zero divergence or dual-clock drift.
    SideEffect {
        val webView = webViewRef ?: return@SideEffect
        if (!engineReady) return@SideEffect
        val key = (if (lamp0On) 1 else 0) or (if (lamp1On) 2 else 0)
        if (key != lastPushedLampKey) {
            lastPushedLampKey = key
            webView.evaluateJavascript("window.mahzSetKitLamps($lamp0On, $lamp1On);", null)
        }
    }

    LaunchedEffect(engineReady, showroomLight.flashNonce) {
        val webView = webViewRef ?: return@LaunchedEffect
        if (!engineReady) return@LaunchedEffect
        if (showroomLight.flashNonce > lastHandledFlashNonce) {
            lastHandledFlashNonce = showroomLight.flashNonce
            webView.evaluateJavascript("window.mahzTriggerFlash();", null)
        }
    }

    LaunchedEffect(engineReady, showroomLight.welcomeShowNonce) {
        val webView = webViewRef ?: return@LaunchedEffect
        if (!engineReady) return@LaunchedEffect
        if (showroomLight.welcomeShowNonce > lastHandledShowNonce) {
            lastHandledShowNonce = showroomLight.welcomeShowNonce
            webView.evaluateJavascript("window.mahzTriggerShow();", null)
        }
    }

    DisposableEffect(lifecycleOwner, webViewRef) {
        val observer = LifecycleEventObserver { _, event ->
            val wv = webViewRef ?: return@LifecycleEventObserver
            when (event) {
                Lifecycle.Event.ON_PAUSE -> {
                    if (latestEngineReady) {
                        wv.evaluateJavascript("window.mahzSetPaused(true);", null)
                    }
                    wv.onPause()
                }
                Lifecycle.Event.ON_RESUME -> {
                    wv.onResume()
                    if (latestEngineReady) {
                        val l0 = latestLamp0
                        val l1 = latestLamp1
                        lastPushedLampKey = (if (l0) 1 else 0) or (if (l1) 2 else 0)
                        wv.evaluateJavascript(
                            "window.mahzApplyState && window.mahzApplyState({autoRotate:$latestAutoRotate,kitL:$l0,kitR:$l1});window.mahzSetKitLamps($l0,$l1);window.mahzSetPaused(false);",
                            null
                        )
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    DisposableEffect(Unit) {
        onDispose {
            webViewRef?.apply {
                stopLoading()
                removeJavascriptInterface("MahzBridge")
                destroy()
            }
            webViewRef = null
        }
    }
}

@Composable
private fun ShowroomLoadingSkeleton(isBike: Boolean) {
    val transition = rememberInfiniteTransition(label = "showroomSkeleton")
    val pulse by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(
            animation = tween(1150, easing = EaseInOut),
            repeatMode = RepeatMode.Reverse
        ),
        label = "skeletonPulse"
    )
    val sweep by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = EaseInOut),
            repeatMode = RepeatMode.Restart
        ),
        label = "skeletonSweep"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0A1220), Color(0xFF060A13), Color(0xFF050810))
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width * 0.5f
            val floorY = size.height * 0.71f
            val ringW = size.width * 0.76f
            val ringH = size.height * 0.22f

            // Ambient showroom horizon glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        LedCyan.copy(alpha = 0.14f * pulse),
                        LedAmber.copy(alpha = 0.05f * pulse),
                        Color.Transparent
                    ),
                    center = Offset(cx, size.height * 0.52f),
                    radius = size.maxDimension * 0.48f
                ),
                radius = size.maxDimension * 0.48f,
                center = Offset(cx, size.height * 0.52f)
            )

            // Turntable ellipse ring
            drawOval(
                color = LedCyan.copy(alpha = 0.26f * pulse),
                topLeft = Offset(cx - ringW / 2f, floorY - ringH / 2f),
                size = Size(ringW, ringH),
                style = Stroke(width = 1.6.dp.toPx())
            )
            drawOval(
                color = Color(0xFF1E2B42).copy(alpha = 0.35f),
                topLeft = Offset(cx - ringW * 0.36f, floorY - ringH * 0.32f),
                size = Size(ringW * 0.72f, ringH * 0.64f)
            )

            // Subtle vehicle rear silhouette placeholder
            if (!isBike) {
                val bodyW = size.width * 0.44f
                val bodyH = size.height * 0.24f
                val left = cx - bodyW / 2f
                val top = floorY - bodyH * 1.15f
                val path = Path().apply {
                    moveTo(left + bodyW * 0.04f, top + bodyH * 0.96f)
                    lineTo(left + bodyW * 0.02f, top + bodyH * 0.52f)
                    lineTo(left + bodyW * 0.14f, top + bodyH * 0.38f)
                    lineTo(left + bodyW * 0.24f, top + bodyH * 0.06f)
                    lineTo(left + bodyW * 0.76f, top + bodyH * 0.06f)
                    lineTo(left + bodyW * 0.86f, top + bodyH * 0.38f)
                    lineTo(left + bodyW * 0.98f, top + bodyH * 0.52f)
                    lineTo(left + bodyW * 0.96f, top + bodyH * 0.96f)
                    close()
                }
                drawPath(
                    path = path,
                    color = Color(0xFF131D30).copy(alpha = 0.72f)
                )
                drawPath(
                    path = path,
                    color = LedCyan.copy(alpha = 0.22f * pulse),
                    style = Stroke(width = 1.3.dp.toPx())
                )
                // Taillight shimmer bars
                val lampW = bodyW * 0.20f
                val lampH = bodyH * 0.13f
                val lampY = top + bodyH * 0.50f
                drawRoundRect(
                    color = StatusOffline.copy(alpha = 0.22f + 0.28f * pulse),
                    topLeft = Offset(left + bodyW * 0.08f, lampY),
                    size = Size(lampW, lampH),
                    cornerRadius = CornerRadius(6f, 6f)
                )
                drawRoundRect(
                    color = StatusOffline.copy(alpha = 0.22f + 0.28f * pulse),
                    topLeft = Offset(left + bodyW * 0.72f, lampY),
                    size = Size(lampW, lampH),
                    cornerRadius = CornerRadius(6f, 6f)
                )
            } else {
                val bikeW = size.width * 0.18f
                val bikeH = size.height * 0.32f
                drawRoundRect(
                    color = Color(0xFF131D30).copy(alpha = 0.75f),
                    topLeft = Offset(cx - bikeW / 2f, floorY - bikeH * 0.92f),
                    size = Size(bikeW, bikeH * 0.85f),
                    cornerRadius = CornerRadius(24f, 24f)
                )
                drawRoundRect(
                    color = LedAmber.copy(alpha = 0.28f * pulse),
                    topLeft = Offset(cx - bikeW / 2f, floorY - bikeH * 0.92f),
                    size = Size(bikeW, bikeH * 0.85f),
                    cornerRadius = CornerRadius(24f, 24f),
                    style = Stroke(width = 1.4.dp.toPx())
                )
            }

            // Soft horizontal scan shimmer
            val shimmerX = size.width * (0.15f + 0.70f * sweep)
            drawLine(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, LedCyan.copy(alpha = 0.18f), Color.Transparent)
                ),
                start = Offset(shimmerX, size.height * 0.18f),
                end = Offset(shimmerX, floorY + ringH * 0.3f),
                strokeWidth = 28.dp.toPx()
            )
        }

        Surface(
            shape = RoundedCornerShape(99.dp),
            color = Color(0xD90C121E),
            border = BorderStroke(1.dp, LedCyan.copy(alpha = 0.42f)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 12.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(14.dp),
                    strokeWidth = 2.dp,
                    color = LedCyan
                )
                Text(
                    text = "در حال آماده‌سازی نمایشگر سه‌بعدی…",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFE2E8F0),
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

private fun isTextMimeType(mime: String): Boolean =
    mime.startsWith("text/") ||
        mime == "application/javascript" ||
        mime == "application/json"

private fun guessAssetMimeType(path: String): String = when {
    path.endsWith(".html", ignoreCase = true) -> "text/html"
    path.endsWith(".js", ignoreCase = true) -> "application/javascript"
    path.endsWith(".mjs", ignoreCase = true) -> "application/javascript"
    path.endsWith(".glb", ignoreCase = true) -> "model/gltf-binary"
    path.endsWith(".bin", ignoreCase = true) -> "application/octet-stream"
    path.endsWith(".wasm", ignoreCase = true) -> "application/wasm"
    path.endsWith(".css", ignoreCase = true) -> "text/css"
    path.endsWith(".json", ignoreCase = true) -> "application/json"
    path.endsWith(".png", ignoreCase = true) -> "image/png"
    else -> "application/octet-stream"
}
