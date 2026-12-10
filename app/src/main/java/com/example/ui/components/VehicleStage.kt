package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.VehicleType
import com.example.ui.theme.LedAmber
import com.example.ui.theme.LedCyan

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
        animationSpec = tween(durationMillis = if (lamp0On) 16 else 28),
        label = "ch0Glow"
    )
    val ch1Glow by animateFloatAsState(
        targetValue = if (lamp1On) 1f else 0f,
        animationSpec = tween(durationMillis = if (lamp1On) 16 else 28),
        label = "ch1Glow"
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .semantics {
                contentDescription = "پیش‌نمایش زنده چراغ‌های ${vehicleType.labelFa}"
            },
        shape = RoundedCornerShape(22.dp),
        color = Color(0xFF070A10),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
        tonalElevation = 4.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(166.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF0B101A),
                                Color(0xFF06090F)
                            )
                        )
                    )
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawStageGrid()
                    if (vehicleType == VehicleType.CAR) {
                        drawSportCar(ch0Glow, ch1Glow)
                    } else {
                        drawSportBike(ch0Glow, ch1Glow)
                    }
                }

                if (!activeEffectLabel.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 8.dp)
                            .background(Color(0xAA131822), RoundedCornerShape(99.dp))
                            .border(1.dp, LedAmber.copy(alpha = 0.45f), RoundedCornerShape(99.dp))
                            .padding(horizontal = 10.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = activeEffectLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = LedAmber,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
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

@Composable
private fun ChannelStagePill(
    name: String,
    isOn: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val bg by animateColorAsState(
        targetValue = if (isOn) accent.copy(alpha = 0.16f) else Color(0xFF121824),
        animationSpec = tween(durationMillis = 25),
        label = "pillBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isOn) accent else Color(0xFF253043),
        animationSpec = tween(durationMillis = 25),
        label = "pillBorder"
    )

    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .border(1.dp, borderColor, RoundedCornerShape(12.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f, fill = false)
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(if (isOn) accent else Color(0xFF3E485B))
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = name,
                style = MaterialTheme.typography.labelLarge,
                color = if (isOn) Color.White else Color(0xFF9AA4B6),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = if (isOn) "روشن" else "خاموش",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = if (isOn) accent else Color(0xFF667085)
        )
    }
}

private fun DrawScope.drawStageGrid() {
    val step = size.width / 12f
    val gridColor = Color(0xFF1A2232).copy(alpha = 0.45f)
    var x = step
    while (x < size.width) {
        drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
        x += step
    }
    val horizonY = size.height * 0.80f
    drawLine(
        brush = Brush.horizontalGradient(
            colors = listOf(Color.Transparent, Color(0xFF293548), Color.Transparent)
        ),
        start = Offset(size.width * 0.06f, horizonY),
        end = Offset(size.width * 0.94f, horizonY),
        strokeWidth = 2f
    )
}

