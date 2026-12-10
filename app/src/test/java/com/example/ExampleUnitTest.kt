package com.example

import com.example.data.CustomEffectEntity
import com.example.model.EffectStep
import com.example.model.LightEffect
import com.example.model.PresetEffects
import org.junit.Assert.assertEquals
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun csvSerializationAndParsingRoundTrip() {
        val fx = LightEffect(
            name = "تست",
            steps = listOf(
                EffectStep(ch0 = true, ch1 = false, durationMs = 300),
                EffectStep(ch0 = false, ch1 = true, durationMs = 450)
            )
        )
        val csv = fx.toCsv(speedMultiplier = 1f)
        assertEquals("300\n1,0\n450\n0,1", csv)

        val parsed = PresetEffects.parseCsv(csv)
        assertEquals(fx.steps, parsed)
    }

    @Test
    fun csvSpeedScalingWorks() {
        val fx = LightEffect(
            name = "سرعت",
            steps = listOf(EffectStep(ch0 = true, ch1 = true, durationMs = 400))
        )
        assertEquals("200\n1,1", fx.toCsv(speedMultiplier = 2.0f))
    }

    @Test
    fun roomEntityRoundTripPreservesSteps() {
        val domain = LightEffect(
            id = 5L,
            name = "دلخواه",
            steps = listOf(
                EffectStep(true, false, 120),
                EffectStep(false, true, 240)
            )
        )
        val entity = CustomEffectEntity.fromDomain(domain)
        val restored = entity.toDomain()
        assertEquals("دلخواه", restored.name)
        assertEquals(domain.steps, restored.steps)
    }
}
