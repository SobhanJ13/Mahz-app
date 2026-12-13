package com.example.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import android.os.SystemClock
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.DemoBeatGenerator
import com.example.audio.MusicPlaybackState
import com.example.audio.MusicSyncEngine
import com.example.data.EffectsRepository
import com.example.data.EspKitClient
import com.example.data.KitDatabase
import com.example.data.PlaylistRepository
import com.example.data.SettingsRepository
import com.example.data.StoredAppSettings
import com.example.model.AppDestination
import com.example.model.AudioTrackItem
import com.example.model.ConnectionMode
import com.example.model.EffectStep
import com.example.model.LightEffect
import com.example.model.MainTab
import com.example.model.MusicPlaylist
import com.example.model.MusicSettings
import com.example.model.PresetEffects
import com.example.model.ThemeMode
import com.example.model.VehicleType
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.random.Random

data class LampVisualState(
    val lamp0On: Boolean = false,
    val lamp1On: Boolean = false
)

data class BuilderState(
    val editingEffectId: Long = 0L,
    val effectName: String = "",
    val steps: List<EffectStep> = listOf(
        EffectStep(ch0 = false, ch1 = true, durationMs = 200),
        EffectStep(ch0 = true, ch1 = false, durationMs = 1000)
    ),
    val isPreviewing: Boolean = false,
    val statusMessage: String? = null
)

