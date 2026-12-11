package com.example.model

import android.net.Uri

enum class VehicleType(val id: String, val labelFa: String) {
    CAR("car", "ماشین"),
    BIKE("bike", "موتور");

    companion object {
        fun fromId(id: String?): VehicleType = entries.firstOrNull { it.id == id } ?: CAR
    }
}

enum class ThemeMode(val id: String, val labelFa: String) {
    DARK("dark", "تیره (کاکپیت)"),
    LIGHT("light", "روشن"),
    SYSTEM("system", "هماهنگ با سیستم");

    companion object {
        fun fromId(id: String?): ThemeMode = entries.firstOrNull { it.id == id } ?: DARK
    }
}

enum class ConnectionMode {
    CHECKING,
    ONLINE,
    OFFLINE,
    DEMO
}

enum class AppDestination {
    SPLASH,
    CONNECT,
    VEHICLE_PICK,
    CHANNEL_NAME,
    MAIN
}

enum class MainTab(val titleFa: String) {
    EFFECTS("افکت‌ها"),
    SOUND_KIT("کیت صدا"),
    BUILDER("شخصی‌سازی"),
    MUSIC("موزیک"),
    SETTINGS("تنظیمات")
}

data class EffectStep(
    val ch0: Boolean,
    val ch1: Boolean,
    val durationMs: Int
) {
    fun clampedDuration(): Int = durationMs.coerceIn(20, 10000)
}

data class LightEffect(
    val id: Long = 0L,
    val name: String,
    val steps: List<EffectStep>,
    val isPreset: Boolean = false,
    val category: String = "سفارشی"
) {
    val totalDurationMs: Int
        get() = steps.sumOf { it.clampedDuration() }

    fun toCsv(speedMultiplier: Float = 1f): String {
        val factor = (1f / speedMultiplier.coerceIn(0.25f, 3f))
        return steps.joinToString("\n") { step ->
            val scaledMs = (step.clampedDuration() * factor).toInt().coerceAtLeast(20)
            val c0 = if (step.ch0) 1 else 0
            val c1 = if (step.ch1) 1 else 0
            "$scaledMs\n$c0,$c1"
        }
    }
}

data class MusicSettings(
    val sensitivity: Int = 60,
    val stereoMode: Boolean = false,
    val separation: Int = 60,
    val swapChannels: Boolean = false,
    val shuffle: Boolean = false,
    val repeatAll: Boolean = true
)

data class AudioTrackItem(
    val id: String,
    val title: String,
    val uri: Uri,
    val durationMs: Long = 0L,
    val isBuiltInDemo: Boolean = false
)

data class MusicPlaylist(
    val id: Long,
    val name: String,
    val tracks: List<AudioTrackItem>,
    val isDemoPlaylist: Boolean = false
)

enum class SoundProfile(
    val id: String,
    val titleFa: String,
    val subtitleFa: String
) {
    AUTO_RELAY("relay", "رله خودرو", "تیک‌تاک مکانیکی رله فلاشر"),
    DRUM_KIT("drum", "درام کیت", "کیک چپ، اسنیر راست و باس"),
    XENON_STROBE("xenon", "تخلیه زنون", "پالس ولتاژ بالا و استروب"),
    POLICE_CHIRP("police", "آژیر پلیسی", "تک‌پالس تاکتیکال دوگانه"),
    CYBER_SYNTH("synth", "سینت سایزر", "آکورد و پالس الکترونیک"),
    HEARTBEAT_SUB("heartbeat", "ضربان قلب", "بیس عمیق و گرم ساب");

    companion object {
        fun fromId(id: String?): SoundProfile = entries.firstOrNull { it.id == id } ?: AUTO_RELAY
    }
}

enum class TorchSyncMode(val id: String, val labelFa: String) {
    OFF("off", "خاموش"),
    BOTH("both", "هر دو کانال"),
    CH0_ONLY("ch0", "فقط کانال ۱"),
    CH1_ONLY("ch1", "فقط کانال ۲"),
    SIMULTANEOUS("simultaneous", "هر دو همزمان");

    companion object {
        fun fromId(id: String?): TorchSyncMode = entries.firstOrNull { it.id == id } ?: BOTH
    }
}

