package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Hearing
import androidx.compose.material.icons.filled.LocalPolice
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.SettingsInputComponent
import androidx.compose.material.icons.filled.SpatialAudioOff
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.audio.SoundEngineTelemetry
import com.example.model.SoundEngineSettings
import com.example.model.SoundProfile
import com.example.model.TorchSyncMode
import com.example.ui.LampVisualState
import com.example.ui.theme.LedAmber
import com.example.ui.theme.LedCyan
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.StatusOnline
import kotlinx.coroutines.flow.StateFlow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun SoundKitTab(
    ch0Name: String,
    ch1Name: String,
    soundSettings: SoundEngineSettings,
    telemetryFlow: StateFlow<SoundEngineTelemetry>,
    lampStateFlow: StateFlow<LampVisualState>,
    hasFlashHardware: Boolean,
    isTorchOn: Boolean,
    isMusicPlaying: Boolean,
    activeEffectName: String?,
    onUpdateSoundSettings: ((SoundEngineSettings) -> SoundEngineSettings) -> Unit,
    onSelectProfileAndPreview: (SoundProfile) -> Unit,
    onMomentaryFlashPress: (ch0: Boolean, ch1: Boolean) -> Unit,
    onMomentaryFlashRelease: () -> Unit,
    onStrobeHoldStart: () -> Unit,
    onStrobeHoldStop: () -> Unit,
    onQuickPresetTrigger: (String) -> Unit,
    onTestBurst: () -> Unit
) {
    val telemetry by telemetryFlow.collectAsStateWithLifecycle()
    val lamps by lampStateFlow.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Live Sound Engine Hero + Oscilloscope
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color(0xFF0A0F18),
                border = BorderStroke(
                    1.dp,
                    if (soundSettings.enabled) LedCyan.copy(alpha = 0.55f)
                    else MaterialTheme.colorScheme.outline
                ),
                tonalElevation = 4.dp
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (soundSettings.enabled) LedCyan.copy(alpha = 0.16f)
                                        else Color(0xFF1A2232)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (soundSettings.enabled) Icons.Default.VolumeUp else Icons.Default.VolumeOff,
                                    contentDescription = null,
                                    tint = if (soundSettings.enabled) LedCyan else Color(0xFF64748B)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "انجین صدای چراغ",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = when {
                                        !soundSettings.enabled -> "خاموش · فقط افکت نوری"
                                        soundSettings.muteDuringMusic && isMusicPlaying -> "بی‌صدا در حین پخش موزیک"
                                        else -> "${soundSettings.profile.titleFa} · ${telemetry.lastTriggerLabel}"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (soundSettings.enabled) LedAmber else Color(0xFF94A3B8),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Switch(
                            checked = soundSettings.enabled,
                            onCheckedChange = { checked ->
                                onUpdateSoundSettings { it.copy(enabled = checked) }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color(0xFF04131E),
                                checkedTrackColor = LedCyan
                            ),
                            modifier = Modifier.testTag("sound_engine_master_switch")
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Oscilloscope & Stereo Peak Display
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(74.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF05080E))
                            .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(14.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        SoundOscilloscopeCanvas(
                            waveform = telemetry.waveformSamples,
                            leftLevel = telemetry.leftLevel,
                            rightLevel = telemetry.rightLevel,
                            lamp0On = lamps.lamp0On,
                            lamp1On = lamps.lamp1On,
                            enabled = soundSettings.enabled,
                            modifier = Modifier.fillMaxSize()
                        )

                        Text(
                            text = if (telemetry.isActiveAudio) "LIVE PCM" else "STANDBY",
                            fontFamily = SpaceGroteskFontFamily,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (telemetry.isActiveAudio) StatusOnline else Color(0xFF475569),
                            modifier = Modifier.align(Alignment.TopEnd)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onTestBurst,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("test_sound_flash_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = LedCyan,
                                contentColor = Color(0xFF04131E)
                            )
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("تست صدا و چراغ", fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = { onQuickPresetTrigger("چشمک متناوب") },
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("quick_blinker_kit_button"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(
                                1.dp,
                                if (activeEffectName == "چشمک متناوب") LedAmber else Color(0xFF334155)
                            ),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (activeEffectName == "چشمک متناوب") LedAmber.copy(alpha = 0.16f) else Color.Transparent,
                                contentColor = if (activeEffectName == "چشمک متناوب") LedAmber else Color.White
                            )
                        ) {
                            Icon(Icons.Default.Warning, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (activeEffectName == "چشمک متناوب") "توقف رله" else "فلاشر رله‌ای")
                        }
                    }
                }
            }
        }

        // 2. Interactive Live Flashing Kit Pads
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.FlashOn,
                                contentDescription = null,
                                tint = LedAmber,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("پد زنده کیت چراغ و صدا", style = MaterialTheme.typography.titleMedium)
                        }
                        Text(
                            text = "لمس یا نگه دارید",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Spatial LTR pad order matches Left lamp (ch0) -> Both -> Right lamp (ch1)
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MomentaryFlashPad(
                                label = ch0Name,
                                subLabel = "CH 1",
                                active = lamps.lamp0On && !lamps.lamp1On,
                                accent = LedCyan,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("pad_flash_ch0"),
                                onPressStart = { onMomentaryFlashPress(true, false) },
                                onPressEnd = onMomentaryFlashRelease
                            )
                            MomentaryFlashPad(
                                label = "فلش جفت",
                                subLabel = "ALL",
                                active = lamps.lamp0On && lamps.lamp1On,
                                accent = StatusOnline,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("pad_flash_both"),
                                onPressStart = { onMomentaryFlashPress(true, true) },
                                onPressEnd = onMomentaryFlashRelease
                            )
                            MomentaryFlashPad(
                                label = ch1Name,
                                subLabel = "CH 2",
                                active = lamps.lamp1On && !lamps.lamp0On,
                                accent = LedAmber,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("pad_flash_ch1"),
                                onPressStart = { onMomentaryFlashPress(false, true) },
                                onPressEnd = onMomentaryFlashRelease
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HoldStrobePad(
                            strobeHz = soundSettings.strobeHz,
                            modifier = Modifier
                                .weight(1.3f)
                                .testTag("hold_strobe_pad"),
                            onHoldStart = onStrobeHoldStart,
                            onHoldStop = onStrobeHoldStop
                        )

                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(68.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onQuickPresetTrigger("پلیس") }
                                .testTag("quick_police_kit_button"),
                            shape = RoundedCornerShape(14.dp),
                            color = if (activeEffectName == "پلیس") LedCyan.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(
                                1.2.dp,
                                if (activeEffectName == "پلیس") LedCyan else MaterialTheme.colorScheme.outline
                            )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LocalPolice,
                                    contentDescription = null,
                                    tint = if (activeEffectName == "پلیس") LedCyan else LedAmber,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = if (activeEffectName == "پلیس") "توقف پلیسی" else "آژیر پلیسی",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("سرعت رگبار استروب", style = MaterialTheme.typography.labelLarge)
                        Text(
                            text = "${soundSettings.strobeHz} Hz",
                            fontFamily = SpaceGroteskFontFamily,
                            style = MaterialTheme.typography.labelLarge,
                            color = LedAmber
                        )
                    }
                    Slider(
                        value = soundSettings.strobeHz.toFloat(),
                        onValueChange = { hz ->
                            onUpdateSoundSettings { it.copy(strobeHz = hz.roundToInt().coerceIn(2, 14)) }
                        },
                        valueRange = 2f..14f,
                        steps = 11,
                        colors = SliderDefaults.colors(thumbColor = LedAmber, activeTrackColor = LedAmber),
                        modifier = Modifier.testTag("strobe_hz_slider")
                    )
                }
            }
        }

        // 3. Sound Profile Kit Selector (6 Profiles)
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.GraphicEq,
                            contentDescription = null,
                            tint = LedCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("انتخاب کیت صدای چراغ", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(modifier = Modifier.height(10.dp))

                    val profiles = SoundProfile.entries
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        profiles.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                pair.forEach { profile ->
                                    val selected = soundSettings.profile == profile
                                    SoundProfileCard(
                                        profile = profile,
                                        selected = selected,
                                        onClick = { onSelectProfileAndPreview(profile) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("sound_profile_${profile.id}")
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Physical Flashlight (Torch) & Screen Flash Output
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.FlashlightOn,
                                contentDescription = null,
                                tint = if (isTorchOn) LedAmber else LedCyan,
                                modifier = Modifier.size(19.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("چراغ‌قوه گوشی و نور صفحه", style = MaterialTheme.typography.titleMedium)
                        }
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = if (hasFlashHardware) StatusOnline.copy(alpha = 0.14f) else LedAmber.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = if (hasFlashHardware) {
                                    if (isTorchOn) "فلاش روشن" else "فلاش آماده"
                                } else {
                                    "بدون فلاش پشت"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (hasFlashHardware) StatusOnline else LedAmber,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "همگام‌سازی فلاش واقعی دوربین پشت گوشی با ریتم چراغ زدن کیت:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(TorchSyncMode.entries, key = { it.id }) { mode ->
                            val selected = soundSettings.torchSyncMode == mode
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    onUpdateSoundSettings { it.copy(torchSyncMode = mode) }
                                },
                                label = { Text(mode.labelFa) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = LedAmber.copy(alpha = 0.2f),
                                    selectedLabelColor = LedAmber
                                ),
                                modifier = Modifier.testTag("torch_mode_${mode.id}")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    SettingToggleRow(
                        title = "نورپردازی حاشیه صفحه نمایش",
                        subtitle = "درخشش نئونی لبه‌های صفحه با هر بار روشن شدن چراغ",
                        checked = soundSettings.screenFlashEnabled,
                        onCheckedChange = { c ->
                            onUpdateSoundSettings { it.copy(screenFlashEnabled = c) }
                        }
                    )
                }
            }
        }

        // 5. Sound Engine DSP Tuning
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = null,
                            tint = LedCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("تنظیمات دقیق انجین صدا", style = MaterialTheme.typography.titleMedium)
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("بلندی صدا", style = MaterialTheme.typography.labelLarge)
                        Text(
                            text = "${(soundSettings.volume * 100).roundToInt()}%",
                            fontFamily = SpaceGroteskFontFamily,
                            color = LedCyan
                        )
                    }
                    Slider(
                        value = soundSettings.volume,
                        onValueChange = { v -> onUpdateSoundSettings { it.copy(volume = v) } },
                        valueRange = 0f..1f,
                        colors = SliderDefaults.colors(thumbColor = LedCyan, activeTrackColor = LedCyan),
                        modifier = Modifier.testTag("sound_volume_slider")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("زیر و بمی صدا (Pitch)", style = MaterialTheme.typography.labelLarge)
                        val roundedPitch = (soundSettings.pitchMultiplier * 100).roundToInt() / 100f
                        Text(
                            text = "${roundedPitch}x",
                            fontFamily = SpaceGroteskFontFamily,
                            color = LedAmber
                        )
                    }
                    Slider(
                        value = soundSettings.pitchMultiplier,
                        onValueChange = { p -> onUpdateSoundSettings { it.copy(pitchMultiplier = p) } },
                        valueRange = 0.6f..1.6f,
                        colors = SliderDefaults.colors(thumbColor = LedAmber, activeTrackColor = LedAmber),
                        modifier = Modifier.testTag("sound_pitch_slider")
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    SettingToggleRow(
                        title = "صدای استریو چپ و راست",
                        subtitle = "پخش صدای کانال ۱ در سمت چپ و کانال ۲ در سمت راست",
                        checked = soundSettings.stereoPanning,
                        onCheckedChange = { c -> onUpdateSoundSettings { it.copy(stereoPanning = c) } }
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    SettingToggleRow(
                        title = "صدای قطع رله هنگام خاموشی",
                        subtitle = "تولید صدای تیک دوم هنگام خاموش شدن چراغ",
                        checked = soundSettings.triggerOnOffEdge,
                        onCheckedChange = { c -> onUpdateSoundSettings { it.copy(triggerOnOffEdge = c) } }
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    SettingToggleRow(
                        title = "سکوت خودکار هنگام پخش موزیک",
                        subtitle = "در تب موزیک فقط صدای آهنگ پخش شود",
                        checked = soundSettings.muteDuringMusic,
                        onCheckedChange = { c -> onUpdateSoundSettings { it.copy(muteDuringMusic = c) } }
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(14.dp)) }
    }
}

