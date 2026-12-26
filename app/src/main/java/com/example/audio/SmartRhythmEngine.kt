package com.example.audio

import com.example.model.ChoreoPattern
import com.example.model.MusicEnergyPhase
import com.example.model.MusicSettings
import com.example.model.RhythmEngineMode
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Raw multi-band audio features extracted from either live Android Visualizer FFT,
 * decoded PCM WAV frames, or fallback envelope tracking.
 */
data class AudioFrameFeatures(
    val timestampMs: Long,
    val bassFlux: Float,
    val midFlux: Float,
    val highFlux: Float,
    val bassEnergy: Float,
    val midEnergy: Float,
    val highEnergy: Float,
    val leftEnergy: Float = bassFlux * 0.6f + midFlux * 0.4f,
    val rightEnergy: Float = highFlux * 0.6f + midFlux * 0.4f,
    val totalEnergy: Float = (bassEnergy + midEnergy + highEnergy) / 3f
)

/**
 * Real-time choreography decision and telemetry emitted by [SmartRhythmEngine].
 */
data class SmartRhythmOutput(
    val ch0On: Boolean,
    val ch1On: Boolean,
    val detectedBpm: Int,
    val beatConfidence: Float,
    val energyPhase: MusicEnergyPhase,
    val activePattern: ChoreoPattern,
    val beatInBar: Int,
    val beatFlashPulse: Float,
    val dropTriggered: Boolean,
    val normalizedEnergy: Float
)

private data class ScheduledPulse(
    val startOffsetMs: Long,
    val durationMs: Long,
    val ch0: Boolean,
    val ch1: Boolean,
    val flashBoost: Float = 0.85f
)

/**
 * Professional, pure-Kotlin Smart Rhythm Choreography Engine for 2-channel automotive LED kits.
 *
 * Replaces naive 2-band graphic equalizer mapping (bass -> left, treble -> right) with:
 * - 3-band adaptive onset detection (kick / snare / hat) with dynamic peak normalization
 * - Real-time BPM estimator (75–165 BPM octave-folded interval clustering)
 * - Phase-Locked Loop (PLL) tracking beat phase, 4/4 bars, and 8-bar phrases
 * - Musical energy & section detection (Quiet / Breakdown / Groove / Build-up / Drop)
 * - Curated DMX-style choreography sequencer (Both Impact, Ping-Pong, Double Pair,
 *   Both+Split, Call & Response, Drop Stutter, Build-up Accel, Bar Fills, Soft Breathe)
 * - Hardware-friendly pulse timing (safe minimum on/off windows for ESP-07 Wi-Fi kits)
 */
class SmartRhythmEngine {

    // Rolling onset statistics for adaptive thresholding
    private val kickFluxHist = ArrayDeque<Float>(48)
    private val snareFluxHist = ArrayDeque<Float>(48)
    private val hatFluxHist = ArrayDeque<Float>(48)
    private val stereoHist = Array(3) { ArrayDeque<Float>(48) }

    private var prevKickFlux = 0f
    private var prevSnareFlux = 0f
    private var prevHatFlux = 0f
    private val prevStereo = FloatArray(2)

    private var lastKickOnsetMs = -10_000L
    private var lastSnareOnsetMs = -10_000L
    private var lastHatOnsetMs = -10_000L
    private var lastStrongOnsetMs = -10_000L
    private var lastAnyTriggerMs = -10_000L
    private var lastStereoOnMs = LongArray(2) { -10_000L }

    // Hat/snare density timestamps for build-up detection
    private val recentSubOnsetsMs = ArrayDeque<Long>(48)

    // Tempo estimation (IOI histogram in 75..165 BPM range -> 363..800 ms)
    private val strongOnsetTimesMs = ArrayDeque<Long>(24)
    private var estimatedBeatMs = 500f // starts at 120 BPM
    private var beatConfidence = 0f
    private var lastFrameMs = -1L

    // Phase-Locked Loop & musical bar tracking
    private var beatPhase = 0f // 0..1 within current quarter note
    private var beatIndex = 0
    private var offbeatFiredThisBeat = false
    private var lastBeatFiredMs = -10_000L
    private var phaseLocked = false

    // Adaptive energy & song section analysis
    private var peakEnergy = 18f
    private var beatEnvelope = 0f
    private var shortEnergy = 0f
    private var mediumEnergy = 0f
    private var baselineEnergy = 0f
    private var currentPhase = MusicEnergyPhase.QUIET
    private var dropHoldUntilMs = -10_000L
    private var lastDropAtMs = -10_000L

    // Optional offline pre-analysis hints for exact beat lock & drop timing
    private var hintBpm = 0
    private var hintDropsMs: LongArray = LongArray(0)
    private var lastHintedDropMs = -10_000L

    // Choreography sequencer state
    private var activePattern = ChoreoPattern.BOTH_AND_SPLIT
    private var lastRotationBar = -1
    private var patternStepCounter = 0
    private var pingPongSide = 0
    private var dropCycleIndex = 0
    private var rotationCursor = 0

    // Scheduled multi-hit pulse queue (for double taps, fills, drop stutters)
    private val activePulses = mutableListOf<ActiveScheduledPulse>()

    // Lamp hold state
    private var lampCh0 = false
    private var lampCh1 = false
    private var lampOffAtMs = -10_000L
    private var beatFlashPulse = 0f

    // Kick vs. secondary/mid separation & non-overlapping BOTH protection
    private var lastDistinctMidMs = -10_000L
    private var protectBothUntilMs = -10_000L

    // Pattern rotation pools per mode
    private val autoGroovePool = listOf(
        ChoreoPattern.BOTH_AND_SPLIT,
        ChoreoPattern.PING_PONG,
        ChoreoPattern.BOTH_IMPACT,
        ChoreoPattern.DOUBLE_PAIR,
        ChoreoPattern.CALL_RESPONSE
    )

    private val bothFocusPool = listOf(
        ChoreoPattern.BOTH_IMPACT,
        ChoreoPattern.BOTH_AND_SPLIT,
        ChoreoPattern.BOTH_IMPACT,
        ChoreoPattern.CALL_RESPONSE
    )

    private val alternateFocusPool = listOf(
        ChoreoPattern.PING_PONG,
        ChoreoPattern.DOUBLE_PAIR,
        ChoreoPattern.BOTH_AND_SPLIT,
        ChoreoPattern.PING_PONG
    )

