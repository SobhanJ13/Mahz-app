package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Highlight
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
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
import com.example.model.CarBodyColor
import com.example.model.CarModel
import com.example.model.ShowroomCamera
import com.example.model.ShowroomEnv
import com.example.model.ShowroomLightState
import com.example.model.TurnSignalColor
import com.example.model.VehicleType
import com.example.ui.ActiveEffectPattern
import com.example.ui.theme.LedAmber
import com.example.ui.theme.LedCyan
import com.example.ui.theme.LocalCockpitTokens

@Composable
fun VehicleStage(
    vehicleType: VehicleType,
    carModel: CarModel = CarModel.PEUGEOT_405,
    bikeModel: BikeModel = BikeModel.HONDA_CG125,
    bodyColor: CarBodyColor = CarBodyColor.WHITE,
    bikePaintId: String = "orig",
    lamp0On: Boolean,
    lamp1On: Boolean,
    ch0Name: String,
    ch1Name: String,
    signalColor: TurnSignalColor = TurnSignalColor.YELLOW,
    showroomLight: ShowroomLightState = ShowroomLightState(),
    activeEffectPattern: ActiveEffectPattern? = null,
    activeEffectLabel: String? = null,
    isFullscreen: Boolean = false,
    onToggleFullscreen: (() -> Unit)? = null,
    onToggleChannel: ((Int) -> Unit)? = null,
    onSelectCarModel: ((CarModel) -> Unit)? = null,
    onSelectBikeModel: ((BikeModel) -> Unit)? = null,
    onSelectBodyColor: ((CarBodyColor) -> Unit)? = null,
    onSelectBikePaintId: ((String) -> Unit)? = null,
    onSelectSignalColor: ((TurnSignalColor) -> Unit)? = null,
    onHeadModeChange: ((Int) -> Unit)? = null,
    onToggleFog: (() -> Unit)? = null,
    onToggleBrake: (() -> Unit)? = null,
    onToggleReverse: (() -> Unit)? = null,
    onToggleDrive: (() -> Unit)? = null,
    onToggleAutoRotate: (() -> Unit)? = null,
    onEnvChange: ((ShowroomEnv) -> Unit)? = null,
    onCameraChange: ((ShowroomCamera) -> Unit)? = null,
    onFlash: (() -> Unit)? = null,
    onWelcomeShow: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val tokens = LocalCockpitTokens.current
    val is3DBike = vehicleType == VehicleType.BIKE && bikeModel.is3D
    val is3DStage = vehicleType == VehicleType.CAR || is3DBike
    val vehicleStageTag = when {
        vehicleType == VehicleType.CAR -> "${carModel.labelFa} · ${bodyColor.labelFa}"
        is3DBike -> "${bikeModel.labelFa} · سه‌بعدی"
        else -> "نمای عقب ${bikeModel.labelFa}"
    }

    var controlsExpanded by rememberSaveable { mutableStateOf(false) }
    val hasShowroomLightControls = is3DStage && (
        onHeadModeChange != null ||
            onToggleFog != null ||
            onToggleBrake != null ||
            onToggleReverse != null ||
            onToggleDrive != null ||
            onToggleAutoRotate != null ||
            onEnvChange != null ||
            onCameraChange != null ||
            onFlash != null ||
            onWelcomeShow != null
        )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .semantics {
                contentDescription = "پیش‌نمایش زنده چراغ‌های $vehicleStageTag"
            },
        shape = RoundedCornerShape(if (isFullscreen) 18.dp else 24.dp),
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
                .then(if (isFullscreen) Modifier.fillMaxSize() else Modifier)
                .padding(horizontal = 10.dp, vertical = 10.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        when {
                            isFullscreen && is3DStage -> Modifier.weight(1f)
                            is3DStage -> Modifier.height(228.dp)
                            else -> Modifier.height(166.dp)
                        }
                    )
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        if (is3DStage) {
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xFF050810),
                                    Color(0xFF0B111C)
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
                when {
                    vehicleType == VehicleType.CAR -> {
                        Car3DShowroomView(
                            carModel = carModel,
                            bodyColor = bodyColor,
                            signalColor = signalColor,
                            lamp0On = lamp0On,
                            lamp1On = lamp1On,
                            showroomLight = showroomLight,
                            activeEffectPattern = activeEffectPattern,
                            isCompact = !isFullscreen,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    is3DBike -> {
                        Bike3DShowroomView(
                            bikeModel = bikeModel,
                            paintKey = bikePaintId,
                            signalColor = signalColor,
                            lamp0On = lamp0On,
                            lamp1On = lamp1On,
                            showroomLight = showroomLight,
                            activeEffectPattern = activeEffectPattern,
                            isCompact = !isFullscreen,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    else -> {
                        // Crisp automotive LED rise (14ms) & fast optical decay (24ms) for 2D motorcycle preview
                        val ch0Glow by animateFloatAsState(
                            targetValue = if (lamp0On) 1f else 0f,
                            animationSpec = tween(
                                durationMillis = if (lamp0On) 14 else 24,
                                easing = FastOutSlowInEasing
                            ),
                            label = "ch0Glow"
                        )
                        val ch1Glow by animateFloatAsState(
                            targetValue = if (lamp1On) 1f else 0f,
                            animationSpec = tween(
                                durationMillis = if (lamp1On) 14 else 24,
                                easing = FastOutSlowInEasing
                            ),
                            label = "ch1Glow"
                        )
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawStageGrid()
                            drawMotorcycleRear(ch0Glow, ch1Glow, bikeModel, signalColor)
                        }
                    }
                }

                // Subtle vehicle model + color tag in top-start corner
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
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                // Top-end overlay: active effect badge + 3D fullscreen expand button
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = 6.dp, top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (!activeEffectLabel.isNullOrBlank()) {
                        Surface(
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

                    if (is3DStage && onToggleFullscreen != null) {
                        IconButton(
                            onClick = onToggleFullscreen,
                            modifier = Modifier.testTag("toggle_fullscreen_showroom")
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color(0xBA0E1420),
                                border = BorderStroke(1.dp, Color(0xFF2B3952))
                            ) {
                                Icon(
                                    imageVector = if (isFullscreen) {
                                        Icons.Default.FullscreenExit
                                    } else {
                                        Icons.Default.Fullscreen
                                    },
                                    contentDescription = if (isFullscreen) {
                                        "خروج از نمای تمام‌صفحه سه‌بعدی"
                                    } else {
                                        "بزرگ‌نمایی نمای سه‌بعدی"
                                    },
                                    tint = LedCyan,
                                    modifier = Modifier
                                        .padding(6.dp)
                                        .size(18.dp)
                                )
                            }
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
                Spacer(modifier = Modifier.height(6.dp))
            }

            if (vehicleType == VehicleType.CAR && onSelectBodyColor != null) {
                CarBodyColorStrip(
                    selectedColor = bodyColor,
                    onSelectColor = onSelectBodyColor
                )
                Spacer(modifier = Modifier.height(2.dp))
            } else if (is3DBike && onSelectBikePaintId != null) {
                BikeBodyColorStrip(
                    selectedPaintId = bikePaintId,
                    onSelectPaintId = onSelectBikePaintId
                )
                Spacer(modifier = Modifier.height(2.dp))
            }

            if (hasShowroomLightControls) {
                if (!isFullscreen) {
                    ShowroomControlsHeaderBar(
                        headMode = showroomLight.headMode,
                        expanded = controlsExpanded,
                        onToggleExpanded = { controlsExpanded = !controlsExpanded },
                        onFlash = onFlash
                    )
                }

                AnimatedVisibility(
                    visible = isFullscreen || controlsExpanded,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    ShowroomLightAndCameraPanel(
                        carModel = carModel,
                        showroomLight = showroomLight,
                        isFullscreen = isFullscreen,
                        isBikeMode = is3DBike,
                        onHeadModeChange = onHeadModeChange,
                        onToggleFog = onToggleFog,
                        onToggleBrake = onToggleBrake,
                        onToggleReverse = onToggleReverse,
                        onToggleDrive = onToggleDrive,
                        onToggleAutoRotate = onToggleAutoRotate,
                        onEnvChange = onEnvChange,
                        onCameraChange = onCameraChange,
                        onFlash = onFlash,
                        onWelcomeShow = onWelcomeShow
                    )
                }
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
private fun CarBodyColorStrip(
    selectedColor: CarBodyColor,
    onSelectColor: (CarBodyColor) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "رنگ بدنه:",
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFF9BA8BE)
        )
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CarBodyColor.entries.forEach { paint ->
                val selected = paint == selectedColor
                val swatchColor = Color(paint.swatchArgb)
                val isLightSwatch = paint == CarBodyColor.WHITE || paint == CarBodyColor.SILVER || paint == CarBodyColor.CHAMPAGNE
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .clickable { onSelectColor(paint) }
                        .testTag("body_color_${paint.id}")
                        .semantics {
                            contentDescription = "رنگ بدنه ${paint.labelFa}"
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(swatchColor)
                            .border(
                                width = if (selected) 2.2.dp else 1.dp,
                                color = if (selected) LedCyan else Color(0xFF3E4E68),
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (selected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = if (isLightSwatch) Color(0xFF0A1220) else Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BikeBodyColorStrip(
    selectedPaintId: String,
    onSelectPaintId: (String) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "رنگ بدنه:",
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFF9BA8BE)
        )
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ShowroomActionChip(
                label = "رنگ اصلی",
                selected = selectedPaintId == "orig",
                accent = LedAmber,
                testTag = "bike_color_orig",
                onClick = { onSelectPaintId("orig") }
            )
            CarBodyColor.entries.forEach { paint ->
                val selected = selectedPaintId == paint.id
                val swatchColor = Color(paint.swatchArgb)
                val isLightSwatch = paint == CarBodyColor.WHITE || paint == CarBodyColor.SILVER || paint == CarBodyColor.CHAMPAGNE
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .clickable { onSelectPaintId(paint.id) }
                        .testTag("bike_color_${paint.id}")
                        .semantics {
                            contentDescription = "رنگ بدنه موتور ${paint.labelFa}"
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(swatchColor)
                            .border(
                                width = if (selected) 2.2.dp else 1.dp,
                                color = if (selected) LedAmber else Color(0xFF3E4E68),
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (selected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = if (isLightSwatch) Color(0xFF0A1220) else Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShowroomControlsHeaderBar(
    headMode: Int,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onFlash: (() -> Unit)?
) {
    val headLabel = when (headMode) {
        0 -> "خاموش"
        1 -> "دی‌لایت"
        2 -> "نور پایین"
        else -> "نور بالا"
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onToggleExpanded)
                .testTag("toggle_showroom_controls"),
            contentAlignment = Alignment.CenterStart
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (expanded) Color(0xFF132236) else Color(0xFF0E1420),
                border = BorderStroke(
                    1.dp,
                    if (expanded) LedCyan.copy(alpha = 0.65f) else Color(0xFF233047)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Highlight,
                            contentDescription = null,
                            tint = LedCyan,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "چراغ‌ها و دوربین ($headLabel)",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFD5DFEF),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (expanded) "بستن تنظیمات چراغ و دوربین" else "باز کردن تنظیمات چراغ و دوربین",
                        tint = Color(0xFF9BA8BE),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        if (onFlash != null) {
            Spacer(modifier = Modifier.width(6.dp))
            ShowroomActionChip(
                label = "چراغ زدن",
                selected = false,
                accent = LedAmber,
                icon = Icons.Default.Bolt,
                testTag = "showroom_flash_quick_button",
                onClick = onFlash
            )
        }
    }
}

@Composable
fun ShowroomLightAndCameraPanel(
    carModel: CarModel,
    showroomLight: ShowroomLightState,
    isFullscreen: Boolean,
    showFlashChip: Boolean = isFullscreen,
    isBikeMode: Boolean = false,
    onHeadModeChange: ((Int) -> Unit)?,
    onToggleFog: (() -> Unit)?,
    onToggleBrake: (() -> Unit)?,
    onToggleReverse: (() -> Unit)?,
    onToggleDrive: (() -> Unit)?,
    onToggleAutoRotate: (() -> Unit)?,
    onEnvChange: ((ShowroomEnv) -> Unit)?,
    onCameraChange: ((ShowroomCamera) -> Unit)?,
    onFlash: (() -> Unit)?,
    onWelcomeShow: (() -> Unit)?
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isFullscreen) {
                    Modifier
                        .heightIn(max = 220.dp)
                        .verticalScroll(rememberScrollState())
                } else {
                    Modifier
                }
            )
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (onHeadModeChange != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val headModes = listOf(
                    0 to "خاموش",
                    1 to "دی‌لایت",
                    2 to "نور پایین",
                    3 to "نور بالا"
                )
                headModes.forEach { (mode, label) ->
                    ShowroomActionChip(
                        label = label,
                        selected = showroomLight.headMode == mode,
                        accent = if (mode == 3) Color(0xFFE0F2FE) else LedCyan,
                        testTag = "showroom_head_$mode",
                        onClick = { onHeadModeChange(mode) }
                    )
                }
                if (onFlash != null && showFlashChip) {
                    ShowroomActionChip(
                        label = "چراغ زدن",
                        selected = false,
                        accent = LedAmber,
                        icon = Icons.Default.Bolt,
                        testTag = "showroom_flash_button",
                        onClick = onFlash
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!isBikeMode && onToggleFog != null) {
                ShowroomActionChip(
                    label = if (carModel.hasFog) "مه‌شکن" else "مه‌شکن (ندارد)",
                    selected = showroomLight.fogOn && carModel.hasFog,
                    enabled = carModel.hasFog,
                    accent = LedAmber,
                    testTag = "showroom_fog_button",
                    onClick = onToggleFog
                )
            }
            if (onToggleBrake != null) {
                ShowroomActionChip(
                    label = "ترمز",
                    selected = showroomLight.brakeOn,
                    accent = Color(0xFFFF4D5A),
                    testTag = "showroom_brake_button",
                    onClick = onToggleBrake
                )
            }
            if (!isBikeMode && onToggleReverse != null) {
                ShowroomActionChip(
                    label = "دنده عقب",
                    selected = showroomLight.reverseOn,
                    accent = Color(0xFFF1F5F9),
                    testTag = "showroom_reverse_button",
                    onClick = onToggleReverse
                )
            }
            if (!isBikeMode && onToggleDrive != null) {
                ShowroomActionChip(
                    label = "چرخ‌ها",
                    selected = showroomLight.driveOn,
                    accent = LedCyan,
                    testTag = "showroom_drive_button",
                    onClick = onToggleDrive
                )
            }
            if (onToggleAutoRotate != null) {
                ShowroomActionChip(
                    label = "چرخش خودکار",
                    selected = showroomLight.autoRotate,
                    accent = LedCyan,
                    testTag = "showroom_rotate_button",
                    onClick = onToggleAutoRotate
                )
            }
            if (onWelcomeShow != null) {
                ShowroomActionChip(
                    label = "نمایشی",
                    selected = false,
                    accent = LedAmber,
                    icon = Icons.Default.AutoAwesome,
                    testTag = "showroom_welcome_button",
                    onClick = onWelcomeShow
                )
            }
        }

        if (onEnvChange != null || onCameraChange != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                onEnvChange?.let { changeEnv ->
                    ShowroomEnv.entries.forEach { env ->
                        ShowroomActionChip(
                            label = env.labelFa,
                            selected = showroomLight.env == env,
                            accent = LedAmber,
                            testTag = "showroom_env_${env.id}",
                            onClick = { changeEnv(env) }
                        )
                    }
                }
                if (onEnvChange != null && onCameraChange != null) {
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(16.dp)
                            .background(Color(0xFF2B3952))
                    )
                }
                onCameraChange?.let { changeCam ->
                    ShowroomCamera.entries.forEach { cam ->
                        ShowroomActionChip(
                            label = cam.labelFa,
                            selected = showroomLight.camera == cam,
                            accent = LedCyan,
                            testTag = "showroom_cam_${cam.id}",
                            onClick = { changeCam(cam) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ShowroomActionChip(
    label: String,
    selected: Boolean,
    accent: Color,
    enabled: Boolean = true,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    testTag: String,
    onClick: () -> Unit
) {
    val bgColor by animateColorAsState(
        targetValue = if (selected && enabled) accent.copy(alpha = 0.20f) else Color(0xFF0E1420),
        animationSpec = tween(140),
        label = "showroomChipBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected && enabled) accent.copy(alpha = 0.9f) else Color(0xFF233047),
        animationSpec = tween(140),
        label = "showroomChipBorder"
    )
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .alpha(if (enabled) 1f else 0.45f)
            .clip(RoundedCornerShape(99.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(testTag),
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
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (selected || !enabled) accent else accent.copy(alpha = 0.9f),
                        modifier = Modifier.size(13.dp)
                    )
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected && enabled) accent else Color(0xFFABB8CE),
                    maxLines = 1
                )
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
                        if (model.is3D) {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = if (selected) LedAmber.copy(alpha = 0.24f) else LedCyan.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = "3D",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) LedAmber else LedCyan,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                )
                            }
                        }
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
    val bg = if (isOn) accent.copy(alpha = 0.18f) else Color(0xFF111826)
    val borderColor = if (isOn) accent else Color(0xFF233047)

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
        BikeModel.PULSAR_NS -> 0.140f
        BikeModel.SCOOTER_CLICK -> 0.125f
        BikeModel.SPORT_RACING -> 0.165f
        else -> 0.112f
    }
    val lampSpanX = when (bikeModel) {
        BikeModel.PULSAR_NS -> 0.21f
        BikeModel.SCOOTER_CLICK -> 0.165f
        BikeModel.SPORT_RACING -> 0.19f
        else -> 0.20f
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

    val barWidth = if (bikeModel == BikeModel.SPORT_RACING) 0.42f else 0.50f
    drawRoundRect(
        color = Color(0xFF2B374C),
        topLeft = Offset(cx - w * (barWidth / 2f), h * 0.26f),
        size = Size(w * barWidth, h * 0.036f),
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

    val tailPath = when (bikeModel) {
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
        else -> Path().apply {
            moveTo(cx - w * 0.115f, h * 0.35f)
            lineTo(cx - w * 0.095f, h * 0.24f)
            lineTo(cx + w * 0.095f, h * 0.24f)
            lineTo(cx + w * 0.115f, h * 0.35f)
            lineTo(cx + w * 0.09f, h * 0.48f)
            lineTo(cx - w * 0.09f, h * 0.48f)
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