@Composable
private fun SoundOscilloscopeCanvas(
    waveform: List<Float>,
    leftLevel: Float,
    rightLevel: Float,
    lamp0On: Boolean,
    lamp1On: Boolean,
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val midY = h / 2f

        // Subtle center oscilloscope zero line
        drawLine(
            color = Color(0xFF1E293B),
            start = Offset(0f, midY),
            end = Offset(w, midY),
            strokeWidth = 1.5f
        )

        val count = waveform.size.coerceAtLeast(1)
        val gap = 6f
        val barW = ((w - gap * (count - 1)) / count).coerceAtLeast(3f)

        waveform.forEachIndexed { i, raw ->
            val amp = if (enabled) abs(raw).coerceIn(0f, 1f) else 0f
            val activeGlow = when {
                lamp0On && lamp1On -> 0.25f
                lamp0On || lamp1On -> 0.16f
                else -> 0.06f
            }
            val barH = (h * (amp * 0.88f + activeGlow)).coerceAtLeast(4f)
            val x = i * (barW + gap)
            val y = midY - barH / 2f
            val color = when {
                !enabled -> Color(0xFF334155)
                i < count / 2 -> if (lamp0On || leftLevel > 0.08f) LedCyan else LedCyan.copy(alpha = 0.45f)
                else -> if (lamp1On || rightLevel > 0.08f) LedAmber else LedAmber.copy(alpha = 0.45f)
            }
            drawRoundRect(
                color = color,
                topLeft = Offset(x, y),
                size = Size(barW, barH),
                cornerRadius = CornerRadius(4f, 4f)
            )
        }
    }
}