    private val clubPool = listOf(
        ChoreoPattern.CALL_RESPONSE,
        ChoreoPattern.PING_PONG,
        ChoreoPattern.BOTH_AND_SPLIT,
        ChoreoPattern.STUTTER_DROP
    )

    fun reset() {
        kickFluxHist.clear()
        snareFluxHist.clear()
        hatFluxHist.clear()
        stereoHist.forEach { it.clear() }
        prevKickFlux = 0f
        prevSnareFlux = 0f
        prevHatFlux = 0f
        prevStereo.fill(0f)
        lastKickOnsetMs = -10_000L
        lastSnareOnsetMs = -10_000L
        lastHatOnsetMs = -10_000L
        lastStrongOnsetMs = -10_000L
        lastAnyTriggerMs = -10_000L
        lastStereoOnMs.fill(-10_000L)
        recentSubOnsetsMs.clear()
        strongOnsetTimesMs.clear()
        estimatedBeatMs = 500f
        beatConfidence = 0f
        lastFrameMs = -1L
        beatPhase = 0f
        beatIndex = 0
        offbeatFiredThisBeat = false
        lastBeatFiredMs = -10_000L
        phaseLocked = false
        peakEnergy = 18f
        beatEnvelope = 0f
        shortEnergy = 0f
        mediumEnergy = 0f
        baselineEnergy = 0f
        currentPhase = MusicEnergyPhase.QUIET
        dropHoldUntilMs = -10_000L
        lastDropAtMs = -10_000L
        hintBpm = 0
        hintDropsMs = LongArray(0)
        lastHintedDropMs = -10_000L
        activePattern = ChoreoPattern.BOTH_AND_SPLIT
        lastRotationBar = -1
        patternStepCounter = 0
        pingPongSide = 0
        dropCycleIndex = 0
        rotationCursor = 0
        activePulses.clear()
        lampCh0 = false
        lampCh1 = false
        lampOffAtMs = -10_000L
        beatFlashPulse = 0f
        lastDistinctMidMs = -10_000L
        protectBothUntilMs = -10_000L
    }

    /**
     * Seeds the engine with offline pre-analyzed BPM and drop timestamps without falsely locking
     * beat phase before the first real kick/snare arrives.
     */
    fun setTrackHints(bpm: Int, dropsMs: LongArray?) {
        if (bpm in 75..165) {
            hintBpm = bpm
            estimatedBeatMs = 60_000f / bpm.toFloat()
            beatConfidence = max(beatConfidence, 0.50f)
        } else {
            hintBpm = 0
        }
        hintDropsMs = dropsMs ?: LongArray(0)
        lastHintedDropMs = -10_000L
        phaseLocked = false
    }

    /**
     * Lightweight high-frequency pulse flush used between slower audio callbacks (e.g., 20 Hz
     * Android Visualizer FFT frames) so scheduled on/off transitions fire on the exact millisecond.
     */
    fun tickScheduledPulses(nowMs: Long, swapChannels: Boolean): SmartRhythmOutput? {
        if (lastFrameMs < 0L) return null
        val prev0 = lampCh0
        val prev1 = lampCh1
        resolveLampOutput(nowMs)
        if (prev0 == lampCh0 && prev1 == lampCh1) return null

        val out0 = if (swapChannels) lampCh1 else lampCh0
        val out1 = if (swapChannels) lampCh0 else lampCh1
        val displayBpm = if (beatConfidence >= 0.2f || strongOnsetTimesMs.size >= 3) {
            (60_000f / estimatedBeatMs).roundToInt().coerceIn(75, 165)
        } else {
            0
        }
        return SmartRhythmOutput(
            ch0On = out0,
            ch1On = out1,
            detectedBpm = displayBpm,
            beatConfidence = beatConfidence,
            energyPhase = currentPhase,
            activePattern = activePattern,
            beatInBar = beatIndex % 4,
            beatFlashPulse = beatFlashPulse.coerceIn(0f, 1f),
            dropTriggered = false,
            normalizedEnergy = beatEnvelope.coerceIn(0f, 1f)
        )
    }

