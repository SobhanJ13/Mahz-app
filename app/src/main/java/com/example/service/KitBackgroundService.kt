package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.drawable.Icon
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

interface PlaybackTransportActions {
    fun onPlayPause()
    fun onNext()
    fun onPrevious()
    fun onStop()
}

class KitBackgroundService : Service() {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var wakeLock: PowerManager.WakeLock? = null
    private var wifiLock: WifiManager.WifiLock? = null
    private var mediaSession: MediaSession? = null

    override fun onCreate() {
        super.onCreate()
        activeInstance = this
        createChannelIfNeeded()
        acquireLocks()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_PLAY_PAUSE -> {
                mainHandler.post { transportActions?.onPlayPause() }
                if (!isRunning && isStartPending) {
                    promoteOrStopIfIdle(intent)
                }
                return START_NOT_STICKY
            }
            ACTION_NEXT -> {
                mainHandler.post { transportActions?.onNext() }
                if (!isRunning && isStartPending) {
                    promoteOrStopIfIdle(intent)
                }
                return START_NOT_STICKY
            }
            ACTION_PREV -> {
                mainHandler.post { transportActions?.onPrevious() }
                if (!isRunning && isStartPending) {
                    promoteOrStopIfIdle(intent)
                }
                return START_NOT_STICKY
            }
        }

        val title = lastTitle
            ?.takeIf { it.isNotBlank() }
            ?: intent?.getStringExtra(EXTRA_TITLE)?.takeIf { it.isNotBlank() }
            ?: getString(R.string.fg_service_default_title)
        val subtitle = lastSubtitle
            ?.takeIf { it.isNotBlank() }
            ?: intent?.getStringExtra(EXTRA_SUBTITLE)?.takeIf { it.isNotBlank() }
            ?: getString(R.string.fg_service_default_subtitle)
        val isMusic = if (lastTitle != null) {
            lastIsMusic
        } else {
            intent?.getBooleanExtra(EXTRA_IS_MUSIC, false) ?: false
        }

        val fromNotifStop = intent?.action == ACTION_STOP
        val shouldStop = fromNotifStop || stopRequested

        val session = if (!shouldStop) ensureMediaSession() else mediaSession
        updateMediaSession(session, isMusic, title, subtitle, isActive = !shouldStop)
        val notification = buildNotification(title, subtitle, isMusic, session)

