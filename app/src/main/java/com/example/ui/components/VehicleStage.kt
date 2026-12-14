package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.model.VehicleType
import com.example.ui.theme.LedAmber
import com.example.ui.theme.LedCyan
import com.example.ui.theme.LocalCockpitTokens

@Composable
fun VehicleStage(
    vehicleType: VehicleType,
    lamp0On: Boolean,
    lamp1On: Boolean,
    ch0Name: String,
    ch1Name: String,
    activeEffectLabel: String? = null,
    onToggleChannel: ((Int) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val ch0Glow by animateFloatAsState(
        targetValue = if (lamp0On) 1f else 0f,
        animationSpec = tween(durationMillis = 65),
        label = "ch0Glow"
    )
    val ch1Glow by animateFloatAsState(
        targetValue = if (lamp1On) 1f else 0f,
        animationSpec = tween(durationMillis = 65),
        label = "ch1Glow"
    )

    val tokens = LocalCockpitTokens.current
    val vehicleStageTag = if (vehicleType == VehicleType.CAR) "عقب پژو ۴۰۵" else "نمای عقب موتور"

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .semantics {
                contentDescription = "پیش‌نمایش زنده چراغ‌های $vehicleStageTag"
            },
        shape = RoundedCornerShape(24.dp),
        color = Color(0xFF070B12),
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.verticalGradient(
                listOf(
                    tokens.rimHighlight,
                    Color(0xFF233047)
                )
            )
        ),
        shadowElevation = 6.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(166.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF0C121E),
                                Color(0xFF05080E)
                            )
                        )
                    )
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawStageGrid()
                    if (vehicleType == VehicleType.CAR) {
                        drawPeugeot405Rear(ch0Glow, ch1Glow)
                    } else {
                        drawMotorcycleRear(ch0Glow, ch1Glow)
                    }
                }

                // Subtle vehicle model tag in top-start corner
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 10.dp, top = 8.dp),
                    shape = RoundedCornerShape(99.dp),
                    color = Color(0xAA101724),
                    border = BorderStroke(1.dp, Color(0xFF28354D))
                ) {
                    Text(
                        text = vehicleStageTag,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFB4C0D4),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                if (!activeEffectLabel.isNullOrBlank()) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(end = 10.dp, top = 8.dp),
                        shape = RoundedCornerShape(99.dp),
                        color = Color(0xBB131926),
                        border = BorderStroke(1.dp, LedAmber.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            PulsingDot(color = LedAmber, animate = true, size = 6.dp)
                            Text(
                                text = activeEffectLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = LedAmber,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Keep spatial Left (ch0) -> Right (ch1) alignment directly beneath left/right lamps
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ChannelStagePill(
                        name = ch0Name,
                        isOn = lamp0On,
                        accent = LedCyan,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("stage_channel_0"),
                        onClick = onToggleChannel?.let { { it(0) } }
                    )
                    ChannelStagePill(
                        name = ch1Name,
                        isOn = lamp1On,
                        accent = LedAmber,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("stage_channel_1"),
                        onClick = onToggleChannel?.let { { it(1) } }
                    )
                }
            }
        }
    }
}

@Composable
private fun ChannelStagePill(
    name: String,
    isOn: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val bg by animateColorAsState(
        targetValue = if (isOn) accent.copy(alpha = 0.18f) else Color(0xFF111826),
        animationSpec = tween(110),
        label = "pillBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isOn) accent else Color(0xFF233047),
        animationSpec = tween(110),
        label = "pillBorder"
    )

    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .border(1.dp, borderColor, RoundedCornerShape(14.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f, fill = false)
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(if (isOn) accent else Color(0xFF3E4B63))
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = name,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isOn) Color.White else Color(0xFFA0ACC0),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Surface(
                shape = RoundedCornerShape(99.dp),
                color = if (isOn) accent.copy(alpha = 0.22f) else Color(0xFF1A2233)
            ) {
                Text(
                    text = if (isOn) "روشن" else "خاموش",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (isOn) accent else Color(0xFF6B7890),
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                )
            }
        }
    }
}

private fun DrawScope.drawStageGrid() {
    val step = size.width / 12f
    val gridColor = Color(0xFF1A2232).copy(alpha = 0.35f)
    var x = step
    while (x < size.width) {
        drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
        x += step
    }
    val horizonY = size.height * 0.82f
    drawLine(
        brush = Brush.horizontalGradient(
            colors = listOf(Color.Transparent, Color(0xFF2D3C54), Color.Transparent)
        ),
        start = Offset(size.width * 0.05f, horizonY),
        end = Offset(size.width * 0.95f, horizonY),
        strokeWidth = 2f
    )
}