    fun processFrame(
        frame: AudioFrameFeatures,
        settings: MusicSettings,
        trackPositionMs: Long = -1L
    ): SmartRhythmOutput {
        val now = frame.timestampMs
        val dtMs = if (lastFrameMs < 0L) 16L else (now - lastFrameMs).coerceIn(1L, 120L)
        lastFrameMs = now

        // Decay visual beat flash smoothly
        val flashDecay = (dtMs / 210f)
        beatFlashPulse = (beatFlashPulse - flashDecay).coerceAtLeast(0f)

        val mode = settings.effectiveMode
        val sensitivityNorm = (settings.sensitivity.coerceIn(10, 100) / 100f)
        val energyBiasNorm = (settings.energyBias.coerceIn(10, 100) / 100f)
        // Lower kFactor = more sensitive onset detection
        val kFactor = 2.35f - sensitivityNorm * 1.45f

        // Normalize overall energy adaptively so both quiet and loud songs lock cleanly
        val rawTotal = max(frame.totalEnergy, max(frame.bassEnergy * 0.9f, frame.midEnergy * 0.7f))
        if (rawTotal > peakEnergy) {
            peakEnergy = peakEnergy * 0.45f + rawTotal * 0.55f
        } else {
            val decay = if (dtMs > 30L) 0.992f else 0.9965f
            peakEnergy = max(12f, peakEnergy * decay)
        }
        val normEnergy = (rawTotal / peakEnergy).coerceIn(0f, 1.25f)

        // Beat-aware energy envelope holds punch across inter-kick gaps (~320ms release)
        // while tracking drops and breakdowns snappily with minimal lag.
        if (normEnergy > beatEnvelope) {
            beatEnvelope = normEnergy
        } else {
            val envDecay = (dtMs / 320f).coerceIn(0.015f, 0.30f)
            beatEnvelope = (beatEnvelope - envDecay).coerceAtLeast(normEnergy)
        }

        // Update energy EMAs from the musical envelope
        val aShort = (dtMs / 380f).coerceIn(0.015f, 0.30f)
        val aMed = (dtMs / 2600f).coerceIn(0.005f, 0.14f)
        val aBase = (dtMs / 8500f).coerceIn(0.001f, 0.06f)
        shortEnergy += (beatEnvelope - shortEnergy) * aShort
        mediumEnergy += (beatEnvelope - mediumEnergy) * aMed
        if (baselineEnergy <= 0.001f && beatEnvelope > 0.05f) {
            baselineEnergy = beatEnvelope
        } else {
            baselineEnergy += (beatEnvelope - baselineEnergy) * aBase
        }

        // Scale minimum flux floor gently for quieter real songs / alarm clips
        val floorScale = (peakEnergy / 28f).coerceIn(0.32f, 1.0f)

        // 1. Detect 3-band adaptive onsets (Kick / Snare / Hat)
        val kickHit = detectOnset(
            value = frame.bassFlux,
            prev = prevKickFlux,
            history = kickFluxHist,
            kFactor = kFactor,
            floorMin = (2.2f + (1f - sensitivityNorm) * 4.5f) * floorScale,
            energyOk = frame.bassEnergy > peakEnergy * (0.20f - sensitivityNorm * 0.08f) || frame.bassFlux > 10f * floorScale,
            nowMs = now,
            lastTimeMs = lastKickOnsetMs,
            refractoryMs = 195L
        )
        prevKickFlux = frame.bassFlux
        if (kickHit) lastKickOnsetMs = now

        val snareHit = detectOnset(
            value = frame.midFlux,
            prev = prevSnareFlux,
            history = snareFluxHist,
            kFactor = kFactor + 0.15f,
            floorMin = (2.0f + (1f - sensitivityNorm) * 4.0f) * floorScale,
            energyOk = frame.midEnergy > peakEnergy * 0.12f || frame.midFlux > 9f * floorScale,
            nowMs = now,
            lastTimeMs = lastSnareOnsetMs,
            refractoryMs = 150L
        )
        prevSnareFlux = frame.midFlux
        if (snareHit) lastSnareOnsetMs = now

        val hatHit = detectOnset(
            value = frame.highFlux,
            prev = prevHatFlux,
            history = hatFluxHist,
            kFactor = kFactor + 0.25f,
            floorMin = (2.2f + (1f - sensitivityNorm) * 4.2f) * floorScale,
            energyOk = frame.highEnergy > peakEnergy * 0.08f || frame.highFlux > 8f * floorScale,
            nowMs = now,
            lastTimeMs = lastHatOnsetMs,
            refractoryMs = 95L
        )
        prevHatFlux = frame.highFlux
        if (hatHit) lastHatOnsetMs = now

        if (snareHit || hatHit) {
            recentSubOnsetsMs.addLast(now)
        }
        while (recentSubOnsetsMs.isNotEmpty() && now - recentSubOnsetsMs.first() > 2200L) {
            recentSubOnsetsMs.removeFirst()
        }

        // Distinguish strong kick/bass hits (BOTH) from distinct mid/snare/clap hits (L/R)
        val distinctMidHit = snareHit && (!kickHit || frame.midFlux >= frame.bassFlux * 0.78f)
        if (distinctMidHit) {
            lastDistinctMidMs = now
        }
        val hasDistinctMidActivity = (now - lastDistinctMidMs) < 3500L
        val isStrongKick = kickHit && (
            !distinctMidHit && (
                frame.bassEnergy >= max(frame.midEnergy * 0.90f, peakEnergy * 0.28f) ||
                frame.bassFlux >= frame.midFlux * 1.05f
            ) || (
                frame.bassFlux >= frame.midFlux * 1.25f &&
                frame.bassEnergy >= frame.midEnergy * 1.10f
            )
        )

        // 2. Real-time tempo tracking from Kick + strong Snare onsets
        val strongOnset = kickHit || (snareHit && !kickHit && now - lastStrongOnsetMs > 230L && frame.midFlux > frame.bassFlux * 0.85f)
        if (strongOnset) {
            registerStrongOnsetForTempo(now)
            lastStrongOnsetMs = now
        }

        // 3. Classify musical energy section (Quiet / Breakdown / Groove / Build-up / Drop)
        val dropTriggered = updateEnergySection(now, normEnergy, kickHit, trackPositionMs)

        // 4. Stereo Direct Mode (optional mode for L/R separated tracks)
        if (mode == RhythmEngineMode.STEREO_LR) {
            return processStereoDirect(
                frame = frame,
                settings = settings,
                kFactor = kFactor,
                now = now,
                dropTriggered = dropTriggered,
                normEnergy = normEnergy
            )
        }

        // 5. Phase-Locked Loop (PLL) & Choreography Triggering
        advancePllAndChoreography(
            now = now,
            dtMs = dtMs,
            mode = mode,
            energyBiasNorm = energyBiasNorm,
            kickHit = kickHit,
            snareHit = snareHit,
            hatHit = hatHit,
            isStrongKick = isStrongKick,
            distinctMidHit = distinctMidHit,
            hasDistinctMidActivity = hasDistinctMidActivity,
            strongOnset = strongOnset,
            dropTriggered = dropTriggered,
            normEnergy = normEnergy
        )

        // 6. Execute scheduled micro-choreography queue or hold timer
        resolveLampOutput(now)

        val displayBpm = if (beatConfidence >= 0.2f || strongOnsetTimesMs.size >= 3) {
            (60_000f / estimatedBeatMs).roundToInt().coerceIn(75, 165)
        } else {
            0
        }

        val out0 = if (settings.swapChannels) lampCh1 else lampCh0
        val out1 = if (settings.swapChannels) lampCh0 else lampCh1

        return SmartRhythmOutput(
            ch0On = out0,
            ch1On = out1,
            detectedBpm = displayBpm,
            beatConfidence = beatConfidence,
            energyPhase = currentPhase,
            activePattern = activePattern,
            beatInBar = beatIndex % 4,
            beatFlashPulse = beatFlashPulse.coerceIn(0f, 1f),
            dropTriggered = dropTriggered,
            normalizedEnergy = normEnergy.coerceIn(0f, 1f)
        )
    }

