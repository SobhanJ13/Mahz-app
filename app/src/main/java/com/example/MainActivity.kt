package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.AppDestination
import com.example.model.ConnectionMode
import com.example.model.MainTab
import com.example.ui.MainUiState
import com.example.ui.MainViewModel
import com.example.ui.components.VehicleStage
import com.example.ui.screens.BuilderTab
import com.example.ui.screens.ChannelNamingScreen
import com.example.ui.screens.ConnectionScreen
import com.example.ui.screens.EffectsTab
import com.example.ui.screens.MusicTab
import com.example.ui.screens.SettingsTab
import com.example.ui.screens.SoundKitTab
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.VehiclePickerScreen
import com.example.ui.theme.LedAmber
import com.example.ui.theme.LedCyan
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.StatusOffline
import com.example.ui.theme.StatusOnline
import com.example.ui.theme.MahzTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: MainViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            MahzTheme(themeMode = uiState.settings.themeMode) {
                MahzRootApp(
                    uiState = uiState,
                    viewModel = viewModel
                )
            }
        }
    }
}

@Composable
private fun MahzRootApp(
    uiState: MainUiState,
    viewModel: MainViewModel
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val lifecycleOwner = LocalLifecycleOwner.current

    val lamps by viewModel.lampState.collectAsStateWithLifecycle()

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> viewModel.onAppResumed()
                Lifecycle.Event.ON_STOP -> viewModel.onAppBackgrounded()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(uiState.snackbarMessage) {
        val msg = uiState.snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    if (uiState.destination == AppDestination.SPLASH) {
        SplashScreen(onSkip = viewModel::skipSplash)
        return
    }

    val screenFlashActive = uiState.settings.soundEngineSettings.screenFlashEnabled &&
        (lamps.lamp0On || lamps.lamp1On)

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .drawWithContent {
                drawContent()
                if (screenFlashActive) {
                    val leftAlpha = if (lamps.lamp0On) 0.22f else 0f
                    val rightAlpha = if (lamps.lamp1On) 0.22f else 0f
                    if (leftAlpha > 0f) {
                        drawRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(LedCyan.copy(alpha = leftAlpha), Color.Transparent),
                                startX = 0f,
                                endX = size.width * 0.42f
                            )
                        )
                    }
                    if (rightAlpha > 0f) {
                        drawRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(Color.Transparent, LedAmber.copy(alpha = rightAlpha)),
                                startX = size.width * 0.58f,
                                endX = size.width
                            )
                        )
                    }
                }
            },
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            CockpitHeader(
                connectionMode = uiState.connectionMode,
                demoMode = uiState.demoMode,
                latencyMs = uiState.lastLatencyMs,
                soundEnabled = uiState.settings.soundEngineSettings.enabled,
                onSoundToggle = viewModel::toggleSoundEngineEnabled,
                onBadgeClick = {
                    if (uiState.destination == AppDestination.MAIN) {
                        viewModel.selectTab(MainTab.SETTINGS)
                    } else {
                        viewModel.toggleDemoModeFromMain()
                    }
                }
            )
        },
        bottomBar = {
            if (uiState.destination == AppDestination.MAIN) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 4.dp
                ) {
                    val tabs = listOf(
                        MainTab.EFFECTS to Icons.Default.AutoAwesome,
                        MainTab.SOUND_KIT to Icons.Default.GraphicEq,
                        MainTab.BUILDER to Icons.Default.Build,
                        MainTab.MUSIC to Icons.Default.MusicNote,
                        MainTab.SETTINGS to Icons.Default.Settings
                    )
                    tabs.forEach { (tab, icon) ->
                        NavigationBarItem(
                            selected = uiState.activeTab == tab,
                            onClick = { viewModel.selectTab(tab) },
                            icon = { Icon(icon, contentDescription = tab.titleFa) },
                            label = {
                                Text(
                                    text = tab.titleFa,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp)
            ) {
                AnimatedContent(
                    targetState = uiState.destination,
                    label = "rootDestination"
                ) { dest ->
                    when (dest) {
                        AppDestination.CONNECT -> ConnectionScreen(
                            deviceIp = uiState.settings.deviceIp,
                            connectionMode = uiState.connectionMode,
                            isWifiConnected = uiState.isWifiConnected,
                            onRetry = viewModel::retryConnection,
                            onEnableDemo = viewModel::enableDemoMode,
                            onSaveIp = viewModel::saveDeviceIp
                        )

                        AppDestination.VEHICLE_PICK -> VehiclePickerScreen(
                            onSelectVehicle = viewModel::selectVehicle
                        )

                        AppDestination.CHANNEL_NAME -> {
                            val lamps by viewModel.lampState.collectAsStateWithLifecycle()
                            ChannelNamingScreen(
                                vehicleType = uiState.pendingVehicle,
                                lamp0On = lamps.lamp0On,
                                lamp1On = lamps.lamp1On,
                                ch0Name = uiState.pendingCh0Name,
                                ch1Name = uiState.pendingCh1Name,
                                commandStatus = uiState.lastCommandLog,
                                onTestChannel = viewModel::testChannelExclusive,
                                onNameChange = viewModel::updatePendingChannelName,
                                onSave = viewModel::saveOnboardingAndEnterMain,
                                onBack = viewModel::backToVehiclePick
                            )
                        }

                        AppDestination.MAIN -> MainDashboardContent(
                            uiState = uiState,
                            viewModel = viewModel
                        )

                        AppDestination.SPLASH -> Unit
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveVehicleStageBanner(
    uiState: MainUiState,
    viewModel: MainViewModel
) {
    val lamps by viewModel.lampState.collectAsStateWithLifecycle()
    val playbackState by viewModel.musicEngine.state.collectAsStateWithLifecycle()
    val stageLabel = when {
        playbackState.isPlaying -> "همگام با موزیک"
        uiState.builder.isPreviewing -> "پیش‌نمایش سازنده"
        uiState.activeEffectName != null -> uiState.activeEffectName
        else -> null
    }
    Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
        VehicleStage(
            vehicleType = uiState.settings.vehicleType,
            lamp0On = lamps.lamp0On,
            lamp1On = lamps.lamp1On,
            ch0Name = uiState.settings.channel0Name,
            ch1Name = uiState.settings.channel1Name,
            activeEffectLabel = stageLabel,
            onToggleChannel = viewModel::toggleManualChannel
        )
    }
}

@Composable
private fun MainDashboardContent(
    uiState: MainUiState,
    viewModel: MainViewModel
) {
    Column(modifier = Modifier.fillMaxSize()) {
        // Persistent Live Vehicle LED Stage (isolated from tab LazyColumn recompositions)
        LiveVehicleStageBanner(uiState = uiState, viewModel = viewModel)

        Box(modifier = Modifier.weight(1f)) {
            when (uiState.activeTab) {
                MainTab.EFFECTS -> EffectsTab(
                    ch0Name = uiState.settings.channel0Name,
                    ch1Name = uiState.settings.channel1Name,
                    lampStateFlow = viewModel.lampState,
                    activeEffectName = uiState.activeEffectName,
                    speedMultiplier = uiState.settings.speedMultiplier,
                    customEffects = uiState.customEffects,
                    onToggleEffect = viewModel::toggleOrRunEffect,
                    onEditEffect = viewModel::loadEffectIntoBuilder,
                    onDeleteCustomEffect = viewModel::deleteCustomEffect,
                    onManualChannel = viewModel::toggleManualChannel,
                    onToggleBoth = viewModel::toggleBothManual,
                    onStopAll = { viewModel.stopAllOutputs(sendToDevice = true) },
                    onSpeedChange = viewModel::setSpeedMultiplier
                )

                MainTab.SOUND_KIT -> {
                    val isTorchOn by viewModel.torchController.isTorchOn.collectAsStateWithLifecycle()
                    val playbackState by viewModel.musicEngine.state.collectAsStateWithLifecycle()
                    SoundKitTab(
                        ch0Name = uiState.settings.channel0Name,
                        ch1Name = uiState.settings.channel1Name,
                        soundSettings = uiState.settings.soundEngineSettings,
                        telemetryFlow = viewModel.soundEngine.telemetry,
                        lampStateFlow = viewModel.lampState,
                        hasFlashHardware = viewModel.torchController.hasFlashHardware,
                        isTorchOn = isTorchOn,
                        isMusicPlaying = playbackState.isPlaying,
                        activeEffectName = uiState.activeEffectName,
                        onUpdateSoundSettings = viewModel::updateSoundSettings,
                        onSelectProfileAndPreview = viewModel::selectSoundProfileAndPreview,
                        onMomentaryFlashPress = viewModel::onMomentaryFlashPress,
                        onMomentaryFlashRelease = viewModel::onMomentaryFlashRelease,
                        onStrobeHoldStart = viewModel::startHoldStrobe,
                        onStrobeHoldStop = viewModel::stopHoldStrobe,
                        onQuickPresetTrigger = viewModel::triggerQuickPresetByName,
                        onTestBurst = viewModel::triggerTestFlashBurst
                    )
                }

                MainTab.BUILDER -> BuilderTab(
                    builder = uiState.builder,
                    ch0Name = uiState.settings.channel0Name,
                    ch1Name = uiState.settings.channel1Name,
                    onNameChange = viewModel::setBuilderName,
                    onToggleStepChannel = viewModel::toggleBuilderStepChannel,
                    onUpdateDuration = viewModel::updateBuilderStepDuration,
                    onAddStep = viewModel::addBuilderStep,
                    onDuplicateStep = viewModel::duplicateBuilderStep,
                    onRemoveStep = viewModel::removeBuilderStep,
                    onTogglePreview = viewModel::toggleBuilderPreview,
                    onSaveEffect = viewModel::saveBuilderEffect
                )

                MainTab.MUSIC -> {
                    val playbackState by viewModel.musicEngine.state.collectAsStateWithLifecycle()
                    MusicTab(
                        playlists = uiState.playlists,
                        activePlaylistId = uiState.activePlaylistId,
                        playlist = uiState.playlist,
                        activeTrackIndex = uiState.activeTrackIndex,
                        searchQuery = uiState.searchQuery,
                        playbackState = playbackState,
                        musicSettings = uiState.settings.musicSettings,
                        hasAudioPermission = viewModel.musicEngine.hasAudioPermission(),
                    onPermissionResult = viewModel::onAudioPermissionResult,
                    onCreatePlaylist = viewModel::createPlaylist,
                    onSelectPlaylist = viewModel::selectPlaylist,
                    onRenamePlaylist = viewModel::renamePlaylist,
                    onDeletePlaylist = viewModel::deletePlaylist,
                    onClearPlaylist = viewModel::clearActivePlaylist,
                    onPickFiles = viewModel::loadPickedAudioFiles,
                    onPickFolder = viewModel::loadPickedFolder,
                    onRestoreDemoBeats = viewModel::restoreDemoPlaylist,
                    onPlayTrack = viewModel::playTrackAt,
                    onRemoveTrack = viewModel::removeTrackFromPlaylist,
                    onMoveTrack = viewModel::moveTrackInPlaylist,
                    onTogglePlayPause = viewModel::toggleMusicPlayPause,
                    onNextTrack = { viewModel.playNextTrack(autoAdvance = false) },
                    onPrevTrack = viewModel::playPrevTrack,
                    onPlayAll = viewModel::playAllFromStart,
                    onPlayShuffle = viewModel::playShuffleStart,
                    onSeek = viewModel::seekMusicTo,
                        onSearchChange = viewModel::setSearchQuery,
                        onUpdateSettings = viewModel::updateMusicSettings
                    )
                }

                MainTab.SETTINGS -> SettingsTab(
                    settings = uiState.settings,
                    connectionMode = uiState.connectionMode,
                    demoMode = uiState.demoMode,
                    lastLatencyMs = uiState.lastLatencyMs,
                    lastCommandLog = uiState.lastCommandLog,
                    onSaveIp = viewModel::saveDeviceIp,
                    onBindWifiChange = viewModel::setBindWifi,
                    onPingNow = viewModel::retryConnection,
                    onToggleDemo = viewModel::toggleDemoModeFromMain,
                    onThemeChange = viewModel::setThemeMode,
                    onUpdateVehicleAndChannels = viewModel::updateVehicleAndChannels,
                    onResetOnboarding = viewModel::resetSetup
                )
            }
        }
    }
}

@Composable
private fun CockpitHeader(
    connectionMode: ConnectionMode,
    demoMode: Boolean,
    latencyMs: Long?,
    soundEnabled: Boolean,
    onSoundToggle: () -> Unit,
    onBadgeClick: () -> Unit
) {
    val badgeColor = when {
        demoMode -> LedAmber
        connectionMode == ConnectionMode.ONLINE -> StatusOnline
        connectionMode == ConnectionMode.CHECKING -> MaterialTheme.colorScheme.onSurfaceVariant
        else -> StatusOffline
    }
    val badgeText = when {
        demoMode -> "آزمایشی"
        connectionMode == ConnectionMode.ONLINE -> if (latencyMs != null) "متصل · ${latencyMs}ms" else "متصل"
        connectionMode == ConnectionMode.CHECKING -> "در حال بررسی…"
        else -> "قطع"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = "MAHZ",
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleLarge
            )
            Text(
                text = "برای خاص بودن",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val soundColor = if (soundEnabled) LedCyan else MaterialTheme.colorScheme.onSurfaceVariant
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(99.dp))
                    .clickable(onClick = onSoundToggle)
                    .testTag("header_sound_toggle"),
                shape = RoundedCornerShape(99.dp),
                color = if (soundEnabled) LedCyan.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, if (soundEnabled) LedCyan.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outline)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (soundEnabled) Icons.Default.VolumeUp else Icons.Default.VolumeOff,
                        contentDescription = if (soundEnabled) "خاموش کردن صدای چراغ" else "روشن کردن صدای چراغ",
                        tint = soundColor,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (soundEnabled) "صدا" else "بی‌صدا",
                        style = MaterialTheme.typography.labelMedium,
                        color = soundColor
                    )
                }
            }

            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(99.dp))
                    .clickable(onClick = onBadgeClick)
                    .testTag("connection_status_badge"),
                shape = RoundedCornerShape(99.dp),
                color = badgeColor.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.7f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        modifier = Modifier.size(8.dp),
                        shape = CircleShape,
                        color = badgeColor
                    ) {}
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelMedium,
                        color = badgeColor
                    )
                }
            }
        }
    }
}