private fun DrawScope.drawPeugeot405Rear(ch0Glow: Float, ch1Glow: Float) {
    val w = size.width
    val h = size.height
    val cx = w / 2f

    if (ch0Glow > 0.01f) {
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(LedCyan.copy(alpha = 0.45f * ch0Glow), Color.Transparent),
                center = Offset(cx - w * 0.25f, h * 0.83f),
                radius = w * 0.25f
            ),
            topLeft = Offset(cx - w * 0.48f, h * 0.66f),
            size = Size(w * 0.45f, h * 0.32f)
        )
    }
    if (ch1Glow > 0.01f) {
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(LedAmber.copy(alpha = 0.45f * ch1Glow), Color.Transparent),
                center = Offset(cx + w * 0.25f, h * 0.83f),
                radius = w * 0.25f
            ),
            topLeft = Offset(cx + w * 0.03f, h * 0.66f),
            size = Size(w * 0.45f, h * 0.32f)
        )
    }

    drawOval(
        color = Color(0xAA020408),
        topLeft = Offset(cx - w * 0.38f, h * 0.77f),
        size = Size(w * 0.76f, h * 0.11f)
    )

    val tireW = w * 0.095f
    val tireH = h * 0.17f
    drawRoundRect(
        color = Color(0xFF04060A),
        topLeft = Offset(cx - w * 0.345f, h * 0.69f),
        size = Size(tireW, tireH),
        cornerRadius = CornerRadius(9f, 9f)
    )
    drawRoundRect(
        color = Color(0xFF04060A),
        topLeft = Offset(cx + w * 0.345f - tireW, h * 0.69f),
        size = Size(tireW, tireH),
        cornerRadius = CornerRadius(9f, 9f)
    )

    drawRoundRect(
        color = Color(0xFF475569),
        topLeft = Offset(cx - w * 0.23f, h * 0.755f),
        size = Size(w * 0.038f, h * 0.036f),
        cornerRadius = CornerRadius(6f, 6f)
    )
    drawCircle(
        color = Color(0xFF06090F),
        radius = w * 0.010f,
        center = Offset(cx - w * 0.211f, h * 0.773f)
    )

    drawRoundRect(
        color = Color(0xFF1F2937),
        topLeft = Offset(cx - w * 0.335f, h * 0.37f),
        size = Size(w * 0.055f, h * 0.055f),
        cornerRadius = CornerRadius(7f, 7f)
    )
    drawRoundRect(
        color = Color(0xFF1F2937),
        topLeft = Offset(cx + w * 0.28f, h * 0.37f),
        size = Size(w * 0.055f, h * 0.055f),
        cornerRadius = CornerRadius(7f, 7f)
    )

    val cabinPath = Path().apply {
        moveTo(cx - w * 0.285f, h * 0.455f)
        lineTo(cx - w * 0.215f, h * 0.215f)
        lineTo(cx + w * 0.215f, h * 0.215f)
        lineTo(cx + w * 0.285f, h * 0.455f)
        close()
    }
    drawPath(
        path = cabinPath,
        brush = Brush.verticalGradient(listOf(Color(0xFF2D3A4F), Color(0xFF1E2736)))
    )
    drawPath(
        path = cabinPath,
        color = Color(0xFF3E4E68),
        style = Stroke(width = 1.5f)
    )

    val glassPath = Path().apply {
        moveTo(cx - w * 0.245f, h * 0.44f)
        lineTo(cx - w * 0.188f, h * 0.245f)
        lineTo(cx + w * 0.188f, h * 0.245f)
        lineTo(cx + w * 0.245f, h * 0.44f)
        close()
    }
    drawPath(
        path = glassPath,
        brush = Brush.verticalGradient(listOf(Color(0xFF0C121D), Color(0xFF070A10)))
    )

    for (row in 1..4) {
        val y = h * (0.26f + row * 0.036f)
        val inset = w * (0.19f + row * 0.009f)
        drawLine(
            color = Color(0xFF243044).copy(alpha = 0.55f),
            start = Offset(cx - inset, y),
            end = Offset(cx + inset, y),
            strokeWidth = 1f
        )
    }

    val bodyPath = Path().apply {
        moveTo(cx - w * 0.355f, h * 0.455f)
        lineTo(cx + w * 0.355f, h * 0.455f)
        lineTo(cx + w * 0.370f, h * 0.61f)
        lineTo(cx + w * 0.355f, h * 0.745f)
        lineTo(cx - w * 0.355f, h * 0.745f)
        lineTo(cx - w * 0.370f, h * 0.61f)
        close()
    }
    drawPath(
        path = bodyPath,
        brush = Brush.verticalGradient(
            listOf(Color(0xFF324056), Color(0xFF222C3D), Color(0xFF171E2B))
        )
    )
    drawPath(
        path = bodyPath,
        color = Color(0xFF475773),
        style = Stroke(width = 1.5f)
    )

    drawLine(
        color = Color(0xFF5A6D8C),
        start = Offset(cx - w * 0.33f, h * 0.46f),
        end = Offset(cx + w * 0.33f, h * 0.46f),
        strokeWidth = 2f
    )

    drawLine(
        color = Color(0xFF121824),
        start = Offset(cx - w * 0.21f, h * 0.455f),
        end = Offset(cx - w * 0.21f, h * 0.64f),
        strokeWidth = 1.5f
    )
    drawLine(
        color = Color(0xFF121824),
        start = Offset(cx + w * 0.21f, h * 0.455f),
        end = Offset(cx + w * 0.21f, h * 0.64f),
        strokeWidth = 1.5f
    )

    drawRoundRect(
        color = Color(0xFF0E131D),
        topLeft = Offset(cx - w * 0.145f, h * 0.495f),
        size = Size(w * 0.29f, h * 0.12f),
        cornerRadius = CornerRadius(6f, 6f)
    )
    drawRoundRect(
        color = Color(0xFF2B374C),
        topLeft = Offset(cx - w * 0.145f, h * 0.495f),
        size = Size(w * 0.29f, h * 0.12f),
        cornerRadius = CornerRadius(6f, 6f),
        style = Stroke(width = 1.2f)
    )

    drawRoundRect(
        color = Color(0xFF1A2232),
        topLeft = Offset(cx - w * 0.088f, h * 0.525f),
        size = Size(w * 0.176f, h * 0.068f),
        cornerRadius = CornerRadius(5f, 5f)
    )
    drawRoundRect(
        color = Color(0xFF64748B),
        topLeft = Offset(cx - w * 0.088f, h * 0.525f),
        size = Size(w * 0.176f, h * 0.068f),
        cornerRadius = CornerRadius(5f, 5f),
        style = Stroke(width = 1.4f)
    )
    drawRoundRect(
        color = LedCyan.copy(alpha = 0.65f),
        topLeft = Offset(cx - w * 0.085f, h * 0.528f),
        size = Size(w * 0.020f, h * 0.062f),
        cornerRadius = CornerRadius(3f, 3f)
    )
    drawLine(
        color = Color(0xFFCBD5E1),
        start = Offset(cx - w * 0.052f, h * 0.558f),
        end = Offset(cx + w * 0.068f, h * 0.558f),
        strokeWidth = 3f,
        cap = StrokeCap.Round
    )

    drawRoundRect(
        color = Color(0xFF94A3B8),
        topLeft = Offset(cx - w * 0.014f, h * 0.472f),
        size = Size(w * 0.028f, h * 0.017f),
        cornerRadius = CornerRadius(3f, 3f)
    )

    val tailTop = h * 0.492f
    val tailH = h * 0.126f
    val tailW = w * 0.195f

    drawPeugeot405TaillightCluster(
        topLeft = Offset(cx - w * 0.348f, tailTop),
        size = Size(tailW, tailH),
        color = LedCyan,
        glow = ch0Glow,
        isLeft = true
    )

    drawPeugeot405TaillightCluster(
        topLeft = Offset(cx + w * 0.348f - tailW, tailTop),
        size = Size(tailW, tailH),
        color = LedAmber,
        glow = ch1Glow,
        isLeft = false
    )

    drawRoundRect(
        color = Color(0xFF0A0D14),
        topLeft = Offset(cx - w * 0.365f, h * 0.648f),
        size = Size(w * 0.73f, h * 0.044f),
        cornerRadius = CornerRadius(8f, 8f)
    )
    drawLine(
        color = Color(0xFF2B374C),
        start = Offset(cx - w * 0.345f, h * 0.738f),
        end = Offset(cx + w * 0.345f, h * 0.738f),
        strokeWidth = 2f
    )
}

