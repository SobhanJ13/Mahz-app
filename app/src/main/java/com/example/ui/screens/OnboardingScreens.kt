package com.example.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.BikeModel
import com.example.model.CarBodyColor
import com.example.model.CarModel
import com.example.model.ConnectionMode
import com.example.model.ShowroomCamera
import com.example.model.ShowroomEnv
import com.example.model.ShowroomLightState
import com.example.model.SignalLamp
import com.example.model.SignalPosition
import com.example.model.TurnSignalColor
import com.example.model.VehicleType
import com.example.ui.LampVisualState
import com.example.ui.components.CockpitCard
import com.example.ui.components.OfflineCarRunnerGame
import com.example.ui.components.PulsingDot
import com.example.ui.components.VehicleStage
import com.example.ui.theme.LedAmber
import com.example.ui.theme.LedCyan
import com.example.ui.theme.LocalCockpitTokens
import com.example.ui.theme.SpaceGroteskFontFamily
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

@Composable
fun ConnectionScreen(
    deviceIp: String,
    connectionMode: ConnectionMode,
    isWifiConnected: Boolean,
    onRetry: () -> Unit,
    onEnableDemo: () -> Unit,
    onSaveIp: (String) -> Unit
) {
    val context = LocalContext.current
    var showIpDialog by remember { mutableStateOf(false) }

    val pulse = rememberInfiniteTransition(label = "connRadar")
    val ringScale by pulse.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.18f,
        animationSpec = infiniteRepeatable(tween(1400), RepeatMode.Reverse),
        label = "ringScale"
    )
    val accent = if (isWifiConnected) LedCyan else LedAmber

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (!isWifiConnected) {
            OfflineCarRunnerGame(
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(14.dp))
        } else {
            // Radar beacon emblem while actively searching for kit on Wi-Fi
            Box(
                modifier = Modifier.size(124.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(116.dp)
                        .scale(ringScale)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(accent.copy(alpha = 0.22f), Color.Transparent)
                            )
                        )
                )
                Surface(
                    modifier = Modifier.size(86.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.5.dp, accent.copy(alpha = 0.5f))
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (connectionMode == ConnectionMode.CHECKING) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(40.dp),
                                color = LedCyan,
                                strokeWidth = 3.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Wifi,
                                contentDescription = "وای‌فای متصل است",
                                tint = accent,
                                modifier = Modifier.size(38.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }

        Surface(
            shape = RoundedCornerShape(99.dp),
            color = accent.copy(alpha = 0.12f),
            border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PulsingDot(color = accent, animate = true, size = 7.dp)
                if (!isWifiConnected) {
                    Icon(
                        imageVector = Icons.Default.WifiOff,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(14.dp)
                    )
                }
                Text(
                    text = if (isWifiConnected) "وای‌فای متصل است · در حال جستجوی کیت…" else "وای‌فای گوشی متصل نیست",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = if (isWifiConnected) "در انتظار پاسخ کیت Mahz" else "به وای‌فای کیت وصل شوید",
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "وای‌فای گوشی را به شبکه کیت ESP-07 وصل کنید (نام شبکه روی کیت یا کارتن نوشته شده است). با اتصال، برنامه به‌صورت زنده ادامه می‌دهد.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(20.dp))

        CockpitCard(contentPadding = 14.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(LedCyan.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Router,
                            contentDescription = null,
                            tint = LedCyan,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "آدرس کیت در شبکه",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "http://$deviceIp",
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium,
                            color = LedCyan
                        )
                    }
                }
                IconButton(
                    onClick = { showIpDialog = true },
                    modifier = Modifier.testTag("edit_ip_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "ویرایش آدرس IP",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        Button(
            onClick = onRetry,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .minimumInteractiveComponentSize()
                .testTag("retry_connection_button"),
            shape = RoundedCornerShape(16.dp)
        ) {
            Icon(Icons.Default.Refresh, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("تلاش دوباره", style = MaterialTheme.typography.labelLarge)
        }

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedButton(
            onClick = {
                runCatching {
                    context.startActivity(Intent(Settings.ACTION_WIFI_SETTINGS))
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .minimumInteractiveComponentSize()
                .testTag("open_wifi_settings_button"),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Icon(Icons.Default.Wifi, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("باز کردن تنظیمات وای‌فای گوشی", style = MaterialTheme.typography.labelLarge)
        }

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedButton(
            onClick = onEnableDemo,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .minimumInteractiveComponentSize()
                .testTag("demo_mode_button"),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = LedAmber.copy(alpha = 0.08f),
                contentColor = LedAmber
            ),
            border = BorderStroke(1.dp, LedAmber.copy(alpha = 0.55f))
        ) {
            Icon(Icons.Default.Science, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("حالت آزمایشی (بدون دستگاه)", style = MaterialTheme.typography.labelLarge)
        }
    }

    if (showIpDialog) {
        var ipInput by remember(deviceIp) { mutableStateOf(deviceIp) }
        AlertDialog(
            onDismissRequest = { showIpDialog = false },
            title = { Text("تغییر آدرس IP کیت") },
            text = {
                OutlinedTextField(
                    value = ipInput,
                    onValueChange = { ipInput = it },
                    label = { Text("آدرس IP (پیش‌فرض 192.168.4.1)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onSaveIp(ipInput)
                    showIpDialog = false
                }) {
                    Text("ذخیره و بررسی")
                }
            },
            dismissButton = {
                TextButton(onClick = { showIpDialog = false }) {
                    Text("انصراف")
                }
            }
        )
    }
}

@Composable
fun VehiclePickerScreen(
    selectedVehicle: VehicleType? = null,
    onSelectVehicle: (VehicleType) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "کیت روی چه وسیله‌ای نصب است؟",
            style = MaterialTheme.typography.headlineMedium
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "ابتدا مشخص کنید دستگاه روی ماشین نصب شده یا موتور.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(24.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            VehicleChoiceCard(
                title = "ماشین",
                subtitle = "پژو ۴۰۵، پارس، ۱۱۱، سمند، ۱۳۱ و دنا",
                badge = "CAR",
                icon = Icons.Default.DirectionsCar,
                accent = LedCyan,
                selected = selectedVehicle == VehicleType.CAR,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .testTag("pick_car_button"),
                onClick = { onSelectVehicle(VehicleType.CAR) }
            )
            VehicleChoiceCard(
                title = "موتور",
                subtitle = "هوندا ۱۲۵، پالس، اسکوتر و ریس",
                badge = "BIKE",
                icon = Icons.Default.TwoWheeler,
                accent = LedAmber,
                selected = selectedVehicle == VehicleType.BIKE,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .testTag("pick_bike_button"),
                onClick = { onSelectVehicle(VehicleType.BIKE) }
            )
        }
    }
}

@Composable
private fun VehicleChoiceCard(
    title: String,
    subtitle: String,
    badge: String,
    icon: ImageVector,
    accent: Color,
    selected: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val tokens = LocalCockpitTokens.current
    val outlineColor = MaterialTheme.colorScheme.outline
    val borderBrush = remember(accent, selected, outlineColor) {
        Brush.verticalGradient(
            listOf(
                accent.copy(alpha = if (selected) 0.95f else 0.7f),
                if (selected) accent.copy(alpha = 0.45f) else outlineColor
            )
        )
    }
    val cardBgBrush = remember(accent, tokens.isDark, tokens.cardGlassBottom) {
        Brush.verticalGradient(
            listOf(
                accent.copy(alpha = if (tokens.isDark) 0.16f else 0.10f),
                tokens.cardGlassBottom
            )
        )
    }
    val iconGlowBrush = remember(accent) {
        Brush.radialGradient(
            listOf(accent.copy(alpha = 0.30f), accent.copy(alpha = 0.08f))
        )
    }
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(24.dp),
        color = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(
            width = 1.5.dp,
            brush = borderBrush
        ),
        tonalElevation = 4.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(cardBgBrush)
                .padding(vertical = 26.dp, horizontal = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Top
        ) {
            Surface(
                shape = RoundedCornerShape(99.dp),
                color = accent.copy(alpha = 0.16f)
            ) {
                Text(
                    text = badge,
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(iconGlowBrush),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier.size(38.dp)
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun VehicleModelPickerScreen(
    vehicleType: VehicleType,
    carModel: CarModel,
    bikeModel: BikeModel,
    bodyColor: CarBodyColor = CarBodyColor.WHITE,
    bikePaintId: String = "orig",
    signalColor: TurnSignalColor = TurnSignalColor.YELLOW,
    signalPositions: Set<SignalPosition> = SignalPosition.ALL,
    signalLamps: Set<SignalLamp> = SignalLamp.fromPositions(signalPositions),
    showroomLight: ShowroomLightState = ShowroomLightState(),
    onSelectCarModel: (CarModel) -> Unit,
    onSelectBikeModel: (BikeModel) -> Unit,
    onSelectBodyColor: (CarBodyColor) -> Unit = {},
    onSelectBikePaintId: (String) -> Unit = {},
    onSelectSignalColor: (TurnSignalColor) -> Unit = {},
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
    onContinue: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val isCar = vehicleType == VehicleType.CAR
    val accent = if (isCar) LedCyan else LedAmber

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("back_to_vehicle_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "بازگشت")
            }
            Column {
                Text(
                    text = if (isCar) "انتخاب نوع ماشین" else "انتخاب نوع موتور",
                    style = MaterialTheme.typography.headlineSmall
                )
                Text(
                    text = if (isCar) {
                        "مدل خودروی خود را برای پیش‌نمایش دقیق انتخاب کنید"
                    } else {
                        "سبک موتور خود را برای نمایش نمای عقب انتخاب کنید"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        VehicleStage(
            vehicleType = vehicleType,
            carModel = carModel,
            bikeModel = bikeModel,
            bodyColor = bodyColor,
            bikePaintId = bikePaintId,
            lamp0On = true,
            lamp1On = true,
            ch0Name = "چراغ چپ",
            ch1Name = "چراغ راست",
            signalColor = signalColor,
            signalPositions = signalPositions,
            signalLamps = signalLamps,
            showroomLight = showroomLight,
            onSelectBodyColor = onSelectBodyColor,
            onSelectBikePaintId = onSelectBikePaintId,
            onSelectSignalColor = onSelectSignalColor,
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

        Spacer(modifier = Modifier.height(14.dp))

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (isCar) {
                CarModel.entries.forEach { model ->
                    VehicleModelOptionCard(
                        title = model.labelFa,
                        subtitle = model.subtitleFa,
                        icon = Icons.Default.DirectionsCar,
                        accent = accent,
                        selected = model == carModel,
                        testTag = "select_car_model_${model.id}",
                        onClick = { onSelectCarModel(model) }
                    )
                }
            } else {
                BikeModel.entries.forEach { model ->
                    VehicleModelOptionCard(
                        title = model.labelFa,
                        subtitle = model.subtitleFa,
                        icon = Icons.Default.TwoWheeler,
                        accent = accent,
                        selected = model == bikeModel,
                        badgeText = if (model.is3D) "3D" else null,
                        testTag = "select_bike_model_${model.id}",
                        onClick = { onSelectBikeModel(model) }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        Button(
            onClick = onContinue,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .minimumInteractiveComponentSize()
                .testTag("proceed_to_calibration_button"),
            shape = RoundedCornerShape(16.dp)
        ) {
            Text("ادامه به کالیبره چراغ‌ها", style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun VehicleModelOptionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    selected: Boolean,
    badgeText: String? = null,
    testTag: String,
    onClick: () -> Unit
) {
    val bgColor by animateColorAsState(
        targetValue = if (selected) accent.copy(alpha = 0.13f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        animationSpec = tween(160),
        label = "modelCardBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.7f),
        animationSpec = tween(160),
        label = "modelCardBorder"
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(18.dp),
        color = bgColor,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.5.dp, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = if (selected) 0.22f else 0.10f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (selected) accent else MaterialTheme.colorScheme.onSurface
                    )
                    if (!badgeText.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (selected) accent.copy(alpha = 0.24f) else LedCyan.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = badgeText,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) accent else LedCyan,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(if (selected) accent else MaterialTheme.colorScheme.surface),
                contentAlignment = Alignment.Center
            ) {
                if (selected) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "انتخاب شده",
                        tint = Color(0xFF06101C),
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun ChannelNamingScreen(
    vehicleType: VehicleType,
    carModel: CarModel = CarModel.PEUGEOT_405,
    bikeModel: BikeModel = BikeModel.HONDA_CG125,
    bodyColor: CarBodyColor = CarBodyColor.WHITE,
    bikePaintId: String = "orig",
    lamp0On: Boolean = false,
    lamp1On: Boolean = false,
    lampStateFlow: StateFlow<LampVisualState>? = null,
    ch0Name: String,
    ch1Name: String,
    signalColor: TurnSignalColor = TurnSignalColor.YELLOW,
    signalPositions: Set<SignalPosition> = SignalPosition.ALL,
    signalLamps: Set<SignalLamp> = SignalLamp.fromPositions(signalPositions),
    showroomLight: ShowroomLightState = ShowroomLightState(),
    swapChannels: Boolean = false,
    commandStatus: String = "",
    onTestChannel: (Int) -> Unit,
    onNameChange: (Int, String) -> Unit,
    onSelectBodyColor: (CarBodyColor) -> Unit = {},
    onSelectSignalColor: (TurnSignalColor) -> Unit = {},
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
    onToggleSwapChannels: () -> Unit = {},
    onSave: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val ch0OnFlow = remember(lampStateFlow) {
        lampStateFlow?.map { it.lamp0On }?.distinctUntilChanged()
    }
    val ch1OnFlow = remember(lampStateFlow) {
        lampStateFlow?.map { it.lamp1On }?.distinctUntilChanged()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("back_to_model_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "بازگشت")
            }
            Column {
                Text(
                    text = "کالیبره چراغ‌ها",
                    style = MaterialTheme.typography.headlineSmall
                )
                Text(
                    text = "تست، نام‌گذاری و تنظیم جهت چپ و راست",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "روی هر دکمه تست بزنید تا چراغ مربوط روی وسیله روشن شود. اگر چراغ چپ و راست برعکس روشن شدند، از دکمه جابه‌جایی استفاده کنید.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp)
        )

        Spacer(modifier = Modifier.height(12.dp))

        VehicleStage(
            vehicleType = vehicleType,
            carModel = carModel,
            bikeModel = bikeModel,
            bodyColor = bodyColor,
            bikePaintId = bikePaintId,
            lamp0On = lamp0On,
            lamp1On = lamp1On,
            ch0Name = ch0Name.ifBlank { "کانال ۱" },
            ch1Name = ch1Name.ifBlank { "کانال ۲" },
            signalColor = signalColor,
            signalPositions = signalPositions,
            signalLamps = signalLamps,
            showroomLight = showroomLight,
            activeEffectLabel = commandStatus.ifBlank { null },
            lampStateFlow = lampStateFlow,
            onToggleChannel = onTestChannel
        )

        Spacer(modifier = Modifier.height(14.dp))

        ChannelInputCard(
            channelIndex = 0,
            label = if (swapChannels) "چپ · خروجی ۲ کیت (آبی فیروزه‌ای)" else "چپ · خروجی ۱ کیت (آبی فیروزه‌ای)",
            placeholder = "مثلاً چراغ سمت چپ",
            value = ch0Name,
            isOn = lamp0On,
            isOnFlow = ch0OnFlow,
            accent = LedCyan,
            onTest = { onTestChannel(0) },
            onValueChange = { onNameChange(0, it) }
        )

        Spacer(modifier = Modifier.height(10.dp))

        SwapChannelsBridgeButton(
            swapped = swapChannels,
            onClick = onToggleSwapChannels
        )

        Spacer(modifier = Modifier.height(10.dp))

        ChannelInputCard(
            channelIndex = 1,
            label = if (swapChannels) "راست · خروجی ۱ کیت (کهربایی)" else "راست · خروجی ۲ کیت (کهربایی)",
            placeholder = "مثلاً چراغ سمت راست",
            value = ch1Name,
            isOn = lamp1On,
            isOnFlow = ch1OnFlow,
            accent = LedAmber,
            onTest = { onTestChannel(1) },
            onValueChange = { onNameChange(1, it) }
        )

        Spacer(modifier = Modifier.height(20.dp))

        Button(
            onClick = onSave,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .minimumInteractiveComponentSize()
                .testTag("save_channels_button"),
            shape = RoundedCornerShape(16.dp)
        ) {
            Text("ذخیره و ورود به کنترلر", style = MaterialTheme.typography.labelLarge)
        }
    }
}

private data class OnboardingStepSpec(
    val numberFa: String,
    val titleFa: String
)

private val onboardingSteps = listOf(
    OnboardingStepSpec("۱", "انتخاب موتور یا ماشین"),
    OnboardingStepSpec("۲", "انتخاب نوع ماشین یا موتور"),
    OnboardingStepSpec("۳", "کالیبره چراغ‌ها")
)

@Composable
fun OnboardingBottomStepper(
    currentStep: Int,
    onStepClick: (Int) -> Unit
) {
    val tokens = LocalCockpitTokens.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .testTag("onboarding_bottom_stepper"),
            shape = RoundedCornerShape(24.dp),
            color = tokens.dockSurface,
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = BorderStroke(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        tokens.rimHighlight,
                        MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
                    )
                )
            ),
            shadowElevation = 10.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    onboardingSteps.forEachIndexed { index, step ->
                        val isCompleted = index < currentStep
                        val isActive = index == currentStep
                        val accent = when {
                            isCompleted -> LedCyan
                            isActive -> LedAmber
                            else -> MaterialTheme.colorScheme.outline
                        }
                        val pillColor by animateColorAsState(
                            targetValue = when {
                                isActive -> LedAmber.copy(alpha = 0.16f)
                                isCompleted -> LedCyan.copy(alpha = 0.12f)
                                else -> Color.Transparent
                            },
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            label = "stepBg_$index"
                        )

                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(16.dp))
                                .then(
                                    if (isCompleted) {
                                        Modifier.clickable { onStepClick(index) }
                                    } else {
                                        Modifier
                                    }
                                )
                                .testTag("onboarding_step_${index + 1}"),
                            shape = RoundedCornerShape(16.dp),
                            color = pillColor,
                            border = if (isActive) {
                                BorderStroke(1.dp, LedAmber.copy(alpha = 0.45f))
                            } else if (isCompleted) {
                                BorderStroke(1.dp, LedCyan.copy(alpha = 0.28f))
                            } else null
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                isCompleted -> LedCyan
                                                isActive -> LedAmber
                                                else -> MaterialTheme.colorScheme.surfaceVariant
                                            }
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isCompleted) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "تکمیل شده",
                                            tint = Color(0xFF06101C),
                                            modifier = Modifier.size(14.dp)
                                        )
                                    } else {
                                        Text(
                                            text = step.numberFa,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isActive) {
                                                Color(0xFF140D02)
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            }
                                        )
                                    }
                                }

                                Text(
                                    text = step.titleFa,
                                    fontSize = 10.sp,
                                    lineHeight = 13.sp,
                                    fontWeight = if (isActive || isCompleted) FontWeight.Bold else FontWeight.Medium,
                                    color = when {
                                        isActive -> LedAmber
                                        isCompleted -> LedCyan
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (index < onboardingSteps.lastIndex) {
                            Box(
                                modifier = Modifier
                                    .width(12.dp)
                                    .height(2.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (index < currentStep) LedCyan else accent.copy(alpha = 0.35f)
                                    )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SwapChannelsBridgeButton(
    swapped: Boolean,
    onClick: () -> Unit
) {
    val accent = if (swapped) LedAmber else LedCyan
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("swap_channels_button"),
        shape = RoundedCornerShape(16.dp),
        color = if (swapped) LedAmber.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.2.dp, if (swapped) LedAmber.copy(alpha = 0.8f) else MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.SwapVert,
                    contentDescription = "جابه‌جایی کانال چپ و راست",
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "جابه‌جایی چراغ چپ و راست",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (swapped) LedAmber else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (swapped) {
                        "فعال ✓ · اگر اشتباه شد دوباره بزنید تا برگردد"
                    } else {
                        "اگر دکمه چپ چراغ راست را روشن کرد، بزنید"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Surface(
                shape = RoundedCornerShape(99.dp),
                color = if (swapped) LedAmber.copy(alpha = 0.24f) else MaterialTheme.colorScheme.surface
            ) {
                Text(
                    text = if (swapped) "جابه‌جا شده" else "جابه‌جا کن",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (swapped) LedAmber else LedCyan,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
    }
}

@Composable
private fun ChannelInputCard(
    channelIndex: Int,
    label: String,
    placeholder: String,
    value: String,
    isOn: Boolean,
    isOnFlow: Flow<Boolean>? = null,
    accent: Color,
    onTest: () -> Unit,
    onValueChange: (String) -> Unit
) {
    val active = if (isOnFlow != null) {
        isOnFlow.collectAsStateWithLifecycle(initialValue = isOn).value
    } else {
        isOn
    }
    CockpitCard(
        shape = RoundedCornerShape(18.dp),
        accentGlow = if (active) accent else null,
        borderColor = if (active) accent else MaterialTheme.colorScheme.outline,
        contentPadding = 12.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onTest,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("test_channel_$channelIndex"),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.5.dp, if (active) accent else MaterialTheme.colorScheme.outline),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = if (active) accent.copy(alpha = 0.18f) else Color.Transparent,
                    contentColor = if (active) accent else MaterialTheme.colorScheme.onSurface
                )
            ) {
                Icon(
                    imageVector = Icons.Default.Lightbulb,
                    contentDescription = "تست کانال ${channelIndex + 1}",
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (active) "روشن" else "تست")
            }

            OutlinedTextField(
                value = value,
                onValueChange = onValueChange,
                label = { Text(label) },
                placeholder = { Text(placeholder) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("channel_name_input_$channelIndex")
            )
        }
    }
}
