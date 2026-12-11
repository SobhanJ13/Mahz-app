package com.example

import com.example.audio.FlashSoundEngine
import com.example.audio.FlashVoiceKind
import com.example.model.SoundEngineSettings
import com.example.model.SoundProfile
import com.example.model.TorchSyncMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FlashSoundEngineTest {

    @Test
    fun `lamp transition triggers sound telemetry when enabled`() {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val engine = FlashSoundEngine(scope)
        try {
            engine.updateSettings(
                SoundEngineSettings(
                    enabled = true,
                    profile = SoundProfile.AUTO_RELAY,
                    triggerOnOffEdge = true
                )
            )
            engine.onLampTransition(prev0 = false, prev1 = false, new0 = true, new1 = false)
            assertEquals(1L, engine.telemetry.value.triggerCount)
            assertEquals("فلش کانال ۱", engine.telemetry.value.lastTriggerLabel)

            engine.onLampTransition(prev0 = true, prev1 = false, new0 = false, new1 = true)
            assertEquals(2L, engine.telemetry.value.triggerCount)
            assertEquals("فلش کانال ۲", engine.telemetry.value.lastTriggerLabel)

            engine.onLampTransition(prev0 = false, prev1 = true, new0 = true, new1 = true)
            assertEquals(3L, engine.telemetry.value.triggerCount)
            assertEquals("فلش کانال ۱", engine.telemetry.value.lastTriggerLabel)

            engine.onLampTransition(prev0 = true, prev1 = true, new0 = false, new1 = false)
            assertEquals(4L, engine.telemetry.value.triggerCount)
            assertEquals("قطع رله", engine.telemetry.value.lastTriggerLabel)
        } finally {
            engine.release()
            scope.cancel()
        }
    }

    @Test
    fun `lamp transition does not trigger when muted during music or disabled`() {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val engine = FlashSoundEngine(scope)
        try {
            engine.updateSettings(SoundEngineSettings(enabled = false))
            engine.onLampTransition(prev0 = false, prev1 = false, new0 = true, new1 = true)
            assertEquals(0L, engine.telemetry.value.triggerCount)

            engine.updateSettings(SoundEngineSettings(enabled = true, muteDuringMusic = true))
            engine.setMusicPlaying(true)
            engine.onLampTransition(prev0 = false, prev1 = false, new0 = true, new1 = false)
            assertEquals(0L, engine.telemetry.value.triggerCount)

            engine.setMusicPlaying(false)
            engine.triggerManualTest(FlashVoiceKind.BOTH_ON)
            assertEquals(1L, engine.telemetry.value.triggerCount)
        } finally {
            engine.release()
            scope.cancel()
        }
    }

    @Test
    fun `sound profile and torch sync mode round trip by id`() {
        SoundProfile.entries.forEach { profile ->
            assertEquals(profile, SoundProfile.fromId(profile.id))
        }
        TorchSyncMode.entries.forEach { mode ->
            assertEquals(mode, TorchSyncMode.fromId(mode.id))
        }
        assertTrue(SoundProfile.entries.size == 6)
    }
}
