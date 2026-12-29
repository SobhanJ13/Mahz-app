package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.EffectSequenceItem
import com.example.model.EffectsLayoutStyle
import com.example.model.LightEffect
import com.example.ui.screens.MiniTimelineStrip
import com.example.ui.theme.LedAmber
import com.example.ui.theme.LedCyan
import com.example.ui.theme.LocalCockpitTokens
import com.example.ui.theme.StatusOffline
import kotlin.math.abs

/**
 * Miniature wireframe preview drawn for each layout option in Settings -> سبک چیدمان افکت‌ها.
 */
@Composable
fun EffectsLayoutPreviewGraphic(
    style: EffectsLayoutStyle,
    selected: Boolean,
    modifier: Modifier = Modifier
) {
    val primary = if (selected) LedCyan else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
    val accent = if (selected) LedAmber else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
    val blockBg = if (selected) {
        LedCyan.copy(alpha = 0.16f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
    }
    val lineColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (selected) 0.55f else 0.35f)

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val pad = 4.dp.toPx()
        val innerW = w - pad * 2f
        val innerH = h - pad * 2f

        when (style) {
            EffectsLayoutStyle.DETAILED_LIST -> {
                val gap = 4.dp.toPx()
                val cardH = (innerH - gap) / 2f
                for (row in 0..1) {
                    val y = pad + row * (cardH + gap)
                    drawRoundRect(
                        color = blockBg,
                        topLeft = Offset(pad, y),
                        size = Size(innerW, cardH),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                    // Play dot on right (RTL start)
                    val dotR = (cardH * 0.2f).coerceAtMost(4.5.dp.toPx())
                    drawCircle(
                        color = if (row == 0) accent else primary,
                        radius = dotR,
                        center = Offset(w - pad - dotR - 4.dp.toPx(), y + cardH * 0.38f)
                    )
                    // Title line
                    drawRoundRect(
                        color = lineColor,
                        topLeft = Offset(pad + 6.dp.toPx(), y + cardH * 0.26f),
                        size = Size(innerW * 0.48f, 2.5.dp.toPx()),
                        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                    )
                    // Bottom segmented color bar
                    val barY = y + cardH - 5.dp.toPx()
                    val segGap = 1.5.dp.toPx()
                    val segW = (innerW - 10.dp.toPx() - segGap * 3) / 4f
                    for (s in 0..3) {
                        val c = when (s % 3) {
                            0 -> primary
                            1 -> accent
                            else -> Color(0xFF93E5FF).copy(alpha = if (selected) 0.85f else 0.4f)
                        }
                        drawRoundRect(
                            color = c,
                            topLeft = Offset(pad + 5.dp.toPx() + s * (segW + segGap), barY),
                            size = Size(segW, 2.5.dp.toPx()),
                            cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx())
                        )
                    }
                }
            }

            EffectsLayoutStyle.CERAMIC_TILES -> {
                val gap = 4.dp.toPx()
                val tileW = (innerW - gap) / 2f
                val tileH = (innerH - gap) / 2f
                for (r in 0..1) {
                    for (c in 0..1) {
                        val x = pad + c * (tileW + gap)
                        val y = pad + r * (tileH + gap)
                        drawRoundRect(
                            color = blockBg,
                            topLeft = Offset(x, y),
                            size = Size(tileW, tileH),
                            cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                        )
                        drawCircle(
                            color = if (r == 0 && c == 1) accent else primary,
                            radius = (minOf(tileW, tileH) * 0.16f).coerceAtMost(4.dp.toPx()),
                            center = Offset(x + tileW / 2f, y + tileH * 0.42f)
                        )
                        drawRoundRect(
                            color = lineColor,
                            topLeft = Offset(x + tileW * 0.22f, y + tileH * 0.72f),
                            size = Size(tileW * 0.56f, 2.dp.toPx()),
                            cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx())
                        )
                    }
                }
            }

            EffectsLayoutStyle.COMPACT_ROWS -> {
                val gap = 3.dp.toPx()
                val rowH = (innerH - gap * 2f) / 3f
                for (r in 0..2) {
                    val y = pad + r * (rowH + gap)
                    drawRoundRect(
                        color = blockBg,
                        topLeft = Offset(pad, y),
                        size = Size(innerW, rowH),
                        cornerRadius = CornerRadius(3.5.dp.toPx(), 3.5.dp.toPx())
                    )
                    drawCircle(
                        color = if (r == 0) accent else primary,
                        radius = (rowH * 0.24f).coerceAtMost(3.dp.toPx()),
                        center = Offset(w - pad - 6.dp.toPx(), y + rowH / 2f)
                    )
                    drawRoundRect(
                        color = lineColor,
                        topLeft = Offset(pad + 16.dp.toPx(), y + rowH / 2f - 1.25.dp.toPx()),
                        size = Size(innerW * 0.44f, 2.5.dp.toPx()),
                        cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx())
                    )
                    drawRoundRect(
                        color = if (r == 1) accent else primary,
                        topLeft = Offset(pad + 4.dp.toPx(), y + rowH / 2f - 1.25.dp.toPx()),
                        size = Size(9.dp.toPx(), 2.5.dp.toPx()),
                        cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx())
                    )
                }
            }

            EffectsLayoutStyle.GRID_3COL -> {
                val gap = 3.dp.toPx()
                val tileW = (innerW - gap * 2f) / 3f
                val tileH = (innerH - gap) / 2f
                for (r in 0..1) {
                    for (c in 0..2) {
                        val x = pad + c * (tileW + gap)
                        val y = pad + r * (tileH + gap)
                        drawRoundRect(
                            color = blockBg,
                            topLeft = Offset(x, y),
                            size = Size(tileW, tileH),
                            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                        )
                        drawCircle(
                            color = if (r == 0 && c == 2) accent else primary,
                            radius = 2.dp.toPx(),
                            center = Offset(x + tileW - 4.5.dp.toPx(), y + 4.5.dp.toPx())
                        )
                        drawRoundRect(
                            color = if ((r + c) % 2 == 0) primary else accent,
                            topLeft = Offset(x + 3.dp.toPx(), y + tileH - 4.5.dp.toPx()),
                            size = Size(tileW - 6.dp.toPx(), 2.dp.toPx()),
                            cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx())
                        )
                    }
                }
            }
        }
    }
}

