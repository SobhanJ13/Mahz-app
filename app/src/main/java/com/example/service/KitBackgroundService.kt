package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.net.wifi.WifiManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

class KitBackgroundService : Service() {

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
        val title = intent?.getStringExtra(EXTRA_TITLE)
            ?.takeIf { it.isNotBlank() }
            ?: lastTitle
            ?: getString(R.string.fg_service_default_title)
        val subtitle = intent?.getStringExtra(EXTRA_SUBTITLE)
            ?.takeIf { it.isNotBlank() }
            ?: lastSubtitle
            ?: getString(R.string.fg_service_default_subtitle)
        val isMusic = intent?.getBooleanExtra(EXTRA_IS_MUSIC, lastIsMusic) ?: lastIsMusic

        val shouldStop = intent?.action == ACTION_STOP || stopRequested
        val notification = buildNotification(title, subtitle)
        val promoted = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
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
            isRunning = false
            releaseMediaSession()
            releaseLocks()
            stopSelf()
            return START_NOT_STICKY
        }

        if (shouldStop) {
            stopRequested = false
            isRunning = false
            releaseMediaSession()
            releaseLocks()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        lastTitle = title
        lastSubtitle = subtitle
        lastIsMusic = isMusic
        isRunning = true
        acquireLocks()
        updateMediaSession(isMusic, title, subtitle)
        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        if (activeInstance === this) {
            activeInstance = null
        }
        isRunning = false
        isStartPending = false
        stopRequested = false
        releaseMediaSession()
        releaseLocks()
        super.onDestroy()
    }

    private fun updateInPlace(title: String, subtitle: String, isMusic: Boolean) {
        lastTitle = title
        lastSubtitle = subtitle
        lastIsMusic = isMusic
        acquireLocks()
        updateMediaSession(isMusic, title, subtitle)
        runCatching {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            nm?.notify(NOTIFICATION_ID, buildNotification(title, subtitle))
        }
    }

    private fun updateMediaSession(isMusic: Boolean, title: String, subtitle: String) {
        runCatching {
            if (isMusic) {
                val session = mediaSession ?: MediaSession(this, MEDIA_SESSION_TAG).also {
                    mediaSession = it
                }
                val metadata = MediaMetadata.Builder()
                    .putString(MediaMetadata.METADATA_KEY_TITLE, title)
                    .putString(MediaMetadata.METADATA_KEY_ARTIST, subtitle)
                    .build()
                val playbackState = PlaybackState.Builder()
                    .setState(PlaybackState.STATE_PLAYING, PlaybackState.PLAYBACK_POSITION_UNKNOWN, 1.0f)
                    .build()
                session.setMetadata(metadata)
                session.setPlaybackState(playbackState)
                if (!session.isActive) {
                    session.isActive = true
                }
            } else {
                mediaSession?.let { session ->
                    val stoppedState = PlaybackState.Builder()
                        .setState(PlaybackState.STATE_STOPPED, 0L, 0f)
                        .build()
                    session.setPlaybackState(stoppedState)
                    session.isActive = false
                }
            }
        }
    }

    private fun releaseMediaSession() {
        runCatching {
            mediaSession?.isActive = false
            mediaSession?.release()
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
            wakeLock?.acquire(MAX_LOCK_DURATION_MS)
        }

        runCatching {
            val wm = applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            if (wifiLock == null && wm != null) {
                // On API < 34, WIFI_MODE_FULL_LOW_LATENCY is disabled by Android when the screen turns off,
                // whereas WIFI_MODE_FULL_HIGH_PERF stays active with the screen off.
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
        }
    }

    private fun releaseLocks() {
        runCatching {
            if (wakeLock?.isHeld == true) wakeLock?.release()
        }
        wakeLock = null
        runCatching {
            if (wifiLock?.isHeld == true) wifiLock?.release()
        }
        wifiLock = null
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
        }
        nm.createNotificationChannel(channel)
    }

    private fun buildNotification(title: String, subtitle: String): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_kit)
            .setContentTitle(title)
            .setContentText(subtitle)
            .setContentIntent(contentPendingIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_TRANSPORT)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "mahz_kit_playback_channel"
        private const val NOTIFICATION_ID = 4071
        private const val MEDIA_SESSION_TAG = "mahz_kit_playback_session"
        private const val EXTRA_TITLE = "extra_title"
        private const val EXTRA_SUBTITLE = "extra_subtitle"
        private const val EXTRA_IS_MUSIC = "extra_is_music"
        private const val ACTION_STOP = "com.example.service.ACTION_STOP"
        private const val MAX_LOCK_DURATION_MS = 4 * 60 * 60 * 1000L // 4 hours safety cap

        @Volatile
        private var activeInstance: KitBackgroundService? = null

        @Volatile
        private var isRunning: Boolean = false

        @Volatile
        private var isStartPending: Boolean = false

        @Volatile
        private var stopRequested: Boolean = false

        @Volatile
        private var lastTitle: String? = null

        @Volatile
        private var lastSubtitle: String? = null

        @Volatile
        private var lastIsMusic: Boolean = false

        fun startOrUpdate(
            context: Context,
            title: String,
            subtitle: String,
            isMusic: Boolean = false
        ) {
            stopRequested = false
            val instance = activeInstance
            if (instance != null && isRunning) {
                instance.updateInPlace(title, subtitle, isMusic)
                return
            }

            lastTitle = title
            lastSubtitle = subtitle
            lastIsMusic = isMusic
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
            if (!isRunning && activeInstance == null) return
            val appCtx = context.applicationContext
            stopRequested = false
            isRunning = false
            isStartPending = false
            runCatching {
                val intent = Intent(appCtx, KitBackgroundService::class.java)
                appCtx.stopService(intent)
            }
        }
    }
}
