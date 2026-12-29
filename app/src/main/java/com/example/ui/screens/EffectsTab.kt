package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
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
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.model.EffectSequenceItem
import com.example.model.EffectStep
import com.example.model.EffectsLayoutStyle
import com.example.model.LightEffect
import com.example.model.PresetEffects
import com.example.ui.LampVisualState
import com.example.ui.components.CockpitCard
import com.example.ui.components.CockpitSectionTitle
import com.example.ui.components.EffectCeramicTile
import com.example.ui.components.EffectCompactRow
import com.example.ui.components.EffectMosaicTile
import com.example.ui.components.PulsingDot
import com.example.ui.theme.LedAmber
import com.example.ui.theme.LedCyan
import com.example.ui.theme.LocalCockpitTokens
import com.example.ui.theme.StatusOffline
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlin.math.abs
import kotlin.math.roundToInt

private fun normalizeFaSearch(text: String): String =
    text.trim().lowercase().replace('چ', 'ج').replace('ی', 'ي').replace('ک', 'ك')

private enum class EffectsScope(val labelFa: String) {
    ALL("همه افکت‌ها"),
    PRESETS("افکت‌های آماده"),
    CUSTOM("افکت‌های شخصی‌سازی")
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun EffectsTab(
    ch0Name: String,
    ch1Name: String,
    lampStateFlow: StateFlow<LampVisualState>,
    activeEffectName: String?,
    speedMultiplier: Float = 1.0f,
    effectSpeeds: Map<Long, Float>,
    customEffects: List<LightEffect>,
    onToggleEffect: (LightEffect) -> Unit,
    onEditEffect: (LightEffect) -> Unit,
    onDeleteCustomEffect: (LightEffect) -> Unit,
    onManualChannel: (Int) -> Unit,
    onToggleBoth: () -> Unit,
    onStopAll: () -> Unit,
    onSpeedChange: (Float) -> Unit = {},
    onEffectSpeedChange: (LightEffect, Float) -> Unit,
    layoutStyle: EffectsLayoutStyle = EffectsLayoutStyle.DETAILED_LIST
) {
    val presetCategories = remember {
        listOf("همه") + PresetEffects.builtIn.map { it.category }.distinct()
    }
    var selectedScope by remember { mutableStateOf(EffectsScope.ALL) }
    var selectedCategory by remember { mutableStateOf("همه") }
    var searchQuery by remember { mutableStateOf("") }
    var showQuickControlPanel by rememberSaveable { mutableStateOf(false) }
    var showSpeedControlPanel by rememberSaveable { mutableStateOf(false) }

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
    val customRows2 = remember(filteredCustom) { filteredCustom.chunked(2) }
    val customRows3 = remember(filteredCustom) { filteredCustom.chunked(3) }
    val presetRows2 = remember(filteredPresets) { filteredPresets.chunked(2) }
    val presetRows3 = remember(filteredPresets) { filteredPresets.chunked(3) }

    val listState = rememberLazyListState()
    val searchBringIntoViewRequester = remember { BringIntoViewRequester() }
    val density = LocalDensity.current
    val imeBottomPx = WindowInsets.ime.getBottom(density)
    val latestImeBottomPx by rememberUpdatedState(imeBottomPx)
    var isSearchFocused by remember { mutableStateOf(false) }
    var searchPillSize by remember { mutableStateOf(IntSize.Zero) }

    val hasRealActiveEffect = activeEffectName != null &&
        activeEffectName != "__handshake__" &&
        activeEffectName != "__preview__"
    val searchHeaderItemIndex = if (hasRealActiveEffect) 1 else 0

    LaunchedEffect(isSearchFocused, hasRealActiveEffect) {
        if (!isSearchFocused) return@LaunchedEffect
        val viewportHeight = listState.layoutInfo.viewportEndOffset - listState.layoutInfo.viewportStartOffset
        val headerItem = listState.layoutInfo.visibleItemsInfo.find { it.index == searchHeaderItemIndex }
        val searchRowBottomEstimate = (headerItem?.offset ?: 0) + with(density) { 80.dp.roundToPx() }
        if (headerItem == null || headerItem.offset < 0 ||
            (viewportHeight > 0 && searchRowBottomEstimate > viewportHeight / 2)
        ) {
            listState.animateScrollToItem(searchHeaderItemIndex)
        }
        snapshotFlow { latestImeBottomPx }
            .collectLatest { bottomPx ->
                if (bottomPx > 0) {
                    withFrameNanos { }
                    val stillVisible = listState.layoutInfo.visibleItemsInfo.any { it.index == searchHeaderItemIndex }
                    if (!stillVisible) {
                        listState.animateScrollToItem(searchHeaderItemIndex)
                        withFrameNanos { }
                    }
                    val padPx = with(density) { 16.dp.toPx() }
                    val rect = if (searchPillSize.width > 0 && searchPillSize.height > 0) {
                        Rect(
                            left = 0f,
                            top = -padPx,
                            right = searchPillSize.width.toFloat(),
                            bottom = searchPillSize.height.toFloat() + padPx
                        )
                    } else null
                    searchBringIntoViewRequester.bringIntoView(rect)
                }
            }
    }

    val collapsePanelsForIme = isSearchFocused && imeBottomPx > 0

    Column(modifier = Modifier.fillMaxSize()) {
        // Compact corner toggle bar directly beneath the 3D car view
        if (!collapsePanelsForIme) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.Start),
                verticalAlignment = Alignment.CenterVertically
            ) {
                QuickControlStageActionChip(
                    lampStateFlow = lampStateFlow,
                    expanded = showQuickControlPanel,
                    onClick = { showQuickControlPanel = !showQuickControlPanel }
                )
                StageQuickActionChip(
                    label = stringResource(R.string.speed_control_label),
                    icon = Icons.Default.Speed,
                    expanded = showSpeedControlPanel,
                    accent = LedAmber,
                    badgeText = if (abs(speedMultiplier - 1.0f) >= 0.01f) {
                        EffectSequenceItem.formatSpeedLabel(speedMultiplier)
                    } else null,
                    contentDescriptionText = stringResource(R.string.speed_control_toggle_cd),
                    testTag = "toggle_speed_control_button",
                    onClick = { showSpeedControlPanel = !showSpeedControlPanel }
                )
            }