    private fun detectOnset(
        value: Float,
        prev: Float,
        history: ArrayDeque<Float>,
        kFactor: Float,
        floorMin: Float,
        energyOk: Boolean,
        nowMs: Long,
        lastTimeMs: Long,
        refractoryMs: Long
    ): Boolean {
        val triggered = if (history.size >= 4 && energyOk && nowMs - lastTimeMs >= refractoryMs) {
            var sum = 0f
            for (v in history) sum += v
            val avg = sum / history.size
            var sq = 0f
            for (v in history) {
                val d = v - avg
                sq += d * d
            }
            val sd = sqrt(sq / history.size)
            val threshold = avg + kFactor * sd + floorMin
            value > threshold && value >= prev * 0.90f
        } else {
            false
        }
        history.addLast(value)
        if (history.size > 40) history.removeFirst()
        return triggered
    }

    private fun registerStrongOnsetForTempo(nowMs: Long) {
        if (strongOnsetTimesMs.isNotEmpty()) {
            val dt = nowMs - strongOnsetTimesMs.last()
            if (dt < 170L) return // ignore micro-flam
            if (dt > 2400L) {
                // Song paused or long silence -> start fresh tempo cluster
                strongOnsetTimesMs.clear()
                beatConfidence *= 0.35f
            }
        }
        strongOnsetTimesMs.addLast(nowMs)
        if (strongOnsetTimesMs.size > 18) strongOnsetTimesMs.removeFirst()

        if (strongOnsetTimesMs.size < 4) return

        // Octave-fold all pairwise adjacent & skip-1 intervals into 75..165 BPM (363..800 ms)
        val candidates = mutableListOf<Float>()
        val list = strongOnsetTimesMs.toList()
        for (i in 1 until list.size) {
            val gap1 = (list[i] - list[i - 1]).toFloat()
            foldIntervalToBpmRange(gap1)?.let { candidates.add(it) }
            if (i >= 2) {
                val gap2 = (list[i] - list[i - 2]).toFloat()
                foldIntervalToBpmRange(gap2)?.let { candidates.add(it) }
            }
        }
        if (candidates.size < 3) return

        // Cluster consensus: find the candidate with the largest neighbor support within ±32ms
        var bestCenter = estimatedBeatMs
        var bestWeight = -1f
        val tolerance = 32f
        for (c in candidates) {
            var weight = 0f
            for (o in candidates) {
                val diff = abs(o - c)
                if (diff <= tolerance) {
                    weight += 1f - (diff / tolerance) * 0.45f
                }
            }
            // Slight preference toward current tempo to prevent octave jumps
            if (abs(c - estimatedBeatMs) <= 28f && beatConfidence > 0.35f) {
                weight += 0.75f
            }
            if (weight > bestWeight) {
                bestWeight = weight
                bestCenter = c
            }
        }

        // Compute weighted mean of the winning cluster
        var sumVal = 0f
        var sumW = 0f
        for (o in candidates) {
            val diff = abs(o - bestCenter)
            if (diff <= tolerance) {
                val w = 1f - (diff / tolerance) * 0.45f
                sumVal += o * w
                sumW += w
            }
        }
        if (sumW > 0f) {
            val rawTarget = (sumVal / sumW).coerceIn(363f, 800f)
            // Keep tempo anchored lightly to pre-analyzed global BPM to prevent mid-track octave drift
            val targetBeatMs = if (hintBpm in 75..165) {
                val hintBeat = 60_000f / hintBpm.toFloat()
                if (abs(rawTarget - hintBeat) <= 65f) {
                    hintBeat * 0.55f + rawTarget * 0.45f
                } else {
                    hintBeat
                }
            } else {
                rawTarget
            }
            val smoothAlpha = if (beatConfidence < 0.35f) 0.42f else 0.16f
            estimatedBeatMs = estimatedBeatMs * (1f - smoothAlpha) + targetBeatMs * smoothAlpha
            val rawConf = (bestWeight / (candidates.size * 0.62f)).coerceIn(0f, 1f)
            beatConfidence = beatConfidence * 0.7f + rawConf * 0.3f
        }
    }

    private fun foldIntervalToBpmRange(rawMs: Float): Float? {
        if (rawMs < 160f || rawMs > 2200f) return null
        var v = rawMs
        while (v < 363f) v *= 2f
        while (v > 800f) v *= 0.5f
        return if (v in 363f..800f) v else null
    }

    private fun updateEnergySection(
        nowMs: Long,
        normEnergy: Float,
        kickHit: Boolean,
        trackPositionMs: Long
    ): Boolean {
        val timeSinceBeat = nowMs - lastStrongOnsetMs
        val subDensity = recentSubOnsetsMs.size / 2.2f // onsets per second
        val slope = shortEnergy - mediumEnergy
        var dropTriggered = false

        val isQuiet = (shortEnergy < 0.11f && timeSinceBeat > 1300L) ||
            (normEnergy < 0.04f && timeSinceBeat > 650L)

        if (isQuiet) {
            currentPhase = MusicEnergyPhase.QUIET
            return false
        }

        // Exact offline-detected drop timestamp check when pre-analysis map is active
        val canTriggerDrop = nowMs - lastDropAtMs > (estimatedBeatMs * 6f).toLong().coerceAtLeast(2600L)
        if (canTriggerDrop && trackPositionMs >= 0L && hintDropsMs.isNotEmpty()) {
            for (dropMs in hintDropsMs) {
                if (dropMs == lastHintedDropMs) continue
                if (trackPositionMs in (dropMs - 90L)..(dropMs + 180L)) {
                    lastHintedDropMs = dropMs
                    lastDropAtMs = nowMs
                    dropHoldUntilMs = nowMs + (estimatedBeatMs * 7.5f).toLong().coerceAtLeast(2800L)
                    currentPhase = MusicEnergyPhase.DROP
                    return true
                }
                if (dropMs > trackPositionMs + 200L) break
            }
        }

        // Detect dramatic drop / chorus hit
        val surgeFromBuild = currentPhase == MusicEnergyPhase.BUILDUP && kickHit && shortEnergy > mediumEnergy * 1.10f
        val suddenImpact = kickHit &&
            shortEnergy > mediumEnergy * 1.24f &&
            shortEnergy > baselineEnergy * 1.16f &&
            normEnergy > 0.58f

        if (canTriggerDrop && (surgeFromBuild || suddenImpact)) {
            dropTriggered = true
            lastDropAtMs = nowMs
            dropHoldUntilMs = nowMs + (estimatedBeatMs * 7.5f).toLong().coerceAtLeast(2800L)
            currentPhase = MusicEnergyPhase.DROP
            return true
        }

        val steadyKickGroove = (nowMs - lastKickOnsetMs) < (estimatedBeatMs * 1.8f).toLong() && beatConfidence >= 0.25f

        currentPhase = when {
            nowMs < dropHoldUntilMs -> MusicEnergyPhase.DROP
            slope > 0.075f && subDensity >= 2.2f && shortEnergy >= 0.34f -> MusicEnergyPhase.BUILDUP
            !steadyKickGroove && shortEnergy < (baselineEnergy * 0.68f).coerceAtLeast(0.22f) && subDensity < 2.2f -> MusicEnergyPhase.BREAKDOWN
            shortEnergy < (baselineEnergy * 0.50f) && subDensity < 2.0f -> MusicEnergyPhase.BREAKDOWN
            else -> MusicEnergyPhase.GROOVE
        }
        return dropTriggered
    }

