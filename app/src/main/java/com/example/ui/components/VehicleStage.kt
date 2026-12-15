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
import androidx.compose.material.icons.filled.TwoWheeler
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
import com.example.model.BikeModel
import com.example.model.CarModel
import com.example.model.TurnSignalColor
import com.example.model.VehicleType
import com.example.ui.theme.LedAmber
import com.example.ui.theme.LedCyan
import com.example.ui.theme.LocalCockpitTokens

@Composable
fun VehicleStage(
    vehicleType: VehicleType,
    carModel: CarModel = CarModel.PEUGEOT_405,
    bikeModel: BikeModel = BikeModel.HONDA_125,
    lamp0On: Boolean,
    lamp1On: Boolean,
    ch0Name: String,
    ch1Name: String,
    signalColor: TurnSignalColor = TurnSignalColor.YELLOW,
    activeEffectLabel: String? = null,
    onToggleChannel: ((Int) -> Unit)? = null,
    onSelectCarModel: ((CarModel) -> Unit)? = null,
    onSelectBikeModel: ((BikeModel) -> Unit)? = null,
    onSelectSignalColor: ((TurnSignalColor) -> Unit)? = null,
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
        "نمای عقب ${bikeModel.labelFa}"
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .semantics {
                contentDescription = "پیش‌نمایش زنده چراغ‌های $vehicleStageTag"
            },
        shape = RoundedCornerShape(24.dp),
        color = Color(0xFF070B12),
        contentColor = Color.White,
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
                        signalColor = signalColor,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawStageGrid()
                        drawMotorcycleRear(ch0Glow, ch1Glow, bikeModel, signalColor)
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
            } else if (vehicleType == VehicleType.BIKE && onSelectBikeModel != null) {
                Spacer(modifier = Modifier.height(4.dp))
                BikeModelSelectorStrip(
                    selectedBike = bikeModel,
                    onSelectBike = onSelectBikeModel
                )
            } else {
                Spacer(modifier = Modifier.height(8.dp))
            }

            if (onSelectSignalColor != null) {
                TurnSignalColorStrip(
                    selectedColor = signalColor,
                    onSelectColor = onSelectSignalColor
                )
                Spacer(modifier = Modifier.height(4.dp))
            }

            val signalPillAccent = when (signalColor) {
                TurnSignalColor.YELLOW -> Color(0xFFFFC400)
                TurnSignalColor.WHITE -> Color(0xFFF8FAFC)
            }

            // Keep spatial Left (ch0) -> Right (ch1) alignment directly beneath left/right turn signals
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ChannelStagePill(
                        name = ch0Name,
                        isOn = lamp0On,
                        accent = signalPillAccent,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("stage_channel_0"),
                        onClick = onToggleChannel?.let { { it(0) } }
                    )
                    ChannelStagePill(
                        name = ch1Name,
                        isOn = lamp1On,
                        accent = signalPillAccent,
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
private fun TurnSignalColorStrip(
    selectedColor: TurnSignalColor,
    onSelectColor: (TurnSignalColor) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "رنگ نور راهنما:",
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFF9BA8BE)
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TurnSignalColor.entries.forEach { colorOption ->
                val selected = colorOption == selectedColor
                val swatchColor = when (colorOption) {
                    TurnSignalColor.YELLOW -> Color(0xFFFFC400)
                    TurnSignalColor.WHITE -> Color(0xFFFFFFFF)
                }
                val bgColor by animateColorAsState(
                    targetValue = if (selected) swatchColor.copy(alpha = 0.18f) else Color(0xFF0E1420),
                    animationSpec = tween(140),
                    label = "signalChipBg"
                )
                val borderColor by animateColorAsState(
                    targetValue = if (selected) swatchColor.copy(alpha = 0.9f) else Color(0xFF233047),
                    animationSpec = tween(140),
                    label = "signalChipBorder"
                )
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(99.dp))
                        .clickable { onSelectColor(colorOption) }
                        .testTag("signal_color_${colorOption.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = bgColor,
                        border = BorderStroke(1.dp, borderColor)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(swatchColor)
                            )
                            Text(
                                text = colorOption.labelFa,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) swatchColor else Color(0xFF9BA8BE),
                                maxLines = 1
                            )
                        }
                    }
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
private fun BikeModelSelectorStrip(
    selectedBike: BikeModel,
    onSelectBike: (BikeModel) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BikeModel.entries.forEach { model ->
            val selected = model == selectedBike
            val bgColor by animateColorAsState(
                targetValue = if (selected) Color(0xFF281E12) else Color(0xFF0E1420),
                animationSpec = tween(140),
                label = "bikeChipBg"
            )
            val borderColor by animateColorAsState(
                targetValue = if (selected) LedAmber.copy(alpha = 0.85f) else Color(0xFF233047),
                animationSpec = tween(140),
                label = "bikeChipBorder"
            )
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(99.dp))
                    .clickable { onSelectBike(model) }
                    .testTag("bike_model_${model.id}"),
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
                                imageVector = Icons.Default.TwoWheeler,
                                contentDescription = null,
                                tint = LedAmber,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                        Text(
                            text = model.shortLabelFa,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) LedAmber else Color(0xFF9BA8BE),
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

private fun DrawScope.drawMotorcycleRear(
    ch0Glow: Float,
    ch1Glow: Float,
    bikeModel: BikeModel = BikeModel.HONDA_125,
    signalColor: TurnSignalColor = TurnSignalColor.YELLOW
) {
    val w = size.width
    val h = size.height
    val cx = w / 2f

    val signalPodColor = when (signalColor) {
        TurnSignalColor.YELLOW -> Color(0xFFFFC400)
        TurnSignalColor.WHITE -> Color(0xFFF8FAFC)
    }

    val tireWidthFactor = when (bikeModel) {
        BikeModel.HONDA_125 -> 0.112f
        BikeModel.PULSAR_NS -> 0.140f
        BikeModel.SCOOTER_CLICK -> 0.125f
        BikeModel.SPORT_RACING -> 0.165f
    }
    val lampSpanX = when (bikeModel) {
        BikeModel.HONDA_125 -> 0.20f
        BikeModel.PULSAR_NS -> 0.21f
        BikeModel.SCOOTER_CLICK -> 0.165f
        BikeModel.SPORT_RACING -> 0.19f
    }

    if (ch0Glow > 0.01f) {
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(signalPodColor.copy(alpha = 0.42f * ch0Glow), Color.Transparent),
                center = Offset(cx - w * lampSpanX, h * 0.82f),
                radius = w * 0.22f
            ),
            topLeft = Offset(cx - w * (lampSpanX + 0.19f), h * 0.67f),
            size = Size(w * 0.38f, h * 0.28f)
        )
    }
    if (ch1Glow > 0.01f) {
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(signalPodColor.copy(alpha = 0.42f * ch1Glow), Color.Transparent),
                center = Offset(cx + w * lampSpanX, h * 0.82f),
                radius = w * 0.22f
            ),
            topLeft = Offset(cx + w * (lampSpanX - 0.19f), h * 0.67f),
            size = Size(w * 0.38f, h * 0.28f)
        )
    }

    drawRoundRect(
        color = Color(0xFF04060A),
        topLeft = Offset(cx - w * (tireWidthFactor / 2f), h * 0.56f),
        size = Size(w * tireWidthFactor, h * 0.30f),
        cornerRadius = CornerRadius(18f, 18f)
    )
    drawLine(
        color = Color(0xFF1F2937),
        start = Offset(cx, h * 0.60f),
        end = Offset(cx, h * 0.84f),
        strokeWidth = 2f
    )

    // Exhausts (single right on Honda/Scooter, dual on Pulsar/Sport)
    if (bikeModel == BikeModel.PULSAR_NS || bikeModel == BikeModel.SPORT_RACING) {
        drawOval(
            color = Color(0xFF334155),
            topLeft = Offset(cx - w * 0.145f, h * 0.56f),
            size = Size(w * 0.048f, h * 0.095f)
        )
        drawOval(
            color = Color(0xFF0A0E16),
            topLeft = Offset(cx - w * 0.133f, h * 0.578f),
            size = Size(w * 0.024f, h * 0.055f)
        )
    }
    drawOval(
        color = Color(0xFF334155),
        topLeft = Offset(cx + w * 0.095f, h * 0.56f),
        size = Size(w * 0.048f, h * 0.095f)
    )
    drawOval(
        color = Color(0xFF0A0E16),
        topLeft = Offset(cx + w * 0.107f, h * 0.578f),
        size = Size(w * 0.024f, h * 0.055f)
    )

    // Handlebar & mirrors
    val barWidth = if (bikeModel == BikeModel.SPORT_RACING) 0.42f else 0.50f
    drawRoundRect(
        color = Color(0xFF2B374C),
        topLeft = Offset(cx - w * (barWidth / 2f), h * 0.26f),
        size = Size(w * barWidth, h * 0.036f),
        cornerRadius = CornerRadius(8f, 8f)
    )
    drawOval(Color(0xFF1F2937), Offset(cx - w * 0.27f, h * 0.16f), Size(w * 0.07f, h * 0.05f))
    drawOval(Color(0xFF1F2937), Offset(cx + w * 0.20f, h * 0.16f), Size(w * 0.07f, h * 0.05f))

    // Rear fender / plate bracket
    drawRoundRect(
        color = Color(0xFF111827),
        topLeft = Offset(cx - w * 0.048f, h * 0.47f),
        size = Size(w * 0.096f, h * 0.12f),
        cornerRadius = CornerRadius(6f, 6f)
    )

    // Tail cowl silhouette customized per BikeModel
    val tailPath = when (bikeModel) {
        BikeModel.HONDA_125 -> Path().apply {
            moveTo(cx - w * 0.115f, h * 0.35f)
            lineTo(cx - w * 0.095f, h * 0.24f)
            lineTo(cx + w * 0.095f, h * 0.24f)
            lineTo(cx + w * 0.115f, h * 0.35f)
            lineTo(cx + w * 0.09f, h * 0.48f)
            lineTo(cx - w * 0.09f, h * 0.48f)
            close()
        }
        BikeModel.SCOOTER_CLICK -> Path().apply {
            moveTo(cx - w * 0.17f, h * 0.36f)
            lineTo(cx - w * 0.12f, h * 0.22f)
            lineTo(cx + w * 0.12f, h * 0.22f)
            lineTo(cx + w * 0.17f, h * 0.36f)
            lineTo(cx + w * 0.135f, h * 0.51f)
            lineTo(cx - w * 0.135f, h * 0.51f)
            close()
        }
        BikeModel.SPORT_RACING -> Path().apply {
            moveTo(cx - w * 0.12f, h * 0.33f)
            lineTo(cx - w * 0.065f, h * 0.19f)
            lineTo(cx + w * 0.065f, h * 0.19f)
            lineTo(cx + w * 0.12f, h * 0.33f)
            lineTo(cx + w * 0.075f, h * 0.49f)
            lineTo(cx - w * 0.075f, h * 0.49f)
            close()
        }
        BikeModel.PULSAR_NS -> Path().apply {
            moveTo(cx - w * 0.135f, h * 0.36f)
            lineTo(cx - w * 0.085f, h * 0.22f)
            lineTo(cx + w * 0.085f, h * 0.22f)
            lineTo(cx + w * 0.135f, h * 0.36f)
            lineTo(cx + w * 0.095f, h * 0.50f)
            lineTo(cx - w * 0.095f, h * 0.50f)
            close()
        }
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

    // Center brake/tail housing stays unlit so ONLY the turn signal pods illuminate
    val brakeOffColor = Color(0xFF4A1822)
    when (bikeModel) {
        BikeModel.PULSAR_NS -> {
            drawRoundRect(brakeOffColor, Offset(cx - w * 0.07f, h * 0.40f), Size(w * 0.045f, h * 0.055f), CornerRadius(6f, 6f))
            drawRoundRect(brakeOffColor, Offset(cx + w * 0.025f, h * 0.40f), Size(w * 0.045f, h * 0.055f), CornerRadius(6f, 6f))
        }
        BikeModel.SCOOTER_CLICK -> {
            drawRoundRect(brakeOffColor, Offset(cx - w * 0.095f, h * 0.40f), Size(w * 0.19f, h * 0.048f), CornerRadius(10f, 10f))
        }
        else -> {
            drawRoundRect(brakeOffColor, Offset(cx - w * 0.068f, h * 0.415f), Size(w * 0.136f, h * 0.042f), CornerRadius(8f, 8f))
        }
    }

    if (bikeModel != BikeModel.SCOOTER_CLICK) {
        drawLine(
            color = Color(0xFF475569),
            start = Offset(cx - w * 0.085f, h * 0.47f),
            end = Offset(cx - w * (lampSpanX - 0.02f), h * 0.46f),
            strokeWidth = 5f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color(0xFF475569),
            start = Offset(cx + w * 0.085f, h * 0.47f),
            end = Offset(cx + w * (lampSpanX - 0.02f), h * 0.46f),
            strokeWidth = 5f,
            cap = StrokeCap.Round
        )
    }

    val podRadius = if (bikeModel == BikeModel.SPORT_RACING) w * 0.034f else w * 0.040f
    drawLampPod(center = Offset(cx - w * lampSpanX, h * 0.455f), radius = podRadius, color = signalPodColor, glow = ch0Glow)
    drawLampPod(center = Offset(cx + w * lampSpanX, h * 0.455f), radius = podRadius, color = signalPodColor, glow = ch1Glow)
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
