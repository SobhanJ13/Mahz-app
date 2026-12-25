package com.example.audio

import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

/**
 * Status of background offline pre-analysis for a single audio track.
 */
sealed class TrackAnalysisStatus {
    data object Idle : TrackAnalysisStatus()
    data object Queued : TrackAnalysisStatus()
    data class Analyzing(val progress: Float) : TrackAnalysisStatus()
    data class Ready(val bpm: Int, val dropCount: Int) : TrackAnalysisStatus()
    data object Failed : TrackAnalysisStatus()
}

/**
 * Compact quantized representation of an analyzed audio track (~60–90 KB for a 4-minute song).
 * Allows O(1) frame lookup with lookahead compensation for ESP-07 Wi-Fi latency.
 */
class TrackAnalysisMap(
    val version: Int = FORMAT_VERSION,
    val stepMs: Int,
    val durationMs: Long,
    val globalBpm: Int,
    val dropTimesMs: LongArray,
    val frameCount: Int,
    val scales: FloatArray, // length 9: max values for the 9 quantized channels below
    val bassEnergyQ: ByteArray,
    val midEnergyQ: ByteArray,
    val highEnergyQ: ByteArray,
    val leftEnergyQ: ByteArray,
    val rightEnergyQ: ByteArray,
    val totalEnergyQ: ByteArray,
    val bassFluxQ: ByteArray,
    val midFluxQ: ByteArray,
    val highFluxQ: ByteArray
) {
    /**
     * Looks up interpolated [AudioFrameFeatures] at [trackPosMs], stamping the output with
     * [clockTimestampMs] (monotonic uptime clock expected by [SmartRhythmEngine]).
     */
    fun sampleAt(trackPosMs: Long, clockTimestampMs: Long): AudioFrameFeatures? {
        if (frameCount <= 0 || stepMs <= 0) return null
        val clampedPos = trackPosMs.coerceIn(0L, max(0L, (frameCount - 1L) * stepMs))
        val fIdx = clampedPos.toFloat() / stepMs.toFloat()
        val i0 = floor(fIdx).toInt().coerceIn(0, frameCount - 1)
        val i1 = min(frameCount - 1, ceil(fIdx).toInt())
        val frac = (fIdx - i0).coerceIn(0f, 1f)

        fun lerpQ(arr: ByteArray, scaleIdx: Int): Float {
            val scale = scales[scaleIdx]
            if (scale <= 0f) return 0f
            val v0 = (arr[i0].toInt() and 0xFF) / 255f
            val v1 = (arr[i1].toInt() and 0xFF) / 255f
            return (v0 + (v1 - v0) * frac) * scale
        }

        return AudioFrameFeatures(
            timestampMs = clockTimestampMs,
            bassFlux = lerpQ(bassFluxQ, IDX_BASS_FLUX),
            midFlux = lerpQ(midFluxQ, IDX_MID_FLUX),
            highFlux = lerpQ(highFluxQ, IDX_HIGH_FLUX),
            bassEnergy = lerpQ(bassEnergyQ, IDX_BASS_ENERGY),
            midEnergy = lerpQ(midEnergyQ, IDX_MID_ENERGY),
            highEnergy = lerpQ(highEnergyQ, IDX_HIGH_ENERGY),
            leftEnergy = lerpQ(leftEnergyQ, IDX_LEFT_ENERGY),
            rightEnergy = lerpQ(rightEnergyQ, IDX_RIGHT_ENERGY),
            totalEnergy = lerpQ(totalEnergyQ, IDX_TOTAL_ENERGY)
        )
    }

    companion object {
        const val FORMAT_VERSION = 1
        const val MAGIC = 0x54414E31 // "TAN1"
        const val DEFAULT_STEP_MS = 25

        const val IDX_BASS_ENERGY = 0
        const val IDX_MID_ENERGY = 1
        const val IDX_HIGH_ENERGY = 2
        const val IDX_LEFT_ENERGY = 3
        const val IDX_RIGHT_ENERGY = 4
        const val IDX_TOTAL_ENERGY = 5
        const val IDX_BASS_FLUX = 6
        const val IDX_MID_FLUX = 7
        const val IDX_HIGH_FLUX = 8
        const val CHANNEL_COUNT = 9

        fun fromFloatChannels(
            stepMs: Int,
            durationMs: Long,
            globalBpm: Int,
            dropTimesMs: LongArray,
            bassEnergy: FloatArray,
            midEnergy: FloatArray,
            highEnergy: FloatArray,
            leftEnergy: FloatArray,
            rightEnergy: FloatArray,
            totalEnergy: FloatArray,
            bassFlux: FloatArray,
            midFlux: FloatArray,
            highFlux: FloatArray
        ): TrackAnalysisMap {
            val n = totalEnergy.size
            val scales = FloatArray(CHANNEL_COUNT)

            fun quantize(src: FloatArray, scaleIdx: Int): ByteArray {
                var maxVal = 0f
                for (i in 0 until n) {
                    val v = src[i]
                    if (v > maxVal) maxVal = v
                }
                val safeMax = max(maxVal, 0.001f)
                scales[scaleIdx] = safeMax
                val out = ByteArray(n)
                val inv = 255f / safeMax
                for (i in 0 until n) {
                    val q = (src[i].coerceAtLeast(0f) * inv).toInt().coerceIn(0, 255)
                    out[i] = q.toByte()
                }
                return out
            }

            return TrackAnalysisMap(
                version = FORMAT_VERSION,
                stepMs = stepMs,
                durationMs = durationMs,
                globalBpm = globalBpm,
                dropTimesMs = dropTimesMs,
                frameCount = n,
                scales = scales,
                bassEnergyQ = quantize(bassEnergy, IDX_BASS_ENERGY),
                midEnergyQ = quantize(midEnergy, IDX_MID_ENERGY),
                highEnergyQ = quantize(highEnergy, IDX_HIGH_ENERGY),
                leftEnergyQ = quantize(leftEnergy, IDX_LEFT_ENERGY),
                rightEnergyQ = quantize(rightEnergy, IDX_RIGHT_ENERGY),
                totalEnergyQ = quantize(totalEnergy, IDX_TOTAL_ENERGY),
                bassFluxQ = quantize(bassFlux, IDX_BASS_FLUX),
                midFluxQ = quantize(midFlux, IDX_MID_FLUX),
                highFluxQ = quantize(highFlux, IDX_HIGH_FLUX)
            )
        }
    }
}