            AnimatedVisibility(
                visible = showQuickControlPanel,
                enter = expandVertically(tween(200)) + fadeIn(tween(180)),
                exit = shrinkVertically(tween(160)) + fadeOut(tween(130))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 6.dp)
                        .testTag("quick_control_panel")
                ) {
                    CockpitCard(contentPadding = 13.dp) {
                        CockpitSectionTitle(
                            title = "کنترل دستی سریع",
                            icon = Icons.Default.FlashOn,
                            tint = LedCyan
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        QuickControlManualRow(
                            ch0Name = ch0Name,
                            ch1Name = ch1Name,
                            lampStateFlow = lampStateFlow,
                            onManualChannel = onManualChannel,
                            onToggleBoth = onToggleBoth,
                            onStopAll = onStopAll
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = showSpeedControlPanel,
                enter = expandVertically(tween(200)) + fadeIn(tween(180)),
                exit = shrinkVertically(tween(160)) + fadeOut(tween(130))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 6.dp)
                        .testTag("speed_control_panel")
                ) {
                    GlobalSpeedControlPanel(
                        speedMultiplier = speedMultiplier,
                        onSpeedChange = onSpeedChange
                    )
                }
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

        // Active Effect Status Banner (clearly shows what is playing + one-tap Stop)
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
                            .height(40.dp)
                            .onSizeChanged { searchPillSize = it }
                            .bringIntoViewRequester(searchBringIntoViewRequester),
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
                                        .onFocusChanged { isSearchFocused = it.isFocused }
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
            when (layoutStyle) {
                EffectsLayoutStyle.DETAILED_LIST -> {
                    items(filteredCustom, key = { "custom_${it.id}" }) { fx ->
                        val fxSpeed = effectSpeeds[fx.id] ?: 1.0f
                        EffectCard(
                            effect = fx,
                            isActive = activeEffectName == fx.name,
                            speedMultiplier = fxSpeed,
                            onCycleSpeed = { onEffectSpeedChange(fx, nextEffectSpeed(fxSpeed)) },
                            onToggle = { onToggleEffect(fx) },
                            onEdit = { onEditEffect(fx) },
                            onDelete = { onDeleteCustomEffect(fx) }
                        )
                    }
                }

                EffectsLayoutStyle.COMPACT_ROWS -> {
                    items(filteredCustom, key = { "custom_compact_${it.id}" }) { fx ->
                        val fxSpeed = effectSpeeds[fx.id] ?: 1.0f
                        EffectCompactRow(
                            effect = fx,
                            isActive = activeEffectName == fx.name,
                            speedMultiplier = fxSpeed,
                            onCycleSpeed = { onEffectSpeedChange(fx, nextEffectSpeed(fxSpeed)) },
                            onToggle = { onToggleEffect(fx) },
                            onEdit = { onEditEffect(fx) },
                            onDelete = { onDeleteCustomEffect(fx) }
                        )
                    }
                }

                EffectsLayoutStyle.CERAMIC_TILES -> {
                    items(
                        customRows2,
                        key = { row -> "custom_ceramic_${row.first().id}" }
                    ) { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            row.forEach { fx ->
                                val fxSpeed = effectSpeeds[fx.id] ?: 1.0f
                                EffectCeramicTile(
                                    effect = fx,
                                    isActive = activeEffectName == fx.name,
                                    speedMultiplier = fxSpeed,
                                    onToggle = { onToggleEffect(fx) },
                                    onEdit = { onEditEffect(fx) },
                                    onDelete = { onDeleteCustomEffect(fx) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            repeat(2 - row.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                EffectsLayoutStyle.GRID_3COL -> {
                    items(
                        customRows3,
                        key = { row -> "custom_mosaic_${row.first().id}" }
                    ) { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            row.forEach { fx ->
                                val fxSpeed = effectSpeeds[fx.id] ?: 1.0f
                                EffectMosaicTile(
                                    effect = fx,
                                    isActive = activeEffectName == fx.name,
                                    speedMultiplier = fxSpeed,
                                    onToggle = { onToggleEffect(fx) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            repeat(3 - row.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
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
            when (layoutStyle) {
                EffectsLayoutStyle.DETAILED_LIST -> {
                    items(filteredPresets, key = { "preset_${it.id}" }) { fx ->
                        val fxSpeed = effectSpeeds[fx.id] ?: 1.0f
                        EffectCard(
                            effect = fx,
                            isActive = activeEffectName == fx.name,
                            speedMultiplier = fxSpeed,
                            onCycleSpeed = { onEffectSpeedChange(fx, nextEffectSpeed(fxSpeed)) },
                            onToggle = { onToggleEffect(fx) },
                            onEdit = { onEditEffect(fx) },
                            onDelete = null
                        )
                    }
                }

                EffectsLayoutStyle.COMPACT_ROWS -> {
                    items(filteredPresets, key = { "preset_compact_${it.id}" }) { fx ->
                        val fxSpeed = effectSpeeds[fx.id] ?: 1.0f
                        EffectCompactRow(
                            effect = fx,
                            isActive = activeEffectName == fx.name,
                            speedMultiplier = fxSpeed,
                            onCycleSpeed = { onEffectSpeedChange(fx, nextEffectSpeed(fxSpeed)) },
                            onToggle = { onToggleEffect(fx) },
                            onEdit = { onEditEffect(fx) },
                            onDelete = null
                        )
                    }
                }

                EffectsLayoutStyle.CERAMIC_TILES -> {
                    items(
                        presetRows2,
                        key = { row -> "preset_ceramic_${row.first().id}" }
                    ) { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            row.forEach { fx ->
                                val fxSpeed = effectSpeeds[fx.id] ?: 1.0f
                                EffectCeramicTile(
                                    effect = fx,
                                    isActive = activeEffectName == fx.name,
                                    speedMultiplier = fxSpeed,
                                    onToggle = { onToggleEffect(fx) },
                                    onEdit = { onEditEffect(fx) },
                                    onDelete = null,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            repeat(2 - row.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                EffectsLayoutStyle.GRID_3COL -> {
                    items(
                        presetRows3,
                        key = { row -> "preset_mosaic_${row.first().id}" }
                    ) { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            row.forEach { fx ->
                                val fxSpeed = effectSpeeds[fx.id] ?: 1.0f
                                EffectMosaicTile(
                                    effect = fx,
                                    isActive = activeEffectName == fx.name,
                                    speedMultiplier = fxSpeed,
                                    onToggle = { onToggleEffect(fx) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            repeat(3 - row.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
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
}

@Composable
private fun QuickControlStageActionChip(
    lampStateFlow: StateFlow<LampVisualState>,
    expanded: Boolean,
    onClick: () -> Unit
) {
    val hasActiveLamp by remember(lampStateFlow) {
        lampStateFlow.map { it.lamp0On || it.lamp1On }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = false)

    StageQuickActionChip(
        label = stringResource(R.string.quick_control_label),
        icon = Icons.Default.FlashOn,
        expanded = expanded,
        accent = LedCyan,
        showStatusDot = hasActiveLamp && !expanded,
        contentDescriptionText = stringResource(R.string.quick_control_toggle_cd),
        testTag = "toggle_quick_control_button",
        onClick = onClick
    )
}

@Composable
private fun QuickControlManualRow(
    ch0Name: String,
    ch1Name: String,
    lampStateFlow: StateFlow<LampVisualState>,
    onManualChannel: (Int) -> Unit,
    onToggleBoth: () -> Unit,
    onStopAll: () -> Unit
) {
    val lamps by lampStateFlow.collectAsStateWithLifecycle()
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

@Composable
private fun StageQuickActionChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    expanded: Boolean,
    accent: Color,
    badgeText: String? = null,
    showStatusDot: Boolean = false,
    contentDescriptionText: String,
    testTag: String,
    onClick: () -> Unit
) {
    val isHighlighted = expanded || !badgeText.isNullOrBlank()
    val bgColor by animateColorAsState(
        targetValue = when {
            expanded -> accent.copy(alpha = 0.22f)
            !badgeText.isNullOrBlank() -> accent.copy(alpha = 0.12f)
            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        },
        animationSpec = tween(150),
        label = "stageActionBg"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            expanded -> accent.copy(alpha = 0.85f)
            !badgeText.isNullOrBlank() -> accent.copy(alpha = 0.55f)
            else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
        },
        animationSpec = tween(150),
        label = "stageActionBorder"
    )
    val tintColor by animateColorAsState(
        targetValue = if (isHighlighted) accent else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(150),
        label = "stageActionTint"
    )

    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(99.dp))
            .clickable(onClick = onClick)
            .semantics { contentDescription = contentDescriptionText }
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(99.dp),
            color = bgColor,
            border = BorderStroke(1.dp, borderColor)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tintColor,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (isHighlighted) FontWeight.Bold else FontWeight.Medium,
                    color = if (isHighlighted) accent else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
                if (showStatusDot) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(accent)
                    )
                }
                if (!badgeText.isNullOrBlank()) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = accent,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GlobalSpeedControlPanel(
    speedMultiplier: Float,
    onSpeedChange: (Float) -> Unit
) {
    val isCustomized = abs(speedMultiplier - 1.0f) >= 0.01f
    val presets = remember { listOf(0.5f, 0.75f, 1.0f, 1.5f, 2.0f, 3.0f) }

    CockpitCard(
        accentGlow = if (isCustomized) LedAmber else null,
        contentPadding = 13.dp
    ) {
        CockpitSectionTitle(
            title = stringResource(R.string.speed_panel_title),
            icon = Icons.Default.Speed,
            tint = LedAmber,
            trailing = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (isCustomized) {
                        IconButton(
                            onClick = { onSpeedChange(1.0f) },
                            modifier = Modifier.testTag("speed_reset_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = stringResource(R.string.speed_reset_cd),
                                tint = LedAmber,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = if (isCustomized) LedAmber.copy(alpha = 0.2f)
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                        border = BorderStroke(
                            1.dp,
                            if (isCustomized) LedAmber.copy(alpha = 0.75f)
                            else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
                        )
                    ) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = EffectSequenceItem.formatSpeedLabel(speedMultiplier),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (isCustomized) LedAmber else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                                    .testTag("global_speed_value")
                            )
                        }
                    }
                }
            }
        )

        Spacer(modifier = Modifier.height(6.dp))

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Slider(
                value = speedMultiplier.coerceIn(0.25f, 3.0f),
                onValueChange = { raw ->
                    val snapped = ((raw * 4f).roundToInt() / 4f).coerceIn(0.25f, 3.0f)
                    if (abs(snapped - speedMultiplier) >= 0.01f) {
                        onSpeedChange(snapped)
                    }
                },
                valueRange = 0.25f..3.0f,
                steps = 10,
                colors = SliderDefaults.colors(
                    thumbColor = LedAmber,
                    activeTrackColor = LedAmber,
                    inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                    activeTickColor = Color(0xFF1F1200).copy(alpha = 0.45f),
                    inactiveTickColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("global_speed_slider")
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${stringResource(R.string.speed_slow_label)} (0.25×)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${stringResource(R.string.speed_normal_label)} (1×)",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (!isCustomized) LedAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (!isCustomized) FontWeight.Bold else FontWeight.Normal
                )
                Text(
                    text = "${stringResource(R.string.speed_fast_label)} (3×)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                presets.forEach { preset ->
                    val selected = abs(speedMultiplier - preset) < 0.01f
                    val label = EffectSequenceItem.formatSpeedLabel(preset)
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(99.dp))
                            .clickable { onSpeedChange(preset) }
                            .testTag("global_speed_preset_$label"),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = if (selected) LedAmber.copy(alpha = 0.22f)
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            border = BorderStroke(
                                1.dp,
                                if (selected) LedAmber.copy(alpha = 0.85f)
                                else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                            )
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (selected) LedAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }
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

private fun nextEffectSpeed(current: Float): Float {
    return when {
        current < 0.625f -> 0.75f
        current < 0.875f -> 1.0f
        current < 1.25f -> 1.5f
        current < 1.75f -> 2.0f
        else -> 0.5f
    }
}

@Composable
private fun EffectSpeedPillButton(
    effectName: String,
    speedMultiplier: Float,
    onClick: () -> Unit
) {
    val isCustomized = abs(speedMultiplier - 1.0f) >= 0.01f
    val label = EffectSequenceItem.formatSpeedLabel(speedMultiplier)

    val bgColor by animateColorAsState(
        targetValue = if (isCustomized) LedAmber.copy(alpha = 0.18f)
        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        animationSpec = tween(150),
        label = "fxSpeedBtnBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isCustomized) LedAmber.copy(alpha = 0.75f)
        else MaterialTheme.colorScheme.outline.copy(alpha = 0.65f),
        animationSpec = tween(150),
        label = "fxSpeedBtnBorder"
    )
    val contentColor by animateColorAsState(
        targetValue = if (isCustomized) LedAmber else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(150),
        label = "fxSpeedBtnContent"
    )

    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(99.dp))
            .clickable(onClick = onClick)
            .semantics {
                contentDescription = "سرعت افکت $label، برای تغییر لمس کنید"
            }
            .testTag("speed_effect_$effectName"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.widthIn(min = 52.dp),
            shape = RoundedCornerShape(99.dp),
            color = bgColor,
            border = BorderStroke(1.dp, borderColor)
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Speed,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    AnimatedContent(
                        targetState = label,
                        transitionSpec = {
                            (fadeIn(tween(130)) + scaleIn(initialScale = 0.78f, animationSpec = tween(130)))
                                .togetherWith(
                                    fadeOut(tween(100)) + scaleOut(targetScale = 0.78f, animationSpec = tween(100))
                                )
                        },
                        label = "fxSpeedLabelAnim"
                    ) { speedText ->
                        Text(
                            text = speedText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (isCustomized) FontWeight.Bold else FontWeight.SemiBold
                            ),
                            color = contentColor,
                            maxLines = 1
                        )
                    }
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
    onCycleSpeed: () -> Unit,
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
    val borderColor = if (isActive) accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.75f)
    val bgBrush = remember(isActive, tokens.cardGlassTop, tokens.cardGlassBottom) {
        if (isActive) {
            Brush.verticalGradient(
                listOf(accent.copy(alpha = 0.20f), tokens.cardGlassBottom)
            )
        } else {
            Brush.verticalGradient(
                listOf(tokens.cardGlassTop, tokens.cardGlassBottom)
            )
        }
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
        border = BorderStroke(if (isActive) 1.4.dp else 1.dp, borderColor),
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
                        onClick = onCycleSpeed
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