    private fun advancePllAndChoreography(
        now: Long,
        dtMs: Long,
        mode: RhythmEngineMode,
        energyBiasNorm: Float,
        kickHit: Boolean,
        snareHit: Boolean,
        hatHit: Boolean,
        isStrongKick: Boolean,
        distinctMidHit: Boolean,
        hasDistinctMidActivity: Boolean,
        strongOnset: Boolean,
        dropTriggered: Boolean,
        normEnergy: Float
    ) {
        val prevPhase = beatPhase
        beatPhase += dtMs / estimatedBeatMs

        var fireBeat = false
        var fireOffbeat = false
        var isPllFreewheel = false

        // On a sudden DROP downbeat, snap the PLL phase & bar to beat 1 for massive impact!
        if (dropTriggered) {
            beatPhase = 0f
            phaseLocked = true
            beatIndex = (beatIndex / 4 + 1) * 4 // snap to fresh bar downbeat
            offbeatFiredThisBeat = false
            fireBeat = true
        } else if (strongOnset) {
            val minBeatGapMs = (estimatedBeatMs * 0.56f).toLong().coerceAtLeast(210L)
            val canFireNow = now - lastBeatFiredMs >= minBeatGapMs
            val nearStart = beatPhase <= 0.34f
            val nearEnd = beatPhase >= 0.66f

            if (!phaseLocked && canFireNow) {
                // First real kick/snare locks the PLL straight onto the beat with zero startup delay!
                beatPhase = 0f
                phaseLocked = true
                beatIndex++
                offbeatFiredThisBeat = false
                fireBeat = true
            } else if (kickHit && canFireNow && now - lastBeatFiredMs >= (estimatedBeatMs * 0.72f).toLong()) {
                // Real kick overrides any PLL drift immediately so lights never lag behind the drum
                beatPhase = 0f
                phaseLocked = true
                beatIndex++
                offbeatFiredThisBeat = false
                fireBeat = true
            } else if (nearEnd && canFireNow) {
                // Real drum landed just slightly ahead of PLL -> fire immediately on the drum!
                beatPhase = 0f
                phaseLocked = true
                beatIndex++
                offbeatFiredThisBeat = false
                fireBeat = true
            } else if (nearStart && canFireNow) {
                // Real drum just arrived right on the beat window
                beatPhase = 0f
                phaseLocked = true
                beatIndex++
                offbeatFiredThisBeat = false
                fireBeat = true
            } else if (beatConfidence < 0.35f && canFireNow) {
                // Still discovering BPM: lock straight onto the real beat!
                beatPhase = 0f
                beatIndex++
                offbeatFiredThisBeat = false
                fireBeat = true
            } else if (nearStart) {
                // Slight phase correction without double-firing
                beatPhase *= 0.35f
            } else if (beatPhase in 0.34f..0.66f && kickHit) {
                // Gently pull phase toward the real kick even in mid-beat syncopation
                beatPhase *= 0.75f
            }
        }

        // PLL free-wheel crossing when tempo is confidently locked (keeps rhythm sitting even across syncopated gaps)
        if (!fireBeat && beatPhase >= 1.0f) {
            beatPhase -= 1.0f
            val recentAudioActive = (now - lastStrongOnsetMs) < (estimatedBeatMs * 3.5f).toLong() ||
                normEnergy > 0.20f
            if (recentAudioActive && phaseLocked && beatConfidence >= 0.28f && currentPhase != MusicEnergyPhase.QUIET) {
                beatIndex++
                offbeatFiredThisBeat = false
                fireBeat = true
                isPllFreewheel = true
            }
        }

        // Detect offbeat ("and" of the beat) for club groove, build-ups, and bar fills
        if (!fireBeat && !offbeatFiredThisBeat && prevPhase < 0.5f && beatPhase >= 0.5f) {
            val clubOrHighEnergy = mode == RhythmEngineMode.SMART_CLUB ||
                currentPhase == MusicEnergyPhase.DROP ||
                currentPhase == MusicEnergyPhase.BUILDUP ||
                energyBiasNorm >= 0.68f
            val allowOffbeat = clubOrHighEnergy &&
                mode != RhythmEngineMode.SMART_BOTH &&
                currentPhase != MusicEnergyPhase.QUIET &&
                currentPhase != MusicEnergyPhase.BREAKDOWN &&
                now >= protectBothUntilMs &&
                (hatHit || snareHit || beatConfidence >= 0.4f)
            if (allowOffbeat) {
                offbeatFiredThisBeat = true
                fireOffbeat = true
            }
        }

        if (currentPhase == MusicEnergyPhase.QUIET) {
            activePattern = ChoreoPattern.IDLE
            activePulses.clear()
            protectBothUntilMs = -10_000L
            return
        }

        if (fireBeat) {
            lastBeatFiredMs = now
            selectPatternForCurrentBar(mode, dropTriggered)
            scheduleBeatChoreography(
                now = now,
                mode = mode,
                energyBiasNorm = energyBiasNorm,
                dropTriggered = dropTriggered,
                isStrongKick = isStrongKick,
                distinctMidHit = distinctMidHit,
                hasDistinctMidActivity = hasDistinctMidActivity,
                isPllFreewheel = isPllFreewheel
            )
        } else if (fireOffbeat) {
            scheduleOffbeatAccent(
                now = now,
                mode = mode,
                energyBiasNorm = energyBiasNorm,
                accentHit = snareHit || hatHit
            )
        }
    }

