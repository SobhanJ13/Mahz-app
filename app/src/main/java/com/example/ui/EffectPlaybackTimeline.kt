package com.example.ui

import com.example.model.EffectStep

/**
 * Pre-compiled, primitive-array timeline for light effect playback.
 *
 * - Coalesces consecutive identical `(ch0, ch1)` steps (never across the cycle wrap boundary so
 *   step 0 stays strictly phase-anchored to the ESP-07 hardware).
 * - Stores packed 2-bit channel states in an [IntArray] and cumulative segment end offsets in a
 *   [LongArray] for zero-allocation, O(1) steady-state ticking and O(log N) resync after pauses.
 */
internal class EffectPlaybackTimeline private constructor(
    val stateBits: IntArray,
    val endOffsetsMs: LongArray,
    val cycleMs: Long
) {
    val size: Int get() = stateBits.size

    /** True when the entire cycle holds a single constant lamp state (no timer loop needed). */
    val isConstant: Boolean get() = stateBits.size == 1

    /** Returns the segment index covering [posInCycleMs] in `0 until cycleMs`. */
    fun findSegmentIndex(posInCycleMs: Long): Int {
        var low = 0
        var high = endOffsetsMs.size - 1
        while (low < high) {
            val mid = (low + high) ushr 1
            if (posInCycleMs < endOffsetsMs[mid]) {
                high = mid
            } else {
                low = mid + 1
            }
        }
        return low
    }

    companion object {
        private val LAMP_OFF_OFF = LampVisualState(lamp0On = false, lamp1On = false)
        private val LAMP_ON_OFF = LampVisualState(lamp0On = true, lamp1On = false)
        private val LAMP_OFF_ON = LampVisualState(lamp0On = false, lamp1On = true)
        private val LAMP_ON_ON = LampVisualState(lamp0On = true, lamp1On = true)
        private val LAMP_STATES = arrayOf(LAMP_OFF_OFF, LAMP_ON_OFF, LAMP_OFF_ON, LAMP_ON_ON)

        fun packBits(ch0: Boolean, ch1: Boolean): Int =
            (if (ch0) 1 else 0) or (if (ch1) 2 else 0)

        fun lampStateForBits(bits: Int): LampVisualState = LAMP_STATES[bits and 3]

        fun lampStateFor(ch0: Boolean, ch1: Boolean): LampVisualState =
            LAMP_STATES[packBits(ch0, ch1)]

        fun compile(steps: List<EffectStep>, speedMultiplier: Float): EffectPlaybackTimeline {
            if (steps.isEmpty()) {
                return EffectPlaybackTimeline(
                    stateBits = intArrayOf(0),
                    endOffsetsMs = longArrayOf(20L),
                    cycleMs = 20L
                )
            }

            val maxCount = steps.size
            val tmpBits = IntArray(maxCount)
            val tmpEnds = LongArray(maxCount)
            var count = 0
            var runningEnd = 0L

            for (i in 0 until maxCount) {
                val step = steps[i]
                val bits = packBits(step.ch0, step.ch1)
                val dur = step.scaledDurationMs(speedMultiplier).toLong()
                runningEnd += dur
                if (count > 0 && tmpBits[count - 1] == bits) {
                    tmpEnds[count - 1] = runningEnd
                } else {
                    tmpBits[count] = bits
                    tmpEnds[count] = runningEnd
                    count++
                }
            }

            val bitsArr = if (count == maxCount) tmpBits else tmpBits.copyOf(count)
            val endsArr = if (count == maxCount) tmpEnds else tmpEnds.copyOf(count)
            val cycleMs = runningEnd.coerceAtLeast(20L)
            return EffectPlaybackTimeline(
                stateBits = bitsArr,
                endOffsetsMs = endsArr,
                cycleMs = cycleMs
            )
        }

        /**
         * Encodes [steps] into the ESP-07 `/fx` CSV payload using a single pre-sized buffer.
         */
        fun encodeStepsToCsv(
            steps: List<EffectStep>,
            speedMultiplier: Float = 1f,
            swapChannels: Boolean = false
        ): String {
            if (steps.isEmpty()) return ""
            val sb = StringBuilder(steps.size * 10)
            for (i in steps.indices) {
                if (i > 0) sb.append('\n')
                val step = steps[i]
                val scaledMs = step.scaledDurationMs(speedMultiplier)
                val c0 = if (if (swapChannels) step.ch1 else step.ch0) '1' else '0'
                val c1 = if (if (swapChannels) step.ch0 else step.ch1) '1' else '0'
                sb.append(scaledMs).append('\n').append(c0).append(',').append(c1)
            }
            return sb.toString()
        }
    }
}
