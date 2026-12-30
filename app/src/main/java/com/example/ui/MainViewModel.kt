package com.example.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import android.os.SystemClock
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import java.io.File
import com.example.audio.DemoBeatGenerator
import com.example.audio.MusicPlaybackState
import com.example.audio.MusicSyncEngine
import com.example.audio.TrackAnalysisCache
import com.example.audio.TrackAnalysisQueue
import com.example.audio.TrackAnalysisStatus
import com.example.data.EffectsRepository
import com.example.data.EspKitClient
import com.example.data.KitDatabase
import com.example.data.MusicLightQueue
import com.example.data.MusicLightTransport
import com.example.data.PlaylistRepository
import com.example.data.SettingsRepository
import com.example.data.StoredAppSettings
import com.example.model.AppDestination
import com.example.model.AudioTrackItem
import com.example.model.BikeModel
import com.example.model.CarBodyColor
import com.example.model.CarModel
import com.example.model.ConnectionMode
import com.example.model.EffectSequenceItem
import com.example.model.EffectStep
import com.example.model.EffectsLayoutStyle
import com.example.model.LightEffect
import com.example.model.MainTab
import com.example.model.MusicPlaylist
import com.example.model.MusicSettings
import com.example.model.PresetEffects
import com.example.model.ShowroomCamera
import com.example.model.ShowroomEnv
import com.example.model.ShowroomLightState
import com.example.model.SignalLamp
import com.example.model.SignalPosition
import com.example.model.SignalZone
import com.example.model.ThemeMode
import com.example.model.TurnSignalColor
import com.example.model.VehicleType
import com.example.service.KitBackgroundService
import com.example.service.PlaybackTransportActions
import com.example.ui.components.ShowroomAssetCache
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.random.Random

data class LampVisualState(
    val lamp0On: Boolean = false,
    val lamp1On: Boolean = false
)

data class ActiveEffectPattern(
    val id: Long,
    val steps: List<EffectStep>,
    val speedMultiplier: Float,
    val originElapsedMs: Long
)

enum class BuilderSubTab(val labelFa: String) {
    STRUCTURE("ساختار افکت"),
    COMBO("ساخت افکت ترکیبی")
}

data class BuilderState(
    val subTab: BuilderSubTab = BuilderSubTab.STRUCTURE,
    val editingEffectId: Long = 0L,
    val effectName: String = "",
    val steps: List<EffectStep> = listOf(
        EffectStep(ch0 = false, ch1 = true, durationMs = 200),
        EffectStep(ch0 = true, ch1 = false, durationMs = 1000)
    ),
    val isPreviewing: Boolean = false,
    val statusMessage: String? = null
)

sealed class MusicConflictAction {
    data class RunEffect(val effect: LightEffect) : MusicConflictAction()
    data object ToggleComposer : MusicConflictAction()
    data object ToggleBuilderPreview : MusicConflictAction()
    data class ToggleManualChannel(val channel: Int) : MusicConflictAction()
    data object ToggleBothManual : MusicConflictAction()
    data class PlayTrack(val index: Int) : MusicConflictAction()
    data object ResumeMusic : MusicConflictAction()
    data object PlayAllFromStart : MusicConflictAction()
    data object PlayShuffleStart : MusicConflictAction()
}

data class PendingMusicConflict(
    val actionLabel: String,
    val trackTitle: String,
    val action: MusicConflictAction,
    val isEffectRunning: Boolean = false
)

sealed class WifiSaveState {
    data object Idle : WifiSaveState()
    data object Saving : WifiSaveState()
    data class Success(val message: String) : WifiSaveState()
    data class Error(val message: String) : WifiSaveState()
}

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
    val pendingCarModel: CarModel = CarModel.PEUGEOT_405,
    val pendingBikeModel: BikeModel = BikeModel.HONDA_CG125,
    val pendingCh0Name: String = "",
    val pendingCh1Name: String = "",
    val pendingSwapChannels: Boolean = false,
    val composerItems: List<EffectSequenceItem> = emptyList(),
    val showroomLight: ShowroomLightState = ShowroomLightState(),
    val pendingMusicConflict: PendingMusicConflict? = null,
    val wifiSaveState: WifiSaveState = WifiSaveState.Idle,
    val snackbarMessage: String? = null
)

private const val PREVIEW_EDIT_LOCK_MSG = "اول پیش‌نمایش را غیرفعال کنید، بعد ویرایش کنید"

