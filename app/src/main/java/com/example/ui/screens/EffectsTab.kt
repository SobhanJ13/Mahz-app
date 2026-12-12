package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.model.EffectStep
import com.example.model.LightEffect
import com.example.model.PresetEffects
import com.example.ui.LampVisualState
import com.example.ui.theme.LedAmber
import com.example.ui.theme.LedCyan
import com.example.ui.theme.StatusOffline
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.roundToInt

@Composable
fun EffectsTab(
    ch0Name: String,
    ch1Name: String,
    lampStateFlow: StateFlow<LampVisualState>,
    activeEffectName: String?,
    speedMultiplier: Float,
    customEffects: List<LightEffect>,
    onToggleEffect: (LightEffect) -> Unit,
    onEditEffect: (LightEffect) -> Unit,
    onDeleteCustomEffect: (LightEffect) -> Unit,
    onManualChannel: (Int) -> Unit,
    onToggleBoth: () -> Unit,
    onStopAll: () -> Unit,
    onSpeedChange: (Float) -> Unit
) {
    val presetCategories = remember {
        listOf("همه") + PresetEffects.builtIn.map { it.category }.distinct()
    }
    var selectedCategory by remember { mutableStateOf("همه") }
    val filteredPresets = remember(selectedCategory) {
        if (selectedCategory == "همه") PresetEffects.builtIn
        else PresetEffects.builtIn.filter { it.category == selectedCategory }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Quick Manual Control Pad (collects lampState locally so effect list doesn't recompose on every LED tick)
        item {
            val lamps by lampStateFlow.collectAsStateWithLifecycle()
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.FlashOn,
                            contentDescription = null,
                            tint = LedCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "کنترل دستی سریع",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QuickToggleButton(
                            label = ch1Name,
                            active = lamps.lamp1On,
                            accent = LedAmber,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("manual_ch1_button"),
                            onClick = { onManualChannel(1) }
                        )
                        QuickToggleButton(
                            label = ch0Name,
                            active = lamps.lamp0On,
                            accent = LedCyan,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("manual_ch0_button"),
                            onClick = { onManualChannel(0) }
                        )
                        QuickToggleButton(
                            label = "هر دو",
                            active = lamps.lamp0On && lamps.lamp1On,
                            accent = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .weight(0.85f)
                                .testTag("manual_both_button"),
                            onClick = onToggleBoth
                        )
                        OutlinedButton(
                            onClick = onStopAll,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("stop_all_button"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, StatusOffline.copy(alpha = 0.6f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusOffline),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Default.Stop, contentDescription = "توقف کامل", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        // Speed Multiplier Control
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Speed,
                                contentDescription = null,
                                tint = LedAmber,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("سرعت اجرای افکت", style = MaterialTheme.typography.titleMedium)
                        }
                        val rounded = (speedMultiplier * 100).roundToInt() / 100f
                        Text(
                            text = "${rounded}x",
                            style = MaterialTheme.typography.titleMedium,
                            color = LedAmber
                        )
                    }
                    Slider(
                        value = speedMultiplier,
                        onValueChange = onSpeedChange,
                        valueRange = 0.25f..3.0f,
                        colors = SliderDefaults.colors(
                            thumbColor = LedAmber,
                            activeTrackColor = LedAmber
                        ),
                        modifier = Modifier.testTag("speed_slider")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(0.5f to "۰.۵×", 1.0f to "۱×", 1.5f to "۱.۵×", 2.0f to "۲×").forEach { (spd, label) ->
                            val selected = kotlin.math.abs(speedMultiplier - spd) < 0.08f
                            FilterChip(
                                selected = selected,
                                onClick = { onSpeedChange(spd) },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = LedAmber.copy(alpha = 0.2f),
                                    selectedLabelColor = LedAmber
                                ),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // Custom Effects Section
        if (customEffects.isNotEmpty()) {
            item {
                Text(
                    text = "افکت‌های ساخته شده (${customEffects.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = LedCyan,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            items(customEffects, key = { "custom_${it.id}" }) { fx ->
                EffectCard(
                    effect = fx,
                    isActive = activeEffectName == fx.name,
                    onToggle = { onToggleEffect(fx) },
                    onEdit = { onEditEffect(fx) },
                    onDelete = { onDeleteCustomEffect(fx) }
                )
            }
        }

        // Built-in Presets Section
        item {
            Column(modifier = Modifier.padding(top = 4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = null,
                            tint = LedAmber,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "افکت‌های آماده (${filteredPresets.size})",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    if (selectedCategory != "همه") {
                        Text(
                            text = "کل: ${PresetEffects.builtIn.size}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    presetCategories.forEach { category ->
                        val isSelected = selectedCategory == category
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedCategory = category },
                            label = { Text(category) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = LedCyan.copy(alpha = 0.2f),
                                selectedLabelColor = LedCyan
                            ),
                            modifier = Modifier.testTag("category_chip_$category")
                        )
                    }
                }
            }
        }

        items(filteredPresets, key = { "preset_${it.id}" }) { fx ->
            EffectCard(
                effect = fx,
                isActive = activeEffectName == fx.name,
                onToggle = { onToggleEffect(fx) },
                onEdit = { onEditEffect(fx) },
                onDelete = null
            )
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun QuickToggleButton(
    label: String,
    active: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.minimumInteractiveComponentSize(),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.2.dp, if (active) accent else MaterialTheme.colorScheme.outline),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = if (active) accent.copy(alpha = 0.18f) else Color.Transparent,
            contentColor = if (active) accent else MaterialTheme.colorScheme.onSurface
        ),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun EffectCard(
    effect: LightEffect,
    isActive: Boolean,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: (() -> Unit)?
) {
    val borderColor = if (isActive) LedAmber else MaterialTheme.colorScheme.outline
    val bgColor = if (isActive) LedAmber.copy(alpha = 0.11f) else MaterialTheme.colorScheme.surface

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onToggle)
            .testTag("effect_card_${effect.name}"),
        shape = RoundedCornerShape(16.dp),
        color = bgColor,
        border = BorderStroke(if (isActive) 1.5.dp else 1.dp, borderColor)
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(if (isActive) LedAmber else MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isActive) Icons.Default.Stop else Icons.Default.PlayArrow,
                        contentDescription = if (isActive) "توقف" else "اجرا",
                        tint = if (isActive) Color(0xFF1F1200) else MaterialTheme.colorScheme.onSurface
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = effect.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${effect.category} · ${effect.steps.size} مرحله · ${effect.totalDurationMs}ms",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.testTag("edit_effect_${effect.name}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "ویرایش در سازنده",
                        tint = LedCyan,
                        modifier = Modifier.size(20.dp)
                    )
                }

                if (onDelete != null) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("delete_effect_${effect.name}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "حذف افکت",
                            tint = StatusOffline,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            MiniTimelineStrip(steps = effect.steps)
        }
    }
}

@Composable
fun MiniTimelineStrip(steps: List<EffectStep>, modifier: Modifier = Modifier) {
    val total = steps.sumOf { it.clampedDuration() }.coerceAtLeast(1)
    // Keep LTR direction so ch0 (cyan/left) and ch1 (amber/right) align with VehicleStage lamps.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(99.dp))
                .background(Color(0xFF0A0E16)),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            steps.take(24).forEach { step ->
                val weight = (step.clampedDuration().toFloat() / total.toFloat()).coerceAtLeast(0.04f)
                val color = when {
                    step.ch0 && step.ch1 -> Color(0xFF93E5FF)
                    step.ch0 -> LedCyan
                    step.ch1 -> LedAmber
                    else -> Color(0xFF1F2937)
                }
                Box(
                    modifier = Modifier
                        .weight(weight)
                        .height(8.dp)
                        .background(color)
                )
            }
        }
    }
}
