package com.example.audio

import android.content.Context
import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.os.Build
import android.os.ParcelFileDescriptor
import android.util.Log
import com.example.model.MusicSettings
import com.example.model.RhythmEngineMode
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.max

/**
 * Decodes an audio file offline into a compact 3-band + stereo [TrackAnalysisMap].
 *
 * - Fast path for local `.wav` files: direct PCM parsing.
 * - Universal path for compressed formats (`MP3`, `M4A`, `AAC`, `OGG`, `OPUS`, `FLAC`):
 *   `MediaExtractor` + `MediaCodec` streaming into fixed 25 ms buckets.
 */
object TrackAudioAnalyzer {

    private const val STEP_MS = TrackAnalysisMap.DEFAULT_STEP_MS
    private const val MAX_TRACK_DURATION_MS = 15 * 60 * 1000L // Safety cap: 15 min
    private const val DECODE_TIMEOUT_US = 10_000L

    private class BucketAccumulator(
        val sampleRate: Int,
        val channels: Int
    ) {
        val framesPerBucket = ((sampleRate * STEP_MS) / 1000L).toInt().coerceAtLeast(64)

        // Two-stage RC filter split: Sub/Kick (<140Hz), Mid/Snare (140–1200Hz), High/Hat (>1200Hz)
        private val lowAlpha = (1f - kotlin.math.exp(-2.0 * Math.PI * 140.0 / sampleRate.coerceAtLeast(8000))).toFloat().coerceIn(0.01f, 0.5f)
        private val midAlpha = (1f - kotlin.math.exp(-2.0 * Math.PI * 1200.0 / sampleRate.coerceAtLeast(8000))).toFloat().coerceIn(0.05f, 0.85f)

        private var lpLowL = 0f
        private var lpLowR = 0f
        private var lpMidL = 0f
        private var lpMidR = 0f
        private var prevL = 0f
        private var prevR = 0f

        private var sumBass = 0f
        private var sumMid = 0f
        private var sumHigh = 0f
        private var sumLeft = 0f
        private var sumRight = 0f
        private var sumRms = 0f
        private var count = 0

        val bassList = ArrayList<Float>(4096)
        val midList = ArrayList<Float>(4096)
        val highList = ArrayList<Float>(4096)
        val leftList = ArrayList<Float>(4096)
        val rightList = ArrayList<Float>(4096)
        val totalList = ArrayList<Float>(4096)

        fun pushFrame(l: Float, r: Float) {
            val mono = 0.5f * (l + r)
            lpLowL += (l - lpLowL) * lowAlpha
            lpLowR += (r - lpLowR) * lowAlpha
            lpMidL += (l - lpMidL) * midAlpha
            lpMidR += (r - lpMidR) * midAlpha

            val midL = lpMidL - lpLowL
            val midR = lpMidR - lpLowR
            val highL = l - prevL
            val highR = r - prevR
            prevL = l
            prevR = r

            sumBass += 0.5f * (abs(lpLowL) + abs(lpLowR))
            sumMid += 0.5f * (abs(midL) + abs(midR))
            sumHigh += 0.5f * (abs(highL) + abs(highR))
            sumLeft += abs(lpLowL) * 0.55f + abs(midL) * 0.45f + abs(highL) * 0.35f
            sumRight += abs(lpLowR) * 0.55f + abs(midR) * 0.45f + abs(highR) * 0.35f
            sumRms += abs(mono)
            count++

            if (count >= framesPerBucket) {
                flushBucket()
            }
        }

        fun finish() {
            if (count > framesPerBucket / 3) {
                flushBucket()
            }
        }

        private fun flushBucket() {
            val inv = 1f / count.toFloat()
            bassList.add(sumBass * inv * 260f)
            midList.add(sumMid * inv * 280f)
            highList.add(sumHigh * inv * 240f)
            leftList.add(sumLeft * inv * 230f)
            rightList.add(sumRight * inv * 230f)
            totalList.add(sumRms * inv * 240f)
            sumBass = 0f
            sumMid = 0f
            sumHigh = 0f
            sumLeft = 0f
            sumRight = 0f
            sumRms = 0f
            count = 0
        }

        fun toAnalysisMap(durationMs: Long): TrackAnalysisMap? {
            val n = totalList.size
            if (n < 4) return null

            val bassE = bassList.toFloatArray()
            val midE = midList.toFloatArray()
            val highE = highList.toFloatArray()
            val leftE = leftList.toFloatArray()
            val rightE = rightList.toFloatArray()
            val totalE = totalList.toFloatArray()

            // Dynamically normalize quiet real-world tracks (e.g., alarms/MP3s) so beat detection
            // matches the dynamic range of full-scale demo beats without clipping loud songs.
            val sortedTotal = totalE.copyOf()
            sortedTotal.sort()
            val p95 = sortedTotal[((n - 1) * 0.95f).toInt().coerceIn(0, n - 1)]
            if (p95 in 1.5f..55f) {
                val gain = (72f / p95).coerceIn(1f, 4.5f)
                for (i in 0 until n) {
                    bassE[i] *= gain
                    midE[i] *= gain
                    highE[i] *= gain
                    leftE[i] *= gain
                    rightE[i] *= gain
                    totalE[i] *= gain
                }
            }

            val bassFlux = FloatArray(n)
            val midFlux = FloatArray(n)
            val highFlux = FloatArray(n)
            var pb = 0f
            var pm = 0f
            var ph = 0f
            for (i in 0 until n) {
                val b = bassE[i]
                val m = midE[i]
                val h = highE[i]
                bassFlux[i] = max(0f, b - pb) * 2.2f + b * 0.25f
                midFlux[i] = max(0f, m - pm) * 2.2f + m * 0.20f
                highFlux[i] = max(0f, h - ph) * 2.2f + h * 0.18f
                pb = b
                pm = m
                ph = h
            }

            // Fast-forward pass through SmartRhythmEngine to extract global BPM consensus & drops
            val offlineEngine = SmartRhythmEngine()
            val evalSettings = MusicSettings(
                sensitivity = 65,
                energyBias = 65,
                rhythmMode = RhythmEngineMode.SMART_AUTO
            )
            val bpmHistogram = IntArray(170) // index = BPM (75..165)
            val drops = ArrayList<Long>(32)

            for (i in 0 until n) {
                val tMs = i.toLong() * STEP_MS
                val frame = AudioFrameFeatures(
                    timestampMs = tMs,
                    bassFlux = bassFlux[i],
                    midFlux = midFlux[i],
                    highFlux = highFlux[i],
                    bassEnergy = bassE[i],
                    midEnergy = midE[i],
                    highEnergy = highE[i],
                    leftEnergy = leftE[i],
                    rightEnergy = rightE[i],
                    totalEnergy = totalE[i]
                )
                val out = offlineEngine.processFrame(frame, evalSettings)
                if (out.detectedBpm in 75..165 && out.beatConfidence >= 0.35f) {
                    val weight = (out.beatConfidence * 10f).toInt().coerceAtLeast(1)
                    bpmHistogram[out.detectedBpm] += weight
                }
                if (out.dropTriggered) {
                    val last = drops.lastOrNull() ?: -10_000L
                    if (tMs - last >= 2500L) {
                        drops.add(tMs)
                    }
                }
            }

            // Smooth BPM histogram with ±1 BPM neighborhood to avoid single-bin jitter
            var bestBpm = 0
            var bestScore = 0
            for (bpm in 75..165) {
                val score = bpmHistogram[bpm - 1] + bpmHistogram[bpm] * 2 + bpmHistogram[bpm + 1]
                if (score > bestScore) {
                    bestScore = score
                    bestBpm = bpm
                }
            }

            val resolvedDuration = if (durationMs > 0L) durationMs else n.toLong() * STEP_MS
            return TrackAnalysisMap.fromFloatChannels(
                stepMs = STEP_MS,
                durationMs = resolvedDuration,
                globalBpm = bestBpm,
                dropTimesMs = drops.toLongArray(),
                bassEnergy = bassE,
                midEnergy = midE,
                highEnergy = highE,
                leftEnergy = leftE,
                rightEnergy = rightE,
                totalEnergy = totalE,
                bassFlux = bassFlux,
                midFlux = midFlux,
                highFlux = highFlux
            )
        }
    }

