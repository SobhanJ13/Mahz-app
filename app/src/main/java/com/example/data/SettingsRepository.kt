package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.BikeModel
import com.example.model.CarBodyColor
import com.example.model.CarModel
import com.example.model.EffectsLayoutStyle
import com.example.model.MusicSettings
import com.example.model.RhythmEngineMode
import com.example.model.SignalLamp
import com.example.model.SignalPosition
import com.example.model.ThemeMode
import com.example.model.TurnSignalColor
import com.example.model.VehicleType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import org.json.JSONObject
import kotlin.math.abs

private val Context.dataStore by preferencesDataStore(name = "mahz_kit_prefs")

data class StoredAppSettings(
    val onboardingDone: Boolean = false,
    val vehicleType: VehicleType = VehicleType.CAR,
    val carModel: CarModel = CarModel.PEUGEOT_405,
    val bikeModel: BikeModel = BikeModel.HONDA_CG125,
    val channel0Name: String = "چراغ چپ",
    val channel1Name: String = "چراغ راست",
    val swapChannels: Boolean = false,
    val deviceIp: String = "192.168.4.1",
    val bindWifi: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val turnSignalColor: TurnSignalColor = TurnSignalColor.YELLOW,
    val signalPositions: Set<SignalPosition> = SignalPosition.ALL,
    val signalLamps: Set<SignalLamp> = SignalLamp.fromPositions(signalPositions),
    val carBodyColor: CarBodyColor = CarBodyColor.WHITE,
    val bikePaintId: String = "orig",
    val speedMultiplier: Float = 1.0f,
    val effectSpeeds: Map<Long, Float> = emptyMap(),
    val musicSettings: MusicSettings = MusicSettings(),
    val wifiSsid: String = "",
    val wifiPassword: String = "",
    val wifiMaxUsers: Int = 4,
    val showroomAutoRotate: Boolean = false,
    val autoStopMusicOnEffect: Boolean = false,
    val lastActiveEffectName: String? = null,
    val introAnimationSeen: Boolean = false,
    val effectsLayoutStyle: EffectsLayoutStyle = EffectsLayoutStyle.DETAILED_LIST
)

class SettingsRepository(private val context: Context) {
    private object Keys {
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val VEHICLE_TYPE = stringPreferencesKey("vehicle_type")
        val CAR_MODEL = stringPreferencesKey("car_model")
        val BIKE_MODEL = stringPreferencesKey("bike_model")
        val CHANNEL_0_NAME = stringPreferencesKey("channel_0_name")
        val CHANNEL_1_NAME = stringPreferencesKey("channel_1_name")
        val SWAP_CHANNELS = booleanPreferencesKey("swap_channels")
        val DEVICE_IP = stringPreferencesKey("device_ip")
        val BIND_WIFI = booleanPreferencesKey("bind_wifi")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val TURN_SIGNAL_COLOR = stringPreferencesKey("turn_signal_color")
        val SIGNAL_POSITIONS = stringPreferencesKey("signal_positions")
        val SIGNAL_LAMPS = stringPreferencesKey("signal_lamps")
        val CAR_BODY_COLOR = stringPreferencesKey("car_body_color")
        val BIKE_PAINT_ID = stringPreferencesKey("bike_paint_id")
        val SPEED_MULTIPLIER = floatPreferencesKey("speed_multiplier")
        val EFFECT_SPEEDS_JSON = stringPreferencesKey("effect_speeds_json")
        val MUS_SENSITIVITY = intPreferencesKey("mus_sensitivity")
        val MUS_ENERGY_BIAS = intPreferencesKey("mus_energy_bias")
        val MUS_RHYTHM_MODE = stringPreferencesKey("mus_rhythm_mode")
        val MUS_STEREO = booleanPreferencesKey("mus_stereo")
        val MUS_SEPARATION = intPreferencesKey("mus_separation")
        val MUS_SWAP = booleanPreferencesKey("mus_swap")
        val MUS_SHUFFLE = booleanPreferencesKey("mus_shuffle")
        val MUS_REPEAT_ONE = booleanPreferencesKey("mus_repeat_one")
        val MUS_BG_VIDEO = booleanPreferencesKey("mus_bg_video")
        val WIFI_SSID = stringPreferencesKey("wifi_ap_ssid")
        val WIFI_PASSWORD = stringPreferencesKey("wifi_ap_password")
        val WIFI_MAX_USERS = intPreferencesKey("wifi_ap_max_users")
        val SHOWROOM_AUTO_ROTATE = booleanPreferencesKey("showroom_auto_rotate")
        val AUTO_STOP_MUSIC_ON_EFFECT = booleanPreferencesKey("auto_stop_music_on_effect")
        val LAST_ACTIVE_EFFECT_NAME = stringPreferencesKey("last_active_effect_name")
        val INTRO_ANIMATION_SEEN = booleanPreferencesKey("intro_animation_seen")
        val EFFECTS_LAYOUT_STYLE = stringPreferencesKey("effects_layout_style")
    }

