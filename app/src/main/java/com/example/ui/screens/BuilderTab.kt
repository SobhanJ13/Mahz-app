package com.example.ui.screens

import android.content.Intent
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.CompositionLocalProvider
import com.example.model.EffectStep
import com.example.model.LightEffect
import com.example.ui.BuilderState
import com.example.ui.theme.LedAmber
import com.example.ui.theme.LedCyan
import com.example.ui.theme.StatusOffline

@Composable
fun BuilderTab(
    builder: BuilderState,
    ch0Name: String,
    ch1Name: String,
    speedMultiplier: Float,
    onNameChange: (String) -> Unit,
    onToggleStepChannel: (Int, Int) -> Unit,
    onUpdateDuration: (Int, Int) -> Unit,
    onAddStep: () -> Unit,
    onDuplicateStep: (Int) -> Unit,
    onRemoveStep: (Int) -> Unit,
    onTogglePreview: () -> Unit,
    onSaveEffect: () -> Unit,
    onImportCsv: (String) -> Boolean
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var showCsvDialog by remember { mutableStateOf(false) }

    val totalMs = builder.steps.sumOf { it.clampedDuration() }
    val currentCsv = remember(builder.steps, speedMultiplier) {
        LightEffect(name = builder.effectName, steps = builder.steps).toCsv(speedMultiplier)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            OutlinedTextField(
                value = builder.effectName,
                onValueChange = onNameChange,
                label = { Text("نام افکت") },
                placeholder = { Text("مثلاً رقص نور اسپرت") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("builder_name_input")
            )
        }

        // Visual Timeline Summary
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("نوار زمان افکت", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "${builder.steps.size} مرحله · مجموع ${totalMs}ms",
                            style = MaterialTheme.typography.bodyMedium,
                            color = LedCyan
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    MiniTimelineStrip(steps = builder.steps)
                }
            }
        }

        // Column headers
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = ch0Name,
                    style = MaterialTheme.typography.labelMedium,
                    color = LedCyan,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = ch1Name,
                    style = MaterialTheme.typography.labelMedium,
                    color = LedAmber,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "زمان (ms)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.width(86.dp)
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
            OutlinedButton(
                onClick = onAddStep,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("add_step_button"),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("افزودن ردیف جدید")
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onTogglePreview,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("preview_effect_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = if (builder.isPreviewing) LedAmber else MaterialTheme.colorScheme.onSurface
                    )
                ) {
                    Icon(
                        imageVector = if (builder.isPreviewing) Icons.Default.Stop else Icons.Default.PlayArrow,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (builder.isPreviewing) "توقف پیش‌نمایش" else "پیش‌نمایش")
                }

                Button(
                    onClick = onSaveEffect,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("save_effect_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.Save, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("ذخیره افکت")
                }
            }
        }

        item {
            OutlinedButton(
                onClick = { showCsvDialog = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("show_csv_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Default.Code, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("خروجی / ورود CSV")
            }
        }

        if (!builder.statusMessage.isNullOrBlank()) {
            item {
                Text(
                    text = builder.statusMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = LedAmber,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
        }

        item { Spacer(modifier = Modifier.height(14.dp)) }
    }

    if (showCsvDialog) {
        var importMode by remember { mutableStateOf(false) }
        var csvInput by remember { mutableStateOf(currentCsv) }

        AlertDialog(
            onDismissRequest = { showCsvDialog = false },
            title = { Text(if (importMode) "ورود افکت از CSV" else "خروجی CSV کیت") },
            text = {
                Column {
                    if (!importMode) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.background,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = currentCsv,
                                    fontFamily = FontFamily.Monospace,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(currentCsv))
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("کپی")
                            }
                            OutlinedButton(
                                onClick = {
                                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, currentCsv)
                                    }
                                    context.startActivity(Intent.createChooser(sendIntent, "اشتراک‌گذاری CSV افکت"))
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("ارسال")
                            }
                        }
                    } else {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            OutlinedTextField(
                                value = csvInput,
                                onValueChange = { csvInput = it },
                                label = { Text("CSV") },
                                minLines = 5,
                                maxLines = 8,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            },
            confirmButton = {
                if (importMode) {
                    Button(onClick = {
                        if (onImportCsv(csvInput)) {
                            showCsvDialog = false
                        }
                    }) {
                        Text("بارگذاری مراحل")
                    }
                } else {
                    TextButton(onClick = { importMode = true }) {
                        Text("ورود از CSV")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showCsvDialog = false }) {
                    Text("بستن")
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

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ChannelToggleChip(
                    isOn = step.ch0,
                    accent = LedCyan,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("step_${index}_ch0"),
                    onClick = onToggleCh0
                )
                ChannelToggleChip(
                    isOn = step.ch1,
                    accent = LedAmber,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("step_${index}_ch1"),
                    onClick = onToggleCh1
                )

                OutlinedTextField(
                    value = durText,
                    onValueChange = { raw ->
                        durText = raw.filter { it.isDigit() }.take(5)
                        durText.toIntOrNull()?.let { onDurationChange(it) }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .width(86.dp)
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

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(50, 100, 250, 500, 1000).forEach { ms ->
                    val selected = step.durationMs == ms
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (selected) LedCyan.copy(alpha = 0.18f)
                                else MaterialTheme.colorScheme.surfaceVariant
                            )
                            .clickable {
                                durText = ms.toString()
                                onDurationChange(ms)
                            }
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "${ms}ms",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) LedCyan else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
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
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = if (isOn) accent.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, if (isOn) accent else MaterialTheme.colorScheme.outline)
    ) {
        Box(
            modifier = Modifier.padding(vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (isOn) "روشن" else "خاموش",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = if (isOn) accent else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
