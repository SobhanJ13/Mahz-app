package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.data.SettingsRepository
import com.example.data.StoredAppSettings
import com.example.model.ConnectionMode
import com.example.model.SignalPosition
import com.example.ui.screens.SettingsTab
import com.example.ui.theme.MahzTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SignalPositionTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `parseSet encodeSet and summaryFa handle all single and combined values`() {
        assertEquals(SignalPosition.ALL, SignalPosition.parseSet(null))
        assertEquals(SignalPosition.ALL, SignalPosition.parseSet(""))
        assertEquals(SignalPosition.ALL, SignalPosition.parseSet("invalid"))

        assertEquals(setOf(SignalPosition.REAR), SignalPosition.parseSet("rear"))
        assertEquals(setOf(SignalPosition.FRONT), SignalPosition.parseSet("FRONT"))
        assertEquals(setOf(SignalPosition.FENDER), SignalPosition.parseSet(" fender "))
        assertEquals(
            setOf(SignalPosition.FRONT, SignalPosition.REAR),
            SignalPosition.parseSet("rear,front")
        )

        assertEquals("front,fender,rear", SignalPosition.encodeSet(SignalPosition.ALL))
        assertEquals("rear", SignalPosition.encodeSet(setOf(SignalPosition.REAR)))
        assertEquals("front,rear", SignalPosition.encodeSet(setOf(SignalPosition.REAR, SignalPosition.FRONT)))
        assertEquals("front,fender,rear", SignalPosition.encodeSet(emptySet()))

        assertEquals("همه (جلو، گلگیر و عقب)", SignalPosition.summaryFa(SignalPosition.ALL))
        assertEquals("فقط عقب", SignalPosition.summaryFa(setOf(SignalPosition.REAR)))
        assertEquals("فقط جلو", SignalPosition.summaryFa(setOf(SignalPosition.FRONT)))
        assertEquals("فقط گلگیر (بغل)", SignalPosition.summaryFa(setOf(SignalPosition.FENDER)))
        assertEquals(
            "جلو + عقب",
            SignalPosition.summaryFa(setOf(SignalPosition.REAR, SignalPosition.FRONT))
        )
    }

    @Test
    fun `SettingsRepository persists signalPositions across updates`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = SettingsRepository(context)

        // Default starts with all positions enabled
        assertEquals(SignalPosition.ALL, repo.settingsFlow.first().signalPositions)

        // Rear only
        repo.setSignalPositions(setOf(SignalPosition.REAR))
        assertEquals(setOf(SignalPosition.REAR), repo.settingsFlow.first().signalPositions)

        // Front + Fender combination
        val combo = setOf(SignalPosition.FRONT, SignalPosition.FENDER)
        repo.setSignalPositions(combo)
        assertEquals(combo, repo.settingsFlow.first().signalPositions)

        // Empty set falls back safely to ALL
        repo.setSignalPositions(emptySet())
        assertEquals(SignalPosition.ALL, repo.settingsFlow.first().signalPositions)
    }

    @Test
    fun `SettingsTab displays Persian signal position options and fires callbacks`() {
        var toggled: SignalPosition? = null
        var presetApplied: Set<SignalPosition>? = null

        composeRule.setContent {
            MahzTheme {
                SettingsTab(
                    settings = StoredAppSettings(
                        signalPositions = setOf(SignalPosition.FRONT, SignalPosition.REAR)
                    ),
                    connectionMode = ConnectionMode.DEMO,
                    demoMode = true,
                    lastLatencyMs = 12L,
                    lastCommandLog = "",
                    onSaveIp = {},
                    onBindWifiChange = {},
                    onPingNow = {},
                    onToggleDemo = {},
                    onThemeChange = {},
                    onSignalPositionsChange = { presetApplied = it },
                    onToggleSignalPosition = { toggled = it },
                    onUpdateVehicleAndChannels = { _, _, _, _, _, _ -> },
                    onResetOnboarding = {}
                )
            }
        }

        // Scroll the LazyColumn until the vehicle/signal settings card is composed and visible
        composeRule.onNode(hasScrollToIndexAction())
            .performScrollToNode(hasTestTag("settings_signal_pos_summary"))

        composeRule.onNodeWithTag("settings_signal_pos_summary").assertIsDisplayed()
        composeRule.onNodeWithText("جلو + عقب").assertIsDisplayed()

        composeRule.onNodeWithTag("settings_signal_pos_fender")
            .performScrollTo()
            .performClick()
        assertEquals(SignalPosition.FENDER, toggled)

        // Scroll past the horizontalScroll preset row inside the tall card so it sits cleanly in the viewport
        composeRule.onNodeWithTag("save_vehicle_settings_button").performScrollTo()
        composeRule.onNodeWithTag("settings_signal_pos_preset_rear")
            .performScrollTo()
            .performClick()
        assertEquals(setOf(SignalPosition.REAR), presetApplied)
    }
}