@Composable
private fun SoundProfileCard(
    profile: SoundProfile,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val icon: ImageVector = when (profile) {
        SoundProfile.AUTO_RELAY -> Icons.Default.SettingsInputComponent
        SoundProfile.DRUM_KIT -> Icons.Default.MusicNote
        SoundProfile.XENON_STROBE -> Icons.Default.Bolt
        SoundProfile.POLICE_CHIRP -> Icons.Default.LocalPolice
        SoundProfile.CYBER_SYNTH -> Icons.Default.SpatialAudioOff
        SoundProfile.HEARTBEAT_SUB -> Icons.Default.Hearing
    }
    val accent = if (profile == SoundProfile.DRUM_KIT || profile == SoundProfile.XENON_STROBE || profile == SoundProfile.HEARTBEAT_SUB) {
        LedAmber
    } else {
        LedCyan
    }

    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) accent.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) accent else MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(if (selected) accent.copy(alpha = 0.22f) else Color(0xFF141B29)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = profile.titleFa,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (selected) accent else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = profile.subtitleFa,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun MomentaryFlashPad(
    label: String,
    subLabel: String,
    active: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
    onPressStart: () -> Unit,
    onPressEnd: () -> Unit
) {
    var pressed by remember { mutableStateOf(false) }
    val lit = active || pressed
    val bg by animateColorAsState(
        targetValue = if (lit) accent.copy(alpha = 0.24f) else MaterialTheme.colorScheme.surfaceVariant,
        animationSpec = tween(70),
        label = "padBg"
    )

    Surface(
        modifier = modifier
            .height(74.dp)
            .clip(RoundedCornerShape(14.dp))
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        pressed = true
                        onPressStart()
                        tryAwaitRelease()
                        pressed = false
                        onPressEnd()
                    }
                )
            },
        shape = RoundedCornerShape(14.dp),
        color = bg,
        border = BorderStroke(if (lit) 1.8.dp else 1.dp, if (lit) accent else MaterialTheme.colorScheme.outline)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = subLabel,
                    fontFamily = SpaceGroteskFontFamily,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (lit) accent else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (lit) Color.White else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun HoldStrobePad(
    strobeHz: Int,
    modifier: Modifier = Modifier,
    onHoldStart: () -> Unit,
    onHoldStop: () -> Unit
) {
    var holding by remember { mutableStateOf(false) }
    val bg by animateColorAsState(
        targetValue = if (holding) LedAmber.copy(alpha = 0.26f) else Color(0xFF1A2233),
        animationSpec = tween(70),
        label = "strobeBg"
    )

    Surface(
        modifier = modifier
            .height(68.dp)
            .clip(RoundedCornerShape(14.dp))
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        holding = true
                        onHoldStart()
                        tryAwaitRelease()
                        holding = false
                        onHoldStop()
                    }
                )
            },
        shape = RoundedCornerShape(14.dp),
        color = bg,
        border = BorderStroke(1.4.dp, if (holding) LedAmber else LedAmber.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Default.RadioButtonChecked,
                contentDescription = null,
                tint = LedAmber,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    text = if (holding) "در حال رگبار…" else "رگبار استروب",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (holding) LedAmber else Color.White
                )
                Text(
                    text = "نگه دارید · $strobeHz Hz",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}
