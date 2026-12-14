package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material3.Icon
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
import com.example.model.CarModel
import com.example.model.VehicleType
import com.example.ui.theme.LedAmber
import com.example.ui.theme.LedCyan
import com.example.ui.theme.LocalCockpitTokens

@Composable
fun VehicleStage(
    vehicleType: VehicleType,
    carModel: CarModel = CarModel.PEUGEOT_405,
    lamp0On: Boolean,
    lamp1On: Boolean,
    ch0Name: String,
    ch1Name: String,
    activeEffectLabel: String? = null,
    onToggleChannel: ((Int) -> Unit)? = null,
    onSelectCarModel: ((CarModel) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    // Organic automotive bulb/LED rise (38ms) & smooth optical afterglow decay (95ms)
    val ch0Glow by animateFloatAsState(
        targetValue = if (lamp0On) 1f else 0f,
        animationSpec = tween(
            durationMillis = if (lamp0On) 38 else 95,
            easing = FastOutSlowInEasing
        ),
        label = "ch0Glow"
    )
    val ch1Glow by animateFloatAsState(
        targetValue = if (lamp1On) 1f else 0f,
        animationSpec = tween(
            durationMillis = if (lamp1On) 38 else 95,
            easing = FastOutSlowInEasing
        ),
        label = "ch1Glow"
    )

    val tokens = LocalCockpitTokens.current
    val vehicleStageTag = if (vehicleType == VehicleType.CAR) {
        "نمای عقب ${carModel.labelFa}"
    } else {
        "نمای عقب موتور"
    }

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
                    .then(
                        if (vehicleType == VehicleType.CAR) {
                            Modifier
                                .aspectRatio(3f / 2f)
                                .heightIn(min = 176.dp, max = 256.dp)
                        } else {
                            Modifier.height(166.dp)
                        }
                    )
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        if (vehicleType == VehicleType.CAR) {
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xFF282828),
                                    Color(0xFFECECEC),
                                    Color(0xFFFAFAFA)
                                )
                            )
                        } else {
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xFF0C121E),
                                    Color(0xFF05080E)
                                )
                            )
                        }
                    )
            ) {
                if (vehicleType == VehicleType.CAR) {
                    RealisticCarRearCanvas(
                        carModel = carModel,
                        ch0Glow = ch0Glow,
                        ch1Glow = ch1Glow,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawStageGrid()
                        drawMotorcycleRear(ch0Glow, ch1Glow)
                    }
                }

                // Subtle vehicle model tag in top-start corner
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 10.dp, top = 8.dp),
                    shape = RoundedCornerShape(99.dp),
                    color = Color(0xBA0E1420),
                    border = BorderStroke(1.dp, Color(0xFF2B3952))
                ) {
                    Text(
                        text = vehicleStageTag,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFD5DFEF),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                if (!activeEffectLabel.isNullOrBlank()) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(end = 10.dp, top = 8.dp),
                        shape = RoundedCornerShape(99.dp),
                        color = Color(0xC4131926),
                        border = BorderStroke(1.dp, LedAmber.copy(alpha = 0.55f))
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

            if (vehicleType == VehicleType.CAR && onSelectCarModel != null) {
                Spacer(modifier = Modifier.height(4.dp))
                IranianCarSelectorStrip(
                    selectedCar = carModel,
                    onSelectCar = onSelectCarModel
                )
            } else {
                Spacer(modifier = Modifier.height(8.dp))
            }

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
private fun IranianCarSelectorStrip(
    selectedCar: CarModel,
    onSelectCar: (CarModel) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CarModel.entries.forEach { model ->
            val selected = model == selectedCar
            val bgColor by animateColorAsState(
                targetValue = if (selected) Color(0xFF16253A) else Color(0xFF0E1420),
                animationSpec = tween(140),
                label = "carChipBg"
            )
            val borderColor by animateColorAsState(
                targetValue = if (selected) LedCyan.copy(alpha = 0.85f) else Color(0xFF233047),
                animationSpec = tween(140),
                label = "carChipBorder"
            )
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(99.dp))
                    .clickable { onSelectCar(model) }
                    .testTag("car_model_${model.id}"),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = bgColor,
                    border = BorderStroke(1.dp, borderColor)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (selected) {
                            Icon(
                                imageVector = Icons.Default.DirectionsCar,
                                contentDescription = null,
                                tint = LedCyan,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                        Text(
                            text = model.shortLabelFa,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) LedCyan else Color(0xFF9BA8BE),
                            maxLines = 1
                        )
                    }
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
