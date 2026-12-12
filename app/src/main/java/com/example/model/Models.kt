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

    fun scaledDurationMs(speedMultiplier: Float = 1f): Int {
        val factor = 1f / speedMultiplier.coerceIn(0.25f, 3f)
        return (clampedDuration() * factor).toInt().coerceAtLeast(20)
    }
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
        return steps.joinToString("\n") { step ->
            val scaledMs = step.scaledDurationMs(speedMultiplier)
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
        ),
        LightEffect(
            id = -9,
            name = "پلیس اروپا",
            category = "پلیسی",
            isPreset = true,
            steps = listOf(
                EffectStep(true, false, 60),
                EffectStep(false, false, 40),
                EffectStep(false, true, 60),
                EffectStep(false, false, 40),
                EffectStep(true, false, 60),
                EffectStep(false, false, 40),
                EffectStep(false, true, 60),
                EffectStep(false, false, 40),
                EffectStep(true, true, 110),
                EffectStep(false, false, 90)
            )
        ),
        LightEffect(
            id = -10,
            name = "اسکورت VIP",
            category = "پلیسی",
            isPreset = true,
            steps = listOf(
                EffectStep(true, false, 50),
                EffectStep(false, false, 40),
                EffectStep(true, false, 50),
                EffectStep(false, false, 40),
                EffectStep(true, false, 50),
                EffectStep(false, false, 70),
                EffectStep(true, true, 75),
                EffectStep(false, false, 70),
                EffectStep(false, true, 50),
                EffectStep(false, false, 40),
                EffectStep(false, true, 50),
                EffectStep(false, false, 40),
                EffectStep(false, true, 50),
                EffectStep(false, false, 70),
                EffectStep(true, true, 75),
                EffectStep(false, false, 70)
            )
        ),
        LightEffect(
            id = -11,
            name = "ویگ‌واگ آمریکایی",
            category = "پلیسی",
            isPreset = true,
            steps = listOf(
                EffectStep(true, false, 240),
                EffectStep(false, false, 60),
                EffectStep(false, true, 240),
                EffectStep(false, false, 60),
                EffectStep(true, false, 70),
                EffectStep(false, false, 50),
                EffectStep(false, true, 70),
                EffectStep(false, false, 50)
            )
        ),
        LightEffect(
            id = -12,
            name = "گشت شبانه",
            category = "پلیسی",
            isPreset = true,
            steps = listOf(
                EffectStep(true, true, 80),
                EffectStep(true, false, 70),
                EffectStep(true, true, 80),
                EffectStep(true, false, 70),
                EffectStep(true, true, 80),
                EffectStep(true, false, 70),
                EffectStep(true, true, 80),
                EffectStep(false, true, 70),
                EffectStep(true, true, 80),
                EffectStep(false, true, 70),
                EffectStep(true, true, 80),
                EffectStep(false, true, 70)
            )
        ),
        LightEffect(
            id = -13,
            name = "هشدار ترافیکی",
            category = "پلیسی",
            isPreset = true,
            steps = listOf(
                EffectStep(true, false, 90),
                EffectStep(false, false, 60),
                EffectStep(true, false, 90),
                EffectStep(false, false, 160),
                EffectStep(false, true, 90),
                EffectStep(false, false, 60),
                EffectStep(false, true, 90),
                EffectStep(false, false, 160)
            )
        ),
        LightEffect(
            id = -14,
            name = "رقص پروانه‌ای",
            category = "رگباری",
            isPreset = true,
            steps = listOf(
                EffectStep(true, false, 65),
                EffectStep(false, true, 65),
                EffectStep(true, false, 65),
                EffectStep(false, true, 65),
                EffectStep(true, true, 95),
                EffectStep(false, false, 180)
            )
        ),
        LightEffect(
            id = -15,
            name = "بیکن هواپیما",
            category = "رگباری",
            isPreset = true,
            steps = listOf(
                EffectStep(true, true, 45),
                EffectStep(false, false, 85),
                EffectStep(true, true, 45),
                EffectStep(false, false, 720)
            )
        ),
        LightEffect(
            id = -16,
            name = "رعد و برق",
            category = "رگباری",
            isPreset = true,
            steps = listOf(
                EffectStep(true, false, 40),
                EffectStep(false, false, 50),
                EffectStep(true, true, 55),
                EffectStep(false, false, 45),
                EffectStep(true, true, 85),
                EffectStep(false, true, 70),
                EffectStep(true, true, 40),
                EffectStep(false, false, 650)
            )
        ),
        LightEffect(
            id = -17,
            name = "رگبار چهارگانه",
            category = "رگباری",
            isPreset = true,
            steps = listOf(
                EffectStep(true, false, 45),
                EffectStep(false, false, 45),
                EffectStep(true, false, 45),
                EffectStep(false, false, 45),
                EffectStep(false, true, 45),
                EffectStep(false, false, 45),
                EffectStep(false, true, 45),
                EffectStep(false, false, 45),
                EffectStep(true, true, 55),
                EffectStep(false, false, 45),
                EffectStep(true, true, 55),
                EffectStep(false, false, 220)
            )
        ),
        LightEffect(
            id = -18,
            name = "بارانی F1",
            category = "رگباری",
            isPreset = true,
            steps = listOf(
                EffectStep(true, true, 75),
                EffectStep(false, false, 75),
                EffectStep(true, true, 75),
                EffectStep(false, false, 75),
                EffectStep(true, true, 210),
                EffectStep(false, false, 150)
            )
        ),
        LightEffect(
            id = -19,
            name = "استروب شلاقی",
            category = "رگباری",
            isPreset = true,
            steps = listOf(
                EffectStep(true, false, 55),
                EffectStep(false, false, 45),
                EffectStep(true, false, 55),
                EffectStep(false, false, 45),
                EffectStep(true, false, 55),
                EffectStep(false, false, 70),
                EffectStep(false, true, 260),
                EffectStep(false, false, 140)
            )
        ),
        LightEffect(
            id = -20,
            name = "استارت درگ",
            category = "مسابقه‌ای",
            isPreset = true,
            steps = listOf(
                EffectStep(true, false, 280),
                EffectStep(false, false, 180),
                EffectStep(false, true, 280),
                EffectStep(false, false, 180),
                EffectStep(true, false, 140),
                EffectStep(false, true, 140),
                EffectStep(true, false, 90),
                EffectStep(false, true, 90),
                EffectStep(true, true, 700),
                EffectStep(false, false, 350)
            )
        ),
        LightEffect(
            id = -21,
            name = "شیفت‌لایت دنده",
            category = "مسابقه‌ای",
            isPreset = true,
            steps = listOf(
                EffectStep(true, false, 220),
                EffectStep(false, true, 220),
                EffectStep(true, false, 150),
                EffectStep(false, true, 150),
                EffectStep(true, false, 95),
                EffectStep(false, true, 95),
                EffectStep(true, true, 55),
                EffectStep(false, false, 55),
                EffectStep(true, true, 55),
                EffectStep(false, false, 260)
            )
        ),
        LightEffect(
            id = -22,
            name = "پالس توربو",
            category = "مسابقه‌ای",
            isPreset = true,
            steps = listOf(
                EffectStep(true, false, 110),
                EffectStep(false, false, 60),
                EffectStep(false, true, 110),
                EffectStep(false, false, 60),
                EffectStep(true, true, 420),
                EffectStep(false, false, 140)
            )
        ),
        LightEffect(
            id = -23,
            name = "سیفتی‌کار",
            category = "مسابقه‌ای",
            isPreset = true,
            steps = listOf(
                EffectStep(true, true, 80),
                EffectStep(false, false, 80),
                EffectStep(true, false, 180),
                EffectStep(false, true, 180),
                EffectStep(true, true, 80),
                EffectStep(false, false, 140)
            )
        ),
        LightEffect(
            id = -24,
            name = "گالوپ مسابقه‌ای",
            category = "مسابقه‌ای",
            isPreset = true,
            steps = listOf(
                EffectStep(true, false, 80),
                EffectStep(false, false, 60),
                EffectStep(false, true, 80),
                EffectStep(false, false, 60),
                EffectStep(true, true, 220),
                EffectStep(false, false, 160)
            )
        ),
        LightEffect(
            id = -25,
            name = "اسکنر نایت‌رایدر",
            category = "نمایشی",
            isPreset = true,
            steps = listOf(
                EffectStep(true, false, 180),
                EffectStep(true, true, 90),
                EffectStep(false, true, 180),
                EffectStep(true, true, 90)
            )
        ),
        LightEffect(
            id = -26,
            name = "موج رفت و برگشت",
            category = "نمایشی",
            isPreset = true,
            steps = listOf(
                EffectStep(true, false, 140),
                EffectStep(true, true, 140),
                EffectStep(false, true, 140),
                EffectStep(false, false, 140),
                EffectStep(false, true, 140),
                EffectStep(true, true, 140),
                EffectStep(true, false, 140),
                EffectStep(false, false, 240)
            )
        ),
        LightEffect(
            id = -27,
            name = "ریتم بیس هیپ‌هاپ",
            category = "نمایشی",
            isPreset = true,
            steps = listOf(
                EffectStep(true, true, 120),
                EffectStep(false, false, 120),
                EffectStep(true, true, 120),
                EffectStep(false, false, 220),
                EffectStep(true, false, 100),
                EffectStep(false, true, 100),
                EffectStep(true, true, 160),
                EffectStep(false, false, 260)
            )
        ),
        LightEffect(
            id = -28,
            name = "ضرب تکنو",
            category = "نمایشی",
            isPreset = true,
            steps = listOf(
                EffectStep(true, false, 160),
                EffectStep(false, false, 80),
                EffectStep(false, true, 160),
                EffectStep(false, false, 80),
                EffectStep(true, false, 160),
                EffectStep(false, false, 80),
                EffectStep(false, true, 70),
                EffectStep(false, false, 50),
                EffectStep(true, true, 70),
                EffectStep(false, false, 50)
            )
        ),
        LightEffect(
            id = -29,
            name = "چشمک شیطنت",
            category = "نمایشی",
            isPreset = true,
            steps = listOf(
                EffectStep(true, true, 350),
                EffectStep(true, false, 120),
                EffectStep(true, true, 350),
                EffectStep(false, true, 120)
            )
        ),
        LightEffect(
            id = -30,
            name = "آینه‌ای متقاطع",
            category = "نمایشی",
            isPreset = true,
            steps = listOf(
                EffectStep(true, false, 360),
                EffectStep(false, true, 90),
                EffectStep(false, true, 360),
                EffectStep(true, false, 90)
            )
        ),
        LightEffect(
            id = -31,
            name = "کد مورس SOS",
            category = "هشدار",
            isPreset = true,
            steps = listOf(
                EffectStep(true, true, 120),
                EffectStep(false, false, 110),
                EffectStep(true, true, 120),
                EffectStep(false, false, 110),
                EffectStep(true, true, 120),
                EffectStep(false, false, 240),
                EffectStep(true, true, 340),
                EffectStep(false, false, 110),
                EffectStep(true, true, 340),
                EffectStep(false, false, 110),
                EffectStep(true, true, 340),
                EffectStep(false, false, 240),
                EffectStep(true, true, 120),
                EffectStep(false, false, 110),
                EffectStep(true, true, 120),
                EffectStep(false, false, 110),
                EffectStep(true, true, 120),
                EffectStep(false, false, 550)
            )
        ),
        LightEffect(
            id = -32,
            name = "فلاشر جاده‌ای",
            category = "کلاسیک",
            isPreset = true,
            steps = listOf(
                EffectStep(true, false, 280),
                EffectStep(false, false, 140),
                EffectStep(false, true, 280),
                EffectStep(false, false, 140)
            )
        ),
        LightEffect(
            id = -33,
            name = "دابل‌بلینک آرام",
            category = "کلاسیک",
            isPreset = true,
            steps = listOf(
                EffectStep(true, true, 110),
                EffectStep(false, false, 90),
                EffectStep(true, true, 110),
                EffectStep(false, false, 520)
            )
        ),
        LightEffect(
            id = -34,
            name = "موج نرم کروز",
            category = "کلاسیک",
            isPreset = true,
            steps = listOf(
                EffectStep(true, false, 420),
                EffectStep(true, true, 80),
                EffectStep(false, true, 420),
                EffectStep(true, true, 80)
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
