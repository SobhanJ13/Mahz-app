package com.example

import com.example.data.MusicLampState
import com.example.data.MusicLightQueue
import com.example.data.MusicLightQueueConfig
import com.example.data.MusicLightTransport
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.atomic.AtomicInteger

@OptIn(ExperimentalCoroutinesApi::class)
class MusicLightQueueTest {

    @Test
    fun `never runs more than one request in flight and drops stale commands`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val inFlight = AtomicInteger(0)
        var maxInFlight = 0
        val sent = mutableListOf<MusicLampState>()
        val firstGate = CompletableDeferred<Boolean>()

        val transport = object : MusicLightTransport {
            override suspend fun sendLampState(ch0On: Boolean, ch1On: Boolean): Boolean {
                val active = inFlight.incrementAndGet()
                if (active > maxInFlight) maxInFlight = active
                sent.add(MusicLampState(ch0On, ch1On))
                val ok = if (sent.size == 1) firstGate.await() else true
                inFlight.decrementAndGet()
                return ok
            }

            override suspend fun ping(): Pair<Boolean, Long?> = true to 12L
            override fun lastLatencyMs(): Long = 12L
        }

        val queue = MusicLightQueue(
            scope = backgroundScope,
            transport = transport,
            config = MusicLightQueueConfig(minIntervalMs = 55L, minIdleGapAfterFinishMs = 18L),
            workerDispatcher = dispatcher,
            clockMs = { testScheduler.currentTime },
            isPlaybackActive = { true }
        )

        queue.startSession()
        // First command starts executing and blocks on firstGate.
        queue.submit(true, false)
        runCurrent()
        assertEquals(1, sent.size)
        assertEquals(MusicLampState(true, false), sent[0])

        // Flood rapid beat transitions while the first request is still in flight.
        queue.submit(false, true)
        queue.submit(true, true)
        queue.submit(false, false)
        queue.submit(false, true) // Latest live state
        runCurrent()

        // Must still have only 1 request in flight.
        assertEquals(1, maxInFlight)
        assertEquals(1, sent.size)
        assertTrue("Expected stale commands to be dropped", queue.droppedStaleCommands >= 3L)

        // Release first request and advance past throttle window.
        firstGate.complete(true)
        advanceTimeBy(120L)
        runCurrent()

