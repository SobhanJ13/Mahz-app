package com.example.model

import android.net.Uri

enum class VehicleType(val id: String, val labelFa: String) {
    CAR("car", "ماشین"),
    BIKE("bike", "موتور");

    companion object {
        fun fromId(id: String?): VehicleType = entries.firstOrNull { it.id == id } ?: CAR
    }
}

enum class CarModel(
    val id: String,
    val labelFa: String,
    val shortLabelFa: String,
    val subtitleFa: String,
    val glbKey: String,
    val hasFog: Boolean,
    val hasFenderSignal: Boolean = true,
    val hasMirrorSignal: Boolean = false
) {
    PEUGEOT_405("peugeot_405", "پژو ۴۰۵", "پژو ۴۰۵", "سدان کلاسیک ایران‌خودرو", "p405", false, hasFenderSignal = true, hasMirrorSignal = false),
    PEUGEOT_PARS("peugeot_pars", "پژو پارس", "پارس", "سدان محبوب با چراغ دوتکه", "pars", true, hasFenderSignal = true, hasMirrorSignal = true),
    PRIDE_111("pride_111", "پراید ۱۱۱", "پراید ۱۱۱", "هاچ‌بک اسپرت سایپا با مه‌شکن", "saipa111", true, hasFenderSignal = true, hasMirrorSignal = false),
    SAMAND_LX("samand_lx", "سمند LX", "سمند LX", "سدان ملی ایران‌خودرو", "samand", true, hasFenderSignal = true, hasMirrorSignal = false),
    PRIDE_131("pride_131", "پراید ۱۳۱", "پراید ۱۳۱", "سدان شهری سایپا", "saipa", false, hasFenderSignal = true, hasMirrorSignal = false),
    DENA_PLUS("dena_plus", "دنا پلاس", "دنا پلاس", "سدان مدرن با چراغ نئون LED", "dena", true, hasFenderSignal = false, hasMirrorSignal = true);

    val supportedSignalZones: Set<SignalZone>
        get() = buildSet {
            add(SignalZone.FRONT)
            if (hasFenderSignal) add(SignalZone.FENDER)
            if (hasMirrorSignal) add(SignalZone.MIRROR)
            add(SignalZone.REAR)
        }

    val supportedSignalLamps: Set<SignalLamp>
        get() = SignalLamp.entries.filterTo(mutableSetOf()) { it.zone in supportedSignalZones }

    companion object {
        fun fromId(id: String?): CarModel = entries.firstOrNull { it.id == id } ?: PEUGEOT_405
    }
}

enum class CarBodyColor(
    val id: String,
    val labelFa: String,
    val hex: String,
    val swatchArgb: Long
) {
    WHITE("white", "سفید صدفی", "#f2f3f5", 0xFFF2F3F5),
    BLACK("black", "مشکی آبنوس", "#101218", 0xFF101218),
    SILVER("silver", "نقره‌ای متالیک", "#a9b0b8", 0xFFA9B0B8),
    GRAPHITE("graphite", "خاکستری سربی", "#3f4550", 0xFF3F4550),
    CRIMSON("crimson", "قرمز آلبالویی", "#9e1120", 0xFF9E1120),
    NAVY("navy", "آبی کاربنی", "#163b8a", 0xFF163B8A),
    EMERALD("emerald", "سبز یشمی", "#145a42", 0xFF145A42),
    CHAMPAGNE("champagne", "بژ طلایی", "#c8b48c", 0xFFC8B48C);

    companion object {
        fun fromId(id: String?): CarBodyColor = entries.firstOrNull { it.id == id } ?: WHITE
    }
}

enum class ShowroomEnv(val id: String, val labelFa: String) {
    NIGHT("night", "شب"),
    SUNSET("sunset", "غروب"),
    DAY("day", "روز")
}

enum class ShowroomCamera(val id: String, val labelFa: String) {
    REAR_HERO("rear_hero", "سه‌رخ عقب"),
    HERO("hero", "نمایشگاهی"),
    REAR("rear", "عقب"),
    FRONT("front", "رو‌به‌رو"),
    SIDE("side", "بغل"),
    TOP("top", "بالا")
}

data class ShowroomLightState(
    val headMode: Int = 1,
    val fogOn: Boolean = false,
    val brakeOn: Boolean = false,
    val reverseOn: Boolean = false,
    val driveOn: Boolean = false,
    val autoRotate: Boolean = false,
    val showGuides: Boolean = true,
    val env: ShowroomEnv = ShowroomEnv.NIGHT,
    val camera: ShowroomCamera = ShowroomCamera.REAR_HERO,
    val flashNonce: Int = 0,
    val welcomeShowNonce: Int = 0
)