/**
 * Square glazed "سرامیکی" ceramic tile (2-column grid).
 */
@Composable
fun EffectCeramicTile(
    effect: LightEffect,
    isActive: Boolean,
    speedMultiplier: Float,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val tokens = LocalCockpitTokens.current
    val accent = LedAmber
    val isSpeedCustom = abs(speedMultiplier - 1.0f) >= 0.01f
    val speedLabel = EffectSequenceItem.formatSpeedLabel(speedMultiplier)
    val scaledDurationMs = remember(effect.steps, speedMultiplier) {
        effect.steps.sumOf { it.scaledDurationMs(speedMultiplier) }
    }
    val borderColor by animateColorAsState(
        targetValue = if (isActive) accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.72f),
        animationSpec = tween(180),
        label = "ceramicBorder"
    )
    val bgBrush = remember(isActive, tokens.cardGlassTop, tokens.cardGlassBottom) {
        if (isActive) {
            Brush.linearGradient(
                listOf(
                    accent.copy(alpha = 0.28f),
                    tokens.cardGlassTop,
                    accent.copy(alpha = 0.12f)
                )
            )
        } else {
            Brush.linearGradient(
                listOf(
                    tokens.cardGlassTop.copy(alpha = 0.96f),
                    tokens.cardGlassBottom
                )
            )
        }
    }

    Surface(
        modifier = modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onToggle)
            .testTag("effect_card_${effect.name}"),
        shape = RoundedCornerShape(22.dp),
        color = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(if (isActive) 1.6.dp else 1.dp, borderColor),
        tonalElevation = if (isActive) 5.dp else 2.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(bgBrush)
        ) {
            // Top-start badge: active pulse or category label
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(
                        start = 12.dp,
                        top = 13.dp,
                        end = if (onDelete != null) 96.dp else 48.dp
                    )
            ) {
                if (isActive) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        PulsingDot(color = accent, animate = true, size = 6.dp)
                        Text(
                            text = "فعال",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = accent,
                            maxLines = 1
                        )
                    }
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

            // Top-end edit/delete actions with full 48.dp touch targets
            Row(
                modifier = Modifier.align(Alignment.TopEnd),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.testTag("edit_effect_${effect.name}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "ویرایش در سازنده",
                        tint = if (isActive) LedCyan.copy(alpha = 0.35f) else LedCyan,
                        modifier = Modifier.size(17.dp)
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
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }

            // Center orb + bottom info stack
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 10.dp, end = 10.dp, top = 36.dp, bottom = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(
                            if (isActive) accent else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.88f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isActive) Icons.Default.Stop else Icons.Default.PlayArrow,
                        contentDescription = if (isActive) "توقف" else "اجرا",
                        tint = if (isActive) Color(0xFF140E04) else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = effect.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "${effect.steps.size}م · ${scaledDurationMs}ms",
                            fontSize = 10.5.sp,
                            color = if (isSpeedCustom) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (isSpeedCustom) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = speedLabel,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = accent,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(1.dp))

                    MiniTimelineStrip(
                        steps = effect.steps,
                        maxSegments = 16,
                        modifier = Modifier
                            .padding(horizontal = 2.dp)
                            .height(6.dp)
                    )
                }
            }
        }
    }
}

/**
 * Compact single-line cockpit row for fast vertical scanning.
 */
