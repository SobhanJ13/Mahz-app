package com.example.ui.components

import android.annotation.SuppressLint
import android.graphics.Color as AndroidColor
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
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
import com.example.ui.theme.LedCyan
import com.example.ui.theme.StatusOffline
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.ByteArrayInputStream
import java.util.zip.GZIPInputStream

private const val SHOWROOM_HOST = "appassets.androidplatform.net"
private const val SHOWROOM_ENTRY_URL = "https://$SHOWROOM_HOST/assets/showroom/index.html"
private const val BIKE_SHOWROOM_ENTRY_URL = "https://$SHOWROOM_HOST/assets/showroom/bikes.html"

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

    val latestLamp0 by rememberUpdatedState(lamp0On)
    val latestLamp1 by rememberUpdatedState(lamp1On)
    val latestAutoRotate by rememberUpdatedState(showroomLight.autoRotate)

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
                        cacheMode = WebSettings.LOAD_DEFAULT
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
                        },
                        onLoading = {
                            isModelLoading = true
                            errorMessage = null
                        },
                        onLoaded = {
                            isModelLoading = false
                            errorMessage = null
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

                            return runCatching {
                                val stream = if (assetPath.equals("showroom/models/sh150.bin", ignoreCase = true)) {
                                    runCatching {
                                        BufferedInputStream(appCtx.assets.open("showroom/models/sh150.bin"), 65536)
                                    }.getOrElse {
                                        BufferedInputStream(
                                            GZIPInputStream(BufferedInputStream(appCtx.assets.open("showroom/models/sh150.bin.gz"), 32768)),
                                            65536
                                        )
                                    }
                                } else {
                                    BufferedInputStream(appCtx.assets.open(assetPath), 65536)
                                }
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
                                    stream
                                )
                            }.getOrElse {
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

                    loadUrl(entryUrl)
                    webViewRef = this
                }
            }
        )

        AnimatedVisibility(
            visible = isModelLoading && errorMessage == null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(99.dp),
                color = Color(0xD60C121E),
                border = BorderStroke(1.dp, LedCyan.copy(alpha = 0.45f))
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
                        text = "در حال بارگذاری مدل سه‌بعدی…",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFE2E8F0),
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = !errorMessage.isNullOrBlank(),
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 10.dp)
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

    LaunchedEffect(engineReady, activeEffectPattern?.id) {
        val webView = webViewRef ?: return@LaunchedEffect
        if (!engineReady) return@LaunchedEffect
        val pat = activeEffectPattern
        if (pat != null) {
            val arr = JSONArray()
            pat.steps.forEach { step ->
                val obj = JSONObject()
                obj.put("c0", step.ch0)
                obj.put("c1", step.ch1)
                obj.put("d", step.scaledDurationMs(pat.speedMultiplier))
                arr.put(obj)
            }
            val elapsedMs = (SystemClock.elapsedRealtime() - pat.originElapsedMs).coerceAtLeast(0L)
            webView.evaluateJavascript("window.mahzSetEffectPattern($arr, $elapsedMs);", null)
        } else {
            webView.evaluateJavascript("window.mahzClearEffectPattern();window.mahzSetKitLamps($latestLamp0, $latestLamp1);", null)
        }
    }

    LaunchedEffect(engineReady, lamp0On, lamp1On, activeEffectPattern == null) {
        val webView = webViewRef ?: return@LaunchedEffect
        if (!engineReady || activeEffectPattern != null) return@LaunchedEffect
        webView.evaluateJavascript("window.mahzSetKitLamps($lamp0On, $lamp1On);", null)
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
                    if (engineReady) {
                        wv.evaluateJavascript("window.mahzSetPaused(true);", null)
                    }
                    wv.onPause()
                }
                Lifecycle.Event.ON_RESUME -> {
                    wv.onResume()
                    if (engineReady) {
                        wv.evaluateJavascript(
                            "window.mahzApplyState && window.mahzApplyState({autoRotate:$latestAutoRotate});window.mahzSetPaused(false);",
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
