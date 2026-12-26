package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesomeMotion
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.EffectSequenceItem
import com.example.model.LightEffect
import com.example.ui.screens.MiniTimelineStrip
import com.example.ui.theme.LedAmber
import com.example.ui.theme.LedCyan
import com.example.ui.theme.StatusOffline

private fun normalizeComposerSearch(text: String): String =
    text.trim().lowercase().replace('چ', 'ج').replace('ی', 'ي').replace('ک', 'ك')

private fun formatDurationCompact(ms: Int): String {
    return if (ms < 1000) "${ms}ms"
    else String.format("%.1fs", ms / 1000f)
}

@Composable
fun EffectComposerCard(
    availableEffects: List<LightEffect>,
    composerItems: List<EffectSequenceItem>,
    isPlayingComposer: Boolean,
    onAddItem: (LightEffect, Int) -> Unit,
    onUpdateItemRepeat: (Long, Int) -> Unit,
    onCycleItemSpeed: (Long) -> Unit,
    onMoveItem: (Int, Int) -> Unit,
    onRemoveItem: (Long) -> Unit,
    onClearAll: () -> Unit,
    onTogglePlay: () -> Unit,
    onSaveComposed: (String) -> Boolean
) {
    var repeatCount by remember { mutableIntStateOf(2) }
    var showPickerDialog by remember { mutableStateOf(false) }
    var showSaveDialog by remember { mutableStateOf(false) }

    val totalSequenceMs = remember(composerItems) {
        composerItems.sumOf { it.totalDurationMs }
    }
    val previewSteps = remember(composerItems) {
        composerItems.flatMap { item ->
            val steps = item.scaledSteps
            List(item.safeRepeat) { steps }.flatten()
        }
    }

    CockpitCard(
        shape = RoundedCornerShape(20.dp),
        accentGlow = if (isPlayingComposer) LedAmber else null,
        borderWidth = if (isPlayingComposer) 1.5.dp else 1.dp,
        borderColor = if (isPlayingComposer) LedAmber else MaterialTheme.colorScheme.outline,
        contentPadding = 14.dp
    ) {
        CockpitSectionTitle(
            title = "ساخت افکت ترکیبی",
            icon = Icons.Default.AutoAwesomeMotion,
            tint = if (isPlayingComposer) LedAmber else LedCyan,
            trailing = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isPlayingComposer) {
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = LedAmber.copy(alpha = 0.20f),
                            border = BorderStroke(1.dp, LedAmber.copy(alpha = 0.65f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                PulsingDot(color = LedAmber, animate = true, size = 6.dp)
                                Text(
                                    text = "در حال اجرا",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = LedAmber
                                )
                            }
                        }
                    } else if (composerItems.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = LedCyan.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = "${composerItems.size} بخش · ${formatDurationCompact(totalSequenceMs)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = LedCyan,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                        ) {
                            Text(
                                text = "انتخاب + تکرار",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                    }
                    if (composerItems.isNotEmpty()) {
                        IconButton(
                            onClick = onClearAll,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("composer_clear_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteSweep,
                                contentDescription = "پاک کردن ترکیب",
                                tint = StatusOffline,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        )
        if (isPlayingComposer && composerItems.isNotEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "تغییر سرعت، تکرار یا ترتیب بخش‌ها به‌صورت زنده روی کیت اعمال می‌شود.",
                style = MaterialTheme.typography.labelSmall,
                color = LedAmber.copy(alpha = 0.9f)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Repeat Count Stepper + Add Effect Button (opens searchable list every click)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                contentColor = MaterialTheme.colorScheme.onSurface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.8f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = { if (repeatCount > 1) repeatCount-- },
                        enabled = repeatCount > 1,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("composer_repeat_minus_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Remove,
                            contentDescription = "کاهش تکرار",
                            tint = if (repeatCount > 1) MaterialTheme.colorScheme.onSurface
                            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Repeat,
                            contentDescription = null,
                            tint = LedAmber,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "تکرار: $repeatCount×",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = LedAmber
                        )
                    }

                    IconButton(
                        onClick = { if (repeatCount < 20) repeatCount++ },
                        enabled = repeatCount < 20,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("composer_repeat_plus_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "افزایش تکرار",
                            tint = if (repeatCount < 20) MaterialTheme.colorScheme.onSurface
                            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                        )
                    }
                }
            }

            Button(
                onClick = { showPickerDialog = true },
                enabled = availableEffects.isNotEmpty(),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("composer_add_button"),
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("افزودن افکت", fontWeight = FontWeight.Bold)
            }
        }

        if (composerItems.isEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "تعداد تکرار را تنظیم کنید و «افزودن افکت» را بزنید تا از لیست افکت‌ها انتخاب و ترکیب خود را بسازید.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Spacer(modifier = Modifier.height(10.dp))

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                composerItems.forEachIndexed { index, item ->
                    SequenceItemRow(
                        index = index,
                        item = item,
                        canMoveUp = index > 0,
                        canMoveDown = index < composerItems.lastIndex,
                        onDecreaseRepeat = { onUpdateItemRepeat(item.uid, -1) },
                        onIncreaseRepeat = { onUpdateItemRepeat(item.uid, +1) },
                        onCycleSpeed = { onCycleItemSpeed(item.uid) },
                        onMoveUp = { onMoveItem(index, -1) },
                        onMoveDown = { onMoveItem(index, +1) },
                        onRemove = { onRemoveItem(item.uid) }
                    )
                }
            }

            if (previewSteps.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                MiniTimelineStrip(steps = previewSteps, maxSegments = 42)
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onTogglePlay,
                    modifier = Modifier
                        .weight(1.25f)
                        .minimumInteractiveComponentSize()
                        .testTag("composer_play_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isPlayingComposer) LedAmber else MaterialTheme.colorScheme.primary,
                        contentColor = if (isPlayingComposer) Color(0xFF1F1200) else MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Icon(
                        imageVector = if (isPlayingComposer) Icons.Default.Stop else Icons.Default.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isPlayingComposer) "توقف ترکیب" else "اجرای ترکیب",
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedButton(
                    onClick = { showSaveDialog = true },
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("composer_save_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, LedCyan.copy(alpha = 0.65f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = LedCyan)
                ) {
                    Icon(
                        imageVector = Icons.Default.Save,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("ذخیره افکت", fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (showPickerDialog) {
        EffectPickerDialog(
            effects = availableEffects,
            repeatCount = repeatCount,
            onRepeatChange = { repeatCount = it },
            onSelect = { fx ->
                onAddItem(fx, repeatCount)
                showPickerDialog = false
            },
            onDismiss = { showPickerDialog = false }
        )
    }

    if (showSaveDialog) {
        SaveComposedEffectDialog(
            suggestedName = composerItems.firstOrNull()?.effect?.name?.let { "$it ترکیبی" } ?: "ترکیب من",
            onConfirm = { name ->
                val saved = onSaveComposed(name)
                if (saved) showSaveDialog = false
                saved
            },
            onDismiss = { showSaveDialog = false }
        )
    }
}

@Composable
private fun SequenceItemRow(
    index: Int,
    item: EffectSequenceItem,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onDecreaseRepeat: () -> Unit,
    onIncreaseRepeat: () -> Unit,
    onCycleSpeed: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemove: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 4.dp)
        ) {
            // Top row: step badge, name/summary, delete button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(LedCyan.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${index + 1}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = LedCyan
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.effect.name,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${item.safeRepeat} بار تکرار · ${formatDurationCompact(item.totalDurationMs)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = onRemove,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("composer_item_remove_$index")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "حذف از ترکیب",
                        tint = StatusOffline,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Bottom row: speed chip, repeat stepper, reorder arrows (all spacious touch targets)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ItemSpeedCycleChip(
                        speed = item.safeSpeed,
                        onClick = onCycleSpeed,
                        modifier = Modifier.testTag("composer_item_speed_$index")
                    )

                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = onDecreaseRepeat,
                                enabled = item.safeRepeat > 1,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("composer_item_repeat_minus_$index")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Remove,
                                    contentDescription = "کم کردن تکرار",
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Text(
                                text = "${item.safeRepeat}×",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = LedAmber
                            )
                            IconButton(
                                onClick = onIncreaseRepeat,
                                enabled = item.safeRepeat < 20,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("composer_item_repeat_plus_$index")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "زیاد کردن تکرار",
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                if (canMoveUp || canMoveDown) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onMoveUp,
                            enabled = canMoveUp,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.Default.ArrowUpward,
                                contentDescription = "انتقال به بالا",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(
                            onClick = onMoveDown,
                            enabled = canMoveDown,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.Default.ArrowDownward,
                                contentDescription = "انتقال به پایین",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ItemSpeedCycleChip(
    speed: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val label = EffectSequenceItem.formatSpeedLabel(speed)
    val accentColor = when {
        speed < 0.75f -> MaterialTheme.colorScheme.tertiary
        speed < 1.25f -> MaterialTheme.colorScheme.onSurfaceVariant
        speed < 1.75f -> LedCyan
        else -> LedAmber
    }
    val isDefault = speed in 0.95f..1.05f
    val targetBg = if (isDefault) {
        MaterialTheme.colorScheme.surface.copy(alpha = 0.6f)
    } else {
        accentColor.copy(alpha = 0.18f)
    }
    val targetBorder = if (isDefault) {
        MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
    } else {
        accentColor.copy(alpha = 0.75f)
    }
    val bgColor by animateColorAsState(
        targetValue = targetBg,
        animationSpec = tween(160),
        label = "itemSpeedBg"
    )
    val borderColor by animateColorAsState(
        targetValue = targetBorder,
        animationSpec = tween(160),
        label = "itemSpeedBorder"
    )
    val textColor by animateColorAsState(
        targetValue = accentColor,
        animationSpec = tween(160),
        label = "itemSpeedText"
    )

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Surface(
            modifier = modifier
                .minimumInteractiveComponentSize()
                .widthIn(min = 44.dp)
                .height(30.dp)
                .clip(RoundedCornerShape(99.dp))
                .clickable(onClick = onClick)
                .semantics {
                    contentDescription = "سرعت $label، برای تغییر لمس کنید"
                },
            shape = RoundedCornerShape(99.dp),
            color = bgColor,
            border = BorderStroke(1.dp, borderColor)
        ) {
            Box(
                modifier = Modifier.padding(horizontal = 7.dp),
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = label,
                    transitionSpec = {
                        (fadeIn(tween(130)) + scaleIn(initialScale = 0.78f, animationSpec = tween(130)))
                            .togetherWith(
                                fadeOut(tween(100)) + scaleOut(targetScale = 0.78f, animationSpec = tween(100))
                            )
                    },
                    label = "itemSpeedLabel"
                ) { targetLabel ->
                    Text(
                        text = targetLabel,
                        fontSize = 10.5.sp,
                        lineHeight = 12.sp,
                        fontWeight = if (isDefault) FontWeight.SemiBold else FontWeight.ExtraBold,
                        color = textColor,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun EffectPickerDialog(
    effects: List<LightEffect>,
    repeatCount: Int,
    onRepeatChange: (Int) -> Unit,
    onSelect: (LightEffect) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("همه") }
    val categories = remember(effects) {
        listOf("همه") + effects.map { it.category }.distinct()
    }
    val normalizedQuery = normalizeComposerSearch(query)
    val filtered = remember(effects, normalizedQuery, selectedCategory) {
        effects.filter { fx ->
            val matchCat = selectedCategory == "همه" || fx.category == selectedCategory
            val matchQuery = normalizedQuery.isEmpty() ||
                normalizeComposerSearch(fx.name).contains(normalizedQuery) ||
                normalizeComposerSearch(fx.category).contains(normalizedQuery) ||
                (fx.subtitle != null && normalizeComposerSearch(fx.subtitle).contains(normalizedQuery))
            matchCat && matchQuery
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "افزودن افکت به ترکیب",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = LedCyan.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = "${filtered.size} افکت",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = LedCyan,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("جست‌وجوی نام افکت…") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(
                                onClick = { query = "" },
                                modifier = Modifier.testTag("composer_picker_clear_search")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "پاک کردن جست‌وجو"
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("composer_picker_search_input")
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Category filter pills
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    categories.forEach { category ->
                        val isSelected = selectedCategory == category
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(99.dp))
                                .clickable { selectedCategory = category },
                            shape = RoundedCornerShape(99.dp),
                            color = if (isSelected) LedCyan.copy(alpha = 0.18f)
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) LedCyan.copy(alpha = 0.7f)
                                else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                            )
                        ) {
                            Text(
                                text = category,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) LedCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Compact Repeat Count Stepper inside picker
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Repeat,
                                contentDescription = null,
                                tint = LedAmber,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "تعداد تکرار:",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { if (repeatCount > 1) onRepeatChange(repeatCount - 1) },
                                enabled = repeatCount > 1,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Remove,
                                    contentDescription = "کاهش تکرار",
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Text(
                                text = "${repeatCount}×",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = LedAmber
                            )
                            IconButton(
                                onClick = { if (repeatCount < 20) onRepeatChange(repeatCount + 1) },
                                enabled = repeatCount < 20,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "افزایش تکرار",
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (filtered.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = LedCyan,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "افکتی با این مشخصات پیدا نشد",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        TextButton(
                            onClick = {
                                query = ""
                                selectedCategory = "همه"
                            }
                        ) {
                            Text("نمایش همه افکت‌ها")
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 310.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(filtered, key = { "${it.isPreset}_${it.id}_${it.name}" }) { fx ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onSelect(fx) }
                                    .testTag("composer_picker_item_${fx.name}"),
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                contentColor = MaterialTheme.colorScheme.onSurface,
                                border = BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                                )
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = fx.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${fx.category} · ${fx.steps.size} مرحله · ${formatDurationCompact(fx.totalDurationMs)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(LedCyan.copy(alpha = 0.16f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Add,
                                                contentDescription = "افزودن ${fx.name}",
                                                tint = LedCyan,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    MiniTimelineStrip(steps = fx.steps)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("بستن")
            }
        }
    )
}

@Composable
private fun SaveComposedEffectDialog(
    suggestedName: String,
    onConfirm: (String) -> Boolean,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(suggestedName) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ذخیره افکت ترکیبی") },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        errorMsg = null
                    },
                    label = { Text("نام افکت") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorMsg != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = errorMsg ?: "",
                        style = MaterialTheme.typography.labelSmall,
                        color = StatusOffline
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val clean = name.trim()
                    if (clean.isEmpty()) {
                        errorMsg = "لطفاً یک نام وارد کنید"
                    } else if (!onConfirm(clean)) {
                        errorMsg = "این نام قبلاً استفاده شده است"
                    }
                }
            ) {
                Text("ذخیره")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("انصراف")
            }
        }
    )
}
