package com.example.audio

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.audiofx.Visualizer
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.os.SystemClock
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.model.AudioTrackItem
import com.example.model.ChoreoPattern
import com.example.model.MusicEnergyPhase
import com.example.model.MusicSettings
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max

data class MusicPlaybackState(
    val isPlaying: Boolean = false,
    val currentPositionMs: Long = 0L,
    val durationMs: Long = 0L,
    val spectrumBars: List<Float> = List(24) { 0f },
    val bassLevel: Float = 0f,
    val midLevel: Float = 0f,
    val trebleLevel: Float = 0f,
    val usingLiveVisualizer: Boolean = false,
    val usingPreAnalysis: Boolean = false,
    val detectedBpm: Int = 0,
    val beatConfidence: Float = 0f,
    val energyPhase: MusicEnergyPhase = MusicEnergyPhase.QUIET,
    val activePattern: ChoreoPattern = ChoreoPattern.IDLE,
    val beatInBar: Int = 0,
    val beatFlashPulse: Float = 0f,
    val lamp0Active: Boolean = false,
    val lamp1Active: Boolean = false,
    val normalizedEnergy: Float = 0f
)

class MusicSyncEngine(
    private val context: Context,
    private val scope: CoroutineScope,
    private val onLampStateChanged: (ch0: Boolean, ch1: Boolean) -> Unit,
    private val onTrackEnded: () -> Unit,
    private val onError: (String) -> Unit = {},
    private val onAudioFocusLostPause: () -> Unit = {}
) {
    @Volatile
    private var mediaPlayer: MediaPlayer? = null
    private var visualizer: Visualizer? = null
    private var tickerJob: Job? = null
    private var wavEnvelopeJob: Job? = null
    private var pulseFlushJob: Job? = null
    private var prepareJob: Job? = null
    @Volatile
    private var repeatFallbackJob: Job? = null
    @Volatile
    private var playRequestToken: Long = 0L
    private val playerLock = Any()
    private val zeroSpectrumBars: List<Float> = List(24) { 0f }

    private val transitionWakeLock: PowerManager.WakeLock? by lazy {
        runCatching {
            val pm = context.applicationContext.getSystemService(Context.POWER_SERVICE) as? PowerManager
            pm?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "mahz:music_transition_wake_lock")?.apply {
                setReferenceCounted(false)
            }
        }.getOrNull()
    }

    @Volatile
    private var currentSettings = MusicSettings()
    @Volatile
    private var currentTrack: AudioTrackItem? = null

    private val _state = MutableStateFlow(MusicPlaybackState())
    val state: StateFlow<MusicPlaybackState> = _state.asStateFlow()

    private val smartEngine = SmartRhythmEngine()
    private val smartLock = Any()
    private val posLock = Any()

    // FFT & WAV previous frame tracking for clean transient flux calculation
    private var prevSpectrum = FloatArray(512)
    private var prevWavBass = 0f
    private var prevWavMid = 0f
    private var prevWavHigh = 0f
    private var prevWavLeft = 0f
    private var prevWavRight = 0f
    private val lampActive = BooleanArray(2)

    // Pre-parsed WAV samples if playing local demo WAV or WAV file
    @Volatile
    private var wavPcmSamples: ShortArray? = null
    @Volatile
    private var wavSampleRate: Int = 22050
    @Volatile
    private var wavChannels: Int = 2

    // Pre-analyzed offline audio map & dynamic ESP-07 Wi-Fi latency lookahead
    @Volatile
    private var activeAnalysisMap: TrackAnalysisMap? = null
    @Volatile
    private var activeTrackUriStr: String? = null
    @Volatile
    private var lookaheadOffsetMs: Long = 0L

    // High-resolution monotonic clock anchor to eliminate coarse MediaPlayer.currentPosition steps
    @Volatile
    private var clockAnchorTrackMs: Long = 0L
    @Volatile
    private var clockAnchorElapsedMs: Long = -1L

    @Volatile
    private var lastFftCallbackMs: Long = 0L

    @Volatile
    private var lastNonZeroFftMs: Long = 0L

    @Volatile
    private var lastUiUpdateMs: Long = 0L

    @Volatile
    private var lastSampledPosMs: Long = 0L

    @Volatile
    private var isPrepared: Boolean = false

    @Volatile
    private var pendingRepeatSeekRestart: Boolean = false

    @Volatile
    private var loopingWasEnabledOnPlayer: Boolean = false

    @Volatile
    private var ghostAdvanceTriggered: Boolean = false

    @Volatile
    private var lastManualSeekElapsedMs: Long = 0L

    @Volatile
    private var hasAudioFocus: Boolean = false

    @Volatile
    private var resumeOnAudioFocusGain: Boolean = false

    @Volatile
    private var noisyReceiverRegistered: Boolean = false

    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private val mediaAudioAttributes: AudioAttributes by lazy {
        AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()
    }
    private var audioFocusRequestObj: AudioFocusRequest? = null

    private val becomingNoisyReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            if (intent?.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY && _state.value.isPlaying) {
                pause()
                scope.launch(Dispatchers.Main.immediate) {
                    onAudioFocusLostPause()
                }
            }
        }
    }

    private val audioFocusListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
        when (focusChange) {
            AudioManager.AUDIOFOCUS_LOSS -> {
                resumeOnAudioFocusGain = false
                hasAudioFocus = false
                pause()
                scope.launch(Dispatchers.Main.immediate) {
                    onAudioFocusLostPause()
                }
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                val mp = mediaPlayer
                if (mp != null && runCatching { mp.isPlaying }.getOrDefault(false)) {
                    resumeOnAudioFocusGain = true
                    runCatching { mp.pause() }
                    runCatching { visualizer?.enabled = false }
                    clockAnchorElapsedMs = -1L
                    _state.value = _state.value.copy(
                        isPlaying = false,
                        lamp0Active = false,
                        lamp1Active = false,
                        activePattern = ChoreoPattern.IDLE
                    )
                    setLampsIfChanged(false, false, forceEmit = true)
                }
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                runCatching { mediaPlayer?.setVolume(0.25f, 0.25f) }
            }
            AudioManager.AUDIOFOCUS_GAIN -> {
                hasAudioFocus = true
                val mp = mediaPlayer
                if (mp != null) {
                    runCatching { mp.setVolume(1.0f, 1.0f) }
                    if (resumeOnAudioFocusGain && isPrepared) {
                        resumeOnAudioFocusGain = false
                        runCatching {
                            resetClockAnchor(runCatching { mp.currentPosition.toLong() }.getOrDefault(0L))
                            lastFftCallbackMs = SystemClock.elapsedRealtime()
                            applyLoopingMode(mp)
                            mp.start()
                            runCatching { visualizer?.enabled = true }
                            _state.value = _state.value.copy(isPlaying = true)
                        }
                    }
                }
            }
        }
    }

    private companion object {
        const val UI_UPDATE_INTERVAL_MS = 33L
        const val ANALYSIS_LOOP_DELAY_MS = 12L
        const val TRANSITION_WAKE_LOCK_TIMEOUT_MS = 5000L
        const val REPEAT_SEEK_FALLBACK_DELAY_MS = 600L
        const val MANUAL_SEEK_GUARD_MS = 1500L
    }

    private fun requestAudioFocus(): Boolean {
        val am = audioManager ?: return true
        if (hasAudioFocus) return true
        val granted = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = audioFocusRequestObj ?: AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                    .setAudioAttributes(mediaAudioAttributes)
                    .setAcceptsDelayedFocusGain(true)
                    .setWillPauseWhenDucked(false)
                    .setOnAudioFocusChangeListener(audioFocusListener)
                    .build().also { audioFocusRequestObj = it }
                am.requestAudioFocus(req) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
            } else {
                @Suppress("DEPRECATION")
                am.requestAudioFocus(
                    audioFocusListener,
                    AudioManager.STREAM_MUSIC,
                    AudioManager.AUDIOFOCUS_GAIN
                ) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
            }
        }.getOrDefault(true)
        hasAudioFocus = granted
        return granted
    }

    private fun abandonAudioFocus() {
        resumeOnAudioFocusGain = false
        if (!hasAudioFocus) return
        val am = audioManager ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                audioFocusRequestObj?.let { am.abandonAudioFocusRequest(it) }
            } else {
                @Suppress("DEPRECATION")
                am.abandonAudioFocus(audioFocusListener)
            }
        }
        hasAudioFocus = false
    }

    private fun registerBecomingNoisy() {
        if (noisyReceiverRegistered) return
        runCatching {
            ContextCompat.registerReceiver(
                appContext,
                becomingNoisyReceiver,
                IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY),
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
            noisyReceiverRegistered = true
        }
    }

    private fun unregisterBecomingNoisy() {
        if (!noisyReceiverRegistered) return
        runCatching {
            appContext.unregisterReceiver(becomingNoisyReceiver)
        }
        noisyReceiverRegistered = false
    }

    private fun acquireTransitionWakeLock() {
        runCatching {
            transitionWakeLock?.acquire(TRANSITION_WAKE_LOCK_TIMEOUT_MS)
        }
    }

    private fun releaseTransitionWakeLock() {
        runCatching {
            if (transitionWakeLock?.isHeld == true) {
                transitionWakeLock?.release()
            }
        }
    }

    private fun cancelRepeatFallback() {
        repeatFallbackJob?.cancel()
        repeatFallbackJob = null
    }

    private fun dispatchTrackEnded() {
        scope.launch(Dispatchers.Main.immediate) {
            onTrackEnded()
        }
    }

    private fun applyLoopingMode(mp: MediaPlayer?) {
        if (mp == null || !isPrepared) return
        val desired = currentSettings.repeatOne
        runCatching {
            if (mp.isLooping != desired) {
                mp.isLooping = desired
            }
            if (desired) {
                loopingWasEnabledOnPlayer = true
            }
        }
    }

    fun updateSettings(settings: MusicSettings) {
        val wasRepeat = currentSettings.repeatOne
        currentSettings = settings
        if (wasRepeat && !settings.repeatOne) {
            cancelRepeatFallback()
            pendingRepeatSeekRestart = false
            releaseTransitionWakeLock()
        }
        applyLoopingMode(mediaPlayer)
    }

    /**
     * Adjusts how far ahead the pre-analyzed map looks so physical ESP-07 lamps hit on the speaker
     * beat. In demo mode (local preview only), offset is 0ms so lights match the phone audio tightly.
     */
    fun updateLookaheadLatencyMs(latencyMs: Long?, isDemo: Boolean = false) {
        lookaheadOffsetMs = when {
            isDemo -> 0L
            latencyMs != null && latencyMs > 0L -> (latencyMs / 2L + 8L).coerceIn(14L, 95L)
            else -> 18L
        }
    }

    private fun resetClockAnchor(positionMs: Long = 0L) {
        clockAnchorTrackMs = positionMs.coerceAtLeast(0L)
        clockAnchorElapsedMs = SystemClock.elapsedRealtime()
    }

    private fun handleLoopWrapIfDetected(reportedMs: Long) {
        if (pendingRepeatSeekRestart || !isPrepared) return
        val durationMs = _state.value.durationMs
        var wrappedForRepeat = false
        var ghostWrapForNext = false
        synchronized(posLock) {
            val prev = lastSampledPosMs
            lastSampledPosMs = reportedMs
            if (currentSettings.repeatOne && prev > 1500L && reportedMs + 1000L < prev) {
                wrappedForRepeat = true
            } else if (!currentSettings.repeatOne && loopingWasEnabledOnPlayer && !ghostAdvanceTriggered) {
                val sinceManualSeek = SystemClock.elapsedRealtime() - lastManualSeekElapsedMs
                if (sinceManualSeek > MANUAL_SEEK_GUARD_MS &&
                    durationMs > 2000L &&
                    prev >= durationMs - 2500L &&
                    reportedMs < 1500L
                ) {
                    ghostAdvanceTriggered = true
                    ghostWrapForNext = true
                }
            }
        }
        if (wrappedForRepeat) {
            resetClockAnchor(reportedMs)
            resetAnalysisBuffers()
            activeAnalysisMap?.let { map ->
                synchronized(smartLock) {
                    smartEngine.setTrackHints(map.globalBpm, map.dropTimesMs)
                }
            }
        } else if (ghostWrapForNext) {
            // NuPlayer may still wrap silently after repeatOne was toggled OFF near EOF.
            acquireTransitionWakeLock()
            resetAnalysisBuffers()
            _state.value = MusicPlaybackState(isPlaying = false)
            setLampsIfChanged(false, false, forceEmit = true)
            dispatchTrackEnded()
        }
    }

    private fun sampleSmoothPositionMs(mp: MediaPlayer): Long {
        val reportedMs = runCatching { mp.currentPosition.toLong() }.getOrDefault(0L)
        handleLoopWrapIfDetected(reportedMs)
        val now = SystemClock.elapsedRealtime()
        val anchorElapsed = clockAnchorElapsedMs
        if (anchorElapsed < 0L) {
            clockAnchorTrackMs = reportedMs
            clockAnchorElapsedMs = now
            return reportedMs
        }
        val predictedMs = clockAnchorTrackMs + (now - anchorElapsed).coerceAtLeast(0L)
        val driftMs = reportedMs - predictedMs
        return if (abs(driftMs) > 35L) {
            // Re-anchor cleanly on seek, loop wrap, buffer stall, or startup
            clockAnchorTrackMs = reportedMs
            clockAnchorElapsedMs = now
            reportedMs
        } else {
            // Gently pull monotonic clock toward MediaPlayer without jittery backwards jumps
            val corrected = predictedMs + (driftMs / 4L)
            clockAnchorTrackMs = corrected.coerceAtLeast(0L)
            clockAnchorElapsedMs = now
            clockAnchorTrackMs
        }
    }

    /**
     * Seamlessly upgrades the currently playing track onto its offline pre-analyzed map
     * without interrupting audio playback.
     */
    fun attachAnalysisMapIfMatches(uriString: String, map: TrackAnalysisMap) {
        if (activeTrackUriStr != uriString) return
        activeAnalysisMap = map
        val mp = mediaPlayer ?: return
        synchronized(smartLock) {
            smartEngine.setTrackHints(map.globalBpm, map.dropTimesMs)
        }
        if (_state.value.usingPreAnalysis) return

        // Release redundant live visualizer so playback switches cleanly to exact timeline
        pulseFlushJob?.cancel()
        pulseFlushJob = null
        runCatching {
            visualizer?.enabled = false
            visualizer?.release()
        }
        visualizer = null
        _state.value = _state.value.copy(
            usingLiveVisualizer = false,
            usingPreAnalysis = true
        )
        val isPlayingNow = runCatching { mp.isPlaying }.getOrDefault(false)
        if (isPlayingNow) {
            startPreAnalysisLoop()
        }
    }

    fun hasAudioPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun playTrack(track: AudioTrackItem, preAnalyzedMap: TrackAnalysisMap? = null) {
        val token = ++playRequestToken
        prepareJob?.cancel()
        prepareJob = null
        acquireTransitionWakeLock()
        stopInternal(resetLamps = false, releaseWakeLock = false)
        currentTrack = track
        activeTrackUriStr = track.uri.toString()
        activeAnalysisMap = preAnalyzedMap
        isPrepared = false
        pendingRepeatSeekRestart = false
        loopingWasEnabledOnPlayer = false
        ghostAdvanceTriggered = false
        lastManualSeekElapsedMs = 0L
        resetAnalysisBuffers()
        if (preAnalyzedMap != null) {
            synchronized(smartLock) {
                smartEngine.setTrackHints(preAnalyzedMap.globalBpm, preAnalyzedMap.dropTimesMs)
            }
        }

        prepareJob = scope.launch(Dispatchers.IO) {
            var player: MediaPlayer? = null
            runCatching {
                if (!isActive || token != playRequestToken) return@launch
                val mpInstance = MediaPlayer().apply {
                    setAudioAttributes(mediaAudioAttributes)
                    setWakeMode(appContext, PowerManager.PARTIAL_WAKE_LOCK)
                }
                player = mpInstance
                mpInstance.setDataSource(appContext, track.uri)
                if (!isActive || token != playRequestToken) {
                    runCatching { mpInstance.release() }
                    return@launch
                }
                mpInstance.setOnPreparedListener { mp ->
                    if (mediaPlayer !== mp || token != playRequestToken) return@setOnPreparedListener
                    val started = runCatching {
                        isPrepared = true
                        val dur = mp.duration.toLong().coerceAtLeast(0L)
                        synchronized(posLock) { lastSampledPosMs = 0L }
                        applyLoopingMode(mp)
                        requestAudioFocus()
                        registerBecomingNoisy()
                        mp.setVolume(1.0f, 1.0f)
                        _state.value = _state.value.copy(
                            durationMs = dur,
                            currentPositionMs = 0L,
                            isPlaying = true,
                            usingPreAnalysis = activeAnalysisMap != null
                        )
                        resetClockAnchor(0L)
                        mp.start()
                        true
                    }.getOrDefault(false)
                    releaseTransitionWakeLock()
                    if (!started) {
                        stopInternal(resetLamps = true)
                        onError("خطا در شروع پخش موزیک")
                        return@setOnPreparedListener
                    }
                    if (activeAnalysisMap != null) {
                        startPreAnalysisLoop()
                    } else {
                        attachAnalysis(mp, track.uri)
                    }
                    startPositionTicker()
                }
                mpInstance.setOnSeekCompleteListener { mp ->
                    if (mediaPlayer !== mp || !pendingRepeatSeekRestart) return@setOnSeekCompleteListener
                    pendingRepeatSeekRestart = false
                    cancelRepeatFallback()
                    if (currentSettings.repeatOne) {
                        val restarted = runCatching {
                            synchronized(posLock) { lastSampledPosMs = 0L }
                            resetClockAnchor(0L)
                            applyLoopingMode(mp)
                            mp.start()
                            _state.value = _state.value.copy(
                                isPlaying = true,
                                currentPositionMs = 0L
                            )
                            true
                        }.getOrDefault(false)
                        releaseTransitionWakeLock()
                        if (!restarted) {
                            acquireTransitionWakeLock()
                            dispatchTrackEnded()
                        }
                    } else {
                        // Repeat was toggled OFF while awaiting seek completion.
                        acquireTransitionWakeLock()
                        resetAnalysisBuffers()
                        _state.value = MusicPlaybackState(isPlaying = false)
                        setLampsIfChanged(false, false, forceEmit = true)
                        dispatchTrackEnded()
                    }
                }
                mpInstance.setOnCompletionListener { mp ->
                    if (mediaPlayer !== mp) return@setOnCompletionListener
                    acquireTransitionWakeLock()
                    if (currentSettings.repeatOne) {
                        // Fallback for devices/codecs where native isLooping still emits completion.
                        cancelRepeatFallback()
                        pendingRepeatSeekRestart = true
                        resetClockAnchor(0L)
                        synchronized(posLock) { lastSampledPosMs = 0L }
                        resetAnalysisBuffers()
                        activeAnalysisMap?.let { map ->
                            synchronized(smartLock) {
                                smartEngine.setTrackHints(map.globalBpm, map.dropTimesMs)
                            }
                        }
                        val seekIssued = runCatching {
                            applyLoopingMode(mp)
                            mp.seekTo(0)
                            true
                        }.getOrDefault(false)
                        if (seekIssued) {
                            repeatFallbackJob = scope.launch(Dispatchers.Main.immediate) {
                                delay(REPEAT_SEEK_FALLBACK_DELAY_MS)
                                if (mediaPlayer !== mp || !currentSettings.repeatOne) return@launch
                                val playingNow = runCatching { mp.isPlaying }.getOrDefault(false)
                                if (pendingRepeatSeekRestart || !playingNow) {
                                    pendingRepeatSeekRestart = false
                                    acquireTransitionWakeLock()
                                    dispatchTrackEnded()
                                }
                            }
                            return@setOnCompletionListener
                        }
                        pendingRepeatSeekRestart = false
                        dispatchTrackEnded()
                        return@setOnCompletionListener
                    }
                    resetAnalysisBuffers()
                    _state.value = MusicPlaybackState(isPlaying = false)
                    setLampsIfChanged(false, false, forceEmit = true)
                    dispatchTrackEnded()
                }
                mpInstance.setOnErrorListener { mp, what, extra ->
                    if (mediaPlayer !== mp) return@setOnErrorListener true
                    stopInternal(resetLamps = true)
                    onError("خطا در پخش موزیک (کد $what/$extra)")
                    true
                }
                val accepted = synchronized(playerLock) {
                    if (!isActive || token != playRequestToken) {
                        false
                    } else {
                        mediaPlayer = mpInstance
                        true
                    }
                }
                if (!accepted) {
                    runCatching { mpInstance.release() }
                    return@launch
                }
                mpInstance.prepareAsync()
            }.onFailure { err ->
                if (err is CancellationException) {
                    runCatching { player?.release() }
                    throw err
                }
                runCatching { player?.release() }
                if (token == playRequestToken) {
                    stopInternal(resetLamps = true)
                    scope.launch(Dispatchers.Main.immediate) {
                        onError("امکان پخش فایل صوتی انتخاب‌شده وجود ندارد")
                    }
                }
            }
        }
    }

    fun togglePlayPause() {
        val mp = mediaPlayer ?: return
        runCatching {
            if (mp.isPlaying) {
                cancelRepeatFallback()
                pendingRepeatSeekRestart = false
                releaseTransitionWakeLock()
                unregisterBecomingNoisy()
                abandonAudioFocus()
                mp.pause()
                runCatching { visualizer?.enabled = false }
                clockAnchorElapsedMs = -1L
                _state.value = _state.value.copy(
                    isPlaying = false,
                    spectrumBars = zeroSpectrumBars,
                    bassLevel = 0f,
                    midLevel = 0f,
                    trebleLevel = 0f,
                    beatFlashPulse = 0f,
                    lamp0Active = false,
                    lamp1Active = false,
                    activePattern = ChoreoPattern.IDLE
                )
                setLampsIfChanged(false, false, forceEmit = true)
            } else {
                requestAudioFocus()
                registerBecomingNoisy()
                mp.setVolume(1.0f, 1.0f)
                resetClockAnchor(runCatching { mp.currentPosition.toLong() }.getOrDefault(0L))
                lastFftCallbackMs = SystemClock.elapsedRealtime()
                applyLoopingMode(mp)
                mp.start()
                runCatching { visualizer?.enabled = true }
                _state.value = _state.value.copy(isPlaying = true)
            }
        }
    }

    fun pause() {
        val mp = mediaPlayer
        releaseTransitionWakeLock()
        unregisterBecomingNoisy()
        abandonAudioFocus()
        if (mp == null) return
        runCatching {
            if (mp.isPlaying || pendingRepeatSeekRestart) {
                cancelRepeatFallback()
                pendingRepeatSeekRestart = false
                if (mp.isPlaying) mp.pause()
                runCatching { visualizer?.enabled = false }
                clockAnchorElapsedMs = -1L
                _state.value = _state.value.copy(
                    isPlaying = false,
                    spectrumBars = zeroSpectrumBars,
                    bassLevel = 0f,
                    midLevel = 0f,
                    trebleLevel = 0f,
                    beatFlashPulse = 0f,
                    lamp0Active = false,
                    lamp1Active = false,
                    activePattern = ChoreoPattern.IDLE
                )
                setLampsIfChanged(false, false, forceEmit = true)
            }
        }
    }

    fun seekTo(positionMs: Long) {
        val clamped = positionMs.coerceAtLeast(0L)
        runCatching {
            cancelRepeatFallback()
            pendingRepeatSeekRestart = false
            lastManualSeekElapsedMs = SystemClock.elapsedRealtime()
            ghostAdvanceTriggered = false
            applyLoopingMode(mediaPlayer)
            mediaPlayer?.seekTo(clamped.toInt())
            synchronized(posLock) { lastSampledPosMs = clamped }
            resetClockAnchor(clamped)
            resetAnalysisBuffers()
            activeAnalysisMap?.let { map ->
                synchronized(smartLock) {
                    smartEngine.setTrackHints(map.globalBpm, map.dropTimesMs)
                }
            }
            _state.value = _state.value.copy(currentPositionMs = clamped)
        }
    }

    fun getCurrentPosition(): Long = runCatching { mediaPlayer?.currentPosition?.toLong() ?: 0L }.getOrDefault(0L)

    fun refreshVisualizerPermissionIfPlaying() {
        val mp = mediaPlayer ?: return
        val uri = currentTrack?.uri ?: return
        if (mp.isPlaying && activeAnalysisMap == null && !_state.value.usingLiveVisualizer && hasAudioPermission()) {
            attachAnalysis(mp, uri)
        }
    }

    fun stop() {
        playRequestToken++
        prepareJob?.cancel()
        prepareJob = null
        stopInternal(resetLamps = true, releaseWakeLock = true)
    }

    private fun stopInternal(resetLamps: Boolean, releaseWakeLock: Boolean = true) {
        cancelRepeatFallback()
        pendingRepeatSeekRestart = false
        isPrepared = false
        loopingWasEnabledOnPlayer = false
        ghostAdvanceTriggered = false
        tickerJob?.cancel()
        tickerJob = null
        wavEnvelopeJob?.cancel()
        wavEnvelopeJob = null
        pulseFlushJob?.cancel()
        pulseFlushJob = null
        wavPcmSamples = null
        clockAnchorElapsedMs = -1L
        synchronized(posLock) { lastSampledPosMs = 0L }

        val oldVis: Visualizer?
        val oldMp: MediaPlayer?
        synchronized(playerLock) {
            oldVis = visualizer
            visualizer = null
            oldMp = mediaPlayer
            mediaPlayer = null
        }
        if (oldVis != null || oldMp != null) {
            scope.launch(Dispatchers.IO) {
                runCatching {
                    oldVis?.enabled = false
                    oldVis?.release()
                }
                runCatching {
                    oldMp?.stop()
                    oldMp?.release()
                }
            }
        }

        activeAnalysisMap = null
        activeTrackUriStr = null

        resetAnalysisBuffers()
        _state.value = MusicPlaybackState()
        if (resetLamps) {
            setLampsIfChanged(false, false, forceEmit = true)
        }
        if (releaseWakeLock) {
            unregisterBecomingNoisy()
            abandonAudioFocus()
            releaseTransitionWakeLock()
        }
    }

    private fun startPreAnalysisLoop() {
        pulseFlushJob?.cancel()
        pulseFlushJob = null
        wavEnvelopeJob?.cancel()
        wavEnvelopeJob = scope.launch(Dispatchers.Default) {
            while (isActive) {
                try {
                    val mp = mediaPlayer
                    val map = activeAnalysisMap
                    if (mp != null && map != null && _state.value.isPlaying) {
                        val posMs = sampleSmoothPositionMs(mp)
                        val targetPosMs = posMs + lookaheadOffsetMs
                        val frame = map.sampleAt(targetPosMs, SystemClock.elapsedRealtime())
                        if (frame != null) {
                            applySmartDecision(frame, trackPositionMs = targetPosMs) {
                                buildSimulatedBars(
                                    frame.bassEnergy,
                                    frame.midEnergy,
                                    frame.highEnergy,
                                    frame.leftEnergy,
                                    frame.rightEnergy
                                )
                            }
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Throwable) {
                    // Keep analysis loop alive across transient MediaPlayer/timing glitches
                }
                delay(ANALYSIS_LOOP_DELAY_MS)
            }
        }
    }

    private fun startVisualizerPulseLoop(uri: Uri) {
        pulseFlushJob?.cancel()
        val startNow = SystemClock.elapsedRealtime()
        lastFftCallbackMs = startNow
        lastNonZeroFftMs = startNow
        pulseFlushJob = scope.launch(Dispatchers.Default) {
            while (isActive) {
                try {
                    if (_state.value.isPlaying && _state.value.usingLiveVisualizer) {
                        val now = SystemClock.elapsedRealtime()
                        val stalledMs = now - lastFftCallbackMs
                        val silentMs = now - lastNonZeroFftMs
                        if (stalledMs > 1200L || silentMs > 1100L) {
                            // Some Android ROMs (e.g., MIUI/HyperOS) emit all-zero FFT frames or stall Visualizer
                            // callbacks when the screen turns off. Release Visualizer cleanly and switch to the
                            // PCM / rhythmic choreography analyzer so music-synced lights keep running smoothly.
                            if (!_state.value.usingPreAnalysis) {
                                Log.i("MusicSyncEngine", "Visualizer inactive/stalled (stalled=${stalledMs}ms, silent=${silentMs}ms); switching to fallback analyzer")
                                runCatching {
                                    visualizer?.enabled = false
                                    visualizer?.release()
                                }
                                visualizer = null
                                _state.value = _state.value.copy(usingLiveVisualizer = false)
                                startFallbackAnalyzer(uri)
                                return@launch
                            }
                            val mp = mediaPlayer
                            if (mp != null) {
                                val posMs = sampleSmoothPositionMs(mp)
                                val samples = wavPcmSamples
                                if (samples != null && samples.isNotEmpty()) {
                                    analyzeWavWindow(posMs + lookaheadOffsetMs, samples, wavSampleRate, wavChannels)
                                } else {
                                    analyzeDynamicFallbackFrame(posMs + lookaheadOffsetMs)
                                }
                            }
                        } else {
                            val decision = synchronized(smartLock) {
                                smartEngine.tickScheduledPulses(
                                    nowMs = now,
                                    swapChannels = currentSettings.swapChannels
                                )
                            }
                            if (decision != null) {
                                val lampChanged = lampActive[0] != decision.ch0On || lampActive[1] != decision.ch1On
                                if (lampChanged || now - lastUiUpdateMs >= UI_UPDATE_INTERVAL_MS) {
                                    lastUiUpdateMs = now
                                    _state.value = _state.value.copy(
                                        detectedBpm = decision.detectedBpm,
                                        beatConfidence = decision.beatConfidence,
                                        energyPhase = decision.energyPhase,
                                        activePattern = decision.activePattern,
                                        beatInBar = decision.beatInBar,
                                        beatFlashPulse = decision.beatFlashPulse,
                                        lamp0Active = decision.ch0On,
                                        lamp1Active = decision.ch1On,
                                        normalizedEnergy = decision.normalizedEnergy
                                    )
                                }
                                setLampsIfChanged(decision.ch0On, decision.ch1On)
                            }
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Throwable) {
                    // Keep pulse loop alive across transient glitches
                }
                delay(ANALYSIS_LOOP_DELAY_MS)
            }
        }
    }

    private fun attachAnalysis(mp: MediaPlayer, uri: Uri) {
        var visualizerOk = false
        if (hasAudioPermission()) {
            visualizerOk = runCatching {
                visualizer?.release()
                val range = Visualizer.getCaptureSizeRange()
                val captureSize = 512.coerceIn(range[0], range[1])
                val vis = Visualizer(mp.audioSessionId).apply {
                    setCaptureSize(captureSize)
                    setDataCaptureListener(
                        object : Visualizer.OnDataCaptureListener {
                            override fun onWaveFormDataCapture(
                                visualizer: Visualizer?,
                                waveform: ByteArray?,
                                samplingRate: Int
                            ) {
                                // Not used when FFT is active
                            }

                            override fun onFftDataCapture(
                                visualizer: Visualizer?,
                                fft: ByteArray?,
                                samplingRate: Int
                            ) {
                                lastFftCallbackMs = SystemClock.elapsedRealtime()
                                if (fft != null && _state.value.isPlaying) {
                                    runCatching { processFftFrame(fft, samplingRate / 1000f) }
                                }
                            }
                        },
                        Visualizer.getMaxCaptureRate(),
                        false,
                        true
                    )
                    enabled = true
                }
                visualizer = vis
                true
            }.getOrDefault(false)
        }

        _state.value = _state.value.copy(usingLiveVisualizer = visualizerOk)

        if (visualizerOk) {
            startVisualizerPulseLoop(uri)
        } else {
            // Zero-permission 3-band PCM / rhythmic choreography analyzer synced to MediaPlayer position
            startFallbackAnalyzer(uri)
        }
    }

    private fun startFallbackAnalyzer(uri: Uri) {
        pulseFlushJob?.cancel()
        pulseFlushJob = null
        wavEnvelopeJob?.cancel()
        wavEnvelopeJob = scope.launch(Dispatchers.Default) {
            val loadedWav = loadWavIfPossible(uri)
            wavPcmSamples = loadedWav?.first
            if (loadedWav != null) {
                wavSampleRate = loadedWav.second
                wavChannels = loadedWav.third
            }

            while (isActive) {
                try {
                    val mp = mediaPlayer
                    if (mp != null && _state.value.isPlaying) {
                        val posMs = sampleSmoothPositionMs(mp)
                        val samples = wavPcmSamples
                        if (samples != null && samples.isNotEmpty()) {
                            analyzeWavWindow(posMs + lookaheadOffsetMs, samples, wavSampleRate, wavChannels)
                        } else {
                            // Musical multi-section fallback when RECORD_AUDIO is denied on compressed tracks
                            analyzeDynamicFallbackFrame(posMs + lookaheadOffsetMs)
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Throwable) {
                    // Keep fallback analyzer alive across transient glitches
                }
                delay(ANALYSIS_LOOP_DELAY_MS)
            }
        }
    }

    private fun loadWavIfPossible(uri: Uri): Triple<ShortArray, Int, Int>? {
        if (uri.scheme == "file") {
            val file = uri.path?.let { java.io.File(it) } ?: return null
            if (!file.exists() || !file.name.endsWith(".wav", ignoreCase = true)) return null
            return runCatching {
                RandomAccessFile(file, "r").use { raf ->
                    if (raf.length() <= 44 || raf.length() > 10 * 1024 * 1024) return@runCatching null
                    val header = ByteArray(44)
                    raf.readFully(header)
                    val bb = ByteBuffer.wrap(header).order(ByteOrder.LITTLE_ENDIAN)
                    val channels = bb.getShort(22).toInt().coerceIn(1, 2)
                    val sampleRate = bb.getInt(24).coerceIn(8000, 48000)
                    val dataBytes = ByteArray((raf.length() - 44).toInt())
                    raf.readFully(dataBytes)
                    val shortBuf = ByteBuffer.wrap(dataBytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                    val arr = ShortArray(shortBuf.remaining())
                    shortBuf.get(arr)
                    Triple(arr, sampleRate, channels)
                }
            }.getOrNull()
        }
        return null
    }

    private fun analyzeWavWindow(posMs: Long, samples: ShortArray, sampleRate: Int, channels: Int) {
        val startFrame = ((posMs * sampleRate) / 1000L).toInt()
        val windowFrames = (sampleRate / 30).coerceAtLeast(256)

        // Two-stage RC filter split: Sub/Kick (<140Hz), Mid/Snare (140–1400Hz), High/Hat (>1400Hz)
        var lpLowL = 0f
        var lpLowR = 0f
        var lpMidL = 0f
        var lpMidR = 0f
        var prevL = 0f
        var prevR = 0f

        var sumBass = 0f
        var sumMid = 0f
        var sumHigh = 0f
        var sumLeft = 0f
        var sumRight = 0f
        var sumRms = 0f
        var count = 0

        for (f in 0 until windowFrames) {
            val idx = (startFrame + f) * channels
            if (idx + channels - 1 >= samples.size) break
            val l = samples[idx] / 32768f
            val r = if (channels > 1) samples[idx + 1] / 32768f else l
            val mono = 0.5f * (l + r)

            // Low-pass ~140 Hz (kick/sub)
            lpLowL = lpLowL * 0.94f + l * 0.06f
            lpLowR = lpLowR * 0.94f + r * 0.06f
            // Low-pass ~1200 Hz so (lpMid - lpLow) isolates snare/clap/mid punch
            lpMidL = lpMidL * 0.72f + l * 0.28f
            lpMidR = lpMidR * 0.72f + r * 0.28f

            val midL = lpMidL - lpLowL
            val midR = lpMidR - lpLowR
            val highL = l - prevL
            val highR = r - prevR
            prevL = l
            prevR = r

            sumBass += 0.5f * (abs(lpLowL) + abs(lpLowR))
            sumMid += 0.5f * (abs(midL) + abs(midR))
            sumHigh += 0.5f * (abs(highL) + abs(highR))
            sumLeft += abs(lpLowL) * 0.55f + abs(midL) * 0.45f + abs(highL) * 0.35f
            sumRight += abs(lpLowR) * 0.55f + abs(midR) * 0.45f + abs(highR) * 0.35f
            sumRms += abs(mono)
            count++
        }
        if (count == 0) return

        val bassEnergy = (sumBass / count) * 260f
        val midEnergy = (sumMid / count) * 280f
        val highEnergy = (sumHigh / count) * 240f
        val leftEnergy = (sumLeft / count) * 230f
        val rightEnergy = (sumRight / count) * 230f
        val totalEnergy = (sumRms / count) * 240f

        val bassFlux = max(0f, bassEnergy - prevWavBass) * 2.2f + bassEnergy * 0.25f
        val midFlux = max(0f, midEnergy - prevWavMid) * 2.2f + midEnergy * 0.2f
        val highFlux = max(0f, highEnergy - prevWavHigh) * 2.2f + highEnergy * 0.18f

        prevWavBass = bassEnergy
        prevWavMid = midEnergy
        prevWavHigh = highEnergy
        prevWavLeft = leftEnergy
        prevWavRight = rightEnergy

        val frame = AudioFrameFeatures(
            timestampMs = SystemClock.elapsedRealtime(),
            bassFlux = bassFlux,
            midFlux = midFlux,
            highFlux = highFlux,
            bassEnergy = bassEnergy,
            midEnergy = midEnergy,
            highEnergy = highEnergy,
            leftEnergy = leftEnergy,
            rightEnergy = rightEnergy,
            totalEnergy = totalEnergy
        )
        applySmartDecision(frame) {
            buildSimulatedBars(bassEnergy, midEnergy, highEnergy, leftEnergy, rightEnergy)
        }
    }

    private fun analyzeDynamicFallbackFrame(posMs: Long) {
        // 122 BPM structured musical groove fallback when RECORD_AUDIO is not granted for MP3/M4A
        val beatMs = 492f
        val beatFloat = posMs / beatMs
        val beatIdx = beatFloat.toInt()
        val frac = beatFloat - beatIdx
        val barIdx = (beatIdx / 4) % 8

        val sectionGain = when (barIdx) {
            0, 1 -> 0.72f
            2, 3 -> 0.90f
            4 -> 0.65f + (beatIdx % 4) * 0.12f // build-up
            5 -> 0.95f + (beatIdx % 4) * 0.08f
            else -> 1.15f // drop!
        }

        val isKick = frac < 0.18f
        val isSnare = (beatIdx % 2 == 1) && frac < 0.20f
        val isOffHat = frac in 0.48f..0.64f

        val bassE = (if (isKick) 78f else 14f) * sectionGain
        val midE = (if (isSnare) 64f else 16f) * sectionGain
        val highE = (if (isOffHat) 62f else 14f) * sectionGain
        val stereoSwap = beatIdx % 2 == 0
        val leftE = if (stereoSwap) bassE * 0.95f else midE * 0.85f
        val rightE = if (!stereoSwap) bassE * 0.95f else highE * 0.95f

        val frame = AudioFrameFeatures(
            timestampMs = SystemClock.elapsedRealtime(),
            bassFlux = if (isKick) bassE * 1.1f else 4f,
            midFlux = if (isSnare) midE * 1.05f else 4f,
            highFlux = if (isOffHat) highE * 1.05f else 4f,
            bassEnergy = bassE,
            midEnergy = midE,
            highEnergy = highE,
            leftEnergy = leftE,
            rightEnergy = rightE,
            totalEnergy = (bassE + midE + highE) / 3f
        )
        applySmartDecision(frame) {
            buildSimulatedBars(bassE, midE, highE, leftE, rightE)
        }
    }

    private fun buildSimulatedBars(
        bass: Float,
        mid: Float,
        high: Float,
        left: Float,
        right: Float
    ): List<Float> {
        return List(24) { i ->
            val ratio = i / 23f
            val band = when {
                ratio < 0.35f -> bass * (1f - ratio * 0.4f) + mid * (ratio * 0.35f)
                ratio < 0.7f -> mid * 0.85f + bass * 0.15f + high * ((ratio - 0.35f) * 0.45f)
                else -> high * 0.9f + mid * 0.15f
            }
            val stereoMod = if (i % 2 == 0) left else right
            ((band * 0.74f + stereoMod * 0.26f) / 100f).coerceIn(0.05f, 1f)
        }
    }

    private fun processFftFrame(fft: ByteArray, sampleRateHz: Float) {
        val n = fft.size / 2
        if (n <= 2) return
        val magnitudes = FloatArray(n)
        magnitudes[0] = abs(fft[0].toInt()).toFloat()
        for (k in 1 until n) {
            val re = fft[2 * k].toFloat()
            val im = fft[2 * k + 1].toFloat()
            magnitudes[k] = hypot(re, im)
        }

        if (prevSpectrum.size != n) {
            prevSpectrum = FloatArray(n)
        }

        val binHz = (sampleRateHz / 2f) / n.toFloat()

        fun bandRange(loHz: Float, hiHz: Float): IntRange {
            val a = max(1, (loHz / binHz).toInt())
            val b = (hiHz / binHz).toInt().coerceIn(a, n - 1)
            return a..b
        }

        fun bandAvg(range: IntRange): Float {
            var s = 0f
            for (i in range) s += magnitudes[i]
            return s / (range.last - range.first + 1)
        }

        fun bandFlux(range: IntRange): Float {
            var s = 0f
            for (i in range) s += max(0f, magnitudes[i] - prevSpectrum[i])
            return s / (range.last - range.first + 1)
        }

        val bassRange = bandRange(40f, 125f)
        val midRange = bandRange(200f, 1200f)
        val highRange = bandRange(2000f, 6500f)

        val bassFlux = bandFlux(bassRange)
        val midFlux = bandFlux(midRange)
        val highFlux = bandFlux(highRange)

        val bassAvg = bandAvg(bassRange)
        val midAvg = bandAvg(midRange)
        val highAvg = bandAvg(highRange)
        val totalEnergy = bassAvg * 0.45f + midAvg * 0.35f + highAvg * 0.20f

        if (totalEnergy > 1.2f) {
            lastNonZeroFftMs = SystemClock.elapsedRealtime()
        }

        prevSpectrum = magnitudes

        val frame = AudioFrameFeatures(
            timestampMs = SystemClock.elapsedRealtime(),
            bassFlux = bassFlux,
            midFlux = midFlux,
            highFlux = highFlux,
            bassEnergy = bassAvg,
            midEnergy = midAvg,
            highEnergy = highAvg,
            leftEnergy = bassFlux * 0.72f + midFlux * 0.45f,
            rightEnergy = highFlux * 0.72f + midFlux * 0.45f,
            totalEnergy = totalEnergy
        )
        applySmartDecision(frame) {
            List(24) { idx ->
                val start = (idx * (n / 3) / 24).coerceIn(1, n - 1)
                val end = (((idx + 1) * (n / 3)) / 24).coerceIn(start, n - 1)
                var sum = 0f
                for (j in start..end) sum += magnitudes[j]
                val avg = sum / (end - start + 1)
                (avg / 75f).coerceIn(0.05f, 1f)
            }
        }
    }

    private inline fun applySmartDecision(
        frame: AudioFrameFeatures,
        trackPositionMs: Long = -1L,
        barsProvider: () -> List<Float>
    ) {
        if (!_state.value.isPlaying) return
        val decision = synchronized(smartLock) {
            smartEngine.processFrame(frame, currentSettings, trackPositionMs)
        }

        val now = SystemClock.elapsedRealtime()
        val lampChanged = lampActive[0] != decision.ch0On || lampActive[1] != decision.ch1On
        if (lampChanged || now - lastUiUpdateMs >= UI_UPDATE_INTERVAL_MS) {
            lastUiUpdateMs = now
            val bars = barsProvider()
            _state.value = _state.value.copy(
                spectrumBars = bars,
                bassLevel = (frame.bassEnergy / 85f).coerceIn(0f, 1f),
                midLevel = (frame.midEnergy / 80f).coerceIn(0f, 1f),
                trebleLevel = (frame.highEnergy / 80f).coerceIn(0f, 1f),
                detectedBpm = decision.detectedBpm,
                beatConfidence = decision.beatConfidence,
                energyPhase = decision.energyPhase,
                activePattern = decision.activePattern,
                beatInBar = decision.beatInBar,
                beatFlashPulse = decision.beatFlashPulse,
                lamp0Active = decision.ch0On,
                lamp1Active = decision.ch1On,
                normalizedEnergy = decision.normalizedEnergy
            )
        }

        setLampsIfChanged(decision.ch0On, decision.ch1On)
    }

    private fun setLampsIfChanged(c0: Boolean, c1: Boolean, forceEmit: Boolean = false) {
        if (!forceEmit && lampActive[0] == c0 && lampActive[1] == c1) return
        lampActive[0] = c0
        lampActive[1] = c1
        onLampStateChanged(c0, c1)
    }

    private fun resetAnalysisBuffers() {
        synchronized(smartLock) {
            smartEngine.reset()
        }
        prevSpectrum.fill(0f)
        prevWavBass = 0f
        prevWavMid = 0f
        prevWavHigh = 0f
        prevWavLeft = 0f
        prevWavRight = 0f
        lampActive.fill(false)
        lastUiUpdateMs = 0L
    }

    private fun startPositionTicker() {
        tickerJob?.cancel()
        tickerJob = scope.launch(Dispatchers.IO) {
            while (isActive) {
                val mp = mediaPlayer
                if (mp != null) {
                    runCatching {
                        if (mp.isPlaying) {
                            val currentPos = mp.currentPosition.toLong()
                            val duration = mp.duration.toLong().coerceAtLeast(0L)
                            handleLoopWrapIfDetected(currentPos)
                            val prev = _state.value
                            if (prev.currentPositionMs != currentPos || prev.durationMs != duration) {
                                _state.value = prev.copy(
                                    currentPositionMs = currentPos,
                                    durationMs = duration
                                )
                            }
                        }
                    }
                }
                delay(200L)
            }
        }
    }
}
