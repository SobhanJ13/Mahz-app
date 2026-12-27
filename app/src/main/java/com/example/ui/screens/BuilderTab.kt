package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timeline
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.EffectStep
import com.example.ui.BuilderState
import com.example.ui.components.CockpitCard
import com.example.ui.components.CockpitSectionTitle
import com.example.ui.theme.LedAmber
import com.example.ui.theme.LedCyan
import com.example.ui.theme.StatusOffline

@Composable
fun BuilderTab(
    builder: BuilderState,
    ch0Name: String,
    ch1Name: String,
    onNameChange: (String) -> Unit,
    onToggleStepChannel: (Int, Int) -> Unit,
    onUpdateDuration: (Int, Int) -> Unit,
    onAddStep: () -> Unit,
    onDuplicateStep: (Int) -> Unit,
    onRemoveStep: (Int) -> Unit,
    onClearSteps: () -> Unit,
    onTogglePreview: () -> Unit,
    onSaveEffect: () -> Unit
) {
    val totalMs = builder.steps.sumOf { it.clampedDuration() }
    val hasSteps = builder.steps.isNotEmpty()
    var showClearConfirmDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            CockpitCard(contentPadding = 14.dp) {
                OutlinedTextField(
                    value = builder.effectName,
                    onValueChange = onNameChange,
                    label = { Text("نام افکت") },
                    placeholder = { Text("مثلاً رقص نور اسپرت") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("builder_name_input")
                )

                Spacer(modifier = Modifier.height(12.dp))

                CockpitSectionTitle(
                    title = "نوار زمان افکت",
                    icon = Icons.Default.Timeline,
                    tint = LedCyan,
                    trailing = {
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = LedCyan.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = "${builder.steps.size} مرحله · ${totalMs}ms",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = LedCyan,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                    }
                )
                Spacer(modifier = Modifier.height(8.dp))
                MiniTimelineStrip(steps = builder.steps)
            }
        }

        // Column headers
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Spacer(modifier = Modifier.width(26.dp))
                Text(
                    text = ch1Name,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = LedAmber,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = ch0Name,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = LedCyan,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "زمان (ms)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.width(84.dp)
                )
                Spacer(modifier = Modifier.width(64.dp))
            }
        }

        itemsIndexed(builder.steps) { index, step ->
            BuilderStepRow(
                index = index,
                step = step,
                canDelete = builder.steps.size > 1,
                onToggleCh0 = { onToggleStepChannel(index, 0) },
                onToggleCh1 = { onToggleStepChannel(index, 1) },
                onDurationChange = { onUpdateDuration(index, it) },
                onDuplicate = { onDuplicateStep(index) },
                onDelete = { onRemoveStep(index) }
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onAddStep,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("add_step_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, LedCyan.copy(alpha = 0.5f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = LedCyan)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("افزودن ردیف جدید", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = { showClearConfirmDialog = true },
                    enabled = hasSteps,
                    modifier = Modifier
                        .height(48.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("delete_all_steps_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(
                        1.dp,
                        if (hasSteps) StatusOffline.copy(alpha = 0.55f)
                        else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f)
                    ),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = StatusOffline,
                        disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = null,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("حذف همه", fontWeight = FontWeight.Bold)
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onTogglePreview,
                    enabled = hasSteps || builder.isPreviewing,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("preview_effect_button"),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(
                        1.2.dp,
                        when {
                            builder.isPreviewing -> LedAmber
                            hasSteps -> MaterialTheme.colorScheme.outline
                            else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                        }
                    ),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (builder.isPreviewing) LedAmber.copy(alpha = 0.14f) else Color.Transparent,
                        contentColor = if (builder.isPreviewing) LedAmber else MaterialTheme.colorScheme.onSurface
                    )
                ) {
                    Icon(
                        imageVector = if (builder.isPreviewing) Icons.Default.Stop else Icons.Default.PlayArrow,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (builder.isPreviewing) "توقف پیش‌نمایش" else "پیش‌نمایش", fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = onSaveEffect,
                    enabled = hasSteps,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("save_effect_button"),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Default.Save, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("ذخیره افکت", fontWeight = FontWeight.Bold)
                }
            }
        }

        if (!builder.statusMessage.isNullOrBlank()) {
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = LedAmber.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, LedAmber.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = builder.statusMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = LedAmber,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(14.dp)) }
    }

    if (showClearConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showClearConfirmDialog = false },
            title = { Text("همه ردیف‌ها حذف شوند؟") },
            confirmButton = {
                Button(
                    onClick = {
                        onClearSteps()
                        showClearConfirmDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusOffline),
                    modifier = Modifier.testTag("confirm_delete_all_steps_button")
                ) {
                    Text("حذف")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showClearConfirmDialog = false },
                    modifier = Modifier.testTag("cancel_delete_all_steps_button")
                ) {
                    Text("انصراف")
                }
            }
        )
    }
}

@Composable
private fun BuilderStepRow(
    index: Int,
    step: EffectStep,
    canDelete: Boolean,
    onToggleCh0: () -> Unit,
    onToggleCh1: () -> Unit,
    onDurationChange: (Int) -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit
) {
    var durText by remember(index, step.durationMs) { mutableStateOf(step.durationMs.toString()) }

    CockpitCard(
        shape = RoundedCornerShape(16.dp),
        contentPadding = 10.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "${index + 1}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            ChannelToggleChip(
                isOn = step.ch1,
                accent = LedAmber,
                modifier = Modifier
                    .weight(1f)
                    .testTag("step_${index}_ch1"),
                onClick = onToggleCh1
            )
            ChannelToggleChip(
                isOn = step.ch0,
                accent = LedCyan,
                modifier = Modifier
                    .weight(1f)
                    .testTag("step_${index}_ch0"),
                onClick = onToggleCh0
            )

            OutlinedTextField(
                value = durText,
                onValueChange = { raw ->
                    durText = raw.filter { it.isDigit() }.take(5)
                    durText.toIntOrNull()?.let { onDurationChange(it) }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier
                    .width(84.dp)
                    .testTag("step_${index}_dur")
            )

            IconButton(
                onClick = onDuplicate,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.ContentCopy,
                    contentDescription = "تکرار ردیف",
                    modifier = Modifier.size(17.dp)
                )
            }

            IconButton(
                onClick = onDelete,
                enabled = canDelete,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.DeleteOutline,
                    contentDescription = "حذف ردیف",
                    tint = if (canDelete) StatusOffline else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f),
                    modifier = Modifier.size(19.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(50, 100, 250, 500, 1000).forEach { ms ->
                val selected = step.durationMs == ms
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(99.dp))
                        .background(
                            if (selected) LedCyan.copy(alpha = 0.2f)
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                        )
                        .clickable {
                            durText = ms.toString()
                            onDurationChange(ms)
                        }
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "${ms}ms",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        color = if (selected) LedCyan else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun ChannelToggleChip(
    isOn: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val bg by animateColorAsState(
        targetValue = if (isOn) accent.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        animationSpec = tween(120),
        label = "chipBg"
    )
    val border by animateColorAsState(
        targetValue = if (isOn) accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.7f),
        animationSpec = tween(120),
        label = "chipBorder"
    )

    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = bg,
        border = BorderStroke(1.2.dp, border)
    ) {
        Row(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(if (isOn) accent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f))
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = if (isOn) "روشن" else "خاموش",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = if (isOn) accent else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