    val settingsFlow: Flow<StoredAppSettings> = context.dataStore.data.map { prefs ->
        val legacyPositions = SignalPosition.parseSet(prefs[Keys.SIGNAL_POSITIONS])
        val rawLamps = prefs[Keys.SIGNAL_LAMPS]
        val resolvedLamps = if (rawLamps != null) {
            SignalLamp.parseSet(rawLamps)
        } else {
            SignalLamp.fromPositions(legacyPositions)
        }
        val resolvedPositions = if (rawLamps != null) {
            SignalLamp.toLegacyPositions(resolvedLamps)
        } else {
            legacyPositions
        }
        StoredAppSettings(
            onboardingDone = prefs[Keys.ONBOARDING_DONE] ?: false,
            vehicleType = VehicleType.fromId(prefs[Keys.VEHICLE_TYPE]),
            carModel = CarModel.fromId(prefs[Keys.CAR_MODEL]),
            bikeModel = BikeModel.fromId(prefs[Keys.BIKE_MODEL]),
            channel0Name = prefs[Keys.CHANNEL_0_NAME] ?: "چراغ چپ",
            channel1Name = prefs[Keys.CHANNEL_1_NAME] ?: "چراغ راست",
            swapChannels = prefs[Keys.SWAP_CHANNELS] ?: false,
            deviceIp = prefs[Keys.DEVICE_IP] ?: "192.168.4.1",
            bindWifi = prefs[Keys.BIND_WIFI] ?: true,
            themeMode = ThemeMode.fromId(prefs[Keys.THEME_MODE]),
            turnSignalColor = TurnSignalColor.fromId(prefs[Keys.TURN_SIGNAL_COLOR]),
            signalPositions = resolvedPositions,
            signalLamps = resolvedLamps,
            carBodyColor = CarBodyColor.fromId(prefs[Keys.CAR_BODY_COLOR]),
            bikePaintId = prefs[Keys.BIKE_PAINT_ID] ?: "orig",
            speedMultiplier = (prefs[Keys.SPEED_MULTIPLIER] ?: 1.0f).coerceIn(0.25f, 3.0f),
            effectSpeeds = parseEffectSpeeds(prefs[Keys.EFFECT_SPEEDS_JSON]),
            musicSettings = run {
                val legacyStereo = prefs[Keys.MUS_STEREO] ?: false
                val storedModeId = prefs[Keys.MUS_RHYTHM_MODE]
                val resolvedMode = when {
                    storedModeId != null -> RhythmEngineMode.fromId(storedModeId)
                    legacyStereo -> RhythmEngineMode.STEREO_LR
                    else -> RhythmEngineMode.SMART_AUTO
                }
                MusicSettings(
                    sensitivity = (prefs[Keys.MUS_SENSITIVITY] ?: 60).coerceIn(10, 100),
                    energyBias = (prefs[Keys.MUS_ENERGY_BIAS] ?: 65).coerceIn(10, 100),
                    rhythmMode = resolvedMode,
                    stereoMode = resolvedMode == RhythmEngineMode.STEREO_LR,
                    separation = (prefs[Keys.MUS_SEPARATION] ?: 60).coerceIn(0, 100),
                    swapChannels = prefs[Keys.MUS_SWAP] ?: false,
                    shuffle = prefs[Keys.MUS_SHUFFLE] ?: false,
                    repeatOne = prefs[Keys.MUS_REPEAT_ONE] ?: false,
                    backgroundVideoEnabled = prefs[Keys.MUS_BG_VIDEO] ?: true
                )
            },
            wifiSsid = prefs[Keys.WIFI_SSID] ?: "",
            wifiPassword = prefs[Keys.WIFI_PASSWORD] ?: "",
            wifiMaxUsers = (prefs[Keys.WIFI_MAX_USERS] ?: 4).coerceIn(1, 8),
            showroomAutoRotate = prefs[Keys.SHOWROOM_AUTO_ROTATE] ?: false,
            autoStopMusicOnEffect = prefs[Keys.AUTO_STOP_MUSIC_ON_EFFECT] ?: false,
            lastActiveEffectName = prefs[Keys.LAST_ACTIVE_EFFECT_NAME]?.takeIf { it.isNotBlank() },
            introAnimationSeen = prefs[Keys.INTRO_ANIMATION_SEEN] ?: false,
            effectsLayoutStyle = EffectsLayoutStyle.fromId(prefs[Keys.EFFECTS_LAYOUT_STYLE])
        )
    }.flowOn(Dispatchers.Default)

