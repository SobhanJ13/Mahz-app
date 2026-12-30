package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.CloseFullscreen
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Highlight
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.BikeModel
import com.example.model.CarBodyColor
import com.example.model.CarModel
import com.example.model.ShowroomCamera
import com.example.model.ShowroomEnv
import com.example.model.ShowroomLightState
import com.example.model.SignalLamp
import com.example.model.SignalPosition
import com.example.model.TurnSignalColor
import com.example.model.VehicleType
import com.example.ui.ActiveEffectPattern
import com.example.ui.LampVisualState
import com.example.ui.theme.LedAmber
import com.example.ui.theme.LedCyan
import com.example.ui.theme.LocalCockpitTokens
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

@Composable
fun VehicleStage(
    vehicleType: VehicleType,
    carModel: CarModel = CarModel.PEUGEOT_405,
    bikeModel: BikeModel = BikeModel.HONDA_CG125,
    bodyColor: CarBodyColor = CarBodyColor.WHITE,
    bikePaintId: String = "orig",
    lamp0On: Boolean = false,
    lamp1On: Boolean = false,
    ch0Name: String,
    ch1Name: String,
    signalColor: TurnSignalColor = TurnSignalColor.YELLOW,
    signalPositions: Set<SignalPosition> = SignalPosition.ALL,
    signalLamps: Set<SignalLamp> = SignalLamp.fromPositions(signalPositions),
    showroomLight: ShowroomLightState = ShowroomLightState(),
    activeEffectPattern: ActiveEffectPattern? = null,
    activeEffectLabel: String? = null,
    lampStateFlow: StateFlow<LampVisualState>? = null,
    activeEffectPatternFlow: StateFlow<ActiveEffectPattern?>? = null,
    activeEffectLabelFlow: Flow<String?>? = null,
    isFullscreen: Boolean = false,
    onToggleFullscreen: (() -> Unit)? = null,
    onToggleGuides: (() -> Unit)? = null,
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
    val stageBorderBrush = remember(tokens.rimHighlight) {
        Brush.verticalGradient(listOf(tokens.rimHighlight, Color(0xFF233047)))
    }
    val stageBackdropBrush3D = remember {
        Brush.verticalGradient(listOf(Color(0xFF050810), Color(0xFF0B111C)))
    }
    val stageBackdropBrush2D = remember {
        Brush.verticalGradient(listOf(Color(0xFF0C121E), Color(0xFF05080E)))
    }
    val is3DBike = vehicleType == VehicleType.BIKE && bikeModel.is3D
    val is3DStage = vehicleType == VehicleType.CAR || is3DBike
    val vehicleStageTag = when {
        vehicleType == VehicleType.CAR -> "${carModel.labelFa} · ${bodyColor.labelFa}"
        is3DBike -> "${bikeModel.labelFa} · سه‌بعدی"
        else -> "نمای عقب ${bikeModel.labelFa}"
    }

    var controlsExpanded by rememberSaveable { mutableStateOf(false) }
    var is3DHidden by rememberSaveable { mutableStateOf(false) }
    var localShowGuides by rememberSaveable { mutableStateOf(showroomLight.showGuides) }
    val effectiveShowGuides = if (onToggleGuides != null) showroomLight.showGuides else localShowGuides
    val effectiveShowroomLight = remember(showroomLight, effectiveShowGuides) {
        if (showroomLight.showGuides == effectiveShowGuides) showroomLight
        else showroomLight.copy(showGuides = effectiveShowGuides)
    }
    val hide3DView = is3DStage && is3DHidden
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
            brush = stageBorderBrush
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
                            hide3DView -> Modifier.height(54.dp)
                            isFullscreen && is3DStage -> Modifier.weight(1f)
                            is3DStage -> Modifier.height(228.dp)
                            else -> Modifier.height(166.dp)
                        }
                    )
                    .clip(RoundedCornerShape(18.dp))
                    .background(if (is3DStage) stageBackdropBrush3D else stageBackdropBrush2D)
            ) {
                if (!hide3DView) {
                    ShowroomStageCanvas(
                        vehicleType = vehicleType,
                        carModel = carModel,
                        bikeModel = bikeModel,
                        bodyColor = bodyColor,
                        bikePaintId = bikePaintId,
                        signalColor = signalColor,
                        signalPositions = signalPositions,
                        signalLamps = signalLamps,
                        lamp0On = lamp0On,
                        lamp1On = lamp1On,
                        lampStateFlow = lampStateFlow,
                        showroomLight = effectiveShowroomLight,
                        activeEffectPattern = activeEffectPattern,
                        activeEffectPatternFlow = activeEffectPatternFlow,
                        isFullscreen = isFullscreen
                    )
                }

                // Subtle vehicle model + color tag in top-start corner
                Surface(
                    modifier = Modifier
                        .align(if (hide3DView) Alignment.CenterStart else Alignment.TopStart)
                        .padding(start = 10.dp, top = if (hide3DView) 0.dp else 8.dp),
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

                // Top-end overlay: active effect badge + 3D visibility eye button + 3D fullscreen expand button
                Row(
                    modifier = Modifier
                        .align(if (hide3DView) Alignment.CenterEnd else Alignment.TopEnd)
                        .padding(end = 6.dp, top = if (hide3DView) 0.dp else 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    StageEffectLabelBadge(
                        staticLabel = activeEffectLabel,
                        labelFlow = activeEffectLabelFlow
                    )

                    if (is3DStage) {
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .clickable {
                                    val nextHidden = !is3DHidden
                                    is3DHidden = nextHidden
                                    if (nextHidden && isFullscreen) {
                                        onToggleFullscreen?.invoke()
                                    }
                                }
                                .testTag("toggle_3d_visibility_showroom"),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xBA0E1420))
                                    .border(1.dp, Color(0xFF2B3952), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (hide3DView) {
                                        Icons.Default.VisibilityOff
                                    } else {
                                        Icons.Default.Visibility
                                    },
                                    contentDescription = if (hide3DView) {
                                        "نمایش نمای سه‌بعدی"
                                    } else {
                                        "مخفی کردن نمای سه‌بعدی"
                                    },
                                    tint = if (hide3DView) Color(0xFF9BA8BE) else LedCyan,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }

                        if (!hide3DView) {
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .clickable {
                                        if (onToggleGuides != null) {
                                            onToggleGuides()
                                        } else {
                                            localShowGuides = !localShowGuides
                                        }
                                    }
                                    .testTag("toggle_3d_guides_showroom"),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (effectiveShowGuides) Color(0xD9102336) else Color(0xBA0E1420)
                                        )
                                        .border(
                                            1.dp,
                                            if (effectiveShowGuides) LedCyan.copy(alpha = 0.8f) else Color(0xFF2B3952),
                                            CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Info,
                                        contentDescription = if (effectiveShowGuides) {
                                            "مخفی کردن راهنمای اجزای چراغ"
                                        } else {
                                            "نمایش راهنمای اجزای چراغ"
                                        },
                                        tint = if (effectiveShowGuides) LedCyan else Color(0xFF9BA8BE),
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (is3DStage && onToggleFullscreen != null) {
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .clickable {
                                    if (is3DHidden) {
                                        is3DHidden = false
                                    }
                                    onToggleFullscreen()
                                }
                                .testTag("toggle_fullscreen_showroom"),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xBA0E1420))
                                    .border(1.dp, Color(0xFF2B3952), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isFullscreen) {
                                        Icons.Default.CloseFullscreen
                                    } else {
                                        Icons.Default.OpenInFull
                                    },
                                    contentDescription = if (isFullscreen) {
                                        "خروج از نمای تمام‌صفحه سه‌بعدی"
                                    } else {
                                        "بزرگ‌نمایی نمای سه‌بعدی"
                                    },
                                    tint = LedCyan,
                                    modifier = Modifier.size(17.dp)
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
            StageChannelPillsRow(
                ch0Name = ch0Name,
                ch1Name = ch1Name,
                lamp0On = lamp0On,
                lamp1On = lamp1On,
                lampStateFlow = lampStateFlow,
                signalPillAccent = signalPillAccent,
                onToggleChannel = onToggleChannel
            )
        }
    }
}

