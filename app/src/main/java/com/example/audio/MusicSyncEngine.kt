package com.example.audio

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.media.audiofx.Visualizer
import android.net.Uri
import android.os.SystemClock
import androidx.core.content.ContextCompat
import com.example.model.AudioTrackItem
import com.example.model.MusicSettings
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
import kotlin.math.sqrt

data class MusicPlaybackState(
    val isPlaying: Boolean = false,
    val currentPositionMs: Long = 0L,
    val durationMs: Long = 0L,
    val spectrumBars: List<Float> = List(24) { 0f },
    val bassLevel: Float = 0f,
    val trebleLevel: Float = 0f,
    val usingLiveVisualizer: Boolean = false
)

class MusicSyncEngine(
    private val context: Context,
    private val scope: CoroutineScope,
    private val onLampStateChanged: (ch0: Boolean, ch1: Boolean) -> Unit,
    private val onTrackEnded: () -> Unit
) {
    private var mediaPlayer: MediaPlayer? = null
    private var visualizer: Visualizer? = null
    private var tickerJob: Job? = null
    private var wavEnvelopeJob: Job? = null

    private var currentSettings = MusicSettings()
    private var currentTrack: AudioTrackItem? = null

    private val _state = MutableStateFlow(MusicPlaybackState())
    val state: StateFlow<MusicPlaybackState> = _state.asStateFlow()

    // Spectral flux history buffers matching the web controller algorithm
    private val fluxHistory = Array(2) { ArrayDeque<Float>(48) }
    private val prevFlux = FloatArray(2)
    private var prevSpectrum = FloatArray(512)
    private val lastOnTime = LongArray(2)
    private val lampActive = BooleanArray(2)

    // Stereo history buffers
    private val stereoHistory = Array(3) { ArrayDeque<Float>(48) }
    private val prevStereo = FloatArray(2)

    // Pre-parsed WAV samples if playing local demo WAV or WAV file
    @Volatile
    private var wavPcmSamples: ShortArray? = null
    @Volatile
    private var wavSampleRate: Int = 22050
    @Volatile
    private var wavChannels: Int = 2

    fun updateSettings(settings: MusicSettings) {
        currentSettings = settings
    }

    fun hasAudioPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun playTrack(track: AudioTrackItem) {
        stopInternal(resetLamps = false)
        currentTrack = track
        resetAnalysisBuffers()

        val player = MediaPlayer()
        mediaPlayer = player

        runCatching {
            player.setDataSource(context, track.uri)
            player.setOnPreparedListener { mp ->
                val dur = mp.duration.toLong().coerceAtLeast(0L)
                _state.value = _state.value.copy(
                    durationMs = dur,
                    currentPositionMs = 0L,
                    isPlaying = true
                )
                mp.start()
                attachAnalysis(mp, track.uri)
                startPositionTicker()
            }
            player.setOnCompletionListener {
                _state.value = _state.value.copy(
                    isPlaying = false,
                    spectrumBars = List(24) { 0f },
                    bassLevel = 0f,
                    trebleLevel = 0f
                )
                setLampsIfChanged(false, false)
                onTrackEnded()
            }
            player.setOnErrorListener { _, _, _ ->
                stopInternal(resetLamps = true)
                true
            }
            player.prepareAsync()
        }.onFailure {
            stopInternal(resetLamps = true)
        }
    }

    fun togglePlayPause() {
        val mp = mediaPlayer ?: return
        runCatching {
            if (mp.isPlaying) {
                mp.pause()
                visualizer?.enabled = false
                _state.value = _state.value.copy(
                    isPlaying = false,
                    spectrumBars = List(24) { 0f },
                    bassLevel = 0f,
                    trebleLevel = 0f
                )
                setLampsIfChanged(false, false)
            } else {
                mp.start()
                visualizer?.enabled = true
                _state.value = _state.value.copy(isPlaying = true)
            }
        }
    }

    fun pause() {
        val mp = mediaPlayer ?: return
        runCatching {
            if (mp.isPlaying) {
                mp.pause()
                visualizer?.enabled = false
                _state.value = _state.value.copy(
                    isPlaying = false,
                    spectrumBars = List(24) { 0f },
                    bassLevel = 0f,
                    trebleLevel = 0f
                )
                setLampsIfChanged(false, false)
            }
        }
    }

    fun seekTo(positionMs: Long) {
        runCatching {
            mediaPlayer?.seekTo(positionMs.toInt())
            _state.value = _state.value.copy(currentPositionMs = positionMs)
        }
    }

    fun getCurrentPosition(): Long = runCatching { mediaPlayer?.currentPosition?.toLong() ?: 0L }.getOrDefault(0L)

    fun refreshVisualizerPermissionIfPlaying() {
        val mp = mediaPlayer ?: return
        val uri = currentTrack?.uri ?: return
        if (mp.isPlaying && !_state.value.usingLiveVisualizer && hasAudioPermission()) {
            attachAnalysis(mp, uri)
        }
    }

    fun stop() {
        stopInternal(resetLamps = true)
    }

    private fun stopInternal(resetLamps: Boolean) {
        tickerJob?.cancel()
        tickerJob = null
        wavEnvelopeJob?.cancel()
        wavEnvelopeJob = null
        wavPcmSamples = null

        runCatching {
            visualizer?.enabled = false
            visualizer?.release()
        }
        visualizer = null

        runCatching {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        }
        mediaPlayer = null

        _state.value = MusicPlaybackState()
        if (resetLamps) {
            setLampsIfChanged(false, false)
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
                                if (fft != null && _state.value.isPlaying) {
                                    processFftFrame(fft, samplingRate / 1000f)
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

        if (!visualizerOk) {
            // Fallback: zero-permission PCM / rhythmic envelope tracker synced to MediaPlayer position
            startFallbackAnalyzer(uri)
        }
    }

    private fun startFallbackAnalyzer(uri: Uri) {
        wavEnvelopeJob?.cancel()
        wavEnvelopeJob = scope.launch(Dispatchers.Default) {
            val loadedWav = loadWavIfPossible(uri)
            wavPcmSamples = loadedWav?.first
            if (loadedWav != null) {
                wavSampleRate = loadedWav.second
                wavChannels = loadedWav.third
            }

            val trackDuration = _state.value.durationMs.coerceAtLeast(1000L)
            var tick = 0
            while (isActive) {
                val mp = mediaPlayer
                if (mp != null && _state.value.isPlaying) {
                    val posMs = runCatching { mp.currentPosition.toLong() }.getOrDefault(0L)
                    val samples = wavPcmSamples
                    if (samples != null && samples.isNotEmpty()) {
                        // +18ms lookahead compensates for Wi-Fi round-trip so lights match the speaker
                        analyzeWavWindow(posMs + 18L, samples, wavSampleRate, wavChannels)
                    } else {
                        // Gentle fallback pattern for compressed tracks when RECORD_AUDIO is denied
                        analyzeMediaFallbackPulse(posMs, trackDuration, tick)
                    }
                    tick++
                }
                delay(16L)
            }
        }
    }

    private fun loadWavIfPossible(uri: Uri): Triple<ShortArray, Int, Int>? {
        if (uri.scheme == "file") {
            val file = uri.path?.let { java.io.File(it) } ?: return null
            if (!file.exists() || !file.name.endsWith(".wav", ignoreCase = true)) return null
            return runCatching {
                RandomAccessFile(file, "r").use { raf ->
                    if (raf.length() <= 44 || raf.length() > 8 * 1024 * 1024) return@runCatching null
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
        val windowFrames = (sampleRate / 25).coerceAtLeast(256)
        var leftLow = 0f
        var leftHigh = 0f
        var rightLow = 0f
        var rightHigh = 0f
        var prevL = 0f
        var prevR = 0f
        var lpL = 0f
        var lpR = 0f

        var count = 0
        for (f in 0 until windowFrames) {
            val idx = (startFrame + f) * channels
            if (idx + channels - 1 >= samples.size) break
            val l = samples[idx] / 32768f
            val r = if (channels > 1) samples[idx + 1] / 32768f else l

            lpL = lpL * 0.88f + l * 0.12f
            lpR = lpR * 0.88f + r * 0.12f
            val hpL = l - prevL
            val hpR = r - prevR
            prevL = l
            prevR = r

            leftLow += abs(lpL)
            rightLow += abs(lpR)
            leftHigh += abs(hpL)
            rightHigh += abs(hpR)
            count++
        }
        if (count == 0) return

        val bass = ((leftLow + rightLow) / (2f * count)) * 220f
        val treble = ((leftHigh + rightHigh) / (2f * count)) * 240f
        val leftFlux = ((leftLow + leftHigh) / count) * 200f
        val rightFlux = ((rightLow + rightHigh) / count) * 200f

        updateSpectrumAndBeat(
            bassMag = bass,
            trebleMag = treble,
            leftFlux = leftFlux,
            rightFlux = rightFlux,
            rawBars = buildSimulatedBars(bass, treble, leftFlux, rightFlux)
        )
    }

    private fun analyzeMediaFallbackPulse(posMs: Long, durationMs: Long, tick: Int) {
        val phase = (posMs % 500L) / 500f
        val bass = if (phase < 0.22f) 80f else 14f
        val treble = if (phase in 0.45f..0.68f) 75f else 18f
        val bars = List(24) { idx ->
            val v = if (idx < 8) bass / 100f else if (idx > 14) treble / 100f else 0.25f
            (v * (0.65f + ((tick + idx) % 4) * 0.1f)).coerceIn(0.05f, 1f)
        }
        updateSpectrumAndBeat(
            bassMag = bass,
            trebleMag = treble,
            leftFlux = bass,
            rightFlux = treble,
            rawBars = bars
        )
    }

    private fun buildSimulatedBars(
        bass: Float,
        treble: Float,
        left: Float,
        right: Float
    ): List<Float> {
        return List(24) { i ->
            val ratio = i / 23f
            val base = bass * (1f - ratio) + treble * ratio
            val stereoMod = if (i % 2 == 0) left else right
            ((base * 0.7f + stereoMod * 0.3f) / 100f).coerceIn(0.04f, 1f)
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

        val bassRange = bandRange(40f, 150f)
        val highRange = bandRange(1500f, 6000f)

        val bassFlux = bandFlux(bassRange)
        val highFlux = bandFlux(highRange)
        val bassAvg = bandAvg(bassRange)
        val highAvg = bandAvg(highRange)

        // Build 24 visual spectrum bars logarithmically
        val bars = List(24) { idx ->
            val start = (idx * (n / 3) / 24).coerceIn(1, n - 1)
            val end = (((idx + 1) * (n / 3)) / 24).coerceIn(start, n - 1)
            var sum = 0f
            for (j in start..end) sum += magnitudes[j]
            val avg = sum / (end - start + 1)
            (avg / 75f).coerceIn(0.05f, 1f)
        }

        prevSpectrum = magnitudes

        updateSpectrumAndBeat(
            bassMag = bassFlux,
            trebleMag = highFlux,
            leftFlux = bassFlux * 0.85f + highFlux * 0.25f,
            rightFlux = highFlux * 0.85f + bassFlux * 0.25f,
            rawBars = bars,
            bassEnergyGate = bassAvg > 18f,
            highEnergyGate = highAvg > 14f
        )
    }

    private fun updateSpectrumAndBeat(
        bassMag: Float,
        trebleMag: Float,
        leftFlux: Float,
        rightFlux: Float,
        rawBars: List<Float>,
        bassEnergyGate: Boolean = bassMag > 14f,
        highEnergyGate: Boolean = trebleMag > 12f
    ) {
        val now = SystemClock.elapsedRealtime()
        val kFactor = 2.4f - currentSettings.sensitivity * 0.018f

        if (!currentSettings.stereoMode) {
            val fluxes = floatArrayOf(bassMag, trebleMag)
            val gates = booleanArrayOf(bassEnergyGate, highEnergyGate)
            val minGap = longArrayOf(150L, 90L)
            val holdMs = longArrayOf(110L, 80L)

            for (ch in 0..1) {
                val h = fluxHistory[ch]
                val avg = if (h.isEmpty()) 0f else h.average().toFloat()
                val variance = if (h.isEmpty()) 0f else h.map { (it - avg) * (it - avg) }.average().toFloat()
                val sd = sqrt(variance)
                val x = fluxes[ch]

                if (h.size > 4 && x > avg + kFactor * sd + 2f && x > prevFlux[ch] &&
                    now - lastOnTime[ch] > minGap[ch] && gates[ch]
                ) {
                    lastOnTime[ch] = now
                    lampActive[ch] = true
                } else if (lampActive[ch] && now - lastOnTime[ch] > holdMs[ch]) {
                    lampActive[ch] = false
                }

                h.addLast(x)
                if (h.size > 40) h.removeFirst()
                prevFlux[ch] = x
            }
        } else {
            val sep = currentSettings.separation / 100f
            val x = if (currentSettings.swapChannels) {
                floatArrayOf(rightFlux, leftFlux)
            } else {
                floatArrayOf(leftFlux, rightFlux)
            }

            fun threshold(deque: ArrayDeque<Float>): Float {
                if (deque.isEmpty()) return 2f
                val m = deque.average().toFloat()
                val sd = sqrt(deque.map { (it - m) * (it - m) }.average().toFloat())
                return m + kFactor * sd + 2f
            }

            val tc = threshold(stereoHistory[2])
            for (ch in 0..1) {
                val th = threshold(stereoHistory[ch]) * (1f - sep) + tc * sep
                if (stereoHistory[ch].size > 4 && x[ch] > th && x[ch] > prevStereo[ch] &&
                    now - lastOnTime[ch] > 110L
                ) {
                    lastOnTime[ch] = now
                    lampActive[ch] = true
                } else if (lampActive[ch] && now - lastOnTime[ch] > 100L) {
                    lampActive[ch] = false
                }
                stereoHistory[ch].addLast(x[ch])
                if (stereoHistory[ch].size > 40) stereoHistory[ch].removeFirst()
                prevStereo[ch] = x[ch]
            }
            stereoHistory[2].addLast(max(x[0], x[1]))
            if (stereoHistory[2].size > 40) stereoHistory[2].removeFirst()
        }

        if (!_state.value.isPlaying) return

        _state.value = _state.value.copy(
            spectrumBars = rawBars,
            bassLevel = (bassMag / 80f).coerceIn(0f, 1f),
            trebleLevel = (trebleMag / 80f).coerceIn(0f, 1f)
        )

        setLampsIfChanged(lampActive[0], lampActive[1])
    }

    private fun setLampsIfChanged(c0: Boolean, c1: Boolean) {
        lampActive[0] = c0
        lampActive[1] = c1
        onLampStateChanged(c0, c1)
    }

    private fun resetAnalysisBuffers() {
        fluxHistory.forEach { it.clear() }
        stereoHistory.forEach { it.clear() }
        prevFlux.fill(0f)
        prevStereo.fill(0f)
        prevSpectrum.fill(0f)
        lastOnTime.fill(0L)
        lampActive.fill(false)
    }

    private fun startPositionTicker() {
        tickerJob?.cancel()
        tickerJob = scope.launch {
            while (isActive) {
                val mp = mediaPlayer
                if (mp != null) {
                    runCatching {
                        if (mp.isPlaying) {
                            _state.value = _state.value.copy(
                                currentPositionMs = mp.currentPosition.toLong(),
                                durationMs = mp.duration.toLong().coerceAtLeast(0L)
                            )
                        }
                    }
                }
                delay(200L)
            }
        }
    }
}
