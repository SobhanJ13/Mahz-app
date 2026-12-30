package com.example

import com.example.model.EffectStep
import com.example.model.LightEffect
import com.example.model.PresetEffects
import com.example.ui.EffectPlaybackTimeline
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class EffectPlaybackTimelineTest {

    @Test
    fun compile_coalescesConsecutiveIdenticalStatesWithoutMergingWrap() {
        val steps = listOf(
            EffectStep(ch0 = true, ch1 = false, durationMs = 50),
            EffectStep(ch0 = true, ch1 = false, durationMs = 70),
            EffectStep(ch0 = false, ch1 = true, durationMs = 80),
            EffectStep(ch0 = false, ch1 = true, durationMs = 20),
            EffectStep(ch0 = true, ch1 = false, durationMs = 40)
        )
        val timeline = EffectPlaybackTimeline.compile(steps, speedMultiplier = 1f)

        assertFalse(timeline.isConstant)
        assertEquals(260L, timeline.cycleMs)
        assertArrayEquals(intArrayOf(1, 2, 1), timeline.stateBits)
        assertArrayEquals(longArrayOf(120L, 220L, 260L), timeline.endOffsetsMs)
    }

    @Test
    fun compile_constantMultiStepEffect_isConstant() {
        val steps = listOf(
            EffectStep(ch0 = true, ch1 = true, durationMs = 100),
            EffectStep(ch0 = true, ch1 = true, durationMs = 250)
        )
        val timeline = EffectPlaybackTimeline.compile(steps, speedMultiplier = 1.5f)

        assertTrue(timeline.isConstant)
        assertEquals(3, timeline.stateBits[0])
        assertEquals(steps.sumOf { it.scaledDurationMs(1.5f) }.toLong(), timeline.cycleMs)
    }

    @Test
    fun findSegmentIndex_matchesExactBoundaries() {
        val steps = listOf(
            EffectStep(ch0 = true, ch1 = false, durationMs = 100),
            EffectStep(ch0 = false, ch1 = false, durationMs = 50),
            EffectStep(ch0 = false, ch1 = true, durationMs = 150)
        )
        val timeline = EffectPlaybackTimeline.compile(steps, speedMultiplier = 1f)

        assertEquals(0, timeline.findSegmentIndex(0L))
        assertEquals(0, timeline.findSegmentIndex(99L))
        assertEquals(1, timeline.findSegmentIndex(100L))
        assertEquals(1, timeline.findSegmentIndex(149L))
        assertEquals(2, timeline.findSegmentIndex(150L))
        assertEquals(2, timeline.findSegmentIndex(299L))
    }

    @Test
    fun lampStateSingletons_areReusedWithoutAllocation() {
        assertSame(
            EffectPlaybackTimeline.lampStateFor(false, false),
            EffectPlaybackTimeline.lampStateForBits(0)
        )
        assertSame(
            EffectPlaybackTimeline.lampStateFor(true, false),
            EffectPlaybackTimeline.lampStateForBits(1)
        )
        assertSame(
            EffectPlaybackTimeline.lampStateFor(false, true),
            EffectPlaybackTimeline.lampStateForBits(2)
        )
        assertSame(
            EffectPlaybackTimeline.lampStateFor(true, true),
            EffectPlaybackTimeline.lampStateForBits(3)
        )
    }

    @Test
    fun encodeStepsToCsv_matchesLightEffectToCsvForAllPresets() {
        val speeds = listOf(0.5f, 1.0f, 1.75f, 2.5f)
        for (preset in PresetEffects.builtIn) {
            for (speed in speeds) {
                for (swap in listOf(false, true)) {
                    assertEquals(
                        "Mismatch for ${preset.name} speed=$speed swap=$swap",
                        preset.toCsv(speedMultiplier = speed, swapChannels = swap),
                        EffectPlaybackTimeline.encodeStepsToCsv(
                            steps = preset.steps,
                            speedMultiplier = speed,
                            swapChannels = swap
                        )
                    )
                }
            }
        }
        assertEquals("", EffectPlaybackTimeline.encodeStepsToCsv(emptyList()))
        assertEquals("", LightEffect(name = "empty", steps = emptyList()).toCsv())
    }
}
