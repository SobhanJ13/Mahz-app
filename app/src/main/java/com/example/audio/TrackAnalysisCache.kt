package com.example.audio

import android.content.Context
import android.util.LruCache
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.MessageDigest

/**
 * Lightweight binary cache for [TrackAnalysisMap] files inside app-private internal storage.
 * A typical 4-minute song occupies ~70–90 KB on disk and loads in < 3 ms.
 */
class TrackAnalysisCache(private val cacheRootDir: File) {

    constructor(context: Context) : this(File(context.filesDir, CACHE_DIR_NAME))

    private val memoryCache = LruCache<String, TrackAnalysisMap>(MAX_MEMORY_ENTRIES)

    init {
        if (!cacheRootDir.exists()) {
            cacheRootDir.mkdirs()
        }
    }

    private fun keyFor(uriString: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(uriString.toByteArray(Charsets.UTF_8))
        return buildString(32) {
            for (i in 0 until 16) {
                val b = digest[i].toInt() and 0xFF
                append(HEX_CHARS[b ushr 4])
                append(HEX_CHARS[b and 0x0F])
            }
        }
    }

    private fun fileFor(uriString: String): File = File(cacheRootDir, "${keyFor(uriString)}.tan")

    fun hasCache(uriString: String): Boolean {
        if (memoryCache.get(uriString) != null) return true
        return fileFor(uriString).let { it.exists() && it.length() > HEADER_MIN_BYTES }
    }

    fun getMemoryCached(uriString: String): TrackAnalysisMap? = memoryCache.get(uriString)

    /**
     * Reads only the compact header to retrieve (globalBpm, dropCount) without loading frame arrays.
     */
    fun readHeaderSummary(uriString: String): Pair<Int, Int>? {
        memoryCache.get(uriString)?.let { return it.globalBpm to it.dropTimesMs.size }
        val file = fileFor(uriString)
        if (!file.exists() || file.length() < HEADER_MIN_BYTES) return null
        return runCatching {
            DataInputStream(BufferedInputStream(FileInputStream(file), 64)).use { dis ->
                val magic = dis.readInt()
                val version = dis.readInt()
                if (magic != TrackAnalysisMap.MAGIC || version != TrackAnalysisMap.FORMAT_VERSION) {
                    return@runCatching null
                }
                dis.readInt() // stepMs
                dis.readLong() // durationMs
                val bpm = dis.readInt()
                val dropCount = dis.readInt()
                bpm to dropCount
            }
        }.getOrNull()
    }

    fun save(uriString: String, map: TrackAnalysisMap) {
        if (!cacheRootDir.exists()) {
            cacheRootDir.mkdirs()
        }
        val target = fileFor(uriString)
        val tmp = File(cacheRootDir, "${target.name}.tmp")
        val ok = runCatching {
            DataOutputStream(BufferedOutputStream(FileOutputStream(tmp), 16 * 1024)).use { dos ->
                dos.writeInt(TrackAnalysisMap.MAGIC)
                dos.writeInt(map.version)
                dos.writeInt(map.stepMs)
                dos.writeLong(map.durationMs)
                dos.writeInt(map.globalBpm)
                dos.writeInt(map.dropTimesMs.size)
                for (t in map.dropTimesMs) {
                    dos.writeLong(t)
                }
                dos.writeInt(map.frameCount)
                for (s in map.scales) {
                    dos.writeFloat(s)
                }
                dos.write(map.bassEnergyQ)
                dos.write(map.midEnergyQ)
                dos.write(map.highEnergyQ)
                dos.write(map.leftEnergyQ)
                dos.write(map.rightEnergyQ)
                dos.write(map.totalEnergyQ)
                dos.write(map.bassFluxQ)
                dos.write(map.midFluxQ)
                dos.write(map.highFluxQ)
            }
            if (target.exists()) target.delete()
            tmp.renameTo(target)
        }.getOrDefault(false)
        if (!ok) {
            runCatching { tmp.delete() }
        } else {
            memoryCache.put(uriString, map)
        }
    }

    fun load(uriString: String): TrackAnalysisMap? {
        memoryCache.get(uriString)?.let { return it }
        val file = fileFor(uriString)
        if (!file.exists() || file.length() < HEADER_MIN_BYTES) return null
        val loaded = runCatching {
            DataInputStream(BufferedInputStream(FileInputStream(file), 16 * 1024)).use { dis ->
                val magic = dis.readInt()
                val version = dis.readInt()
                if (magic != TrackAnalysisMap.MAGIC || version != TrackAnalysisMap.FORMAT_VERSION) {
                    return@runCatching null
                }
                val stepMs = dis.readInt()
                val durationMs = dis.readLong()
                val globalBpm = dis.readInt()
                val dropCount = dis.readInt()
                if (dropCount < 0 || dropCount > MAX_DROPS) return@runCatching null
                val drops = LongArray(dropCount) { dis.readLong() }
                val frameCount = dis.readInt()
                if (frameCount <= 0 || frameCount > MAX_FRAMES) return@runCatching null
                val scales = FloatArray(TrackAnalysisMap.CHANNEL_COUNT) { dis.readFloat() }

                fun readChannel(): ByteArray {
                    val buf = ByteArray(frameCount)
                    dis.readFully(buf)
                    return buf
                }

                TrackAnalysisMap(
                    version = version,
                    stepMs = stepMs,
                    durationMs = durationMs,
                    globalBpm = globalBpm,
                    dropTimesMs = drops,
                    frameCount = frameCount,
                    scales = scales,
                    bassEnergyQ = readChannel(),
                    midEnergyQ = readChannel(),
                    highEnergyQ = readChannel(),
                    leftEnergyQ = readChannel(),
                    rightEnergyQ = readChannel(),
                    totalEnergyQ = readChannel(),
                    bassFluxQ = readChannel(),
                    midFluxQ = readChannel(),
                    highFluxQ = readChannel()
                )
            }
        }.getOrNull()
        if (loaded != null) {
            memoryCache.put(uriString, loaded)
        }
        return loaded
    }

    fun delete(uriString: String) {
        memoryCache.remove(uriString)
        runCatching { fileFor(uriString).delete() }
    }

    companion object {
        private const val CACHE_DIR_NAME = "track_analysis_cache"
        private const val MAX_MEMORY_ENTRIES = 6
        private const val HEADER_MIN_BYTES = 28L
        private const val MAX_DROPS = 2000
        private const val MAX_FRAMES = 60_000 // ~25 minutes at 25 ms/frame
        private val HEX_CHARS = "0123456789abcdef".toCharArray()
    }
}