    private fun selectPatternForCurrentBar(mode: RhythmEngineMode, dropTriggered: Boolean) {
        val barNumber = beatIndex / 4
        val beatInBar = beatIndex % 4

        if (dropTriggered) {
            activePattern = if (dropCycleIndex % 2 == 0) ChoreoPattern.BOTH_IMPACT else ChoreoPattern.STUTTER_DROP
            dropCycleIndex++
            lastRotationBar = barNumber
            patternStepCounter = 0
            return
        }

        when (currentPhase) {
            MusicEnergyPhase.QUIET -> {
                activePattern = ChoreoPattern.IDLE
                return
            }
            MusicEnergyPhase.BREAKDOWN -> {
                activePattern = ChoreoPattern.SLOW_BREATHE
                return
            }
            MusicEnergyPhase.BUILDUP -> {
                activePattern = ChoreoPattern.BUILD_ACCEL
                return
            }
            MusicEnergyPhase.DROP -> {
                // Switch aggressively every 2 bars during drops
                if (barNumber != lastRotationBar && barNumber % 2 == 0) {
                    lastRotationBar = barNumber
                    activePattern = when (mode) {
                        RhythmEngineMode.SMART_BOTH -> ChoreoPattern.BOTH_IMPACT
                        RhythmEngineMode.SMART_ALTERNATE -> if (dropCycleIndex % 2 == 0) ChoreoPattern.PING_PONG else ChoreoPattern.STUTTER_DROP
                        else -> when (dropCycleIndex % 3) {
                            0 -> ChoreoPattern.BOTH_IMPACT
                            1 -> ChoreoPattern.STUTTER_DROP
                            else -> ChoreoPattern.CALL_RESPONSE
                        }
                    }
                    dropCycleIndex++
                    patternStepCounter = 0
                }
                return
            }
            MusicEnergyPhase.GROOVE -> {
                // Rotate choreography every 4 bars so the light show feels structured and musical
                if (lastRotationBar < 0 || (beatInBar == 0 && barNumber != lastRotationBar && barNumber % 4 == 0)) {
                    val pool = when (mode) {
                        RhythmEngineMode.SMART_AUTO -> autoGroovePool
                        RhythmEngineMode.SMART_BOTH -> bothFocusPool
                        RhythmEngineMode.SMART_ALTERNATE -> alternateFocusPool
                        RhythmEngineMode.SMART_CLUB -> clubPool
                        RhythmEngineMode.STEREO_LR -> autoGroovePool
                    }
                    activePattern = pool[rotationCursor % pool.size]
                    rotationCursor++
                    lastRotationBar = barNumber
                    patternStepCounter = 0
                }
            }
        }
    }

