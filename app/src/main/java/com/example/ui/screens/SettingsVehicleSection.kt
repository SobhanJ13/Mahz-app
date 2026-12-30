package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.TwoWheeler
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.StoredAppSettings
import com.example.model.BikeModel
import com.example.model.CarBodyColor
import com.example.model.CarModel
import com.example.model.SignalLamp
import com.example.model.SignalPosition
import com.example.model.SignalSide
import com.example.model.SignalZone
import com.example.model.TurnSignalColor
import com.example.model.VehicleType
import com.example.ui.components.CockpitCard
import com.example.ui.components.CockpitSectionTitle
import com.example.ui.theme.LedAmber
import com.example.ui.theme.LedCyan

@Composable
internal fun VehicleAndChannelSettingsSection(
    settings: StoredAppSettings,
    vehicleChoice: VehicleType,
    onVehicleChoiceChange: (VehicleType) -> Unit,
    carChoice: CarModel,
    onCarChoiceChange: (CarModel) -> Unit,
    bikeChoice: BikeModel,
    onBikeChoiceChange: (BikeModel) -> Unit,
    ch0Field: String,
    onCh0FieldChange: (String) -> Unit,
    ch1Field: String,
    onCh1FieldChange: (String) -> Unit,
    onBodyColorChange: (CarBodyColor) -> Unit,
    onBikePaintChange: (String) -> Unit,
    onSignalColorChange: (TurnSignalColor) -> Unit,
    onSignalPositionsChange: (Set<SignalPosition>) -> Unit,
    onToggleSignalPosition: (SignalPosition) -> Unit,
    onSignalLampsChange: ((Set<SignalLamp>) -> Unit)?,
    onToggleSignalLamp: ((SignalLamp) -> Unit)?,
    onToggleSignalZone: ((SignalZone) -> Unit)?,
    onSwapChannelsChange: (Boolean) -> Unit,
    onUpdateVehicleAndChannels: (VehicleType, String, String, Boolean, CarModel, BikeModel) -> Unit,
    onCancelPendingChanges: () -> Unit
) {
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
                onClick = { onVehicleChoiceChange(VehicleType.CAR) },
                label = { Text("ماشین") },
                shape = RoundedCornerShape(14.dp),
                leadingIcon = { Icon(Icons.Default.DirectionsCar, contentDescription = null) },
                modifier = Modifier.weight(1f)
            )
            FilterChip(
                selected = vehicleChoice == VehicleType.BIKE,
                onClick = { onVehicleChoiceChange(VehicleType.BIKE) },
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
                        onClick = { onCarChoiceChange(model) },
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
                        onClick = { onBikeChoiceChange(model) },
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

        Spacer(modifier = Modifier.height(14.dp))
        val activeLamps = settings.signalLamps
        val supportedForSummary = if (vehicleChoice == VehicleType.CAR) {
            carChoice.supportedSignalLamps
        } else {
            BikeModel.SUPPORTED_SIGNAL_LAMPS
        }
        val displayedZones = if (vehicleChoice == VehicleType.CAR) {
            listOf(SignalZone.FRONT, SignalZone.MIRROR, SignalZone.FENDER, SignalZone.REAR)
        } else {
            listOf(SignalZone.FRONT, SignalZone.REAR)
        }

        fun legacyPosForZone(zone: SignalZone): SignalPosition = when (zone) {
            SignalZone.FRONT -> SignalPosition.FRONT
            SignalZone.FENDER, SignalZone.MIRROR -> SignalPosition.FENDER
            SignalZone.REAR -> SignalPosition.REAR
        }

        fun applyLampSet(target: Set<SignalLamp>) {
            if (onSignalLampsChange != null) {
                onSignalLampsChange(target)
            } else {
                onSignalPositionsChange(SignalLamp.toLegacyPositions(target))
            }
        }

        fun toggleSingleLamp(lamp: SignalLamp) {
            if (onToggleSignalLamp != null) {
                onToggleSignalLamp(lamp)
            } else {
                val next = if (lamp in activeLamps) activeLamps - lamp else activeLamps + lamp
                applyLampSet(next)
            }
        }

        fun toggleZonePair(zone: SignalZone) {
            if (onToggleSignalZone != null) {
                onToggleSignalZone(zone)
            } else {
                onToggleSignalPosition(legacyPosForZone(zone))
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (vehicleChoice == VehicleType.CAR) {
                    "چراغ‌های راهنمای فعال خودرو"
                } else {
                    "چراغ‌های راهنمای فعال موتور"
                },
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
                    text = SignalLamp.summaryFa(activeLamps, supportedForSummary),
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
            text = "می‌توانید هر چراغ راهنما را جداگانه روشن یا خاموش کنید (مثلاً فقط راهنمای چپ آینه یا جلو و عقب):",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(8.dp))

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            displayedZones.forEach { zone ->
                val leftLamp = zone.leftLamp
                val rightLamp = zone.rightLamp
                val leftOn = leftLamp in activeLamps
                val rightOn = rightLamp in activeLamps
                val bothOn = leftOn && rightOn
                val anyOn = leftOn || rightOn
                val isZoneSupported = vehicleChoice == VehicleType.BIKE ||
                    zone in carChoice.supportedSignalZones
                val availabilityNote = when {
                    vehicleChoice == VehicleType.CAR && zone == SignalZone.MIRROR && !carChoice.hasMirrorSignal ->
                        "مخصوص پارس و دنا پلاس"
                    vehicleChoice == VehicleType.CAR && zone == SignalZone.FENDER && !carChoice.hasFenderSignal ->
                        "در دنا پلاس موجود نیست"
                    else -> null
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(
                        alpha = if (isZoneSupported) 0.42f else 0.24f
                    ),
                    border = BorderStroke(
                        1.dp,
                        if (anyOn && isZoneSupported) LedAmber.copy(alpha = 0.40f)
                        else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = zone.labelFa,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isZoneSupported) {
                                        MaterialTheme.colorScheme.onSurface
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (availabilityNote != null) {
                                    Text(
                                        text = availabilityNote,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { toggleZonePair(zone) }
                                    .testTag("settings_signal_pos_${zone.id}"),
                                shape = RoundedCornerShape(10.dp),
                                color = if (bothOn) LedAmber.copy(alpha = 0.18f)
                                else MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                                border = BorderStroke(
                                    1.dp,
                                    if (bothOn) LedAmber.copy(alpha = 0.8f)
                                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (bothOn) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = LedAmber,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                    }
                                    Text(
                                        text = when {
                                            bothOn -> "هر دو فعال"
                                            anyOn -> "تکی"
                                            else -> "خاموش"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (bothOn) FontWeight.Bold else FontWeight.Medium,
                                        color = if (bothOn) LedAmber else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(leftLamp, rightLamp).forEach { lamp ->
                                val lampOn = lamp in activeLamps
                                val sideAccent = if (lamp.side == SignalSide.LEFT) LedCyan else LedAmber
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { toggleSingleLamp(lamp) }
                                        .semantics { contentDescription = lamp.labelFa }
                                        .testTag("settings_signal_lamp_${lamp.id}"),
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (lampOn) sideAccent.copy(alpha = 0.16f)
                                    else MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                                    border = BorderStroke(
                                        if (lampOn) 1.3.dp else 1.dp,
                                        if (lampOn) sideAccent.copy(alpha = 0.85f)
                                        else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (lampOn) sideAccent
                                                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                                                )
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = lamp.shortLabelFa,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (lampOn) FontWeight.Bold else FontWeight.Medium,
                                            color = if (lampOn) MaterialTheme.colorScheme.onSurface
                                            else MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (lampOn) {
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                tint = sideAccent,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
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
            val presets = if (vehicleChoice == VehicleType.CAR) {
                listOf(
                    Triple("all", "همه", SignalLamp.ALL),
                    Triple("left", "فقط چپ", SignalLamp.bySide(SignalSide.LEFT)),
                    Triple("right", "فقط راست", SignalLamp.bySide(SignalSide.RIGHT)),
                    Triple("mirror", "فقط آینه‌ها", SignalZone.MIRROR.pairLamps),
                    Triple("rear", "فقط عقب", SignalZone.REAR.pairLamps),
                    Triple("front", "فقط جلو", SignalZone.FRONT.pairLamps),
                    Triple("fender", "فقط گلگیر", SignalZone.FENDER.pairLamps)
                )
            } else {
                listOf(
                    Triple("all", "همه", BikeModel.SUPPORTED_SIGNAL_LAMPS),
                    Triple("left", "فقط چپ", setOf(SignalLamp.FRONT_LEFT, SignalLamp.REAR_LEFT)),
                    Triple("right", "فقط راست", setOf(SignalLamp.FRONT_RIGHT, SignalLamp.REAR_RIGHT)),
                    Triple("rear", "فقط عقب", SignalZone.REAR.pairLamps),
                    Triple("front", "فقط جلو", SignalZone.FRONT.pairLamps)
                )
            }
            presets.forEach { (key, label, targetSet) ->
                val isPresetSelected = (activeLamps intersect supportedForSummary) ==
                    (targetSet intersect supportedForSummary) &&
                    (targetSet intersect supportedForSummary).isNotEmpty()
                FilterChip(
                    selected = isPresetSelected,
                    onClick = { applyLampSet(targetSet) },
                    label = { Text(label) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("settings_signal_pos_preset_$key")
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = ch0Field,
            onValueChange = onCh0FieldChange,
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
            onValueChange = onCh1FieldChange,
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
                    onClick = onCancelPendingChanges,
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