@Composable
fun EffectCompactRow(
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
    val speedLabel = EffectSequenceItem.formatSpeedLabel(speedMultiplier)
    val scaledDurationMs = remember(effect.steps, speedMultiplier) {
        effect.steps.sumOf { it.scaledDurationMs(speedMultiplier) }
    }
    val borderColor = if (isActive) accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
    val bgBrush = remember(isActive, tokens.cardGlassTop, tokens.cardGlassBottom) {
        if (isActive) {
            Brush.horizontalGradient(listOf(accent.copy(alpha = 0.18f), tokens.cardGlassBottom))
        } else {
            Brush.verticalGradient(listOf(tokens.cardGlassTop, tokens.cardGlassBottom))
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onToggle)
            .testTag("effect_card_${effect.name}"),
        shape = RoundedCornerShape(14.dp),
        color = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(if (isActive) 1.4.dp else 1.dp, borderColor),
        tonalElevation = if (isActive) 3.dp else 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(bgBrush)
                .padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(if (isActive) accent else MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isActive) Icons.Default.Stop else Icons.Default.PlayArrow,
                    contentDescription = if (isActive) "توقف" else "اجرا",
                    tint = if (isActive) Color(0xFF140E04) else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(18.dp)
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = effect.name,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isActive) {
                        PulsingDot(color = accent, animate = true, size = 6.dp)
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "${effect.steps.size}م · ${scaledDurationMs}ms",
                        fontSize = 11.sp,
                        color = if (isSpeedCustom) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                    MiniTimelineStrip(
                        steps = effect.steps,
                        maxSegments = 14,
                        modifier = Modifier
                            .weight(1f)
                            .height(5.dp)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(99.dp))
                    .clickable(onClick = onCycleSpeed)
                    .semantics { contentDescription = "سرعت افکت $speedLabel" }
                    .testTag("speed_effect_${effect.name}"),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = if (isSpeedCustom) accent.copy(alpha = 0.2f)
                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    border = BorderStroke(
                        1.dp,
                        if (isSpeedCustom) accent.copy(alpha = 0.7f)
                        else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                    )
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = speedLabel,
                            fontSize = 11.sp,
                            fontWeight = if (isSpeedCustom) FontWeight.Bold else FontWeight.SemiBold,
                            color = if (isSpeedCustom) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            IconButton(
                onClick = onEdit,
                modifier = Modifier.testTag("edit_effect_${effect.name}")
            ) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = "ویرایش در سازنده",
                    tint = if (isActive) LedCyan.copy(alpha = 0.35f) else LedCyan,
                    modifier = Modifier.size(18.dp)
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
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

/**
 * High-density 3-column launchpad mosaic tile for rapid one-handed triggering.
 */
@Composable
fun EffectMosaicTile(
    effect: LightEffect,
    isActive: Boolean,
    speedMultiplier: Float,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalCockpitTokens.current
    val accent = LedAmber
    val isSpeedCustom = abs(speedMultiplier - 1.0f) >= 0.01f
    val scaledDurationMs = remember(effect.steps, speedMultiplier) {
        effect.steps.sumOf { it.scaledDurationMs(speedMultiplier) }
    }
    val borderColor by animateColorAsState(
        targetValue = if (isActive) accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.65f),
        animationSpec = tween(160),
        label = "mosaicBorder"
    )
    val bgBrush = remember(isActive, tokens.cardGlassTop, tokens.cardGlassBottom) {
        if (isActive) {
            Brush.verticalGradient(listOf(accent.copy(alpha = 0.28f), tokens.cardGlassBottom))
        } else {
            Brush.verticalGradient(listOf(tokens.cardGlassTop, tokens.cardGlassBottom))
        }
    }

    Surface(
        modifier = modifier
            .aspectRatio(0.95f)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onToggle)
            .testTag("effect_card_${effect.name}"),
        shape = RoundedCornerShape(16.dp),
        color = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(if (isActive) 1.5.dp else 1.dp, borderColor),
        tonalElevation = if (isActive) 4.dp else 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(bgBrush)
                .padding(horizontal = 8.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (isActive) {
                    PulsingDot(color = accent, animate = true, size = 7.dp)
                } else {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(LedCyan.copy(alpha = 0.6f))
                    )
                }
                Text(
                    text = if (isSpeedCustom) EffectSequenceItem.formatSpeedLabel(speedMultiplier)
                    else "${effect.steps.size}م",
                    fontSize = 10.sp,
                    fontWeight = if (isSpeedCustom) FontWeight.Bold else FontWeight.Medium,
                    color = if (isSpeedCustom || isActive) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }

            Text(
                text = effect.name,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                lineHeight = 16.sp
            )

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "${scaledDurationMs}ms",
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
                MiniTimelineStrip(
                    steps = effect.steps,
                    maxSegments = 10,
                    modifier = Modifier.height(5.dp)
                )
            }
        }
    }
}
