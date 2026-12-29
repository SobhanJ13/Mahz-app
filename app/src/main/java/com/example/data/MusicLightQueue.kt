package com.example.data

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

data class MusicLampState(
    val ch0On: Boolean,
    val ch1On: Boolean
)

data class MusicLightQueueConfig(
    /** Minimum start-to-start interval between commands (55ms ≈ 18.2 cmd/s, inside 15–20 cmd/s). */
    val minIntervalMs: Long = 55L,
    /** Upper bound for adaptive spacing when kit RTT rises above normal Wi-Fi latency. */
    val maxAdaptiveIntervalMs: Long = 120L,
    /** Minimum quiet gap after the previous socket closes before opening the next socket. */
    val minIdleGapAfterFinishMs: Long = 18L,
    /** RTT above this threshold activates adaptive pacing to protect ESP8266WebServer. */
    val adaptiveRttThresholdMs: Long = 42L,
    /** Consecutive failures before switching to lightweight /ping auto-reconnect mode. */
    val reconnectThresholdFailures: Int = 3,
    /** Bounded exponential backoff steps while probing for ESP-07 reconnection. */
    val reconnectBackoffMs: List<Long> = listOf(300L, 600L, 1000L, 1500L),
    /** Delay after a single transient failure before retrying the latest live state. */
    val transientFailureRetryDelayMs: Long = 90L
)

interface MusicLightTransport {
    suspend fun sendLampState(ch0On: Boolean, ch1On: Boolean): Boolean
    suspend fun ping(): Pair<Boolean, Long?>
    fun lastLatencyMs(): Long?
}

/**
 * Single-queue, single-in-flight command dispatcher for ESP-07 Music Mode.
 *
 * Guarantees:
 * - At most ONE HTTP request is ever in flight at a time (single dedicated worker coroutine).
 * - Stale commands are dropped immediately (conflated latest-wins slot) instead of piling up.
 * - Outgoing rate is strictly throttled (~18 cmd/s max, adaptively eased when RTT rises)
 *   with a short post-close breathing gap for the ESP8266 LwIP stack.
 * - On repeated failures, automatically pauses floods, enters lightweight /ping reconnect
 *   mode with bounded backoff, and immediately resumes with the latest live rhythm state
 *   once the kit responds again.
 */
