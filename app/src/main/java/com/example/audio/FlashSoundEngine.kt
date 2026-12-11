package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.model.SoundEngineSettings
import com.example.model.SoundProfile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.ConcurrentLinkedQueue
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

enum class FlashVoiceKind {
    CH0_ON,
    CH1_ON,
    BOTH_ON,
    OFF_EDGE
}

data class SoundEngineTelemetry(
    val isActiveAudio: Boolean = false,
    val peakLevel: Float = 0f,
    val leftLevel: Float = 0f,
    val rightLevel: Float = 0f,
    val waveformSamples: List<Float> = List(28) { 0f },
    val triggerCount: Long = 0L,
    val lastTriggerLabel: String = "آماده"
)

private class ActiveVoice(
    val kind: FlashVoiceKind,
    val profile: SoundProfile,
    val pitch: Float,
    val gainLeft: Float,
    val gainRight: Float,
    val durationSamples: Int,
    seed: Int
) {
    var sampleIndex: Int = 0
    var phase1: Double = 0.0
    var phase2: Double = 0.0
    var phase3: Double = 0.0
    val rng = Random(seed)
    var lpNoise: Double = 0.0
}

class FlashSoundEngine(private val scope: CoroutineScope) {
    companion object {
        private const val SAMPLE_RATE = 44100
        private const val BLOCK_FRAMES = 512
        private const val MAX_ACTIVE_VOICES = 12
    }

    @Volatile
    private var settings = SoundEngineSettings()

    @Volatile
    private var isMusicPlaying = false

    private val pendingVoices = ConcurrentLinkedQueue<ActiveVoice>()
    private val activeVoices = mutableListOf<ActiveVoice>()
    private val wakeSignal = Channel<Unit>(Channel.CONFLATED)

    private val _telemetry = MutableStateFlow(SoundEngineTelemetry())
    val telemetry: StateFlow<SoundEngineTelemetry> = _telemetry.asStateFlow()

    private var engineJob: Job? = null
    private var audioTrack: AudioTrack? = null
    private var seedCounter = 1
    @Volatile
    private var isReleased = false

    init {
        startMixerLoop()
    }

    fun updateSettings(newSettings: SoundEngineSettings) {
        settings = newSettings
    }

    fun setMusicPlaying(playing: Boolean) {
        isMusicPlaying = playing
    }

    fun onLampTransition(prev0: Boolean, prev1: Boolean, new0: Boolean, new1: Boolean) {
        if (isReleased) return
        val cfg = settings
        if (!cfg.enabled) return
        if (cfg.muteDuringMusic && isMusicPlaying) return

        val c0TurnedOn = !prev0 && new0
        val c1TurnedOn = !prev1 && new1
        val c0TurnedOff = prev0 && !new0
        val c1TurnedOff = prev1 && !new1

        if (!c0TurnedOn && !c1TurnedOn && !c0TurnedOff && !c1TurnedOff) return

        when {
            c0TurnedOn && c1TurnedOn -> {
                enqueueVoice(FlashVoiceKind.BOTH_ON, cfg, "فلش جفت")
            }
            c0TurnedOn -> {
                enqueueVoice(FlashVoiceKind.CH0_ON, cfg, "فلش کانال ۱")
            }
            c1TurnedOn -> {
                enqueueVoice(FlashVoiceKind.CH1_ON, cfg, "فلش کانال ۲")
            }
        }

        if (cfg.triggerOnOffEdge && !c0TurnedOn && !c1TurnedOn && (c0TurnedOff || c1TurnedOff)) {
            enqueueVoice(FlashVoiceKind.OFF_EDGE, cfg, "قطع رله")
        }
    }

    fun triggerManualTest(kind: FlashVoiceKind = FlashVoiceKind.BOTH_ON) {
        if (isReleased) return
        val cfg = settings
        val label = when (kind) {
            FlashVoiceKind.CH0_ON -> "تست کانال ۱"
            FlashVoiceKind.CH1_ON -> "تست کانال ۲"
            FlashVoiceKind.BOTH_ON -> "تست جفت کانال"
            FlashVoiceKind.OFF_EDGE -> "تست قطع رله"
        }
        enqueueVoice(kind, cfg, label)
    }

