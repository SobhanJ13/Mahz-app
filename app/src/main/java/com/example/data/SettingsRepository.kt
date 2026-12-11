package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.MusicSettings
import com.example.model.SoundEngineSettings
import com.example.model.SoundProfile
import com.example.model.ThemeMode
import com.example.model.TorchSyncMode
import com.example.model.VehicleType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "mahz_kit_prefs")

data class StoredAppSettings(
    val onboardingDone: Boolean = false,
    val vehicleType: VehicleType = VehicleType.CAR,
    val channel0Name: String = "چراغ چپ",
    val channel1Name: String = "چراغ راست",
    val deviceIp: String = "192.168.4.1",
    val bindWifi: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val speedMultiplier: Float = 1.0f,
    val musicSettings: MusicSettings = MusicSettings(),
    val soundEngineSettings: SoundEngineSettings = SoundEngineSettings()
)

class SettingsRepository(private val context: Context) {
    private object Keys {
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val VEHICLE_TYPE = stringPreferencesKey("vehicle_type")
        val CHANNEL_0_NAME = stringPreferencesKey("channel_0_name")
        val CHANNEL_1_NAME = stringPreferencesKey("channel_1_name")
        val DEVICE_IP = stringPreferencesKey("device_ip")
        val BIND_WIFI = booleanPreferencesKey("bind_wifi")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val SPEED_MULTIPLIER = floatPreferencesKey("speed_multiplier")
        val MUS_SENSITIVITY = intPreferencesKey("mus_sensitivity")
        val MUS_STEREO = booleanPreferencesKey("mus_stereo")
        val MUS_SEPARATION = intPreferencesKey("mus_separation")
        val MUS_SWAP = booleanPreferencesKey("mus_swap")
        val MUS_SHUFFLE = booleanPreferencesKey("mus_shuffle")
        val MUS_REPEAT = booleanPreferencesKey("mus_repeat")
        val SND_ENABLED = booleanPreferencesKey("snd_enabled")
        val SND_PROFILE = stringPreferencesKey("snd_profile")
        val SND_VOLUME = floatPreferencesKey("snd_volume")
        val SND_PITCH = floatPreferencesKey("snd_pitch")
        val SND_STEREO = booleanPreferencesKey("snd_stereo")
        val SND_OFF_EDGE = booleanPreferencesKey("snd_off_edge")
        val SND_MUTE_MUSIC = booleanPreferencesKey("snd_mute_music")
        val SND_TORCH_MODE = stringPreferencesKey("snd_torch_mode")
        val SND_SCREEN_FLASH = booleanPreferencesKey("snd_screen_flash")
        val SND_STROBE_HZ = intPreferencesKey("snd_strobe_hz")
    }

