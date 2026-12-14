package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.NetworkPing
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.TwoWheeler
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.StoredAppSettings
import com.example.model.ConnectionMode
import com.example.model.ThemeMode
import com.example.model.VehicleType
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
    onUpdateVehicleAndChannels: (VehicleType, String, String, Boolean) -> Unit,
    onResetOnboarding: () -> Unit
) {
    var ipField by remember(settings.deviceIp) { mutableStateOf(settings.deviceIp) }
    var ch0Field by remember(settings.channel0Name) { mutableStateOf(settings.channel0Name) }
    var ch1Field by remember(settings.channel1Name) { mutableStateOf(settings.channel1Name) }
    var vehicleChoice by remember(settings.vehicleType) { mutableStateOf(settings.vehicleType) }
    var swapChoice by remember(settings.swapChannels) { mutableStateOf(settings.swapChannels) }
    var showResetDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // ESP-07 Connection & Diagnostics
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("اتصال و عیب‌یابی کیت ESP-07", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(6.dp))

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
                    Text(text = statusText, style = MaterialTheme.typography.bodyMedium, color = statusColor)
                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = ipField,
                        onValueChange = { ipField = it },
                        label = { Text("آدرس IP کیت") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { onSaveIp(ipField) },
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                        ) {
                            Text("ذخیره IP")
                        }
                        OutlinedButton(
                            onClick = onPingNow,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("ping_now_button")
                        ) {
                            Icon(Icons.Default.NetworkPing, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("تست پینگ")
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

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
                        Switch(
                            checked = settings.bindWifi,
                            onCheckedChange = onBindWifiChange
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedButton(
                        onClick = onToggleDemo,
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("toggle_demo_settings_button"),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = LedAmber)
                    ) {
                        Icon(Icons.Default.Science, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (demoMode) "خروج از حالت آزمایشی و اتصال واقعی" else "فعال‌سازی حالت آزمایشی")
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "آخرین رویداد: $lastCommandLog",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Vehicle & Channels Editor
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("تنظیمات وسیله و کانال‌ها", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FilterChip(
                            selected = vehicleChoice == VehicleType.CAR,
                            onClick = { vehicleChoice = VehicleType.CAR },
                            label = { Text("ماشین") },
                            leadingIcon = { Icon(Icons.Default.DirectionsCar, contentDescription = null) },
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = vehicleChoice == VehicleType.BIKE,
                            onClick = { vehicleChoice = VehicleType.BIKE },
                            label = { Text("موتور") },
                            leadingIcon = { Icon(Icons.Default.TwoWheeler, contentDescription = null) },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = ch0Field,
                        onValueChange = { ch0Field = it },
                        label = { Text("نام کانال ۱ (آبی)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = ch1Field,
                        onValueChange = { ch1Field = it },
                        label = { Text("نام کانال ۲ (کهربایی)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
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
                                imageVector = Icons.Default.SwapHoriz,
                                contentDescription = null,
                                tint = if (swapChoice) LedAmber else LedCyan
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text("جابه‌جایی چراغ چپ و راست", style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    text = if (swapChoice) "خروجی ۲ برای چپ و خروجی ۱ برای راست"
                                    else "اگر چراغ چپ و راست برعکس است فعال کنید",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = swapChoice,
                            onCheckedChange = { swapChoice = it },
                            modifier = Modifier.testTag("settings_swap_channels_switch")
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = { onUpdateVehicleAndChannels(vehicleChoice, ch0Field, ch1Field, swapChoice) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("save_vehicle_settings_button")
                    ) {
                        Text("به‌روزرسانی مشخصات")
                    }
                }
            }
        }

        // Theme Selector
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("ظاهر برنامه", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = settings.themeMode == mode,
                                onClick = { onThemeChange(mode) },
                                label = { Text(mode.labelFa, maxLines = 1) },
                                modifier = Modifier.weight(1f)
                            )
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
                    .minimumInteractiveComponentSize()
                    .testTag("reset_setup_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusOffline),
                border = BorderStroke(1.dp, StatusOffline.copy(alpha = 0.5f))
            ) {
                Icon(Icons.Default.RestartAlt, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("تنظیم مجدد کانال‌ها و وسیله")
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
