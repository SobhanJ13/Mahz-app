package com.example

import com.example.audio.AudioFrameFeatures
import com.example.audio.SmartRhythmEngine
import com.example.audio.SmartRhythmOutput
import com.example.model.ChoreoPattern
import com.example.model.MusicEnergyPhase
import com.example.model.MusicSettings
import com.example.model.RhythmEngineMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SmartRhythmEngineTest {

    private fun simulateStream(
        engine: SmartRhythmEngine,
        settings: MusicSettings,
        durationMs: Long,
        stepMs: Long = 16L,
        generator: (tMs: Long) -> AudioFrameFeatures
    ): List<SmartRhythmOutput> {
        val outputs = mutableListOf<SmartRhythmOutput>()
        var t = 0L
        while (t <= durationMs) {
            outputs.add(engine.processFrame(generator(t), settings))
            t += stepMs
        }
        return outputs
    }

    @Test
    fun `locks onto 120 BPM kick track accurately`() {
        val engine = SmartRhythmEngine()
        val settings = MusicSettings(rhythmMode = RhythmEngineMode.SMART_AUTO, sensitivity = 65)
        val outputs = simulateStream(engine, settings, durationMs = 8000L) { t ->
            val phase = t % 500L // 120 BPM
            val isKick = phase < 64L
            AudioFrameFeatures(
                timestampMs = t,
                bassFlux = if (isKick) 72f else 3f,
                midFlux = if (isKick) 16f else 4f,
                highFlux = 6f,
                bassEnergy = if (isKick) 80f else 12f,
                midEnergy = 24f,
                highEnergy = 18f,
                totalEnergy = if (isKick) 62f else 16f
            )
        }
        val finalOut = outputs.last()
        assertTrue(
            "Expected BPM near 120 but got ${finalOut.detectedBpm}",
            finalOut.detectedBpm in 115..125
        )
        assertTrue("Expected tempo confidence > 0.35 but got ${finalOut.beatConfidence}", finalOut.beatConfidence > 0.35f)
    }

    @Test
    fun `smart auto mode choreographs both, left, and right even on kick-only beat`() {
        val engine = SmartRhythmEngine()
        val settings = MusicSettings(
            rhythmMode = RhythmEngineMode.SMART_AUTO,
            sensitivity = 65,
            energyBias = 65
        )
        val outputs = simulateStream(engine, settings, durationMs = 14_000L) { t ->
            val phase = t % 484L // ~124 BPM
            val isKick = phase < 56L
            AudioFrameFeatures(
                timestampMs = t,
                bassFlux = if (isKick) 78f else 2f,
                midFlux = 3f,
                highFlux = 3f,
                bassEnergy = if (isKick) 85f else 10f,
                midEnergy = 15f,
                highEnergy = 12f,
                totalEnergy = if (isKick) 58f else 12f
            )
        }
        val sawBoth = outputs.any { it.ch0On && it.ch1On }
        val sawLeftOnly = outputs.any { it.ch0On && !it.ch1On }
        val sawRightOnly = outputs.any { !it.ch0On && it.ch1On }
        val distinctPatterns = outputs.map { it.activePattern }.filter { it != ChoreoPattern.IDLE }.distinct()

        assertTrue("Smart Auto should fire BOTH lamps together on beat", sawBoth)
        assertTrue("Smart Auto should fire LEFT-only accents", sawLeftOnly)
        assertTrue("Smart Auto should fire RIGHT-only accents", sawRightOnly)
        assertTrue("Smart Auto should rotate through multiple choreographies, saw: $distinctPatterns", distinctPatterns.size >= 2)
    }

    @Test
    fun `smart both mode emphasizes dual-lamp hits and smart alternate emphasizes L-R hits`() {
        val bothEngine = SmartRhythmEngine()
        val bothOutputs = simulateStream(
            bothEngine,
            MusicSettings(rhythmMode = RhythmEngineMode.SMART_BOTH, sensitivity = 65, energyBias = 60),
            durationMs = 8000L
        ) { t ->
            val isKick = (t % 500L) < 56L
            AudioFrameFeatures(
                timestampMs = t,
                bassFlux = if (isKick) 75f else 3f,
                midFlux = 5f,
                highFlux = 5f,
                bassEnergy = if (isKick) 82f else 12f,
                midEnergy = 18f,
                highEnergy = 14f,
                totalEnergy = if (isKick) 60f else 14f
            )
        }
        val bothHits = bothOutputs.count { it.ch0On && it.ch1On }
        assertTrue("SMART_BOTH should produce substantial BOTH hits", bothHits > 20)

        val altEngine = SmartRhythmEngine()
        val altOutputs = simulateStream(
            altEngine,
            MusicSettings(rhythmMode = RhythmEngineMode.SMART_ALTERNATE, sensitivity = 65, energyBias = 60),
            durationMs = 8000L
        ) { t ->
            val isKick = (t % 500L) < 56L
            AudioFrameFeatures(
                timestampMs = t,
                bassFlux = if (isKick) 75f else 3f,
                midFlux = 5f,
                highFlux = 5f,
                bassEnergy = if (isKick) 82f else 12f,
                midEnergy = 18f,
                highEnergy = 14f,
                totalEnergy = if (isKick) 60f else 14f
            )
        }
        val singleLeft = altOutputs.count { it.ch0On && !it.ch1On }
        val singleRight = altOutputs.count { !it.ch0On && it.ch1On }
        assertTrue("SMART_ALTERNATE should fire left hits", singleLeft > 10)
        assertTrue("SMART_ALTERNATE should fire right hits", singleRight > 10)
    }

    @Test
    fun `detects sudden energy surge as a drop`() {
        val engine = SmartRhythmEngine()
        val settings = MusicSettings(rhythmMode = RhythmEngineMode.SMART_AUTO, sensitivity = 65)
        val outputs = simulateStream(engine, settings, durationMs = 11_000L) { t ->
            val phase = t % 484L
            val isKick = phase < 56L
            val isOffHat = phase in 230L..275L
            val section = when {
                t < 4500L -> "groove"
                t < 7000L -> "buildup"
                else -> "drop"
            }
            when (section) {
                "groove" -> AudioFrameFeatures(
                    timestampMs = t,
                    bassFlux = if (isKick) 42f else 3f,
                    midFlux = if (phase in 0L..50L) 20f else 4f,
                    highFlux = if (isOffHat) 18f else 4f,
                    bassEnergy = if (isKick) 45f else 12f,
                    midEnergy = 20f,
                    highEnergy = 16f,
                    totalEnergy = if (isKick) 36f else 14f
                )
                "buildup" -> AudioFrameFeatures(
                    timestampMs = t,
                    bassFlux = 10f,
                    midFlux = if (t % 192L < 48L) 55f else 10f,
                    highFlux = if (t % 160L < 40L) 60f else 14f,
                    bassEnergy = 26f,
                    midEnergy = 48f,
                    highEnergy = 52f,
                    totalEnergy = 46f
                )
                else -> AudioFrameFeatures(
                    timestampMs = t,
                    bassFlux = if (isKick) 115f else 8f,
                    midFlux = if (isKick) 65f else 14f,
                    highFlux = if (isOffHat) 62f else 12f,
                    bassEnergy = if (isKick) 115f else 36f,
                    midEnergy = 66f,
                    highEnergy = 58f,
                    totalEnergy = if (isKick) 105f else 56f
                )
            }
        }
        val dropSeen = outputs.any { it.dropTriggered || it.energyPhase == MusicEnergyPhase.DROP }
        assertTrue("Expected engine to detect DROP section on energy surge", dropSeen)
    }

    @Test
    fun `quiet audio enters QUIET phase and turns lamps off`() {
        val engine = SmartRhythmEngine()
        val settings = MusicSettings(rhythmMode = RhythmEngineMode.SMART_AUTO, sensitivity = 65)
        val outputs = simulateStream(engine, settings, durationMs = 3000L) { t ->
            AudioFrameFeatures(
                timestampMs = t,
                bassFlux = 0.2f,
                midFlux = 0.2f,
                highFlux = 0.2f,
                bassEnergy = 0.2f,
                midEnergy = 0.2f,
                highEnergy = 0.2f,
                totalEnergy = 0.2f
            )
        }
        val last = outputs.last()
        assertEquals(MusicEnergyPhase.QUIET, last.energyPhase)
        assertFalse(last.ch0On)
        assertFalse(last.ch1On)
    }

    @Test
    fun `channel swap inverts smart engine output`() {
        val engineA = SmartRhythmEngine()
        val engineB = SmartRhythmEngine()
        val normal = simulateStream(
            engineA,
            MusicSettings(rhythmMode = RhythmEngineMode.SMART_ALTERNATE, swapChannels = false),
            durationMs = 5000L
        ) { t ->
            val isKick = (t % 500L) < 56L
            AudioFrameFeatures(t, if (isKick) 70f else 3f, 4f, 4f, if (isKick) 75f else 10f, 14f, 12f, totalEnergy = if (isKick) 55f else 12f)
        }
        val swapped = simulateStream(
            engineB,
            MusicSettings(rhythmMode = RhythmEngineMode.SMART_ALTERNATE, swapChannels = true),
            durationMs = 5000L
        ) { t ->
            val isKick = (t % 500L) < 56L
            AudioFrameFeatures(t, if (isKick) 70f else 3f, 4f, 4f, if (isKick) 75f else 10f, 14f, 12f, totalEnergy = if (isKick) 55f else 12f)
        }
        normal.zip(swapped).forEach { (a, b) ->
            assertEquals("ch0 should swap with ch1", a.ch0On, b.ch1On)
            assertEquals("ch1 should swap with ch0", a.ch1On, b.ch0On)
        }
    }

    @Test
    fun `stereo direct mode tracks left and right channels independently`() {
        val engine = SmartRhythmEngine()
        val settings = MusicSettings(rhythmMode = RhythmEngineMode.STEREO_LR, stereoMode = true, separation = 80, sensitivity = 65)
        val outputs = simulateStream(engine, settings, durationMs = 4000L) { t ->
            val phase = t % 1000L
            val leftHit = phase in 0L..80L
            val rightHit = phase in 500L..580L
            AudioFrameFeatures(
                timestampMs = t,
                bassFlux = 5f,
                midFlux = 5f,
                highFlux = 5f,
                bassEnergy = 18f,
                midEnergy = 18f,
                highEnergy = 18f,
                leftEnergy = if (leftHit) 90f else 6f,
                rightEnergy = if (rightHit) 90f else 6f,
                totalEnergy = if (leftHit || rightHit) 55f else 10f
            )
        }
        assertTrue("Stereo mode should trigger left lamp", outputs.any { it.ch0On && !it.ch1On })
        assertTrue("Stereo mode should trigger right lamp", outputs.any { !it.ch0On && it.ch1On })
    }
}