private fun DrawScope.drawPeugeot405TaillightCluster(
    topLeft: Offset,
    size: Size,
    color: Color,
    glow: Float,
    isLeft: Boolean
) {
    val center = Offset(topLeft.x + size.width / 2f, topLeft.y + size.height / 2f)

    if (glow > 0.02f) {
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(
                    color.copy(alpha = 0.78f * glow),
                    color.copy(alpha = 0.28f * glow),
                    Color.Transparent
                ),
                center = center,
                radius = size.width * 1.2f
            ),
            topLeft = Offset(center.x - size.width * 1.15f, center.y - size.height * 1.65f),
            size = Size(size.width * 2.3f, size.height * 3.3f)
        )
    }

    drawRoundRect(
        color = Color(0xFF141822),
        topLeft = topLeft,
        size = size,
        cornerRadius = CornerRadius(9f, 9f)
    )

    val upperH = size.height * 0.44f
    val lowerH = size.height * 0.44f
    val pad = 3.5f

    drawRoundRect(
        color = if (glow > 0.05f) color.copy(alpha = 0.3f + 0.7f * glow) else Color(0xFF2A3242),
        topLeft = Offset(topLeft.x + pad, topLeft.y + pad),
        size = Size(size.width - pad * 2, upperH - pad),
        cornerRadius = CornerRadius(5f, 5f)
    )

    val lowerInactive = Color(0xFF4A1821)
    drawRoundRect(
        color = if (glow > 0.05f) color else lowerInactive,
        topLeft = Offset(topLeft.x + pad, topLeft.y + size.height - lowerH),
        size = Size(size.width - pad * 2, lowerH - pad),
        cornerRadius = CornerRadius(5f, 5f)
    )

    val segCount = 3
    val segW = (size.width - pad * 4) / segCount
    for (s in 0 until segCount) {
        val sx = topLeft.x + pad * 1.4f + s * segW
        if (glow > 0.1f) {
            drawRoundRect(
                color = Color.White.copy(alpha = 0.75f * glow),
                topLeft = Offset(sx + 2f, topLeft.y + size.height * 0.25f),
                size = Size((segW - 4f).coerceAtLeast(3f), size.height * 0.50f),
                cornerRadius = CornerRadius(3f, 3f)
            )
        }
        if (s > 0) {
            drawLine(
                color = Color(0xFF0A0D14),
                start = Offset(sx, topLeft.y + 2f),
                end = Offset(sx, topLeft.y + size.height - 2f),
                strokeWidth = 2f
            )
        }
    }

    drawRoundRect(
        color = if (glow > 0.05f) color.copy(alpha = 0.85f) else Color(0xFF3E4B61),
        topLeft = topLeft,
        size = size,
        cornerRadius = CornerRadius(9f, 9f),
        style = Stroke(width = 1.6f)
    )

    val cornerX = if (isLeft) topLeft.x + 4f else topLeft.x + size.width - 7f
    drawLine(
        color = Color(0xFF080B10).copy(alpha = 0.6f),
        start = Offset(cornerX, topLeft.y + 4f),
        end = Offset(cornerX, topLeft.y + size.height - 4f),
        strokeWidth = 2f
    )
}

