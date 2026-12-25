package com.example.audio

import android.content.Context
import com.example.model.AudioTrackItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Single-worker background pre-analysis queue.
 *
 * Ensures at most ONE song is decoded at a time on [Dispatchers.Default] so the UI stays fluid
 * and battery impact stays low even when the user imports a large folder.
 * Supports jumping the currently playing track straight to the front of the queue.
 */
class TrackAnalysisQueue(
    private val context: Context,
    private val cache: TrackAnalysisCache,
    private val scope: CoroutineScope,
    private val onAnalysisReady: (uriString: String, map: TrackAnalysisMap) -> Unit
) {
    private val lock = Any()
    private val pending = ArrayDeque<AudioTrackItem>()
    private val pendingKeys = HashSet<String>()
    private var currentKey: String? = null
    private var workerJob: Job? = null

    private val _statuses = MutableStateFlow<Map<String, TrackAnalysisStatus>>(emptyMap())
    val statuses: StateFlow<Map<String, TrackAnalysisStatus>> = _statuses.asStateFlow()

    /**
     * Checks disk cache headers for [tracks] immediately on a background thread and updates status
     * pills without re-decoding already-cached files.
     */
    fun seedFromCache(tracks: List<AudioTrackItem>) {
        if (tracks.isEmpty()) return
        scope.launch(Dispatchers.IO) {
            val found = mutableMapOf<String, TrackAnalysisStatus>()
            for (track in tracks) {
                val key = track.uri.toString()
                val summary = cache.readHeaderSummary(key)
                if (summary != null) {
                    found[key] = TrackAnalysisStatus.Ready(summary.first, summary.second)
                }
            }
            if (found.isNotEmpty()) {
                _statuses.update { curr -> curr + found }
            }
        }
    }

    /**
     * Adds [tracks] to the sequential background analysis queue, skipping any already cached or queued.
     */
    fun enqueue(tracks: List<AudioTrackItem>, prioritizeFirst: Boolean = false) {
        if (tracks.isEmpty()) return
        scope.launch(Dispatchers.IO) {
            val queuedUpdates = mutableMapOf<String, TrackAnalysisStatus>()
            val readyUpdates = mutableMapOf<String, TrackAnalysisStatus>()
            val toAdd = mutableListOf<AudioTrackItem>()

            for (track in tracks) {
                val key = track.uri.toString()
                val summary = cache.readHeaderSummary(key)
                if (summary != null) {
                    readyUpdates[key] = TrackAnalysisStatus.Ready(summary.first, summary.second)
                    continue
                }
                toAdd.add(track)
            }

            synchronized(lock) {
                if (prioritizeFirst && toAdd.isNotEmpty()) {
                    for (track in toAdd.asReversed()) {
                        val key = track.uri.toString()
                        if (key == currentKey || key in pendingKeys) continue
                        pending.addFirst(track)
                        pendingKeys.add(key)
                        queuedUpdates[key] = TrackAnalysisStatus.Queued
                    }
                } else {
                    for (track in toAdd) {
                        val key = track.uri.toString()
                        if (key == currentKey || key in pendingKeys) continue
                        pending.addLast(track)
                        pendingKeys.add(key)
                        queuedUpdates[key] = TrackAnalysisStatus.Queued
                    }
                }
            }

            if (readyUpdates.isNotEmpty() || queuedUpdates.isNotEmpty()) {
                _statuses.update { curr -> curr + readyUpdates + queuedUpdates }
            }
            ensureWorkerRunning()
        }
    }

    /**
     * Moves [track] to the very front of the queue (used when the user presses Play on a track
     * that has not finished pre-analyzing yet).
     */
    fun prioritize(track: AudioTrackItem) {
        val key = track.uri.toString()
        scope.launch(Dispatchers.IO) {
            val cached = cache.load(key)
            if (cached != null) {
                _statuses.update { it + (key to TrackAnalysisStatus.Ready(cached.globalBpm, cached.dropTimesMs.size)) }
                onAnalysisReady(key, cached)
                return@launch
            }
            synchronized(lock) {
                if (key == currentKey) return@launch
                if (pendingKeys.contains(key)) {
                    pending.removeAll { it.uri.toString() == key }
                } else {
                    pendingKeys.add(key)
                }
                pending.addFirst(track)
            }
            _statuses.update { it + (key to TrackAnalysisStatus.Queued) }
            ensureWorkerRunning()
        }
    }

    fun getCachedMap(uriString: String): TrackAnalysisMap? = cache.load(uriString)

    fun removeFromQueue(uriString: String) {
        synchronized(lock) {
            if (pendingKeys.remove(uriString)) {
                pending.removeAll { it.uri.toString() == uriString }
            }
        }
        cache.delete(uriString)
        _statuses.update { it - uriString }
    }

    private fun ensureWorkerRunning() {
        synchronized(lock) {
            if (workerJob?.isActive == true) return
            workerJob = scope.launch(Dispatchers.Default) {
                while (isActive) {
                    val nextTrack = synchronized(lock) {
                        val item = pending.removeFirstOrNull()
                        if (item != null) {
                            val key = item.uri.toString()
                            pendingKeys.remove(key)
                            currentKey = key
                        } else {
                            currentKey = null
                        }
                        item
                    } ?: break

                    val key = nextTrack.uri.toString()
                    try {
                        // Double-check cache in case it finished elsewhere
                        val already = cache.load(key)
                        if (already != null) {
                            _statuses.update {
                                it + (key to TrackAnalysisStatus.Ready(already.globalBpm, already.dropTimesMs.size))
                            }
                            onAnalysisReady(key, already)
                            continue
                        }

                        _statuses.update { it + (key to TrackAnalysisStatus.Analyzing(0f)) }
                        var lastEmitPct = -1
                        val map = TrackAudioAnalyzer.analyze(context, nextTrack.uri) { p ->
                            val pct = (p * 100f).toInt()
                            if (pct - lastEmitPct >= 5 || pct == 100) {
                                lastEmitPct = pct
                                _statuses.update { it + (key to TrackAnalysisStatus.Analyzing(p)) }
                            }
                        }

                        if (map != null) {
                            cache.save(key, map)
                            _statuses.update {
                                it + (key to TrackAnalysisStatus.Ready(map.globalBpm, map.dropTimesMs.size))
                            }
                            onAnalysisReady(key, map)
                        } else {
                            _statuses.update { it + (key to TrackAnalysisStatus.Failed) }
                        }
                    } catch (e: kotlinx.coroutines.CancellationException) {
                        throw e
                    } catch (_: Throwable) {
                        _statuses.update { it + (key to TrackAnalysisStatus.Failed) }
                    } finally {
                        synchronized(lock) {
                            if (currentKey == key) currentKey = null
                        }
                    }
                }
            }
        }
    }
}
