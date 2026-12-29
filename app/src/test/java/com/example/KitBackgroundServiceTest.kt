package com.example

import android.app.Notification
import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.example.service.KitBackgroundService
import com.example.service.PlaybackTransportActions
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class KitBackgroundServiceTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        KitBackgroundService.setTransportActions(null)
    }

    @After
    fun tearDown() {
        KitBackgroundService.setTransportActions(null)
    }

    @Test
    fun `foreground service acquires WakeLock WifiLock MediaSession and releases on stop`() {
        val controller = Robolectric.buildService(KitBackgroundService::class.java)
        val service = controller.create().get()

        val startIntent = Intent(context, KitBackgroundService::class.java).apply {
            putExtra("extra_title", "شکارچی جاده · موزیک")
            putExtra("extra_subtitle", "در حال پخش: تست")
            putExtra("extra_is_music", true)
        }
        service.onStartCommand(startIntent, 0, 1)

        assertTrue(KitBackgroundService.isRunning)
        assertTrue(KitBackgroundService.hasWakeLockHeld)
        assertTrue(KitBackgroundService.hasWifiLockHeld)
        assertTrue(KitBackgroundService.hasActiveSession)

        val shadowService = Shadows.shadowOf(service)
        val notif = shadowService.lastForegroundNotification
        assertNotNull(notif)
        assertTrue(shadowService.isLastForegroundNotificationAttached)
        assertTrue((notif.flags and Notification.FLAG_ONGOING_EVENT) != 0)
        assertEquals(4, notif.actions?.size ?: 0)

        // Switching to effect playback keeps MediaSession & locks active
        KitBackgroundService.startOrUpdate(
            context = context,
            title = "شکارچی جاده · افکت فعال",
            subtitle = "در حال اجرا: افکت «پلیسی»",
            isMusic = false
        )
        assertTrue(KitBackgroundService.isRunning)
        assertTrue(KitBackgroundService.hasWakeLockHeld)
        assertTrue(KitBackgroundService.hasWifiLockHeld)
        assertTrue(KitBackgroundService.hasActiveSession)

        // Stopping playback stops foreground service and releases WakeLock, WifiLock, and MediaSession
        KitBackgroundService.stop(context)
        assertFalse(KitBackgroundService.isRunning)
        assertFalse(KitBackgroundService.hasWakeLockHeld)
        assertFalse(KitBackgroundService.hasWifiLockHeld)
        assertFalse(KitBackgroundService.hasActiveSession)
        assertTrue(shadowService.isStoppedBySelf)

        controller.destroy()
        assertFalse(KitBackgroundService.hasWakeLockHeld)
        assertFalse(KitBackgroundService.hasWifiLockHeld)
    }

    @Test
    fun `notification actions dispatch to PlaybackTransportActions and ACTION_STOP releases locks`() {
        var playPauseCalled = 0
        var nextCalled = 0
        var prevCalled = 0
        var stopCalled = 0

        KitBackgroundService.setTransportActions(
            object : PlaybackTransportActions {
                override fun onPlayPause() { playPauseCalled++ }
                override fun onNext() { nextCalled++ }
                override fun onPrevious() { prevCalled++ }
                override fun onStop() { stopCalled++ }
            }
        )

        val controller = Robolectric.buildService(KitBackgroundService::class.java)
        val service = controller.create().get()

        service.onStartCommand(
            Intent(context, KitBackgroundService::class.java).apply {
                putExtra("extra_title", "موزیک")
                putExtra("extra_subtitle", "آهنگ ۱")
                putExtra("extra_is_music", true)
            },
            0,
            1
        )
        assertTrue(KitBackgroundService.hasWakeLockHeld)
        assertTrue(KitBackgroundService.hasWifiLockHeld)

        service.onStartCommand(Intent(KitBackgroundService.ACTION_PLAY_PAUSE), 0, 2)
        service.onStartCommand(Intent(KitBackgroundService.ACTION_NEXT), 0, 3)
        service.onStartCommand(Intent(KitBackgroundService.ACTION_PREV), 0, 4)
        service.onStartCommand(Intent(KitBackgroundService.ACTION_STOP), 0, 5)

        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()

        assertEquals(1, playPauseCalled)
        assertEquals(1, nextCalled)
        assertEquals(1, prevCalled)
        assertEquals(1, stopCalled)

        assertFalse(KitBackgroundService.isRunning)
        assertFalse(KitBackgroundService.hasWakeLockHeld)
        assertFalse(KitBackgroundService.hasWifiLockHeld)
        assertFalse(KitBackgroundService.hasActiveSession)

        controller.destroy()
    }
}