private fun DrawScope.drawMotorcycleRear(ch0Glow: Float, ch1Glow: Float) {
    val w = size.width
    val h = size.height
    val cx = w / 2f

    if (ch0Glow > 0.01f) {
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(LedCyan.copy(alpha = 0.42f * ch0Glow), Color.Transparent),
                center = Offset(cx - w * 0.21f, h * 0.82f),
                radius = w * 0.22f
            ),
            topLeft = Offset(cx - w * 0.40f, h * 0.67f),
            size = Size(w * 0.38f, h * 0.28f)
        )
    }
    if (ch1Glow > 0.01f) {
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(LedAmber.copy(alpha = 0.42f * ch1Glow), Color.Transparent),
                center = Offset(cx + w * 0.21f, h * 0.82f),
                radius = w * 0.22f
            ),
            topLeft = Offset(cx + w * 0.02f, h * 0.67f),
            size = Size(w * 0.38f, h * 0.28f)
        )
    }

    drawRoundRect(
        color = Color(0xFF04060A),
        topLeft = Offset(cx - w * 0.068f, h * 0.56f),
        size = Size(w * 0.136f, h * 0.30f),
        cornerRadius = CornerRadius(18f, 18f)
    )
    drawLine(
        color = Color(0xFF1F2937),
        start = Offset(cx, h * 0.60f),
        end = Offset(cx, h * 0.84f),
        strokeWidth = 2f
    )

    drawOval(
        color = Color(0xFF334155),
        topLeft = Offset(cx - w * 0.135f, h * 0.56f),
        size = Size(w * 0.048f, h * 0.095f)
    )
    drawOval(
        color = Color(0xFF0A0E16),
        topLeft = Offset(cx - w * 0.123f, h * 0.578f),
        size = Size(w * 0.024f, h * 0.055f)
    )
    drawOval(
        color = Color(0xFF334155),
        topLeft = Offset(cx + w * 0.087f, h * 0.56f),
        size = Size(w * 0.048f, h * 0.095f)
    )
    drawOval(
        color = Color(0xFF0A0E16),
        topLeft = Offset(cx + w * 0.099f, h * 0.578f),
        size = Size(w * 0.024f, h * 0.055f)
    )

    drawRoundRect(
        color = Color(0xFF2B374C),
        topLeft = Offset(cx - w * 0.25f, h * 0.26f),
        size = Size(w * 0.50f, h * 0.036f),
        cornerRadius = CornerRadius(8f, 8f)
    )
    drawOval(Color(0xFF1F2937), Offset(cx - w * 0.27f, h * 0.16f), Size(w * 0.07f, h * 0.05f))
    drawOval(Color(0xFF1F2937), Offset(cx + w * 0.20f, h * 0.16f), Size(w * 0.07f, h * 0.05f))

    drawRoundRect(
        color = Color(0xFF111827),
        topLeft = Offset(cx - w * 0.048f, h * 0.47f),
        size = Size(w * 0.096f, h * 0.12f),
        cornerRadius = CornerRadius(6f, 6f)
    )

    val tailPath = Path().apply {
        moveTo(cx - w * 0.135f, h * 0.36f)
        lineTo(cx - w * 0.085f, h * 0.22f)
        lineTo(cx + w * 0.085f, h * 0.22f)
        lineTo(cx + w * 0.135f, h * 0.36f)
        lineTo(cx + w * 0.095f, h * 0.50f)
        lineTo(cx - w * 0.095f, h * 0.50f)
        close()
    }
    drawPath(
        path = tailPath,
        brush = Brush.verticalGradient(listOf(Color(0xFF2A364B), Color(0xFF192231)))
    )
    drawPath(
        path = tailPath,
        color = Color(0xFF475569),
        style = Stroke(width = 1.4f)
    )

    drawRoundRect(
        color = if (ch0Glow > 0.1f && ch1Glow > 0.1f) Color(0xFFEF4444) else Color(0xFF5A1822),
        topLeft = Offset(cx - w * 0.068f, h * 0.415f),
        size = Size(w * 0.136f, h * 0.042f),
        cornerRadius = CornerRadius(8f, 8f)
    )

    drawLine(
        color = Color(0xFF475569),
        start = Offset(cx - w * 0.085f, h * 0.47f),
        end = Offset(cx - w * 0.19f, h * 0.46f),
        strokeWidth = 5f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = Color(0xFF475569),
        start = Offset(cx + w * 0.085f, h * 0.47f),
        end = Offset(cx + w * 0.19f, h * 0.46f),
        strokeWidth = 5f,
        cap = StrokeCap.Round
    )

    drawLampPod(center = Offset(cx - w * 0.21f, h * 0.455f), radius = w * 0.040f, color = LedCyan, glow = ch0Glow)
    drawLampPod(center = Offset(cx + w * 0.21f, h * 0.455f), radius = w * 0.040f, color = LedAmber, glow = ch1Glow)
}

private fun DrawScope.drawLampPod(center: Offset, radius: Float, color: Color, glow: Float) {
    if (glow > 0.02f) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    color.copy(alpha = 0.78f * glow),
                    color.copy(alpha = 0.24f * glow),
                    Color.Transparent
                ),
                center = center,
                radius = radius * 3.8f
            ),
            radius = radius * 3.8f,
            center = center
        )
    }
    drawCircle(
        color = if (glow > 0.05f) color else Color(0xFF2D3748),
        radius = radius,
        center = center
    )
    if (glow > 0.1f) {
        drawCircle(
            color = Color.White.copy(alpha = 0.88f * glow),
            radius = radius * 0.48f,
            center = center
        )
    }
}