    private fun scheduleBeatChoreography(
        now: Long,
        mode: RhythmEngineMode,
        energyBiasNorm: Float,
        dropTriggered: Boolean,
        isStrongKick: Boolean,
        distinctMidHit: Boolean,
        hasDistinctMidActivity: Boolean,
        isPllFreewheel: Boolean
    ) {
        val beatInBar = beatIndex % 4
        val barInPhrase = (beatIndex / 4) % 4
        val isBarTurnaround = !hasDistinctMidActivity &&
            !isStrongKick &&
            barInPhrase == 3 &&
            beatInBar == 3 &&
            currentPhase != MusicEnergyPhase.BREAKDOWN
        val beatMs = estimatedBeatMs.toLong().coerceIn(360L, 800L)
        // Crisp, ESP-07-friendly hold proportional to beat length (clear on/off separation)
        val punchMs = (beatMs * (0.26f + energyBiasNorm * 0.12f)).toLong().coerceIn(90L, 195L)
        val snapMs = (beatMs * 0.20f).toLong().coerceIn(80L, 125L)
        val stepGapMs = (beatMs * 0.28f).toLong().coerceIn(130L, 190L)

        // Fresh drop downbeat ALWAYS gets an unmistakable double-punch BOTH hit (protected from L/R overlap)
        if (dropTriggered) {
            val secondOffset = (beatMs * 0.50f).toLong().coerceAtLeast(155L)
            enqueueSequence(
                now,
                listOf(
                    ScheduledPulse(0L, punchMs + 20L, ch0 = true, ch1 = true, flashBoost = 1.0f),
                    ScheduledPulse(secondOffset, snapMs + 10L, ch0 = true, ch1 = true, flashBoost = 0.94f)
                ),
                protectBoth = true
            )
            return
        }

        // Real mixed-instrument tracks: keep strong kick/bass beats strictly BOTH and
        // non-kick/snare/clap beats strictly alternating L/R with zero overlap.
        if (hasDistinctMidActivity && mode != RhythmEngineMode.SMART_ALTERNATE) {
            if (isStrongKick && !distinctMidHit) {
                enqueueSingle(now, punchMs, ch0 = true, ch1 = true, flashBoost = 1.0f, protectBoth = true)
                return
            }
            if (!isStrongKick && (distinctMidHit || !isPllFreewheel || mode != RhythmEngineMode.SMART_BOTH)) {
                // Do not cut off an active strong BOTH kick pulse
                if (now < protectBothUntilMs) return
                val left = (pingPongSide++ % 2 == 0)
                val dur = if (distinctMidHit) punchMs else snapMs + 10L
                enqueueSingle(now, dur, ch0 = left, ch1 = !left, flashBoost = 0.86f)
                return
            }
            if (mode == RhythmEngineMode.SMART_BOTH) {
                enqueueSingle(now, punchMs, ch0 = true, ch1 = true, flashBoost = 0.96f, protectBoth = true)
                return
            }
        }

        // Kick-only or minimalist loops: structured DMX-style bar turnaround and choreography pools
        if (isBarTurnaround && currentPhase != MusicEnergyPhase.BUILDUP) {
            enqueueSequence(
                now,
                listOf(
                    ScheduledPulse(0L, snapMs, ch0 = true, ch1 = false, flashBoost = 0.85f),
                    ScheduledPulse(stepGapMs, snapMs, ch0 = false, ch1 = true, flashBoost = 0.90f),
                    ScheduledPulse(stepGapMs * 2L, snapMs + 15L, ch0 = true, ch1 = true, flashBoost = 1.0f)
                ),
                protectBoth = true
            )
            return
        }

        when (activePattern) {
            ChoreoPattern.IDLE -> Unit

            ChoreoPattern.SLOW_BREATHE -> {
                // Restrained, classy single-lamp pulse on beats 1 & 3 only
                if (beatInBar == 0 || beatInBar == 2) {
                    val left = (pingPongSide++ % 2 == 0)
                    enqueueSingle(now, (punchMs + 45L).coerceAtMost(240L), ch0 = left, ch1 = !left, flashBoost = 0.65f)
                }
            }

            ChoreoPattern.BOTH_IMPACT -> {
                enqueueSingle(now, punchMs, ch0 = true, ch1 = true, flashBoost = 1.0f)
            }

            ChoreoPattern.PING_PONG -> {
                val left = (pingPongSide++ % 2 == 0)
                enqueueSingle(now, punchMs, ch0 = left, ch1 = !left, flashBoost = 0.9f)
            }

            ChoreoPattern.DOUBLE_PAIR -> {
                // L, L, R, R across the 4-beat bar
                val left = beatInBar < 2
                enqueueSingle(now, punchMs, ch0 = left, ch1 = !left, flashBoost = 0.9f)
            }

            ChoreoPattern.BOTH_AND_SPLIT -> {
                // Beat 1: BOTH! Beat 2: Left! Beat 3: BOTH! Beat 4: Right!
                when (beatInBar) {
                    0, 2 -> enqueueSingle(now, punchMs, ch0 = true, ch1 = true, flashBoost = 1.0f)
                    1 -> enqueueSingle(now, punchMs - 10L, ch0 = true, ch1 = false, flashBoost = 0.82f)
                    else -> enqueueSingle(now, punchMs - 10L, ch0 = false, ch1 = true, flashBoost = 0.82f)
                }
            }

            ChoreoPattern.CALL_RESPONSE -> {
                when (beatInBar) {
                    0 -> enqueueSingle(now, punchMs + 10L, ch0 = true, ch1 = true, flashBoost = 1.0f)
                    1 -> enqueueSingle(now, punchMs, ch0 = true, ch1 = false, flashBoost = 0.84f)
                    2 -> {
                        // Crisp double-tap response synced to 8th note
                        val halfBeat = (beatMs * 0.46f).toLong().coerceAtLeast(115L)
                        enqueueSequence(
                            now,
                            listOf(
                                ScheduledPulse(0L, snapMs, ch0 = true, ch1 = false, flashBoost = 0.86f),
                                ScheduledPulse(halfBeat, snapMs, ch0 = false, ch1 = true, flashBoost = 0.92f)
                            )
                        )
                    }
                    else -> enqueueSingle(now, punchMs, ch0 = false, ch1 = true, flashBoost = 0.88f)
                }
            }

            ChoreoPattern.STUTTER_DROP -> {
                // Explosive synced L/R + BOTH micro-choreography on beats 1 & 3, punch on 2 & 4
                val halfBeat = (beatMs * 0.48f).toLong().coerceAtLeast(115L)
                when (beatInBar) {
                    0 -> enqueueSequence(
                        now,
                        listOf(
                            ScheduledPulse(0L, snapMs + 10L, ch0 = true, ch1 = true, flashBoost = 1.0f),
                            ScheduledPulse(halfBeat, snapMs, ch0 = true, ch1 = false, flashBoost = 0.85f)
                        )
                    )
                    1 -> enqueueSequence(
                        now,
                        listOf(
                            ScheduledPulse(0L, snapMs, ch0 = false, ch1 = true, flashBoost = 0.90f),
                            ScheduledPulse(halfBeat, snapMs, ch0 = true, ch1 = true, flashBoost = 0.96f)
                        )
                    )
                    2 -> enqueueSingle(now, punchMs + 15L, ch0 = true, ch1 = true, flashBoost = 1.0f)
                    else -> enqueueSequence(
                        now,
                        listOf(
                            ScheduledPulse(0L, snapMs, ch0 = true, ch1 = false, flashBoost = 0.88f),
                            ScheduledPulse(halfBeat, snapMs, ch0 = false, ch1 = true, flashBoost = 0.95f)
                        )
                    )
                }
            }

            ChoreoPattern.BUILD_ACCEL -> {
                // Rising tension: alternating on beat, accelerating to eighth-note double taps near bar 3/4
                val highTension = (beatInBar >= 2) || mode == RhythmEngineMode.SMART_CLUB
                if (highTension) {
                    val halfBeat = (beatMs * 0.46f).toLong().coerceAtLeast(115L)
                    val firstLeft = (patternStepCounter++ % 2 == 0)
                    enqueueSequence(
                        now,
                        listOf(
                            ScheduledPulse(0L, snapMs, ch0 = firstLeft, ch1 = !firstLeft, flashBoost = 0.88f),
                            ScheduledPulse(halfBeat, snapMs, ch0 = !firstLeft, ch1 = firstLeft, flashBoost = 0.94f)
                        )
                    )
                } else {
                    val left = (patternStepCounter++ % 2 == 0)
                    enqueueSingle(now, snapMs + 15L, ch0 = left, ch1 = !left, flashBoost = 0.80f)
                }
            }

            ChoreoPattern.BAR_FILL, ChoreoPattern.STEREO_DIRECT -> {
                val left = (pingPongSide++ % 2 == 0)
                enqueueSingle(now, punchMs, ch0 = left, ch1 = !left, flashBoost = 0.85f)
            }
        }
    }