        assertEquals(1, maxInFlight)
        assertEquals(listOf(MusicLampState(true, false), MusicLampState(false, true)), sent)
        queue.close()
    }

    @Test
    fun `throttles outgoing commands to max 15 to 20 per second`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val sendTimes = mutableListOf<Long>()

        val transport = object : MusicLightTransport {
            override suspend fun sendLampState(ch0On: Boolean, ch1On: Boolean): Boolean {
                sendTimes.add(testScheduler.currentTime)
                delay(10L)
                return true
            }

            override suspend fun ping(): Pair<Boolean, Long?> = true to 15L
            override fun lastLatencyMs(): Long = 15L
        }

        val queue = MusicLightQueue(
            scope = backgroundScope,
            transport = transport,
            config = MusicLightQueueConfig(minIntervalMs = 55L, minIdleGapAfterFinishMs = 18L),
            workerDispatcher = dispatcher,
            clockMs = { testScheduler.currentTime },
            isPlaybackActive = { true }
        )

        queue.startSession()
        var toggle = true
        repeat(40) {
            queue.submit(toggle, !toggle)
            toggle = !toggle
            advanceTimeBy(25L)
            runCurrent()
        }

        // Over 1000ms window, at most 19 commands should have gone out (~18.2/s max).
        assertTrue("Expected <= 20 commands/sec, got ${sendTimes.size}", sendTimes.size in 14..20)
        for (i in 1 until sendTimes.size) {
            val delta = sendTimes[i] - sendTimes[i - 1]
            assertTrue("Expected spacing >= 55ms, got ${delta}ms", delta >= 55L)
        }
        queue.close()
    }

    @Test
    fun `auto reconnects after repeated failures and resumes latest rhythm state`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        var kitOnline = false
        val pingTimes = mutableListOf<Long>()
        val sentAfterReconnect = mutableListOf<MusicLampState>()
        val connectionTransitions = mutableListOf<Boolean>()

        val transport = object : MusicLightTransport {
            override suspend fun sendLampState(ch0On: Boolean, ch1On: Boolean): Boolean {
                if (!kitOnline) return false
                sentAfterReconnect.add(MusicLampState(ch0On, ch1On))
                return true
            }

            override suspend fun ping(): Pair<Boolean, Long?> {
                pingTimes.add(testScheduler.currentTime)
                return if (kitOnline) true to 18L else false to null
            }

            override fun lastLatencyMs(): Long? = if (kitOnline) 18L else null
        }

        val queue = MusicLightQueue(
            scope = backgroundScope,
            transport = transport,
            config = MusicLightQueueConfig(
                minIntervalMs = 55L,
                minIdleGapAfterFinishMs = 18L,
                reconnectThresholdFailures = 3,
                reconnectBackoffMs = listOf(300L, 600L, 1000L),
                transientFailureRetryDelayMs = 40L
            ),
            workerDispatcher = dispatcher,
            clockMs = { testScheduler.currentTime },
            isPlaybackActive = { true },
            onConnectionStateChanged = { reconnecting, _ ->
                connectionTransitions.add(reconnecting)
            }
        )

        queue.startSession()
        queue.submit(true, false)
        // Let 3 consecutive failures trigger reconnect mode (t = 0, 55, 110ms).
        advanceTimeBy(120L)
        runCurrent()
        assertTrue("Queue should enter reconnecting state", queue.isReconnecting)
        assertEquals(listOf(true), connectionTransitions)
        assertEquals(0, pingTimes.size)

        // Rapid beats during outage must NOT bypass reconnect backoff (first ping due at ~410ms).
        queue.submit(false, true)
        advanceTimeBy(150L)
        queue.submit(true, true)
        advanceTimeBy(100L)
        runCurrent()
        assertEquals("Should still respect initial 300ms backoff", 0, pingTimes.size)

        // First ping fires around +300ms (t = 410ms) and fails while kit is still offline.
        advanceTimeBy(100L)
        runCurrent()
        assertEquals(1, pingTimes.size)
        assertTrue(queue.isReconnecting)

        // Kit comes back online; next Wi-Fi notification triggers immediate reconnect + rhythm sync.
        kitOnline = true
        queue.submit(true, true) // latest live beat
        queue.notifyNetworkAvailable()
        advanceTimeBy(120L)
        runCurrent()

        assertFalse("Queue should exit reconnecting state", queue.isReconnecting)
        assertEquals(listOf(true, false), connectionTransitions)
        assertEquals(listOf(MusicLampState(true, true)), sentAfterReconnect)
        queue.close()
    }

    @Test
    fun `pause sends single stop command cleanly even when playback already stopped`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        var playing = true
        val sent = mutableListOf<MusicLampState>()

        val transport = object : MusicLightTransport {
            override suspend fun sendLampState(ch0On: Boolean, ch1On: Boolean): Boolean {
                sent.add(MusicLampState(ch0On, ch1On))
                return true
            }

            override suspend fun ping(): Pair<Boolean, Long?> = true to 10L
            override fun lastLatencyMs(): Long = 10L
        }

        val queue = MusicLightQueue(
            scope = backgroundScope,
            transport = transport,
            config = MusicLightQueueConfig(minIntervalMs = 55L, minIdleGapAfterFinishMs = 18L),
            workerDispatcher = dispatcher,
            clockMs = { testScheduler.currentTime },
            isPlaybackActive = { playing }
        )

        queue.startSession()
        queue.submit(true, true)
        advanceTimeBy(10L)
        runCurrent()
        assertEquals(listOf(MusicLampState(true, true)), sent)

        // Simulate MediaPlayer pausing and calling pause twice.
        playing = false
        queue.pauseAndTurnOff(sendStopCommand = true)
        queue.pauseAndTurnOff(sendStopCommand = true)
        advanceTimeBy(100L)
        runCurrent()

        assertEquals(
            listOf(MusicLampState(true, true), MusicLampState(false, false)),
            sent
        )
        queue.close()
    }

    @Test
    fun `adaptive pacing slows down when kit latency rises`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val sendTimes = mutableListOf<Long>()

        val transport = object : MusicLightTransport {
            override suspend fun sendLampState(ch0On: Boolean, ch1On: Boolean): Boolean {
                sendTimes.add(testScheduler.currentTime)
                return true
            }

            override suspend fun ping(): Pair<Boolean, Long?> = true to 80L
            override fun lastLatencyMs(): Long = 80L
        }

        val queue = MusicLightQueue(
            scope = backgroundScope,
            transport = transport,
            config = MusicLightQueueConfig(
                minIntervalMs = 55L,
                maxAdaptiveIntervalMs = 120L,
                adaptiveRttThresholdMs = 42L,
                minIdleGapAfterFinishMs = 18L
            ),
            workerDispatcher = dispatcher,
            clockMs = { testScheduler.currentTime },
            isPlaybackActive = { true }
        )

        queue.startSession()
        queue.submit(true, false)
        runCurrent()
        queue.submit(false, true)
        advanceTimeBy(120L)
        runCurrent()

        assertEquals(2, sendTimes.size)
        val delta = sendTimes[1] - sendTimes[0]
        // 80ms * 1.3 = 104ms
        assertTrue("Expected adaptive spacing >= 100ms at 80ms RTT, got ${delta}ms", delta >= 100L)
        queue.close()
    }
}