data class MainUiState(
    val destination: AppDestination = AppDestination.SPLASH,
    val activeTab: MainTab = MainTab.EFFECTS,
    val connectionMode: ConnectionMode = ConnectionMode.CHECKING,
    val isWifiConnected: Boolean = false,
    val demoMode: Boolean = false,
    val lastLatencyMs: Long? = null,
    val lastCommandLog: String = "در انتظار برقراری ارتباط…",
    val settings: StoredAppSettings = StoredAppSettings(),
    val activeEffectName: String? = null,
    val customEffects: List<LightEffect> = emptyList(),
    val builder: BuilderState = BuilderState(),
    val playlists: List<MusicPlaylist> = emptyList(),
    val activePlaylistId: Long = -1L,
    val playlist: List<AudioTrackItem> = emptyList(),
    val demoTracks: List<AudioTrackItem> = emptyList(),
    val activeTrackIndex: Int = -1,
    val searchQuery: String = "",
    val pendingVehicle: VehicleType = VehicleType.CAR,
    val pendingCh0Name: String = "",
    val pendingCh1Name: String = "",
    val snackbarMessage: String? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val db = KitDatabase.getInstance(appContext)
    private val settingsRepo = SettingsRepository(appContext)
    private val effectsRepo = EffectsRepository(db.customEffectDao())
    private val playlistRepo = PlaylistRepository(db.playlistDao())
    private val espClient = EspKitClient(appContext)

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private val _lampState = MutableStateFlow(LampVisualState())
    val lampState: StateFlow<LampVisualState> = _lampState.asStateFlow()

    private var effectJob: Job? = null
    private var effectCommandJob: Job? = null
    private var pollingJob: Job? = null
    private var musicSendJob: Job? = null
    private var speedSyncJob: Job? = null
    @Volatile private var desiredMusicCh0: Boolean = false
    @Volatile private var desiredMusicCh1: Boolean = false
    @Volatile private var deviceFxLoopActive: Boolean = false
    private var isDevicePairedOnline: Boolean = false
    private var effectSessionId: Long = 0L
    private var lastSentCh0: Boolean? = null
    private var lastSentCh1: Boolean? = null

    val musicEngine: MusicSyncEngine = MusicSyncEngine(
        context = appContext,
        scope = viewModelScope,
        onLampStateChanged = { c0, c1 -> handleMusicLamps(c0, c1) },
        onTrackEnded = { playNextTrack(autoAdvance = true) }
    )

    init {
        observePersistence()
        preloadDemoTracks()
        runSplashAndInitialProbe()
        startAutoPolling()
    }

    private fun observePersistence() {
        viewModelScope.launch {
            settingsRepo.settingsFlow.collect { stored ->
                _uiState.update { state ->
                    state.copy(
                        settings = stored,
                        pendingVehicle = if (state.destination == AppDestination.VEHICLE_PICK) state.pendingVehicle else stored.vehicleType
                    )
                }
                musicEngine.updateSettings(stored.musicSettings)
            }
        }
        viewModelScope.launch {
            effectsRepo.customEffects.collect { list ->
                _uiState.update { it.copy(customEffects = list) }
            }
        }
        viewModelScope.launch {
            playlistRepo.playlists.collect { savedLists ->
                _uiState.update { state ->
                    val merged = buildAllPlaylists(state.demoTracks, savedLists)
                    val validId = if (merged.any { it.id == state.activePlaylistId }) {
                        state.activePlaylistId
                    } else {
                        merged.firstOrNull()?.id ?: -1L
                    }
                    val activeTracks = merged.firstOrNull { it.id == validId }?.tracks ?: emptyList()
                    val safeIndex = if (state.activeTrackIndex in activeTracks.indices) state.activeTrackIndex else -1
                    state.copy(
                        playlists = merged,
                        activePlaylistId = validId,
                        playlist = activeTracks,
                        activeTrackIndex = safeIndex
                    )
                }
            }
        }
    }

    private fun buildAllPlaylists(
        demos: List<AudioTrackItem>,
        saved: List<MusicPlaylist>
    ): List<MusicPlaylist> {
        val demoPlaylist = MusicPlaylist(
            id = -1L,
            name = "بیت‌های آماده تست",
            tracks = demos,
            isDemoPlaylist = true
        )
        return listOf(demoPlaylist) + saved
    }

    private fun preloadDemoTracks() {
        viewModelScope.launch {
            val demos = DemoBeatGenerator.ensureDemoTracks(appContext)
            _uiState.update { state ->
                val savedOnly = state.playlists.filterNot { it.isDemoPlaylist }
                val merged = buildAllPlaylists(demos, savedOnly)
                val activeTracks = merged.firstOrNull { it.id == state.activePlaylistId }?.tracks ?: demos
                state.copy(
                    demoTracks = demos,
                    playlists = merged,
                    playlist = activeTracks
                )
            }
        }
    }

    private fun runSplashAndInitialProbe() {
        viewModelScope.launch {
            val stored = settingsRepo.settingsFlow.first()
            val pingJob = launch { probeDevice(stored.deviceIp, stored.bindWifi) }
            delay(2100L)
            pingJob.join()
            finishSplash()
        }
    }

    fun skipSplash() {
        if (_uiState.value.destination == AppDestination.SPLASH) {
            finishSplash()
        }
    }

    private fun finishSplash() {
        val state = _uiState.value
        if (state.destination != AppDestination.SPLASH) return
        val next = when {
            state.connectionMode != ConnectionMode.ONLINE && !state.demoMode -> AppDestination.CONNECT
            !state.settings.onboardingDone -> AppDestination.VEHICLE_PICK
            else -> AppDestination.MAIN
        }
        _uiState.update { it.copy(destination = next) }
    }

    private fun startAutoPolling() {
        pollingJob = viewModelScope.launch {
            while (isActive) {
                val intervalMs = if (_uiState.value.destination == AppDestination.CONNECT) 2000L else 5000L
                delay(intervalMs)
                val s = _uiState.value
                val recentlySentCommand =
                    SystemClock.elapsedRealtime() - espClient.lastRequestAtMs < 4000L
                val isBusyOutput = s.activeEffectName != null || musicEngine.state.value.isPlaying
                if (!s.demoMode && s.destination != AppDestination.SPLASH && !recentlySentCommand && !isBusyOutput) {
                    val result = espClient.ping(s.settings.deviceIp, s.settings.bindWifi, force = false)
                        ?: continue
                    val justConnected = !isDevicePairedOnline && result.online
                    isDevicePairedOnline = result.online
                    _uiState.update { curr ->
                        val updatedMode = if (curr.demoMode) ConnectionMode.DEMO
                        else if (result.online) ConnectionMode.ONLINE
                        else ConnectionMode.OFFLINE
                        val autoRoute = if (result.online && curr.destination == AppDestination.CONNECT) {
                            if (curr.settings.onboardingDone) AppDestination.MAIN else AppDestination.VEHICLE_PICK
                        } else {
                            curr.destination
                        }
                        curr.copy(
                            connectionMode = updatedMode,
                            isWifiConnected = result.wifiConnected,
                            lastLatencyMs = result.latencyMs,
                            destination = autoRoute
                        )
                    }
                    if (justConnected) {
                        triggerConnectionHandshakeIfNeeded()
                    }
                }
            }
        }
    }

    private suspend fun probeDevice(ip: String, bindWifi: Boolean) {
        _uiState.update {
            it.copy(
                connectionMode = ConnectionMode.CHECKING,
                isWifiConnected = espClient.isWifiConnected()
            )
        }
        val result = espClient.ping(ip, bindWifi, force = true) ?: return
        val justConnected = !isDevicePairedOnline && result.online
        isDevicePairedOnline = result.online
        _uiState.update { curr ->
            curr.copy(
                connectionMode = if (curr.demoMode) ConnectionMode.DEMO
                else if (result.online) ConnectionMode.ONLINE
                else ConnectionMode.OFFLINE,
                isWifiConnected = result.wifiConnected,
                lastLatencyMs = result.latencyMs,
                lastCommandLog = if (result.online) "پاسخ از ${result.endpoint} (${result.latencyMs}ms)"
                else if (!result.wifiConnected) "وای‌فای گوشی متصل نیست"
                else "عدم پاسخ از ${result.endpoint}"
            )
        }
        if (justConnected) {
            triggerConnectionHandshakeIfNeeded()
        }
    }

    /**
     * Plays a crisp, finite welcome flash (alternating sweep + double confirmation pulse)
     * on the physical ESP-07 kit and VehicleStage as soon as real pairing succeeds,
     * then stops cleanly during a trailing dark buffer so lamps return to OFF.
     */
    private fun triggerConnectionHandshakeIfNeeded() {
        val s = _uiState.value
        if (s.demoMode) return
        val busy = s.activeEffectName != null ||
            musicEngine.state.value.isPlaying ||
            deviceFxLoopActive ||
            _lampState.value.lamp0On ||
            _lampState.value.lamp1On
        if (busy) return

        val sessionId = ++effectSessionId
        val handshakeSteps = listOf(
            EffectStep(ch0 = true, ch1 = false, durationMs = 90),
            EffectStep(ch0 = false, ch1 = true, durationMs = 90),
            EffectStep(ch0 = true, ch1 = false, durationMs = 90),
            EffectStep(ch0 = false, ch1 = true, durationMs = 90),
            EffectStep(ch0 = false, ch1 = false, durationMs = 70),
            EffectStep(ch0 = true, ch1 = true, durationMs = 160),
            EffectStep(ch0 = false, ch1 = false, durationMs = 90),
            EffectStep(ch0 = true, ch1 = true, durationMs = 220),
            EffectStep(ch0 = false, ch1 = false, durationMs = 450)
        )
        val visualDurationMs = 900L
        val csv = LightEffect(name = "__handshake__", steps = handshakeSteps).toCsv(speedMultiplier = 1f)

        effectCommandJob?.cancel()
        effectCommandJob = viewModelScope.launch {
            val result = espClient.sendEffectCsvWithTiming(
                ip = s.settings.deviceIp,
                csv = csv,
                bindWifi = s.settings.bindWifi,
                demoMode = false
            )
            if (sessionId != effectSessionId || !result.ok) return@launch

            deviceFxLoopActive = true
            _uiState.update {
                it.copy(
                    activeEffectName = "__handshake__",
                    lastCommandLog = "اتصال برقرار شد · چشمک خوش‌آمد ✓"
                )
            }
            startEffectPreviewLoop(
                steps = handshakeSteps,
                speedMultiplier = 1f,
                originElapsedMs = result.estimatedDeviceStartMs
            )

            val elapsedSinceStart = (SystemClock.elapsedRealtime() - result.estimatedDeviceStartMs).coerceAtLeast(0L)
            val waitUntilDarkBufferMs = (visualDurationMs + 40L - elapsedSinceStart).coerceAtLeast(20L)
            delay(waitUntilDarkBufferMs)
            if (sessionId != effectSessionId) return@launch

            effectJob?.cancel()
            effectJob = null
            deviceFxLoopActive = false
            _lampState.value = LampVisualState(lamp0On = false, lamp1On = false)
            _uiState.update { curr ->
                if (curr.activeEffectName == "__handshake__") {
                    curr.copy(activeEffectName = null)
                } else {
                    curr
                }
            }
            espClient.stop(s.settings.deviceIp, s.settings.bindWifi, demoMode = false)
        }
    }

    fun onAppResumed() {
        val curr = _uiState.value
        if (!curr.demoMode && curr.destination == AppDestination.CONNECT) {
            retryConnection()
        }
    }

    fun retryConnection() {
        viewModelScope.launch {
            val s = _uiState.value.settings
            probeDevice(s.deviceIp, s.bindWifi)
            val curr = _uiState.value
            if (curr.connectionMode == ConnectionMode.ONLINE && curr.destination == AppDestination.CONNECT) {
                _uiState.update {
                    it.copy(
                        destination = if (curr.settings.onboardingDone) AppDestination.MAIN else AppDestination.VEHICLE_PICK
                    )
                }
            }
        }
    }

    fun enableDemoMode() {
        isDevicePairedOnline = false
        _uiState.update { curr ->
            val nextDest = if (curr.destination == AppDestination.CONNECT) {
                if (curr.settings.onboardingDone) AppDestination.MAIN else AppDestination.VEHICLE_PICK
            } else {
                curr.destination
            }
            curr.copy(
                demoMode = true,
                connectionMode = ConnectionMode.DEMO,
                destination = nextDest,
                lastCommandLog = "حالت آزمایشی (شبیه‌سازی بدون سخت‌افزار)"
            )
        }
    }

    fun toggleDemoModeFromMain() {
        val currentDemo = _uiState.value.demoMode
        if (currentDemo) {
            isDevicePairedOnline = false
            _uiState.update {
                it.copy(
                    demoMode = false,
                    connectionMode = ConnectionMode.CHECKING,
                    lastCommandLog = "در حال بررسی اتصال واقعی به کیت…"
                )
            }
            retryConnection()
        } else {
            enableDemoMode()
        }
    }

    fun selectVehicle(vehicle: VehicleType) {
        _uiState.update {
            it.copy(
                pendingVehicle = vehicle,
                pendingCh0Name = it.settings.channel0Name,
                pendingCh1Name = it.settings.channel1Name,
                destination = AppDestination.CHANNEL_NAME
            )
        }
        stopAllOutputs(sendToDevice = true)
    }

    fun backToVehiclePick() {
        stopAllOutputs(sendToDevice = true)
        _uiState.update { it.copy(destination = AppDestination.VEHICLE_PICK) }
    }

    fun updatePendingChannelName(channel: Int, value: String) {
        _uiState.update {
            if (channel == 0) it.copy(pendingCh0Name = value)
            else it.copy(pendingCh1Name = value)
        }
    }

    fun testChannelExclusive(channel: Int) {
        val currLamps = _lampState.value
        val wasCh0On = currLamps.lamp0On
        val wasCh1On = currLamps.lamp1On
        val targetOn = if (channel == 0) !wasCh0On else !wasCh1On
        val new0 = if (channel == 0) targetOn else false
        val new1 = if (channel == 1) targetOn else false
        _lampState.value = LampVisualState(lamp0On = new0, lamp1On = new1)

        val s = _uiState.value
        effectSessionId++
        effectJob?.cancel()
        effectJob = null
        speedSyncJob?.cancel()
        effectCommandJob?.cancel()
        effectCommandJob = viewModelScope.launch {
            if (targetOn) {
                if (channel == 0 && wasCh1On) {
                    espClient.setChannel(s.settings.deviceIp, 1, false, s.settings.bindWifi, s.demoMode)
                } else if (channel == 1 && wasCh0On) {
                    espClient.setChannel(s.settings.deviceIp, 0, false, s.settings.bindWifi, s.demoMode)
                }
                val ok = espClient.setChannel(s.settings.deviceIp, channel, true, s.settings.bindWifi, s.demoMode)
                _uiState.update {
                    it.copy(
                        lastCommandLog = "تست کانال ${channel + 1}: روشن" + if (ok) " ✓" else " (خطا در ارسال به کیت)"
                    )
                }
            } else {
                val ok = espClient.setChannel(s.settings.deviceIp, channel, false, s.settings.bindWifi, s.demoMode)
                _uiState.update {
                    it.copy(
                        lastCommandLog = "تست کانال ${channel + 1}: خاموش" + if (ok) " ✓" else " (خطا در ارسال به کیت)"
                    )
                }
            }
        }
    }

    fun saveOnboardingAndEnterMain() {
        val s = _uiState.value
        val c0 = s.pendingCh0Name.trim().ifBlank { "چراغ چپ" }
        val c1 = s.pendingCh1Name.trim().ifBlank { "چراغ راست" }
        viewModelScope.launch {
            settingsRepo.saveOnboarding(s.pendingVehicle, c0, c1)
            stopAllOutputs(sendToDevice = true)
            _uiState.update { it.copy(destination = AppDestination.MAIN) }
        }
    }

    fun resetSetup() {
        stopAllOutputs(sendToDevice = true)
        musicEngine.stop()
        viewModelScope.launch {
            settingsRepo.resetOnboarding()
            _uiState.update {
                it.copy(
                    destination = AppDestination.VEHICLE_PICK,
                    activeTab = MainTab.EFFECTS
                )
            }
        }
    }

    fun selectTab(tab: MainTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    // --- Effects & Manual Control ---

    fun toggleOrRunEffect(effect: LightEffect) {
        if (_uiState.value.activeEffectName == effect.name && !_uiState.value.builder.isPreviewing) {
            stopAllOutputs(sendToDevice = true)
            return
        }
        runEffect(effect, isPreview = false)
    }

    private fun runEffect(effect: LightEffect, isPreview: Boolean) {
        musicEngine.pause()
        musicSendJob?.cancel()
        speedSyncJob?.cancel()
        lastSentCh0 = null
        lastSentCh1 = null
        effectJob?.cancel()
        effectJob = null
        effectCommandJob?.cancel()
        val sessionId = ++effectSessionId

        val steps = effect.steps.ifEmpty { listOf(EffectStep(true, true, 500)) }
        val appliedSpeed = _uiState.value.settings.speedMultiplier.coerceIn(0.25f, 3.0f)

        _uiState.update {
            it.copy(
                activeEffectName = if (isPreview) "__preview__" else effect.name,
                builder = it.builder.copy(isPreviewing = isPreview)
            )
        }

        val s = _uiState.value.settings
        val demo = _uiState.value.demoMode
        if (demo) {
            deviceFxLoopActive = true
            startEffectPreviewLoop(
                steps = steps,
                speedMultiplier = appliedSpeed,
                originElapsedMs = SystemClock.elapsedRealtime()
            )
            _uiState.update {
                it.copy(lastCommandLog = "اجرای افکت «${effect.name}» (${steps.size} مرحله) ✓")
            }
            return
        }

        // Wait for ESP-07 ACK and anchor the visual loop to the estimated device start instant
        // so alternating effects stay strictly in phase with the physical lamps instead of inverting.
        val csv = effect.copy(steps = steps).toCsv(appliedSpeed)
        effectCommandJob = viewModelScope.launch {
            var result = espClient.sendEffectCsvWithTiming(s.deviceIp, csv, s.bindWifi, false)
            if (!result.ok && sessionId == effectSessionId) {
                delay(60L)
                if (sessionId == effectSessionId) {
                    result = espClient.sendEffectCsvWithTiming(s.deviceIp, csv, s.bindWifi, false)
                }
            }
            if (sessionId != effectSessionId) return@launch

            if (result.ok) {
                deviceFxLoopActive = true
                startEffectPreviewLoop(
                    steps = steps,
                    speedMultiplier = appliedSpeed,
                    originElapsedMs = result.estimatedDeviceStartMs
                )
                _uiState.update {
                    it.copy(lastCommandLog = "ارسال افکت «${effect.name}» (${steps.size} مرحله) ✓")
                }
            } else {
                deviceFxLoopActive = false
                _lampState.value = LampVisualState(lamp0On = false, lamp1On = false)
                _uiState.update {
                    it.copy(
                        activeEffectName = null,
                        builder = it.builder.copy(isPreviewing = false),
                        lastCommandLog = "ارسال افکت «${effect.name}» (${steps.size} مرحله) ✗",
                        snackbarMessage = "خطا در ارسال افکت به کیت"
                    )
                }
            }
        }
    }

    private fun startEffectPreviewLoop(
        steps: List<EffectStep>,
        speedMultiplier: Float,
        originElapsedMs: Long
    ) {
        effectJob?.cancel()
        val stepDurations = steps.map { it.scaledDurationMs(speedMultiplier).toLong() }
        val cycleMs = stepDurations.sum().coerceAtLeast(20L)

        if (steps.size == 1) {
            val only = steps[0]
            _lampState.value = LampVisualState(lamp0On = only.ch0, lamp1On = only.ch1)
            effectJob = null
            return
        }

        effectJob = viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) {
            while (isActive) {
                val now = SystemClock.elapsedRealtime()
                val elapsed = (now - originElapsedMs).coerceAtLeast(0L)
                val posInCycle = elapsed % cycleMs
                var stepEnd = 0L
                var stepIndex = 0
                for (i in stepDurations.indices) {
                    stepEnd += stepDurations[i]
                    if (posInCycle < stepEnd) {
                        stepIndex = i
                        break
                    }
                }
                val step = steps[stepIndex]
                val nextVisual = LampVisualState(lamp0On = step.ch0, lamp1On = step.ch1)
                if (_lampState.value != nextVisual) {
                    _lampState.value = nextVisual
                }
                val remaining = (stepEnd - posInCycle).coerceAtLeast(1L)
                delay(remaining)
            }
        }
    }

    fun stopAllOutputs(sendToDevice: Boolean = true) {
        effectSessionId++
        effectJob?.cancel()
        effectJob = null
        speedSyncJob?.cancel()
        effectCommandJob?.cancel()
        musicEngine.pause()
        musicSendJob?.cancel()
        lastSentCh0 = null
        lastSentCh1 = null
        deviceFxLoopActive = false
        _lampState.value = LampVisualState(lamp0On = false, lamp1On = false)
        _uiState.update {
            it.copy(
                activeEffectName = null,
                builder = it.builder.copy(isPreviewing = false)
            )
        }
        if (sendToDevice) {
            val s = _uiState.value
            effectCommandJob = viewModelScope.launch(Dispatchers.IO) {
                espClient.stop(s.settings.deviceIp, s.settings.bindWifi, s.demoMode)
                _uiState.update { it.copy(lastCommandLog = "توقف کامل خروجی (/stop)") }
            }
        }
    }

    fun toggleManualChannel(channel: Int) {
        val wasFxActive = deviceFxLoopActive || _uiState.value.activeEffectName != null
        effectSessionId++
        effectJob?.cancel()
        effectJob = null
        speedSyncJob?.cancel()
        effectCommandJob?.cancel()
        musicEngine.pause()
        musicSendJob?.cancel()
        lastSentCh0 = null
        lastSentCh1 = null

        val curr = _lampState.value
        val new0 = if (channel == 0) !curr.lamp0On else curr.lamp0On
        val new1 = if (channel == 1) !curr.lamp1On else curr.lamp1On
        _lampState.value = LampVisualState(lamp0On = new0, lamp1On = new1)
        _uiState.update {
            it.copy(
                activeEffectName = null,
                builder = it.builder.copy(isPreviewing = false)
            )
        }

        val s = _uiState.value
        if (wasFxActive) {
            effectCommandJob = viewModelScope.launch(Dispatchers.IO) {
                val ok = when {
                    !new0 && !new1 -> {
                        deviceFxLoopActive = false
                        espClient.stop(s.settings.deviceIp, s.settings.bindWifi, s.demoMode)
                    }
                    new0 && new1 -> {
                        deviceFxLoopActive = true
                        espClient.setBothChannels(
                            ip = s.settings.deviceIp,
                            on = true,
                            bindWifi = s.settings.bindWifi,
                            demoMode = s.demoMode,
                            stopActiveEffectFirst = true
                        )
                    }
                    else -> {
                        val c0 = if (new0) 1 else 0
                        val c1 = if (new1) 1 else 0
                        val fxOk = espClient.sendEffectCsv(
                            s.settings.deviceIp,
                            "1000\n$c0,$c1",
                            s.settings.bindWifi,
                            s.demoMode
                        )
                        if (fxOk) {
                            deviceFxLoopActive = true
                            true
                        } else {
                            deviceFxLoopActive = false
                            espClient.stop(s.settings.deviceIp, s.settings.bindWifi, s.demoMode)
                            delay(90)
                            val activeChannel = if (new0) 0 else 1
                            espClient.setChannel(s.settings.deviceIp, activeChannel, true, s.settings.bindWifi, s.demoMode)
                        }
                    }
                }
                val targetOn = if (channel == 0) new0 else new1
                _uiState.update {
                    it.copy(lastCommandLog = "کانال ${channel + 1}: ${if (targetOn) "روشن" else "خاموش"}" + if (ok) " ✓" else " ✗")
                }
            }
        } else {
            sendChannelToDevice(channel, if (channel == 0) new0 else new1)
        }
    }

    fun toggleBothManual() {
        val wasEffectActive = deviceFxLoopActive || _uiState.value.activeEffectName != null
        effectSessionId++
        effectJob?.cancel()
        effectJob = null
        speedSyncJob?.cancel()
        effectCommandJob?.cancel()
        musicEngine.pause()
        musicSendJob?.cancel()
        lastSentCh0 = null
        lastSentCh1 = null

        val curr = _lampState.value
        val bothOn = !(curr.lamp0On && curr.lamp1On)
        deviceFxLoopActive = bothOn
        _lampState.value = LampVisualState(lamp0On = bothOn, lamp1On = bothOn)
        _uiState.update {
            it.copy(
                activeEffectName = null,
                builder = it.builder.copy(isPreviewing = false)
            )
        }
        val s = _uiState.value
        effectCommandJob = viewModelScope.launch(Dispatchers.IO) {
            val ok = espClient.setBothChannels(
                ip = s.settings.deviceIp,
                on = bothOn,
                bindWifi = s.settings.bindWifi,
                demoMode = s.demoMode,
                stopActiveEffectFirst = wasEffectActive
            )
            _uiState.update {
                it.copy(lastCommandLog = "هر دو کانال: ${if (bothOn) "روشن" else "خاموش"}" + if (ok) " ✓" else " ✗")
            }
        }
    }

    private fun sendChannelToDevice(channel: Int, on: Boolean) {
        val s = _uiState.value
        effectCommandJob = viewModelScope.launch(Dispatchers.IO) {
            val ok = espClient.setChannel(s.settings.deviceIp, channel, on, s.settings.bindWifi, s.demoMode)
            _uiState.update {
                it.copy(lastCommandLog = "کانال ${channel + 1}: ${if (on) "روشن" else "خاموش"}" + if (ok) " ✓" else " ✗")
            }
        }
    }

    fun setSpeedMultiplier(speed: Float) {
        val clamped = speed.coerceIn(0.25f, 3.0f)
        _uiState.update { it.copy(settings = it.settings.copy(speedMultiplier = clamped)) }
        speedSyncJob?.cancel()
        speedSyncJob = viewModelScope.launch {
            delay(140L)
            settingsRepo.setSpeedMultiplier(clamped)
            val activeName = _uiState.value.activeEffectName ?: return@launch
            if (activeName == "__handshake__") return@launch
            val activeEffect = if (activeName == "__preview__") {
                LightEffect(name = "__preview__", steps = _uiState.value.builder.steps)
            } else {
                val all = PresetEffects.builtIn + _uiState.value.customEffects
                all.firstOrNull { it.name == activeName }
            } ?: return@launch

            val steps = activeEffect.steps.ifEmpty { listOf(EffectStep(true, true, 500)) }
            val sessionId = effectSessionId
            val s = _uiState.value
            if (s.demoMode) {
                startEffectPreviewLoop(steps, clamped, SystemClock.elapsedRealtime())
            } else {
                val result = espClient.sendEffectCsvWithTiming(
                    s.settings.deviceIp,
                    activeEffect.copy(steps = steps).toCsv(clamped),
                    s.settings.bindWifi,
                    false
                )
                if (sessionId == effectSessionId && result.ok) {
                    startEffectPreviewLoop(steps, clamped, result.estimatedDeviceStartMs)
                }
            }
        }
    }

    // --- Custom Effect Builder ---

    fun setBuilderName(name: String) {
        _uiState.update { it.copy(builder = it.builder.copy(effectName = name, statusMessage = null)) }
    }

    fun toggleBuilderStepChannel(index: Int, channel: Int) {
        _uiState.update { state ->
            val steps = state.builder.steps.toMutableList()
            if (index in steps.indices) {
                val old = steps[index]
                steps[index] = if (channel == 0) old.copy(ch0 = !old.ch0) else old.copy(ch1 = !old.ch1)
            }
            state.copy(builder = state.builder.copy(steps = steps, statusMessage = null))
        }
    }

    fun updateBuilderStepDuration(index: Int, durationMs: Int) {
        _uiState.update { state ->
            val steps = state.builder.steps.toMutableList()
            if (index in steps.indices) {
                steps[index] = steps[index].copy(durationMs = durationMs.coerceIn(20, 10000))
            }
            state.copy(builder = state.builder.copy(steps = steps))
        }
    }

    fun addBuilderStep() {
        _uiState.update { state ->
            val last = state.builder.steps.lastOrNull() ?: EffectStep(true, false, 300)
            val newStep = EffectStep(ch0 = !last.ch0, ch1 = !last.ch1, durationMs = 400)
            state.copy(builder = state.builder.copy(steps = state.builder.steps + newStep))
        }
    }

    fun duplicateBuilderStep(index: Int) {
        _uiState.update { state ->
            val steps = state.builder.steps.toMutableList()
            if (index in steps.indices && steps.size < 40) {
                steps.add(index + 1, steps[index].copy())
            }
            state.copy(builder = state.builder.copy(steps = steps))
        }
    }

    fun removeBuilderStep(index: Int) {
        _uiState.update { state ->
            if (state.builder.steps.size <= 1) return@update state
            val steps = state.builder.steps.toMutableList()
            if (index in steps.indices) steps.removeAt(index)
            state.copy(builder = state.builder.copy(steps = steps))
        }
    }

    fun loadEffectIntoBuilder(effect: LightEffect) {
        _uiState.update {
            it.copy(
                activeTab = MainTab.BUILDER,
                builder = BuilderState(
                    editingEffectId = if (effect.isPreset) 0L else effect.id,
                    effectName = if (effect.isPreset) "${effect.name} (کپی)" else effect.name,
                    steps = effect.steps.toList(),
                    isPreviewing = false,
                    statusMessage = "افکت در ویرایشگر بارگذاری شد"
                )
            )
        }
    }

    fun toggleBuilderPreview() {
        if (_uiState.value.builder.isPreviewing) {
            stopAllOutputs(sendToDevice = true)
        } else {
            val steps = _uiState.value.builder.steps
            runEffect(
                LightEffect(name = "__preview__", steps = steps),
                isPreview = true
            )
        }
    }

    fun saveBuilderEffect() {
        val state = _uiState.value
        val name = state.builder.effectName.trim()
        if (name.isEmpty()) {
            _uiState.update {
                it.copy(builder = it.builder.copy(statusMessage = "لطفاً یک نام برای افکت وارد کنید."))
            }
            return
        }
        val duplicatePreset = PresetEffects.builtIn.any { it.name == name }
        val duplicateCustom = state.customEffects.any { it.name == name && it.id != state.builder.editingEffectId }
        if (duplicatePreset || duplicateCustom) {
            _uiState.update {
                it.copy(builder = it.builder.copy(statusMessage = "این نام قبلاً استفاده شده است."))
            }
            return
        }

        viewModelScope.launch {
            effectsRepo.saveEffect(
                LightEffect(
                    id = state.builder.editingEffectId,
                    name = name,
                    steps = state.builder.steps
                )
            )
            _uiState.update {
                it.copy(
                    builder = BuilderState(statusMessage = "افکت «$name» ذخیره شد و در لیست آماده‌هاست."),
                    snackbarMessage = "افکت «$name» ذخیره شد"
                )
            }
        }
    }

    fun importCsvIntoBuilder(csvText: String): Boolean {
        val parsed = PresetEffects.parseCsv(csvText)
        if (parsed.isEmpty()) {
            _uiState.update {
                it.copy(builder = it.builder.copy(statusMessage = "فرمت CSV معتبر نیست."))
            }
            return false
        }
        _uiState.update {
            it.copy(
                builder = it.builder.copy(
                    steps = parsed,
                    statusMessage = "${parsed.size} مرحله از CSV وارد شد."
                )
            )
        }
        return true
    }

    fun deleteCustomEffect(effect: LightEffect) {
        if (_uiState.value.activeEffectName == effect.name) {
            stopAllOutputs(sendToDevice = true)
        }
        viewModelScope.launch {
            effectsRepo.deleteEffect(effect.id)
            _uiState.update { it.copy(snackbarMessage = "افکت «${effect.name}» حذف شد") }
        }
    }

    // --- Music Sync ---

    private fun handleMusicLamps(c0: Boolean, c1: Boolean) {
        _lampState.value = LampVisualState(lamp0On = c0, lamp1On = c1)
        desiredMusicCh0 = c0
        desiredMusicCh1 = c1
        if (musicSendJob?.isActive == true) return
        musicSendJob = viewModelScope.launch(Dispatchers.IO) {
            while (isActive) {
                val target0 = desiredMusicCh0
                val target1 = desiredMusicCh1
                val need0 = target0 != lastSentCh0
                val need1 = target1 != lastSentCh1
                if (!need0 && !need1) break
                val s = _uiState.value
                if (need0) {
                    lastSentCh0 = target0
                    espClient.setChannel(s.settings.deviceIp, 0, target0, s.settings.bindWifi, s.demoMode)
                }
                if (need1) {
                    lastSentCh1 = target1
                    espClient.setChannel(s.settings.deviceIp, 1, target1, s.settings.bindWifi, s.demoMode)
                }
            }
        }
    }

    fun createPlaylist(name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            val newId = playlistRepo.createPlaylist(clean)
            musicEngine.stop()
            _uiState.update {
                it.copy(
                    activePlaylistId = newId,
                    activeTrackIndex = -1,
                    searchQuery = "",
                    snackbarMessage = "پلی‌لیست «$clean» ساخته شد"
                )
            }
        }
    }

    fun selectPlaylist(playlistId: Long) {
        val target = _uiState.value.playlists.firstOrNull { it.id == playlistId } ?: return
        if (_uiState.value.activePlaylistId == playlistId) return
        musicEngine.stop()
        _uiState.update {
            it.copy(
                activePlaylistId = playlistId,
                playlist = target.tracks,
                activeTrackIndex = -1,
                searchQuery = ""
            )
        }
    }

    fun renamePlaylist(playlistId: Long, newName: String) {
        val clean = newName.trim()
        if (clean.isEmpty() || playlistId <= 0L) return
        viewModelScope.launch {
            playlistRepo.renamePlaylist(playlistId, clean)
            _uiState.update { it.copy(snackbarMessage = "نام پلی‌لیست به «$clean» تغییر یافت") }
        }
    }

    fun deletePlaylist(playlistId: Long) {
        if (playlistId <= 0L) return
        if (_uiState.value.activePlaylistId == playlistId) {
            musicEngine.stop()
        }
        viewModelScope.launch {
            playlistRepo.deletePlaylist(playlistId)
            _uiState.update {
                it.copy(
                    activePlaylistId = -1L,
                    activeTrackIndex = -1,
                    snackbarMessage = "پلی‌لیست حذف شد"
                )
            }
        }
    }

    private suspend fun ensureTargetUserPlaylistId(suggestedName: String = "پلی‌لیست من"): Long {
        val curr = _uiState.value
        if (curr.activePlaylistId > 0L) return curr.activePlaylistId
        val existingUser = curr.playlists.firstOrNull { !it.isDemoPlaylist && it.id > 0L }
        if (existingUser != null) {
            withContext(Dispatchers.Main) {
                _uiState.update { it.copy(activePlaylistId = existingUser.id) }
            }
            return existingUser.id
        }
        val newId = playlistRepo.createPlaylist(suggestedName)
        withContext(Dispatchers.Main) {
            _uiState.update { it.copy(activePlaylistId = newId, activeTrackIndex = -1) }
        }
        return newId
    }

    fun loadPickedAudioFiles(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            val targetId = ensureTargetUserPlaylistId("پلی‌لیست من")
            val pairs = uris.mapIndexed { idx, uri ->
                val name = queryFileName(appContext, uri) ?: "آهنگ ${idx + 1}"
                uri.toString() to name.substringBeforeLast('.')
            }.sortedBy { it.second }
            playlistRepo.addTracks(targetId, pairs)
            withContext(Dispatchers.Main) {
                _uiState.update {
                    it.copy(
                        activePlaylistId = targetId,
                        searchQuery = "",
                        snackbarMessage = "${pairs.size} آهنگ به پلی‌لیست اضافه شد"
                    )
                }
            }
        }
    }

    fun loadPickedFolder(treeUri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val audioExts = setOf("mp3", "m4a", "aac", "wav", "ogg", "oga", "opus", "flac", "weba")
            val found = mutableListOf<Pair<String, String>>()
            var folderTitle = "آهنگ‌های پوشه"
            runCatching {
                val docId = DocumentsContract.getTreeDocumentId(treeUri)
                folderTitle = docId.substringAfterLast('/').substringAfterLast(':').ifBlank { "آهنگ‌های پوشه" }
                val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, docId)
                val projection = arrayOf(
                    DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                    DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                    DocumentsContract.Document.COLUMN_MIME_TYPE
                )
                appContext.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                    while (cursor.moveToNext()) {
                        val childId = cursor.getString(0) ?: continue
                        val name = cursor.getString(1) ?: continue
                        val mime = cursor.getString(2) ?: ""
                        if (mime == DocumentsContract.Document.MIME_TYPE_DIR) continue
                        val ext = name.substringAfterLast('.', "").lowercase()
                        if (mime.startsWith("audio/") || ext in audioExts) {
                            val fileUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, childId)
                            found.add(fileUri.toString() to name.substringBeforeLast('.'))
                        }
                    }
                }
            }
            val sorted = found.sortedBy { it.second }
            if (sorted.isEmpty()) {
                withContext(Dispatchers.Main) {
                    _uiState.update { it.copy(snackbarMessage = "آهنگی در این پوشه پیدا نشد") }
                }
            } else {
                val targetId = ensureTargetUserPlaylistId(folderTitle)
                playlistRepo.addTracks(targetId, sorted)
                withContext(Dispatchers.Main) {
                    _uiState.update {
                        it.copy(
                            activePlaylistId = targetId,
                            searchQuery = "",
                            snackbarMessage = "${sorted.size} آهنگ از پوشه اضافه شد"
                        )
                    }
                }
            }
        }
    }

    fun removeTrackFromPlaylist(index: Int) {
        val state = _uiState.value
        val track = state.playlist.getOrNull(index) ?: return
        if (state.activePlaylistId <= 0L) {
            // Demo playlist: remove from in-memory demo list cleanly
            val updatedDemos = state.demoTracks.filterNot { it.id == track.id }
            if (state.activeTrackIndex == index) {
                musicEngine.stop()
            }
            val newActiveIdx = when {
                state.activeTrackIndex == index -> -1
                state.activeTrackIndex > index -> state.activeTrackIndex - 1
                else -> state.activeTrackIndex
            }
            val merged = buildAllPlaylists(updatedDemos, state.playlists.filterNot { it.isDemoPlaylist })
            _uiState.update {
                it.copy(
                    demoTracks = updatedDemos,
                    playlists = merged,
                    playlist = updatedDemos,
                    activeTrackIndex = newActiveIdx,
                    snackbarMessage = "آهنگ «${track.title}» حذف شد"
                )
            }
            return
        }

        val rowId = track.id.toLongOrNull() ?: return
        if (state.activeTrackIndex == index) {
            musicEngine.stop()
        }
        val newActiveIdx = when {
            state.activeTrackIndex == index -> -1
            state.activeTrackIndex > index -> state.activeTrackIndex - 1
            else -> state.activeTrackIndex
        }
        _uiState.update { it.copy(activeTrackIndex = newActiveIdx) }
        viewModelScope.launch {
            playlistRepo.removeTrack(rowId)
            _uiState.update { it.copy(snackbarMessage = "آهنگ «${track.title}» از پلی‌لیست حذف شد") }
        }
    }

    fun moveTrackInPlaylist(index: Int, delta: Int) {
        val state = _uiState.value
        if (state.activePlaylistId <= 0L) return
        val list = state.playlist
        val targetIndex = index + delta
        if (index !in list.indices || targetIndex !in list.indices) return
        val first = list[index]
        val second = list[targetIndex]

        val newActive = when (state.activeTrackIndex) {
            index -> targetIndex
            targetIndex -> index
            else -> state.activeTrackIndex
        }
        _uiState.update { it.copy(activeTrackIndex = newActive) }
        viewModelScope.launch {
            playlistRepo.swapTrackOrder(first, targetIndex, second, index)
        }
    }

    fun clearActivePlaylist() {
        val state = _uiState.value
        if (state.activePlaylistId <= 0L) return
        musicEngine.stop()
        _uiState.update { it.copy(activeTrackIndex = -1) }
        viewModelScope.launch {
            playlistRepo.clearPlaylist(state.activePlaylistId)
            _uiState.update { it.copy(snackbarMessage = "آهنگ‌های پلی‌لیست پاک شدند") }
        }
    }

    fun restoreDemoPlaylist() {
        viewModelScope.launch {
            val demos = DemoBeatGenerator.ensureDemoTracks(appContext)
            musicEngine.stop()
            _uiState.update { state ->
                val merged = buildAllPlaylists(demos, state.playlists.filterNot { it.isDemoPlaylist })
                state.copy(
                    demoTracks = demos,
                    playlists = merged,
                    activePlaylistId = -1L,
                    playlist = demos,
                    activeTrackIndex = -1,
                    searchQuery = "",
                    snackbarMessage = "بیت‌های آزمایشی ریتم بازگردانی شد"
                )
            }
        }
    }

    fun playTrackAt(index: Int) {
        val list = _uiState.value.playlist
        if (index !in list.indices) return
        effectSessionId++
        effectJob?.cancel()
        effectJob = null
        speedSyncJob?.cancel()
        if (deviceFxLoopActive) {
            deviceFxLoopActive = false
            val s = _uiState.value
            effectCommandJob?.cancel()
            effectCommandJob = viewModelScope.launch(Dispatchers.IO) {
                espClient.stop(s.settings.deviceIp, s.settings.bindWifi, s.demoMode)
            }
        }
        lastSentCh0 = null
        lastSentCh1 = null
        _uiState.update {
            it.copy(
                activeTrackIndex = index,
                activeEffectName = null,
                builder = it.builder.copy(isPreviewing = false)
            )
        }
        musicEngine.playTrack(list[index])
    }

    fun toggleMusicPlayPause() {
        val s = _uiState.value
        if (s.activeTrackIndex !in s.playlist.indices) {
            if (s.playlist.isNotEmpty()) playTrackAt(0)
            return
        }
        if (!musicEngine.state.value.isPlaying) {
            effectSessionId++
            effectJob?.cancel()
            effectJob = null
            speedSyncJob?.cancel()
            if (deviceFxLoopActive) {
                deviceFxLoopActive = false
                effectCommandJob?.cancel()
                effectCommandJob = viewModelScope.launch(Dispatchers.IO) {
                    espClient.stop(s.settings.deviceIp, s.settings.bindWifi, s.demoMode)
                }
            }
            _uiState.update { it.copy(activeEffectName = null) }
        }
        musicEngine.togglePlayPause()
    }

    fun playNextTrack(autoAdvance: Boolean = false) {
        val s = _uiState.value
        val list = s.playlist
        if (list.isEmpty()) return
        val ms = s.settings.musicSettings
        val nextIndex = if (ms.shuffle && list.size > 1) {
            var r: Int
            do { r = Random.nextInt(list.size) } while (r == s.activeTrackIndex)
            r
        } else {
            val candidate = s.activeTrackIndex + 1
            if (candidate >= list.size) {
                if (ms.repeatAll) 0 else {
                    if (autoAdvance) stopAllOutputs(sendToDevice = true)
                    return
                }
            } else candidate
        }
        playTrackAt(nextIndex)
    }

    fun playPrevTrack() {
        val s = _uiState.value
        val list = s.playlist
        if (list.isEmpty()) return
        if (s.activeTrackIndex < 0) {
            playTrackAt(0)
            return
        }
        if (musicEngine.getCurrentPosition() > 3000L) {
            musicEngine.seekTo(0L)
            return
        }
        val prevIndex = if (s.activeTrackIndex > 0) s.activeTrackIndex - 1 else list.lastIndex
        playTrackAt(prevIndex)
    }

    fun playAllFromStart() {
        updateMusicSettings { it.copy(shuffle = false) }
        if (_uiState.value.playlist.isNotEmpty()) playTrackAt(0)
    }

    fun playShuffleStart() {
        updateMusicSettings { it.copy(shuffle = true) }
        playNextTrack(autoAdvance = false)
    }

    fun seekMusicTo(posMs: Long) {
        musicEngine.seekTo(posMs)
    }

    fun setSearchQuery(q: String) {
        _uiState.update { it.copy(searchQuery = q) }
    }

    fun updateMusicSettings(transform: (MusicSettings) -> MusicSettings) {
        val updated = transform(_uiState.value.settings.musicSettings)
        musicEngine.updateSettings(updated)
        viewModelScope.launch {
            settingsRepo.saveMusicSettings(updated)
        }
    }

    fun onAudioPermissionResult(granted: Boolean) {
        if (granted) {
            musicEngine.refreshVisualizerPermissionIfPlaying()
            _uiState.update { it.copy(snackbarMessage = "تحلیل زنده طیف صوتی فعال شد") }
        } else {
            _uiState.update { it.copy(snackbarMessage = "تحلیل ریتم با موتور جایگزین ادامه دارد") }
        }
    }

    // --- Settings Actions ---

    fun saveDeviceIp(ip: String) {
        isDevicePairedOnline = false
        viewModelScope.launch {
            settingsRepo.setDeviceIp(ip)
            probeDevice(ip.trim().ifBlank { "192.168.4.1" }, _uiState.value.settings.bindWifi)
        }
    }

    fun setBindWifi(bind: Boolean) {
        viewModelScope.launch {
            settingsRepo.setBindWifi(bind)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            settingsRepo.setThemeMode(mode)
        }
    }

    fun updateVehicleAndChannels(vehicle: VehicleType, ch0: String, ch1: String) {
        viewModelScope.launch {
            settingsRepo.saveOnboarding(vehicle, ch0, ch1)
            _uiState.update { it.copy(snackbarMessage = "مشخصات وسیله و کانال‌ها ذخیره شد") }
        }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    override fun onCleared() {
        super.onCleared()
        effectJob?.cancel()
        pollingJob?.cancel()
        musicEngine.stop()
    }

    private fun queryFileName(context: Context, uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
        }.getOrNull() ?: uri.lastPathSegment
    }
}