    private fun scheduleOffbeatAccent(
        now: Long,
        mode: RhythmEngineMode,
        energyBiasNorm: Float,
        accentHit: Boolean
    ) {
        // Never interrupt an active BOTH kick pulse or queued multi-hit sequence
        if (now < protectBothUntilMs) return
        if (activePulses.any { now < it.endMs + 45L }) return
        if (now - lastAnyTriggerMs < 140L) return
        if (mode == RhythmEngineMode.SMART_BOTH) return

        val shouldFire = when {
            currentPhase == MusicEnergyPhase.BUILDUP -> true
            currentPhase == MusicEnergyPhase.DROP -> true
            mode == RhythmEngineMode.SMART_CLUB -> accentHit || energyBiasNorm >= 0.55f
            energyBiasNorm >= 0.72f -> accentHit && (beatIndex % 2 == 1)
            else -> false
        }
        if (!shouldFire) return

        val offbeatMs = (estimatedBeatMs * 0.16f).toLong().coerceIn(75L, 105L)
        when (activePattern) {
            ChoreoPattern.BOTH_IMPACT -> {
                if (currentPhase == MusicEnergyPhase.DROP && accentHit) {
                    val left = (pingPongSide++ % 2 == 0)
                    enqueueSingle(now, offbeatMs, ch0 = left, ch1 = !left, flashBoost = 0.65f)
                }
            }
            ChoreoPattern.PING_PONG, ChoreoPattern.DOUBLE_PAIR -> {
                if (accentHit || currentPhase == MusicEnergyPhase.DROP) {
                    val left = (pingPongSide++ % 2 == 0)
                    enqueueSingle(now, offbeatMs, ch0 = left, ch1 = !left, flashBoost = 0.60f)
                }
            }
            ChoreoPattern.BOTH_AND_SPLIT -> {
                val beatInBar = beatIndex % 4
                if (beatInBar == 1 || beatInBar == 3) {
                    val left = beatInBar == 3
                    enqueueSingle(now, offbeatMs, ch0 = left, ch1 = !left, flashBoost = 0.62f)
                }
            }
            else -> Unit
        }
    }

    private fun enqueueSingle(
        now: Long,
        durationMs: Long,
        ch0: Boolean,
        ch1: Boolean,
        flashBoost: Float,
        protectBoth: Boolean = (ch0 && ch1)
    ) {
        activePulses.clear()
        val safeDur = durationMs.coerceIn(75L, 260L)
        activePulses.add(ActiveScheduledPulse(now, now + safeDur, ch0, ch1, flashBoost))
        if (protectBoth && ch0 && ch1) {
            protectBothUntilMs = now + safeDur + 55L
        }
        lastAnyTriggerMs = now
        beatFlashPulse = max(beatFlashPulse, flashBoost)
    }

    private fun enqueueSequence(
        now: Long,
        pulses: List<ScheduledPulse>,
        protectBoth: Boolean = false
    ) {
        activePulses.clear()
        var maxEnd = now
        for (p in pulses) {
            val start = now + p.startOffsetMs.coerceAtLeast(0L)
            val end = start + p.durationMs.coerceIn(75L, 260L)
            activePulses.add(ActiveScheduledPulse(start, end, p.ch0, p.ch1, p.flashBoost))
            if (end > maxEnd) maxEnd = end
        }
        if (protectBoth || pulses.any { it.ch0 && it.ch1 }) {
            protectBothUntilMs = max(protectBothUntilMs, maxEnd + 55L)
        }
        lastAnyTriggerMs = now
        pulses.firstOrNull()?.let {
            beatFlashPulse = max(beatFlashPulse, it.flashBoost)
        }
    }

    private fun resolveLampOutput(now: Long) {
        activePulses.removeAll { now >= it.endMs }
        val active = activePulses.firstOrNull { now >= it.startMs && now < it.endMs }
        if (active != null) {
            if (!lampCh0 && !lampCh1 && (active.ch0 || active.ch1)) {
                beatFlashPulse = max(beatFlashPulse, active.flashBoost)
            }
            lampCh0 = active.ch0
            lampCh1 = active.ch1
            lampOffAtMs = active.endMs
        } else if (now >= lampOffAtMs) {
            lampCh0 = false
            lampCh1 = false
        }
    }

    private fun processStereoDirect(
        frame: AudioFrameFeatures,
        settings: MusicSettings,
        kFactor: Float,
        now: Long,
        dropTriggered: Boolean,
        normEnergy: Float
    ): SmartRhythmOutput {
        activePattern = ChoreoPattern.STEREO_DIRECT
        val sep = settings.separation.coerceIn(0, 100) / 100f
        val inputs = if (settings.swapChannels) {
            floatArrayOf(frame.rightEnergy, frame.leftEnergy)
        } else {
            floatArrayOf(frame.leftEnergy, frame.rightEnergy)
        }

        fun threshold(deque: ArrayDeque<Float>): Float {
            if (deque.isEmpty()) return 2f
            var s = 0f
            for (v in deque) s += v
            val m = s / deque.size
            var sq = 0f
            for (v in deque) {
                val d = v - m
                sq += d * d
            }
            val sd = sqrt(sq / deque.size)
            return m + kFactor * sd + 2.5f
        }

        val tc = threshold(stereoHist[2])
        val lamps = booleanArrayOf(lampCh0, lampCh1)
        for (ch in 0..1) {
            val th = threshold(stereoHist[ch]) * (1f - sep) + tc * sep
            if (stereoHist[ch].size > 4 && inputs[ch] > th && inputs[ch] > prevStereo[ch] &&
                now - lastStereoOnMs[ch] > 110L
            ) {
                lastStereoOnMs[ch] = now
                lamps[ch] = true
                beatFlashPulse = max(beatFlashPulse, 0.85f)
            } else if (lamps[ch] && now - lastStereoOnMs[ch] > 105L) {
                lamps[ch] = false
            }
            stereoHist[ch].addLast(inputs[ch])
            if (stereoHist[ch].size > 40) stereoHist[ch].removeFirst()
            prevStereo[ch] = inputs[ch]
        }
        stereoHist[2].addLast(max(inputs[0], inputs[1]))
        if (stereoHist[2].size > 40) stereoHist[2].removeFirst()

        lampCh0 = lamps[0]
        lampCh1 = lamps[1]

        val displayBpm = if (beatConfidence >= 0.2f || strongOnsetTimesMs.size >= 3) {
            (60_000f / estimatedBeatMs).roundToInt().coerceIn(75, 165)
        } else {
            0
        }

        return SmartRhythmOutput(
            ch0On = lampCh0,
            ch1On = lampCh1,
            detectedBpm = displayBpm,
            beatConfidence = beatConfidence,
            energyPhase = currentPhase,
            activePattern = ChoreoPattern.STEREO_DIRECT,
            beatInBar = beatIndex % 4,
            beatFlashPulse = beatFlashPulse.coerceIn(0f, 1f),
            dropTriggered = dropTriggered,
            normalizedEnergy = normEnergy.coerceIn(0f, 1f)
        )
    }

    private data class ActiveScheduledPulse(
        val startMs: Long,
        val endMs: Long,
        val ch0: Boolean,
        val ch1: Boolean,
        val flashBoost: Float
    )
}