@Composable
private fun ShowroomStageCanvas(
    vehicleType: VehicleType,
    carModel: CarModel,
    bikeModel: BikeModel,
    bodyColor: CarBodyColor,
    bikePaintId: String,
    signalColor: TurnSignalColor,
    signalPositions: Set<SignalPosition>,
    signalLamps: Set<SignalLamp>,
    lamp0On: Boolean,
    lamp1On: Boolean,
    lampStateFlow: StateFlow<LampVisualState>?,
    showroomLight: ShowroomLightState,
    activeEffectPattern: ActiveEffectPattern?,
    activeEffectPatternFlow: StateFlow<ActiveEffectPattern?>?,
    isFullscreen: Boolean
) {
    val resolvedPattern = if (activeEffectPatternFlow != null) {
        activeEffectPatternFlow.collectAsStateWithLifecycle().value
    } else {
        activeEffectPattern
    }
    when (vehicleType) {
        VehicleType.CAR -> Car3DShowroomView(
            carModel = carModel,
            bodyColor = bodyColor,
            signalColor = signalColor,
            signalPositions = signalPositions,
            signalLamps = signalLamps,
            lamp0On = lamp0On,
            lamp1On = lamp1On,
            showroomLight = showroomLight,
            activeEffectPattern = resolvedPattern,
            isCompact = !isFullscreen,
            lampStateFlow = lampStateFlow,
            modifier = Modifier.fillMaxSize()
        )
        else -> Bike3DShowroomView(
            bikeModel = bikeModel,
            paintKey = bikePaintId,
            signalColor = signalColor,
            signalPositions = signalPositions,
            signalLamps = signalLamps,
            lamp0On = lamp0On,
            lamp1On = lamp1On,
            showroomLight = showroomLight,
            activeEffectPattern = resolvedPattern,
            isCompact = !isFullscreen,
            lampStateFlow = lampStateFlow,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
private fun StageEffectLabelBadge(
    staticLabel: String?,
    labelFlow: Flow<String?>?
) {
    val resolvedLabel = if (labelFlow != null) {
        labelFlow.collectAsStateWithLifecycle(initialValue = staticLabel).value
    } else {
        staticLabel
    }
    if (!resolvedLabel.isNullOrBlank()) {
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
                    text = resolvedLabel,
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

@Composable
private fun StageChannelPillsRow(
    ch0Name: String,
    ch1Name: String,
    lamp0On: Boolean,
    lamp1On: Boolean,
    lampStateFlow: StateFlow<LampVisualState>?,
    signalPillAccent: Color,
    onToggleChannel: ((Int) -> Unit)?
) {
    val lamps = lampStateFlow?.collectAsStateWithLifecycle()?.value
    val ch0On = lamps?.lamp0On ?: lamp0On
    val ch1On = lamps?.lamp1On ?: lamp1On
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ChannelStagePill(
                name = ch0Name,
                isOn = ch0On,
                accent = signalPillAccent,
                modifier = Modifier
                    .weight(1f)
                    .testTag("stage_channel_0"),
                onClick = onToggleChannel?.let { { it(0) } }
            )
            ChannelStagePill(
                name = ch1Name,
                isOn = ch1On,
                accent = signalPillAccent,
                modifier = Modifier
                    .weight(1f)
                    .testTag("stage_channel_1"),
                onClick = onToggleChannel?.let { { it(1) } }
            )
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