    private fun enqueueVoice(kind: FlashVoiceKind, cfg: SoundEngineSettings, label: String) {
        val pan = when {
            !cfg.stereoPanning -> 0.5f
            kind == FlashVoiceKind.CH0_ON -> 0.22f
            kind == FlashVoiceKind.CH1_ON -> 0.78f
            else -> 0.5f
        }
        val gainL = cfg.volume * (1.25f - pan).coerceIn(0.25f, 1.0f)
        val gainR = cfg.volume * (0.25f + pan).coerceIn(0.25f, 1.0f)
        val durationSec = voiceDurationSec(cfg.profile, kind)
        val voice = ActiveVoice(
            kind = kind,
            profile = cfg.profile,
            pitch = cfg.pitchMultiplier.coerceIn(0.6f, 1.6f),
            gainLeft = gainL,
            gainRight = gainR,
            durationSamples = (SAMPLE_RATE * durationSec).toInt().coerceAtLeast(512),
            seed = seedCounter++ * 7919
        )
        pendingVoices.offer(voice)
        wakeSignal.trySend(Unit)

        val prev = _telemetry.value
        _telemetry.value = prev.copy(
            triggerCount = prev.triggerCount + 1L,
            lastTriggerLabel = label
        )
    }

    private fun voiceDurationSec(profile: SoundProfile, kind: FlashVoiceKind): Double {
        if (kind == FlashVoiceKind.OFF_EDGE) {
            return if (profile == SoundProfile.HEARTBEAT_SUB) 0.14 else 0.042
        }
        return when (profile) {
            SoundProfile.AUTO_RELAY -> 0.055
            SoundProfile.DRUM_KIT -> if (kind == FlashVoiceKind.CH1_ON) 0.16 else 0.23
            SoundProfile.XENON_STROBE -> 0.105
            SoundProfile.POLICE_CHIRP -> 0.14
            SoundProfile.CYBER_SYNTH -> 0.20
            SoundProfile.HEARTBEAT_SUB -> 0.22
        }
    }

    private fun startMixerLoop() {
        engineJob?.cancel()
        engineJob = scope.launch(Dispatchers.Default) {
            val pcmShort = ShortArray(BLOCK_FRAMES * 2)
            val mixLeft = FloatArray(BLOCK_FRAMES)
            val mixRight = FloatArray(BLOCK_FRAMES)
            var idleBlocks = 0
            var trackStarted = false

            try {
                while (isActive && !isReleased) {
                    drainPendingVoices()

                    if (activeVoices.isEmpty()) {
                        if (trackStarted && idleBlocks < 16) {
                            pcmShort.fill(0)
                            runCatching { audioTrack?.write(pcmShort, 0, pcmShort.size) }
                            idleBlocks++
                            emitIdleTelemetry()
                            continue
                        }
                        if (trackStarted) {
                            runCatching {
                                audioTrack?.pause()
                                audioTrack?.flush()
                            }
                            trackStarted = false
                        }
                        emitIdleTelemetry()
                        val recv = runCatching { wakeSignal.receive() }
                        if (recv.isFailure || isReleased) break
                        idleBlocks = 0
                        continue
                    }

                    idleBlocks = 0
                    val track = ensureAudioTrack()
                    if (track != null && !trackStarted) {
                        runCatching { track.play() }
                        trackStarted = true
                    }

                    mixLeft.fill(0f)
                    mixRight.fill(0f)

                    val iter = activeVoices.iterator()
                    while (iter.hasNext()) {
                        val v = iter.next()
                        renderVoiceBlock(v, mixLeft, mixRight)
                        if (v.sampleIndex >= v.durationSamples) {
                            iter.remove()
                        }
                    }

                    var peakL = 0f
                    var peakR = 0f
                    val waveStep = BLOCK_FRAMES / 28
                    val waveSamples = FloatArray(28)

                    for (i in 0 until BLOCK_FRAMES) {
                        // Soft limiter for zero digital clipping even with stacked voices
                        val l = tanh(mixLeft[i].toDouble()).toFloat()
                        val r = tanh(mixRight[i].toDouble()).toFloat()
                        peakL = max(peakL, abs(l))
                        peakR = max(peakR, abs(r))
                        val wIdx = min(27, i / max(1, waveStep))
                        if (i % max(1, waveStep) == 0) {
                            waveSamples[wIdx] = ((l + r) * 0.5f).coerceIn(-1f, 1f)
                        }
                        pcmShort[i * 2] = (l * 32767f).toInt().coerceIn(-32768, 32767).toShort()
                        pcmShort[i * 2 + 1] = (r * 32767f).toInt().coerceIn(-32768, 32767).toShort()
                    }

                    if (track != null && !isReleased) {
                        runCatching { track.write(pcmShort, 0, pcmShort.size) }
                    }

                    val prev = _telemetry.value
                    _telemetry.value = prev.copy(
                        isActiveAudio = true,
                        peakLevel = max(peakL, peakR).coerceIn(0f, 1f),
                        leftLevel = peakL.coerceIn(0f, 1f),
                        rightLevel = peakR.coerceIn(0f, 1f),
                        waveformSamples = waveSamples.toList()
                    )
                }
            } finally {
                activeVoices.clear()
                pendingVoices.clear()
                runCatching {
                    audioTrack?.pause()
                    audioTrack?.flush()
                    audioTrack?.release()
                }
                audioTrack = null
            }
        }
    }

