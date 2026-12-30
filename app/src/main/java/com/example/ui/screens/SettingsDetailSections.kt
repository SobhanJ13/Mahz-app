package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Highlight
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NetworkPing
import androidx.compose.material.icons.filled.OndemandVideo
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.StoredAppSettings
import com.example.model.ConnectionMode
import com.example.model.EffectsLayoutStyle
import com.example.model.ShowroomCamera
import com.example.model.ShowroomEnv
import com.example.model.ShowroomLightState
import com.example.model.ThemeMode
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
internal fun ConnectionSettingsSection(
    ipField: String,
    onIpFieldChange: (String) -> Unit,
    bindWifi: Boolean,
    connectionMode: ConnectionMode,
    demoMode: Boolean,
    lastLatencyMs: Long?,
    lastCommandLog: String,
    onSaveIp: (String) -> Unit,
    onBindWifiChange: (Boolean) -> Unit,
    onPingNow: () -> Unit,
    onToggleDemo: () -> Unit
) {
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
            onValueChange = onIpFieldChange,
            label = { Text("آدرس IP کیت") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("settings_device_ip_input")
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
                    .testTag("save_ip_button")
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
                checked = bindWifi,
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

@Composable
internal fun WifiSettingsSection(
    wifiSsidField: String,
    onWifiSsidChange: (String) -> Unit,
    wifiPassField: String,
    onWifiPassChange: (String) -> Unit,
    wifiMaxUsersChoice: Int,
    onWifiMaxUsersChange: (Int) -> Unit,
    wifiSaveState: WifiSaveState,
    onClearWifiSaveState: () -> Unit,
    onSaveWifiApSettings: (String, String, Int) -> Unit
) {
    var showWifiPassword by remember { mutableStateOf(false) }
    var wifiSaveAttempted by remember { mutableStateOf(false) }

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
                onWifiSsidChange(it)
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
                onWifiPassChange(it)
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
                                onWifiMaxUsersChange(wifiMaxUsersChoice - 1)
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
                                onWifiMaxUsersChange(wifiMaxUsersChoice + 1)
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

@Composable
internal fun ShowroomSettingsSection(
    settings: StoredAppSettings,
    showroomLight: ShowroomLightState,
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
    CockpitCard(contentPadding = 14.dp) {
        CockpitSectionTitle(
            title = "چراغ‌ها و دوربین نمایشگاه",
            icon = Icons.Default.Highlight,
            tint = LedCyan
        )
        Spacer(modifier = Modifier.height(10.dp))
        if (settings.vehicleType == VehicleType.CAR || settings.bikeModel.is3D) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFF070B12),
                border = BorderStroke(1.dp, Color(0xFF233047)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_showroom_panel")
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
        } else {
            Text(
                text = "کنترل چراغ‌ها و دوربین نمایشگاه برای مدل‌های سه‌بعدی در دسترس است.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
internal fun MusicPlayerSettingsCard(
    settings: StoredAppSettings,
    onBackgroundVideoEnabledChange: (Boolean) -> Unit
) {
    CockpitCard(contentPadding = 14.dp) {
        CockpitSectionTitle(
            title = "پخش‌کننده موزیک",
            icon = Icons.Default.MusicNote,
            tint = LedCyan
        )
        Spacer(modifier = Modifier.height(10.dp))

        val bgVideoOn = settings.musicSettings.backgroundVideoEnabled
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
                    .clickable { onBackgroundVideoEnabledChange(!bgVideoOn) }
                    .padding(vertical = 4.dp, horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (bgVideoOn) LedCyan.copy(alpha = 0.16f)
                            else MaterialTheme.colorScheme.surfaceVariant
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.OndemandVideo,
                        contentDescription = null,
                        tint = if (bgVideoOn) LedCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Column {
                    Text(
                        text = stringResource(R.string.settings_bg_video_title),
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Text(
                        text = stringResource(
                            if (bgVideoOn) R.string.settings_bg_video_desc_on
                            else R.string.settings_bg_video_desc_off
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Switch(
                checked = bgVideoOn,
                onCheckedChange = onBackgroundVideoEnabledChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color(0xFF06151C),
                    checkedTrackColor = LedCyan
                ),
                modifier = Modifier.testTag("settings_bg_video_switch")
            )
        }
    }
}

@Composable
internal fun EffectsLayoutStyleCard(
    selectedStyle: EffectsLayoutStyle,
    onEffectsLayoutStyleChange: (EffectsLayoutStyle) -> Unit
) {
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
                        val selected = selectedStyle == style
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

@Composable
internal fun ThemeSelectorCard(
    currentTheme: ThemeMode,
    onThemeChange: (ThemeMode) -> Unit
) {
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
                val selected = currentTheme == mode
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