private fun DrawScope.drawSportCar(ch0Glow: Float, ch1Glow: Float) {
    val w = size.width
    val h = size.height
    val cx = w / 2f

    // Floor ambient glow reflections under headlights
    if (ch0Glow > 0.01f) {
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(LedCyan.copy(alpha = 0.35f * ch0Glow), Color.Transparent),
                center = Offset(cx - w * 0.25f, h * 0.83f),
                radius = w * 0.22f
            ),
            topLeft = Offset(cx - w * 0.45f, h * 0.68f),
            size = Size(w * 0.4f, h * 0.28f)
        )
    }
    if (ch1Glow > 0.01f) {
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(LedAmber.copy(alpha = 0.35f * ch1Glow), Color.Transparent),
                center = Offset(cx + w * 0.25f, h * 0.83f),
                radius = w * 0.22f
            ),
            topLeft = Offset(cx + w * 0.05f, h * 0.68f),
            size = Size(w * 0.4f, h * 0.28f)
        )
    }

    // Wheels
    val wheelW = w * 0.105f
    val wheelH = h * 0.18f
    drawRoundRect(
        color = Color(0xFF04060A),
        topLeft = Offset(cx - w * 0.34f, h * 0.67f),
        size = Size(wheelW, wheelH),
        cornerRadius = CornerRadius(10f, 10f)
    )
    drawRoundRect(
        color = Color(0xFF04060A),
        topLeft = Offset(cx + w * 0.34f - wheelW, h * 0.67f),
        size = Size(wheelW, wheelH),
        cornerRadius = CornerRadius(10f, 10f)
    )

    // Side mirrors
    drawRoundRect(
        color = Color(0xFF1E2736),
        topLeft = Offset(cx - w * 0.33f, h * 0.39f),
        size = Size(w * 0.07f, h * 0.075f),
        cornerRadius = CornerRadius(8f, 8f)
    )
    drawRoundRect(
        color = Color(0xFF1E2736),
        topLeft = Offset(cx + w * 0.26f, h * 0.39f),
        size = Size(w * 0.07f, h * 0.075f),
        cornerRadius = CornerRadius(8f, 8f)
    )

    // Cabin / Roof
    val cabinPath = Path().apply {
        moveTo(cx - w * 0.27f, h * 0.47f)
        lineTo(cx - w * 0.17f, h * 0.22f)
        lineTo(cx + w * 0.17f, h * 0.22f)
        lineTo(cx + w * 0.27f, h * 0.47f)
        close()
    }
    drawPath(cabinPath, color = Color(0xFF232E40))

    // Windshield
    val glassPath = Path().apply {
        moveTo(cx - w * 0.225f, h * 0.45f)
        lineTo(cx - w * 0.145f, h * 0.255f)
        lineTo(cx + w * 0.145f, h * 0.255f)
        lineTo(cx + w * 0.225f, h * 0.45f)
        close()
    }
    drawPath(
        glassPath,
        brush = Brush.verticalGradient(listOf(Color(0xFF101826), Color(0xFF090D14)))
    )

    // Main Front Body / Bumper
    val bodyRectTop = h * 0.45f
    val bodyH = h * 0.31f
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFF283447), Color(0xFF18202E))),
        topLeft = Offset(cx - w * 0.36f, bodyRectTop),
        size = Size(w * 0.72f, bodyH),
        cornerRadius = CornerRadius(28f, 28f)
    )

    // Hood contour lines
    drawLine(
        color = Color(0xFF36455E),
        start = Offset(cx - w * 0.18f, h * 0.46f),
        end = Offset(cx - w * 0.13f, h * 0.57f),
        strokeWidth = 2f
    )
    drawLine(
        color = Color(0xFF36455E),
        start = Offset(cx + w * 0.18f, h * 0.46f),
        end = Offset(cx + w * 0.13f, h * 0.57f),
        strokeWidth = 2f
    )

    // Front Grille
    drawRoundRect(
        color = Color(0xFF0A0E16),
        topLeft = Offset(cx - w * 0.14f, h * 0.57f),
        size = Size(w * 0.28f, h * 0.13f),
        cornerRadius = CornerRadius(12f, 12f)
    )
    drawRoundRect(
        color = Color(0xFF303D52),
        topLeft = Offset(cx - w * 0.14f, h * 0.57f),
        size = Size(w * 0.28f, h * 0.13f),
        cornerRadius = CornerRadius(12f, 12f),
        style = Stroke(width = 1.5f)
    )

    // Headlights (Left = Channel 0 Cyan, Right = Channel 1 Amber)
    val leftLampCenter = Offset(cx - w * 0.265f, h * 0.585f)
    val rightLampCenter = Offset(cx + w * 0.265f, h * 0.585f)

    drawLampPod(center = leftLampCenter, radius = w * 0.042f, color = LedCyan, glow = ch0Glow)
    drawLampPod(center = rightLampCenter, radius = w * 0.042f, color = LedAmber, glow = ch1Glow)

    // Sleek DRL Accent Bars
    drawLine(
        color = if (ch0Glow > 0.05f) LedCyan.copy(alpha = 0.4f + 0.6f * ch0Glow) else Color(0xFF354256),
        start = Offset(cx - w * 0.32f, h * 0.525f),
        end = Offset(cx - w * 0.20f, h * 0.555f),
        strokeWidth = 5f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = if (ch1Glow > 0.05f) LedAmber.copy(alpha = 0.4f + 0.6f * ch1Glow) else Color(0xFF354256),
        start = Offset(cx + w * 0.32f, h * 0.525f),
        end = Offset(cx + w * 0.20f, h * 0.555f),
        strokeWidth = 5f,
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawSportBike(ch0Glow: Float, ch1Glow: Float) {
    val w = size.width
    val h = size.height
    val cx = w / 2f

    // Floor reflections
    if (ch0Glow > 0.01f) {
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(LedCyan.copy(alpha = 0.36f * ch0Glow), Color.Transparent),
                center = Offset(cx - w * 0.22f, h * 0.80f),
                radius = w * 0.18f
            ),
            topLeft = Offset(cx - w * 0.38f, h * 0.66f),
            size = Size(w * 0.32f, h * 0.26f)
        )
    }
    if (ch1Glow > 0.01f) {
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(LedAmber.copy(alpha = 0.36f * ch1Glow), Color.Transparent),
                center = Offset(cx + w * 0.22f, h * 0.80f),
                radius = w * 0.18f
            ),
            topLeft = Offset(cx + w * 0.06f, h * 0.66f),
            size = Size(w * 0.32f, h * 0.26f)
        )
    }

    // Front Tire
    drawRoundRect(
        color = Color(0xFF04060A),
        topLeft = Offset(cx - w * 0.055f, h * 0.58f),
        size = Size(w * 0.11f, h * 0.28f),
        cornerRadius = CornerRadius(14f, 14f)
    )

    // Fork tubes
    drawLine(Color(0xFF475569), Offset(cx - w * 0.055f, h * 0.36f), Offset(cx - w * 0.05f, h * 0.68f), strokeWidth = 6f)
    drawLine(Color(0xFF475569), Offset(cx + w * 0.055f, h * 0.36f), Offset(cx + w * 0.05f, h * 0.68f), strokeWidth = 6f)

    // Handlebars
    drawRoundRect(
        color = Color(0xFF3A4659),
        topLeft = Offset(cx - w * 0.27f, h * 0.31f),
        size = Size(w * 0.54f, h * 0.045f),
        cornerRadius = CornerRadius(10f, 10f)
    )
    // Mirrors
    drawLine(Color(0xFF475569), Offset(cx - w * 0.17f, h * 0.31f), Offset(cx - w * 0.22f, h * 0.21f), strokeWidth = 3.5f)
    drawLine(Color(0xFF475569), Offset(cx + w * 0.17f, h * 0.31f), Offset(cx + w * 0.22f, h * 0.21f), strokeWidth = 3.5f)
    drawOval(Color(0xFF232E40), Offset(cx - w * 0.27f, h * 0.17f), Size(w * 0.08f, h * 0.06f))
    drawOval(Color(0xFF232E40), Offset(cx + w * 0.19f, h * 0.17f), Size(w * 0.08f, h * 0.06f))

    // Windscreen + Fairing
    val fairing = Path().apply {
        moveTo(cx - w * 0.11f, h * 0.35f)
        lineTo(cx - w * 0.07f, h * 0.18f)
        lineTo(cx + w * 0.07f, h * 0.18f)
        lineTo(cx + w * 0.11f, h * 0.35f)
        lineTo(cx + w * 0.08f, h * 0.56f)
        lineTo(cx - w * 0.08f, h * 0.56f)
        close()
    }
    drawPath(fairing, brush = Brush.verticalGradient(listOf(Color(0xFF1A2434), Color(0xFF283448))))

    // Central projector halo
    drawCircle(
        color = Color(0xFF0E141F),
        radius = w * 0.046f,
        center = Offset(cx, h * 0.43f)
    )
    drawCircle(
        color = Color(0xFF475569),
        radius = w * 0.046f,
        center = Offset(cx, h * 0.43f),
        style = Stroke(width = 2.5f)
    )

    // Auxiliary / Signal LED pods on handlebar ends
    drawLampPod(center = Offset(cx - w * 0.24f, h * 0.34f), radius = w * 0.038f, color = LedCyan, glow = ch0Glow)
    drawLampPod(center = Offset(cx + w * 0.24f, h * 0.34f), radius = w * 0.038f, color = LedAmber, glow = ch1Glow)
}

private fun DrawScope.drawLampPod(center: Offset, radius: Float, color: Color, glow: Float) {
    if (glow > 0.02f) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    color.copy(alpha = 0.72f * glow),
                    color.copy(alpha = 0.22f * glow),
                    Color.Transparent
                ),
                center = center,
                radius = radius * 3.6f
            ),
            radius = radius * 3.6f,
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
            color = Color.White.copy(alpha = 0.85f * glow),
            radius = radius * 0.48f,
            center = center
        )
    }
}