    private fun drainPendingVoices() {
        while (true) {
            val next = pendingVoices.poll() ?: break
            if (activeVoices.size >= MAX_ACTIVE_VOICES) {
                activeVoices.removeAt(0)
            }
            activeVoices.add(next)
        }
    }

    private fun emitIdleTelemetry() {
        val prev = _telemetry.value
        if (prev.isActiveAudio || prev.peakLevel > 0.01f) {
            _telemetry.value = prev.copy(
                isActiveAudio = false,
                peakLevel = 0f,
                leftLevel = 0f,
                rightLevel = 0f,
                waveformSamples = List(28) { 0f }
            )
        }
    }

    private fun renderVoiceBlock(v: ActiveVoice, outL: FloatArray, outR: FloatArray) {
        val remaining = v.durationSamples - v.sampleIndex
        val frames = min(BLOCK_FRAMES, remaining)
        val dt = 1.0 / SAMPLE_RATE

        for (i in 0 until frames) {
            val t = v.sampleIndex * dt
            val sample = synthesizeSample(v, t, dt).toFloat()
            outL[i] += sample * v.gainLeft
            outR[i] += sample * v.gainRight
            v.sampleIndex++
        }
    }

    private fun synthesizeSample(v: ActiveVoice, t: Double, dt: Double): Double {
        val p = v.pitch.toDouble()
        return when (v.profile) {
            SoundProfile.AUTO_RELAY -> {
                if (v.kind == FlashVoiceKind.OFF_EDGE) {
                    val f1 = 560.0 * p
                    val f2 = 1320.0 * p
                    v.phase1 += 2.0 * PI * f1 * dt
                    v.phase2 += 2.0 * PI * f2 * dt
                    val env = exp(-t * 115.0)
                    val click = (v.rng.nextDouble() * 2.0 - 1.0) * exp(-t * 420.0) * 0.45
                    (sin(v.phase1) * 0.55 + sin(v.phase2) * 0.3 + click) * env * 0.55
                } else {
                    val baseF = when (v.kind) {
                        FlashVoiceKind.CH0_ON -> 880.0 * p
                        FlashVoiceKind.CH1_ON -> 1040.0 * p
                        else -> 820.0 * p
                    }
                    val hiF = baseF * 2.45
                    v.phase1 += 2.0 * PI * baseF * dt
                    v.phase2 += 2.0 * PI * hiF * dt
                    val env = exp(-t * 88.0)
                    val snap = (v.rng.nextDouble() * 2.0 - 1.0) * exp(-t * 480.0) * 0.75
                    val body = sin(v.phase1) * 0.65 + sin(v.phase2) * 0.35
                    (body * env + snap) * 0.85
                }
            }

            SoundProfile.DRUM_KIT -> when (v.kind) {
                FlashVoiceKind.CH0_ON -> {
                    val freq = (46.0 + 135.0 * exp(-t * 34.0)) * p
                    v.phase1 += 2.0 * PI * freq * dt
                    val env = exp(-t * 13.5)
                    val beater = sin(2.0 * PI * 1800.0 * p * t) * exp(-t * 240.0) * 0.35
                    (sin(v.phase1) * env * 1.15 + beater)
                }
                FlashVoiceKind.CH1_ON -> {
                    val bodyFreq = (195.0 + 60.0 * exp(-t * 40.0)) * p
                    v.phase1 += 2.0 * PI * bodyFreq * dt
                    val rawNoise = v.rng.nextDouble() * 2.0 - 1.0
                    v.lpNoise = v.lpNoise * 0.55 + rawNoise * 0.45
                    val hpNoise = rawNoise - v.lpNoise * 0.5
                    val body = sin(v.phase1) * exp(-t * 26.0) * 0.55
                    val snare = hpNoise * exp(-t * 21.0) * 0.75
                    body + snare
                }
                FlashVoiceKind.BOTH_ON -> {
                    val kickFreq = (48.0 + 145.0 * exp(-t * 32.0)) * p
                    v.phase1 += 2.0 * PI * kickFreq * dt
                    val kick = sin(v.phase1) * exp(-t * 12.0) * 0.9
                    val p1 = exp(-t * 90.0)
                    val p2 = if (t > 0.012) exp(-(t - 0.012) * 90.0) else 0.0
                    val p3 = if (t > 0.024) exp(-(t - 0.024) * 28.0) else 0.0
                    val clapPulse = (p1 + p2 + p3) * 0.35
                    val noise = (v.rng.nextDouble() * 2.0 - 1.0) * clapPulse
                    kick + noise
                }
                FlashVoiceKind.OFF_EDGE -> {
                    val raw = v.rng.nextDouble() * 2.0 - 1.0
                    val hp = raw - v.lpNoise
                    v.lpNoise = raw * 0.6 + v.lpNoise * 0.4
                    hp * exp(-t * 130.0) * 0.28
                }
            }

            SoundProfile.XENON_STROBE -> {
                if (v.kind == FlashVoiceKind.OFF_EDGE) {
                    val f = 420.0 * p
                    v.phase1 += 2.0 * PI * f * dt
                    sin(v.phase1) * exp(-t * 110.0) * 0.25
                } else {
                    val startF = when (v.kind) {
                        FlashVoiceKind.CH0_ON -> 2200.0
                        FlashVoiceKind.CH1_ON -> 2600.0
                        else -> 2900.0
                    } * p
                    val f = 190.0 * p + startF * exp(-t * 48.0)
                    v.phase1 += 2.0 * PI * f * dt
                    val arc = (v.rng.nextDouble() * 2.0 - 1.0) * exp(-t * 65.0) * 0.45
                    (sin(v.phase1) * exp(-t * 28.0) * 0.75 + arc)
                }
            }

            SoundProfile.POLICE_CHIRP -> {
                if (v.kind == FlashVoiceKind.OFF_EDGE) {
                    val f = 600.0 * p
                    v.phase1 += 2.0 * PI * f * dt
                    sin(v.phase1) * exp(-t * 140.0) * 0.2
                } else {
                    val f = when (v.kind) {
                        FlashVoiceKind.CH0_ON -> (680.0 + 360.0 * (1.0 - exp(-t * 24.0))) * p
                        FlashVoiceKind.CH1_ON -> (1120.0 + 460.0 * (1.0 - exp(-t * 26.0))) * p
                        else -> (840.0 + 520.0 * sin(2.0 * PI * 18.0 * t)) * p
                    }
                    v.phase1 += 2.0 * PI * f * dt
                    v.phase2 += 2.0 * PI * (f * 1.5) * dt
                    val env = (1.0 - exp(-t * 320.0)) * exp(-t * 22.0)
                    (sin(v.phase1) * 0.68 + sin(v.phase2) * 0.22) * env
                }
            }

            SoundProfile.CYBER_SYNTH -> {
                if (v.kind == FlashVoiceKind.OFF_EDGE) {
                    v.phase1 += 2.0 * PI * (330.0 * p) * dt
                    sin(v.phase1) * exp(-t * 130.0) * 0.2
                } else {
                    val f1 = when (v.kind) {
                        FlashVoiceKind.CH0_ON -> 220.0 * p
                        FlashVoiceKind.CH1_ON -> 329.63 * p
                        else -> 440.0 * p
                    }
                    val f2 = f1 * 1.006
                    val f3 = f1 * 1.5
                    v.phase1 += 2.0 * PI * f1 * dt
                    v.phase2 += 2.0 * PI * f2 * dt
                    v.phase3 += 2.0 * PI * f3 * dt
                    val env = (1.0 - exp(-t * 280.0)) * exp(-t * 16.0)
                    (sin(v.phase1) * 0.5 + sin(v.phase2) * 0.3 + sin(v.phase3) * 0.22) * env
                }
            }

            SoundProfile.HEARTBEAT_SUB -> {
                if (v.kind == FlashVoiceKind.OFF_EDGE) {
                    val f = (42.0 + 32.0 * exp(-t * 26.0)) * p
                    v.phase1 += 2.0 * PI * f * dt
                    val env = (1.0 - exp(-t * 180.0)) * exp(-t * 20.0)
                    sin(v.phase1) * env * 0.55
                } else {
                    val f = (45.0 + 55.0 * exp(-t * 24.0)) * p
                    v.phase1 += 2.0 * PI * f * dt
                    val env = (1.0 - exp(-t * 200.0)) * exp(-t * 14.0)
                    sin(v.phase1) * env * 1.05
                }
            }
        }
    }

    private fun ensureAudioTrack(): AudioTrack? {
        audioTrack?.let { existing ->
            if (existing.state == AudioTrack.STATE_INITIALIZED) return existing
        }
        return runCatching {
            val minBytes = AudioTrack.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_STEREO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            val bufBytes = max(minBytes, BLOCK_FRAMES * 4 * 2)
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setSampleRate(SAMPLE_RATE)
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                        .build()
                )
                .setBufferSizeInBytes(bufBytes)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
            if (track.state == AudioTrack.STATE_INITIALIZED) {
                audioTrack = track
                track
            } else {
                track.release()
                null
            }
        }.getOrNull()
    }

    fun release() {
        isReleased = true
        wakeSignal.close()
        engineJob?.cancel()
        engineJob = null
    }
}
