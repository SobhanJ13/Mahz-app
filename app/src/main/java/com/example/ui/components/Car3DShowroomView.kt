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
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.model.BikeModel
import com.example.model.CarBodyColor
import com.example.model.CarModel
import com.example.model.ShowroomCamera
import com.example.model.ShowroomLightState
import com.example.model.SignalLamp
import com.example.model.SignalPosition
import com.example.model.TurnSignalColor
import com.example.ui.ActiveEffectPattern
import com.example.ui.LampVisualState
import com.example.ui.theme.LedCyan
import com.example.ui.theme.StatusOffline
import kotlinx.coroutines.flow.StateFlow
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
    // 24 MB cap (enough for Three.js bundle + all active car/bike models without eviction)
    private const val MAX_CACHE_BYTES = 24 * 1024 * 1024
    private const val MAX_SINGLE_ITEM_BYTES = 8 * 1024 * 1024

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
    signalPositions: Set<SignalPosition> = SignalPosition.ALL,
    signalLamps: Set<SignalLamp> = SignalLamp.fromPositions(signalPositions),
    lamp0On: Boolean,
    lamp1On: Boolean,
    showroomLight: ShowroomLightState,
    activeEffectPattern: ActiveEffectPattern? = null,
    isCompact: Boolean = true,
    lampStateFlow: StateFlow<LampVisualState>? = null,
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
            signalPositions = signalPositions,
            signalLamps = signalLamps,
            lamp0On = lamp0On,
            lamp1On = lamp1On,
            lampStateFlow = lampStateFlow,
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
    signalPositions: Set<SignalPosition> = SignalPosition.ALL,
    signalLamps: Set<SignalLamp> = SignalLamp.fromPositions(signalPositions),
    lamp0On: Boolean,
    lamp1On: Boolean,
    showroomLight: ShowroomLightState,
    activeEffectPattern: ActiveEffectPattern? = null,
    isCompact: Boolean = true,
    lampStateFlow: StateFlow<LampVisualState>? = null,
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
            signalPositions = signalPositions,
            signalLamps = signalLamps,
            lamp0On = lamp0On,
            lamp1On = lamp1On,
            lampStateFlow = lampStateFlow,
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
    signalPositions: Set<SignalPosition> = SignalPosition.ALL,
    signalLamps: Set<SignalLamp> = SignalLamp.fromPositions(signalPositions),
    lamp0On: Boolean,
    lamp1On: Boolean,
    lampStateFlow: StateFlow<LampVisualState>? = null,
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

    val initialLamps = lampStateFlow?.value
    val effectiveLamp0 = initialLamps?.lamp0On ?: lamp0On
    val effectiveLamp1 = initialLamps?.lamp1On ?: lamp1On

    val latestEngineReady by rememberUpdatedState(engineReady)
    val latestLamp0 by rememberUpdatedState(effectiveLamp0)
    val latestLamp1 by rememberUpdatedState(effectiveLamp1)
    val latestAutoRotate by rememberUpdatedState(showroomLight.autoRotate)
    val sigFrontL = SignalLamp.FRONT_LEFT in signalLamps
    val sigFrontR = SignalLamp.FRONT_RIGHT in signalLamps
    val sigFenderL = !isBike && (SignalLamp.FENDER_LEFT in signalLamps)
    val sigFenderR = !isBike && (SignalLamp.FENDER_RIGHT in signalLamps)
    val sigMirrorL = !isBike && (SignalLamp.MIRROR_LEFT in signalLamps)
    val sigMirrorR = !isBike && (SignalLamp.MIRROR_RIGHT in signalLamps)
    val sigRearL = SignalLamp.REAR_LEFT in signalLamps
    val sigRearR = SignalLamp.REAR_RIGHT in signalLamps
    val latestSigFrontL by rememberUpdatedState(sigFrontL)
    val latestSigFrontR by rememberUpdatedState(sigFrontR)
    val latestSigFenderL by rememberUpdatedState(sigFenderL)
    val latestSigFenderR by rememberUpdatedState(sigFenderR)
    val latestSigMirrorL by rememberUpdatedState(sigMirrorL)
    val latestSigMirrorR by rememberUpdatedState(sigMirrorR)
    val latestSigRearL by rememberUpdatedState(sigRearL)
    val latestSigRearR by rememberUpdatedState(sigRearR)
    val latestShowGuides by rememberUpdatedState(showroomLight.showGuides)

    // Match the exact state already loaded via initialUrl + JS defaults so engineReady skips a redundant IPC call
    val initialMatchesDefaults = remember {
        showroomLight.headMode == 1 &&
            !showroomLight.fogOn &&
            !showroomLight.brakeOn &&
            !showroomLight.reverseOn &&
            !showroomLight.driveOn &&
            showroomLight.camera == ShowroomCamera.REAR_HERO
    }
    var lastPushedLampKey by remember {
        mutableIntStateOf(
            if (initialMatchesDefaults) {
                (if (effectiveLamp0) 1 else 0) or (if (effectiveLamp1) 2 else 0)
            } else {
                -1
            }
        )
    }
    var lastAppliedPayload by remember {
        mutableStateOf<String?>(
            if (initialMatchesDefaults) {
                JSONObject().apply {
                    put("model", modelKey)
                    put("paint", paintKey)
                    put("signalColor", signalColor.id)
                    put("sigFrontL", sigFrontL)
                    put("sigFrontR", sigFrontR)
                    put("sigFenderL", sigFenderL)
                    put("sigFenderR", sigFenderR)
                    put("sigMirrorL", sigMirrorL)
                    put("sigMirrorR", sigMirrorR)
                    put("sigRearL", sigRearL)
                    put("sigRearR", sigRearR)
                    put("headMode", showroomLight.headMode)
                    put("fogOn", false)
                    put("brakeOn", false)
                    put("revOn", false)
                    put("driveOn", false)
                    put("autoRotate", showroomLight.autoRotate)
                    put("showGuides", showroomLight.showGuides)
                    put("env", showroomLight.env.id)
                    put("camera", showroomLight.camera.id)
                }.toString()
            } else {
                null
            }
        )
    }

    // Build initial URL with query params so the WebView starts fetching the GLB immediately
    val initialUrl = remember(entryUrl) {
        Uri.parse(entryUrl).buildUpon()
            .appendQueryParameter("model", modelKey)
            .appendQueryParameter("paint", paintKey)
            .appendQueryParameter("signalColor", signalColor.id)
            .appendQueryParameter("sigFrontL", if (sigFrontL) "1" else "0")
            .appendQueryParameter("sigFrontR", if (sigFrontR) "1" else "0")
            .appendQueryParameter("sigFenderL", if (sigFenderL) "1" else "0")
            .appendQueryParameter("sigFenderR", if (sigFenderR) "1" else "0")
            .appendQueryParameter("sigMirrorL", if (sigMirrorL) "1" else "0")
            .appendQueryParameter("sigMirrorR", if (sigMirrorR) "1" else "0")
            .appendQueryParameter("sigRearL", if (sigRearL) "1" else "0")
            .appendQueryParameter("sigRearR", if (sigRearR) "1" else "0")
            .appendQueryParameter("env", showroomLight.env.id)
            .appendQueryParameter("kitL", if (effectiveLamp0) "1" else "0")
            .appendQueryParameter("kitR", if (effectiveLamp1) "1" else "0")
            .appendQueryParameter("autoRotate", if (showroomLight.autoRotate) "1" else "0")
            .appendQueryParameter("showGuides", if (showroomLight.showGuides) "1" else "0")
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
                        cacheMode = WebSettings.LOAD_NO_CACHE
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
                            lastPushedLampKey = (if (latestLamp0) 1 else 0) or (if (latestLamp1) 2 else 0)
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
                            val key = (if (l0) 1 else 0) or (if (l1) 2 else 0)
                            if (key != lastPushedLampKey) {
                                lastPushedLampKey = key
                                webViewRef?.evaluateJavascript(KIT_LAMP_JS[key], null)
                            }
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
                                    "Cache-Control" to "no-store"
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

        // Lightweight static placeholder while the 3D scene/model initializes, removed immediately on load
        if (isModelLoading && errorMessage == null) {
            ShowroomLoadingSkeleton()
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
        sigFrontL,
        sigFrontR,
        sigFenderL,
        sigFenderR,
        sigMirrorL,
        sigMirrorR,
        sigRearL,
        sigRearR,
        showroomLight.headMode,
        showroomLight.fogOn,
        showroomLight.brakeOn,
        showroomLight.reverseOn,
        showroomLight.driveOn,
        showroomLight.autoRotate,
        showroomLight.showGuides,
        showroomLight.env,
        showroomLight.camera
    ) {
        val webView = webViewRef ?: return@LaunchedEffect
        if (!engineReady) return@LaunchedEffect
        val l0 = latestLamp0
        val l1 = latestLamp1
        val stateJson = JSONObject().apply {
            put("model", modelKey)
            put("paint", paintKey)
            put("signalColor", signalColor.id)
            put("sigFrontL", sigFrontL)
            put("sigFrontR", sigFrontR)
            put("sigFenderL", sigFenderL)
            put("sigFenderR", sigFenderR)
            put("sigMirrorL", sigMirrorL)
            put("sigMirrorR", sigMirrorR)
            put("sigRearL", sigRearL)
            put("sigRearR", sigRearR)
            put("headMode", showroomLight.headMode)
            put("fogOn", showroomLight.fogOn && hasFog)
            put("brakeOn", showroomLight.brakeOn)
            put("revOn", showroomLight.reverseOn)
            put("driveOn", showroomLight.driveOn)
            put("autoRotate", showroomLight.autoRotate)
            put("showGuides", showroomLight.showGuides)
            put("env", showroomLight.env.id)
            put("camera", showroomLight.camera.id)
        }.toString()
        if (lastAppliedPayload == stateJson) return@LaunchedEffect
        lastAppliedPayload = stateJson
        lastPushedLampKey = (if (l0) 1 else 0) or (if (l1) 2 else 0)
        val payload = JSONObject(stateJson).apply {
            put("kitL", l0)
            put("kitR", l1)
        }.toString()
        webView.evaluateJavascript("window.mahzApplyState($payload);", null)
    }

    LaunchedEffect(engineReady, lampStateFlow) {
        val flow = lampStateFlow ?: return@LaunchedEffect
        val webView = webViewRef ?: return@LaunchedEffect
        if (!engineReady) return@LaunchedEffect
        flow.collect { lamps ->
            val key = (if (lamps.lamp0On) 1 else 0) or (if (lamps.lamp1On) 2 else 0)
            if (key != lastPushedLampKey) {
                lastPushedLampKey = key
                webView.evaluateJavascript(KIT_LAMP_JS[key], null)
            }
        }
    }

    // Drive the 3D showroom directly from lamp0On/lamp1On (same single source of truth as the status chips)
    // synchronously on the exact frame Compose commits so there is zero divergence or dual-clock drift.
    if (lampStateFlow == null) {
        SideEffect {
            val webView = webViewRef ?: return@SideEffect
            if (!engineReady) return@SideEffect
            val key = (if (lamp0On) 1 else 0) or (if (lamp1On) 2 else 0)
            if (key != lastPushedLampKey) {
                lastPushedLampKey = key
                webView.evaluateJavascript(KIT_LAMP_JS[key], null)
            }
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
                            "window.mahzClearEffectPattern&&window.mahzClearEffectPattern();window.mahzApplyState&&window.mahzApplyState({autoRotate:$latestAutoRotate,showGuides:$latestShowGuides,sigFrontL:$latestSigFrontL,sigFrontR:$latestSigFrontR,sigFenderL:$latestSigFenderL,sigFenderR:$latestSigFenderR,sigMirrorL:$latestSigMirrorL,sigMirrorR:$latestSigMirrorR,sigRearL:$latestSigRearL,sigRearR:$latestSigRearR,kitL:$l0,kitR:$l1});window.mahzSetPaused(false);",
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
private fun ShowroomLoadingSkeleton() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0A1220), Color(0xFF060A13), Color(0xFF050810))
                )
            )
    ) {
        Surface(
            shape = RoundedCornerShape(99.dp),
            color = Color(0xD90C121E),
            border = BorderStroke(1.dp, LedCyan.copy(alpha = 0.35f)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 12.dp)
        ) {
            Text(
                text = "در حال آماده‌سازی نمایشگر سه‌بعدی…",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFFE2E8F0),
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            )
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

private val KIT_LAMP_JS = arrayOf(
    "window.mahzSetKitLamps(false,false);",
    "window.mahzSetKitLamps(true,false);",
    "window.mahzSetKitLamps(false,true);",
    "window.mahzSetKitLamps(true,true);"
)
