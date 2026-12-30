package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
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
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlin.random.Random
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.AppDestination
import com.example.model.ConnectionMode
import com.example.model.MainTab
import com.example.model.VehicleType
import com.example.ui.MainUiState
import com.example.ui.MainViewModel
import com.example.ui.components.PulsingDot
import com.example.ui.components.VehicleStage
import com.example.ui.screens.BuilderTab
import com.example.ui.screens.ChannelNamingScreen
import com.example.ui.screens.ConnectionScreen
import com.example.ui.screens.EffectsTab
import com.example.ui.screens.IntroAnimationScreen
import com.example.ui.screens.MusicTab
import com.example.ui.screens.OnboardingBottomStepper
import com.example.ui.screens.SettingsTab
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.VehicleModelPickerScreen
import com.example.ui.screens.VehiclePickerScreen
import com.example.ui.theme.LedAmber
import com.example.ui.theme.LedCyan
import com.example.ui.theme.LocalCockpitTokens
import com.example.ui.theme.MahzTheme
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.StatusOffline
import com.example.ui.theme.StatusOnline
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: MainViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val useDark = uiState.destination == AppDestination.INTRO ||
                when (uiState.settings.themeMode) {
                    com.example.model.ThemeMode.DARK -> true
                    com.example.model.ThemeMode.LIGHT -> false
                    com.example.model.ThemeMode.SYSTEM -> systemDark
                }

            DisposableEffect(useDark) {
                enableEdgeToEdge(
                    statusBarStyle = if (useDark) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT
                        )
                    },
                    navigationBarStyle = if (useDark) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT
                        )
                    }
                )
                onDispose {}
            }

            MahzTheme(themeMode = uiState.settings.themeMode) {
                MahzRootApp(
                    uiState = uiState,
                    viewModel = viewModel
                )
            }
        }
    }
}