    suspend fun saveOnboarding(
        vehicleType: VehicleType,
        ch0: String,
        ch1: String,
        swapChannels: Boolean = false,
        carModel: CarModel? = null,
        bikeModel: BikeModel? = null
    ) {
        context.dataStore.edit { prefs ->
            prefs[Keys.ONBOARDING_DONE] = true
            prefs[Keys.VEHICLE_TYPE] = vehicleType.id
            if (carModel != null) {
                prefs[Keys.CAR_MODEL] = carModel.id
            }
            if (bikeModel != null) {
                prefs[Keys.BIKE_MODEL] = bikeModel.id
            }
            prefs[Keys.CHANNEL_0_NAME] = ch0.ifBlank { "کانال ۱" }
            prefs[Keys.CHANNEL_1_NAME] = ch1.ifBlank { "کانال ۲" }
            prefs[Keys.SWAP_CHANNELS] = swapChannels
        }
    }

    suspend fun setCarModel(carModel: CarModel) {
        context.dataStore.edit { prefs ->
            prefs[Keys.CAR_MODEL] = carModel.id
        }
    }

    suspend fun setBikeModel(bikeModel: BikeModel) {
        context.dataStore.edit { prefs ->
            prefs[Keys.BIKE_MODEL] = bikeModel.id
        }
    }

    suspend fun resetOnboarding() {
        context.dataStore.edit { prefs ->
            prefs[Keys.ONBOARDING_DONE] = false
        }
    }

    suspend fun markIntroAnimationSeen() {
        context.dataStore.edit { prefs ->
            prefs[Keys.INTRO_ANIMATION_SEEN] = true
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

    suspend fun setSwapChannels(swap: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SWAP_CHANNELS] = swap
        }
    }

    suspend fun saveWifiApSettings(ssid: String, password: String, maxUsers: Int) {
        context.dataStore.edit { prefs ->
            prefs[Keys.WIFI_SSID] = ssid.trim()
            prefs[Keys.WIFI_PASSWORD] = password
            prefs[Keys.WIFI_MAX_USERS] = maxUsers.coerceIn(1, 8)
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.id
        }
    }

    suspend fun setEffectsLayoutStyle(style: EffectsLayoutStyle) {
        context.dataStore.edit { prefs ->
            prefs[Keys.EFFECTS_LAYOUT_STYLE] = style.id
        }
    }

    suspend fun setTurnSignalColor(color: TurnSignalColor) {
        context.dataStore.edit { prefs ->
            prefs[Keys.TURN_SIGNAL_COLOR] = color.id
        }
    }

    suspend fun setSignalPositions(positions: Set<SignalPosition>) {
        val normalizedPos = positions.ifEmpty { SignalPosition.ALL }
        val derivedLamps = SignalLamp.fromPositions(normalizedPos)
        context.dataStore.edit { prefs ->
            prefs[Keys.SIGNAL_POSITIONS] = SignalPosition.encodeSet(normalizedPos)
            prefs[Keys.SIGNAL_LAMPS] = SignalLamp.encodeSet(derivedLamps)
        }
    }

    suspend fun setSignalLamps(lamps: Set<SignalLamp>) {
        val normalizedLamps = lamps.ifEmpty { SignalLamp.ALL }
        val derivedPositions = SignalLamp.toLegacyPositions(normalizedLamps)
        context.dataStore.edit { prefs ->
            prefs[Keys.SIGNAL_LAMPS] = SignalLamp.encodeSet(normalizedLamps)
            prefs[Keys.SIGNAL_POSITIONS] = SignalPosition.encodeSet(derivedPositions)
        }
    }

