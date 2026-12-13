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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.EffectStep
import com.example.model.LightEffect
import com.example.model.PresetEffects
import com.example.ui.LampVisualState
import com.example.ui.theme.LedAmber
import com.example.ui.theme.LedCyan
import com.example.ui.theme.StatusOffline
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.roundToInt

private enum class EffectsScope(val labelFa: String) {
    ALL("همه افکت‌ها"),
    PRESETS("افکت‌های آماده"),
    CUSTOM("افکت‌های شخصی‌سازی")
}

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
    var selectedScope by remember { mutableStateOf(EffectsScope.ALL) }
    var selectedCategory by remember { mutableStateOf("همه") }
    var searchQuery by remember { mutableStateOf("") }

    val cleanQuery = searchQuery.trim().lowercase()
    val filteredCustom = remember(customEffects, cleanQuery) {
        if (cleanQuery.isEmpty()) customEffects
        else customEffects.filter {
            it.name.lowercase().contains(cleanQuery) || it.category.lowercase().contains(cleanQuery)
        }
    }
    val filteredPresets = remember(selectedCategory, cleanQuery) {
        PresetEffects.builtIn.filter { fx ->
            val matchCat = selectedCategory == "همه" || fx.category == selectedCategory
            val matchQuery = cleanQuery.isEmpty() ||
                fx.name.lowercase().contains(cleanQuery) ||
                fx.category.lowercase().contains(cleanQuery)
            matchCat && matchQuery
        }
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

        // Compact Effects Hub Header: Title (Right) + Inline Search (Left) + Segmented Scope + Category Strip
        item {
            val shownCount = when (selectedScope) {
                EffectsScope.ALL -> filteredCustom.size + filteredPresets.size
                EffectsScope.PRESETS -> filteredPresets.size
                EffectsScope.CUSTOM -> filteredCustom.size
            }
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                    // Row 1: Title on Right (RTL start) & Compact Search on Left (RTL end)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Bolt,
                                contentDescription = null,
                                tint = LedAmber,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "افکت‌ها",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                shape = RoundedCornerShape(99.dp),
                                color = LedAmber.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = shownCount.toString(),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = LedAmber,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }

                        // Compact Search Field positioned on the left
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (searchQuery.isNotEmpty()) LedCyan.copy(alpha = 0.7f)
                                else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = "جست‌وجوی افکت",
                                    tint = if (searchQuery.isNotEmpty()) LedCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Box(
                                    modifier = Modifier.weight(1f),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    if (searchQuery.isEmpty()) {
                                        Text(
                                            text = "جست‌وجو…",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    BasicTextField(
                                        value = searchQuery,
                                        onValueChange = { searchQuery = it },
                                        singleLine = true,
                                        textStyle = MaterialTheme.typography.bodySmall.copy(
                                            color = MaterialTheme.colorScheme.onSurface
                                        ),
                                        cursorBrush = SolidColor(LedCyan),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("effects_search_input")
                                    )
                                }
                                if (searchQuery.isNotEmpty()) {
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .clickable { searchQuery = "" },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "پاک کردن جست‌وجو",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Row 2: Sleek 3-way Segmented Switcher (همه افکت‌ها / افکت‌های آماده / افکت‌های شخصی‌سازی)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            val scopeItems = listOf(
                                Triple(EffectsScope.ALL, "همه افکت‌ها", 0.9f),
                                Triple(EffectsScope.PRESETS, "افکت‌های آماده", 1.0f),
                                Triple(EffectsScope.CUSTOM, "افکت‌های شخصی‌سازی", 1.2f)
                            )
                            scopeItems.forEach { (scope, label, weightValue) ->
                                val selected = selectedScope == scope
                                val accent = when (scope) {
                                    EffectsScope.PRESETS -> LedAmber
                                    EffectsScope.CUSTOM -> LedCyan
                                    EffectsScope.ALL -> MaterialTheme.colorScheme.primary
                                }
                                Surface(
                                    modifier = Modifier
                                        .weight(weightValue)
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { selectedScope = scope }
                                        .testTag("scope_chip_${scope.name.lowercase()}"),
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) accent.copy(alpha = 0.22f) else Color.Transparent,
                                    border = if (selected) BorderStroke(1.dp, accent.copy(alpha = 0.6f)) else null
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = label,
                                            fontSize = 11.5.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Row 3: Compact Category Filter Pills (for presets)
                    if (selectedScope != EffectsScope.CUSTOM) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            presetCategories.forEach { category ->
                                val isSelected = selectedCategory == category
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(99.dp))
                                        .clickable { selectedCategory = category }
                                        .testTag("category_chip_$category"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(99.dp),
                                        color = if (isSelected) LedCyan.copy(alpha = 0.18f)
                                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                        border = BorderStroke(
                                            width = 1.dp,
                                            color = if (isSelected) LedCyan.copy(alpha = 0.65f)
                                            else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                                        )
                                    ) {
                                        Text(
                                            text = category,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isSelected) LedCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Custom Effects List (shown in ALL and CUSTOM scopes)
        if (selectedScope != EffectsScope.PRESETS && filteredCustom.isNotEmpty()) {
            item {
                Text(
                    text = "افکت‌های شخصی‌سازی (${filteredCustom.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = LedCyan,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
            items(filteredCustom, key = { "custom_${it.id}" }) { fx ->
                EffectCard(
                    effect = fx,
                    isActive = activeEffectName == fx.name,
                    onToggle = { onToggleEffect(fx) },
                    onEdit = { onEditEffect(fx) },
                    onDelete = { onDeleteCustomEffect(fx) }
                )
            }
        }

        // Built-in Presets List (shown in ALL and PRESETS scopes)
        if (selectedScope != EffectsScope.CUSTOM && filteredPresets.isNotEmpty()) {
            if (selectedScope == EffectsScope.ALL && filteredCustom.isNotEmpty()) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 4.dp)
                    ) {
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
        }

        // Empty states for Custom scope or no search matches
        val isEmptyResult = when (selectedScope) {
            EffectsScope.CUSTOM -> filteredCustom.isEmpty()
            EffectsScope.PRESETS -> filteredPresets.isEmpty()
            EffectsScope.ALL -> filteredCustom.isEmpty() && filteredPresets.isEmpty()
        }
        if (isEmptyResult) {
            item {
                EffectsEmptyStateCard(
                    isNoCustomYet = selectedScope == EffectsScope.CUSTOM && customEffects.isEmpty(),
                    hasActiveFilter = cleanQuery.isNotEmpty() || selectedCategory != "همه",
                    onResetFilter = {
                        searchQuery = ""
                        selectedCategory = "همه"
                    }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun EffectsEmptyStateCard(
    isNoCustomYet: Boolean,
    hasActiveFilter: Boolean,
    onResetFilter: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = if (isNoCustomYet) Icons.Default.Build else Icons.Default.Search,
                contentDescription = null,
                tint = LedCyan,
                modifier = Modifier.size(32.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = if (isNoCustomYet) "هنوز افکت شخصی‌سازی‌شده‌ای نساخته‌اید"
                else "افکتی با این مشخصات پیدا نشد",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (isNoCustomYet) "از تب «شخصی‌سازی» در پایین صفحه، ریتم دلخواه خود را بسازید و ذخیره کنید."
                else "عبارت جست‌وجو یا دسته‌بندی انتخاب‌شده را تغییر دهید.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (hasActiveFilter) {
                Spacer(modifier = Modifier.height(8.dp))
                TextButton(onClick = onResetFilter) {
                    Text("پاک کردن فیلتر و جست‌وجو")
                }
            }
        }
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