    val settingsFlow: Flow<StoredAppSettings> = context.dataStore.data.map { prefs ->
        StoredAppSettings(
            onboardingDone = prefs[Keys.ONBOARDING_DONE] ?: false,
            vehicleType = VehicleType.fromId(prefs[Keys.VEHICLE_TYPE]),
            channel0Name = prefs[Keys.CHANNEL_0_NAME] ?: "چراغ چپ",
            channel1Name = prefs[Keys.CHANNEL_1_NAME] ?: "چراغ راست",
            deviceIp = prefs[Keys.DEVICE_IP] ?: "192.168.4.1",
            bindWifi = prefs[Keys.BIND_WIFI] ?: true,
            themeMode = ThemeMode.fromId(prefs[Keys.THEME_MODE]),
            speedMultiplier = (prefs[Keys.SPEED_MULTIPLIER] ?: 1.0f).coerceIn(0.25f, 3.0f),
            musicSettings = MusicSettings(
                sensitivity = prefs[Keys.MUS_SENSITIVITY] ?: 60,
                stereoMode = prefs[Keys.MUS_STEREO] ?: false,
                separation = prefs[Keys.MUS_SEPARATION] ?: 60,
                swapChannels = prefs[Keys.MUS_SWAP] ?: false,
                shuffle = prefs[Keys.MUS_SHUFFLE] ?: false,
                repeatAll = prefs[Keys.MUS_REPEAT] ?: true
            ),
            soundEngineSettings = SoundEngineSettings(
                enabled = prefs[Keys.SND_ENABLED] ?: true,
                profile = SoundProfile.fromId(prefs[Keys.SND_PROFILE]),
                volume = (prefs[Keys.SND_VOLUME] ?: 0.85f).coerceIn(0f, 1f),
                pitchMultiplier = (prefs[Keys.SND_PITCH] ?: 1.0f).coerceIn(0.6f, 1.6f),
                stereoPanning = prefs[Keys.SND_STEREO] ?: true,
                triggerOnOffEdge = prefs[Keys.SND_OFF_EDGE] ?: true,
                muteDuringMusic = prefs[Keys.SND_MUTE_MUSIC] ?: true,
                torchSyncMode = TorchSyncMode.fromId(prefs[Keys.SND_TORCH_MODE]),
                screenFlashEnabled = prefs[Keys.SND_SCREEN_FLASH] ?: true,
                strobeHz = (prefs[Keys.SND_STROBE_HZ] ?: 7).coerceIn(2, 14)
            )
        )
    }

    suspend fun saveOnboarding(vehicleType: VehicleType, ch0: String, ch1: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.ONBOARDING_DONE] = true
            prefs[Keys.VEHICLE_TYPE] = vehicleType.id
            prefs[Keys.CHANNEL_0_NAME] = ch0.ifBlank { "کانال ۱" }
            prefs[Keys.CHANNEL_1_NAME] = ch1.ifBlank { "کانال ۲" }
        }
    }

    suspend fun resetOnboarding() {
        context.dataStore.edit { prefs ->
            prefs[Keys.ONBOARDING_DONE] = false
        }
    }

    suspend fun setDeviceIp(ip: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.DEVICE_IP] = ip.trim().ifBlank { "192.168.4.1" }
        }
    }

    suspend fun setBindWifi(bind: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.BIND_WIFI] = bind
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.id
        }
    }

    suspend fun setSpeedMultiplier(speed: Float) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SPEED_MULTIPLIER] = speed.coerceIn(0.25f, 3.0f)
        }
    }

    suspend fun saveMusicSettings(ms: MusicSettings) {
        context.dataStore.edit { prefs ->
            prefs[Keys.MUS_SENSITIVITY] = ms.sensitivity
            prefs[Keys.MUS_STEREO] = ms.stereoMode
            prefs[Keys.MUS_SEPARATION] = ms.separation
            prefs[Keys.MUS_SWAP] = ms.swapChannels
            prefs[Keys.MUS_SHUFFLE] = ms.shuffle
            prefs[Keys.MUS_REPEAT] = ms.repeatAll
        }
    }

    suspend fun saveSoundEngineSettings(snd: SoundEngineSettings) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SND_ENABLED] = snd.enabled
            prefs[Keys.SND_PROFILE] = snd.profile.id
            prefs[Keys.SND_VOLUME] = snd.volume.coerceIn(0f, 1f)
            prefs[Keys.SND_PITCH] = snd.pitchMultiplier.coerceIn(0.6f, 1.6f)
            prefs[Keys.SND_STEREO] = snd.stereoPanning
            prefs[Keys.SND_OFF_EDGE] = snd.triggerOnOffEdge
            prefs[Keys.SND_MUTE_MUSIC] = snd.muteDuringMusic
            prefs[Keys.SND_TORCH_MODE] = snd.torchSyncMode.id
            prefs[Keys.SND_SCREEN_FLASH] = snd.screenFlashEnabled
            prefs[Keys.SND_STROBE_HZ] = snd.strobeHz.coerceIn(2, 14)
        }
    }
}