enum class BikeModel(
    val id: String,
    val labelFa: String,
    val shortLabelFa: String,
    val subtitleFa: String,
    val glbKey: String
) {
    HONDA_CG125(
        id = "honda_cg125",
        labelFa = "هوندا CG125",
        shortLabelFa = "CG125",
        subtitleFa = "مدل سه‌بعدی کلاسیک با چراغ و راهنمای واقعی",
        glbKey = "cg125"
    ),
    HONDA_CBR600F(
        id = "honda_cbr600f",
        labelFa = "هوندا CBR600F",
        shortLabelFa = "CBR600F",
        subtitleFa = "مدل سه‌بعدی سوپراسپرت با جفت چراغ جلو",
        glbKey = "cbr"
    ),
    HONDA_SH150I(
        id = "honda_sh150i",
        labelFa = "هوندا SH 150i",
        shortLabelFa = "SH 150i",
        subtitleFa = "مدل سه‌بعدی اسکوتر با چراغ LED اصلی",
        glbKey = "sh150"
    );

    val is3D: Boolean get() = true

    companion object {
        val SUPPORTED_SIGNAL_ZONES: Set<SignalZone> = setOf(SignalZone.FRONT, SignalZone.REAR)
        val SUPPORTED_SIGNAL_LAMPS: Set<SignalLamp> = setOf(
            SignalLamp.FRONT_LEFT,
            SignalLamp.FRONT_RIGHT,
            SignalLamp.REAR_LEFT,
            SignalLamp.REAR_RIGHT
        )

        fun fromId(id: String?): BikeModel = entries.firstOrNull { it.id == id } ?: HONDA_CG125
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

enum class EffectsLayoutStyle(
    val id: String,
    val labelFa: String,
    val subtitleFa: String
) {
    DETAILED_LIST(
        id = "detailed_list",
        labelFa = "لیست کامل",
        subtitleFa = "کارت‌های فعلی با دکمه پخش، مراحل و نوار رنگی"
    ),
    CERAMIC_TILES(
        id = "ceramic_tiles",
        labelFa = "سرامیکی",
        subtitleFa = "کاشی‌های مربعی ۲ ستونه با نمای سریع"
    ),
    COMPACT_ROWS(
        id = "compact_rows",
        labelFa = "فشرده",
        subtitleFa = "ردیف‌های جمع‌وجور برای اسکن سریع"
    ),
    GRID_3COL(
        id = "grid_3col",
        labelFa = "موزاییکی ۳تایی",
        subtitleFa = "شبکه ۳ ستونه مناسب اجرای سریع"
    );

    companion object {
        fun fromId(id: String?): EffectsLayoutStyle =
            entries.firstOrNull { it.id == id } ?: DETAILED_LIST
    }
}

enum class TurnSignalColor(val id: String, val labelFa: String) {
    YELLOW("yellow", "زرد"),
    WHITE("white", "سفید");

    companion object {
        fun fromId(id: String?): TurnSignalColor = entries.firstOrNull { it.id == id } ?: YELLOW
    }
}

enum class SignalPosition(val id: String, val labelFa: String) {
    FRONT("front", "جلو"),
    FENDER("fender", "گلگیر (بغل)"),
    REAR("rear", "عقب");

    companion object {
        val ALL: Set<SignalPosition> = entries.toSet()

        fun fromId(id: String?): SignalPosition? =
            entries.firstOrNull { it.id == id?.trim()?.lowercase() }

        fun parseSet(raw: String?): Set<SignalPosition> {
            if (raw.isNullOrBlank()) return ALL
            val parsed = raw.split(',')
                .mapNotNull { fromId(it) }
                .toSet()
            return parsed.ifEmpty { ALL }
        }

        fun encodeSet(positions: Set<SignalPosition>): String {
            val normalized = positions.ifEmpty { ALL }
            return entries.filter { it in normalized }.joinToString(",") { it.id }
        }

        fun summaryFa(positions: Set<SignalPosition>): String {
            val normalized = positions.ifEmpty { ALL }
            return when {
                normalized.size == entries.size -> "همه (جلو، گلگیر و عقب)"
                normalized.size == 1 -> "فقط ${normalized.first().labelFa}"
                else -> entries.filter { it in normalized }.joinToString(" + ") { it.labelFa }
            }
        }
    }
}

enum class SignalSide(val id: String, val labelFa: String) {
    LEFT("left", "چپ"),
    RIGHT("right", "راست")
}

enum class SignalZone(
    val id: String,
    val labelFa: String,
    val shortLabelFa: String
) {
    FRONT("front", "چراغ جلو", "جلو"),
    FENDER("fender", "گلگیر (بغل)", "گلگیر"),
    MIRROR("mirror", "آینه بغل", "آینه"),
    REAR("rear", "چراغ عقب", "عقب");

    val leftLamp: SignalLamp
        get() = SignalLamp.lamp(this, SignalSide.LEFT)

    val rightLamp: SignalLamp
        get() = SignalLamp.lamp(this, SignalSide.RIGHT)

    val pairLamps: Set<SignalLamp>
        get() = setOf(leftLamp, rightLamp)
}

enum class SignalLamp(
    val id: String,
    val zone: SignalZone,
    val side: SignalSide,
    val labelFa: String,
    val shortLabelFa: String
) {
    FRONT_LEFT("front_left", SignalZone.FRONT, SignalSide.LEFT, "چراغ راهنمای جلو چپ", "جلو چپ"),
    FRONT_RIGHT("front_right", SignalZone.FRONT, SignalSide.RIGHT, "چراغ راهنمای جلو راست", "جلو راست"),
    FENDER_LEFT("fender_left", SignalZone.FENDER, SignalSide.LEFT, "چراغ راهنمای گلگیر چپ", "گلگیر چپ"),
    FENDER_RIGHT("fender_right", SignalZone.FENDER, SignalSide.RIGHT, "چراغ راهنمای گلگیر راست", "گلگیر راست"),
    MIRROR_LEFT("mirror_left", SignalZone.MIRROR, SignalSide.LEFT, "چراغ راهنمای آینه چپ", "آینه چپ"),
    MIRROR_RIGHT("mirror_right", SignalZone.MIRROR, SignalSide.RIGHT, "چراغ راهنمای آینه راست", "آینه راست"),
    REAR_LEFT("rear_left", SignalZone.REAR, SignalSide.LEFT, "چراغ راهنمای عقب چپ", "عقب چپ"),
    REAR_RIGHT("rear_right", SignalZone.REAR, SignalSide.RIGHT, "چراغ راهنمای عقب راست", "عقب راست");

    companion object {
        val ALL: Set<SignalLamp> = entries.toSet()

        fun lamp(zone: SignalZone, side: SignalSide): SignalLamp = when (zone) {
            SignalZone.FRONT -> if (side == SignalSide.LEFT) FRONT_LEFT else FRONT_RIGHT
            SignalZone.FENDER -> if (side == SignalSide.LEFT) FENDER_LEFT else FENDER_RIGHT
            SignalZone.MIRROR -> if (side == SignalSide.LEFT) MIRROR_LEFT else MIRROR_RIGHT
            SignalZone.REAR -> if (side == SignalSide.LEFT) REAR_LEFT else REAR_RIGHT
        }

        fun bySide(side: SignalSide): Set<SignalLamp> =
            entries.filterTo(mutableSetOf()) { it.side == side }

        fun fromId(id: String?): SignalLamp? =
            entries.firstOrNull { it.id == id?.trim()?.lowercase() }

        fun parseSet(raw: String?): Set<SignalLamp> {
            if (raw.isNullOrBlank()) return ALL
            val parsed = raw.split(',')
                .mapNotNull { fromId(it) }
                .toSet()
            return parsed.ifEmpty { ALL }
        }

        fun encodeSet(lamps: Set<SignalLamp>): String {
            val normalized = lamps.ifEmpty { ALL }
            return entries.filter { it in normalized }.joinToString(",") { it.id }
        }

        fun fromPositions(positions: Set<SignalPosition>): Set<SignalLamp> {
            val normalized = positions.ifEmpty { SignalPosition.ALL }
            return buildSet {
                if (SignalPosition.FRONT in normalized) {
                    add(FRONT_LEFT)
                    add(FRONT_RIGHT)
                }
                if (SignalPosition.FENDER in normalized) {
                    add(FENDER_LEFT)
                    add(FENDER_RIGHT)
                    add(MIRROR_LEFT)
                    add(MIRROR_RIGHT)
                }
                if (SignalPosition.REAR in normalized) {
                    add(REAR_LEFT)
                    add(REAR_RIGHT)
                }
            }.ifEmpty { ALL }
        }

        fun toLegacyPositions(lamps: Set<SignalLamp>): Set<SignalPosition> {
            val normalized = lamps.ifEmpty { ALL }
            return buildSet {
                if (FRONT_LEFT in normalized || FRONT_RIGHT in normalized) {
                    add(SignalPosition.FRONT)
                }
                if (
                    FENDER_LEFT in normalized || FENDER_RIGHT in normalized ||
                    MIRROR_LEFT in normalized || MIRROR_RIGHT in normalized
                ) {
                    add(SignalPosition.FENDER)
                }
                if (REAR_LEFT in normalized || REAR_RIGHT in normalized) {
                    add(SignalPosition.REAR)
                }
            }.ifEmpty { SignalPosition.ALL }
        }

        fun summaryFa(lamps: Set<SignalLamp>, supported: Set<SignalLamp> = ALL): String {
            val validSupported = supported.ifEmpty { ALL }
            val active = (lamps intersect validSupported).ifEmpty { validSupported }
            if (active.size == validSupported.size) {
                return "همه چراغ‌ها"
            }
            if (active.size == 1) {
                return "فقط ${active.first().shortLabelFa}"
            }
            val supportedZones = SignalZone.entries.filter { z ->
                z.leftLamp in validSupported || z.rightLamp in validSupported
            }
            val allZonesWhole = supportedZones.all { z ->
                val lIn = z.leftLamp in active
                val rIn = z.rightLamp in active
                lIn == rIn
            }
            if (allZonesWhole) {
                val activeZones = supportedZones.filter { it.leftLamp in active }
                return if (activeZones.size == 1) {
                    "فقط ${activeZones.first().shortLabelFa}"
                } else {
                    activeZones.joinToString(" + ") { it.shortLabelFa }
                }
            }
            val leftSupported = validSupported.filterTo(mutableSetOf()) { it.side == SignalSide.LEFT }
            val rightSupported = validSupported.filterTo(mutableSetOf()) { it.side == SignalSide.RIGHT }
            if (active == leftSupported) return "فقط سمت چپ"
            if (active == rightSupported) return "فقط سمت راست"

            val ordered = entries.filter { it in active }
            return if (ordered.size <= 3) {
                ordered.joinToString(" + ") { it.shortLabelFa }
            } else {
                "${ordered.size} از ${validSupported.size} چراغ"
            }
        }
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
    VEHICLE_MODEL,
    CHANNEL_NAME,
    INTRO,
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
    val category: String = "سفارشی",
    val subtitle: String? = null,
    val isFeatured: Boolean = false
) {
    val totalDurationMs: Int
        get() = steps.sumOf { it.clampedDuration() }

    fun toCsv(speedMultiplier: Float = 1f, swapChannels: Boolean = false): String {
        return steps.joinToString("\n") { step ->
            val scaledMs = step.scaledDurationMs(speedMultiplier)
            val c0 = if (if (swapChannels) step.ch1 else step.ch0) 1 else 0
            val c1 = if (if (swapChannels) step.ch0 else step.ch1) 1 else 0
            "$scaledMs\n$c0,$c1"
        }
    }
}

data class EffectSequenceItem(
    val uid: Long,
    val effect: LightEffect,
    val repeatCount: Int = 1,
    val speedMultiplier: Float = 1f
) {
    val safeRepeat: Int get() = repeatCount.coerceIn(1, 20)
    val safeSpeed: Float get() = speedMultiplier.coerceIn(0.5f, 2.0f)
    val scaledSteps: List<EffectStep>
        get() = if (kotlin.math.abs(safeSpeed - 1f) < 0.01f) {
            effect.steps
        } else {
            effect.steps.map { step ->
                step.copy(durationMs = step.scaledDurationMs(safeSpeed))
            }
        }
    val singleDurationMs: Int
        get() = scaledSteps.sumOf { it.clampedDuration() }
    val totalDurationMs: Int get() = singleDurationMs * safeRepeat

    companion object {
        fun nextSpeed(current: Float): Float {
            return when {
                current < 0.75f -> 1.0f
                current < 1.25f -> 1.5f
                current < 1.75f -> 2.0f
                else -> 0.5f
            }
        }

        fun formatSpeedLabel(speed: Float): String {
            val rounded = kotlin.math.round(speed * 100f) / 100f
            val asInt = rounded.toInt()
            return if (kotlin.math.abs(rounded - asInt) < 0.01f) {
                "${asInt}×"
            } else {
                val formatted = String.format(java.util.Locale.US, "%.2f", rounded)
                    .trimEnd('0')
                    .trimEnd('.')
                "${formatted}×"
            }
        }
    }
}

enum class RhythmEngineMode(
    val id: String,
    val labelFa: String,
    val shortLabelFa: String,
    val descriptionFa: String
) {
    SMART_AUTO(
        id = "smart_auto",
        labelFa = "هوشمند خودکار",
        shortLabelFa = "هوشمند",
        descriptionFa = "تشخیص BPM، دراپ و اوج‌گیری با چرخش خودکار الگوهای جفت، چپ‌وراست و رگبار"
    ),
    SMART_BOTH(
        id = "smart_both",
        labelFa = "جفت کوبنده",
        shortLabelFa = "جفت",
        descriptionFa = "تمرکز روی کوبش هم‌زمان دو چراغ روی ضرب اصلی و تفکیک چپ‌وراست در فینیش‌ها"
    ),
    SMART_ALTERNATE(
        id = "smart_alternate",
        labelFa = "چپ و راست ریتمیک",
        shortLabelFa = "چپ/راست",
        descriptionFa = "الگوهای رفت‌وبرگشتی و دوتایی قفل‌شده روی ریتم با ضربه جفت در دراپ‌ها"
    ),
    SMART_CLUB(
        id = "smart_club",
        labelFa = "کلاب پرانرژی",
        shortLabelFa = "کلاب",
        descriptionFa = "ریتم تندتر با ضربات نیم‌ضرب، رگبارهای هماهنگ و واکنش سریع روی اوج آهنگ"
    ),
    STEREO_LR(
        id = "stereo_lr",
        labelFa = "استریو چپ/راست",
        shortLabelFa = "استریو",
        descriptionFa = "واکنش مستقیم هر چراغ به صدای واقعی کانال چپ یا راست آهنگ"
    );

    companion object {
        fun fromId(id: String?): RhythmEngineMode = entries.firstOrNull { it.id == id } ?: SMART_AUTO
    }
}

enum class MusicEnergyPhase(val id: String, val labelFa: String) {
    QUIET("quiet", "آرام"),
    BREAKDOWN("breakdown", "ملایم"),
    GROOVE("groove", "ریتم اصلی"),
    BUILDUP("buildup", "اوج‌گیری"),
    DROP("drop", "دراپ")
}

enum class ChoreoPattern(val id: String, val labelFa: String) {
    IDLE("idle", "آماده"),
    SLOW_BREATHE("slow_breathe", "تنفس نرم"),
    BOTH_IMPACT("both_impact", "جفت کوبنده"),
    PING_PONG("ping_pong", "چپ و راست"),
    DOUBLE_PAIR("double_pair", "دوتایی چپ/راست"),
    BOTH_AND_SPLIT("both_and_split", "جفت + تفکیک"),
    CALL_RESPONSE("call_response", "ضرب و پاسخ"),
    BUILD_ACCEL("build_accel", "موج اوج‌گیری"),
    STUTTER_DROP("stutter_drop", "رگبار دراپ"),
    BAR_FILL("bar_fill", "فینیش میزان"),
    STEREO_DIRECT("stereo_direct", "تفکیک استریو")
}

data class MusicSettings(
    val sensitivity: Int = 60,
    val energyBias: Int = 65,
    val rhythmMode: RhythmEngineMode = RhythmEngineMode.SMART_AUTO,
    val stereoMode: Boolean = false,
    val separation: Int = 60,
    val swapChannels: Boolean = false,
    val shuffle: Boolean = false,
    val repeatOne: Boolean = false,
    val backgroundVideoEnabled: Boolean = true
) {
    val effectiveMode: RhythmEngineMode
        get() = if (stereoMode && rhythmMode != RhythmEngineMode.STEREO_LR) {
            RhythmEngineMode.STEREO_LR
        } else {
            rhythmMode
        }
}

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
            id = -35,
            name = "اختصاصی Mahz",
            category = "اختصاصی Mahz",
            subtitle = "سمفونی ۴ پرده‌ای · استارت، موج شتاب، رگبار تاج Mahz و خاتمه",
            isPreset = true,
            isFeatured = true,
            steps = listOf(
                // پرده اول: بیدارباش اختصاصی
                EffectStep(ch0 = true, ch1 = false, durationMs = 75),
                EffectStep(ch0 = true, ch1 = true, durationMs = 55),
                EffectStep(ch0 = false, ch1 = true, durationMs = 75),
                EffectStep(ch0 = false, ch1 = false, durationMs = 65),
                EffectStep(ch0 = true, ch1 = true, durationMs = 140),
                EffectStep(ch0 = false, ch1 = false, durationMs = 95),
                // پرده دوم: موج شتاب‌گیر رفت‌وبرگشتی
                EffectStep(ch0 = true, ch1 = false, durationMs = 140),
                EffectStep(ch0 = false, ch1 = true, durationMs = 140),
                EffectStep(ch0 = true, ch1 = false, durationMs = 95),
                EffectStep(ch0 = false, ch1 = true, durationMs = 95),
                EffectStep(ch0 = true, ch1 = false, durationMs = 60),
                EffectStep(ch0 = false, ch1 = true, durationMs = 60),
                EffectStep(ch0 = true, ch1 = false, durationMs = 45),
                EffectStep(ch0 = false, ch1 = true, durationMs = 45),
                // پرده سوم: ضربه تاج Mahz
                EffectStep(ch0 = false, ch1 = false, durationMs = 55),
                EffectStep(ch0 = true, ch1 = true, durationMs = 55),
                EffectStep(ch0 = false, ch1 = false, durationMs = 45),
                EffectStep(ch0 = true, ch1 = true, durationMs = 55),
                EffectStep(ch0 = false, ch1 = false, durationMs = 45),
                EffectStep(ch0 = true, ch1 = true, durationMs = 280),
                // پرده چهارم: خاتمه نرم نمایشی
                EffectStep(ch0 = true, ch1 = false, durationMs = 170),
                EffectStep(ch0 = false, ch1 = true, durationMs = 170),
                EffectStep(ch0 = false, ch1 = false, durationMs = 240)
            )
        ),
        LightEffect(
            id = -36,
            name = "سلطان جاده",
            category = "ویژه جاده",
            subtitle = "حضور مقتدر، سلام دوگانه و نوربالای باوقار بزرگراه",
            isPreset = true,
            isFeatured = true,
            steps = listOf(
                EffectStep(ch0 = true, ch1 = true, durationMs = 220),
                EffectStep(ch0 = false, ch1 = false, durationMs = 90),
                EffectStep(ch0 = true, ch1 = true, durationMs = 220),
                EffectStep(ch0 = false, ch1 = false, durationMs = 130),
                EffectStep(ch0 = true, ch1 = false, durationMs = 260),
                EffectStep(ch0 = true, ch1 = true, durationMs = 95),
                EffectStep(ch0 = false, ch1 = true, durationMs = 260),
                EffectStep(ch0 = true, ch1 = true, durationMs = 95),
                EffectStep(ch0 = true, ch1 = false, durationMs = 90),
                EffectStep(ch0 = false, ch1 = false, durationMs = 55),
                EffectStep(ch0 = false, ch1 = true, durationMs = 90),
                EffectStep(ch0 = false, ch1 = false, durationMs = 55),
                EffectStep(ch0 = true, ch1 = true, durationMs = 400),
                EffectStep(ch0 = false, ch1 = false, durationMs = 190)
            )
        ),
        LightEffect(
            id = -37,
            name = "شکارچی شب",
            category = "ویژه جاده",
            subtitle = "ردیابی رادار در تاریکی و رگبار غافلگیرکننده روی هدف",
            isPreset = true,
            isFeatured = true,
            steps = listOf(
                EffectStep(ch0 = true, ch1 = false, durationMs = 65),
                EffectStep(ch0 = false, ch1 = false, durationMs = 270),
                EffectStep(ch0 = false, ch1 = true, durationMs = 65),
                EffectStep(ch0 = false, ch1 = false, durationMs = 270),
                EffectStep(ch0 = true, ch1 = false, durationMs = 85),
                EffectStep(ch0 = false, ch1 = true, durationMs = 85),
                EffectStep(ch0 = true, ch1 = false, durationMs = 60),
                EffectStep(ch0 = false, ch1 = true, durationMs = 60),
                EffectStep(ch0 = false, ch1 = false, durationMs = 70),
                EffectStep(ch0 = true, ch1 = true, durationMs = 50),
                EffectStep(ch0 = false, ch1 = false, durationMs = 45),
                EffectStep(ch0 = true, ch1 = true, durationMs = 50),
                EffectStep(ch0 = false, ch1 = false, durationMs = 45),
                EffectStep(ch0 = true, ch1 = true, durationMs = 230),
                EffectStep(ch0 = false, ch1 = false, durationMs = 415)
            )
        ),
        LightEffect(
            id = -38,
            name = "گرگ درنده",
            category = "ویژه جاده",
            subtitle = "درخشش چشم در کمین، چنگال سریع چپ‌وراست و حمله دوبل",
            isPreset = true,
            isFeatured = true,
            steps = listOf(
                EffectStep(ch0 = true, ch1 = true, durationMs = 55),
                EffectStep(ch0 = false, ch1 = false, durationMs = 230),
                EffectStep(ch0 = true, ch1 = false, durationMs = 45),
                EffectStep(ch0 = false, ch1 = true, durationMs = 45),
                EffectStep(ch0 = true, ch1 = false, durationMs = 45),
                EffectStep(ch0 = false, ch1 = true, durationMs = 45),
                EffectStep(ch0 = true, ch1 = false, durationMs = 45),
                EffectStep(ch0 = false, ch1 = true, durationMs = 45),
                EffectStep(ch0 = true, ch1 = true, durationMs = 165),
                EffectStep(ch0 = false, ch1 = false, durationMs = 55),
                EffectStep(ch0 = true, ch1 = true, durationMs = 95),
                EffectStep(ch0 = false, ch1 = false, durationMs = 55),
                EffectStep(ch0 = true, ch1 = false, durationMs = 60),
                EffectStep(ch0 = false, ch1 = true, durationMs = 60),
                EffectStep(ch0 = true, ch1 = true, durationMs = 150),
                EffectStep(ch0 = false, ch1 = false, durationMs = 355)
            )
        ),
        LightEffect(
            id = -39,
            name = "جاده چالوس",
            category = "ویژه جاده",
            subtitle = "پیچ‌های کوهستانی رفت‌وبرگشتی، فلش سبقت و عبور از تونل",
            isPreset = true,
            isFeatured = true,
            steps = listOf(
                EffectStep(ch0 = true, ch1 = false, durationMs = 300),
                EffectStep(ch0 = true, ch1 = true, durationMs = 85),
                EffectStep(ch0 = false, ch1 = true, durationMs = 300),
                EffectStep(ch0 = true, ch1 = true, durationMs = 85),
                EffectStep(ch0 = true, ch1 = false, durationMs = 160),
                EffectStep(ch0 = false, ch1 = true, durationMs = 160),
                EffectStep(ch0 = true, ch1 = false, durationMs = 160),
                EffectStep(ch0 = false, ch1 = true, durationMs = 160),
                EffectStep(ch0 = false, ch1 = false, durationMs = 65),
                EffectStep(ch0 = true, ch1 = true, durationMs = 85),
                EffectStep(ch0 = false, ch1 = false, durationMs = 60),
                EffectStep(ch0 = true, ch1 = true, durationMs = 150),
                EffectStep(ch0 = false, ch1 = false, durationMs = 250)
            )
        ),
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
        ),
        LightEffect(
            id = -40,
            name = "پینگ‌پنگ هایپر",
            category = "مسابقه‌ای",
            subtitle = "رفت‌وبرگشت کشسان با شتاب تند و بازگشت پرانرژی",
            isPreset = true,
            steps = listOf(
                EffectStep(true, false, 170),
                EffectStep(false, true, 130),
                EffectStep(true, false, 95),
                EffectStep(false, true, 70),
                EffectStep(true, false, 50),
                EffectStep(false, true, 35),
                EffectStep(true, false, 35),
                EffectStep(false, true, 35),
                EffectStep(false, false, 55),
                EffectStep(true, true, 65),
                EffectStep(false, false, 55),
                EffectStep(true, false, 35),
                EffectStep(false, true, 50),
                EffectStep(true, false, 70),
                EffectStep(false, true, 95),
                EffectStep(true, false, 130),
                EffectStep(false, true, 170)
            )
        ),
        LightEffect(
            id = -41,
            name = "دنباله شهاب‌سنگ",
            category = "نمایشی",
            subtitle = "درخشش سر شهاب با رد خاموش‌شونده در دو جهت",
            isPreset = true,
            steps = listOf(
                EffectStep(true, false, 190),
                EffectStep(false, false, 28),
                EffectStep(true, false, 75),
                EffectStep(false, false, 35),
                EffectStep(true, false, 35),
                EffectStep(false, false, 45),
                EffectStep(true, false, 25),
                EffectStep(false, false, 200),
                EffectStep(false, true, 190),
                EffectStep(false, false, 28),
                EffectStep(false, true, 75),
                EffectStep(false, false, 35),
                EffectStep(false, true, 35),
                EffectStep(false, false, 45),
                EffectStep(false, true, 25),
                EffectStep(false, false, 200)
            )
        ),
        LightEffect(
            id = -42,
            name = "جرقه کهکشانی",
            category = "رگباری",
            subtitle = "باران نامنظم چشمک‌های ریز و درخشان روی هر دو کانال",
            isPreset = true,
            steps = listOf(
                EffectStep(true, false, 30),
                EffectStep(false, false, 45),
                EffectStep(false, true, 25),
                EffectStep(false, false, 30),
                EffectStep(true, true, 30),
                EffectStep(false, false, 80),
                EffectStep(false, true, 35),
                EffectStep(false, false, 25),
                EffectStep(true, false, 25),
                EffectStep(false, false, 55),
                EffectStep(false, true, 30),
                EffectStep(true, false, 30),
                EffectStep(false, false, 95),
                EffectStep(true, true, 25),
                EffectStep(false, false, 35),
                EffectStep(true, false, 40),
                EffectStep(false, false, 60),
                EffectStep(false, true, 25),
                EffectStep(false, false, 110)
            )
        ),
        LightEffect(
            id = -43,
            name = "تنفس نئونی",
            category = "نمایشی",
            subtitle = "افزایش و کاهش نرم شدت نور با پالس‌های پیوسته",
            isPreset = true,
            steps = listOf(
                EffectStep(true, true, 25),
                EffectStep(false, false, 85),
                EffectStep(true, true, 40),
                EffectStep(false, false, 60),
                EffectStep(true, true, 65),
                EffectStep(false, false, 40),
                EffectStep(true, true, 90),
                EffectStep(false, false, 25),
                EffectStep(true, true, 240),
                EffectStep(false, false, 25),
                EffectStep(true, true, 90),
                EffectStep(false, false, 40),
                EffectStep(true, true, 65),
                EffectStep(false, false, 60),
                EffectStep(true, true, 40),
                EffectStep(false, false, 85),
                EffectStep(true, true, 25),
                EffectStep(false, false, 180)
            )
        ),
        LightEffect(
            id = -44,
            name = "موج دوقلو",
            category = "نمایشی",
            subtitle = "جابه‌جایی نرم و سیال انرژی نور از چپ به راست",
            isPreset = true,
            steps = listOf(
                EffectStep(true, false, 110),
                EffectStep(true, true, 30),
                EffectStep(true, false, 70),
                EffectStep(true, true, 50),
                EffectStep(true, false, 45),
                EffectStep(true, true, 80),
                EffectStep(false, true, 45),
                EffectStep(true, true, 50),
                EffectStep(false, true, 70),
                EffectStep(true, true, 30),
                EffectStep(false, true, 110),
                EffectStep(true, true, 30),
                EffectStep(false, true, 70),
                EffectStep(true, true, 50),
                EffectStep(false, true, 45),
                EffectStep(true, true, 80),
                EffectStep(true, false, 45),
                EffectStep(true, true, 50),
                EffectStep(true, false, 70),
                EffectStep(true, true, 30)
            )
        ),
        LightEffect(
            id = -45,
            name = "رگبار سایبری",
            category = "رگباری",
            subtitle = "پرش‌های دیجیتال گلیچ با قفل‌های ناگهانی",
            isPreset = true,
            steps = listOf(
                EffectStep(true, false, 30),
                EffectStep(false, false, 25),
                EffectStep(true, true, 30),
                EffectStep(false, false, 25),
                EffectStep(false, true, 30),
                EffectStep(false, false, 90),
                EffectStep(true, false, 35),
                EffectStep(false, true, 35),
                EffectStep(true, false, 35),
                EffectStep(false, false, 120),
                EffectStep(true, true, 180),
                EffectStep(false, false, 30),
                EffectStep(true, true, 30),
                EffectStep(false, false, 30),
                EffectStep(false, true, 35),
                EffectStep(true, false, 35),
                EffectStep(false, false, 140)
            )
        ),
        LightEffect(
            id = -46,
            name = "دریفت توکیو",
            category = "مسابقه‌ای",
            subtitle = "سرخوردن پرسرعت در پیچ و خروج با دابل‌فلش",
            isPreset = true,
            steps = listOf(
                EffectStep(true, false, 220),
                EffectStep(false, false, 35),
                EffectStep(true, false, 45),
                EffectStep(false, true, 45),
                EffectStep(true, false, 45),
                EffectStep(false, true, 220),
                EffectStep(false, false, 35),
                EffectStep(false, true, 45),
                EffectStep(true, false, 45),
                EffectStep(false, true, 45),
                EffectStep(true, true, 130),
                EffectStep(false, false, 45),
                EffectStep(true, true, 210),
                EffectStep(false, false, 120)
            )
        ),
        LightEffect(
            id = -47,
            name = "کلاب برقی",
            category = "نمایشی",
            subtitle = "ریتم پرانرژی کلاب با اوج‌گیری شانزدهم و دراپ کوبنده",
            isPreset = true,
            steps = listOf(
                EffectStep(true, true, 110),
                EffectStep(false, false, 125),
                EffectStep(true, false, 80),
                EffectStep(false, true, 80),
                EffectStep(true, true, 110),
                EffectStep(false, false, 125),
                EffectStep(false, true, 45),
                EffectStep(true, false, 45),
                EffectStep(false, true, 45),
                EffectStep(true, false, 45),
                EffectStep(true, true, 45),
                EffectStep(false, false, 35),
                EffectStep(true, true, 45),
                EffectStep(false, false, 35),
                EffectStep(true, true, 280),
                EffectStep(false, false, 160)
            )
        ),
        LightEffect(
            id = -48,
            name = "شراره آتشفشان",
            category = "رگباری",
            subtitle = "جوشش آرام جرقه‌ها تا فوران پرقدرت و سرد شدن",
            isPreset = true,
            steps = listOf(
                EffectStep(true, false, 35),
                EffectStep(false, false, 160),
                EffectStep(false, true, 40),
                EffectStep(false, false, 115),
                EffectStep(true, false, 45),
                EffectStep(false, false, 80),
                EffectStep(false, true, 45),
                EffectStep(false, false, 55),
                EffectStep(true, false, 40),
                EffectStep(false, true, 40),
                EffectStep(true, false, 35),
                EffectStep(false, true, 35),
                EffectStep(true, true, 260),
                EffectStep(false, false, 45),
                EffectStep(true, false, 35),
                EffectStep(false, false, 70),
                EffectStep(false, true, 30),
                EffectStep(false, false, 190)
            )
        ),
        LightEffect(
            id = -49,
            name = "موج شوک",
            category = "مسابقه‌ای",
            subtitle = "انفجار مرکزی کوتاه همراه با امواج پژواک دورشونده",
            isPreset = true,
            steps = listOf(
                EffectStep(true, true, 160),
                EffectStep(false, false, 140),
                EffectStep(true, false, 100),
                EffectStep(false, true, 100),
                EffectStep(false, false, 75),
                EffectStep(true, false, 65),
                EffectStep(false, true, 65),
                EffectStep(false, false, 60),
                EffectStep(true, false, 40),
                EffectStep(false, true, 40),
                EffectStep(false, false, 55),
                EffectStep(true, true, 30),
                EffectStep(false, false, 290)
            )
        ),
        LightEffect(
            id = -50,
            name = "رقص آکروبات",
            category = "نمایشی",
            subtitle = "الگوی دوبل‌بازیگوش با چرخش معکوس و پرش وسط",
            isPreset = true,
            steps = listOf(
                EffectStep(true, false, 85),
                EffectStep(false, false, 45),
                EffectStep(true, false, 85),
                EffectStep(false, true, 130),
                EffectStep(false, false, 45),
                EffectStep(false, true, 85),
                EffectStep(true, false, 130),
                EffectStep(false, true, 55),
                EffectStep(true, false, 55),
                EffectStep(false, true, 55),
                EffectStep(true, false, 55),
                EffectStep(true, true, 150),
                EffectStep(false, false, 150)
            )
        ),
        LightEffect(
            id = -51,
            name = "نیترو بوست",
            category = "مسابقه‌ای",
            subtitle = "تیک‌تیک شارژ توربو، احتراق ممتد و پس‌زدن اگزوز",
            isPreset = true,
            steps = listOf(
                EffectStep(true, true, 30),
                EffectStep(false, false, 110),
                EffectStep(true, true, 30),
                EffectStep(false, false, 80),
                EffectStep(true, true, 30),
                EffectStep(false, false, 55),
                EffectStep(true, true, 35),
                EffectStep(false, false, 35),
                EffectStep(true, true, 480),
                EffectStep(false, false, 45),
                EffectStep(true, false, 60),
                EffectStep(false, false, 45),
                EffectStep(false, true, 60),
                EffectStep(false, false, 170)
            )
        ),
        LightEffect(
            id = -52,
            name = "طوفان نئون",
            category = "رگباری",
            subtitle = "ترکیب پرهیجان استروب فوق‌سریع با رگبارهای چپ و راست",
            isPreset = true,
            steps = listOf(
                EffectStep(true, false, 35),
                EffectStep(false, true, 35),
                EffectStep(true, false, 35),
                EffectStep(false, true, 35),
                EffectStep(true, false, 35),
                EffectStep(false, true, 35),
                EffectStep(false, false, 60),
                EffectStep(false, true, 45),
                EffectStep(false, false, 30),
                EffectStep(false, true, 45),
                EffectStep(false, false, 30),
                EffectStep(false, true, 45),
                EffectStep(false, false, 70),
                EffectStep(true, false, 45),
                EffectStep(false, false, 30),
                EffectStep(true, false, 45),
                EffectStep(false, false, 30),
                EffectStep(true, false, 45),
                EffectStep(false, false, 70),
                EffectStep(true, true, 160),
                EffectStep(false, false, 110)
            )
        ),
        LightEffect(
            id = -53,
            name = "تپش رادیویی",
            category = "هشدار",
            subtitle = "پالس‌های کوتاه‌وبلند سونار با سیگنال قفل ماهواره‌ای",
            isPreset = true,
            steps = listOf(
                EffectStep(true, false, 45),
                EffectStep(false, false, 45),
                EffectStep(true, false, 190),
                EffectStep(false, false, 170),
                EffectStep(false, true, 190),
                EffectStep(false, false, 45),
                EffectStep(false, true, 45),
                EffectStep(false, false, 170),
                EffectStep(true, true, 40),
                EffectStep(false, false, 40),
                EffectStep(true, true, 40),
                EffectStep(false, false, 440)
            )
        ),
        LightEffect(
            id = -54,
            name = "گردباد لیزری",
            category = "نمایشی",
            subtitle = "چرخش پیوسته مارپیچی از آرام تا فوق‌سریع و فلش مرکزی",
            isPreset = true,
            steps = listOf(
                EffectStep(true, false, 200),
                EffectStep(false, true, 175),
                EffectStep(true, false, 150),
                EffectStep(false, true, 125),
                EffectStep(true, false, 100),
                EffectStep(false, true, 80),
                EffectStep(true, false, 60),
                EffectStep(false, true, 45),
                EffectStep(true, false, 30),
                EffectStep(false, true, 30),
                EffectStep(true, false, 30),
                EffectStep(false, true, 30),
                EffectStep(true, true, 220),
                EffectStep(false, false, 210)
            )
        ),
        LightEffect(
            id = -55,
            name = "سقوط آزاد",
            category = "نمایشی",
            subtitle = "مکث معلق نور، اسلوموشن ریزش و فرود انفجاری جفت",
            isPreset = true,
            steps = listOf(
                EffectStep(true, true, 360),
                EffectStep(false, false, 140),
                EffectStep(true, false, 55),
                EffectStep(false, true, 80),
                EffectStep(true, false, 110),
                EffectStep(false, true, 150),
                EffectStep(false, false, 210),
                EffectStep(true, true, 140),
                EffectStep(false, false, 40),
                EffectStep(true, true, 220),
                EffectStep(false, false, 180)
            )
        ),
        LightEffect(
            id = -56,
            name = "آژیر ماتریکس",
            category = "پلیسی",
            subtitle = "رگبار میکرو‌فلاش دیجیتال با قفل متناوب دوکاناله",
            isPreset = true,
            steps = listOf(
                EffectStep(true, false, 30),
                EffectStep(false, false, 30),
                EffectStep(true, false, 30),
                EffectStep(false, false, 30),
                EffectStep(false, true, 30),
                EffectStep(false, false, 30),
                EffectStep(false, true, 30),
                EffectStep(false, false, 30),
                EffectStep(true, false, 110),
                EffectStep(true, true, 90),
                EffectStep(false, false, 45),
                EffectStep(false, true, 30),
                EffectStep(false, false, 30),
                EffectStep(false, true, 30),
                EffectStep(false, false, 30),
                EffectStep(true, false, 30),
                EffectStep(false, false, 30),
                EffectStep(true, false, 30),
                EffectStep(false, false, 30),
                EffectStep(false, true, 110),
                EffectStep(true, true, 90),
                EffectStep(false, false, 45)
            )
        ),
        LightEffect(
            id = -57,
            name = "تابلو پارتی",
            category = "نمایشی",
            subtitle = "ریتم فانک و تابلوهای نئون کلاب با تپ‌های شاد",
            isPreset = true,
            steps = listOf(
                EffectStep(true, false, 160),
                EffectStep(false, false, 40),
                EffectStep(true, true, 75),
                EffectStep(false, false, 40),
                EffectStep(false, true, 160),
                EffectStep(false, false, 40),
                EffectStep(false, true, 75),
                EffectStep(true, false, 75),
                EffectStep(true, true, 160),
                EffectStep(false, false, 45),
                EffectStep(true, false, 75),
                EffectStep(false, true, 75),
                EffectStep(false, false, 110)
            )
        ),
        LightEffect(
            id = -58,
            name = "رخش خورشید",
            category = "نمایشی",
            subtitle = "طلوع پلکانی در چپ، اوج تابناک جفت و غروب نرم در راست",
            isPreset = true,
            steps = listOf(
                EffectStep(true, false, 25),
                EffectStep(false, false, 80),
                EffectStep(true, false, 45),
                EffectStep(false, false, 55),
                EffectStep(true, false, 75),
                EffectStep(false, false, 35),
                EffectStep(true, false, 110),
                EffectStep(true, true, 250),
                EffectStep(false, true, 110),
                EffectStep(false, false, 35),
                EffectStep(false, true, 75),
                EffectStep(false, false, 55),
                EffectStep(false, true, 45),
                EffectStep(false, false, 80),
                EffectStep(false, true, 25),
                EffectStep(false, false, 210)
            )
        ),
        LightEffect(
            id = -59,
            name = "نبض کهکشانی",
            category = "رگباری",
            subtitle = "کوبش عمیق فضایی با انعکاس ستاره‌ای سه‌نقطه",
            isPreset = true,
            steps = listOf(
                EffectStep(true, true, 130),
                EffectStep(false, false, 70),
                EffectStep(true, false, 35),
                EffectStep(false, false, 35),
                EffectStep(false, true, 35),
                EffectStep(false, false, 35),
                EffectStep(true, false, 35),
                EffectStep(false, false, 180),
                EffectStep(true, true, 130),
                EffectStep(false, false, 70),
                EffectStep(false, true, 35),
                EffectStep(false, false, 35),
                EffectStep(true, false, 35),
                EffectStep(false, false, 35),
                EffectStep(false, true, 35),
                EffectStep(false, false, 280)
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
