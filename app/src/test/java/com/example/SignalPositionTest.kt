package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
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
import com.example.model.BikeModel
import com.example.model.CarModel
import com.example.model.ConnectionMode
import com.example.model.SignalLamp
import com.example.model.SignalPosition
import com.example.model.SignalSide
import com.example.model.VehicleType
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
    fun `SignalLamp helpers parse encode convert and summarize per-lamp selections`() {
        assertEquals(SignalLamp.ALL, SignalLamp.parseSet(null))
        assertEquals(SignalLamp.ALL, SignalLamp.parseSet("unknown"))
        assertEquals(
            setOf(SignalLamp.MIRROR_LEFT),
            SignalLamp.parseSet(" mirror_left ")
        )
        assertEquals(
            setOf(SignalLamp.MIRROR_LEFT, SignalLamp.REAR_RIGHT),
            SignalLamp.parseSet("rear_right,MIRROR_LEFT")
        )
        assertEquals(
            "mirror_left,rear_right",
            SignalLamp.encodeSet(setOf(SignalLamp.REAR_RIGHT, SignalLamp.MIRROR_LEFT))
        )

        assertEquals(
            setOf(SignalLamp.FENDER_LEFT, SignalLamp.FENDER_RIGHT, SignalLamp.MIRROR_LEFT, SignalLamp.MIRROR_RIGHT),
            SignalLamp.fromPositions(setOf(SignalPosition.FENDER))
        )
        assertEquals(
            setOf(SignalPosition.FENDER),
            SignalLamp.toLegacyPositions(setOf(SignalLamp.MIRROR_LEFT))
        )

        assertEquals(
            "فقط آینه چپ",
            SignalLamp.summaryFa(setOf(SignalLamp.MIRROR_LEFT), CarModel.PEUGEOT_PARS.supportedSignalLamps)
        )
        assertEquals(
            "فقط سمت چپ",
            SignalLamp.summaryFa(SignalLamp.bySide(SignalSide.LEFT), CarModel.DENA_PLUS.supportedSignalLamps)
        )
        assertEquals(
            "جلو + عقب",
            SignalLamp.summaryFa(
                setOf(SignalLamp.FRONT_LEFT, SignalLamp.FRONT_RIGHT, SignalLamp.REAR_LEFT, SignalLamp.REAR_RIGHT),
                CarModel.PEUGEOT_405.supportedSignalLamps
            )
        )
        assertEquals(
            "فقط عقب چپ",
            SignalLamp.summaryFa(setOf(SignalLamp.REAR_LEFT), BikeModel.SUPPORTED_SIGNAL_LAMPS)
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
    fun `SettingsRepository persists individual signalLamps selections`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = SettingsRepository(context)

        val mirrorLeftAndFrontRight = setOf(SignalLamp.MIRROR_LEFT, SignalLamp.FRONT_RIGHT)
        repo.setSignalLamps(mirrorLeftAndFrontRight)
        val stored = repo.settingsFlow.first()
        assertEquals(mirrorLeftAndFrontRight, stored.signalLamps)
        assertEquals(setOf(SignalPosition.FRONT, SignalPosition.FENDER), stored.signalPositions)

        repo.setSignalLamps(emptySet())
        assertEquals(SignalLamp.ALL, repo.settingsFlow.first().signalLamps)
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

        // Open Vehicle & Channel settings subpage first
        composeRule.onNodeWithTag("settings_menu_vehicle")
            .assertIsDisplayed()
            .performClick()

        // Scroll to the signal settings summary inside the Vehicle & Channel subpage
        composeRule.onNodeWithTag("settings_signal_pos_summary")
            .performScrollTo()
            .assertIsDisplayed()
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

    @Test
    fun `SettingsTab supports individual mirror lamp toggle and bike mode lamp toggles`() {
        var toggledLamp: SignalLamp? = null
        var appliedLamps: Set<SignalLamp>? = null

        composeRule.setContent {
            MahzTheme {
                SettingsTab(
                    settings = StoredAppSettings(
                        vehicleType = VehicleType.CAR,
                        carModel = CarModel.PEUGEOT_PARS,
                        signalLamps = setOf(SignalLamp.MIRROR_LEFT)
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
                    onSignalLampsChange = { appliedLamps = it },
                    onToggleSignalLamp = { toggledLamp = it },
                    onUpdateVehicleAndChannels = { _, _, _, _, _, _ -> },
                    onResetOnboarding = {}
                )
            }
        }

        composeRule.onNodeWithTag("settings_menu_vehicle")
            .assertIsDisplayed()
            .performClick()

        composeRule.onNodeWithTag("settings_signal_pos_summary")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithText("فقط آینه چپ").assertIsDisplayed()

        composeRule.onNodeWithTag("settings_signal_lamp_mirror_left")
            .performScrollTo()
            .performClick()
        assertEquals(SignalLamp.MIRROR_LEFT, toggledLamp)

        composeRule.onNodeWithTag("save_vehicle_settings_button").performScrollTo()
        composeRule.onNodeWithTag("settings_signal_pos_preset_left")
            .performScrollTo()
            .performClick()
        assertEquals(SignalLamp.bySide(SignalSide.LEFT), appliedLamps)
    }

    @Test
    fun `SettingsTab displays front and rear left right lamps for motorcycles`() {
        var toggledLamp: SignalLamp? = null

        composeRule.setContent {
            MahzTheme {
                SettingsTab(
                    settings = StoredAppSettings(
                        vehicleType = VehicleType.BIKE,
                        bikeModel = BikeModel.HONDA_CG125,
                        signalLamps = setOf(SignalLamp.REAR_LEFT, SignalLamp.REAR_RIGHT)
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
                    onToggleSignalLamp = { toggledLamp = it },
                    onUpdateVehicleAndChannels = { _, _, _, _, _, _ -> },
                    onResetOnboarding = {}
                )
            }
        }

        composeRule.onNodeWithTag("settings_menu_vehicle")
            .assertIsDisplayed()
            .performClick()

        composeRule.onNodeWithTag("settings_signal_pos_summary")
            .performScrollTo()
            .assertIsDisplayed()
            .assertTextEquals("فقط عقب")

        composeRule.onNodeWithTag("settings_signal_lamp_rear_left")
            .performScrollTo()
            .performClick()
        assertEquals(SignalLamp.REAR_LEFT, toggledLamp)
    }

    @Test
    fun `SettingsTab hub shows four category buttons that navigate to dedicated subpages and back`() {
        composeRule.setContent {
            MahzTheme {
                SettingsTab(
                    settings = StoredAppSettings(),
                    connectionMode = ConnectionMode.DEMO,
                    demoMode = true,
                    lastLatencyMs = 15L,
                    lastCommandLog = "OK",
                    onSaveIp = {},
                    onBindWifiChange = {},
                    onPingNow = {},
                    onToggleDemo = {},
                    onThemeChange = {},
                    onUpdateVehicleAndChannels = { _, _, _, _, _, _ -> },
                    onResetOnboarding = {}
                )
            }
        }

        composeRule.onNodeWithText("اتصال و عیب‌یابی").assertIsDisplayed()
        composeRule.onNodeWithText("تنظیمات وای‌فای").assertIsDisplayed()
        composeRule.onNodeWithText("تنظیمات وسیله و کانال").assertIsDisplayed()
        composeRule.onNodeWithText("چراغ‌ها و دوربین نمایشگاه").assertIsDisplayed()

        // 1. Connection & Diagnostics
        composeRule.onNodeWithTag("settings_menu_connection").performClick()
        composeRule.onNodeWithTag("settings_subpage_title").assertTextEquals("اتصال و عیب‌یابی")
        composeRule.onNodeWithTag("ping_now_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("settings_subpage_back_button").performClick()

        // 2. Wi-Fi Settings
        composeRule.onNodeWithTag("settings_menu_wifi").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("settings_subpage_title").assertTextEquals("تنظیمات وای‌فای")
        composeRule.onNodeWithTag("wifi_ssid_input").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("settings_subpage_back_button").performClick()

        // 3. Vehicle & Channel Settings
        composeRule.onNodeWithTag("settings_menu_vehicle").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("settings_subpage_title").assertTextEquals("تنظیمات وسیله و کانال")
        composeRule.onNodeWithTag("settings_swap_channels_switch").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("settings_subpage_back_button").performClick()

        // 4. Showroom Lights & Camera
        composeRule.onNodeWithTag("settings_menu_showroom").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("settings_subpage_title").assertTextEquals("چراغ‌ها و دوربین نمایشگاه")
        composeRule.onNodeWithTag("settings_showroom_panel").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_subpage_back_button").performClick()

        // Verify returned to hub
        composeRule.onNodeWithTag("settings_menu_connection").assertIsDisplayed()
    }
}
