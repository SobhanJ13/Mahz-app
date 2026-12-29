package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Highlight
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NetworkPing
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.border
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.IconButton
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import com.example.data.StoredAppSettings
import com.example.model.BikeModel
import com.example.model.CarBodyColor
import com.example.model.CarModel
import com.example.model.ConnectionMode
import com.example.model.EffectsLayoutStyle
import com.example.model.ShowroomCamera
import com.example.model.ShowroomEnv
import com.example.model.ShowroomLightState
import com.example.model.SignalPosition
import com.example.model.ThemeMode
import com.example.model.TurnSignalColor
import com.example.model.VehicleType
import com.example.ui.WifiSaveState
import com.example.ui.components.CockpitCard
import com.example.ui.components.CockpitSectionTitle
import com.example.ui.components.EffectsLayoutPreviewGraphic
import com.example.ui.components.PulsingDot
import com.example.ui.components.ShowroomLightAndCameraPanel
import com.example.ui.theme.LedAmber
import com.example.ui.theme.LedCyan
import com.example.ui.theme.StatusOffline
import com.example.ui.theme.StatusOnline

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
    onAutoStopMusicChange: (Boolean) -> Unit = {},
    wifiSaveState: WifiSaveState = WifiSaveState.Idle,
    onClearWifiSaveState: () -> Unit = {},
    onSaveWifiApSettings: (String, String, Int) -> Unit = { _, _, _ -> },
    onUpdateVehicleAndChannels: (VehicleType, String, String, Boolean, CarModel, BikeModel) -> Unit,
    onResetOnboarding: () -> Unit
) {
    var ipField by remember(settings.deviceIp) { mutableStateOf(settings.deviceIp) }
    var wifiSsidField by remember(settings.wifiSsid) { mutableStateOf(settings.wifiSsid) }
    var wifiPassField by remember(settings.wifiPassword) { mutableStateOf(settings.wifiPassword) }
    var wifiMaxUsersChoice by remember(settings.wifiMaxUsers) { mutableStateOf(settings.wifiMaxUsers.coerceIn(1, 8)) }
    var showWifiPassword by remember { mutableStateOf(false) }
    var wifiSaveAttempted by remember { mutableStateOf(false) }
    var ch0Field by remember(settings.channel0Name) { mutableStateOf(settings.channel0Name) }
    var ch1Field by remember(settings.channel1Name) { mutableStateOf(settings.channel1Name) }
    var vehicleChoice by remember(settings.vehicleType) { mutableStateOf(settings.vehicleType) }
    var carChoice by remember(settings.carModel) { mutableStateOf(settings.carModel) }
    var bikeChoice by remember(settings.bikeModel) { mutableStateOf(settings.bikeModel) }
    var showResetDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // ESP-07 Connection & Diagnostics
        item {
            val statusText = when {
                demoMode -> "حالت آزمایشی (بدون سخت‌افزار)"
                connectionMode == ConnectionMode.ONLINE -> "متصل · پینگ ${lastLatencyMs ?: "—"} میلی‌ثانیه"
                connectionMode == ConnectionMode.CHECKING -> "در حال بررسی…"
                else -> "قطع · کیت در دسترس نیست"
            }
            val statusColor = when {
                demoMode -> LedAmber
                connectionMode == ConnectionMode.ONLINE -> StatusOnline
                else -> StatusOffline
            }

            CockpitCard(contentPadding = 14.dp) {
                CockpitSectionTitle(
                    title = "اتصال و عیب‌یابی کیت ESP-07",
                    icon = Icons.Default.Router,
                    tint = LedCyan
                )
                Spacer(modifier = Modifier.height(10.dp))

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = statusColor.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PulsingDot(color = statusColor, animate = demoMode || connectionMode == ConnectionMode.ONLINE)
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = statusColor
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = ipField,
                    onValueChange = { ipField = it },
                    label = { Text("آدرس IP کیت") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { onSaveIp(ipField) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                    ) {
                        Text("ذخیره IP", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onPingNow,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("ping_now_button")
                    ) {
                        Icon(Icons.Default.NetworkPing, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("تست پینگ", fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("مسیر‌یابی مستقیم روی وای‌فای", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            text = "برای جلوگیری از تداخل اینترنت سیم‌کارت با وای‌فای کیت",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = settings.bindWifi,
                        onCheckedChange = onBindWifiChange
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedButton(
                    onClick = onToggleDemo,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, LedAmber.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("toggle_demo_settings_button"),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = LedAmber.copy(alpha = 0.08f),
                        contentColor = LedAmber
                    )
                ) {
                    Icon(Icons.Default.Science, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (demoMode) "خروج از حالت آزمایشی و اتصال واقعی" else "فعال‌سازی حالت آزمایشی", fontWeight = FontWeight.Bold)
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "آخرین رویداد: $lastCommandLog",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Wi-Fi AP Settings (SSID, Password, Max Connected Users)
        item {
            val ssidBytes = wifiSsidField.trim().toByteArray(Charsets.UTF_8).size
            val passBytes = wifiPassField.toByteArray(Charsets.UTF_8).size
            val ssidError = when {
                wifiSaveAttempted && wifiSsidField.trim().isEmpty() -> "نام وای‌فای را وارد کنید"
                ssidBytes > 32 -> "حداکثر ۳۲ بایت مجاز است"
                else -> null
            }
            val passError = when {
                wifiPassField.isNotEmpty() && wifiPassField.length < 8 -> "رمز عبور باید حداقل ۸ کاراکتر یا خالی باشد"
                passBytes > 63 -> "حداکثر ۶۳ بایت مجاز است"
                else -> null
            }

            CockpitCard(contentPadding = 14.dp) {
                CockpitSectionTitle(
                    title = "تنظیمات وای‌فای کیت",
                    icon = Icons.Default.Wifi,
                    tint = LedCyan
                )
                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = wifiSsidField,
                    onValueChange = {
                        wifiSsidField = it
                        onClearWifiSaveState()
                    },
                    label = { Text("نام وای‌فای (SSID)") },
                    leadingIcon = {
                        Icon(Icons.Default.Wifi, contentDescription = null)
                    },
                    isError = ssidError != null,
                    supportingText = {
                        Text(ssidError ?: "نام شبکه‌ای که کیت ایجاد می‌کند (۱ تا ۳۲ بایت)")
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("wifi_ssid_input")
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = wifiPassField,
                    onValueChange = {
                        wifiPassField = it
                        onClearWifiSaveState()
                    },
                    label = { Text("رمز عبور وای‌فای") },
                    leadingIcon = {
                        Icon(Icons.Default.Lock, contentDescription = null)
                    },
                    trailingIcon = {
                        IconButton(
                            onClick = { showWifiPassword = !showWifiPassword },
                            modifier = Modifier.testTag("wifi_password_visibility_toggle")
                        ) {
                            Icon(
                                imageVector = if (showWifiPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = if (showWifiPassword) "مخفی کردن رمز عبور" else "نمایش رمز عبور"
                            )
                        }
                    },
                    visualTransformation = if (showWifiPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    isError = passError != null,
                    supportingText = {
                        Text(passError ?: "خالی = بدون رمز، یا حداقل ۸ کاراکتر")
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("wifi_password_input")
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Group,
                            contentDescription = null,
                            tint = LedCyan
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("تعداد کاربر مجاز", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                text = "حداکثر دستگاه متصل هم‌زمان (۱ تا ۸)",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    if (wifiMaxUsersChoice > 1) {
                                        wifiMaxUsersChoice--
                                        onClearWifiSaveState()
                                    }
                                },
                                enabled = wifiMaxUsersChoice > 1,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("wifi_max_users_decrease")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Remove,
                                    contentDescription = "کاهش تعداد کاربر"
                                )
                            }
                            Text(
                                text = wifiMaxUsersChoice.toString(),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.width(28.dp)
                            )
                            IconButton(
                                onClick = {
                                    if (wifiMaxUsersChoice < 8) {
                                        wifiMaxUsersChoice++
                                        onClearWifiSaveState()
                                    }
                                },
                                enabled = wifiMaxUsersChoice < 8,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("wifi_max_users_increase")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "افزایش تعداد کاربر"
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                val isSavingWifi = wifiSaveState is WifiSaveState.Saving
                Button(
                    onClick = {
                        wifiSaveAttempted = true
                        onSaveWifiApSettings(wifiSsidField, wifiPassField, wifiMaxUsersChoice)
                    },
                    enabled = !isSavingWifi,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("save_wifi_ap_button")
                ) {
                    if (isSavingWifi) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("در حال ذخیره و ارسال…", fontWeight = FontWeight.Bold)
                    } else {
                        Text("ذخیره و ارسال تنظیمات وای‌فای", fontWeight = FontWeight.Bold)
                    }
                }

                AnimatedVisibility(visible = wifiSaveState is WifiSaveState.Success || wifiSaveState is WifiSaveState.Error) {
                    val isOk = wifiSaveState is WifiSaveState.Success
                    val msg = when (wifiSaveState) {
                        is WifiSaveState.Success -> wifiSaveState.message
                        is WifiSaveState.Error -> wifiSaveState.message
                        else -> ""
                    }
                    val accent = if (isOk) StatusOnline else StatusOffline
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = accent.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp)
                            .testTag("wifi_save_status_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (isOk) Icons.Default.Check else Icons.Default.ErrorOutline,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // Vehicle & Channels Editor
        item {
            val hasPendingVehicleChanges = vehicleChoice != settings.vehicleType ||
                (vehicleChoice == VehicleType.CAR && carChoice != settings.carModel) ||
                (vehicleChoice == VehicleType.BIKE && bikeChoice != settings.bikeModel) ||
                ch0Field.trim() != settings.channel0Name ||
                ch1Field.trim() != settings.channel1Name
            val pendingModelLabel = when (vehicleChoice) {
                VehicleType.CAR -> carChoice.labelFa
                VehicleType.BIKE -> bikeChoice.labelFa
            }
            val savedModelLabel = when (settings.vehicleType) {
                VehicleType.CAR -> settings.carModel.labelFa
                VehicleType.BIKE -> settings.bikeModel.labelFa
            }

            CockpitCard(
                accentGlow = if (hasPendingVehicleChanges) LedAmber else null,
                borderColor = if (hasPendingVehicleChanges) LedAmber.copy(alpha = 0.75f) else MaterialTheme.colorScheme.outline,
                contentPadding = 14.dp
            ) {
                CockpitSectionTitle(
                    title = "تنظیمات وسیله و کانال‌ها",
                    icon = Icons.Default.DirectionsCar,
                    tint = LedAmber,
                    trailing = {
                        if (hasPendingVehicleChanges) {
                            Surface(
                                shape = RoundedCornerShape(99.dp),
                                color = LedAmber.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, LedAmber.copy(alpha = 0.6f))
                            ) {
                                Text(
                                    text = "ذخیره نشده",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = LedAmber,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                )
                Spacer(modifier = Modifier.height(10.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FilterChip(
                        selected = vehicleChoice == VehicleType.CAR,
                        onClick = { vehicleChoice = VehicleType.CAR },
                        label = { Text("ماشین") },
                        shape = RoundedCornerShape(14.dp),
                        leadingIcon = { Icon(Icons.Default.DirectionsCar, contentDescription = null) },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = vehicleChoice == VehicleType.BIKE,
                        onClick = { vehicleChoice = VehicleType.BIKE },
                        label = { Text("موتور") },
                        shape = RoundedCornerShape(14.dp),
                        leadingIcon = { Icon(Icons.Default.TwoWheeler, contentDescription = null) },
                        modifier = Modifier.weight(1f)
                    )
                }

                if (vehicleChoice == VehicleType.CAR) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "مدل خودروی ایرانی",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CarModel.entries.forEach { model ->
                            FilterChip(
                                selected = carChoice == model,
                                onClick = { carChoice = model },
                                label = { Text(model.shortLabelFa) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("settings_car_${model.id}")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "رنگ بدنه خودرو (${settings.carBodyColor.labelFa})",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CarBodyColor.entries.forEach { paint ->
                            val selected = settings.carBodyColor == paint
                            val swatchColor = Color(paint.swatchArgb)
                            val isLightSwatch = paint == CarBodyColor.WHITE || paint == CarBodyColor.SILVER || paint == CarBodyColor.CHAMPAGNE
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .clickable { onBodyColorChange(paint) }
                                    .testTag("settings_body_color_${paint.id}")
                                    .semantics {
                                        contentDescription = "رنگ بدنه ${paint.labelFa}"
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(swatchColor)
                                        .border(
                                            width = if (selected) 2.2.dp else 1.dp,
                                            color = if (selected) LedCyan else MaterialTheme.colorScheme.outline,
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = if (isLightSwatch) Color(0xFF0A1220) else Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "نوع موتور",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BikeModel.entries.forEach { model ->
                            FilterChip(
                                selected = bikeChoice == model,
                                onClick = { bikeChoice = model },
                                label = {
                                    Text(if (model.is3D) "${model.shortLabelFa} • 3D" else model.shortLabelFa)
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("settings_bike_${model.id}")
                            )
                        }
                    }

                    if (bikeChoice.is3D) {
                        Spacer(modifier = Modifier.height(10.dp))
                        val bikeColorLabel = if (settings.bikePaintId == "orig") {
                            "رنگ اصلی"
                        } else {
                            CarBodyColor.fromId(settings.bikePaintId).labelFa
                        }
                        Text(
                            text = "رنگ بدنه موتور ($bikeColorLabel)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilterChip(
                                selected = settings.bikePaintId == "orig",
                                onClick = { onBikePaintChange("orig") },
                                label = { Text("رنگ اصلی") },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("settings_bike_color_orig")
                            )
                            CarBodyColor.entries.forEach { paint ->
                                val selected = settings.bikePaintId == paint.id
                                val swatchColor = Color(paint.swatchArgb)
                                val isLightSwatch = paint == CarBodyColor.WHITE || paint == CarBodyColor.SILVER || paint == CarBodyColor.CHAMPAGNE
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(CircleShape)
                                        .clickable { onBikePaintChange(paint.id) }
                                        .testTag("settings_bike_color_${paint.id}")
                                        .semantics {
                                            contentDescription = "رنگ بدنه موتور ${paint.labelFa}"
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(swatchColor)
                                            .border(
                                                width = if (selected) 2.2.dp else 1.dp,
                                                color = if (selected) LedAmber else MaterialTheme.colorScheme.outline,
                                                shape = CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                tint = if (isLightSwatch) Color(0xFF0A1220) else Color.White,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "رنگ نور چراغ‌های راهنما",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TurnSignalColor.entries.forEach { colorOption ->
                        val selected = settings.turnSignalColor == colorOption
                        val swatchColor = when (colorOption) {
                            TurnSignalColor.YELLOW -> Color(0xFFFFC400)
                            TurnSignalColor.WHITE -> Color(0xFFFFFFFF)
                        }
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSignalColorChange(colorOption) }
                                .testTag("settings_signal_color_${colorOption.id}"),
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) swatchColor.copy(alpha = 0.16f)
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            border = BorderStroke(
                                if (selected) 1.3.dp else 1.dp,
                                if (selected) swatchColor.copy(alpha = 0.85f)
                                else MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 10.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(swatchColor)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = colorOption.labelFa,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) MaterialTheme.colorScheme.onSurface
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                if (vehicleChoice == VehicleType.CAR) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "محل پخش راهنما و افکت‌ها روی ماشین",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = LedAmber.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, LedAmber.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = SignalPosition.summaryFa(settings.signalPositions),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = LedAmber,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                                    .testTag("settings_signal_pos_summary")
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "انتخاب کنید افکت‌ها و فرمان‌های راهنما روی کدام قسمت‌های خودرو پخش شوند (قابل ترکیب به دلخواه):",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SignalPosition.entries.forEach { position ->
                            val selected = position in settings.signalPositions
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onToggleSignalPosition(position) }
                                    .testTag("settings_signal_pos_${position.id}"),
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) LedAmber.copy(alpha = 0.16f)
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                border = BorderStroke(
                                    if (selected) 1.3.dp else 1.dp,
                                    if (selected) LedAmber.copy(alpha = 0.85f)
                                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = LedAmber,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                    }
                                    Text(
                                        text = position.labelFa,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) MaterialTheme.colorScheme.onSurface
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val presets = listOf(
                            Triple("all", "همه", SignalPosition.ALL),
                            Triple("rear", "فقط عقب", setOf(SignalPosition.REAR)),
                            Triple("front", "فقط جلو", setOf(SignalPosition.FRONT)),
                            Triple("fender", "فقط گلگیر", setOf(SignalPosition.FENDER))
                        )
                        presets.forEach { (key, label, targetSet) ->
                            FilterChip(
                                selected = settings.signalPositions == targetSet,
                                onClick = { onSignalPositionsChange(targetSet) },
                                label = { Text(label) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("settings_signal_pos_preset_$key")
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = ch0Field,
                    onValueChange = { ch0Field = it },
                    label = {
                        Text(
                            if (settings.swapChannels) "نام کانال چپ (خروجی ۲ · آبی)"
                            else "نام کانال چپ (خروجی ۱ · آبی)"
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = ch1Field,
                    onValueChange = { ch1Field = it },
                    label = {
                        Text(
                            if (settings.swapChannels) "نام کانال راست (خروجی ۱ · کهربایی)"
                            else "نام کانال راست (خروجی ۲ · کهربایی)"
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSwapChannelsChange(!settings.swapChannels) }
                            .padding(vertical = 4.dp, horizontal = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.SwapHoriz,
                            contentDescription = null,
                            tint = if (settings.swapChannels) LedAmber else LedCyan
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("جابه‌جایی چراغ چپ و راست", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                text = if (settings.swapChannels) "خروجی ۲ برای چپ و خروجی ۱ برای راست"
                                else "اگر چراغ چپ و راست برعکس است فعال کنید",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = settings.swapChannels,
                        onCheckedChange = onSwapChannelsChange,
                        modifier = Modifier.testTag("settings_swap_channels_switch")
                    )
                }
                AnimatedVisibility(visible = hasPendingVehicleChanges) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = LedAmber.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, LedAmber.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp)
                            .testTag("vehicle_pending_banner")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "مدل فعلی نمایشگر: $savedModelLabel ← انتخاب جدید: $pendingModelLabel",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = LedAmber
                            )
                            Text(
                                text = "تا پیش از زدن «تأیید و ذخیره»، کل برنامه همچنان مدل قبلی را نمایش می‌دهد.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            onUpdateVehicleAndChannels(
                                vehicleChoice,
                                ch0Field,
                                ch1Field,
                                settings.swapChannels,
                                carChoice,
                                bikeChoice
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (hasPendingVehicleChanges) LedAmber else MaterialTheme.colorScheme.primary,
                            contentColor = if (hasPendingVehicleChanges) Color(0xFF1A1002) else MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("save_vehicle_settings_button")
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (hasPendingVehicleChanges) "تأیید و ذخیره تغییرات" else "ذخیره مشخصات",
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (hasPendingVehicleChanges) {
                        OutlinedButton(
                            onClick = {
                                vehicleChoice = settings.vehicleType
                                carChoice = settings.carModel
                                bikeChoice = settings.bikeModel
                                ch0Field = settings.channel0Name
                                ch1Field = settings.channel1Name
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("cancel_vehicle_settings_button")
                        ) {
                            Text("انصراف", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Showroom Lights & Camera Controls (for cars and 3D motorcycles)
        if (settings.vehicleType == VehicleType.CAR || settings.bikeModel.is3D) {
            item {
                CockpitCard(contentPadding = 14.dp) {
                    CockpitSectionTitle(
                        title = "چراغ‌ها و دوربین نمایشگاه",
                        icon = Icons.Default.Highlight,
                        tint = LedCyan
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFF070B12),
                        border = BorderStroke(1.dp, Color(0xFF233047)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                            ShowroomLightAndCameraPanel(
                                carModel = settings.carModel,
                                showroomLight = showroomLight,
                                isFullscreen = false,
                                showFlashChip = true,
                                isBikeMode = settings.vehicleType == VehicleType.BIKE,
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

        // Music & Effect Conflict Behavior
        item {
            CockpitCard(contentPadding = 14.dp) {
                CockpitSectionTitle(
                    title = "رفتار موزیک و افکت‌ها",
                    icon = Icons.Default.MusicNote,
                    tint = LedAmber
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onAutoStopMusicChange(!settings.autoStopMusicOnEffect) }
                            .padding(vertical = 4.dp, horizontal = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "توقف خودکار موزیک یا افکت قبلی",
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Text(
                                text = if (settings.autoStopMusicOnEffect) {
                                    "حالت قبلی بدون سؤال متوقف و حالت جدید اجرا می‌شود"
                                } else {
                                    "هنگام جابه‌جایی بین موزیک و افکت پیام تأیید نمایش داده می‌شود"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = settings.autoStopMusicOnEffect,
                        onCheckedChange = onAutoStopMusicChange,
                        modifier = Modifier.testTag("settings_auto_stop_music_switch")
                    )
                }
            }
        }

        // Effects Layout Style Selector
        item {
            CockpitCard(contentPadding = 14.dp) {
                CockpitSectionTitle(
                    title = "سبک چیدمان افکت‌ها",
                    icon = Icons.Default.GridView,
                    tint = LedAmber
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "نحوه نمایش کارت‌های افکت در تب افکت‌ها را انتخاب کنید.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))
                val rows = remember { EffectsLayoutStyle.entries.chunked(2) }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    rows.forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pair.forEach { style ->
                                val selected = settings.effectsLayoutStyle == style
                                val isDefault = style == EffectsLayoutStyle.DETAILED_LIST
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { onEffectsLayoutStyleChange(style) }
                                        .testTag("effects_layout_${style.id}"),
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) LedCyan.copy(alpha = 0.14f)
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                    border = BorderStroke(
                                        if (selected) 1.5.dp else 1.dp,
                                        if (selected) LedCyan else MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
                                    )
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(MaterialTheme.colorScheme.background.copy(alpha = 0.65f))
                                                .border(
                                                    width = 0.8.dp,
                                                    color = if (selected) LedCyan.copy(alpha = 0.45f)
                                                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                                                    shape = RoundedCornerShape(10.dp)
                                                )
                                                .padding(4.dp)
                                        ) {
                                            EffectsLayoutPreviewGraphic(
                                                style = style,
                                                selected = selected,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(54.dp)
                                            )
                                            if (selected) {
                                                Box(
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .padding(2.dp)
                                                        .size(18.dp)
                                                        .clip(CircleShape)
                                                        .background(LedCyan),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Check,
                                                        contentDescription = "انتخاب شده",
                                                        tint = Color(0xFF06151C),
                                                        modifier = Modifier.size(12.dp)
                                                    )
                                                }
                                            }
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = style.labelFa,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                                color = if (selected) LedCyan else MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            if (isDefault) {
                                                Surface(
                                                    shape = RoundedCornerShape(99.dp),
                                                    color = LedAmber.copy(alpha = 0.18f),
                                                    border = BorderStroke(0.8.dp, LedAmber.copy(alpha = 0.55f))
                                                ) {
                                                    Text(
                                                        text = "پیش‌فرض",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = LedAmber,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                                        maxLines = 1
                                                    )
                                                }
                                            }
                                        }

                                        Text(
                                            text = style.subtitleFa,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            repeat(2 - pair.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        // Theme Selector
        item {
            CockpitCard(contentPadding = 14.dp) {
                CockpitSectionTitle(
                    title = "ظاهر برنامه",
                    icon = Icons.Default.Palette,
                    tint = LedCyan
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ThemeMode.entries.forEach { mode ->
                        val selected = settings.themeMode == mode
                        val icon = when (mode) {
                            ThemeMode.DARK -> Icons.Default.DarkMode
                            ThemeMode.LIGHT -> Icons.Default.LightMode
                            ThemeMode.SYSTEM -> Icons.Default.BrightnessAuto
                        }
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onThemeChange(mode) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) LedCyan.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            border = BorderStroke(
                                if (selected) 1.3.dp else 1.dp,
                                if (selected) LedCyan else MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = mode.labelFa,
                                    tint = if (selected) LedCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = mode.labelFa,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) LedCyan else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        }

        // Reset Setup
        item {
            OutlinedButton(
                onClick = { showResetDialog = true },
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
