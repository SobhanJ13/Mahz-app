package com.example.ui.components

import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.net.Uri
import android.view.Surface
import android.view.TextureView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R

/**
 * Muted, looping background video + dark readability scrim for the Music tab.
 * Uses [TextureView] + [MediaPlayer] directly (no audio focus requested, volume pinned to 0f),
 * pauses automatically when the app enters the background, and cleans up on tab exit.
 */
@Composable
fun MusicVideoBackdrop(
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = enabled,
        enter = fadeIn(tween(260)),
        exit = fadeOut(tween(220)),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .testTag("music_background_video_layer")
        ) {
            MutedLoopingRawVideo(
                rawResId = R.raw.music_bg,
                enabled = enabled,
                modifier = Modifier.fillMaxSize()
            )
            // Multi-stop dark gradient scrim so foreground controls, lyrics/titles, and meters stay readable
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF050810).copy(alpha = 0.54f),
                                Color(0xFF070C16).copy(alpha = 0.66f),
                                Color(0xFF050810).copy(alpha = 0.80f)
                            )
                        )
                    )
            )
        }
    }
}

@Composable
private fun MutedLoopingRawVideo(
    rawResId: Int,
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var isForeground by remember(lifecycleOwner) {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }

    val controller = remember { BgVideoPlayerController() }
    val latestShouldPlay by rememberUpdatedState(enabled && isForeground)

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> isForeground = true
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> isForeground = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            controller.release()
        }
    }

    LaunchedEffect(latestShouldPlay) {
        controller.setShouldPlay(latestShouldPlay)
    }

    AndroidView(
        modifier = modifier,
        factory = { viewContext ->
            TextureView(viewContext).apply {
                isOpaque = false
                surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                    override fun onSurfaceTextureAvailable(
                        surfaceTexture: SurfaceTexture,
                        width: Int,
                        height: Int
                    ) {
                        controller.attachSurface(
                            textureView = this@apply,
                            surfaceTexture = surfaceTexture,
                            viewWidth = width,
                            viewHeight = height,
                            uri = Uri.parse("android.resource://${context.packageName}/$rawResId"),
                            context = context.applicationContext,
                            shouldPlayNow = latestShouldPlay
                        )
                    }

                    override fun onSurfaceTextureSizeChanged(
                        surfaceTexture: SurfaceTexture,
                        width: Int,
                        height: Int
                    ) {
                        controller.updateViewSize(this@apply, width, height)
                    }

                    override fun onSurfaceTextureDestroyed(surfaceTexture: SurfaceTexture): Boolean {
                        controller.release()
                        return true
                    }

                    override fun onSurfaceTextureUpdated(surfaceTexture: SurfaceTexture) = Unit
                }
            }
        }
    )
}

private class BgVideoPlayerController {
    private var mediaPlayer: MediaPlayer? = null
    private var surface: Surface? = null
    private var isPrepared: Boolean = false
    private var shouldPlay: Boolean = false
    private var videoWidth: Int = 0
    private var videoHeight: Int = 0
    private var viewWidth: Int = 0
    private var viewHeight: Int = 0

    fun attachSurface(
        textureView: TextureView,
        surfaceTexture: SurfaceTexture,
        viewWidth: Int,
        viewHeight: Int,
        uri: Uri,
        context: android.content.Context,
        shouldPlayNow: Boolean
    ) {
        release()
        this.viewWidth = viewWidth
        this.viewHeight = viewHeight
        this.shouldPlay = shouldPlayNow

        val createdSurface = Surface(surfaceTexture)
        surface = createdSurface

        runCatching {
            val mp = MediaPlayer()
            mediaPlayer = mp
            mp.setDataSource(context, uri)
            mp.setSurface(createdSurface)
            mp.isLooping = true
            mp.setVolume(0f, 0f)
            mp.setOnVideoSizeChangedListener { _, w, h ->
                videoWidth = w
                videoHeight = h
                applyCenterCropTransform(textureView)
            }
            mp.setOnPreparedListener { preparedMp ->
                isPrepared = true
                runCatching { preparedMp.setVolume(0f, 0f) }
                applyCenterCropTransform(textureView)
                syncPlaybackState()
            }
            mp.setOnErrorListener { _, _, _ ->
                isPrepared = false
                true
            }
            mp.prepareAsync()
        }.onFailure {
            release()
        }
    }

    fun updateViewSize(textureView: TextureView, width: Int, height: Int) {
        viewWidth = width
        viewHeight = height
        applyCenterCropTransform(textureView)
    }

    fun setShouldPlay(play: Boolean) {
        shouldPlay = play
        syncPlaybackState()
    }

    private fun syncPlaybackState() {
        val mp = mediaPlayer ?: return
        if (!isPrepared) return
        runCatching {
            mp.setVolume(0f, 0f)
            if (shouldPlay) {
                if (!mp.isPlaying) {
                    mp.start()
                }
            } else {
                if (mp.isPlaying) {
                    mp.pause()
                }
            }
        }
    }

    private fun applyCenterCropTransform(textureView: TextureView) {
        if (videoWidth <= 0 || videoHeight <= 0 || viewWidth <= 0 || viewHeight <= 0) return
        val vw = viewWidth.toFloat()
        val vh = viewHeight.toFloat()
        val viewRatio = vw / vh
        val videoRatio = videoWidth.toFloat() / videoHeight.toFloat()
        val scaleX: Float
        val scaleY: Float
        if (videoRatio > viewRatio) {
            scaleX = videoRatio / viewRatio
            scaleY = 1f
        } else {
            scaleX = 1f
            scaleY = viewRatio / videoRatio
        }
        val matrix = Matrix()
        matrix.setScale(scaleX, scaleY, vw / 2f, vh / 2f)
        textureView.setTransform(matrix)
    }

    fun release() {
        isPrepared = false
        videoWidth = 0
        videoHeight = 0
        mediaPlayer?.let { mp ->
            runCatching {
                if (mp.isPlaying) mp.stop()
            }
            runCatching { mp.setSurface(null) }
            runCatching { mp.release() }
        }
        mediaPlayer = null
        surface?.let { s ->
            runCatching { s.release() }
        }
        surface = null
    }
}
