package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Highlight
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.StoredAppSettings
import com.example.model.BikeModel
import com.example.model.CarBodyColor
import com.example.model.CarModel
import com.example.model.ConnectionMode
import com.example.model.EffectsLayoutStyle
import com.example.model.ShowroomCamera
import com.example.model.ShowroomEnv
import com.example.model.ShowroomLightState
import com.example.model.SignalLamp
import com.example.model.SignalPosition
import com.example.model.SignalZone
import com.example.model.ThemeMode
import com.example.model.TurnSignalColor
import com.example.model.VehicleType
import com.example.ui.WifiSaveState
import com.example.ui.components.PulsingDot
import com.example.ui.theme.LedAmber
import com.example.ui.theme.LedCyan
import com.example.ui.theme.LocalCockpitTokens
import com.example.ui.theme.StatusOffline
import com.example.ui.theme.StatusOnline

enum class SettingsSection(
    val id: String,
    val titleFa: String
) {
    CONNECTION("connection", "اتصال و عیب‌یابی"),
    WIFI("wifi", "تنظیمات وای‌فای"),
    VEHICLE("vehicle", "تنظیمات وسیله و کانال"),
    SHOWROOM("showroom", "چراغ‌ها و دوربین نمایشگاه")
}

@Composable
fun SettingsTab(
    settings: StoredAppSettings,
    connectionMode: ConnectionMode,
    demoMode: Boolean,
    lastLatencyMs: Long?,
    lastCommandLog: String,
    onSaveIp: (String) -> Unit,
    onBindWifiChange: (Boolean) -> Unit,
    onPingNow: () -> Unit,
    onToggleDemo: () -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
    onEffectsLayoutStyleChange: (EffectsLayoutStyle) -> Unit = {},
    onBodyColorChange: (CarBodyColor) -> Unit = {},
    onBikePaintChange: (String) -> Unit = {},
    onSignalColorChange: (TurnSignalColor) -> Unit = {},
    onSignalPositionsChange: (Set<SignalPosition>) -> Unit = {},
    onToggleSignalPosition: (SignalPosition) -> Unit = {},
    onSignalLampsChange: ((Set<SignalLamp>) -> Unit)? = null,
    onToggleSignalLamp: ((SignalLamp) -> Unit)? = null,
    onToggleSignalZone: ((SignalZone) -> Unit)? = null,
    showroomLight: ShowroomLightState = ShowroomLightState(),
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
    onSwapChannelsChange: (Boolean) -> Unit = {},
    onBackgroundVideoEnabledChange: (Boolean) -> Unit = {},
    wifiSaveState: WifiSaveState = WifiSaveState.Idle,
    onClearWifiSaveState: () -> Unit = {},
    onSaveWifiApSettings: (String, String, Int) -> Unit = { _, _, _ -> },
    onUpdateVehicleAndChannels: (VehicleType, String, String, Boolean, CarModel, BikeModel) -> Unit,
    onResetOnboarding: () -> Unit
) {
    var activeSection by rememberSaveable { mutableStateOf<SettingsSection?>(null) }

    var ipField by remember(settings.deviceIp) { mutableStateOf(settings.deviceIp) }
    var wifiSsidField by remember(settings.wifiSsid) { mutableStateOf(settings.wifiSsid) }
    var wifiPassField by remember(settings.wifiPassword) { mutableStateOf(settings.wifiPassword) }
    var wifiMaxUsersChoice by remember(settings.wifiMaxUsers) { mutableStateOf(settings.wifiMaxUsers.coerceIn(1, 8)) }
    var ch0Field by remember(settings.channel0Name) { mutableStateOf(settings.channel0Name) }
    var ch1Field by remember(settings.channel1Name) { mutableStateOf(settings.channel1Name) }
    var vehicleChoice by remember(settings.vehicleType) { mutableStateOf(settings.vehicleType) }
    var carChoice by remember(settings.carModel) { mutableStateOf(settings.carModel) }
    var bikeChoice by remember(settings.bikeModel) { mutableStateOf(settings.bikeModel) }
    var showResetDialog by remember { mutableStateOf(false) }

    BackHandler(enabled = activeSection != null) {
        activeSection = null
    }

    val hasPendingVehicleChanges = vehicleChoice != settings.vehicleType ||
        (vehicleChoice == VehicleType.CAR && carChoice != settings.carModel) ||
        (vehicleChoice == VehicleType.BIKE && bikeChoice != settings.bikeModel) ||
        ch0Field.trim() != settings.channel0Name ||
        ch1Field.trim() != settings.channel1Name

    AnimatedContent(
        targetState = activeSection,
        transitionSpec = {
            fadeIn(animationSpec = tween(180)) togetherWith fadeOut(animationSpec = tween(140))
        },
        label = "settings_section_transition"
    ) { section ->
        if (section == null) {
            SettingsMenuHub(
                settings = settings,
                connectionMode = connectionMode,
                demoMode = demoMode,
                lastLatencyMs = lastLatencyMs,
                showroomLight = showroomLight,
                hasPendingVehicleChanges = hasPendingVehicleChanges,
                onSelectSection = { activeSection = it },
                onEffectsLayoutStyleChange = onEffectsLayoutStyleChange,
                onThemeChange = onThemeChange,
                onBackgroundVideoEnabledChange = onBackgroundVideoEnabledChange,
                onOpenResetDialog = { showResetDialog = true }
            )
        } else {
            SettingsSubPage(
                section = section,
                hasPendingVehicleChanges = hasPendingVehicleChanges,
                onBack = { activeSection = null }
            ) {
                when (section) {
                    SettingsSection.CONNECTION -> {
                        ConnectionSettingsSection(
                            ipField = ipField,
                            onIpFieldChange = { ipField = it },
                            bindWifi = settings.bindWifi,
                            connectionMode = connectionMode,
                            demoMode = demoMode,
                            lastLatencyMs = lastLatencyMs,
                            lastCommandLog = lastCommandLog,
                            onSaveIp = onSaveIp,
                            onBindWifiChange = onBindWifiChange,
                            onPingNow = onPingNow,
                            onToggleDemo = onToggleDemo
                        )
                    }

                    SettingsSection.WIFI -> {
                        WifiSettingsSection(
                            wifiSsidField = wifiSsidField,
                            onWifiSsidChange = { wifiSsidField = it },
                            wifiPassField = wifiPassField,
                            onWifiPassChange = { wifiPassField = it },
                            wifiMaxUsersChoice = wifiMaxUsersChoice,
                            onWifiMaxUsersChange = { wifiMaxUsersChoice = it },
                            wifiSaveState = wifiSaveState,
                            onClearWifiSaveState = onClearWifiSaveState,
                            onSaveWifiApSettings = onSaveWifiApSettings
                        )
                    }

                    SettingsSection.VEHICLE -> {
                        VehicleAndChannelSettingsSection(
                            settings = settings,
                            vehicleChoice = vehicleChoice,
                            onVehicleChoiceChange = { vehicleChoice = it },
                            carChoice = carChoice,
                            onCarChoiceChange = { carChoice = it },
                            bikeChoice = bikeChoice,
                            onBikeChoiceChange = { bikeChoice = it },
                            ch0Field = ch0Field,
                            onCh0FieldChange = { ch0Field = it },
                            ch1Field = ch1Field,
                            onCh1FieldChange = { ch1Field = it },
                            onBodyColorChange = onBodyColorChange,
                            onBikePaintChange = onBikePaintChange,
                            onSignalColorChange = onSignalColorChange,
                            onSignalPositionsChange = onSignalPositionsChange,
                            onToggleSignalPosition = onToggleSignalPosition,
                            onSignalLampsChange = onSignalLampsChange,
                            onToggleSignalLamp = onToggleSignalLamp,
                            onToggleSignalZone = onToggleSignalZone,
                            onSwapChannelsChange = onSwapChannelsChange,
                            onUpdateVehicleAndChannels = onUpdateVehicleAndChannels,
                            onCancelPendingChanges = {
                                vehicleChoice = settings.vehicleType
                                carChoice = settings.carModel
                                bikeChoice = settings.bikeModel
                                ch0Field = settings.channel0Name
                                ch1Field = settings.channel1Name
                            }
                        )
                    }

                    SettingsSection.SHOWROOM -> {
                        ShowroomSettingsSection(
                            settings = settings,
                            showroomLight = showroomLight,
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
            }
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("تنظیم مجدد") },
            text = { Text("آیا مطمئن هستید که می‌خواهید به صفحه انتخاب وسیله و نام‌گذاری کانال‌ها برگردید؟ افکت‌های ذخیره شده شما حفظ خواهند شد.") },
            confirmButton = {
                Button(
                    onClick = {
                        showResetDialog = false
                        onResetOnboarding()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusOffline)
                ) {
                    Text("بله، تنظیم مجدد")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("انصراف")
                }
            }
        )
    }
}

@Composable
private fun SettingsMenuHub(
    settings: StoredAppSettings,
    connectionMode: ConnectionMode,
    demoMode: Boolean,
    lastLatencyMs: Long?,
    showroomLight: ShowroomLightState,
    hasPendingVehicleChanges: Boolean,
    onSelectSection: (SettingsSection) -> Unit,
    onEffectsLayoutStyleChange: (EffectsLayoutStyle) -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
    onBackgroundVideoEnabledChange: (Boolean) -> Unit,
    onOpenResetDialog: () -> Unit
) {
    val connectionColor = when {
        demoMode -> LedAmber
        connectionMode == ConnectionMode.ONLINE -> StatusOnline
        else -> StatusOffline
    }
    val connectionSubtitle = when {
        demoMode -> "حالت آزمایشی فعال · ${settings.deviceIp}"
        connectionMode == ConnectionMode.ONLINE -> "متصل · پینگ ${lastLatencyMs ?: "—"} میلی‌ثانیه"
        connectionMode == ConnectionMode.CHECKING -> "در حال بررسی ارتباط…"
        else -> "قطع · ${settings.deviceIp}"
    }

    val wifiSubtitle = "شبکه: ${settings.wifiSsid.ifBlank { "پیش‌فرض" }} · حداکثر ${settings.wifiMaxUsers} کاربر"

    val supportedLamps = if (settings.vehicleType == VehicleType.CAR) {
        settings.carModel.supportedSignalLamps
    } else {
        BikeModel.SUPPORTED_SIGNAL_LAMPS
    }
    val vehicleModelLabel = if (settings.vehicleType == VehicleType.CAR) {
        settings.carModel.labelFa
    } else {
        settings.bikeModel.labelFa
    }
    val vehicleSubtitle = "$vehicleModelLabel · ${SignalLamp.summaryFa(settings.signalLamps, supportedLamps)}"

    val showroomSubtitle = "محیط: ${showroomLight.env.labelFa} · دوربین: ${showroomLight.camera.labelFa}"

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("settings_menu_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SettingsCategoryButton(
                    title = SettingsSection.CONNECTION.titleFa,
                    subtitle = connectionSubtitle,
                    icon = Icons.Default.Router,
                    accent = LedCyan,
                    statusDotColor = connectionColor,
                    animateStatusDot = demoMode || connectionMode == ConnectionMode.ONLINE,
                    testTag = "settings_menu_connection",
                    onClick = { onSelectSection(SettingsSection.CONNECTION) }
                )

                SettingsCategoryButton(
                    title = SettingsSection.WIFI.titleFa,
                    subtitle = wifiSubtitle,
                    icon = Icons.Default.Wifi,
                    accent = LedCyan,
                    testTag = "settings_menu_wifi",
                    onClick = { onSelectSection(SettingsSection.WIFI) }
                )

                SettingsCategoryButton(
                    title = SettingsSection.VEHICLE.titleFa,
                    subtitle = vehicleSubtitle,
                    icon = if (settings.vehicleType == VehicleType.CAR) {
                        Icons.Default.DirectionsCar
                    } else {
                        Icons.Default.TwoWheeler
                    },
                    accent = LedAmber,
                    badgeText = if (hasPendingVehicleChanges) "ذخیره نشده" else null,
                    testTag = "settings_menu_vehicle",
                    onClick = { onSelectSection(SettingsSection.VEHICLE) }
                )

                SettingsCategoryButton(
                    title = SettingsSection.SHOWROOM.titleFa,
                    subtitle = showroomSubtitle,
                    icon = Icons.Default.Highlight,
                    accent = LedCyan,
                    testTag = "settings_menu_showroom",
                    onClick = { onSelectSection(SettingsSection.SHOWROOM) }
                )
            }
        }

        item {
            MusicPlayerSettingsCard(
                settings = settings,
                onBackgroundVideoEnabledChange = onBackgroundVideoEnabledChange
            )
        }

        item {
            EffectsLayoutStyleCard(
                selectedStyle = settings.effectsLayoutStyle,
                onEffectsLayoutStyleChange = onEffectsLayoutStyleChange
            )
        }

        item {
            ThemeSelectorCard(
                currentTheme = settings.themeMode,
                onThemeChange = onThemeChange
            )
        }

        item {
            OutlinedButton(
                onClick = onOpenResetDialog,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("reset_setup_button"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = StatusOffline.copy(alpha = 0.08f),
                    contentColor = StatusOffline
                ),
                border = BorderStroke(1.dp, StatusOffline.copy(alpha = 0.5f))
            ) {
                Icon(Icons.Default.RestartAlt, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("تنظیم مجدد کانال‌ها و وسیله", fontWeight = FontWeight.Bold)
            }
        }

        item { Spacer(modifier = Modifier.height(14.dp)) }
    }
}