    suspend fun setCarBodyColor(color: CarBodyColor) {
        context.dataStore.edit { prefs ->
            prefs[Keys.CAR_BODY_COLOR] = color.id
        }
    }

    suspend fun setBikePaintId(paintId: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.BIKE_PAINT_ID] = paintId.ifBlank { "orig" }
        }
    }

    suspend fun setSpeedMultiplier(speed: Float) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SPEED_MULTIPLIER] = speed.coerceIn(0.25f, 3.0f)
        }
    }

    suspend fun setEffectSpeed(effectId: Long, speed: Float) {
        val clamped = speed.coerceIn(0.25f, 3.0f)
        context.dataStore.edit { prefs ->
            val current = parseEffectSpeeds(prefs[Keys.EFFECT_SPEEDS_JSON]).toMutableMap()
            if (abs(clamped - 1.0f) < 0.01f) {
                current.remove(effectId)
            } else {
                current[effectId] = clamped
            }
            if (current.isEmpty()) {
                prefs.remove(Keys.EFFECT_SPEEDS_JSON)
            } else {
                prefs[Keys.EFFECT_SPEEDS_JSON] = encodeEffectSpeeds(current)
            }
        }
    }

    suspend fun removeEffectSpeed(effectId: Long) {
        context.dataStore.edit { prefs ->
            val current = parseEffectSpeeds(prefs[Keys.EFFECT_SPEEDS_JSON]).toMutableMap()
            if (current.remove(effectId) != null) {
                if (current.isEmpty()) {
                    prefs.remove(Keys.EFFECT_SPEEDS_JSON)
                } else {
                    prefs[Keys.EFFECT_SPEEDS_JSON] = encodeEffectSpeeds(current)
                }
            }
        }
    }

    private fun parseEffectSpeeds(raw: String?): Map<Long, Float> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val json = JSONObject(raw)
            val result = mutableMapOf<Long, Float>()
            val keys = json.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val id = key.toLongOrNull() ?: continue
                val value = json.optDouble(key, Double.NaN)
                if (!value.isNaN()) {
                    val clamped = value.toFloat().coerceIn(0.25f, 3.0f)
                    if (abs(clamped - 1.0f) >= 0.01f) {
                        result[id] = clamped
                    }
                }
            }
            result.toMap()
        }.getOrDefault(emptyMap())
    }

    private fun encodeEffectSpeeds(map: Map<Long, Float>): String {
        val json = JSONObject()
        map.forEach { (id, speed) ->
            json.put(id.toString(), speed.toDouble())
        }
        return json.toString()
    }

    suspend fun setShowroomAutoRotate(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SHOWROOM_AUTO_ROTATE] = enabled
        }
    }

    suspend fun setAutoStopMusicOnEffect(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.AUTO_STOP_MUSIC_ON_EFFECT] = enabled
        }
    }

    suspend fun setLastActiveEffectName(name: String?) {
        context.dataStore.edit { prefs ->
            val clean = name?.takeIf {
                it.isNotBlank() && it != "__handshake__" && it != "__preview__"
            }
            if (clean == null) {
                prefs.remove(Keys.LAST_ACTIVE_EFFECT_NAME)
            } else {
                prefs[Keys.LAST_ACTIVE_EFFECT_NAME] = clean
            }
        }
    }

    suspend fun saveMusicSettings(ms: MusicSettings) {
        context.dataStore.edit { prefs ->
            val mode = ms.effectiveMode
            prefs[Keys.MUS_SENSITIVITY] = ms.sensitivity.coerceIn(10, 100)
            prefs[Keys.MUS_ENERGY_BIAS] = ms.energyBias.coerceIn(10, 100)
            prefs[Keys.MUS_RHYTHM_MODE] = mode.id
            prefs[Keys.MUS_STEREO] = mode == RhythmEngineMode.STEREO_LR
            prefs[Keys.MUS_SEPARATION] = ms.separation.coerceIn(0, 100)
            prefs[Keys.MUS_SWAP] = ms.swapChannels
            prefs[Keys.MUS_SHUFFLE] = ms.shuffle
            prefs[Keys.MUS_REPEAT_ONE] = ms.repeatOne
            prefs[Keys.MUS_BG_VIDEO] = ms.backgroundVideoEnabled
        }
    }
}