data class SoundEngineSettings(
    val enabled: Boolean = true,
    val profile: SoundProfile = SoundProfile.AUTO_RELAY,
    val volume: Float = 0.85f,
    val pitchMultiplier: Float = 1.0f,
    val stereoPanning: Boolean = true,
    val triggerOnOffEdge: Boolean = true,
    val muteDuringMusic: Boolean = true,
    val torchSyncMode: TorchSyncMode = TorchSyncMode.BOTH,
    val screenFlashEnabled: Boolean = true,
    val strobeHz: Int = 7
)

object PresetEffects {
    val builtIn: List<LightEffect> = listOf(
        LightEffect(
            id = -1,
            name = "چشمک متناوب",
            category = "کلاسیک",
            isPreset = true,
            steps = listOf(
                EffectStep(ch0 = true, ch1 = false, durationMs = 300),
                EffectStep(ch0 = false, ch1 = true, durationMs = 300)
            )
        ),
        LightEffect(
            id = -2,
            name = "فلاشر دوتایی",
            category = "کلاسیک",
            isPreset = true,
            steps = listOf(
                EffectStep(ch0 = true, ch1 = true, durationMs = 350),
                EffectStep(ch0 = false, ch1 = false, durationMs = 350)
            )
        ),
        LightEffect(
            id = -3,
            name = "پلیس",
            category = "پلیسی",
            isPreset = true,
            steps = listOf(
                EffectStep(true, false, 70),
                EffectStep(false, false, 70),
                EffectStep(true, false, 70),
                EffectStep(false, false, 70),
                EffectStep(false, true, 70),
                EffectStep(false, false, 70),
                EffectStep(false, true, 70),
                EffectStep(false, false, 70)
            )
        ),
        LightEffect(
            id = -4,
            name = "تپش سریع",
            category = "رگباری",
            isPreset = true,
            steps = listOf(
                EffectStep(true, true, 50),
                EffectStep(false, false, 150)
            )
        ),
        LightEffect(
            id = -5,
            name = "خوش‌آمد",
            category = "نمایشی",
            isPreset = true,
            steps = listOf(
                EffectStep(true, false, 150),
                EffectStep(false, true, 150),
                EffectStep(true, true, 500),
                EffectStep(false, false, 300)
            )
        ),
        LightEffect(
            id = -6,
            name = "روشن ثابت",
            category = "ثابت",
            isPreset = true,
            steps = listOf(
                EffectStep(true, true, 1000)
            )
        ),
        LightEffect(
            id = -7,
            name = "ضربان قلب",
            category = "نمایشی",
            isPreset = true,
            steps = listOf(
                EffectStep(true, true, 90),
                EffectStep(false, false, 90),
                EffectStep(true, true, 140),
                EffectStep(false, false, 580)
            )
        ),
        LightEffect(
            id = -8,
            name = "رگبار سه‌تایی",
            category = "رگباری",
            isPreset = true,
            steps = listOf(
                EffectStep(true, false, 60),
                EffectStep(false, false, 50),
                EffectStep(true, false, 60),
                EffectStep(false, false, 50),
                EffectStep(true, false, 60),
                EffectStep(false, false, 180),
                EffectStep(false, true, 60),
                EffectStep(false, false, 50),
                EffectStep(false, true, 60),
                EffectStep(false, false, 50),
                EffectStep(false, true, 60),
                EffectStep(false, false, 180)
            )
        )
    )

    fun parseCsv(csvText: String): List<EffectStep> {
        val lines = csvText.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val result = mutableListOf<EffectStep>()
        var i = 0
        while (i + 1 < lines.size) {
            val dur = lines[i].toIntOrNull()?.coerceIn(20, 10000)
            val chans = lines[i + 1].split(",").map { it.trim() }
            if (dur != null && chans.size >= 2) {
                val c0 = chans[0] == "1" || chans[0].equals("true", ignoreCase = true)
                val c1 = chans[1] == "1" || chans[1].equals("true", ignoreCase = true)
                result.add(EffectStep(c0, c1, dur))
                i += 2
            } else {
                i++
            }
        }
        return result
    }
}
