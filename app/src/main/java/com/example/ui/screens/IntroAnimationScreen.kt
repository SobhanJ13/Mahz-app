package com.example.ui.screens

import android.annotation.SuppressLint
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.components.ShowroomAssetCache
import java.io.ByteArrayInputStream
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val INTRO_HOST = "appassets.androidplatform.net"
private const val INTRO_ENTRY_URL = "https://$INTRO_HOST/assets/intro/index.html"

private class IntroJsBridge(
    private val mainHandler: Handler,
    private val onDone: () -> Unit
) {
    private val called = AtomicBoolean(false)

    @JavascriptInterface
    fun done() {
        if (called.compareAndSet(false, true)) {
            mainHandler.post { onDone() }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun IntroAnimationScreen(
    onFinished: () -> Unit
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    val latestOnFinished by rememberUpdatedState(onFinished)
    val finishedOnce = remember { AtomicBoolean(false) }

    val statusBarTopDp = WindowInsets.statusBars.asPaddingValues().calculateTopPadding().value
    val initialUrl = remember(statusBarTopDp) {
        Uri.parse(INTRO_ENTRY_URL).buildUpon()
            .appendQueryParameter("insetTop", statusBarTopDp.toInt().toString())
            .build()
            .toString()
    }

    val context = LocalContext.current
    val appCtx = remember(context) { context.applicationContext }
    val introAssetCache = remember { ConcurrentHashMap<String, ByteArray>() }

    LaunchedEffect(appCtx) {
        withContext(Dispatchers.IO) {
            listOf(
                "intro/index.html",
                "intro/models/head.glb",
                "intro/models/body.glb"
            ).forEach { path ->
                launch {
                    if (!introAssetCache.containsKey(path)) {
                        runCatching {
                            appCtx.assets.open(path).use { it.readBytes() }
                        }.getOrNull()?.let { introAssetCache.putIfAbsent(path, it) }
                    }
                }
            }
            listOf(
                "showroom/three/three.min.js",
                "showroom/three/GLTFLoader.js",
                "showroom/three/meshopt_decoder.js",
                "showroom/three/CopyShader.js",
                "showroom/three/LuminosityHighPassShader.js",
                "showroom/three/EffectComposer.js",
                "showroom/three/RenderPass.js",
                "showroom/three/ShaderPass.js",
                "showroom/three/UnrealBloomPass.js",
                "showroom/models/pars.glb",
                "showroom/models/saipa.glb"
            ).forEach { path ->
                launch {
                    ShowroomAssetCache.readBytes(appCtx, path)
                }
            }
        }
    }

    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    fun finishOnce(alreadyStoppedInJs: Boolean = false) {
        if (finishedOnce.compareAndSet(false, true)) {
            val wv = webViewRef
            if (alreadyStoppedInJs || wv == null) {
                latestOnFinished()
            } else {
                var notified = false
                val trigger = {
                    if (!notified) {
                        notified = true
                        latestOnFinished()
                    }
                }
                mainHandler.postDelayed(trigger, 120L)
                runCatching {
                    wv.evaluateJavascript("window.mahzStopIntro && window.mahzStopIntro();") {
                        mainHandler.removeCallbacks(trigger)
                        trigger()
                    }
                }.onFailure {
                    mainHandler.removeCallbacks(trigger)
                    trigger()
                }
            }
        }
    }

    BackHandler {
        finishOnce(alreadyStoppedInJs = false)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .testTag("intro_animation_screen")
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
                    setBackgroundColor(AndroidColor.BLACK)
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
                        useWideViewPort = false
                        loadWithOverviewMode = false
                        cacheMode = WebSettings.LOAD_CACHE_ELSE_NETWORK
                    }

                    val bridge = IntroJsBridge(
                        mainHandler = mainHandler,
                        onDone = { finishOnce(alreadyStoppedInJs = true) }
                    )
                    addJavascriptInterface(bridge, "MahzApp")

                    webChromeClient = WebChromeClient()
                    webViewClient = object : WebViewClient() {
                        override fun shouldInterceptRequest(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): WebResourceResponse? {
                            val url = request?.url ?: return null
                            if (url.host != INTRO_HOST) return null
                            val rawPath = url.path ?: return null
                            if (!rawPath.startsWith("/assets/")) return null
                            val assetPath = rawPath.removePrefix("/assets/")
                            if (assetPath.contains("..") ||
                                (!assetPath.startsWith("intro/") && !assetPath.startsWith("showroom/"))
                            ) {
                                return null
                            }

                            val stream = if (assetPath.startsWith("showroom/")) {
                                ShowroomAssetCache.readBytes(appCtx, assetPath)?.let {
                                    ByteArrayInputStream(it)
                                }
                            } else {
                                introAssetCache[assetPath]?.let {
                                    ByteArrayInputStream(it)
                                } ?: runCatching {
                                    appCtx.assets.open(assetPath).use { it.readBytes() }
                                }.getOrNull()?.let { bytes ->
                                    if (bytes.size <= 4 * 1024 * 1024) {
                                        introAssetCache.putIfAbsent(assetPath, bytes)
                                    }
                                    ByteArrayInputStream(bytes)
                                }
                            }

                            return if (stream != null) {
                                val mime = guessIntroMimeType(assetPath)
                                val encoding = if (isIntroTextMime(mime)) "UTF-8" else null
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
    }

    DisposableEffect(lifecycleOwner, webViewRef) {
        val wv = webViewRef
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> {
                    wv?.evaluateJavascript("window.mahzPauseIntro && window.mahzPauseIntro();", null)
                    wv?.onPause()
                }
                Lifecycle.Event.ON_RESUME -> {
                    wv?.onResume()
                    wv?.evaluateJavascript("window.mahzResumeIntro && window.mahzResumeIntro();", null)
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            introAssetCache.clear()
            webViewRef?.let { wv ->
                runCatching {
                    wv.evaluateJavascript("window.mahzStopIntro && window.mahzStopIntro();", null)
                    wv.removeJavascriptInterface("MahzApp")
                    wv.onPause()
                    wv.stopLoading()
                    wv.loadUrl("about:blank")
                    wv.clearHistory()
                    (wv.parent as? ViewGroup)?.removeView(wv)
                    wv.destroy()
                }
            }
            webViewRef = null
        }
    }
}

private fun isIntroTextMime(mime: String): Boolean =
    mime.startsWith("text/") ||
        mime == "application/javascript" ||
        mime == "application/json"

private fun guessIntroMimeType(path: String): String = when {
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