        val promoted = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        }.isSuccess

        isStartPending = false
        if (!promoted) {
            stopAndReleaseAll(removeNotification = false)
            return START_NOT_STICKY
        }

        if (shouldStop) {
            stopRequested = false
            stopAndReleaseAll(removeNotification = true)
            if (fromNotifStop) {
                mainHandler.post { transportActions?.onStop() }
            }
            return START_NOT_STICKY
        }

        lastTitle = title
        lastSubtitle = subtitle
        lastIsMusic = isMusic
        isRunning = true
        acquireLocks()
        return START_NOT_STICKY
    }

    private fun promoteOrStopIfIdle(intent: Intent?) {
        val title = lastTitle ?: intent?.getStringExtra(EXTRA_TITLE) ?: getString(R.string.fg_service_default_title)
        val subtitle = lastSubtitle ?: intent?.getStringExtra(EXTRA_SUBTITLE) ?: getString(R.string.fg_service_default_subtitle)
        val notification = buildNotification(title, subtitle, lastIsMusic, mediaSession)
        val promoted = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        }.isSuccess
        isStartPending = false
        if (!promoted || stopRequested) {
            stopRequested = false
            stopAndReleaseAll(removeNotification = promoted)
        } else {
            isRunning = true
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        if (activeInstance === this) {
            activeInstance = null
        }
        isRunning = false
        isStartPending = false
        stopRequested = false
        hasWakeLockHeld = false
        hasWifiLockHeld = false
        hasActiveSession = false
        releaseMediaSession()
        releaseLocks()
        super.onDestroy()
    }

    private fun updateInPlace(title: String, subtitle: String, isMusic: Boolean) {
        lastTitle = title
        lastSubtitle = subtitle
        lastIsMusic = isMusic
        acquireLocks()
        val session = ensureMediaSession()
        updateMediaSession(session, isMusic, title, subtitle, isActive = true)
        runCatching {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            nm?.notify(NOTIFICATION_ID, buildNotification(title, subtitle, isMusic, session))
        }
    }

    private fun stopFromClient() {
        stopRequested = false
        stopAndReleaseAll(removeNotification = true)
    }

    private fun stopAndReleaseAll(removeNotification: Boolean) {
        isRunning = false
        isStartPending = false
        releaseMediaSession()
        releaseLocks()
        if (removeNotification) {
            runCatching { stopForeground(STOP_FOREGROUND_REMOVE) }
        }
        runCatching { stopSelf() }
    }

    private fun ensureMediaSession(): MediaSession? {
        return runCatching {
            mediaSession ?: MediaSession(this, MEDIA_SESSION_TAG).apply {
                setCallback(
                    object : MediaSession.Callback() {
                        override fun onPlay() {
                            mainHandler.post { transportActions?.onPlayPause() }
                        }

                        override fun onPause() {
                            mainHandler.post { transportActions?.onPlayPause() }
                        }

                        override fun onStop() {
                            mainHandler.post { transportActions?.onStop() }
                        }

                        override fun onSkipToNext() {
                            mainHandler.post { transportActions?.onNext() }
                        }

                        override fun onSkipToPrevious() {
                            mainHandler.post { transportActions?.onPrevious() }
                        }
                    },
                    mainHandler
                )
            }.also { mediaSession = it }
        }.getOrNull()
    }

    private fun updateMediaSession(
        session: MediaSession?,
        isMusic: Boolean,
        title: String,
        subtitle: String,
        isActive: Boolean
    ) {
        if (session == null) return
        runCatching {
            if (isActive) {
                val metadata = MediaMetadata.Builder()
                    .putString(MediaMetadata.METADATA_KEY_TITLE, title)
                    .putString(MediaMetadata.METADATA_KEY_ARTIST, subtitle)
                    .build()
                val actions = if (isMusic) {
                    PlaybackState.ACTION_PLAY or
                        PlaybackState.ACTION_PAUSE or
                        PlaybackState.ACTION_PLAY_PAUSE or
                        PlaybackState.ACTION_STOP or
                        PlaybackState.ACTION_SKIP_TO_NEXT or
                        PlaybackState.ACTION_SKIP_TO_PREVIOUS
                } else {
                    PlaybackState.ACTION_STOP or PlaybackState.ACTION_PAUSE
                }
                val playbackState = PlaybackState.Builder()
                    .setActions(actions)
                    .setState(PlaybackState.STATE_PLAYING, PlaybackState.PLAYBACK_POSITION_UNKNOWN, 1.0f)
                    .build()
                session.setMetadata(metadata)
                session.setPlaybackState(playbackState)
                if (!session.isActive) {
                    session.isActive = true
                }
                hasActiveSession = true
            } else {
                val stoppedState = PlaybackState.Builder()
                    .setState(PlaybackState.STATE_STOPPED, 0L, 0f)
                    .build()
                session.setPlaybackState(stoppedState)
                session.isActive = false
                hasActiveSession = false
            }
        }
    }

    private fun releaseMediaSession() {
        hasActiveSession = false
        runCatching {
            mediaSession?.let { session ->
                val stoppedState = PlaybackState.Builder()
                    .setState(PlaybackState.STATE_STOPPED, 0L, 0f)
                    .build()
                session.setPlaybackState(stoppedState)
                session.isActive = false
                session.setCallback(null)
                session.release()
            }
        }
        mediaSession = null
    }

    private fun acquireLocks() {
        runCatching {
            val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager
            if (wakeLock == null && pm != null) {
                wakeLock = pm.newWakeLock(
                    PowerManager.PARTIAL_WAKE_LOCK,
                    "mahz:kit_playback_wake_lock"
                ).apply {
                    setReferenceCounted(false)
                }
            }
            // Refresh timed partial wake lock on every playback update while active;
            // explicitly released in releaseLocks() as soon as playback stops.
            wakeLock?.acquire(MAX_LOCK_DURATION_MS)
            hasWakeLockHeld = wakeLock?.isHeld == true
        }

        runCatching {
            val wm = applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            if (wifiLock == null && wm != null) {
                // On API < 34, WIFI_MODE_FULL_LOW_LATENCY can sleep when the screen turns off,
                // whereas WIFI_MODE_FULL_HIGH_PERF keeps Wi-Fi responsive for kit light commands.
                val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    WifiManager.WIFI_MODE_FULL_LOW_LATENCY
                } else {
                    @Suppress("DEPRECATION")
                    WifiManager.WIFI_MODE_FULL_HIGH_PERF
                }
                wifiLock = wm.createWifiLock(mode, "mahz:kit_wifi_lock").apply {
                    setReferenceCounted(false)
                }
            }
            if (wifiLock?.isHeld == false) {
                wifiLock?.acquire()
            }
            hasWifiLockHeld = wifiLock?.isHeld == true
        }
    }

    private fun releaseLocks() {
        runCatching {
            if (wakeLock?.isHeld == true) wakeLock?.release()
        }
        wakeLock = null
        hasWakeLockHeld = false

        runCatching {
            if (wifiLock?.isHeld == true) wifiLock?.release()
        }
        wifiLock = null
        hasWifiLockHeld = false
    }

    private fun createChannelIfNeeded() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (nm.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.fg_service_channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = getString(R.string.fg_service_channel_desc)
            setShowBadge(false)
            enableVibration(false)
            setSound(null, null)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        nm.createNotificationChannel(channel)
    }

    private fun serviceActionPendingIntent(action: String, requestCode: Int): PendingIntent {
        val intent = Intent(this, KitBackgroundService::class.java).apply {
            this.action = action
        }
        return PendingIntent.getService(
            this,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun buildNotification(
        title: String,
        subtitle: String,
        isMusic: Boolean,
        session: MediaSession?
    ): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this).setPriority(Notification.PRIORITY_LOW)
        }

        builder
            .setSmallIcon(R.drawable.ic_notification_kit)
            .setContentTitle(title)
            .setContentText(subtitle)
            .setContentIntent(contentPendingIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(Notification.CATEGORY_TRANSPORT)
            .setVisibility(Notification.VISIBILITY_PUBLIC)

        if (isMusic) {
            builder
                .addAction(
                    Notification.Action.Builder(
                        Icon.createWithResource(this, android.R.drawable.ic_media_previous),
                        getString(R.string.notif_action_prev),
                        serviceActionPendingIntent(ACTION_PREV, 101)
                    ).build()
                )
                .addAction(
                    Notification.Action.Builder(
                        Icon.createWithResource(this, android.R.drawable.ic_media_pause),
                        getString(R.string.notif_action_pause),
                        serviceActionPendingIntent(ACTION_PLAY_PAUSE, 102)
                    ).build()
                )
                .addAction(
                    Notification.Action.Builder(
                        Icon.createWithResource(this, android.R.drawable.ic_media_next),
                        getString(R.string.notif_action_next),
                        serviceActionPendingIntent(ACTION_NEXT, 103)
                    ).build()
                )
                .addAction(
                    Notification.Action.Builder(
                        Icon.createWithResource(this, android.R.drawable.ic_menu_close_clear_cancel),
                        getString(R.string.notif_action_stop),
                        serviceActionPendingIntent(ACTION_STOP, 104)
                    ).build()
                )
        } else {
            builder.addAction(
                Notification.Action.Builder(
                    Icon.createWithResource(this, android.R.drawable.ic_menu_close_clear_cancel),
                    getString(R.string.notif_action_stop),
                    serviceActionPendingIntent(ACTION_STOP, 104)
                ).build()
            )
        }

        if (session != null) {
            val mediaStyle = Notification.MediaStyle().setMediaSession(session.sessionToken)
            if (isMusic) {
                mediaStyle.setShowActionsInCompactView(0, 1, 2)
            } else {
                mediaStyle.setShowActionsInCompactView(0)
            }
            builder.setStyle(mediaStyle)
        }

        return builder.build()
    }

    companion object {
        internal const val CHANNEL_ID = "mahz_kit_playback_channel"
        internal const val NOTIFICATION_ID = 4071
        private const val MEDIA_SESSION_TAG = "mahz_kit_playback_session"
        private const val EXTRA_TITLE = "extra_title"
        private const val EXTRA_SUBTITLE = "extra_subtitle"
        private const val EXTRA_IS_MUSIC = "extra_is_music"
        internal const val ACTION_STOP = "com.example.service.ACTION_STOP"
        internal const val ACTION_PLAY_PAUSE = "com.example.service.ACTION_PLAY_PAUSE"
        internal const val ACTION_NEXT = "com.example.service.ACTION_NEXT"
        internal const val ACTION_PREV = "com.example.service.ACTION_PREV"
        private const val MAX_LOCK_DURATION_MS = 6 * 60 * 60 * 1000L // 6 hours safety cap, refreshed while playing

        @Volatile
        private var activeInstance: KitBackgroundService? = null

        @Volatile
        private var transportActions: PlaybackTransportActions? = null

        @Volatile
        var isRunning: Boolean = false
            private set

        @Volatile
        var isStartPending: Boolean = false
            private set

        @Volatile
        var hasWakeLockHeld: Boolean = false
            private set

        @Volatile
        var hasWifiLockHeld: Boolean = false
            private set

        @Volatile
        var hasActiveSession: Boolean = false
            private set

        @Volatile
        private var stopRequested: Boolean = false

        @Volatile
        private var lastTitle: String? = null

        @Volatile
        private var lastSubtitle: String? = null

        @Volatile
        private var lastIsMusic: Boolean = false

        fun setTransportActions(actions: PlaybackTransportActions?) {
            transportActions = actions
        }

        fun startOrUpdate(
            context: Context,
            title: String,
            subtitle: String,
            isMusic: Boolean = false
        ) {
            stopRequested = false
            lastTitle = title
            lastSubtitle = subtitle
            lastIsMusic = isMusic

            val instance = activeInstance
            if (instance != null && isRunning) {
                instance.updateInPlace(title, subtitle, isMusic)
                return
            }

            if (isStartPending) return

            val appCtx = context.applicationContext
            val intent = Intent(appCtx, KitBackgroundService::class.java).apply {
                putExtra(EXTRA_TITLE, title)
                putExtra(EXTRA_SUBTITLE, subtitle)
                putExtra(EXTRA_IS_MUSIC, isMusic)
            }
            val result = runCatching {
                ContextCompat.startForegroundService(appCtx, intent)
            }
            if (result.isSuccess) {
                isStartPending = true
            }
        }

        fun stop(context: Context) {
            if (isStartPending && !isRunning) {
                // Wait for onStartCommand to call startForeground() first to avoid ForegroundServiceDidNotStartInTimeException
                stopRequested = true
                return
            }
            val instance = activeInstance
            if (!isRunning && instance == null) {
                stopRequested = false
                hasWakeLockHeld = false
                hasWifiLockHeld = false
                hasActiveSession = false
                return
            }
            stopRequested = false
            isStartPending = false
            if (instance != null) {
                instance.stopFromClient()
            } else {
                isRunning = false
                hasWakeLockHeld = false
                hasWifiLockHeld = false
                hasActiveSession = false
                val appCtx = context.applicationContext
                runCatching {
                    appCtx.stopService(Intent(appCtx, KitBackgroundService::class.java))
                }
            }
        }
    }
}
