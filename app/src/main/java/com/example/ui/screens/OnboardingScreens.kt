package com.example.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Refresh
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.ConnectionMode
import com.example.model.VehicleType
import com.example.ui.components.VehicleStage
import com.example.ui.theme.LedAmber
import com.example.ui.theme.LedCyan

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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            modifier = Modifier.size(92.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (connectionMode == ConnectionMode.CHECKING) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(42.dp),
                        color = LedCyan,
                        strokeWidth = 3.dp
                    )
                } else {
                    Icon(
                        imageVector = if (isWifiConnected) Icons.Default.Wifi else Icons.Default.WifiOff,
                        contentDescription = if (isWifiConnected) "وای‌فای متصل است" else "وای‌فای متصل نیست",
                        tint = if (isWifiConnected) LedCyan else LedAmber,
                        modifier = Modifier.size(40.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Surface(
            shape = RoundedCornerShape(99.dp),
            color = if (isWifiConnected) LedCyan.copy(alpha = 0.14f) else LedAmber.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, if (isWifiConnected) LedCyan.copy(alpha = 0.5f) else LedAmber.copy(alpha = 0.5f))
        ) {
            Text(
                text = if (isWifiConnected) "وای‌فای متصل است · در حال جستجوی کیت…" else "وای‌فای گوشی متصل نیست",
                style = MaterialTheme.typography.labelMedium,
                color = if (isWifiConnected) LedCyan else LedAmber,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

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

        Spacer(modifier = Modifier.height(16.dp))

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "آدرس کیت در شبکه",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "http://$deviceIp",
                        style = MaterialTheme.typography.titleMedium,
                        color = LedCyan
                    )
                }
                IconButton(
                    onClick = { showIpDialog = true },
                    modifier = Modifier.testTag("edit_ip_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "ویرایش آدرس IP"
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Button(
            onClick = onRetry,
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("retry_connection_button"),
            shape = RoundedCornerShape(14.dp)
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
                .minimumInteractiveComponentSize()
                .testTag("open_wifi_settings_button"),
            shape = RoundedCornerShape(14.dp)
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
                .minimumInteractiveComponentSize()
                .testTag("demo_mode_button"),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = LedAmber),
            border = BorderStroke(1.dp, LedAmber.copy(alpha = 0.6f))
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
    onSelectVehicle: (VehicleType) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "کیت روی چه وسیله‌ای نصب است؟",
            style = MaterialTheme.typography.headlineMedium
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "برای نمایش دقیق چراغ‌ها روی پیش‌نمایش زنده، نوع وسیله نقلیه را انتخاب کنید.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(22.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            VehicleChoiceCard(
                title = "ماشین",
                subtitle = "پژو ۴۰۵ · نمای عقب و راهنماها",
                icon = Icons.Default.DirectionsCar,
                accent = LedCyan,
                modifier = Modifier
                    .weight(1f)
                    .testTag("pick_car_button"),
                onClick = { onSelectVehicle(VehicleType.CAR) }
            )
            VehicleChoiceCard(
                title = "موتور",
                subtitle = "موتور · نمای عقب و فلاشرها",
                icon = Icons.Default.TwoWheeler,
                accent = LedAmber,
                modifier = Modifier
                    .weight(1f)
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
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        tonalElevation = 3.dp
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        listOf(accent.copy(alpha = 0.10f), Color.Transparent)
                    )
                )
                .padding(vertical = 28.dp, horizontal = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(66.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier.size(36.dp)
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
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
fun ChannelNamingScreen(
    vehicleType: VehicleType,
    lamp0On: Boolean,
    lamp1On: Boolean,
    ch0Name: String,
    ch1Name: String,
    swapChannels: Boolean = false,
    commandStatus: String = "",
    onTestChannel: (Int) -> Unit,
    onNameChange: (Int, String) -> Unit,
    onToggleSwapChannels: () -> Unit = {},
    onSave: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("back_to_vehicle_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "بازگشت")
            }
            Text(
                text = "نام‌گذاری کانال‌ها",
                style = MaterialTheme.typography.headlineMedium
            )
        }

        Text(
            text = "روی هر دکمه تست بزنید تا چراغ مربوط روی وسیله روشن شود. اگر چراغ چپ و راست برعکس روشن شدند، از دکمه جابه‌جایی استفاده کنید.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp)
        )

        Spacer(modifier = Modifier.height(12.dp))

        VehicleStage(
            vehicleType = vehicleType,
            lamp0On = lamp0On,
            lamp1On = lamp1On,
            ch0Name = ch0Name.ifBlank { "کانال ۱" },
            ch1Name = ch1Name.ifBlank { "کانال ۲" },
            activeEffectLabel = commandStatus.ifBlank { null },
            onToggleChannel = onTestChannel
        )

        Spacer(modifier = Modifier.height(14.dp))

        ChannelInputCard(
            channelIndex = 0,
            label = if (swapChannels) "چپ · خروجی ۲ کیت (آبی فیروزه‌ای)" else "چپ · خروجی ۱ کیت (آبی فیروزه‌ای)",
            placeholder = "مثلاً چراغ سمت چپ",
            value = ch0Name,
            isOn = lamp0On,
            accent = LedCyan,
            onTest = { onTestChannel(0) },
            onValueChange = { onNameChange(0, it) }
        )

        Spacer(modifier = Modifier.height(8.dp))

        SwapChannelsBridgeButton(
            swapped = swapChannels,
            onClick = onToggleSwapChannels
        )

        Spacer(modifier = Modifier.height(8.dp))

        ChannelInputCard(
            channelIndex = 1,
            label = if (swapChannels) "راست · خروجی ۱ کیت (کهربایی)" else "راست · خروجی ۲ کیت (کهربایی)",
            placeholder = "مثلاً چراغ سمت راست",
            value = ch1Name,
            isOn = lamp1On,
            accent = LedAmber,
            onTest = { onTestChannel(1) },
            onValueChange = { onNameChange(1, it) }
        )

        Spacer(modifier = Modifier.height(20.dp))

        Button(
            onClick = onSave,
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("save_channels_button"),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text("ذخیره و ورود به کنترلر", style = MaterialTheme.typography.labelLarge)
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
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("swap_channels_button"),
        shape = RoundedCornerShape(14.dp),
        color = if (swapped) LedAmber.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        border = BorderStroke(1.2.dp, if (swapped) LedAmber else MaterialTheme.colorScheme.outline)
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
                    .size(36.dp)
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
    accent: Color,
    onTest: () -> Unit,
    onValueChange: (String) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (isOn) accent else MaterialTheme.colorScheme.outline
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onTest,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("test_channel_$channelIndex"),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.5.dp, if (isOn) accent else MaterialTheme.colorScheme.outline),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = if (isOn) accent.copy(alpha = 0.16f) else Color.Transparent,
                    contentColor = if (isOn) accent else MaterialTheme.colorScheme.onSurface
                )
            ) {
                Icon(
                    imageVector = Icons.Default.Lightbulb,
                    contentDescription = "تست کانال ${channelIndex + 1}",
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (isOn) "روشن" else "تست")
            }

            OutlinedTextField(
                value = value,
                onValueChange = onValueChange,
                label = { Text(label) },
                placeholder = { Text(placeholder) },
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("channel_name_input_$channelIndex")
            )
        }
    }
}