private data class NavTabSpec(
    val tab: MainTab,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val mainNavTabs = listOf(
    NavTabSpec(MainTab.EFFECTS, Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome),
    NavTabSpec(MainTab.BUILDER, Icons.Filled.Build, Icons.Outlined.Build),
    NavTabSpec(MainTab.MUSIC, Icons.Filled.MusicNote, Icons.Outlined.MusicNote),
    NavTabSpec(MainTab.SETTINGS, Icons.Filled.Settings, Icons.Outlined.Settings)
)

@Composable
private fun MahzRootApp(
    uiState: MainUiState,
    viewModel: MainViewModel
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val lifecycleOwner = LocalLifecycleOwner.current
    val tokens = LocalCockpitTokens.current
    val context = LocalContext.current
    val isMusicPlayingForPerm by remember(viewModel) {
        viewModel.musicEngine.state.map { it.isPlaying }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = viewModel.musicEngine.state.value.isPlaying)
    var askedNotifPerm by rememberSaveable { mutableStateOf(false) }
    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }

    val musicFilesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
        onResult = { uris ->
            if (uris.isNotEmpty()) {
                uris.forEach { uri ->
                    runCatching {
                        context.contentResolver.takePersistableUriPermission(
                            uri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION
                        )
                    }
                }
                viewModel.enterMusicSection()
                viewModel.loadPickedAudioFiles(uris)
            }
        }
    )

    val musicFilesFallbackLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetMultipleContents(),
        onResult = { uris ->
            if (uris.isNotEmpty()) {
                uris.forEach { uri ->
                    runCatching {
                        context.contentResolver.takePersistableUriPermission(
                            uri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION
                        )
                    }
                }
                viewModel.enterMusicSection()
                viewModel.loadPickedAudioFiles(uris)
            }
        }
    )

    val musicFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
        onResult = { uri ->
            if (uri != null) {
                runCatching {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                }
                viewModel.enterMusicSection()
                viewModel.loadPickedFolder(uri)
            }
        }
    )

    val launchPickMusicFiles: () -> Unit = {
        viewModel.enterMusicSection()
        runCatching {
            musicFilesLauncher.launch(arrayOf("audio/*", "application/ogg", "application/x-flac"))
        }.onFailure {
            runCatching {
                musicFilesFallbackLauncher.launch("audio/*")
            }.onFailure {
                viewModel.showPickerError("باز کردن انتخابگر آهنگ ممکن نشد")
            }
        }
    }

    val launchPickMusicFolder: () -> Unit = {
        viewModel.enterMusicSection()
        runCatching {
            musicFolderLauncher.launch(null)
        }.onFailure {
            viewModel.showPickerError("باز کردن انتخابگر پوشه ممکن نشد")
        }
    }

    val isAnyPlaybackActive = isMusicPlayingForPerm ||
        (uiState.destination == AppDestination.MAIN &&
            uiState.activeEffectName != null &&
            uiState.activeEffectName != "__handshake__")
    LaunchedEffect(isAnyPlaybackActive) {
        if (isAnyPlaybackActive &&
            !askedNotifPerm &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
        ) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                askedNotifPerm = true
                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.onAppResumed()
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

    if (uiState.destination == AppDestination.INTRO) {
        IntroAnimationScreen(onFinished = viewModel::finishIntro)
        return
    }

    var isShowroomFullscreen by rememberSaveable { mutableStateOf(false) }
    var activeMahzMessage by remember { mutableStateOf<MahzSafetyMessage?>(null) }
    val supports3DShowroom = uiState.settings.vehicleType == VehicleType.CAR ||
        uiState.settings.bikeModel.is3D
    val isCarMainFullscreen = isShowroomFullscreen &&
        uiState.destination == AppDestination.MAIN &&
        supports3DShowroom

    LaunchedEffect(uiState.destination, supports3DShowroom) {
        if (uiState.destination != AppDestination.MAIN || !supports3DShowroom) {
            isShowroomFullscreen = false
        }
    }

    BackHandler(enabled = isCarMainFullscreen) {
        isShowroomFullscreen = false
    }

    activeMahzMessage?.let { message ->
        MahzSafetyMessageDialog(
            message = message,
            onDismiss = { activeMahzMessage = null }
        )
    }

    val rootBackdropBrush = remember(tokens.backdropTop, tokens.backdropBottom) {
        Brush.verticalGradient(listOf(tokens.backdropTop, tokens.backdropBottom))
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(rootBackdropBrush)
    ) {
        val useSideRail = maxWidth >= 700.dp &&
            uiState.destination == AppDestination.MAIN &&
            !isCarMainFullscreen

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onBackground,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                if (!isCarMainFullscreen) {
                    CockpitHeader(
                        connectionMode = uiState.connectionMode,
                        demoMode = uiState.demoMode,
                        latencyMs = uiState.lastLatencyMs,
                        onLogoClick = {
                            activeMahzMessage = MahzSafetyMessages[Random.nextInt(MahzSafetyMessages.size)]
                        },
                        onBadgeClick = {
                            if (uiState.destination == AppDestination.MAIN) {
                                viewModel.selectTab(MainTab.SETTINGS)
                            } else {
                                viewModel.toggleDemoModeFromMain()
                            }
                        }
                    )
                }
            },
            bottomBar = {
                if (!isCarMainFullscreen) {
                    when (uiState.destination) {
                        AppDestination.MAIN -> {
                            if (!useSideRail) {
                                CockpitBottomDock(
                                    activeTab = uiState.activeTab,
                                    onSelectTab = viewModel::selectTab
                                )
                            }
                        }

                        AppDestination.VEHICLE_PICK -> OnboardingBottomStepper(
                            currentStep = 0,
                            onStepClick = viewModel::navigateOnboardingStep
                        )

                        AppDestination.VEHICLE_MODEL -> OnboardingBottomStepper(
                            currentStep = 1,
                            onStepClick = viewModel::navigateOnboardingStep
                        )

                        AppDestination.CHANNEL_NAME -> OnboardingBottomStepper(
                            currentStep = 2,
                            onStepClick = viewModel::navigateOnboardingStep
                        )

                        else -> Unit
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
                    .imePadding()
            ) {
                if (useSideRail) {
                    NavigationRail(
                        containerColor = tokens.dockSurface,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(modifier = Modifier.height(12.dp))
                        mainNavTabs.forEach { spec ->
                            val selected = uiState.activeTab == spec.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(spec.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) spec.selectedIcon else spec.unselectedIcon,
                                        contentDescription = spec.tab.titleFa
                                    )
                                },
                                label = { Text(spec.tab.titleFa) },
                                modifier = Modifier.testTag("nav_tab_${spec.tab.name.lowercase()}")
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(
                                if (isCarMainFullscreen) {
                                    Modifier
                                } else {
                                    Modifier.widthIn(max = if (useSideRail) 780.dp else 600.dp)
                                }
                            )
                    ) {
                        AnimatedContent(
                            targetState = uiState.destination,
                            transitionSpec = {
                                fadeIn(tween(240)) togetherWith fadeOut(tween(180))
                            },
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
                                    selectedVehicle = uiState.pendingVehicle,
                                    onSelectVehicle = viewModel::selectVehicle
                                )

                                AppDestination.VEHICLE_MODEL -> VehicleModelPickerScreen(
                                    vehicleType = uiState.pendingVehicle,
                                    carModel = uiState.pendingCarModel,
                                    bikeModel = uiState.pendingBikeModel,
                                    bodyColor = uiState.settings.carBodyColor,
                                    bikePaintId = uiState.settings.bikePaintId,
                                    signalColor = uiState.settings.turnSignalColor,
                                    signalPositions = uiState.settings.signalPositions,
                                    signalLamps = uiState.settings.signalLamps,
                                    showroomLight = uiState.showroomLight,
                                    onSelectCarModel = viewModel::selectPendingCarModel,
                                    onSelectBikeModel = viewModel::selectPendingBikeModel,
                                    onSelectBodyColor = viewModel::selectCarBodyColor,
                                    onSelectBikePaintId = viewModel::selectBikePaintId,
                                    onSelectSignalColor = viewModel::selectTurnSignalColor,
                                    onHeadModeChange = viewModel::setShowroomHeadlightMode,
                                    onToggleFog = viewModel::toggleShowroomFogLight,
                                    onToggleBrake = viewModel::toggleShowroomBrakeLight,
                                    onToggleReverse = viewModel::toggleShowroomReverseLight,
                                    onToggleDrive = viewModel::toggleShowroomWheelsSpin,
                                    onToggleAutoRotate = viewModel::toggleShowroomAutoRotate,
                                    onEnvChange = viewModel::setShowroomEnv,
                                    onCameraChange = viewModel::setShowroomCamera,
                                    onFlash = viewModel::triggerShowroomFlash,
                                    onWelcomeShow = viewModel::triggerShowroomWelcomeShow,
                                    onContinue = viewModel::proceedToCalibration,
                                    onBack = viewModel::backToVehiclePick
                                )

                                AppDestination.CHANNEL_NAME -> {
                                    ChannelNamingScreen(
                                        vehicleType = uiState.pendingVehicle,
                                        carModel = uiState.pendingCarModel,
                                        bikeModel = uiState.pendingBikeModel,
                                        bodyColor = uiState.settings.carBodyColor,
                                        bikePaintId = uiState.settings.bikePaintId,
                                        lampStateFlow = viewModel.lampState,
                                        ch0Name = uiState.pendingCh0Name,
                                        ch1Name = uiState.pendingCh1Name,
                                        signalColor = uiState.settings.turnSignalColor,
                                        signalPositions = uiState.settings.signalPositions,
                                        signalLamps = uiState.settings.signalLamps,
                                        showroomLight = uiState.showroomLight,
                                        swapChannels = uiState.pendingSwapChannels,
                                        commandStatus = uiState.lastCommandLog,
                                        onTestChannel = viewModel::testChannelExclusive,
                                        onNameChange = viewModel::updatePendingChannelName,
                                        onToggleSwapChannels = viewModel::togglePendingSwapChannels,
                                        onSave = viewModel::saveOnboardingAndEnterMain,
                                        onBack = viewModel::backToVehicleModel
                                    )
                                }

                                AppDestination.MAIN -> MainDashboardContent(
                                    uiState = uiState,
                                    viewModel = viewModel,
                                    isShowroomFullscreen = isCarMainFullscreen,
                                    onToggleShowroomFullscreen = { isShowroomFullscreen = !isShowroomFullscreen },
                                    onLaunchPickMusicFiles = launchPickMusicFiles,
                                    onLaunchPickMusicFolder = launchPickMusicFolder
                                )

                                AppDestination.SPLASH,
                                AppDestination.INTRO -> Unit
                            }
                        }
                    }
                }
            }
        }
    }

    val pendingConflict = uiState.pendingMusicConflict
    if (pendingConflict != null) {
        var autoStopChecked by remember(pendingConflict) { mutableStateOf(false) }
        val effectActive = pendingConflict.isEffectRunning
        AlertDialog(
            onDismissRequest = viewModel::dismissPendingMusicConflict,
            icon = {
                Icon(
                    imageVector = if (effectActive) Icons.Filled.AutoAwesome else Icons.Filled.MusicNote,
                    contentDescription = if (effectActive) "افکت در حال اجراست" else "موزیک در حال پخش است",
                    tint = if (effectActive) LedCyan else LedAmber
                )
            },
            title = {
                Text(
                    text = if (effectActive) "افکت در حال اجراست" else "موزیک در حال پخش است",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    val bodyText = if (effectActive) {
                        "${pendingConflict.trackTitle} در حال اجراست. برای ${pendingConflict.actionLabel}، می‌خواهید افکت متوقف شود تا تداخلی پیش نیاید؟"
                    } else if (pendingConflict.trackTitle.isNotBlank()) {
                        "آهنگ «${pendingConflict.trackTitle}» در حال پخش است. برای اجرای ${pendingConflict.actionLabel}، می‌خواهید آهنگ متوقف شود تا تداخلی پیش نیاید؟"
                    } else {
                        "یک آهنگ در حال پخش است. برای اجرای ${pendingConflict.actionLabel}، می‌خواهید آهنگ متوقف شود تا تداخلی پیش نیاید؟"
                    }
                    Text(
                        text = bodyText,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { autoStopChecked = !autoStopChecked }
                            .padding(vertical = 4.dp)
                            .testTag("auto_stop_music_checkbox"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = autoStopChecked,
                            onCheckedChange = { autoStopChecked = it }
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "دفعه بعد خودکار متوقف شود",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.confirmPendingMusicConflict(autoStopChecked) },
                    modifier = Modifier.testTag("confirm_stop_music_run_effect")
                ) {
                    Text(
                        text = if (effectActive) "توقف افکت و پخش" else "توقف آهنگ و اجرا",
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = viewModel::dismissPendingMusicConflict,
                    modifier = Modifier.testTag("cancel_music_conflict_dialog")
                ) {
                    Text(if (effectActive) "ادامه افکت" else "ادامه پخش")
                }
            }
        )
    }
}

@Composable
private fun CockpitBottomDock(
    activeTab: MainTab,
    onSelectTab: (MainTab) -> Unit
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
                .widthIn(max = 560.dp),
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
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                mainNavTabs.forEach { spec ->
                    val selected = activeTab == spec.tab
                    val accent = when (spec.tab) {
                        MainTab.EFFECTS -> LedAmber
                        MainTab.BUILDER -> LedCyan
                        MainTab.MUSIC -> LedAmber
                        MainTab.SETTINGS -> MaterialTheme.colorScheme.primary
                    }
                    val pillColor by animateColorAsState(
                        targetValue = if (selected) accent.copy(alpha = 0.16f) else Color.Transparent,
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        label = "navPill"
                    )
                    val contentColor by animateColorAsState(
                        targetValue = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                        animationSpec = tween(180),
                        label = "navTint"
                    )

                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { onSelectTab(spec.tab) }
                            .testTag("nav_tab_${spec.tab.name.lowercase()}"),
                        shape = RoundedCornerShape(18.dp),
                        color = pillColor,
                        contentColor = contentColor,
                        border = if (selected) BorderStroke(1.dp, accent.copy(alpha = 0.35f)) else null
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = if (selected) spec.selectedIcon else spec.unselectedIcon,
                                contentDescription = spec.tab.titleFa,
                                tint = contentColor,
                                modifier = Modifier.size(21.dp)
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = spec.tab.titleFa,
                                fontSize = 11.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = contentColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveVehicleStageBanner(
    uiState: MainUiState,
    viewModel: MainViewModel,
    isFullscreen: Boolean,
    onToggleFullscreen: () -> Unit,
    modifier: Modifier = Modifier
) {
    val staticStageLabel = when {
        uiState.builder.isPreviewing -> "پیش‌نمایش سازنده"
        uiState.activeEffectName == "__handshake__" -> "متصل شد ✓"
        uiState.activeEffectName == "__composer__" -> "افکت ترکیبی (${uiState.composerItems.size})"
        uiState.activeEffectName != null -> uiState.activeEffectName
        else -> null
    }
    val stageLabelFlow = remember(viewModel, staticStageLabel) {
        viewModel.musicEngine.state
            .map { playback ->
                if (playback.isPlaying) {
                    val pat = playback.activePattern.labelFa
                    if (playback.detectedBpm > 0) "$pat · ${playback.detectedBpm} BPM"
                    else "ریتم هوشمند · $pat"
                } else {
                    staticStageLabel
                }
            }
            .distinctUntilChanged()
    }
    Box(
        modifier = modifier.padding(
            horizontal = if (isFullscreen) 10.dp else 16.dp,
            vertical = 6.dp
        )
    ) {
        VehicleStage(
            vehicleType = uiState.settings.vehicleType,
            carModel = uiState.settings.carModel,
            bikeModel = uiState.settings.bikeModel,
            bodyColor = uiState.settings.carBodyColor,
            bikePaintId = uiState.settings.bikePaintId,
            ch0Name = uiState.settings.channel0Name,
            ch1Name = uiState.settings.channel1Name,
            signalColor = uiState.settings.turnSignalColor,
            signalPositions = uiState.settings.signalPositions,
            signalLamps = uiState.settings.signalLamps,
            showroomLight = uiState.showroomLight,
            activeEffectLabel = staticStageLabel,
            lampStateFlow = viewModel.lampState,
            activeEffectPatternFlow = viewModel.activeEffectPattern,
            activeEffectLabelFlow = stageLabelFlow,
            isFullscreen = isFullscreen,
            onToggleFullscreen = onToggleFullscreen,
            onToggleGuides = viewModel::toggleShowroomGuides,
            onToggleChannel = viewModel::toggleManualChannel,
            modifier = if (isFullscreen) Modifier.fillMaxSize() else Modifier
        )
    }
}

@Composable
private fun MainDashboardContent(
    uiState: MainUiState,
    viewModel: MainViewModel,
    isShowroomFullscreen: Boolean,
    onToggleShowroomFullscreen: () -> Unit,
    onLaunchPickMusicFiles: () -> Unit,
    onLaunchPickMusicFolder: () -> Unit
) {
    val density = LocalDensity.current
    val imeInsets = WindowInsets.ime
    val isImeVisible by remember(imeInsets, density) {
        derivedStateOf { imeInsets.getBottom(density) > 0 }
    }
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val collapseStageForIme = isImeVisible && !isShowroomFullscreen && maxHeight < 560.dp
        Column(modifier = Modifier.fillMaxSize()) {
            // Persistent Live Vehicle LED Stage (kept in same tree slot so 3D WebGL never reloads)
            LiveVehicleStageBanner(
                uiState = uiState,
                viewModel = viewModel,
                isFullscreen = isShowroomFullscreen,
                onToggleFullscreen = onToggleShowroomFullscreen,
                modifier = when {
                    isShowroomFullscreen -> Modifier.weight(1f).fillMaxWidth()
                    collapseStageForIme -> Modifier
                        .fillMaxWidth()
                        .layout { measurable, constraints ->
                            measurable.measure(constraints)
                            layout(0, 0) {}
                        }
                    else -> Modifier.fillMaxWidth()
                }
            )

            if (!isShowroomFullscreen) {
                Box(modifier = Modifier.weight(1f)) {
                AnimatedContent(
                    targetState = uiState.activeTab,
                    transitionSpec = {
                        fadeIn(tween(120)) togetherWith fadeOut(tween(90))
                    },
                    label = "mainTab"
                ) { activeTab ->
                when (activeTab) {
                    MainTab.EFFECTS -> EffectsTab(
                        ch0Name = uiState.settings.channel0Name,
                        ch1Name = uiState.settings.channel1Name,
                        lampStateFlow = viewModel.lampState,
                        activeEffectName = uiState.activeEffectName,
                        speedMultiplier = uiState.settings.speedMultiplier,
                        effectSpeeds = uiState.settings.effectSpeeds,
                        customEffects = uiState.customEffects,
                        onToggleEffect = viewModel::toggleOrRunEffect,
                        onEditEffect = viewModel::loadEffectIntoBuilder,
                        onDeleteCustomEffect = viewModel::deleteCustomEffect,
                        onManualChannel = viewModel::toggleManualChannel,
                        onToggleBoth = viewModel::toggleBothManual,
                        onStopAll = { viewModel.stopAllOutputs(sendToDevice = true) },
                        onSpeedChange = viewModel::setSpeedMultiplier,
                        onEffectSpeedChange = viewModel::setEffectSpeed,
                        layoutStyle = uiState.settings.effectsLayoutStyle
                    )

                    MainTab.BUILDER -> BuilderTab(
                        builder = uiState.builder,
                        ch0Name = uiState.settings.channel0Name,
                        ch1Name = uiState.settings.channel1Name,
                        customEffects = uiState.customEffects,
                        activeEffectName = uiState.activeEffectName,
                        composerItems = uiState.composerItems,
                        onSelectSubTab = viewModel::setBuilderSubTab,
                        onNameChange = viewModel::setBuilderName,
                        onToggleStepChannel = viewModel::toggleBuilderStepChannel,
                        onUpdateDuration = viewModel::updateBuilderStepDuration,
                        onAddStep = viewModel::addBuilderStep,
                        onDuplicateStep = viewModel::duplicateBuilderStep,
                        onRemoveStep = viewModel::removeBuilderStep,
                        onClearSteps = viewModel::clearBuilderSteps,
                        onTogglePreview = viewModel::toggleBuilderPreview,
                        onSaveEffect = viewModel::saveBuilderEffect,
                        onAddComposerItem = viewModel::addComposerItem,
                        onUpdateComposerItemRepeat = viewModel::updateComposerItemRepeat,
                        onCycleComposerItemSpeed = viewModel::cycleComposerItemSpeed,
                        onMoveComposerItem = viewModel::moveComposerItem,
                        onRemoveComposerItem = viewModel::removeComposerItem,
                        onClearComposer = viewModel::clearComposer,
                        onTogglePlayComposer = viewModel::toggleRunComposer,
                        onSaveComposer = viewModel::saveComposerAsCustomEffect,
                        onPreviewBlocked = viewModel::notifyBuilderPreviewLocked
                    )

                    MainTab.MUSIC -> {
                        val analysisStatuses by viewModel.trackAnalysisStatuses.collectAsStateWithLifecycle()
                        MusicTab(
                            playlists = uiState.playlists,
                            activePlaylistId = uiState.activePlaylistId,
                            playlist = uiState.playlist,
                            activeTrackIndex = uiState.activeTrackIndex,
                            searchQuery = uiState.searchQuery,
                            playbackStateFlow = viewModel.musicEngine.state,
                            analysisStatuses = analysisStatuses,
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
                            onLaunchPickFiles = onLaunchPickMusicFiles,
                            onLaunchPickFolder = onLaunchPickMusicFolder,
                            onPickerError = viewModel::showPickerError,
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
                        onEffectsLayoutStyleChange = viewModel::setEffectsLayoutStyle,
                        onBodyColorChange = viewModel::selectCarBodyColor,
                        onBikePaintChange = viewModel::selectBikePaintId,
                        onSignalColorChange = viewModel::selectTurnSignalColor,
                        onSignalPositionsChange = viewModel::setSignalPositions,
                        onToggleSignalPosition = viewModel::toggleSignalPosition,
                        onSignalLampsChange = viewModel::setSignalLamps,
                        onToggleSignalLamp = viewModel::toggleSignalLamp,
                        onToggleSignalZone = viewModel::toggleSignalZone,
                        showroomLight = uiState.showroomLight,
                        onHeadModeChange = viewModel::setShowroomHeadlightMode,
                        onToggleFog = viewModel::toggleShowroomFogLight,
                        onToggleBrake = viewModel::toggleShowroomBrakeLight,
                        onToggleReverse = viewModel::toggleShowroomReverseLight,
                        onToggleDrive = viewModel::toggleShowroomWheelsSpin,
                        onToggleAutoRotate = viewModel::toggleShowroomAutoRotate,
                        onEnvChange = viewModel::setShowroomEnv,
                        onCameraChange = viewModel::setShowroomCamera,
                        onFlash = viewModel::triggerShowroomFlash,
                        onWelcomeShow = viewModel::triggerShowroomWelcomeShow,
                        onSwapChannelsChange = viewModel::setSwapChannels,
                        onBackgroundVideoEnabledChange = viewModel::setMusicBackgroundVideoEnabled,
                        wifiSaveState = uiState.wifiSaveState,
                        onClearWifiSaveState = viewModel::clearWifiSaveState,
                        onSaveWifiApSettings = viewModel::saveWifiApSettings,
                        onUpdateVehicleAndChannels = viewModel::updateVehicleAndChannels,
                        onResetOnboarding = viewModel::resetSetup
                    )
                }
            }
            }
        }
    }
    }
}

private data class MahzSafetyMessage(
    val body: String,
    val signature: String = "شکارچی MAHZ | برای خاص بودن"
)

private val MahzSafetyMessages = listOf(
    MahzSafetyMessage(
        body = "مراقب خودت و عزیزانت باش!\nممنون که شکارچی MAHZ رو انتخاب کردی.\nیادت باشه زیبایی ماشین به جذابیتشه، اما ارزش تو خیلی بیشتر از ماشینته. توی جاده با احتیاط رانندگی کن و همیشه سالم به مقصد برس."
    ),
    MahzSafetyMessage(
        body = "ممنون که شکارچی MAHZ رو انتخاب کردی.\nتو جاده مراقب خودت باش؛\nهیچ افکتی زیباتر از سلامتی تو نیست."
    )
)

@Composable
private fun MahzSafetyMessageDialog(
    message: MahzSafetyMessage,
    onDismiss: () -> Unit
) {
    val tokens = LocalCockpitTokens.current
    var visible by remember(message) { mutableStateOf(false) }

    LaunchedEffect(message) {
        visible = true
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                AnimatedVisibility(
                    visible = visible,
                    enter = fadeIn(tween(220)) + scaleIn(
                        initialScale = 0.90f,
                        animationSpec = tween(280, easing = FastOutSlowInEasing)
                    )
                ) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 380.dp)
                            .testTag("mahz_message_dialog"),
                        shape = RoundedCornerShape(26.dp),
                        color = Color.Transparent,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        border = BorderStroke(
                            width = 1.2.dp,
                            brush = Brush.linearGradient(
                                listOf(
                                    LedCyan.copy(alpha = 0.6f),
                                    LedAmber.copy(alpha = 0.5f)
                                )
                            )
                        ),
                        shadowElevation = 16.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .background(
                                    Brush.verticalGradient(
                                        listOf(tokens.cardGlassTop, tokens.cardGlassBottom)
                                    )
                                )
                        ) {
                            // Subtle top LED accent ribbon
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .background(
                                        Brush.horizontalGradient(listOf(LedCyan, LedAmber))
                                    )
                            )

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 20.dp)
                            ) {
                                IconButton(
                                    onClick = onDismiss,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .testTag("mahz_message_close_icon")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "بستن",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(54.dp)
                                            .clip(CircleShape)
                                            .background(
                                                Brush.linearGradient(
                                                    listOf(
                                                        LedCyan.copy(alpha = 0.20f),
                                                        LedAmber.copy(alpha = 0.20f)
                                                    )
                                                )
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Favorite,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(16.dp))

                                    Text(
                                        text = message.body,
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            lineHeight = 28.sp,
                                            fontWeight = FontWeight.Medium
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    Spacer(modifier = Modifier.height(16.dp))

                                    HorizontalDivider(
                                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                                        modifier = Modifier.fillMaxWidth(0.7f)
                                    )

                                    Spacer(modifier = Modifier.height(12.dp))

                                    Surface(
                                        shape = RoundedCornerShape(99.dp),
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                                    ) {
                                        Text(
                                            text = message.signature,
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = MaterialTheme.colorScheme.primary,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(18.dp))

                                    Button(
                                        onClick = onDismiss,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .minimumInteractiveComponentSize()
                                            .testTag("mahz_message_close_button"),
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary
                                        )
                                    ) {
                                        Text(
                                            text = "باشه",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold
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
}

@Composable
private fun CockpitHeader(
    connectionMode: ConnectionMode,
    demoMode: Boolean,
    latencyMs: Long?,
    onLogoClick: () -> Unit,
    onBadgeClick: () -> Unit
) {
    val badgeColor = when {
        demoMode -> LedAmber
        connectionMode == ConnectionMode.ONLINE -> StatusOnline
        connectionMode == ConnectionMode.CHECKING -> MaterialTheme.colorScheme.onSurfaceVariant
        else -> StatusOffline
    }
    val badgeText = when {
        demoMode -> "حالت آزمایشی"
        connectionMode == ConnectionMode.ONLINE -> if (latencyMs != null) "متصل · ${latencyMs}ms" else "متصل"
        connectionMode == ConnectionMode.CHECKING -> "در حال اتصال…"
        else -> "قطع"
    }
    val shouldPulse = demoMode || connectionMode == ConnectionMode.ONLINE || connectionMode == ConnectionMode.CHECKING

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 18.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onLogoClick)
                .padding(horizontal = 4.dp, vertical = 4.dp)
                .testTag("mahz_logo_button"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Dual-channel LED signature emblem
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .height(30.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.verticalGradient(listOf(LedCyan, LedAmber))
                    )
            )
            Column {
                Text(
                    text = "MAHZ",
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp,
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    text = "برای خاص بودن",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Surface(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(99.dp))
                .clickable(onClick = onBadgeClick)
                .testTag("connection_status_badge"),
            shape = RoundedCornerShape(99.dp),
            color = badgeColor.copy(alpha = 0.12f),
            border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.55f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PulsingDot(
                    color = badgeColor,
                    animate = shouldPulse,
                    size = 7.dp
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = badgeColor
                )
            }
        }
    }
}