class MusicLightQueue(
    private val scope: CoroutineScope,
    private val transport: MusicLightTransport,
    private val config: MusicLightQueueConfig = MusicLightQueueConfig(),
    private val workerDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val clockMs: () -> Long,
    private val isDemoMode: () -> Boolean = { false },
    private val isPlaybackActive: () -> Boolean = { true },
    private val onConnectionStateChanged: (reconnecting: Boolean, latencyMs: Long?) -> Unit = { _, _ -> },
    private val onCommandOutcome: (ok: Boolean, latencyMs: Long?) -> Unit = { _, _ -> }
) {
    private val lock = Any()
    private val wakeChannel = Channel<Unit>(capacity = Channel.CONFLATED)
    private val reconnectWakeChannel = Channel<Unit>(capacity = Channel.CONFLATED)
    private var workerJob: Job? = null

    private var pendingState: MusicLampState? = null
    private var pendingForce: Boolean = false
    private var pendingIsStop: Boolean = false
    private var pendingGeneration: Long = 0L

    private var lastDesiredState: MusicLampState? = null
    private var lastSentState: MusicLampState? = null
    private var sessionActive: Boolean = false
    private var generation: Long = 0L

    private var lastSendStartMs: Long = Long.MIN_VALUE / 4
    private var lastSendFinishMs: Long = Long.MIN_VALUE / 4
    private var consecutiveFailures: Int = 0
    private var reconnecting: Boolean = false

    @Volatile
    var droppedStaleCommands: Long = 0L
        private set

    val isReconnecting: Boolean
        get() = synchronized(lock) { reconnecting }

    /**
     * Marks a music playback session active and prepares the single worker.
     */
    fun startSession() {
        synchronized(lock) {
            sessionActive = true
            generation++
            pendingIsStop = false
            pendingForce = false
            ensureWorkerLocked()
        }
    }

    /**
     * Enqueues the latest music rhythm lamp state, dropping any superseded unsent command.
     */
    fun submit(ch0On: Boolean, ch1On: Boolean, force: Boolean = false) {
        val next = MusicLampState(ch0On = ch0On, ch1On = ch1On)
        val shouldWake = synchronized(lock) {
            lastDesiredState = next
            if (isDemoMode()) return
            sessionActive = true
            if (pendingState != null && !pendingIsStop) {
                droppedStaleCommands++
            }
            pendingState = next
            pendingForce = force || pendingForce
            pendingIsStop = false
            pendingGeneration = generation
            ensureWorkerLocked()
            true
        }
        if (shouldWake) {
            wakeChannel.trySend(Unit)
        }
    }

    /**
     * Forces the next command to be sent even if it matches the last acknowledged state
     * (used when channel swap changes or when resuming sync).
     */
    fun forceResync(ch0On: Boolean, ch1On: Boolean) {
        synchronized(lock) {
            lastSentState = null
        }
        submit(ch0On, ch1On, force = true)
    }

    /**
     * Clears any queued beat state and sends a single clean OFF (/stop) through the same queue.
     * Any pending beat ON commands from the previous session are dropped immediately.
     */
    fun pauseAndTurnOff(sendStopCommand: Boolean = true) {
        val (shouldWake, wasReconnecting) = synchronized(lock) {
            val alreadyStopped = !sessionActive && !reconnecting &&
                (pendingIsStop || lastSentState == MusicLampState(false, false))
            generation++
            sessionActive = false
            lastDesiredState = MusicLampState(false, false)
            if (pendingState != null && !pendingIsStop) {
                droppedStaleCommands++
            }
            val inReconnect = reconnecting
            if (sendStopCommand && !isDemoMode() && !alreadyStopped) {
                pendingState = MusicLampState(false, false)
                pendingForce = true
                pendingIsStop = true
                pendingGeneration = generation
                ensureWorkerLocked()
                true to inReconnect
            } else if (!sendStopCommand || !pendingIsStop) {
                pendingState = null
                pendingForce = false
                pendingIsStop = false
                lastSentState = null
                false to inReconnect
            } else {
                false to inReconnect
            }
        }
        if (shouldWake) {
            wakeChannel.trySend(Unit)
        }
        if (wasReconnecting) {
            reconnectWakeChannel.trySend(Unit)
        }
    }

    /**
     * Wakes the reconnect loop immediately when Android reports Wi-Fi became available again.
     */
    fun notifyNetworkAvailable() {
        val shouldWake = synchronized(lock) {
            reconnecting && (sessionActive || pendingIsStop)
        }
        if (shouldWake) {
            reconnectWakeChannel.trySend(Unit)
        }
    }

    /**
     * Resets cached sent state when switching tracks or leaving demo mode.
     */
    fun resetSentCache() {
        synchronized(lock) {
            lastSentState = null
            consecutiveFailures = 0
        }
    }

    /**
     * Stops the queue worker completely (e.g. ViewModel cleared).
     */
    fun close() {
        val jobToCancel = synchronized(lock) {
            sessionActive = false
            generation++
            pendingState = null
            pendingIsStop = false
            reconnecting = false
            workerJob.also { workerJob = null }
        }
        jobToCancel?.cancel()
    }

    private fun ensureWorkerLocked() {
        val existing = workerJob
        if (existing != null && existing.isActive) return
        workerJob = scope.launch(workerDispatcher) {
            runWorkerLoop()
        }
    }

    private suspend fun runWorkerLoop() {
        try {
            while (scope.isActive) {
                if (isDemoMode()) {
                    synchronized(lock) {
                        pendingState = null
                        pendingIsStop = false
                        pendingForce = false
                    }
                    wakeChannel.receive()
                    continue
                }

                // If currently in reconnect mode, probe with lightweight /ping inside this same single worker.
                val needsReconnect = synchronized(lock) { reconnecting }
                if (needsReconnect) {
                    val active = synchronized(lock) {
                        (sessionActive && isPlaybackActive()) || pendingIsStop
                    }
                    if (!active) {
                        synchronized(lock) {
                            reconnecting = false
                            consecutiveFailures = 0
                        }
                        wakeChannel.receive()
                        continue
                    }
                    runReconnectStep()
                    continue
                }

                // Pull the latest pending state atomically (stale intermediate states are already dropped).
                val work = synchronized(lock) {
                    val state = pendingState ?: return@synchronized null
                    val isStop = pendingIsStop
                    val force = pendingForce
                    val gen = pendingGeneration
                    pendingState = null
                    pendingIsStop = false
                    pendingForce = false

                    // Drop stale non-stop commands from a previous generation or after pause.
                    if (!isStop && (gen != generation || !isPlaybackActive())) {
                        droppedStaleCommands++
                        return@synchronized null
                    }
                    if (!force && !isStop && state == lastSentState) {
                        return@synchronized null
                    }
                    WorkItem(state = state, isStop = isStop, generation = gen)
                }

                if (work == null) {
                    wakeChannel.receive()
                    continue
                }

                // Enforce strict single-queue throttling & post-close LwIP breathing gap.
                val waitMs = computeThrottleDelayMs()
                if (waitMs > 0L) {
                    delay(waitMs)
                    // After sleeping, check if a newer command superseded a non-stop item so we never send stale data.
                    val superseded = synchronized(lock) {
                        !work.isStop && (pendingState != null || work.generation != generation || !isPlaybackActive())
                    }
                    if (superseded) {
                        synchronized(lock) { droppedStaleCommands++ }
                        continue
                    }
                }

                val startMs = clockMs()
                synchronized(lock) { lastSendStartMs = startMs }

                val ok = transport.sendLampState(work.state.ch0On, work.state.ch1On)

                val finishMs = clockMs()
                val latencyMs = if (ok) transport.lastLatencyMs() else null

                var enteredReconnect = false
                synchronized(lock) {
                    lastSendFinishMs = finishMs
                    if (ok) {
                        consecutiveFailures = 0
                        // Only record lastSentState if this matches the generation we sent.
                        if (work.generation == generation || work.isStop) {
                            lastSentState = work.state
                        }
                    } else {
                        consecutiveFailures++
                        if (work.isStop) {
                            // If a pause /stop failed once while playing stopped, don't flood;
                            // clear so it doesn't spin endlessly.
                            lastSentState = null
                        } else if (consecutiveFailures >= config.reconnectThresholdFailures && sessionActive) {
                            reconnecting = true
                            enteredReconnect = true
                        }
                    }
                }

                onCommandOutcome(ok, latencyMs)
                if (enteredReconnect) {
                    // Drain any stale network-available nudge before entering backoff loop.
                    reconnectWakeChannel.tryReceive()
                    onConnectionStateChanged(true, null)
                } else if (!ok && !work.isStop) {
                    // Re-queue latest desired state only if no newer command arrived while in flight.
                    val shouldRetry = synchronized(lock) {
                        if (pendingState == null && sessionActive && isPlaybackActive()) {
                            lastDesiredState?.let { latest ->
                                pendingState = latest
                                pendingForce = true
                                pendingGeneration = generation
                                true
                            } ?: false
                        } else {
                            false
                        }
                    }
                    if (config.transientFailureRetryDelayMs > 0L) {
                        delay(config.transientFailureRetryDelayMs)
                    }
                    if (shouldRetry) {
                        wakeChannel.trySend(Unit)
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        }
    }

    private suspend fun runReconnectStep() {
        val attemptIndex = synchronized(lock) {
            (consecutiveFailures - config.reconnectThresholdFailures)
                .coerceAtLeast(0)
                .coerceAtMost(config.reconnectBackoffMs.lastIndex)
        }
        val waitMs = config.reconnectBackoffMs.getOrElse(attemptIndex) { 1500L }

        // Wait up to backoff duration, waking immediately only if Android signals Wi-Fi is back or playback paused.
        withTimeoutOrNull(waitMs) {
            reconnectWakeChannel.receive()
        }

        val stillNeeded = synchronized(lock) {
            !isDemoMode() && ((sessionActive && isPlaybackActive()) || pendingIsStop)
        }
        if (!stillNeeded) {
            synchronized(lock) {
                reconnecting = false
                consecutiveFailures = 0
            }
            return
        }

        val startMs = clockMs()
        synchronized(lock) { lastSendStartMs = startMs }
        val (online, latencyMs) = transport.ping()
        val finishMs = clockMs()

        if (online) {
            synchronized(lock) {
                lastSendFinishMs = finishMs
                consecutiveFailures = 0
                reconnecting = false
                // Force immediate push of the live rhythm state so lights resume in sync.
                lastSentState = null
                if (sessionActive && isPlaybackActive() && pendingState == null) {
                    lastDesiredState?.let { latest ->
                        pendingState = latest
                        pendingForce = true
                        pendingIsStop = false
                        pendingGeneration = generation
                    }
                }
            }
            onCommandOutcome(true, latencyMs ?: transport.lastLatencyMs())
            onConnectionStateChanged(false, latencyMs ?: transport.lastLatencyMs())
        } else {
            val shouldStopReconnecting = synchronized(lock) {
                lastSendFinishMs = finishMs
                consecutiveFailures++
                if (!sessionActive && pendingIsStop) {
                    pendingIsStop = false
                    pendingState = null
                    pendingForce = false
                    reconnecting = false
                    consecutiveFailures = 0
                    true
                } else {
                    false
                }
            }
            onCommandOutcome(false, null)
            if (shouldStopReconnecting) {
                onConnectionStateChanged(true, null)
            }
        }
    }

    private fun computeThrottleDelayMs(): Long {
        val now = clockMs()
        val rtt = transport.lastLatencyMs() ?: 0L
        val targetInterval = if (rtt > config.adaptiveRttThresholdMs) {
            (rtt * 13L / 10L).coerceIn(config.minIntervalMs, config.maxAdaptiveIntervalMs)
        } else {
            config.minIntervalMs
        }
        val waitForInterval = synchronized(lock) {
            (targetInterval - (now - lastSendStartMs)).coerceAtLeast(0L)
        }
        val waitForIdleGap = synchronized(lock) {
            (config.minIdleGapAfterFinishMs - (now - lastSendFinishMs)).coerceAtLeast(0L)
        }
        return maxOf(waitForInterval, waitForIdleGap)
    }

    private data class WorkItem(
        val state: MusicLampState,
        val isStop: Boolean,
        val generation: Long
    )
}
