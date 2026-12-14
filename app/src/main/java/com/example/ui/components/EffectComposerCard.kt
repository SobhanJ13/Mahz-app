package com.example.ui.components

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesomeMotion
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.KeyboardArrowDown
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
    onMoveItem: (Int, Int) -> Unit,
    onRemoveItem: (Long) -> Unit,
    onClearAll: () -> Unit,
    onTogglePlay: () -> Unit,
    onSaveComposed: (String) -> Boolean
) {
    var selectedEffect by remember(availableEffects) {
        mutableStateOf(availableEffects.firstOrNull())
    }
    var repeatCount by remember { mutableIntStateOf(2) }
    var showPickerDialog by remember { mutableStateOf(false) }
    var showSaveDialog by remember { mutableStateOf(false) }

    val activePickedEffect = remember(selectedEffect, availableEffects) {
        val current = selectedEffect
        if (current != null && availableEffects.any { it.name == current.name }) current
        else availableEffects.firstOrNull()
    }

    val totalSequenceMs = remember(composerItems) {
        composerItems.sumOf { it.totalDurationMs }
    }
    val previewSteps = remember(composerItems) {
        composerItems.flatMap { item ->
            List(item.safeRepeat) { item.effect.steps }.flatten()
        }
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (isPlayingComposer) 1.5.dp else 1.dp,
            color = if (isPlayingComposer) LedAmber else MaterialTheme.colorScheme.outline
        )
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesomeMotion,
                        contentDescription = null,
                        tint = LedCyan,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "ساخت افکت ترکیبی",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (composerItems.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = LedCyan.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = "${composerItems.size} بخش · ${formatDurationCompact(totalSequenceMs)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = LedCyan,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        IconButton(
                            onClick = onClearAll,
                            modifier = Modifier
                                .size(34.dp)
                                .testTag("composer_clear_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteSweep,
                                contentDescription = "پاک کردن ترکیب",
                                tint = StatusOffline,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    } else {
                        Text(
                            text = "انتخاب + تکرار",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Effect Picker Selector
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(enabled = availableEffects.isNotEmpty()) { showPickerDialog = true }
                    .testTag("composer_pick_effect_button"),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, LedCyan.copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "افکت انتخابی",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = activePickedEffect?.name ?: "افکتی موجود نیست",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (activePickedEffect != null) {
                            Text(
                                text = formatDurationCompact(activePickedEffect.totalDurationMs),
                                style = MaterialTheme.typography.labelSmall,
                                color = LedCyan
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = "انتخاب افکت",
                            tint = LedCyan
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Repeat Count Stepper + Add Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 2.dp),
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
                    onClick = {
                        activePickedEffect?.let { fx ->
                            onAddItem(fx, repeatCount)
                        }
                    },
                    enabled = activePickedEffect != null,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("composer_add_button"),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("افزودن", fontWeight = FontWeight.Bold)
                }
            }

            if (composerItems.isEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "افکت و تعداد تکرار را انتخاب و «افزودن» را بزنید تا افکت‌های دلخواه پشت‌سرهم ساخته و اجرا شوند.",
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
                            onMoveUp = { onMoveItem(index, -1) },
                            onMoveDown = { onMoveItem(index, +1) },
                            onRemove = { onRemoveItem(item.uid) }
                        )
                    }
                }

                if (previewSteps.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    MiniTimelineStrip(steps = previewSteps, maxSegments = 42)
                }

                Spacer(modifier = Modifier.height(10.dp))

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
                        shape = RoundedCornerShape(12.dp),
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
                        shape = RoundedCornerShape(12.dp),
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
    }

    if (showPickerDialog) {
        EffectPickerDialog(
            effects = availableEffects,
            selectedName = activePickedEffect?.name,
            onSelect = { fx ->
                selectedEffect = fx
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
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemove: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.52f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(22.dp)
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
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Inline Repeat Adjuster
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                IconButton(
                    onClick = onDecreaseRepeat,
                    enabled = item.safeRepeat > 1,
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Remove,
                        contentDescription = "کم کردن تکرار",
                        modifier = Modifier.size(15.dp)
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
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "زیاد کردن تکرار",
                        modifier = Modifier.size(15.dp)
                    )
                }
            }

            if (canMoveUp || canMoveDown) {
                IconButton(
                    onClick = onMoveUp,
                    enabled = canMoveUp,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ArrowUpward,
                        contentDescription = "انتقال به بالا",
                        modifier = Modifier.size(15.dp)
                    )
                }
                IconButton(
                    onClick = onMoveDown,
                    enabled = canMoveDown,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ArrowDownward,
                        contentDescription = "انتقال به پایین",
                        modifier = Modifier.size(15.dp)
                    )
                }
            }

            IconButton(
                onClick = onRemove,
                modifier = Modifier.size(30.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "حذف از ترکیب",
                    tint = StatusOffline,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun EffectPickerDialog(
    effects: List<LightEffect>,
    selectedName: String?,
    onSelect: (LightEffect) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val normalizedQuery = normalizeComposerSearch(query)
    val filtered = remember(effects, normalizedQuery) {
        if (normalizedQuery.isEmpty()) effects
        else effects.filter {
            normalizeComposerSearch(it.name).contains(normalizedQuery) ||
                normalizeComposerSearch(it.category).contains(normalizedQuery)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("انتخاب افکت برای ترکیب") },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("جست‌وجوی نام افکت…") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(filtered, key = { "${it.isPreset}_${it.id}_${it.name}" }) { fx ->
                        val isSelected = fx.name == selectedName
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelect(fx) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) LedCyan.copy(alpha = 0.16f)
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) LedCyan else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                            )
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = fx.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "${fx.steps.size} مرحله · ${formatDurationCompact(fx.totalDurationMs)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSelected) LedCyan else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.height(5.dp))
                                MiniTimelineStrip(steps = fx.steps)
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
