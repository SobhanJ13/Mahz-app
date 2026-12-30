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
    fun csvChannelSwapWorks() {
        val fx = LightEffect(
            name = "جابه‌جا",
            steps = listOf(
                EffectStep(ch0 = true, ch1 = false, durationMs = 250),
                EffectStep(ch0 = false, ch1 = true, durationMs = 350)
            )
        )
        assertEquals("250\n0,1\n350\n1,0", fx.toCsv(speedMultiplier = 1f, swapChannels = true))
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

    @Test
    fun playlistTracksSortBySortOrder() {
        val t1 = com.example.data.PlaylistTrackEntity(rowId = 10L, playlistId = 2L, uriString = "content://a", title = "دوم", sortOrder = 1)
        val t0 = com.example.data.PlaylistTrackEntity(rowId = 11L, playlistId = 2L, uriString = "content://b", title = "اول", sortOrder = 0)
        val sorted = listOf(t1, t0).sortedBy { it.sortOrder }.map { it.title }
        assertEquals(listOf("اول", "دوم"), sorted)
    }

    @Test
    fun presetCatalogHasRichUniqueEffects() {
        val presets = PresetEffects.builtIn
        assertEquals(59, presets.size)
        assertEquals(presets.size, presets.map { it.id }.distinct().size)
        assertEquals(presets.size, presets.map { it.name }.distinct().size)
        assertEquals(presets.size, presets.map { it.steps }.distinct().size)
        val requiredSignatureNames = listOf(
            "اختصاصی Mahz",
            "سلطان جاده",
            "شکارچی شب",
            "گرگ درنده",
            "جاده چالوس"
        )
        requiredSignatureNames.forEach { name ->
            org.junit.Assert.assertTrue("Missing preset: $name", presets.any { it.name == name })
        }
        presets.forEach { fx ->
            org.junit.Assert.assertTrue("${fx.name} must have steps", fx.steps.isNotEmpty())
            org.junit.Assert.assertTrue("${fx.name} must round-trip CSV", PresetEffects.parseCsv(fx.toCsv()).size == fx.steps.size)
        }
    }
}