@Composable
private fun SettingsCategoryButton(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    statusDotColor: Color? = null,
    animateStatusDot: Boolean = false,
    badgeText: String? = null,
    testTag: String,
    onClick: () -> Unit
) {
    val tokens = LocalCockpitTokens.current
    val outlineColor = MaterialTheme.colorScheme.outline
    val bgBrush = remember(tokens.isDark, tokens.cardGlassTop, tokens.cardGlassBottom, accent) {
        Brush.horizontalGradient(
            listOf(
                accent.copy(alpha = if (tokens.isDark) 0.13f else 0.07f),
                tokens.cardGlassBottom
            )
        )
    }
    val borderBrush = remember(tokens.rimHighlight, accent, tokens.isDark, outlineColor) {
        Brush.verticalGradient(
            listOf(
                accent.copy(alpha = if (tokens.isDark) 0.48f else 0.38f),
                outlineColor.copy(alpha = if (tokens.isDark) 0.72f else 0.9f)
            )
        )
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(18.dp),
        color = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, borderBrush),
        tonalElevation = if (tokens.isDark) 2.dp else 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(bgBrush)
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(accent.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (badgeText != null) {
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = LedAmber.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, LedAmber.copy(alpha = 0.55f))
                        ) {
                            Text(
                                text = badgeText,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = LedAmber,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (statusDotColor != null) {
                        PulsingDot(color = statusDotColor, animate = animateStatusDot)
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = accent.copy(alpha = 0.85f),
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun SettingsSubPage(
    section: SettingsSection,
    hasPendingVehicleChanges: Boolean,
    onBack: () -> Unit,
    content: @Composable () -> Unit
) {
    val accent = if (section == SettingsSection.VEHICLE) LedAmber else LedCyan
    val sectionIcon = when (section) {
        SettingsSection.CONNECTION -> Icons.Default.Router
        SettingsSection.WIFI -> Icons.Default.Wifi
        SettingsSection.VEHICLE -> Icons.Default.DirectionsCar
        SettingsSection.SHOWROOM -> Icons.Default.Highlight
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("settings_subpage_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "بازگشت به تنظیمات",
                        tint = accent
                    )
                }
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = sectionIcon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = section.titleFa,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("settings_subpage_title")
                )
                if (section == SettingsSection.VEHICLE && hasPendingVehicleChanges) {
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = LedAmber.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, LedAmber.copy(alpha = 0.55f)),
                        modifier = Modifier.padding(end = 6.dp)
                    ) {
                        Text(
                            text = "ذخیره نشده",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = LedAmber,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            content()
        }
    }
}
