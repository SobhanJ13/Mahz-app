package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.EffectSequenceItem
import com.example.model.EffectStep
import com.example.model.LightEffect
import com.example.model.PresetEffects
import com.example.ui.LampVisualState
import com.example.ui.components.CockpitCard
import com.example.ui.components.CockpitSectionTitle
import com.example.ui.components.EffectComposerCard
import com.example.ui.components.PulsingDot
import com.example.ui.theme.LedAmber
import com.example.ui.theme.LedCyan
import com.example.ui.theme.LocalCockpitTokens
import com.example.ui.theme.StatusOffline
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.abs
import kotlin.math.roundToInt

private fun normalizeFaSearch(text: String): String =
    text.trim().lowercase().replace('چ', 'ج').replace('ی', 'ي').replace('ک', 'ك')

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
    effectSpeeds: Map<Long, Float>,
    customEffects: List<LightEffect>,
    composerItems: List<EffectSequenceItem>,
    onToggleEffect: (LightEffect) -> Unit,
    onEditEffect: (LightEffect) -> Unit,
    onDeleteCustomEffect: (LightEffect) -> Unit,
    onManualChannel: (Int) -> Unit,
    onToggleBoth: () -> Unit,
    onStopAll: () -> Unit,
    onEffectSpeedChange: (LightEffect, Float) -> Unit,
    onAddComposerItem: (LightEffect, Int) -> Unit,
    onUpdateComposerItemRepeat: (Long, Int) -> Unit,
    onCycleComposerItemSpeed: (Long) -> Unit,
    onMoveComposerItem: (Int, Int) -> Unit,
    onRemoveComposerItem: (Long) -> Unit,
    onClearComposer: () -> Unit,
    onTogglePlayComposer: () -> Unit,
    onSaveComposer: (String) -> Boolean
) {
    val presetCategories = remember {
        listOf("همه") + PresetEffects.builtIn.map { it.category }.distinct()
    }
    var selectedScope by remember { mutableStateOf(EffectsScope.ALL) }
    var selectedCategory by remember { mutableStateOf("همه") }
    var searchQuery by remember { mutableStateOf("") }
    var expandedSpeedEffectId by remember { mutableStateOf<Long?>(null) }

    val cleanQuery = normalizeFaSearch(searchQuery)
    val filteredCustom = remember(customEffects, cleanQuery) {
        if (cleanQuery.isEmpty()) customEffects
        else customEffects.filter {
            normalizeFaSearch(it.name).contains(cleanQuery) ||
                normalizeFaSearch(it.category).contains(cleanQuery)
        }
    }
    val filteredPresets = remember(selectedCategory, cleanQuery) {
        PresetEffects.builtIn.filter { fx ->
            val matchCat = selectedCategory == "همه" || fx.category == selectedCategory
            val matchQuery = cleanQuery.isEmpty() ||
                normalizeFaSearch(fx.name).contains(cleanQuery) ||
                normalizeFaSearch(fx.category).contains(cleanQuery) ||
                (fx.subtitle != null && normalizeFaSearch(fx.subtitle).contains(cleanQuery))
            matchCat && matchQuery
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Quick Manual Control Deck
        item {
            val lamps by lampStateFlow.collectAsStateWithLifecycle()
            CockpitCard(contentPadding = 13.dp) {
                CockpitSectionTitle(
                    title = "کنترل دستی سریع",
                    icon = Icons.Default.FlashOn,
                    tint = LedCyan
                )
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
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, StatusOffline.copy(alpha = 0.65f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = StatusOffline.copy(alpha = 0.1f),
                            contentColor = StatusOffline
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Icon(Icons.Default.Stop, contentDescription = "توقف کامل", modifier = Modifier.size(19.dp))
                    }
                }
            }
        }

        // Active Effect Status Banner (clearly shows what is playing + one-tap Stop)
        val hasRealActiveEffect = activeEffectName != null &&
            activeEffectName != "__handshake__" &&
            activeEffectName != "__preview__"
        if (hasRealActiveEffect) {
            item {
                val activeLabel = if (activeEffectName == "__composer__") {
                    "افکت ترکیبی"
                } else {
                    activeEffectName.orEmpty()
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = LedAmber.copy(alpha = 0.14f),
                    border = BorderStroke(1.2.dp, LedAmber.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("active_effect_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PulsingDot(color = LedAmber, animate = true, size = 8.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "در حال اجرا",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = LedAmber
                                )
                                Text(
                                    text = activeLabel,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = onStopAll,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = StatusOffline,
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("banner_stop_effect_button")
                        ) {
                            Icon(Icons.Default.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("توقف", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Effect Sequence Composer
        item {
            val allAvailable = remember(customEffects) {
                PresetEffects.builtIn + customEffects
            }
            EffectComposerCard(
                availableEffects = allAvailable,
                composerItems = composerItems,
                isPlayingComposer = activeEffectName == "__composer__",
                onAddItem = onAddComposerItem,
                onUpdateItemRepeat = onUpdateComposerItemRepeat,
                onCycleItemSpeed = onCycleComposerItemSpeed,
                onMoveItem = onMoveComposerItem,
                onRemoveItem = onRemoveComposerItem,
                onClearAll = onClearComposer,
                onTogglePlay = onTogglePlayComposer,
                onSaveComposed = onSaveComposer
            )
        }

        // Compact Effects Hub Header: Title + Inline Search + Segmented Scope + Category Strip
        item {
            val shownCount = when (selectedScope) {
                EffectsScope.ALL -> filteredCustom.size + filteredPresets.size
                EffectsScope.PRESETS -> filteredPresets.size
                EffectsScope.CUSTOM -> filteredCustom.size
            }
            CockpitCard(contentPadding = 13.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(LedAmber.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Bolt,
                                contentDescription = null,
                                tint = LedAmber,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(7.dp))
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
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }

                    // Sleek Pill Search Field
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp),
                        shape = RoundedCornerShape(99.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (searchQuery.isNotEmpty()) LedCyan.copy(alpha = 0.75f)
                            else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 12.dp),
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
                                        text = "جست‌وجوی افکت…",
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

                // 3-way Segmented Switcher
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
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
                                    .clip(RoundedCornerShape(11.dp))
                                    .clickable { selectedScope = scope }
                                    .testTag("scope_chip_${scope.name.lowercase()}"),
                                shape = RoundedCornerShape(11.dp),
                                color = if (selected) accent.copy(alpha = 0.2f) else Color.Transparent,
                                border = if (selected) BorderStroke(1.dp, accent.copy(alpha = 0.55f)) else null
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

                // Category Filter Pills
                if (selectedScope != EffectsScope.CUSTOM) {
                    Spacer(modifier = Modifier.height(8.dp))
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
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                    border = BorderStroke(
                                        width = 1.dp,
                                        color = if (isSelected) LedCyan.copy(alpha = 0.7f)
                                        else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                                    )
                                ) {
                                    Text(
                                        text = category,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) LedCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Custom Effects List
        if (selectedScope != EffectsScope.PRESETS && filteredCustom.isNotEmpty()) {
            item {
                Text(
                    text = "افکت‌های شخصی‌سازی (${filteredCustom.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = LedCyan,
                    modifier = Modifier.padding(top = 2.dp, start = 4.dp)
                )
            }
            items(filteredCustom, key = { "custom_${it.id}" }) { fx ->
                val fxSpeed = effectSpeeds[fx.id] ?: 1.0f
                EffectCard(
                    effect = fx,
                    isActive = activeEffectName == fx.name,
                    speedMultiplier = fxSpeed,
                    isSpeedExpanded = expandedSpeedEffectId == fx.id,
                    onToggleSpeedPanel = {
                        expandedSpeedEffectId = if (expandedSpeedEffectId == fx.id) null else fx.id
                    },
                    onSpeedChange = { newSpeed -> onEffectSpeedChange(fx, newSpeed) },
                    onToggle = { onToggleEffect(fx) },
                    onEdit = { onEditEffect(fx) },
                    onDelete = {
                        if (expandedSpeedEffectId == fx.id) expandedSpeedEffectId = null
                        onDeleteCustomEffect(fx)
                    }
                )
            }
        }

        // Built-in Presets List
        if (selectedScope != EffectsScope.CUSTOM && filteredPresets.isNotEmpty()) {
            if (selectedScope == EffectsScope.ALL && filteredCustom.isNotEmpty()) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 4.dp, start = 4.dp)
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
                val fxSpeed = effectSpeeds[fx.id] ?: 1.0f
                EffectCard(
                    effect = fx,
                    isActive = activeEffectName == fx.name,
                    speedMultiplier = fxSpeed,
                    isSpeedExpanded = expandedSpeedEffectId == fx.id,
                    onToggleSpeedPanel = {
                        expandedSpeedEffectId = if (expandedSpeedEffectId == fx.id) null else fx.id
                    },
                    onSpeedChange = { newSpeed -> onEffectSpeedChange(fx, newSpeed) },
                    onToggle = { onToggleEffect(fx) },
                    onEdit = { onEditEffect(fx) },
                    onDelete = null
                )
            }
        }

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

        item { Spacer(modifier = Modifier.height(14.dp)) }
    }
}

@Composable
private fun EffectsEmptyStateCard(
    isNoCustomYet: Boolean,
    hasActiveFilter: Boolean,
    onResetFilter: () -> Unit
) {
    CockpitCard(contentPadding = 22.dp) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(LedCyan.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isNoCustomYet) Icons.Default.Build else Icons.Default.Search,
                    contentDescription = null,
                    tint = LedCyan,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = if (isNoCustomYet) "هنوز افکت شخصی‌سازی‌شده‌ای نساخته‌اید"
                else "افکتی با این مشخصات پیدا نشد",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (isNoCustomYet) "از تب «شخصی‌سازی» در پایین صفحه، ریتم دلخواه خود را بسازید و ذخیره کنید."
                else "عبارت جست‌وجو یا دسته‌بندی انتخاب‌شده را تغییر دهید.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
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
    val bg = if (active) accent.copy(alpha = 0.20f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
    val border = if (active) accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.8f)

    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = bg,
        contentColor = if (active) accent else MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.2.dp, border)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            // Hardware LED indicator bar
            Box(
                modifier = Modifier
                    .width(24.dp)
                    .height(3.dp)
                    .clip(CircleShape)
                    .background(if (active) accent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.28f))
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                color = if (active) accent else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private data class SpeedPreset(
    val multiplier: Float,
    val label: String
)

private val speedPresets = listOf(
    SpeedPreset(0.5f, "0.5×"),
    SpeedPreset(0.75f, "0.75×"),
    SpeedPreset(1.0f, "1×"),
    SpeedPreset(1.5f, "1.5×"),
    SpeedPreset(2.0f, "2×")
)

@Composable
private fun EffectSpeedPillButton(
    effectName: String,
    speedMultiplier: Float,
    isExpanded: Boolean,
    onClick: () -> Unit
) {
    val isCustomized = abs(speedMultiplier - 1.0f) >= 0.01f
    val label = EffectSequenceItem.formatSpeedLabel(speedMultiplier)

    val bgColor by animateColorAsState(
        targetValue = when {
            isExpanded -> LedCyan.copy(alpha = 0.20f)
            isCustomized -> LedAmber.copy(alpha = 0.16f)
            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        },
        animationSpec = tween(150),
        label = "fxSpeedBtnBg"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            isExpanded -> LedCyan.copy(alpha = 0.85f)
            isCustomized -> LedAmber.copy(alpha = 0.72f)
            else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
        },
        animationSpec = tween(150),
        label = "fxSpeedBtnBorder"
    )
    val contentColor by animateColorAsState(
        targetValue = when {
            isExpanded -> LedCyan
            isCustomized -> LedAmber
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = tween(150),
        label = "fxSpeedBtnContent"
    )

    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(99.dp))
            .clickable(onClick = onClick)
            .testTag("speed_effect_$effectName"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(99.dp),
            color = bgColor,
            border = BorderStroke(1.dp, borderColor)
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Speed,
                        contentDescription = "تنظیم سرعت افکت",
                        tint = contentColor,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (isCustomized || isExpanded) FontWeight.Bold else FontWeight.SemiBold
                        ),
                        color = contentColor,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun InlineEffectSpeedPanel(
    effectName: String,
    speedMultiplier: Float,
    baseDurationMs: Int,
    scaledDurationMs: Int,
    isActive: Boolean,
    onSpeedChange: (Float) -> Unit
) {
    val tokens = LocalCockpitTokens.current
    val isCustomized = abs(speedMultiplier - 1.0f) >= 0.01f
    val accent = if (isActive || isCustomized) LedAmber else LedCyan
    val panelBg = if (tokens.isDark) Color(0xFF0E131D) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
    val trackBg = if (tokens.isDark) Color(0xFF1E2532) else MaterialTheme.colorScheme.surfaceVariant
    val activePillBg = if (tokens.isDark) accent.copy(alpha = 0.22f) else accent.copy(alpha = 0.16f)

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = panelBg,
        border = BorderStroke(
            width = 1.dp,
            color = accent.copy(alpha = if (tokens.isDark) 0.34f else 0.42f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("speed_panel_$effectName")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Header row: Label + live indicator + current value + Reset
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Speed,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "سرعت افکت",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = accent.copy(alpha = 0.18f)
                    ) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = EffectSequenceItem.formatSpeedLabel(speedMultiplier),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = accent,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                    if (isActive) {
                        Text(
                            text = "اعمال زنده",
                            style = MaterialTheme.typography.labelSmall,
                            color = LedAmber
                        )
                    }
                }

                if (isCustomized) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(99.dp))
                            .clickable { onSpeedChange(1.0f) }
                            .testTag("speed_reset_$effectName"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.RestartAlt,
                                contentDescription = "بازنشانی سرعت به عادی",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "عادی",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Segmented quick preset pills (LTR so slow -> fast reads left to right)
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = trackBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        speedPresets.forEach { preset ->
                            val selected = abs(speedMultiplier - preset.multiplier) < 0.03f
                            val pillBg by animateColorAsState(
                                targetValue = if (selected) activePillBg else Color.Transparent,
                                animationSpec = tween(140),
                                label = "fxSpeedPresetBg_${preset.label}"
                            )
                            val txtColor by animateColorAsState(
                                targetValue = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                animationSpec = tween(140),
                                label = "fxSpeedPresetTxt_${preset.label}"
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(pillBg)
                                    .clickable { onSpeedChange(preset.multiplier) }
                                    .testTag("speed_preset_${preset.label}_$effectName"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = preset.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = txtColor,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // Fine-tune slider + cycle duration readout
            Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Slider(
                        value = speedMultiplier.coerceIn(0.5f, 2.5f),
                        onValueChange = { raw ->
                            val snapped = (raw * 20f).roundToInt() / 20f
                            onSpeedChange(snapped.coerceIn(0.5f, 2.5f))
                        },
                        valueRange = 0.5f..2.5f,
                        colors = SliderDefaults.colors(
                            thumbColor = accent,
                            activeTrackColor = accent,
                            inactiveTrackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(34.dp)
                            .testTag("speed_slider_$effectName")
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "آرام (0.5×)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = if (isCustomized) "${baseDurationMs}ms → ${scaledDurationMs}ms"
                            else "${scaledDurationMs}ms",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (isCustomized) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (isCustomized) accent else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "سریع (2.5×)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun EffectCard(
    effect: LightEffect,
    isActive: Boolean,
    speedMultiplier: Float,
    isSpeedExpanded: Boolean,
    onToggleSpeedPanel: () -> Unit,
    onSpeedChange: (Float) -> Unit,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: (() -> Unit)?
) {
    val tokens = LocalCockpitTokens.current
    val accent = LedAmber
    val isSpeedCustom = abs(speedMultiplier - 1.0f) >= 0.01f
    val scaledDurationMs = remember(effect.steps, speedMultiplier) {
        effect.steps.sumOf { it.scaledDurationMs(speedMultiplier) }
    }
    val borderColor = when {
        isActive -> accent
        isSpeedExpanded -> LedCyan.copy(alpha = 0.72f)
        else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.75f)
    }
    val bgBrush = if (isActive) {
        Brush.verticalGradient(
            listOf(accent.copy(alpha = 0.20f), tokens.cardGlassBottom)
        )
    } else {
        Brush.verticalGradient(
            listOf(tokens.cardGlassTop, tokens.cardGlassBottom)
        )
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onToggle)
            .testTag("effect_card_${effect.name}"),
        shape = RoundedCornerShape(18.dp),
        color = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(if (isActive || isSpeedExpanded) 1.4.dp else 1.dp, borderColor),
        tonalElevation = if (isActive) 4.dp else 1.dp
    ) {
        Column(
            modifier = Modifier
                .background(bgBrush)
                .padding(start = 14.dp, end = 10.dp, top = 12.dp, bottom = 12.dp)
        ) {
            // Top header: Play circle + full-width effect title & subtitle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(
                            if (isActive) accent else MaterialTheme.colorScheme.surfaceVariant
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isActive) Icons.Default.Stop else Icons.Default.PlayArrow,
                        contentDescription = if (isActive) "توقف" else "اجرا",
                        tint = if (isActive) Color(0xFF140E04) else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = effect.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (isActive) {
                            Surface(
                                shape = RoundedCornerShape(99.dp),
                                color = accent.copy(alpha = 0.22f),
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.7f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    PulsingDot(color = accent, animate = true, size = 5.dp)
                                    Text(
                                        text = "در حال اجرا",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = accent,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                    if (!effect.subtitle.isNullOrBlank()) {
                        Text(
                            text = effect.subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else {
                        Text(
                            text = effect.category,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Action & Metadata row: Steps/Duration on start, Speed button right beside Edit pencil on end
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = if (!effect.subtitle.isNullOrBlank()) {
                            "${effect.category} · ${effect.steps.size} مرحله · ${scaledDurationMs}ms"
                        } else {
                            "${effect.steps.size} مرحله · ${scaledDurationMs}ms"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isSpeedCustom) LedAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (isSpeedCustom) FontWeight.SemiBold else FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    EffectSpeedPillButton(
                        effectName = effect.name,
                        speedMultiplier = speedMultiplier,
                        isExpanded = isSpeedExpanded,
                        onClick = onToggleSpeedPanel
                    )

                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.testTag("edit_effect_${effect.name}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = if (isActive) "ویرایش غیرفعال - اول افکت را متوقف کنید" else "ویرایش در سازنده",
                            tint = if (isActive) LedCyan.copy(alpha = 0.3f) else LedCyan,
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
            }

            // Expandable per-effect inline speed adjuster
            AnimatedVisibility(
                visible = isSpeedExpanded,
                enter = expandVertically(
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                ) + fadeIn(tween(150)),
                exit = shrinkVertically(
                    animationSpec = spring(stiffness = Spring.StiffnessMedium)
                ) + fadeOut(tween(120))
            ) {
                Column(modifier = Modifier.padding(end = 4.dp, bottom = 10.dp)) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.28f),
                        modifier = Modifier.padding(bottom = 10.dp)
                    )
                    InlineEffectSpeedPanel(
                        effectName = effect.name,
                        speedMultiplier = speedMultiplier,
                        baseDurationMs = effect.totalDurationMs,
                        scaledDurationMs = scaledDurationMs,
                        isActive = isActive,
                        onSpeedChange = onSpeedChange
                    )
                }
            }

            MiniTimelineStrip(
                steps = effect.steps,
                modifier = Modifier.padding(end = 4.dp)
            )
        }
    }
}

@Composable
fun MiniTimelineStrip(
    steps: List<EffectStep>,
    modifier: Modifier = Modifier,
    maxSegments: Int = 24
) {
    val displaySteps = remember(steps, maxSegments) {
        if (steps.size <= maxSegments) steps
        else {
            val stride = steps.size.toFloat() / maxSegments
            List(maxSegments) { idx -> steps[(idx * stride).toInt().coerceIn(steps.indices)] }
        }
    }
    val segmentSpecs = remember(displaySteps) {
        val weights = displaySteps.map { it.clampedDuration().toFloat() }
        val total = weights.sum().coerceAtLeast(1f)
        val normalized = weights.map { (it / total).coerceAtLeast(0.04f) }
        val normSum = normalized.sum().coerceAtLeast(1f)
        val colors = displaySteps.map { step ->
            when {
                step.ch0 && step.ch1 -> Color(0xFF93E5FF)
                step.ch0 -> LedCyan
                step.ch1 -> LedAmber
                else -> Color(0xFF1F2937)
            }
        }
        normalized.map { it / normSum } to colors
    }
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(9.dp)
            .clip(RoundedCornerShape(99.dp))
            .background(Color(0xFF0A0E16))
    ) {
        val pad = 1.5.dp.toPx()
        val gap = 2.dp.toPx()
        val count = segmentSpecs.first.size
        if (count == 0) return@Canvas
        val innerW = (size.width - pad * 2f - gap * (count - 1)).coerceAtLeast(1f)
        val barH = (size.height - pad * 2f).coerceAtLeast(1f)
        val corner = CornerRadius(barH / 2f, barH / 2f)
        var x = pad
        for (i in 0 until count) {
            val segW = (innerW * segmentSpecs.first[i]).coerceAtLeast(1f)
            drawRoundRect(
                color = segmentSpecs.second[i],
                topLeft = Offset(x, pad),
                size = Size(segW, barH),
                cornerRadius = corner
            )
            x += segW + gap
        }
    }
}