    suspend fun analyze(
        context: Context,
        uri: Uri,
        onProgress: (Float) -> Unit
    ): TrackAnalysisMap? {
        if (uri.scheme == "file") {
            val file = uri.path?.let { File(it) }
            if (file != null && file.exists() && file.name.endsWith(".wav", ignoreCase = true)) {
                return analyzeWavFile(file, onProgress)
            }
        }
        return analyzeWithMediaCodec(context, uri, onProgress)
    }

    private suspend fun analyzeWavFile(
        file: File,
        onProgress: (Float) -> Unit
    ): TrackAnalysisMap? {
        if (file.length() <= 44L || file.length() > 45L * 1024L * 1024L) return null
        return runCatching {
            RandomAccessFile(file, "r").use { raf ->
                val header = ByteArray(12)
                raf.readFully(header)
                val riffMagic = String(header, 0, 4, Charsets.US_ASCII)
                val waveMagic = String(header, 8, 4, Charsets.US_ASCII)
                if (riffMagic != "RIFF" || waveMagic != "WAVE") return@use null

                var channels = 2
                var sampleRate = 44100
                var bitsPerSample = 16
                var dataOffset = -1L
                var dataSize = 0L

                val chunkHdr = ByteArray(8)
                while (raf.filePointer + 8L <= raf.length()) {
                    raf.readFully(chunkHdr)
                    val id = String(chunkHdr, 0, 4, Charsets.US_ASCII)
                    val size = ByteBuffer.wrap(chunkHdr, 4, 4).order(ByteOrder.LITTLE_ENDIAN).int.toLong() and 0xFFFFFFFFL
                    if (id == "fmt " && size >= 16L) {
                        val fmtBytes = ByteArray(minOf(size.toInt(), 64))
                        raf.readFully(fmtBytes)
                        val fb = ByteBuffer.wrap(fmtBytes).order(ByteOrder.LITTLE_ENDIAN)
                        channels = fb.getShort(2).toInt().coerceIn(1, 2)
                        sampleRate = fb.getInt(4).coerceIn(8000, 96000)
                        bitsPerSample = fb.getShort(14).toInt()
                        if (size > fmtBytes.size) raf.seek(raf.filePointer + (size - fmtBytes.size))
                    } else if (id == "data") {
                        dataOffset = raf.filePointer
                        dataSize = size.coerceAtMost(raf.length() - dataOffset)
                        break
                    } else {
                        val padded = size + (size and 1L)
                        raf.seek((raf.filePointer + padded).coerceAtMost(raf.length()))
                    }
                }
                if (dataOffset < 0L || dataSize <= 0L || (bitsPerSample != 8 && bitsPerSample != 16)) return@use null

                raf.seek(dataOffset)
                val bytesPerSample = bitsPerSample / 8
                val frameBytes = channels * bytesPerSample
                val totalFrames = dataSize / frameBytes
                val durationMs = (totalFrames * 1000L) / sampleRate
                if (durationMs > MAX_TRACK_DURATION_MS) return@use null

                val acc = BucketAccumulator(sampleRate, channels)
                val chunkBytes = ByteArray(32 * 1024)
                var readTotal = 0L
                var lastProgressEmit = 0f

                while (readTotal < dataSize) {
                    currentCoroutineContext().ensureActive()
                    val toRead = minOf(chunkBytes.size.toLong(), dataSize - readTotal).toInt()
                    val nRead = raf.read(chunkBytes, 0, toRead)
                    if (nRead <= 0) break
                    val usableBytes = (nRead / frameBytes) * frameBytes
                    if (bitsPerSample == 16) {
                        val shortBuf = ByteBuffer.wrap(chunkBytes, 0, usableBytes)
                            .order(ByteOrder.LITTLE_ENDIAN)
                            .asShortBuffer()
                        val sampleCount = shortBuf.remaining()
                        var i = 0
                        while (i + channels - 1 < sampleCount) {
                            val l = shortBuf.get(i) / 32768f
                            val r = if (channels > 1) shortBuf.get(i + 1) / 32768f else l
                            acc.pushFrame(l, r)
                            i += channels
                        }
                    } else {
                        var i = 0
                        while (i + channels - 1 < usableBytes) {
                            val l = ((chunkBytes[i].toInt() and 0xFF) - 128) / 128f
                            val r = if (channels > 1) ((chunkBytes[i + 1].toInt() and 0xFF) - 128) / 128f else l
                            acc.pushFrame(l, r)
                            i += channels
                        }
                    }
                    readTotal += nRead
                    if (dataSize > 0L) {
                        val p = (readTotal.toFloat() / dataSize.toFloat()).coerceIn(0f, 0.98f)
                        if (p - lastProgressEmit >= 0.04f) {
                            lastProgressEmit = p
                            onProgress(p)
                        }
                    }
                }
                acc.finish()
                onProgress(1f)
                acc.toAnalysisMap(durationMs)
            }
        }.onFailure { err ->
            Log.w("TrackAudioAnalyzer", "WAV decode failed for ${file.name}", err)
        }.getOrNull()
    }