class MainViewModel(
    application: Application,
    private val savedStateHandle: SavedStateHandle = SavedStateHandle()
) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val db = KitDatabase.getInstance(appContext)
    private val settingsRepo = SettingsRepository(appContext)
    private val effectsRepo = EffectsRepository(db.customEffectDao())
    private val playlistRepo = PlaylistRepository(db.playlistDao())
    private val espClient = EspKitClient(appContext)

    private val restoredInMain: Boolean = savedStateHandle.get<Boolean>(KEY_IN_MAIN) == true
    private val restoredTab: MainTab = savedStateHandle.get<String>(KEY_ACTIVE_TAB)
        ?.let { name -> MainTab.entries.firstOrNull { it.name == name } }
        ?: MainTab.EFFECTS
    private val restoredDemoMode: Boolean = savedStateHandle.get<Boolean>(KEY_DEMO_MODE) == true
    private val restoredPlaylistId: Long = savedStateHandle.get<Long>(KEY_ACTIVE_PLAYLIST_ID) ?: -1L

    private val _uiState = MutableStateFlow(
        if (restoredInMain) {
            MainUiState(
                destination = AppDestination.MAIN,
                activeTab = restoredTab,
                demoMode = restoredDemoMode,
                connectionMode = if (restoredDemoMode) ConnectionMode.DEMO else ConnectionMode.CHECKING,
                activePlaylistId = restoredPlaylistId
            )
        } else {
            MainUiState()
        }
    )
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private companion object {
        const val KEY_ACTIVE_TAB = "active_tab"
        const val KEY_IN_MAIN = "in_main"
        const val KEY_DEMO_MODE = "demo_mode"
        const val KEY_ACTIVE_PLAYLIST_ID = "active_playlist_id"
    }

    private val _lampState = MutableStateFlow(LampVisualState())
    val lampState: StateFlow<LampVisualState> = _lampState.asStateFlow()

    private val _activeEffectPattern = MutableStateFlow<ActiveEffectPattern?>(null)
    val activeEffectPattern: StateFlow<ActiveEffectPattern?> = _activeEffectPattern.asStateFlow()

    private var effectPatternId: Long = 0L
    private var effectJob: Job? = null
    private var effectCommandJob: Job? = null
    private var composerPlayJob: Job? = null
    private var composerRestartJob: Job? = null
    private var builderPreviewRestartJob: Job? = null
    private var pollingJob: Job? = null
    private var speedSyncJob: Job? = null
    private var composerSeqId: Long = 1L
    @Volatile private var deviceFxLoopActive: Boolean = false
    @Volatile private var hasPlayedInitialHandshake: Boolean = false
    @Volatile private var sessionRepeatOne: Boolean = false
    private var isDevicePairedOnline: Boolean = false
    private var effectSessionId: Long = 0L
    private val isMusicSessionActive = MutableStateFlow(false)

    private val musicLightQueue = MusicLightQueue(
        scope = viewModelScope,
        transport = object : MusicLightTransport {
            override suspend fun sendLampState(ch0On: Boolean, ch1On: Boolean): Boolean {
                val s = _uiState.value
                val swap = s.settings.swapChannels
                val hw0On = if (swap) ch1On else ch0On
                val hw1On = if (swap) ch0On else ch1On
                val ok = espClient.sendMusicState(
                    ip = s.settings.deviceIp,
                    hw0On = hw0On,
                    hw1On = hw1On,
                    bindWifi = s.settings.bindWifi,
                    demoMode = s.demoMode
                )
                if (ok) {
                    deviceFxLoopActive = hw0On || hw1On
                }
                return ok
            }

            override suspend fun ping(): Pair<Boolean, Long?> {
                val s = _uiState.value
                val result = espClient.pingReconnect(s.settings.deviceIp, s.settings.bindWifi)
                return result.online to result.latencyMs
            }

            override fun lastLatencyMs(): Long? = espClient.lastCommandLatencyMs
        },
        clockMs = { SystemClock.elapsedRealtime() },
        isDemoMode = { _uiState.value.demoMode },
        isPlaybackActive = { musicEngine.state.value.isPlaying },
        onConnectionStateChanged = { reconnecting, latencyMs ->
            val curr = _uiState.value
            if (!curr.demoMode) {
                if (reconnecting) {
                    isDevicePairedOnline = false
                    _uiState.update { state ->
                        state.copy(
                            connectionMode = ConnectionMode.OFFLINE,
                            isWifiConnected = espClient.isWifiConnected(),
                            lastLatencyMs = null,
                            lastCommandLog = if (isMusicSessionActive.value) {
                                "ارتباط قطع شد · تلاش خودکار برای اتصال مجدد…"
                            } else {
                                espClient.lastErrorReason ?: "عدم پاسخ از برد"
                            }
                        )
                    }
                } else {
                    isDevicePairedOnline = true
                    musicEngine.updateLookaheadLatencyMs(latencyMs, isDemo = false)
                    _uiState.update { state ->
                        state.copy(
                            connectionMode = ConnectionMode.ONLINE,
                            isWifiConnected = true,
                            lastLatencyMs = latencyMs ?: state.lastLatencyMs,
                            lastCommandLog = "ارتباط موزیک با کیت برقرار شد · ادامه ریتم ✓"
                        )
                    }
                }
            }
        },
        onCommandOutcome = { ok, latencyMs ->
            val curr = _uiState.value
            if (!curr.demoMode) {
                reportCommandOutcome(ok, latencyMs)
                if (ok) {
                    musicEngine.updateLookaheadLatencyMs(latencyMs, isDemo = false)
                }
            }
        }
    )

    val musicEngine: MusicSyncEngine = MusicSyncEngine(
        context = appContext,
        scope = viewModelScope,
        onLampStateChanged = { c0, c1 -> handleMusicLamps(c0, c1) },
        onTrackEnded = { playNextTrack(autoAdvance = true) },
        onError = { errMsg ->
            isMusicSessionActive.value = false
            cancelMusicSendJob(sendStopCommand = true)
            _lampState.value = LampVisualState(lamp0On = false, lamp1On = false)
            _uiState.update {
                it.copy(
                    lastCommandLog = errMsg,
                    snackbarMessage = errMsg
                )
            }
        },
        onAudioFocusLostPause = {
            isMusicSessionActive.value = false
            cancelMusicSendJob(sendStopCommand = true)
        }
    )

    private val playbackTransportActions = object : PlaybackTransportActions {
        override fun onPlayPause() {
            toggleMusicPlayPause()
        }

        override fun onNext() {
            playNextTrack(autoAdvance = false)
        }

        override fun onPrevious() {
            playPrevTrack()
        }

        override fun onStop() {
            stopAllOutputs(sendToDevice = true)
        }
    }

    private val analysisCache = TrackAnalysisCache(appContext)
    private val analysisQueue = TrackAnalysisQueue(
        context = appContext,
        cache = analysisCache,
        scope = viewModelScope,
        onAnalysisReady = { uriStr, map ->
            viewModelScope.launch(Dispatchers.Main) {
                musicEngine.attachAnalysisMapIfMatches(uriStr, map)
            }
        }
    )
    val trackAnalysisStatuses: StateFlow<Map<String, TrackAnalysisStatus>> = analysisQueue.statuses

    init {
        KitBackgroundService.setTransportActions(playbackTransportActions)
        observeWifiChanges()
        observePersistence()
        observeBackgroundService()
        preloadDemoTracks()
        runSplashAndInitialProbe()
        startAutoPolling()
    }

    private fun observeWifiChanges() {
        espClient.setOnWifiChangedListener { wifiConnected ->
            viewModelScope.launch(Dispatchers.Main) {
                val curr = _uiState.value
                if (curr.demoMode) return@launch
                if (!wifiConnected && curr.settings.bindWifi) {
                    isDevicePairedOnline = false
                    _uiState.update {
                        it.copy(
                            isWifiConnected = false,
                            connectionMode = ConnectionMode.OFFLINE,
                            lastLatencyMs = null,
                            lastCommandLog = "وای‌فای گوشی قطع شد"
                        )
                    }
                } else if (wifiConnected && curr.destination != AppDestination.SPLASH) {
                    _uiState.update { it.copy(isWifiConnected = true) }
                    if (isMusicSessionActive.value && musicEngine.state.value.isPlaying) {
                        musicLightQueue.notifyNetworkAvailable()
                    } else if (curr.connectionMode != ConnectionMode.ONLINE) {
                        probeDevice(curr.settings.deviceIp, curr.settings.bindWifi)
                    }
                }
            }
        }
    }

    private fun musicNotifSubtitle(trackTitle: String?): String =
        if (!trackTitle.isNullOrBlank()) "در حال پخش: $trackTitle" else "در حال پخش موزیک و همگام‌سازی"

    private fun ensureMusicForegroundService(trackTitle: String?) {
        KitBackgroundService.startOrUpdate(
            context = appContext,
            title = "شکارچی جاده · موزیک",
            subtitle = musicNotifSubtitle(trackTitle),
            isMusic = true
        )
    }

    private fun effectNotifSubtitle(effectName: String): String {
        val label = when (effectName) {
            "__composer__" -> "افکت ترکیبی"
            "__preview__" -> "پیش‌نمایش افکت"
            else -> "افکت «$effectName»"
        }
        return "در حال اجرا: $label"
    }

    private fun observeBackgroundService() {
        viewModelScope.launch {
            combine(
                combine(
                    musicEngine.state.map { it.isPlaying }.distinctUntilChanged(),
                    isMusicSessionActive
                ) { isPlaying, sessionActive -> isPlaying || sessionActive }.distinctUntilChanged(),
                _uiState.map { Triple(it.activeEffectName, it.activeTrackIndex, it.playlist.getOrNull(it.activeTrackIndex)?.title) }
                    .distinctUntilChanged(),
                _uiState.map { it.destination }.distinctUntilChanged()
            ) { musicActive, activeTriple, destination ->
                val (effectName, _, trackTitle) = activeTriple
                val inInteractiveScreen = destination != AppDestination.SPLASH &&
                    destination != AppDestination.CONNECT
                when {
                    musicActive -> {
                        Triple("شکارچی جاده · موزیک", musicNotifSubtitle(trackTitle), true)
                    }
                    inInteractiveScreen && effectName != null && effectName != "__handshake__" -> {
                        Triple("شکارچی جاده · افکت فعال", effectNotifSubtitle(effectName), false)
                    }
                    else -> null
                }
            }.distinctUntilChanged().collect { notifInfo ->
                if (notifInfo != null) {
                    KitBackgroundService.startOrUpdate(
                        context = appContext,
                        title = notifInfo.first,
                        subtitle = notifInfo.second,
                        isMusic = notifInfo.third
                    )
                } else {
                    KitBackgroundService.stop(appContext)
                }
            }
        }
    }

    private fun reportCommandOutcome(ok: Boolean, latencyMs: Long? = null) {
        val curr = _uiState.value
        if (curr.demoMode) return
        if (ok) {
            isDevicePairedOnline = true
            _uiState.update { state ->
                if (state.connectionMode == ConnectionMode.ONLINE && latencyMs == null) state
                else state.copy(
                    connectionMode = ConnectionMode.ONLINE,
                    isWifiConnected = true,
                    lastLatencyMs = latencyMs ?: state.lastLatencyMs
                )
            }
        } else {
            val wifiConnected = espClient.isWifiConnected()
            if ((curr.settings.bindWifi && !wifiConnected) || espClient.consecutiveFailures >= 5) {
                isDevicePairedOnline = false
                val reason = if (!wifiConnected && curr.settings.bindWifi) {
                    "وای‌فای گوشی قطع شد"
                } else {
                    espClient.lastErrorReason ?: "عدم پاسخ از برد"
                }
                _uiState.update { state ->
                    if (state.connectionMode == ConnectionMode.OFFLINE &&
                        state.isWifiConnected == wifiConnected &&
                        state.lastCommandLog == reason
                    ) state
                    else state.copy(
                        connectionMode = ConnectionMode.OFFLINE,
                        isWifiConnected = wifiConnected,
                        lastLatencyMs = null,
                        lastCommandLog = reason
                    )
                }
            }
        }
    }

    private fun resyncActiveEffectIfNeeded() {
        val s = _uiState.value
        if (s.demoMode || musicEngine.state.value.isPlaying) return
        val activeName = s.activeEffectName ?: return
        if (activeName == "__handshake__" || activeName == "__preview__") return
        if (activeName == "__composer__") {
            if (s.composerItems.isNotEmpty()) {
                restartComposerPlayback()
            }
            return
        }
        val effect = (PresetEffects.builtIn + s.customEffects).firstOrNull { it.name == activeName } ?: return
        val steps = effect.steps.ifEmpty { return }
        val sessionId = effectSessionId
        val speed = speedForEffect(effect, isPreview = false)
        viewModelScope.launch(Dispatchers.IO) {
            val csv = EffectPlaybackTimeline.encodeStepsToCsv(steps, speedMultiplier = speed, swapChannels = s.settings.swapChannels)
            val res = espClient.sendEffectCsvWithTiming(s.settings.deviceIp, csv, s.settings.bindWifi, false)
            withContext(Dispatchers.Main.immediate) {
                if (sessionId == effectSessionId && res.ok) {
                    deviceFxLoopActive = true
                    startEffectPreviewLoop(steps, speed, res.estimatedDeviceStartMs)
                }
            }
        }
    }

    private fun observePersistence() {
        viewModelScope.launch {
            settingsRepo.settingsFlow.collect { stored ->
                val effectiveMusic = stored.musicSettings.copy(repeatOne = sessionRepeatOne)
                val effectiveStored = stored.copy(musicSettings = effectiveMusic)
                _uiState.update { state ->
                    val inOnboarding = state.destination == AppDestination.VEHICLE_PICK ||
                        state.destination == AppDestination.VEHICLE_MODEL ||
                        state.destination == AppDestination.CHANNEL_NAME
                    state.copy(
                        settings = effectiveStored,
                        showroomLight = state.showroomLight.copy(autoRotate = effectiveStored.showroomAutoRotate),
                        pendingVehicle = if (inOnboarding) state.pendingVehicle else effectiveStored.vehicleType,
                        pendingCarModel = if (inOnboarding) state.pendingCarModel else effectiveStored.carModel,
                        pendingBikeModel = if (inOnboarding) state.pendingBikeModel else effectiveStored.bikeModel,
                        pendingSwapChannels = if (inOnboarding) state.pendingSwapChannels else effectiveStored.swapChannels
                    )
                }
                musicEngine.updateSettings(effectiveMusic)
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
                val allSavedTracks = savedLists.flatMap { it.tracks }
                analysisQueue.seedFromCache(allSavedTracks)
                // Ensure real songs from saved playlists (e.g. Alarms) are queued for offline beat analysis
                if (allSavedTracks.isNotEmpty()) {
                    analysisQueue.enqueue(allSavedTracks, prioritizeFirst = false)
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
            val demos = withContext(Dispatchers.IO) {
                DemoBeatGenerator.ensureDemoTracks(appContext)
            }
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
            analysisQueue.seedFromCache(demos)
            analysisQueue.enqueue(demos, prioritizeFirst = false)
        }
    }

    private fun runSplashAndInitialProbe() {
        viewModelScope.launch {
            val stored = settingsRepo.settingsFlow.first()
            if (!stored.lastActiveEffectName.isNullOrBlank()) {
                // Remember that an effect was running before the app was closed/reclaimed
                hasPlayedInitialHandshake = true
                if (_uiState.value.activeEffectName == null) {
                    _uiState.update { it.copy(activeEffectName = stored.lastActiveEffectName) }
                }
            }
            // Preload Three.js & active 3D model bytes into RAM during the splash animation
            launch(Dispatchers.IO) {
                ShowroomAssetCache.preload(
                    context = appContext,
                    isCar = stored.vehicleType == VehicleType.CAR,
                    carModel = stored.carModel,
                    bikeModel = stored.bikeModel
                )
            }
            val pingJob = launch {
                if (!restoredDemoMode) {
                    probeDevice(stored.deviceIp, stored.bindWifi)
                }
            }
            if (!restoredInMain) {
                delay(2500L)
                pingJob.join()
                finishSplash()
            } else {
                pingJob.join()
            }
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
        if (next == AppDestination.MAIN) {
            savedStateHandle[KEY_IN_MAIN] = true
        }
        _uiState.update { it.copy(destination = next) }
    }

    private fun startAutoPolling() {
        pollingJob = viewModelScope.launch {
            while (isActive) {
                val intervalMs = if (_uiState.value.destination == AppDestination.CONNECT) 2000L else 5000L
                delay(intervalMs)
                val s = _uiState.value
                val musicOwnsChannel = isMusicSessionActive.value && musicEngine.state.value.isPlaying
                val recentlySentCommand =
                    SystemClock.elapsedRealtime() - espClient.lastRequestAtMs < 4000L
                if (!s.demoMode && s.destination != AppDestination.SPLASH && !musicOwnsChannel && !recentlySentCommand) {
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
                        if (autoRoute == AppDestination.MAIN) {
                            savedStateHandle[KEY_IN_MAIN] = true
                        }
                        curr.copy(
                            connectionMode = updatedMode,
                            isWifiConnected = result.wifiConnected,
                            lastLatencyMs = result.latencyMs,
                            destination = autoRoute
                        )
                    }
                    musicEngine.updateLookaheadLatencyMs(result.latencyMs, isDemo = _uiState.value.demoMode)
                    if (justConnected) {
                        if (_uiState.value.activeEffectName != null) {
                            resyncActiveEffectIfNeeded()
                        } else {
                            triggerConnectionHandshakeIfNeeded()
                        }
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
        musicEngine.updateLookaheadLatencyMs(result.latencyMs, isDemo = _uiState.value.demoMode)
        if (justConnected) {
            if (_uiState.value.activeEffectName != null) {
                resyncActiveEffectIfNeeded()
            } else {
                triggerConnectionHandshakeIfNeeded()
            }
        }
    }

    /**
     * Plays a crisp, finite welcome flash (alternating sweep + double confirmation pulse)
     * on the physical ESP-07 kit and VehicleStage as soon as real pairing succeeds,
     * then stops cleanly during a trailing dark buffer so lamps return to OFF.
     */
    private fun triggerConnectionHandshakeIfNeeded() {
        val s = _uiState.value
        if (s.demoMode || hasPlayedInitialHandshake) return
        val busy = s.activeEffectName != null ||
            !s.settings.lastActiveEffectName.isNullOrBlank() ||
            musicEngine.state.value.isPlaying ||
            deviceFxLoopActive ||
            _lampState.value.lamp0On ||
            _lampState.value.lamp1On
        if (busy) {
            hasPlayedInitialHandshake = true
            return
        }
        hasPlayedInitialHandshake = true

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
        effectCommandJob?.cancel()
        effectCommandJob = viewModelScope.launch(Dispatchers.IO) {
            val csv = EffectPlaybackTimeline.encodeStepsToCsv(
                steps = handshakeSteps,
                speedMultiplier = 1f,
                swapChannels = s.settings.swapChannels
            )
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
            withContext(Dispatchers.Main.immediate) {
                if (sessionId == effectSessionId) {
                    startEffectPreviewLoop(
                        steps = handshakeSteps,
                        speedMultiplier = 1f,
                        originElapsedMs = result.estimatedDeviceStartMs
                    )
                }
            }

            val elapsedSinceStart = (SystemClock.elapsedRealtime() - result.estimatedDeviceStartMs).coerceAtLeast(0L)
            val waitUntilDarkBufferMs = (visualDurationMs + 40L - elapsedSinceStart).coerceAtLeast(20L)
            delay(waitUntilDarkBufferMs)
            if (sessionId != effectSessionId) return@launch

            withContext(Dispatchers.Main.immediate) {
                if (sessionId != effectSessionId) return@withContext
                effectJob?.cancel()
                effectJob = null
                _activeEffectPattern.value = null
            }
            deviceFxLoopActive = false
            _lampState.value = EffectPlaybackTimeline.lampStateForBits(0)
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
        if (curr.demoMode) return
        espClient.refreshWifiNetwork()
        if (curr.destination == AppDestination.CONNECT) {
            retryConnection()
        } else if (curr.destination != AppDestination.SPLASH) {
            if (isMusicSessionActive.value && musicEngine.state.value.isPlaying) {
                musicLightQueue.notifyNetworkAvailable()
                return
            }
            val recentlySentCommand = SystemClock.elapsedRealtime() - espClient.lastRequestAtMs < 2000L
            if (!recentlySentCommand) {
                viewModelScope.launch {
                    val result = espClient.ping(curr.settings.deviceIp, curr.settings.bindWifi, force = false)
                        ?: return@launch
                    val justConnected = !isDevicePairedOnline && result.online
                    isDevicePairedOnline = result.online
                    _uiState.update { state ->
                        if (state.demoMode) state
                        else state.copy(
                            connectionMode = if (result.online) ConnectionMode.ONLINE else ConnectionMode.OFFLINE,
                            isWifiConnected = result.wifiConnected,
                            lastLatencyMs = result.latencyMs
                        )
                    }
                    musicEngine.updateLookaheadLatencyMs(result.latencyMs, isDemo = _uiState.value.demoMode)
                    if (justConnected && _uiState.value.activeEffectName != null) {
                        resyncActiveEffectIfNeeded()
                    }
                }
            }
        }
    }

    fun retryConnection() {
        viewModelScope.launch {
            val s = _uiState.value.settings
            probeDevice(s.deviceIp, s.bindWifi)
            val curr = _uiState.value
            if (curr.connectionMode == ConnectionMode.ONLINE && curr.destination == AppDestination.CONNECT) {
                val targetDest = if (curr.settings.onboardingDone) AppDestination.MAIN else AppDestination.VEHICLE_PICK
                if (targetDest == AppDestination.MAIN) {
                    savedStateHandle[KEY_IN_MAIN] = true
                }
                _uiState.update {
                    it.copy(destination = targetDest)
                }
            }
        }
    }

    fun enableDemoMode() {
        isDevicePairedOnline = false
        musicEngine.updateLookaheadLatencyMs(null, isDemo = true)
        savedStateHandle[KEY_DEMO_MODE] = true
        _uiState.update { curr ->
            val nextDest = if (curr.destination == AppDestination.CONNECT) {
                if (curr.settings.onboardingDone) AppDestination.MAIN else AppDestination.VEHICLE_PICK
            } else {
                curr.destination
            }
            if (nextDest == AppDestination.MAIN) {
                savedStateHandle[KEY_IN_MAIN] = true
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
            savedStateHandle[KEY_DEMO_MODE] = false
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

    private fun mapHardwareChannel(logicalChannel: Int, swap: Boolean): Int =
        if (swap) 1 - logicalChannel else logicalChannel

    fun selectVehicle(vehicle: VehicleType) {
        _uiState.update {
            it.copy(
                pendingVehicle = vehicle,
                pendingCarModel = it.settings.carModel,
                pendingBikeModel = it.settings.bikeModel,
                pendingCh0Name = it.settings.channel0Name,
                pendingCh1Name = it.settings.channel1Name,
                pendingSwapChannels = it.settings.swapChannels,
                destination = AppDestination.VEHICLE_MODEL
            )
        }
        stopAllOutputs(sendToDevice = true)
    }

    fun selectPendingCarModel(carModel: CarModel) {
        _uiState.update { it.copy(pendingCarModel = carModel) }
    }

    fun selectPendingBikeModel(bikeModel: BikeModel) {
        _uiState.update { it.copy(pendingBikeModel = bikeModel) }
    }

    fun selectCarModel(carModel: CarModel) {
        _uiState.update {
            it.copy(settings = it.settings.copy(carModel = carModel))
        }
        viewModelScope.launch {
            settingsRepo.setCarModel(carModel)
        }
    }

    fun selectBikeModel(bikeModel: BikeModel) {
        _uiState.update {
            it.copy(settings = it.settings.copy(bikeModel = bikeModel))
        }
        viewModelScope.launch {
            settingsRepo.setBikeModel(bikeModel)
        }
    }

    fun proceedToCalibration() {
        stopAllOutputs(sendToDevice = true)
        _uiState.update { it.copy(destination = AppDestination.CHANNEL_NAME) }
    }

    fun backToVehiclePick() {
        stopAllOutputs(sendToDevice = true)
        _uiState.update { it.copy(destination = AppDestination.VEHICLE_PICK) }
    }

    fun backToVehicleModel() {
        stopAllOutputs(sendToDevice = true)
        _uiState.update { it.copy(destination = AppDestination.VEHICLE_MODEL) }
    }

    fun navigateOnboardingStep(stepIndex: Int) {
        val target = when (stepIndex) {
            0 -> AppDestination.VEHICLE_PICK
            1 -> AppDestination.VEHICLE_MODEL
            2 -> AppDestination.CHANNEL_NAME
            else -> return
        }
        if (_uiState.value.destination == target) return
        stopAllOutputs(sendToDevice = true)
        _uiState.update { it.copy(destination = target) }
    }

    fun updatePendingChannelName(channel: Int, value: String) {
        _uiState.update {
            if (channel == 0) it.copy(pendingCh0Name = value)
            else it.copy(pendingCh1Name = value)
        }
    }

    fun togglePendingSwapChannels() {
        val oldSwap = _uiState.value.pendingSwapChannels
        val newSwap = !oldSwap
        val currLamps = _lampState.value
        val activeLogical = when {
            currLamps.lamp0On && !currLamps.lamp1On -> 0
            currLamps.lamp1On && !currLamps.lamp0On -> 1
            else -> null
        }

        _uiState.update {
            it.copy(
                pendingSwapChannels = newSwap,
                lastCommandLog = if (newSwap) {
                    "جابه جایی چپ و راست فعال شد (خروجی ۲ چپ / خروجی ۱ راست)"
                } else {
                    "حالت عادی کانال‌ها (خروجی ۱ چپ / خروجی ۲ راست)"
                }
            )
        }

        if (activeLogical != null) {
            val s = _uiState.value
            val oldHw = mapHardwareChannel(activeLogical, oldSwap)
            val newHw = mapHardwareChannel(activeLogical, newSwap)
            effectSessionId++
            effectJob?.cancel()
            effectJob = null
            _activeEffectPattern.value = null
            speedSyncJob?.cancel()
            effectCommandJob?.cancel()
            effectCommandJob = viewModelScope.launch(Dispatchers.IO) {
                val offOk = espClient.setChannel(s.settings.deviceIp, oldHw, false, s.settings.bindWifi, s.demoMode)
                val ok = espClient.setChannel(s.settings.deviceIp, newHw, true, s.settings.bindWifi, s.demoMode)
                reportCommandOutcome(offOk && ok)
                if (!ok && !s.demoMode) {
                    _uiState.update {
                        it.copy(lastCommandLog = "خطا در ارسال جابه جایی به کیت ✗")
                    }
                }
            }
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
        val swap = s.pendingSwapChannels
        val hwTarget = mapHardwareChannel(channel, swap)
        val hwOther = mapHardwareChannel(1 - channel, swap)
        val logicalLabel = if (channel == 0) "چپ" else "راست"
        effectSessionId++
        effectJob?.cancel()
        effectJob = null
        _activeEffectPattern.value = null
        speedSyncJob?.cancel()
        effectCommandJob?.cancel()
        effectCommandJob = viewModelScope.launch(Dispatchers.IO) {
            if (targetOn) {
                if ((channel == 0 && wasCh1On) || (channel == 1 && wasCh0On)) {
                    espClient.setChannel(s.settings.deviceIp, hwOther, false, s.settings.bindWifi, s.demoMode)
                }
                val ok = espClient.setChannel(s.settings.deviceIp, hwTarget, true, s.settings.bindWifi, s.demoMode)
                reportCommandOutcome(ok)
                _uiState.update {
                    it.copy(
                        lastCommandLog = "تست کانال $logicalLabel (خروجی ${hwTarget + 1}): روشن" + if (ok) " ✓" else " (خطا در ارسال به کیت)"
                    )
                }
            } else {
                val ok = espClient.setChannel(s.settings.deviceIp, hwTarget, false, s.settings.bindWifi, s.demoMode)
                reportCommandOutcome(ok)
                _uiState.update {
                    it.copy(
                        lastCommandLog = "تست کانال $logicalLabel (خروجی ${hwTarget + 1}): خاموش" + if (ok) " ✓" else " (خطا در ارسال به کیت)"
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
            val alreadySeen = settingsRepo.settingsFlow.first().introAnimationSeen
            settingsRepo.saveOnboarding(
                vehicleType = s.pendingVehicle,
                ch0 = c0,
                ch1 = c1,
                swapChannels = s.pendingSwapChannels,
                carModel = s.pendingCarModel,
                bikeModel = s.pendingBikeModel
            )
            if (!alreadySeen) {
                settingsRepo.markIntroAnimationSeen()
            }
            stopAllOutputs(sendToDevice = true)
            val nextDest = if (!alreadySeen) AppDestination.INTRO else AppDestination.MAIN
            if (nextDest == AppDestination.MAIN) {
                savedStateHandle[KEY_IN_MAIN] = true
            }
            _uiState.update {
                it.copy(
                    settings = it.settings.copy(
                        onboardingDone = true,
                        introAnimationSeen = true
                    ),
                    destination = nextDest
                )
            }
        }
    }

    fun finishIntro() {
        if (_uiState.value.destination == AppDestination.INTRO) {
            savedStateHandle[KEY_IN_MAIN] = true
            _uiState.update { it.copy(destination = AppDestination.MAIN) }
        }
    }

    fun resetSetup() {
        stopAllOutputs(sendToDevice = true)
        isMusicSessionActive.value = false
        musicEngine.stop()
        savedStateHandle[KEY_IN_MAIN] = false
        savedStateHandle[KEY_ACTIVE_TAB] = MainTab.EFFECTS.name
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
        savedStateHandle[KEY_ACTIVE_TAB] = tab.name
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun enterMusicSection() {
        savedStateHandle[KEY_ACTIVE_TAB] = MainTab.MUSIC.name
        _uiState.update { state ->
            val nextDest = if (state.destination == AppDestination.MAIN || state.settings.onboardingDone) {
                savedStateHandle[KEY_IN_MAIN] = true
                AppDestination.MAIN
            } else {
                state.destination
            }
            state.copy(
                destination = nextDest,
                activeTab = MainTab.MUSIC
            )
        }
    }

    fun showPickerError(message: String) {
        _uiState.update { it.copy(snackbarMessage = message) }
    }

    // --- Effects & Manual Control (with Music-vs-Effect conflict protection) ---

    private fun cancelMusicSendJob(sendStopCommand: Boolean = false) {
        musicLightQueue.pauseAndTurnOff(sendStopCommand = sendStopCommand)
    }

    private fun requestMusicConflictOrRun(
        actionLabel: String,
        action: MusicConflictAction,
        runNow: () -> Unit
    ) {
        if (!musicEngine.state.value.isPlaying) {
            runNow()
            return
        }
        if (_uiState.value.settings.autoStopMusicOnEffect) {
            stopMusicThenRun(runNow)
            return
        }
        val trackTitle = _uiState.value.playlist
            .getOrNull(_uiState.value.activeTrackIndex)
            ?.title
            ?.trim()
            .orEmpty()
        _uiState.update {
            it.copy(
                pendingMusicConflict = PendingMusicConflict(
                    actionLabel = actionLabel,
                    trackTitle = trackTitle,
                    action = action
                )
            )
        }
    }

    private fun activeEffectConflictLabel(): String? {
        if (musicEngine.state.value.isPlaying) return null
        val s = _uiState.value
        val activeName = s.activeEffectName
        return when {
            activeName == "__handshake__" -> null
            activeName == "__composer__" -> "افکت ترکیبی"
            activeName == "__preview__" -> "پیش‌نمایش سازنده"
            activeName != null -> "افکت «$activeName»"
            s.builder.isPreviewing -> "پیش‌نمایش سازنده"
            _lampState.value.lamp0On || _lampState.value.lamp1On -> "چراغ‌های دستی"
            else -> null
        }
    }

    private fun requestEffectConflictOrRun(
        requestedMusicLabel: String,
        action: MusicConflictAction,
        runNow: () -> Unit
    ) {
        val activeLabel = activeEffectConflictLabel()
        if (activeLabel == null || _uiState.value.settings.autoStopMusicOnEffect) {
            runNow()
            return
        }
        _uiState.update {
            it.copy(
                pendingMusicConflict = PendingMusicConflict(
                    actionLabel = requestedMusicLabel,
                    trackTitle = activeLabel,
                    action = action,
                    isEffectRunning = true
                )
            )
        }
    }

    fun confirmPendingMusicConflict(autoStopNextTime: Boolean) {
        val pending = _uiState.value.pendingMusicConflict ?: return
        _uiState.update { it.copy(pendingMusicConflict = null) }
        if (autoStopNextTime) {
            setAutoStopMusicOnEffect(true)
        }
        if (pending.isEffectRunning) {
            executeConflictAction(pending.action)
        } else {
            stopMusicThenRun { executeConflictAction(pending.action) }
        }
    }

    fun dismissPendingMusicConflict() {
        _uiState.update { it.copy(pendingMusicConflict = null) }
    }

    fun setAutoStopMusicOnEffect(enabled: Boolean) {
        _uiState.update {
            it.copy(settings = it.settings.copy(autoStopMusicOnEffect = enabled))
        }
        viewModelScope.launch {
            settingsRepo.setAutoStopMusicOnEffect(enabled)
        }
    }

    private fun stopMusicThenRun(runAfter: () -> Unit) {
        isMusicSessionActive.value = false
        cancelMusicSendJob()
        musicEngine.pause()
        runAfter()
    }

    private fun executeConflictAction(action: MusicConflictAction) {
        when (action) {
            is MusicConflictAction.RunEffect -> runEffect(action.effect, isPreview = false, settledFromMusic = true)
            MusicConflictAction.ToggleComposer -> restartComposerPlayback(settledFromMusic = true)
            MusicConflictAction.ToggleBuilderPreview -> {
                val steps = _uiState.value.builder.steps
                runEffect(
                    LightEffect(name = "__preview__", steps = steps),
                    isPreview = true,
                    settledFromMusic = true
                )
            }
            is MusicConflictAction.ToggleManualChannel -> performToggleManualChannel(action.channel, settledFromMusic = true)
            MusicConflictAction.ToggleBothManual -> performToggleBothManual(settledFromMusic = true)
            is MusicConflictAction.PlayTrack -> performPlayTrackAt(action.index, settledFromEffect = true)
            MusicConflictAction.ResumeMusic -> performToggleMusicPlayPause(settledFromEffect = true)
            MusicConflictAction.PlayAllFromStart -> {
                updateMusicSettings { it.copy(shuffle = false) }
                if (_uiState.value.playlist.isNotEmpty()) performPlayTrackAt(0, settledFromEffect = true)
            }
            MusicConflictAction.PlayShuffleStart -> {
                updateMusicSettings { it.copy(shuffle = true) }
                val nextIdx = pickNextTrackIndex(forceShuffle = true) ?: return
                performPlayTrackAt(nextIdx, settledFromEffect = true)
            }
        }
    }

    fun toggleOrRunEffect(effect: LightEffect) {
        if (_uiState.value.activeEffectName == effect.name && !_uiState.value.builder.isPreviewing) {
            stopAllOutputs(sendToDevice = true)
            return
        }
        requestMusicConflictOrRun(
            actionLabel = "افکت «${effect.name}»",
            action = MusicConflictAction.RunEffect(effect)
        ) {
            runEffect(effect, isPreview = false)
        }
    }

    private fun runEffect(
        effect: LightEffect,
        isPreview: Boolean,
        settledFromMusic: Boolean = false
    ) {
        val wasMusicSession = isMusicSessionActive.value
        val wasMusicActive = settledFromMusic || musicEngine.state.value.isPlaying
        val hadActiveLoop = deviceFxLoopActive || wasMusicActive
        isMusicSessionActive.value = false
        if (wasMusicActive || wasMusicSession) {
            musicEngine.pause()
            cancelMusicSendJob()
        }
        speedSyncJob?.cancel()
        composerPlayJob?.cancel()
        composerPlayJob = null
        effectJob?.cancel()
        effectJob = null
        effectCommandJob?.cancel()
        val sessionId = ++effectSessionId

        val steps = effect.steps.ifEmpty { listOf(EffectStep(true, true, 500)) }
        val appliedSpeed = speedForEffect(effect, isPreview = isPreview)
        val displayLabel = if (effect.name == "__composer__") "افکت ترکیبی" else "افکت «${effect.name}»"

        // Always drive the stage from _lampState (single source of truth).
        // On real hardware we wait for the ESP-07 ACK before switching _lampState so the UI never
        // flashes step 0, freezes during RTT/settle, and then jumps mid-cycle.
        _activeEffectPattern.value = null

        val nextActiveName = if (isPreview) "__preview__" else effect.name
        if (!isPreview && effect.name != "__handshake__") {
            hasPlayedInitialHandshake = true
            viewModelScope.launch { settingsRepo.setLastActiveEffectName(effect.name) }
        }

        val s = _uiState.value.settings
        val demo = _uiState.value.demoMode
        if (demo) {
            deviceFxLoopActive = true
            _uiState.update {
                it.copy(
                    activeEffectName = nextActiveName,
                    builder = it.builder.copy(isPreviewing = isPreview),
                    pendingMusicConflict = null,
                    lastCommandLog = "اجرای $displayLabel (${steps.size} مرحله) ✓"
                )
            }
            startEffectPreviewLoop(
                steps = steps,
                speedMultiplier = appliedSpeed,
                originElapsedMs = SystemClock.elapsedRealtime(),
                anchorToFirstStep = true
            )
            return
        }

        _uiState.update {
            it.copy(
                activeEffectName = nextActiveName,
                builder = it.builder.copy(isPreviewing = isPreview),
                pendingMusicConflict = null
            )
        }

        // Wait for ESP-07 ACK and anchor the visual loop to the estimated device start instant
        // so alternating effects stay strictly in phase with the physical lamps instead of inverting.
        effectCommandJob = viewModelScope.launch(Dispatchers.IO) {
            val csv = EffectPlaybackTimeline.encodeStepsToCsv(
                steps = steps,
                speedMultiplier = appliedSpeed,
                swapChannels = s.swapChannels
            )
            if (hadActiveLoop) {
                // Brief settle so ESP-07 closes any previous music/effect TCP socket cleanly
                delay(80L)
                if (sessionId != effectSessionId) return@launch
            }
            var result = espClient.sendEffectCsvWithTiming(
                s.deviceIp,
                csv,
                s.bindWifi,
                false,
                connectTimeoutMs = 650,
                readTimeoutMs = 750
            )
            if (!result.ok && sessionId == effectSessionId) {
                delay(140L)
                if (sessionId == effectSessionId) {
                    result = espClient.sendEffectCsvWithTiming(
                        s.deviceIp,
                        csv,
                        s.bindWifi,
                        false,
                        connectTimeoutMs = 750,
                        readTimeoutMs = 850
                    )
                }
            }
            if (sessionId != effectSessionId) return@launch

            if (result.ok) {
                reportCommandOutcome(true, espClient.lastCommandLatencyMs)
                deviceFxLoopActive = true
                withContext(Dispatchers.Main.immediate) {
                    if (sessionId == effectSessionId) {
                        startEffectPreviewLoop(
                            steps = steps,
                            speedMultiplier = appliedSpeed,
                            originElapsedMs = result.estimatedDeviceStartMs
                        )
                    }
                }
                _uiState.update {
                    it.copy(lastCommandLog = "ارسال $displayLabel (${steps.size} مرحله) ✓")
                }
            } else {
                reportCommandOutcome(false)
                deviceFxLoopActive = false
                _lampState.value = EffectPlaybackTimeline.lampStateForBits(0)
                _uiState.update {
                    it.copy(
                        activeEffectName = null,
                        builder = it.builder.copy(isPreviewing = false),
                        lastCommandLog = "ارسال $displayLabel (${steps.size} مرحله) ✗",
                        snackbarMessage = "خطا در ارسال افکت به کیت"
                    )
                }
            }
        }
    }

    private fun startEffectPreviewLoop(
        steps: List<EffectStep>,
        speedMultiplier: Float,
        originElapsedMs: Long,
        anchorToFirstStep: Boolean = false
    ) {
        effectJob?.cancel()
        val timeline = EffectPlaybackTimeline.compile(steps, speedMultiplier)

        // Drive both the status chips and the 3D showroom from _lampState (single source of truth)
        // so the WebView never runs a separate out-of-phase JS timer loop.
        _activeEffectPattern.value = null

        if (timeline.isConstant) {
            _lampState.value = EffectPlaybackTimeline.lampStateForBits(timeline.stateBits[0])
            effectJob = null
            return
        }

        val cycleMs = timeline.cycleMs
        val stateBits = timeline.stateBits
        val endOffsets = timeline.endOffsetsMs
        val count = stateBits.size

        if (anchorToFirstStep) {
            _lampState.value = EffectPlaybackTimeline.lampStateForBits(stateBits[0])
        }

        effectJob = viewModelScope.launch(Dispatchers.Main.immediate, start = CoroutineStart.UNDISPATCHED) {
            var index: Int
            var cycleBaseMs: Long
            var lastEmittedBits: Int

            if (anchorToFirstStep) {
                index = 0
                cycleBaseMs = originElapsedMs
                lastEmittedBits = stateBits[0]
                val firstWait = (cycleBaseMs + endOffsets[0] - SystemClock.elapsedRealtime()).coerceAtLeast(1L)
                delay(firstWait)
            } else {
                val now = SystemClock.elapsedRealtime()
                val elapsed = (now - originElapsedMs).coerceAtLeast(0L)
                val cycleNumber = elapsed / cycleMs
                val posInCycle = elapsed - cycleNumber * cycleMs
                cycleBaseMs = originElapsedMs + cycleNumber * cycleMs
                index = timeline.findSegmentIndex(posInCycle)
                val bits = stateBits[index]
                _lampState.value = EffectPlaybackTimeline.lampStateForBits(bits)
                lastEmittedBits = bits
                val waitMs = (cycleBaseMs + endOffsets[index] - now).coerceAtLeast(1L)
                delay(waitMs)
            }

            while (isActive) {
                val now = SystemClock.elapsedRealtime()
                var deadline = cycleBaseMs + endOffsets[index]
                if (now >= deadline) {
                    if (now - cycleBaseMs >= cycleMs * 2L) {
                        val totalElapsed = (now - originElapsedMs).coerceAtLeast(0L)
                        val cycleNumber = totalElapsed / cycleMs
                        val posInCycle = totalElapsed - cycleNumber * cycleMs
                        cycleBaseMs = originElapsedMs + cycleNumber * cycleMs
                        index = timeline.findSegmentIndex(posInCycle)
                        deadline = cycleBaseMs + endOffsets[index]
                    } else {
                        while (now >= deadline) {
                            index++
                            if (index >= count) {
                                index = 0
                                cycleBaseMs += cycleMs
                            }
                            deadline = cycleBaseMs + endOffsets[index]
                        }
                    }
                    val bits = stateBits[index]
                    if (bits != lastEmittedBits) {
                        _lampState.value = EffectPlaybackTimeline.lampStateForBits(bits)
                        lastEmittedBits = bits
                    }
                }
                delay((deadline - now).coerceAtLeast(1L))
            }
        }
    }

    fun stopAllOutputs(sendToDevice: Boolean = true) {
        effectSessionId++
        composerPlayJob?.cancel()
        composerPlayJob = null
        effectJob?.cancel()
        effectJob = null
        _activeEffectPattern.value = null
        speedSyncJob?.cancel()
        effectCommandJob?.cancel()
        isMusicSessionActive.value = false
        cancelMusicSendJob()
        musicEngine.pause()
        composerRestartJob?.cancel()
        builderPreviewRestartJob?.cancel()
        deviceFxLoopActive = false
        _lampState.value = LampVisualState(lamp0On = false, lamp1On = false)
        _uiState.update {
            it.copy(
                activeEffectName = null,
                builder = it.builder.copy(
                    isPreviewing = false,
                    statusMessage = if (it.builder.statusMessage == PREVIEW_EDIT_LOCK_MSG) null else it.builder.statusMessage
                ),
                pendingMusicConflict = null
            )
        }
        viewModelScope.launch { settingsRepo.setLastActiveEffectName(null) }
        if (sendToDevice) {
            val s = _uiState.value
            effectCommandJob = viewModelScope.launch(Dispatchers.IO) {
                val ok = espClient.stop(s.settings.deviceIp, s.settings.bindWifi, s.demoMode)
                reportCommandOutcome(ok)
                _uiState.update {
                    it.copy(lastCommandLog = if (ok) "توقف کامل خروجی (/stop) ✓" else "خطا در توقف خروجی (/stop) ✗")
                }
            }
        }
    }

    fun toggleManualChannel(channel: Int) {
        val chLabel = if (channel == 0) _uiState.value.settings.channel0Name else _uiState.value.settings.channel1Name
        requestMusicConflictOrRun(
            actionLabel = "کنترل دستی $chLabel",
            action = MusicConflictAction.ToggleManualChannel(channel)
        ) {
            performToggleManualChannel(channel)
        }
    }

    private fun performToggleManualChannel(channel: Int, settledFromMusic: Boolean = false) {
        val wasFxActive = settledFromMusic || deviceFxLoopActive || _uiState.value.activeEffectName != null
        effectSessionId++
        composerPlayJob?.cancel()
        composerPlayJob = null
        effectJob?.cancel()
        effectJob = null
        _activeEffectPattern.value = null
        speedSyncJob?.cancel()
        effectCommandJob?.cancel()
        isMusicSessionActive.value = false
        cancelMusicSendJob()
        musicEngine.pause()

        val curr = _lampState.value
        val new0 = if (channel == 0) !curr.lamp0On else curr.lamp0On
        val new1 = if (channel == 1) !curr.lamp1On else curr.lamp1On
        _lampState.value = LampVisualState(lamp0On = new0, lamp1On = new1)
        _uiState.update {
            it.copy(
                activeEffectName = null,
                builder = it.builder.copy(isPreviewing = false),
                pendingMusicConflict = null
            )
        }

        val s = _uiState.value
        if (wasFxActive) {
            effectCommandJob = viewModelScope.launch(Dispatchers.IO) {
                if (settledFromMusic && !s.demoMode) {
                    delay(80L)
                }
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
                        val swap = s.settings.swapChannels
                        val c0 = if (if (swap) new1 else new0) 1 else 0
                        val c1 = if (if (swap) new0 else new1) 1 else 0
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
                            val activeChannel = mapHardwareChannel(if (new0) 0 else 1, swap)
                            espClient.setChannel(s.settings.deviceIp, activeChannel, true, s.settings.bindWifi, s.demoMode)
                        }
                    }
                }
                reportCommandOutcome(ok, if (ok) espClient.lastCommandLatencyMs else null)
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
        requestMusicConflictOrRun(
            actionLabel = "روشن کردن هر دو کانال",
            action = MusicConflictAction.ToggleBothManual
        ) {
            performToggleBothManual()
        }
    }

    private fun performToggleBothManual(settledFromMusic: Boolean = false) {
        val wasEffectActive = settledFromMusic || deviceFxLoopActive || _uiState.value.activeEffectName != null
        effectSessionId++
        composerPlayJob?.cancel()
        composerPlayJob = null
        effectJob?.cancel()
        effectJob = null
        _activeEffectPattern.value = null
        speedSyncJob?.cancel()
        effectCommandJob?.cancel()
        isMusicSessionActive.value = false
        cancelMusicSendJob()
        musicEngine.pause()

        val curr = _lampState.value
        val bothOn = !(curr.lamp0On && curr.lamp1On)
        deviceFxLoopActive = bothOn
        _lampState.value = LampVisualState(lamp0On = bothOn, lamp1On = bothOn)
        _uiState.update {
            it.copy(
                activeEffectName = null,
                builder = it.builder.copy(isPreviewing = false),
                pendingMusicConflict = null
            )
        }
        val s = _uiState.value
        effectCommandJob = viewModelScope.launch(Dispatchers.IO) {
            if (settledFromMusic && !s.demoMode) {
                delay(80L)
            }
            val ok = espClient.setBothChannels(
                ip = s.settings.deviceIp,
                on = bothOn,
                bindWifi = s.settings.bindWifi,
                demoMode = s.demoMode,
                stopActiveEffectFirst = wasEffectActive
            )
            reportCommandOutcome(ok, if (ok) espClient.lastCommandLatencyMs else null)
            _uiState.update {
                it.copy(lastCommandLog = "هر دو کانال: ${if (bothOn) "روشن" else "خاموش"}" + if (ok) " ✓" else " ✗")
            }
        }
    }

    private fun sendChannelToDevice(channel: Int, on: Boolean) {
        val s = _uiState.value
        val hwChannel = mapHardwareChannel(channel, s.settings.swapChannels)
        effectCommandJob = viewModelScope.launch(Dispatchers.IO) {
            val ok = espClient.setChannel(s.settings.deviceIp, hwChannel, on, s.settings.bindWifi, s.demoMode)
            reportCommandOutcome(ok, if (ok) espClient.lastCommandLatencyMs else null)
            _uiState.update {
                it.copy(lastCommandLog = "کانال ${channel + 1}: ${if (on) "روشن" else "خاموش"}" + if (ok) " ✓" else " ✗")
            }
        }
    }

    private fun speedForEffect(effect: LightEffect, isPreview: Boolean = false): Float {
        if (isPreview || effect.name == "__composer__" || effect.name == "__handshake__") {
            return 1.0f
        }
        val globalSpeed = _uiState.value.settings.speedMultiplier.coerceIn(0.25f, 3.0f)
        val perEffectSpeed = (_uiState.value.settings.effectSpeeds[effect.id] ?: 1.0f).coerceIn(0.25f, 3.0f)
        return (globalSpeed * perEffectSpeed).coerceIn(0.25f, 3.0f)
    }

    fun setSpeedMultiplier(speed: Float) {
        val clamped = speed.coerceIn(0.25f, 3.0f)
        _uiState.update { state ->
            state.copy(settings = state.settings.copy(speedMultiplier = clamped))
        }
        speedSyncJob?.cancel()
        speedSyncJob = viewModelScope.launch(Dispatchers.IO) {
            delay(80L)
            settingsRepo.setSpeedMultiplier(clamped)
            val s = _uiState.value
            val activeName = s.activeEffectName
            if (activeName == null ||
                activeName == "__preview__" ||
                activeName == "__handshake__" ||
                activeName == "__composer__" ||
                s.builder.isPreviewing
            ) {
                return@launch
            }
            val activeEffect = (PresetEffects.builtIn + s.customEffects)
                .firstOrNull { it.name == activeName } ?: return@launch
            val effectiveSpeed = speedForEffect(activeEffect, isPreview = false)
            syncActiveEffectSpeed(
                effect = activeEffect,
                effectiveSpeed = effectiveSpeed,
                demoLog = "سرعت اجرا روی ${EffectSequenceItem.formatSpeedLabel(clamped)} تنظیم شد ✓",
                onlineLog = "سرعت اجرا روی کیت به‌روز شد (${EffectSequenceItem.formatSpeedLabel(clamped)}) ✓"
            )
        }
    }

    fun setEffectSpeed(effect: LightEffect, speed: Float) {
        val clamped = speed.coerceIn(0.25f, 3.0f)
        _uiState.update { state ->
            val updated = state.settings.effectSpeeds.toMutableMap()
            if (kotlin.math.abs(clamped - 1.0f) < 0.01f) {
                updated.remove(effect.id)
            } else {
                updated[effect.id] = clamped
            }
            state.copy(settings = state.settings.copy(effectSpeeds = updated.toMap()))
        }
        speedSyncJob?.cancel()
        speedSyncJob = viewModelScope.launch(Dispatchers.IO) {
            delay(80L)
            settingsRepo.setEffectSpeed(effect.id, clamped)
            val s = _uiState.value
            val isThisEffectActive = s.activeEffectName == effect.name && !s.builder.isPreviewing
            if (!isThisEffectActive) return@launch

            val effectiveSpeed = speedForEffect(effect, isPreview = false)
            syncActiveEffectSpeed(
                effect = effect,
                effectiveSpeed = effectiveSpeed,
                demoLog = "سرعت «${effect.name}» روی ${EffectSequenceItem.formatSpeedLabel(clamped)} تنظیم شد ✓",
                onlineLog = "سرعت «${effect.name}» روی کیت به‌روز شد (${EffectSequenceItem.formatSpeedLabel(clamped)}) ✓"
            )
        }
    }

    private suspend fun syncActiveEffectSpeed(
        effect: LightEffect,
        effectiveSpeed: Float,
        demoLog: String,
        onlineLog: String
    ) {
        val s = _uiState.value
        val steps = effect.steps.ifEmpty { listOf(EffectStep(true, true, 500)) }
        if (s.demoMode) {
            withContext(Dispatchers.Main.immediate) {
                startEffectPreviewLoop(steps, effectiveSpeed, SystemClock.elapsedRealtime())
            }
            _uiState.update { it.copy(lastCommandLog = demoLog) }
        } else {
            effectCommandJob?.cancel()
            val sessionId = ++effectSessionId
            val csv = withContext(Dispatchers.IO) {
                EffectPlaybackTimeline.encodeStepsToCsv(steps, effectiveSpeed, swapChannels = s.settings.swapChannels)
            }
            if (deviceFxLoopActive) {
                delay(70L)
                if (sessionId != effectSessionId) return
            }
            var result = espClient.sendEffectCsvWithTiming(
                s.settings.deviceIp,
                csv,
                s.settings.bindWifi,
                false,
                connectTimeoutMs = 650,
                readTimeoutMs = 750
            )
            if (!result.ok && sessionId == effectSessionId) {
                delay(120L)
                result = espClient.sendEffectCsvWithTiming(
                    s.settings.deviceIp,
                    csv,
                    s.settings.bindWifi,
                    false,
                    connectTimeoutMs = 750,
                    readTimeoutMs = 850
                )
            }
            if (sessionId == effectSessionId) {
                reportCommandOutcome(result.ok, if (result.ok) espClient.lastCommandLatencyMs else null)
                if (result.ok) {
                    deviceFxLoopActive = true
                    withContext(Dispatchers.Main.immediate) {
                        if (sessionId == effectSessionId) {
                            startEffectPreviewLoop(steps, effectiveSpeed, result.estimatedDeviceStartMs)
                        }
                    }
                    _uiState.update { it.copy(lastCommandLog = onlineLog) }
                } else {
                    _uiState.update {
                        it.copy(lastCommandLog = "خطا در ارسال سرعت جدید به کیت ✗")
                    }
                }
            }
        }
    }

    // --- Effect Composer (Select Effect + Repeat Count) ---

    private fun scheduleComposerRestart() {
        composerRestartJob?.cancel()
        composerRestartJob = viewModelScope.launch {
            delay(130L)
            if (_uiState.value.activeEffectName == "__composer__") {
                if (_uiState.value.composerItems.isEmpty()) {
                    stopAllOutputs(sendToDevice = true)
                } else {
                    restartComposerPlayback()
                }
            }
        }
    }

    private fun scheduleBuilderPreviewRestart() {
        if (!_uiState.value.builder.isPreviewing) return
        builderPreviewRestartJob?.cancel()
        builderPreviewRestartJob = viewModelScope.launch {
            delay(130L)
            val state = _uiState.value
            if (state.builder.isPreviewing && state.builder.steps.isNotEmpty()) {
                runEffect(
                    LightEffect(name = "__preview__", steps = state.builder.steps),
                    isPreview = true
                )
            }
        }
    }

    fun addComposerItem(effect: LightEffect, repeatCount: Int) {
        val newItem = EffectSequenceItem(
            uid = composerSeqId++,
            effect = effect,
            repeatCount = repeatCount.coerceIn(1, 20),
            speedMultiplier = (_uiState.value.settings.effectSpeeds[effect.id] ?: 1.0f).coerceIn(0.5f, 2.0f)
        )
        _uiState.update { state ->
            state.copy(composerItems = state.composerItems + newItem)
        }
        if (_uiState.value.activeEffectName == "__composer__") {
            scheduleComposerRestart()
        }
    }

    fun updateComposerItemRepeat(uid: Long, delta: Int) {
        _uiState.update { state ->
            val updated = state.composerItems.map { item ->
                if (item.uid == uid) {
                    item.copy(repeatCount = (item.safeRepeat + delta).coerceIn(1, 20))
                } else item
            }
            state.copy(composerItems = updated)
        }
        if (_uiState.value.activeEffectName == "__composer__") {
            scheduleComposerRestart()
        }
    }

    fun cycleComposerItemSpeed(uid: Long) {
        _uiState.update { state ->
            val updated = state.composerItems.map { item ->
                if (item.uid == uid) {
                    item.copy(speedMultiplier = EffectSequenceItem.nextSpeed(item.safeSpeed))
                } else item
            }
            state.copy(composerItems = updated)
        }
        if (_uiState.value.activeEffectName == "__composer__") {
            scheduleComposerRestart()
        }
    }

    fun moveComposerItem(index: Int, delta: Int) {
        val list = _uiState.value.composerItems
        val target = index + delta
        if (index !in list.indices || target !in list.indices) return
        val mutable = list.toMutableList()
        val item = mutable.removeAt(index)
        mutable.add(target, item)
        _uiState.update { it.copy(composerItems = mutable) }
        if (_uiState.value.activeEffectName == "__composer__") {
            scheduleComposerRestart()
        }
    }

    fun removeComposerItem(uid: Long) {
        _uiState.update { state ->
            state.copy(composerItems = state.composerItems.filterNot { it.uid == uid })
        }
        if (_uiState.value.activeEffectName == "__composer__") {
            if (_uiState.value.composerItems.isEmpty()) {
                stopAllOutputs(sendToDevice = true)
            } else {
                scheduleComposerRestart()
            }
        }
    }

    fun clearComposer() {
        _uiState.update { it.copy(composerItems = emptyList()) }
        if (_uiState.value.activeEffectName == "__composer__") {
            stopAllOutputs(sendToDevice = true)
        }
    }

    fun toggleRunComposer() {
        if (_uiState.value.activeEffectName == "__composer__") {
            stopAllOutputs(sendToDevice = true)
            return
        }
        if (_uiState.value.composerItems.isEmpty()) return
        requestMusicConflictOrRun(
            actionLabel = "افکت ترکیبی",
            action = MusicConflictAction.ToggleComposer
        ) {
            restartComposerPlayback()
        }
    }

    private fun restartComposerPlayback(settledFromMusic: Boolean = false) {
        val items = _uiState.value.composerItems
        if (items.isEmpty()) return

        var totalStepCount = 0
        for (item in items) {
            totalStepCount += item.effect.steps.size * item.safeRepeat
            if (totalStepCount > 72) break
        }

        val wasMusicSession = isMusicSessionActive.value
        val wasMusicActive = settledFromMusic || musicEngine.state.value.isPlaying
        val hadActiveLoop = deviceFxLoopActive || wasMusicActive

        if (totalStepCount <= 72) {
            val flattened = ArrayList<EffectStep>(totalStepCount.coerceAtLeast(1))
            for (item in items) {
                val steps = item.scaledSteps
                repeat(item.safeRepeat) {
                    flattened.addAll(steps)
                }
            }
            runEffect(
                LightEffect(name = "__composer__", steps = flattened),
                isPreview = false,
                settledFromMusic = hadActiveLoop
            )
            return
        }

        isMusicSessionActive.value = false
        if (wasMusicActive || wasMusicSession) {
            musicEngine.pause()
            cancelMusicSendJob()
        }
        speedSyncJob?.cancel()
        composerPlayJob?.cancel()
        effectJob?.cancel()
        effectJob = null
        _activeEffectPattern.value = null
        effectCommandJob?.cancel()
        val sessionId = ++effectSessionId
        val appliedSpeed = 1.0f

        _uiState.update {
            it.copy(
                activeEffectName = "__composer__",
                builder = it.builder.copy(isPreviewing = false),
                pendingMusicConflict = null
            )
        }

        composerPlayJob = viewModelScope.launch(Dispatchers.Default) {
            // For very large sequences (>72 steps), stream each segment cleanly to stay well within ESP-07 HTTP GET limits.
            if (hadActiveLoop && !_uiState.value.demoMode) {
                delay(80L)
            }
            var idx = 0
            while (isActive && sessionId == effectSessionId) {
                val item = items[idx % items.size]
                val steps = item.scaledSteps.ifEmpty { listOf(EffectStep(true, true, 500)) }
                val s = _uiState.value.settings
                val demo = _uiState.value.demoMode
                val originMs = if (demo) {
                    deviceFxLoopActive = true
                    SystemClock.elapsedRealtime()
                } else {
                    val res = withContext(Dispatchers.IO) {
                        val csv = EffectPlaybackTimeline.encodeStepsToCsv(
                            steps = steps,
                            speedMultiplier = appliedSpeed,
                            swapChannels = s.swapChannels
                        )
                        espClient.sendEffectCsvWithTiming(s.deviceIp, csv, s.bindWifi, false)
                    }
                    if (sessionId != effectSessionId) break
                    if (!res.ok) {
                        reportCommandOutcome(false)
                        deviceFxLoopActive = false
                        _lampState.value = EffectPlaybackTimeline.lampStateForBits(0)
                        _uiState.update {
                            it.copy(
                                activeEffectName = null,
                                lastCommandLog = "ارسال افکت ترکیبی ✗",
                                snackbarMessage = "خطا در ارسال افکت ترکیبی به کیت"
                            )
                        }
                        break
                    }
                    reportCommandOutcome(true, espClient.lastCommandLatencyMs)
                    deviceFxLoopActive = true
                    res.estimatedDeviceStartMs
                }

                _uiState.update {
                    val speedSuffix = if (kotlin.math.abs(item.safeSpeed - 1f) < 0.01f) ""
                    else " · ${EffectSequenceItem.formatSpeedLabel(item.safeSpeed)}"
                    it.copy(lastCommandLog = "اجرای ترکیبی: ${item.effect.name} (${item.safeRepeat}×$speedSuffix) ✓")
                }
                withContext(Dispatchers.Main.immediate) {
                    if (sessionId == effectSessionId) {
                        startEffectPreviewLoop(steps, appliedSpeed, originMs, anchorToFirstStep = demo)
                    }
                }

                val segmentCycleMs = EffectPlaybackTimeline.compile(steps, appliedSpeed).cycleMs
                val segmentMs = (segmentCycleMs * item.safeRepeat).coerceAtLeast(40L)
                val elapsed = (SystemClock.elapsedRealtime() - originMs).coerceAtLeast(0L)
                delay((segmentMs - elapsed).coerceAtLeast(20L))
                idx++
            }
        }
    }

    fun saveComposerAsCustomEffect(name: String): Boolean {
        val clean = name.trim()
        val state = _uiState.value
        if (clean.isEmpty() || state.composerItems.isEmpty()) return false
        val duplicatePreset = PresetEffects.builtIn.any { it.name == clean }
        val duplicateCustom = state.customEffects.any { it.name == clean }
        if (duplicatePreset || duplicateCustom) return false

        val itemsSnapshot = state.composerItems
        viewModelScope.launch(Dispatchers.Default) {
            val combinedSteps = itemsSnapshot.flatMap { item ->
                val steps = item.scaledSteps
                List(item.safeRepeat) { steps }.flatten()
            }
            effectsRepo.saveEffect(
                LightEffect(
                    name = clean,
                    steps = combinedSteps,
                    isPreset = false,
                    category = "ساخته شده"
                )
            )
            _uiState.update {
                it.copy(snackbarMessage = "افکت ترکیبی «$clean» ذخیره شد")
            }
        }
        return true
    }

    // --- Custom Effect Builder ---

    fun setBuilderSubTab(subTab: BuilderSubTab) {
        _uiState.update { it.copy(builder = it.builder.copy(subTab = subTab)) }
    }

    fun notifyBuilderPreviewLocked() {
        _uiState.update { state ->
            state.copy(
                builder = state.builder.copy(statusMessage = PREVIEW_EDIT_LOCK_MSG),
                snackbarMessage = PREVIEW_EDIT_LOCK_MSG
            )
        }
    }

    fun setBuilderName(name: String) {
        if (_uiState.value.builder.isPreviewing) {
            notifyBuilderPreviewLocked()
            return
        }
        _uiState.update { it.copy(builder = it.builder.copy(effectName = name, statusMessage = null)) }
    }

    fun toggleBuilderStepChannel(index: Int, channel: Int) {
        if (_uiState.value.builder.isPreviewing) {
            notifyBuilderPreviewLocked()
            return
        }
        _uiState.update { state ->
            val steps = state.builder.steps.toMutableList()
            if (index in steps.indices) {
                val old = steps[index]
                steps[index] = if (channel == 0) old.copy(ch0 = !old.ch0) else old.copy(ch1 = !old.ch1)
            }
            state.copy(builder = state.builder.copy(steps = steps, statusMessage = null))
        }
        scheduleBuilderPreviewRestart()
    }

    fun updateBuilderStepDuration(index: Int, durationMs: Int) {
        if (_uiState.value.builder.isPreviewing) {
            notifyBuilderPreviewLocked()
            return
        }
        _uiState.update { state ->
            val steps = state.builder.steps.toMutableList()
            if (index in steps.indices) {
                steps[index] = steps[index].copy(durationMs = durationMs.coerceIn(20, 10000))
            }
            state.copy(builder = state.builder.copy(steps = steps))
        }
        scheduleBuilderPreviewRestart()
    }

    fun addBuilderStep() {
        if (_uiState.value.builder.isPreviewing) {
            notifyBuilderPreviewLocked()
            return
        }
        _uiState.update { state ->
            val last = state.builder.steps.lastOrNull() ?: EffectStep(true, false, 300)
            val newStep = EffectStep(ch0 = !last.ch0, ch1 = !last.ch1, durationMs = 400)
            state.copy(builder = state.builder.copy(steps = state.builder.steps + newStep))
        }
        scheduleBuilderPreviewRestart()
    }

    fun duplicateBuilderStep(index: Int) {
        if (_uiState.value.builder.isPreviewing) {
            notifyBuilderPreviewLocked()
            return
        }
        _uiState.update { state ->
            val steps = state.builder.steps.toMutableList()
            if (index in steps.indices && steps.size < 40) {
                steps.add(index + 1, steps[index].copy())
            }
            state.copy(builder = state.builder.copy(steps = steps))
        }
        scheduleBuilderPreviewRestart()
    }

    fun removeBuilderStep(index: Int) {
        if (_uiState.value.builder.isPreviewing) {
            notifyBuilderPreviewLocked()
            return
        }
        _uiState.update { state ->
            if (state.builder.steps.size <= 1) return@update state
            val steps = state.builder.steps.toMutableList()
            if (index in steps.indices) steps.removeAt(index)
            state.copy(builder = state.builder.copy(steps = steps))
        }
        scheduleBuilderPreviewRestart()
    }

    fun clearBuilderSteps() {
        if (_uiState.value.builder.isPreviewing) {
            notifyBuilderPreviewLocked()
            return
        }
        builderPreviewRestartJob?.cancel()
        if (_uiState.value.builder.isPreviewing) {
            stopAllOutputs(sendToDevice = true)
        }
        _uiState.update { state ->
            state.copy(
                builder = state.builder.copy(
                    steps = emptyList(),
                    isPreviewing = false,
                    statusMessage = null
                )
            )
        }
    }

    fun loadEffectIntoBuilder(effect: LightEffect) {
        if (_uiState.value.builder.isPreviewing) {
            notifyBuilderPreviewLocked()
            return
        }
        if (_uiState.value.activeEffectName == effect.name && !_uiState.value.builder.isPreviewing) {
            _uiState.update { it.copy(snackbarMessage = "اول افکت را متوقف کنید") }
            return
        }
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
            if (steps.isEmpty()) return
            requestMusicConflictOrRun(
                actionLabel = "پیش‌نمایش سازنده",
                action = MusicConflictAction.ToggleBuilderPreview
            ) {
                runEffect(
                    LightEffect(name = "__preview__", steps = _uiState.value.builder.steps),
                    isPreview = true
                )
            }
        }
    }

    fun saveBuilderEffect() {
        val state = _uiState.value
        if (state.builder.steps.isEmpty()) return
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
            settingsRepo.removeEffectSpeed(effect.id)
            _uiState.update { state ->
                state.copy(
                    settings = state.settings.copy(
                        effectSpeeds = state.settings.effectSpeeds - effect.id
                    ),
                    snackbarMessage = "افکت «${effect.name}» حذف شد"
                )
            }
        }
    }

    // --- Music Sync ---

    private fun handleMusicLamps(c0: Boolean, c1: Boolean) {
        _activeEffectPattern.value = null
        _lampState.value = LampVisualState(lamp0On = c0, lamp1On = c1)
        if (!c0 && !c1 && !musicEngine.state.value.isPlaying) {
            musicLightQueue.pauseAndTurnOff(sendStopCommand = true)
        } else {
            musicLightQueue.submit(c0, c1)
        }
    }

    fun createPlaylist(name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            val newId = playlistRepo.createPlaylist(clean)
            savedStateHandle[KEY_ACTIVE_PLAYLIST_ID] = newId
            isMusicSessionActive.value = false
            cancelMusicSendJob()
            musicEngine.stop()
            _uiState.update {
                it.copy(
                    activePlaylistId = newId,
                    playlist = emptyList(),
                    activeTrackIndex = -1,
                    searchQuery = "",
                    pendingMusicConflict = null,
                    snackbarMessage = "پلی‌لیست «$clean» ساخته شد"
                )
            }
        }
    }

    fun selectPlaylist(playlistId: Long) {
        val target = _uiState.value.playlists.firstOrNull { it.id == playlistId } ?: return
        if (_uiState.value.activePlaylistId == playlistId) return
        savedStateHandle[KEY_ACTIVE_PLAYLIST_ID] = playlistId
        isMusicSessionActive.value = false
        cancelMusicSendJob()
        musicEngine.stop()
        _uiState.update {
            it.copy(
                activePlaylistId = playlistId,
                playlist = target.tracks,
                activeTrackIndex = -1,
                searchQuery = "",
                pendingMusicConflict = null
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
            isMusicSessionActive.value = false
            cancelMusicSendJob()
            musicEngine.stop()
        }
        savedStateHandle[KEY_ACTIVE_PLAYLIST_ID] = -1L
        viewModelScope.launch {
            playlistRepo.deletePlaylist(playlistId)
            _uiState.update {
                it.copy(
                    activePlaylistId = -1L,
                    playlist = it.demoTracks,
                    activeTrackIndex = -1,
                    pendingMusicConflict = null,
                    snackbarMessage = "پلی‌لیست حذف شد"
                )
            }
        }
    }

    private suspend fun ensureTargetUserPlaylistId(suggestedName: String = "پلی‌لیست من"): Long {
        val curr = _uiState.value
        if (curr.activePlaylistId > 0L) return curr.activePlaylistId
        val existingUser = curr.playlists.firstOrNull { !it.isDemoPlaylist && it.id > 0L }
            ?: playlistRepo.getAllPlaylistsOnce().firstOrNull { !it.isDemoPlaylist && it.id > 0L }
        if (existingUser != null) {
            return existingUser.id
        }
        return playlistRepo.createPlaylist(suggestedName)
    }

    fun loadPickedAudioFiles(uris: List<Uri>) {
        if (uris.isEmpty()) return
        enterMusicSection()
        viewModelScope.launch(Dispatchers.IO) {
            val previousPlaylistId = _uiState.value.activePlaylistId
            val targetId = ensureTargetUserPlaylistId("پلی‌لیست من")
            val pairs = uris.mapIndexed { idx, uri ->
                val rawName = (queryFileName(appContext, uri) ?: "آهنگ ${idx + 1}")
                    .substringAfterLast('/')
                    .substringAfterLast(':')
                    .trim()
                val title = rawName.substringBeforeLast('.').ifBlank { rawName.ifBlank { "آهنگ ${idx + 1}" } }
                uri.toString() to title
            }.sortedBy { it.second }
            playlistRepo.addTracks(targetId, pairs)
            val savedLists = playlistRepo.getAllPlaylistsOnce()
            val queuedItems = pairs.mapIndexed { idx, (uriStr, title) ->
                AudioTrackItem(
                    id = "pending_${System.currentTimeMillis()}_$idx",
                    title = title,
                    uri = Uri.parse(uriStr),
                    isBuiltInDemo = false
                )
            }
            analysisQueue.enqueue(queuedItems, prioritizeFirst = true)
            savedStateHandle[KEY_ACTIVE_PLAYLIST_ID] = targetId
            savedStateHandle[KEY_ACTIVE_TAB] = MainTab.MUSIC.name
            withContext(Dispatchers.Main) {
                if (previousPlaylistId != targetId && (isMusicSessionActive.value || musicEngine.state.value.isPlaying)) {
                    isMusicSessionActive.value = false
                    cancelMusicSendJob()
                    musicEngine.stop()
                }
                _uiState.update { state ->
                    val merged = buildAllPlaylists(state.demoTracks, savedLists)
                    val targetTracks = merged.firstOrNull { it.id == targetId }?.tracks ?: state.playlist
                    val safeIndex = if (previousPlaylistId == targetId && state.activeTrackIndex in targetTracks.indices) {
                        state.activeTrackIndex
                    } else {
                        -1
                    }
                    val nextDest = if (state.destination == AppDestination.MAIN || state.settings.onboardingDone) {
                        savedStateHandle[KEY_IN_MAIN] = true
                        AppDestination.MAIN
                    } else {
                        state.destination
                    }
                    state.copy(
                        destination = nextDest,
                        activeTab = MainTab.MUSIC,
                        playlists = merged,
                        activePlaylistId = targetId,
                        playlist = targetTracks,
                        activeTrackIndex = safeIndex,
                        searchQuery = "",
                        pendingMusicConflict = null,
                        snackbarMessage = "${pairs.size} آهنگ اضافه شد — تحلیل ریتم در پس‌زمینه شروع شد"
                    )
                }
            }
        }
    }

    private fun scanAudioFilesInFolder(treeUri: Uri): Pair<String, List<Pair<String, String>>> {
        val audioExts = setOf(
            "mp3", "m4a", "aac", "wav", "ogg", "oga", "opus",
            "flac", "weba", "wma", "amr", "aiff", "aif", "mka", "3gp"
        )
        val audioMimes = setOf("application/ogg", "application/x-flac")
        val found = mutableListOf<Pair<String, String>>()
        val seenUris = HashSet<String>()
        var folderTitle = "آهنگ‌های پوشه"

        if (treeUri.scheme == "file") {
            val rootPath = treeUri.path
            if (!rootPath.isNullOrBlank()) {
                val rootDir = File(rootPath)
                if (rootDir.exists() && rootDir.isDirectory) {
                    folderTitle = rootDir.name.ifBlank { "آهنگ‌های پوشه" }
                    val queue = ArrayDeque<File>()
                    val visited = HashSet<String>()
                    queue.addLast(rootDir)
                    while (queue.isNotEmpty() && visited.size < 500 && found.size < 5000) {
                        val dir = queue.removeFirst()
                        val canonical = runCatching { dir.canonicalPath }.getOrDefault(dir.absolutePath)
                        if (!visited.add(canonical)) continue
                        val children = dir.listFiles() ?: continue
                        for (child in children) {
                            if (child.isDirectory) {
                                queue.addLast(child)
                            } else if (child.isFile) {
                                val ext = child.extension.lowercase()
                                if (ext in audioExts) {
                                    val uriStr = Uri.fromFile(child).toString()
                                    if (seenUris.add(uriStr)) {
                                        val title = child.nameWithoutExtension.ifBlank { child.name }
                                        found.add(uriStr to title)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            return folderTitle to found.sortedBy { it.second }
        }

        runCatching {
            val rootDocId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }
                .getOrElse { DocumentsContract.getDocumentId(treeUri) }
            folderTitle = rootDocId.substringAfterLast('/').substringAfterLast(':').ifBlank { "آهنگ‌های پوشه" }
            val projection = arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE
            )
            val dirQueue = ArrayDeque<String>()
            val visitedDirs = HashSet<String>()
            dirQueue.addLast(rootDocId)

            while (dirQueue.isNotEmpty() && visitedDirs.size < 500 && found.size < 5000) {
                val currentDirId = dirQueue.removeFirst()
                if (!visitedDirs.add(currentDirId)) continue
                val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, currentDirId)
                appContext.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                    val idCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                    val nameCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                    val mimeCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                    if (idCol < 0) return@use
                    while (cursor.moveToNext() && found.size < 5000) {
                        val childId = cursor.getString(idCol) ?: continue
                        val rawName = if (nameCol >= 0) cursor.getString(nameCol) else null
                        val name = rawName?.takeIf { it.isNotBlank() }
                            ?: childId.substringAfterLast('/').substringAfterLast(':')
                        val mime = if (mimeCol >= 0) cursor.getString(mimeCol) ?: "" else ""
                        if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                            if (childId !in visitedDirs) {
                                dirQueue.addLast(childId)
                            }
                            continue
                        }
                        val ext = name.substringAfterLast('.', "").lowercase()
                        if (mime.startsWith("audio/") || mime in audioMimes || ext in audioExts) {
                            val fileUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, childId)
                            val uriStr = fileUri.toString()
                            if (seenUris.add(uriStr)) {
                                val title = name.substringBeforeLast('.').ifBlank { name }
                                found.add(uriStr to title)
                            }
                        }
                    }
                }
            }
        }
        return folderTitle to found.sortedBy { it.second }
    }

    fun loadPickedFolder(treeUri: Uri) {
        enterMusicSection()
        viewModelScope.launch(Dispatchers.IO) {
            val (folderTitle, sorted) = scanAudioFilesInFolder(treeUri)
            if (sorted.isEmpty()) {
                withContext(Dispatchers.Main) {
                    _uiState.update { state ->
                        val nextDest = if (state.destination == AppDestination.MAIN || state.settings.onboardingDone) {
                            savedStateHandle[KEY_IN_MAIN] = true
                            AppDestination.MAIN
                        } else {
                            state.destination
                        }
                        state.copy(
                            destination = nextDest,
                            activeTab = MainTab.MUSIC,
                            snackbarMessage = "آهنگی در این پوشه پیدا نشد"
                        )
                    }
                }
            } else {
                val previousPlaylistId = _uiState.value.activePlaylistId
                val targetId = ensureTargetUserPlaylistId(folderTitle)
                playlistRepo.addTracks(targetId, sorted)
                val savedLists = playlistRepo.getAllPlaylistsOnce()
                val queuedItems = sorted.mapIndexed { idx, (uriStr, title) ->
                    AudioTrackItem(
                        id = "pending_dir_${System.currentTimeMillis()}_$idx",
                        title = title,
                        uri = Uri.parse(uriStr),
                        isBuiltInDemo = false
                    )
                }
                analysisQueue.enqueue(queuedItems, prioritizeFirst = true)
                savedStateHandle[KEY_ACTIVE_PLAYLIST_ID] = targetId
                savedStateHandle[KEY_ACTIVE_TAB] = MainTab.MUSIC.name
                withContext(Dispatchers.Main) {
                    if (previousPlaylistId != targetId && (isMusicSessionActive.value || musicEngine.state.value.isPlaying)) {
                        isMusicSessionActive.value = false
                        cancelMusicSendJob()
                        musicEngine.stop()
                    }
                    _uiState.update { state ->
                        val merged = buildAllPlaylists(state.demoTracks, savedLists)
                        val targetTracks = merged.firstOrNull { it.id == targetId }?.tracks ?: state.playlist
                        val safeIndex = if (previousPlaylistId == targetId && state.activeTrackIndex in targetTracks.indices) {
                            state.activeTrackIndex
                        } else {
                            -1
                        }
                        val nextDest = if (state.destination == AppDestination.MAIN || state.settings.onboardingDone) {
                            savedStateHandle[KEY_IN_MAIN] = true
                            AppDestination.MAIN
                        } else {
                            state.destination
                        }
                        state.copy(
                            destination = nextDest,
                            activeTab = MainTab.MUSIC,
                            playlists = merged,
                            activePlaylistId = targetId,
                            playlist = targetTracks,
                            activeTrackIndex = safeIndex,
                            searchQuery = "",
                            pendingMusicConflict = null,
                            snackbarMessage = "${sorted.size} آهنگ از پوشه اضافه شد — تحلیل ریتم در پس‌زمینه شروع شد"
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
                isMusicSessionActive.value = false
                cancelMusicSendJob()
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
                    pendingMusicConflict = null,
                    snackbarMessage = "آهنگ «${track.title}» حذف شد"
                )
            }
            return
        }

        val rowId = track.id.toLongOrNull() ?: return
        if (state.activeTrackIndex == index) {
            isMusicSessionActive.value = false
            cancelMusicSendJob()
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
        isMusicSessionActive.value = false
        cancelMusicSendJob()
        musicEngine.stop()
        _uiState.update { it.copy(activeTrackIndex = -1, pendingMusicConflict = null) }
        viewModelScope.launch {
            playlistRepo.clearPlaylist(state.activePlaylistId)
            _uiState.update { it.copy(snackbarMessage = "آهنگ‌های پلی‌لیست پاک شدند") }
        }
    }

    fun restoreDemoPlaylist() {
        savedStateHandle[KEY_ACTIVE_PLAYLIST_ID] = -1L
        viewModelScope.launch {
            val demos = DemoBeatGenerator.ensureDemoTracks(appContext)
            isMusicSessionActive.value = false
            cancelMusicSendJob()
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
                    pendingMusicConflict = null,
                    snackbarMessage = "بیت‌های آزمایشی ریتم بازگردانی شد"
                )
            }
        }
    }

    private fun pickNextTrackIndex(forceShuffle: Boolean = false, wrapAtEnd: Boolean = false): Int? {
        val s = _uiState.value
        val list = s.playlist
        if (list.isEmpty()) return null
        val ms = s.settings.musicSettings
        return if ((forceShuffle || ms.shuffle) && list.size > 1) {
            var r: Int
            do { r = Random.nextInt(list.size) } while (r == s.activeTrackIndex)
            r
        } else {
            val candidate = s.activeTrackIndex + 1
            if (candidate >= list.size) {
                if (wrapAtEnd) 0 else null
            } else candidate
        }
    }

    fun playTrackAt(index: Int) {
        val list = _uiState.value.playlist
        if (index !in list.indices) return
        val trackTitle = list[index].title.trim()
        val label = if (trackTitle.isNotBlank()) "پخش آهنگ «$trackTitle»" else "پخش آهنگ"
        requestEffectConflictOrRun(
            requestedMusicLabel = label,
            action = MusicConflictAction.PlayTrack(index)
        ) {
            performPlayTrackAt(index)
        }
    }

    private fun performPlayTrackAt(index: Int, settledFromEffect: Boolean = false) {
        val list = _uiState.value.playlist
        if (index !in list.indices) return
        val hadActiveOutput = settledFromEffect ||
            deviceFxLoopActive ||
            _lampState.value.lamp0On ||
            _lampState.value.lamp1On
        effectSessionId++
        composerPlayJob?.cancel()
        composerPlayJob = null
        effectJob?.cancel()
        effectJob = null
        _activeEffectPattern.value = null
        effectCommandJob?.cancel()
        speedSyncJob?.cancel()
        musicLightQueue.resetSentCache()
        musicLightQueue.startSession()
        if (hadActiveOutput) {
            deviceFxLoopActive = false
            musicLightQueue.submit(false, false, force = true)
        }
        _uiState.update {
            it.copy(
                activeTrackIndex = index,
                activeEffectName = null,
                builder = it.builder.copy(isPreviewing = false),
                pendingMusicConflict = null
            )
        }
        hasPlayedInitialHandshake = true
        val track = list[index]
        val uriStr = track.uri.toString()
        val memCached = analysisCache.getMemoryCached(uriStr)
        isMusicSessionActive.value = true
        ensureMusicForegroundService(track.title)
        musicEngine.playTrack(track, preAnalyzedMap = memCached)
        if (memCached == null) {
            viewModelScope.launch(Dispatchers.IO) {
                val diskCached = analysisCache.load(uriStr)
                if (diskCached != null) {
                    withContext(Dispatchers.Main) {
                        musicEngine.attachAnalysisMapIfMatches(uriStr, diskCached)
                    }
                } else {
                    analysisQueue.prioritize(track)
                }
            }
        }
    }

    fun toggleMusicPlayPause() {
        val s = _uiState.value
        if (s.activeTrackIndex !in s.playlist.indices) {
            if (s.playlist.isNotEmpty()) playTrackAt(0)
            return
        }
        if (!musicEngine.state.value.isPlaying) {
            val trackTitle = s.playlist.getOrNull(s.activeTrackIndex)?.title?.trim().orEmpty()
            val label = if (trackTitle.isNotBlank()) "پخش آهنگ «$trackTitle»" else "ادامه پخش موزیک"
            requestEffectConflictOrRun(
                requestedMusicLabel = label,
                action = MusicConflictAction.ResumeMusic
            ) {
                performToggleMusicPlayPause()
            }
        } else {
            isMusicSessionActive.value = false
            cancelMusicSendJob(sendStopCommand = true)
            _uiState.update { it.copy(pendingMusicConflict = null) }
            musicEngine.togglePlayPause()
        }
    }

    private fun performToggleMusicPlayPause(settledFromEffect: Boolean = false) {
        val s = _uiState.value
        if (s.activeTrackIndex !in s.playlist.indices) {
            if (s.playlist.isNotEmpty()) performPlayTrackAt(0, settledFromEffect = settledFromEffect)
            return
        }
        val hadActiveOutput = settledFromEffect ||
            deviceFxLoopActive ||
            _lampState.value.lamp0On ||
            _lampState.value.lamp1On
        if (!musicEngine.state.value.isPlaying) {
            effectSessionId++
            composerPlayJob?.cancel()
            composerPlayJob = null
            effectJob?.cancel()
            effectJob = null
            _activeEffectPattern.value = null
            speedSyncJob?.cancel()
            effectCommandJob?.cancel()
            musicLightQueue.resetSentCache()
            musicLightQueue.startSession()
            if (hadActiveOutput) {
                deviceFxLoopActive = false
                musicLightQueue.submit(false, false, force = true)
            }
            _uiState.update {
                it.copy(
                    activeEffectName = null,
                    builder = it.builder.copy(isPreviewing = false),
                    pendingMusicConflict = null
                )
            }
            val trackTitle = s.playlist.getOrNull(s.activeTrackIndex)?.title
            isMusicSessionActive.value = true
            ensureMusicForegroundService(trackTitle)
        } else {
            isMusicSessionActive.value = false
            cancelMusicSendJob(sendStopCommand = true)
            _uiState.update { it.copy(pendingMusicConflict = null) }
        }
        musicEngine.togglePlayPause()
    }

    fun playNextTrack(autoAdvance: Boolean = false) {
        val s = _uiState.value
        val ms = s.settings.musicSettings
        if (autoAdvance && (ms.repeatOne || sessionRepeatOne) && s.activeTrackIndex in s.playlist.indices) {
            performPlayTrackAt(s.activeTrackIndex)
            return
        }
        val nextIndex = pickNextTrackIndex(wrapAtEnd = !autoAdvance)
        if (nextIndex == null) {
            if (autoAdvance) stopAllOutputs(sendToDevice = true)
            return
        }
        if (autoAdvance) {
            performPlayTrackAt(nextIndex)
        } else {
            playTrackAt(nextIndex)
        }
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
        if (_uiState.value.playlist.isEmpty()) return
        requestEffectConflictOrRun(
            requestedMusicLabel = "پخش همه‌ی آهنگ‌ها",
            action = MusicConflictAction.PlayAllFromStart
        ) {
            updateMusicSettings { it.copy(shuffle = false) }
            performPlayTrackAt(0)
        }
    }

    fun playShuffleStart() {
        if (_uiState.value.playlist.isEmpty()) return
        requestEffectConflictOrRun(
            requestedMusicLabel = "پخش تصادفی آهنگ‌ها",
            action = MusicConflictAction.PlayShuffleStart
        ) {
            updateMusicSettings { it.copy(shuffle = true) }
            val nextIdx = pickNextTrackIndex(forceShuffle = true) ?: return@requestEffectConflictOrRun
            performPlayTrackAt(nextIdx)
        }
    }

    fun seekMusicTo(posMs: Long) {
        musicEngine.seekTo(posMs)
    }

    fun setSearchQuery(q: String) {
        _uiState.update { it.copy(searchQuery = q) }
    }

    fun updateMusicSettings(transform: (MusicSettings) -> MusicSettings) {
        var updated = _uiState.value.settings.musicSettings
        _uiState.update { state ->
            updated = transform(state.settings.musicSettings)
            sessionRepeatOne = updated.repeatOne
            state.copy(settings = state.settings.copy(musicSettings = updated))
        }
        musicEngine.updateSettings(updated)
        viewModelScope.launch {
            settingsRepo.saveMusicSettings(updated.copy(repeatOne = false))
        }
    }

    fun setMusicBackgroundVideoEnabled(enabled: Boolean) {
        updateMusicSettings { it.copy(backgroundVideoEnabled = enabled) }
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

    fun clearWifiSaveState() {
        _uiState.update { it.copy(wifiSaveState = WifiSaveState.Idle) }
    }

    fun saveWifiApSettings(ssid: String, password: String, maxUsers: Int) {
        val cleanSsid = ssid.trim()
        val clampedMax = maxUsers.coerceIn(1, 8)
        val validationError = when {
            cleanSsid.isEmpty() -> "نام وای‌فای نمی‌تواند خالی باشد"
            cleanSsid.toByteArray(Charsets.UTF_8).size > 32 -> "نام وای‌فای نباید بیشتر از ۳۲ بایت باشد"
            password.isNotEmpty() && password.length < 8 -> "رمز عبور باید حداقل ۸ کاراکتر باشد یا کاملاً خالی بماند"
            password.toByteArray(Charsets.UTF_8).size > 63 -> "رمز عبور نباید بیشتر از ۶۳ بایت باشد"
            else -> null
        }
        if (validationError != null) {
            _uiState.update {
                it.copy(
                    wifiSaveState = WifiSaveState.Error(validationError),
                    snackbarMessage = validationError
                )
            }
            return
        }

        _uiState.update {
            it.copy(
                wifiSaveState = WifiSaveState.Saving,
                settings = it.settings.copy(
                    wifiSsid = cleanSsid,
                    wifiPassword = password,
                    wifiMaxUsers = clampedMax
                )
            )
        }
        viewModelScope.launch {
            settingsRepo.saveWifiApSettings(cleanSsid, password, clampedMax)
            val s = _uiState.value
            val result = espClient.setWifiConfig(
                ip = s.settings.deviceIp,
                ssid = cleanSsid,
                password = password,
                maxUsers = clampedMax,
                bindWifi = s.settings.bindWifi,
                demoMode = s.demoMode
            )
            val isSuccess = s.demoMode || result.ok
            val message = when {
                s.demoMode -> "تنظیمات وای‌فای ذخیره شد (حالت آزمایشی)"
                result.ok -> "تنظیمات وای‌فای ذخیره و روی کیت اعمال شد ✓"
                else -> "در برنامه ذخیره شد، اما ارسال به کیت ناموفق بود: ${result.errorMessage ?: "عدم پاسخ از کیت"}"
            }
            _uiState.update {
                it.copy(
                    wifiSaveState = if (isSuccess) WifiSaveState.Success(message) else WifiSaveState.Error(message),
                    lastCommandLog = message,
                    snackbarMessage = message
                )
            }
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            settingsRepo.setThemeMode(mode)
        }
    }

    fun setEffectsLayoutStyle(style: EffectsLayoutStyle) {
        _uiState.update {
            it.copy(settings = it.settings.copy(effectsLayoutStyle = style))
        }
        viewModelScope.launch {
            settingsRepo.setEffectsLayoutStyle(style)
        }
    }

    fun selectTurnSignalColor(color: TurnSignalColor) {
        _uiState.update {
            it.copy(settings = it.settings.copy(turnSignalColor = color))
        }
        viewModelScope.launch {
            settingsRepo.setTurnSignalColor(color)
        }
    }

    private fun supportedLampsFor(vehicle: VehicleType, carModel: CarModel): Set<SignalLamp> =
        if (vehicle == VehicleType.CAR) carModel.supportedSignalLamps else BikeModel.SUPPORTED_SIGNAL_LAMPS

    fun setSignalPositions(positions: Set<SignalPosition>) {
        val normalized = positions.ifEmpty {
            _uiState.update {
                it.copy(snackbarMessage = "حداقل یک محل پخش راهنما باید فعال بماند")
            }
            return
        }
        val derivedLamps = SignalLamp.fromPositions(normalized)
        _uiState.update {
            it.copy(
                settings = it.settings.copy(
                    signalPositions = normalized,
                    signalLamps = derivedLamps
                )
            )
        }
        viewModelScope.launch {
            settingsRepo.setSignalPositions(normalized)
        }
    }

    fun toggleSignalPosition(position: SignalPosition) {
        val current = _uiState.value.settings.signalPositions
        val next = if (position in current) current - position else current + position
        setSignalPositions(next)
    }

    fun setSignalLamps(lamps: Set<SignalLamp>) {
        val s = _uiState.value.settings
        val supported = supportedLampsFor(s.vehicleType, s.carModel)
        if ((lamps intersect supported).isEmpty()) {
            _uiState.update {
                it.copy(snackbarMessage = "حداقل یک چراغ راهنما باید فعال بماند")
            }
            return
        }
        val derivedPositions = SignalLamp.toLegacyPositions(lamps)
        _uiState.update {
            it.copy(
                settings = it.settings.copy(
                    signalLamps = lamps,
                    signalPositions = derivedPositions
                )
            )
        }
        viewModelScope.launch {
            settingsRepo.setSignalLamps(lamps)
        }
    }

    fun toggleSignalLamp(lamp: SignalLamp) {
        val current = _uiState.value.settings.signalLamps
        val next = if (lamp in current) current - lamp else current + lamp
        setSignalLamps(next)
    }

    fun toggleSignalZone(zone: SignalZone) {
        val current = _uiState.value.settings.signalLamps
        val pair = zone.pairLamps
        val next = if (pair.all { it in current }) current - pair else current + pair
        setSignalLamps(next)
    }

    fun selectCarBodyColor(color: CarBodyColor) {
        _uiState.update {
            it.copy(settings = it.settings.copy(carBodyColor = color))
        }
        viewModelScope.launch {
            settingsRepo.setCarBodyColor(color)
        }
    }

    fun selectBikePaintId(paintId: String) {
        val clean = paintId.ifBlank { "orig" }
        _uiState.update {
            it.copy(settings = it.settings.copy(bikePaintId = clean))
        }
        viewModelScope.launch {
            settingsRepo.setBikePaintId(clean)
        }
    }

    fun setShowroomHeadlightMode(mode: Int) {
        _uiState.update {
            it.copy(showroomLight = it.showroomLight.copy(headMode = mode.coerceIn(0, 3)))
        }
    }

    fun toggleShowroomFogLight() {
        _uiState.update {
            it.copy(showroomLight = it.showroomLight.copy(fogOn = !it.showroomLight.fogOn))
        }
    }

    fun toggleShowroomBrakeLight() {
        _uiState.update {
            it.copy(showroomLight = it.showroomLight.copy(brakeOn = !it.showroomLight.brakeOn))
        }
    }

    fun toggleShowroomReverseLight() {
        _uiState.update {
            it.copy(showroomLight = it.showroomLight.copy(reverseOn = !it.showroomLight.reverseOn))
        }
    }

    fun toggleShowroomWheelsSpin() {
        _uiState.update {
            it.copy(showroomLight = it.showroomLight.copy(driveOn = !it.showroomLight.driveOn))
        }
    }

    fun toggleShowroomAutoRotate() {
        val next = !_uiState.value.showroomLight.autoRotate
        _uiState.update {
            it.copy(
                settings = it.settings.copy(showroomAutoRotate = next),
                showroomLight = it.showroomLight.copy(autoRotate = next)
            )
        }
        viewModelScope.launch {
            settingsRepo.setShowroomAutoRotate(next)
        }
    }

    fun setShowroomEnv(env: ShowroomEnv) {
        _uiState.update {
            it.copy(showroomLight = it.showroomLight.copy(env = env))
        }
    }

    fun setShowroomCamera(camera: ShowroomCamera) {
        _uiState.update {
            it.copy(showroomLight = it.showroomLight.copy(camera = camera))
        }
    }

    fun triggerShowroomFlash() {
        _uiState.update {
            it.copy(showroomLight = it.showroomLight.copy(flashNonce = it.showroomLight.flashNonce + 1))
        }
    }

    fun triggerShowroomWelcomeShow() {
        _uiState.update {
            it.copy(showroomLight = it.showroomLight.copy(welcomeShowNonce = it.showroomLight.welcomeShowNonce + 1))
        }
    }

    fun toggleShowroomGuides() {
        _uiState.update {
            it.copy(showroomLight = it.showroomLight.copy(showGuides = !it.showroomLight.showGuides))
        }
    }

    fun setSwapChannels(enabled: Boolean) {
        val oldSwap = _uiState.value.settings.swapChannels
        if (oldSwap == enabled) return
        _uiState.update {
            it.copy(
                settings = it.settings.copy(swapChannels = enabled),
                pendingSwapChannels = enabled,
                lastCommandLog = if (enabled) {
                    "جابه‌جایی چپ و راست فعال شد (خروجی ۲ چپ / خروجی ۱ راست)"
                } else {
                    "حالت عادی کانال‌ها (خروجی ۱ چپ / خروجی ۲ راست)"
                },
                snackbarMessage = if (enabled) {
                    "جابه‌جایی فعال شد: خروجی ۲ چپ / خروجی ۱ راست"
                } else {
                    "حالت عادی فعال شد: خروجی ۱ چپ / خروجی ۲ راست"
                }
            )
        }
        viewModelScope.launch {
            settingsRepo.setSwapChannels(enabled)
        }
        applySwapChangeToActiveOutput(oldSwap = oldSwap, newSwap = enabled)
    }

    private fun applySwapChangeToActiveOutput(oldSwap: Boolean, newSwap: Boolean) {
        val s = _uiState.value
        val activeName = s.activeEffectName
        val currLamps = _lampState.value

        when {
            activeName == "__composer__" -> {
                restartComposerPlayback()
            }
            activeName != null && activeName != "__handshake__" -> {
                val activeEffect = if (activeName == "__preview__") {
                    LightEffect(name = "__preview__", steps = s.builder.steps)
                } else {
                    (PresetEffects.builtIn + s.customEffects).firstOrNull { it.name == activeName }
                }
                if (activeEffect != null) {
                    val steps = activeEffect.steps.ifEmpty { listOf(EffectStep(true, true, 500)) }
                    val sessionId = ++effectSessionId
                    speedSyncJob?.cancel()
                    effectCommandJob?.cancel()
                    val effectSpeed = speedForEffect(activeEffect, isPreview = activeName == "__preview__")
                    effectCommandJob = viewModelScope.launch(Dispatchers.IO) {
                        val csv = EffectPlaybackTimeline.encodeStepsToCsv(
                            steps = steps,
                            speedMultiplier = effectSpeed,
                            swapChannels = newSwap
                        )
                        val result = espClient.sendEffectCsvWithTiming(
                            s.settings.deviceIp,
                            csv,
                            s.settings.bindWifi,
                            s.demoMode
                        )
                        if (sessionId != effectSessionId) return@launch
                        reportCommandOutcome(result.ok, if (result.ok) espClient.lastCommandLatencyMs else null)
                        if (result.ok) {
                            deviceFxLoopActive = true
                            withContext(Dispatchers.Main.immediate) {
                                if (sessionId == effectSessionId) {
                                    startEffectPreviewLoop(steps, effectSpeed, result.estimatedDeviceStartMs)
                                }
                            }
                        } else if (!s.demoMode) {
                            _uiState.update {
                                it.copy(lastCommandLog = "خطا در ارسال جابه‌جایی به کیت ✗")
                            }
                        }
                    }
                }
            }
            musicEngine.state.value.isPlaying -> {
                musicLightQueue.forceResync(currLamps.lamp0On, currLamps.lamp1On)
            }
            currLamps.lamp0On != currLamps.lamp1On -> {
                val activeLogical = if (currLamps.lamp0On) 0 else 1
                val oldHw = mapHardwareChannel(activeLogical, oldSwap)
                val newHw = mapHardwareChannel(activeLogical, newSwap)
                val sessionId = ++effectSessionId
                speedSyncJob?.cancel()
                effectCommandJob?.cancel()
                effectCommandJob = viewModelScope.launch(Dispatchers.IO) {
                    val ok = if (deviceFxLoopActive) {
                        val c0 = if (if (newSwap) currLamps.lamp1On else currLamps.lamp0On) 1 else 0
                        val c1 = if (if (newSwap) currLamps.lamp0On else currLamps.lamp1On) 1 else 0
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
                            espClient.setChannel(s.settings.deviceIp, newHw, true, s.settings.bindWifi, s.demoMode)
                        }
                    } else {
                        espClient.setChannel(s.settings.deviceIp, oldHw, false, s.settings.bindWifi, s.demoMode)
                        espClient.setChannel(s.settings.deviceIp, newHw, true, s.settings.bindWifi, s.demoMode)
                    }
                    reportCommandOutcome(ok, if (ok) espClient.lastCommandLatencyMs else null)
                    if (sessionId == effectSessionId && !ok && !s.demoMode) {
                        _uiState.update {
                            it.copy(lastCommandLog = "خطا در ارسال جابه‌جایی به کیت ✗")
                        }
                    }
                }
            }
        }
    }

    fun updateVehicleAndChannels(
        vehicle: VehicleType,
        ch0: String,
        ch1: String,
        swapChannels: Boolean = _uiState.value.settings.swapChannels,
        carModel: CarModel = _uiState.value.settings.carModel,
        bikeModel: BikeModel = _uiState.value.settings.bikeModel
    ) {
        val cleanCh0 = ch0.trim().ifBlank { "کانال ۱" }
        val cleanCh1 = ch1.trim().ifBlank { "کانال ۲" }
        val oldSwap = _uiState.value.settings.swapChannels
        val currentLamps = _uiState.value.settings.signalLamps
        val newSupported = supportedLampsFor(vehicle, carModel)
        val safeLamps = if ((currentLamps intersect newSupported).isEmpty()) {
            currentLamps + newSupported
        } else {
            currentLamps
        }
        val safePositions = SignalLamp.toLegacyPositions(safeLamps)
        // Optimistically commit to UI state so the preview label & 3D model update immediately on confirm
        _uiState.update {
            it.copy(
                settings = it.settings.copy(
                    vehicleType = vehicle,
                    carModel = carModel,
                    bikeModel = bikeModel,
                    channel0Name = cleanCh0,
                    channel1Name = cleanCh1,
                    swapChannels = swapChannels,
                    signalLamps = safeLamps,
                    signalPositions = safePositions
                ),
                pendingVehicle = vehicle,
                pendingCarModel = carModel,
                pendingBikeModel = bikeModel,
                pendingSwapChannels = swapChannels
            )
        }
        if (oldSwap != swapChannels) {
            applySwapChangeToActiveOutput(oldSwap = oldSwap, newSwap = swapChannels)
        }
        viewModelScope.launch(Dispatchers.IO) {
            ShowroomAssetCache.preload(
                context = appContext,
                isCar = vehicle == VehicleType.CAR,
                carModel = carModel,
                bikeModel = bikeModel
            )
        }
        viewModelScope.launch {
            settingsRepo.saveOnboarding(vehicle, cleanCh0, cleanCh1, swapChannels, carModel, bikeModel)
            if (safeLamps != currentLamps) {
                settingsRepo.setSignalLamps(safeLamps)
            }
            _uiState.update { it.copy(snackbarMessage = "مشخصات وسیله و کانال‌ها تأیید و ذخیره شد ✓") }
        }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    override fun onCleared() {
        super.onCleared()
        KitBackgroundService.setTransportActions(null)
        effectJob?.cancel()
        pollingJob?.cancel()
        isMusicSessionActive.value = false
        musicLightQueue.close()
        musicEngine.stop()
        espClient.release()
        KitBackgroundService.stop(appContext)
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
