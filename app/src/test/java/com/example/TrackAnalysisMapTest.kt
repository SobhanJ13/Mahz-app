package com.example

import com.example.audio.AudioFrameFeatures
import com.example.audio.SmartRhythmEngine
import com.example.audio.TrackAnalysisCache
import com.example.audio.TrackAnalysisMap
import com.example.model.MusicEnergyPhase
import com.example.model.MusicSettings
import com.example.model.RhythmEngineMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import kotlin.io.path.createTempDirectory

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TrackAnalysisMapTest {

    @Test
    fun `quantized map interpolates values smoothly between frames`() {
        val map = TrackAnalysisMap.fromFloatChannels(
            stepMs = 25,
            durationMs = 100L,
            globalBpm = 124,
            dropTimesMs = longArrayOf(50L),
            bassEnergy = floatArrayOf(0f, 100f, 100f, 0f),
            midEnergy = floatArrayOf(20f, 40f, 60f, 80f),
            highEnergy = floatArrayOf(10f, 10f, 10f, 10f),
            leftEnergy = floatArrayOf(0f, 50f, 50f, 0f),
            rightEnergy = floatArrayOf(0f, 25f, 75f, 0f),
            totalEnergy = floatArrayOf(10f, 50f, 70f, 20f),
            bassFlux = floatArrayOf(0f, 80f, 20f, 0f),
            midFlux = floatArrayOf(0f, 40f, 10f, 0f),
            highFlux = floatArrayOf(0f, 20f, 10f, 0f)
        )

        val midSample = map.sampleAt(trackPosMs = 12L, clockTimestampMs = 999L)
        assertNotNull(midSample)
        assertEquals(999L, midSample!!.timestampMs)
        assertTrue("Expected interpolated bass near ~48 but got ${midSample.bassEnergy}", midSample.bassEnergy in 40f..56f)
        assertTrue("Expected interpolated mid near ~30 but got ${midSample.midEnergy}", midSample.midEnergy in 26f..34f)
    }

    @Test
    fun `binary cache round-trips header summary and frame arrays accurately`() {
        val dir = createTempDirectory("track_cache_test").toFile()
        try {
            val cache = TrackAnalysisCache(dir)
            val uri = "content://com.android.providers.media/audio/12345"
            val original = TrackAnalysisMap.fromFloatChannels(
                stepMs = 25,
                durationMs = 1200L,
                globalBpm = 128,
                dropTimesMs = longArrayOf(400L, 950L),
                bassEnergy = FloatArray(10) { it * 10f },
                midEnergy = FloatArray(10) { 50f - it * 3f },
                highEnergy = FloatArray(10) { it * 5f },
                leftEnergy = FloatArray(10) { 40f },
                rightEnergy = FloatArray(10) { 60f },
                totalEnergy = FloatArray(10) { 30f + it * 4f },
                bassFlux = FloatArray(10) { if (it % 4 == 0) 90f else 5f },
                midFlux = FloatArray(10) { 12f },
                highFlux = FloatArray(10) { 8f }
            )

            cache.save(uri, original)
            assertTrue(cache.hasCache(uri))

            // Read via a fresh cache instance to verify disk persistence (not just memory LRU)
            val diskReader = TrackAnalysisCache(dir)
            val summary = diskReader.readHeaderSummary(uri)
            assertEquals(128 to 2, summary)

            val loaded = diskReader.load(uri)
            assertNotNull(loaded)
            assertEquals(128, loaded!!.globalBpm)
            assertEquals(2, loaded.dropTimesMs.size)
            assertEquals(400L, loaded.dropTimesMs[0])
            assertEquals(950L, loaded.dropTimesMs[1])
            assertEquals(10, loaded.frameCount)

            val origFrame = original.sampleAt(100L, 500L)!!
            val loadFrame = loaded.sampleAt(100L, 500L)!!
            assertEquals(origFrame.bassEnergy, loadFrame.bassEnergy, 0.5f)
            assertEquals(origFrame.totalEnergy, loadFrame.totalEnergy, 0.5f)

            diskReader.delete(uri)
            assertFalse(diskReader.hasCache(uri))
            assertNull(diskReader.load(uri))
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun `smart rhythm engine locks BPM and triggers exact pre-analyzed drop timestamp`() {
        val engine = SmartRhythmEngine()
        engine.setTrackHints(bpm = 132, dropsMs = longArrayOf(3000L))
        val settings = MusicSettings(rhythmMode = RhythmEngineMode.SMART_AUTO, sensitivity = 65)

        var dropSeenAtExactWindow = false
        var t = 0L
        while (t <= 3600L) {
            val frame = AudioFrameFeatures(
                timestampMs = t,
                bassFlux = if (t % 454L < 50L) 45f else 6f,
                midFlux = 10f,
                highFlux = 10f,
                bassEnergy = if (t % 454L < 50L) 55f else 22f,
                midEnergy = 26f,
                highEnergy = 20f,
                totalEnergy = 34f
            )
            val out = engine.processFrame(frame, settings, trackPositionMs = t)
            if (t == 0L) {
                assertTrue("Expected initial hinted BPM near 132 but got ${out.detectedBpm}", out.detectedBpm in 130..134)
            }
            if (t in 2910L..3180L && (out.dropTriggered || out.energyPhase == MusicEnergyPhase.DROP)) {
                dropSeenAtExactWindow = true
            }
            t += 20L
        }
        assertTrue("Expected drop to trigger right at pre-analyzed timestamp 3000ms", dropSeenAtExactWindow)
    }
}