    private suspend fun analyzeWithMediaCodec(
        context: Context,
        uri: Uri,
        onProgress: (Float) -> Unit
    ): TrackAnalysisMap? {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        var pfd: ParcelFileDescriptor? = null
        return try {
            try {
                extractor.setDataSource(context, uri, null)
            } catch (primaryErr: Throwable) {
                Log.w("TrackAudioAnalyzer", "Primary setDataSource failed for $uri, trying FD fallback", primaryErr)
                pfd = context.contentResolver.openFileDescriptor(uri, "r")
                    ?: throw primaryErr
                val statSize = pfd.statSize
                if (statSize > 0L) {
                    extractor.setDataSource(pfd.fileDescriptor, 0L, statSize)
                } else {
                    extractor.setDataSource(pfd.fileDescriptor)
                }
            }
            var audioTrackIndex = -1
            var selectedFormat: MediaFormat? = null
            var mime = ""
            for (i in 0 until extractor.trackCount) {
                val format = extractor.getTrackFormat(i)
                val trackMime = format.getString(MediaFormat.KEY_MIME) ?: continue
                if (trackMime.startsWith("audio/")) {
                    audioTrackIndex = i
                    selectedFormat = format
                    mime = trackMime
                    break
                }
            }
            if (audioTrackIndex < 0 || selectedFormat == null) return null

            val durationUs = if (selectedFormat.containsKey(MediaFormat.KEY_DURATION)) {
                selectedFormat.getLong(MediaFormat.KEY_DURATION)
            } else {
                0L
            }
            val durationMs = (durationUs / 1000L).coerceAtLeast(0L)
            if (durationMs > MAX_TRACK_DURATION_MS) return null

            var sampleRate = if (selectedFormat.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                selectedFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE).coerceIn(8000, 96000)
            } else {
                44100
            }
            var channelCount = if (selectedFormat.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                selectedFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceIn(1, 8)
            } else {
                2
            }
            var pcmEncoding = AudioFormat.ENCODING_PCM_16BIT

            extractor.selectTrack(audioTrackIndex)
            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(selectedFormat, null, null, 0)
            codec.start()

            var acc = BucketAccumulator(sampleRate, channelCount.coerceIn(1, 2))
            val info = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false
            var lastProgressEmit = 0f

            while (!outputDone) {
                currentCoroutineContext().ensureActive()

                if (!inputDone) {
                    val inIdx = codec.dequeueInputBuffer(DECODE_TIMEOUT_US)
                    if (inIdx >= 0) {
                        val inBuf = codec.getInputBuffer(inIdx)
                        if (inBuf != null) {
                            inBuf.clear()
                            val sampleSize = extractor.readSampleData(inBuf, 0)
                            if (sampleSize < 0) {
                                codec.queueInputBuffer(
                                    inIdx,
                                    0,
                                    0,
                                    0L,
                                    MediaCodec.BUFFER_FLAG_END_OF_STREAM
                                )
                                inputDone = true
                            } else {
                                val ptsUs = extractor.sampleTime.coerceAtLeast(0L)
                                if (ptsUs > MAX_TRACK_DURATION_MS * 1000L) {
                                    codec.queueInputBuffer(
                                        inIdx,
                                        0,
                                        0,
                                        ptsUs,
                                        MediaCodec.BUFFER_FLAG_END_OF_STREAM
                                    )
                                    inputDone = true
                                } else {
                                    codec.queueInputBuffer(inIdx, 0, sampleSize, ptsUs, 0)
                                    extractor.advance()
                                }
                            }
                        }
                    }
                }

                val outIdx = codec.dequeueOutputBuffer(info, DECODE_TIMEOUT_US)
                when {
                    outIdx >= 0 -> {
                        val outBuf = codec.getOutputBuffer(outIdx)
                        if (outBuf != null && info.size > 0) {
                            outBuf.position(info.offset)
                            outBuf.limit(info.offset + info.size)
                            val chunk = outBuf.slice().order(ByteOrder.LITTLE_ENDIAN)

                            when (pcmEncoding) {
                                AudioFormat.ENCODING_PCM_FLOAT -> {
                                    val fb = chunk.asFloatBuffer()
                                    val total = fb.remaining()
                                    var i = 0
                                    while (i + channelCount - 1 < total) {
                                        val l = fb.get(i).coerceIn(-1f, 1f)
                                        val r = if (channelCount > 1) fb.get(i + 1).coerceIn(-1f, 1f) else l
                                        acc.pushFrame(l, r)
                                        i += channelCount
                                    }
                                }
                                AudioFormat.ENCODING_PCM_8BIT -> {
                                    val total = chunk.remaining()
                                    var i = 0
                                    while (i + channelCount - 1 < total) {
                                        val l = ((chunk.get(i).toInt() and 0xFF) - 128) / 128f
                                        val r = if (channelCount > 1) ((chunk.get(i + 1).toInt() and 0xFF) - 128) / 128f else l
                                        acc.pushFrame(l, r)
                                        i += channelCount
                                    }
                                }
                                else -> {
                                    val sb = chunk.asShortBuffer()
                                    val total = sb.remaining()
                                    var i = 0
                                    while (i + channelCount - 1 < total) {
                                        val l = sb.get(i) / 32768f
                                        val r = if (channelCount > 1) sb.get(i + 1) / 32768f else l
                                        acc.pushFrame(l, r)
                                        i += channelCount
                                    }
                                }
                            }

                            if (durationUs > 0L) {
                                val p = (info.presentationTimeUs.toFloat() / durationUs.toFloat()).coerceIn(0f, 0.98f)
                                if (p - lastProgressEmit >= 0.04f) {
                                    lastProgressEmit = p
                                    onProgress(p)
                                }
                            }
                        }
                        codec.releaseOutputBuffer(outIdx, false)
                        if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            outputDone = true
                        }
                    }
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        val newFmt = codec.outputFormat
                        if (newFmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                            channelCount = newFmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceIn(1, 8)
                        }
                        if (newFmt.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                            val newSr = newFmt.getInteger(MediaFormat.KEY_SAMPLE_RATE).coerceIn(8000, 96000)
                            if (newSr != sampleRate && acc.totalList.isEmpty()) {
                                sampleRate = newSr
                                acc = BucketAccumulator(sampleRate, channelCount.coerceIn(1, 2))
                            }
                        }
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && newFmt.containsKey(MediaFormat.KEY_PCM_ENCODING)) {
                            pcmEncoding = newFmt.getInteger(MediaFormat.KEY_PCM_ENCODING)
                        }
                    }
                }
            }

            acc.finish()
            onProgress(1f)
            acc.toAnalysisMap(durationMs)
        } catch (t: kotlinx.coroutines.CancellationException) {
            throw t
        } catch (t: Throwable) {
            Log.w("TrackAudioAnalyzer", "MediaCodec decode failed for $uri", t)
            null
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
            runCatching { pfd?.close() }
        }
    }
}
