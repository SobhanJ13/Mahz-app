package com.example.audio

import android.content.Context
import android.net.Uri
import androidx.core.net.toUri
import com.example.model.AudioTrackItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

object DemoBeatGenerator {
    private const val SAMPLE_RATE = 22050

    suspend fun ensureDemoTracks(context: Context): List<AudioTrackItem> = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "demo_beats").apply { mkdirs() }
        val specs = listOf(
            Triple("beat_club_124.wav", "بیت کلاب الکترونیک (۱۲۴ BPM)", 1),
            Triple("beat_bass_105.wav", "باس سنگین خودرو (۱۰۵ BPM)", 2),
            Triple("beat_stereo_128.wav", "تست استریو چپ و راست (۱۲۸ BPM)", 3)
        )
        specs.map { (fileName, title, mode) ->
            val file = File(dir, fileName)
            if (!file.exists() || file.length() < 1024) {
                generateWav(file, mode)
            }
            AudioTrackItem(
                id = "demo_$mode",
                title = title,
                uri = file.toUri(),
                durationMs = 16000L,
                isBuiltInDemo = true
            )
        }
    }

    private fun generateWav(target: File, mode: Int) {
        val durationSec = 16
        val totalSamples = SAMPLE_RATE * durationSec
        val bpm = when (mode) {
            1 -> 124.0
            2 -> 105.0
            else -> 128.0
        }
        val stepSec = 60.0 / bpm / 2.0 // eighth-note grid
        val rng = Random(mode * 997)

        val pcm = ByteArray(totalSamples * 4) // 16-bit stereo
        for (i in 0 until totalSamples) {
            val t = i.toDouble() / SAMPLE_RATE
            val stepIndex = (t / stepSec).toInt()
            val localT = t - stepIndex * stepSec

            var left = 0.0
            var right = 0.0

            when (mode) {
                1 -> {
                    // Kick on even steps, snare/hat on odd steps + synth arp
                    val isKick = stepIndex % 2 == 0
                    val isHat = stepIndex % 2 == 1
                    if (isKick) {
                        val freq = 48.0 + 95.0 * exp(-localT * 28.0)
                        val kick = sin(2.0 * PI * freq * localT) * exp(-localT * 11.0) * 0.85
                        left += kick
                        right += kick
                    }
                    if (isHat) {
                        val noise = (rng.nextDouble() * 2.0 - 1.0) * exp(-localT * 24.0) * 0.45
                        val high = sin(2.0 * PI * 3200.0 * localT) * exp(-localT * 28.0) * 0.3
                        left += (noise + high) * 0.9
                        right += (noise + high) * 0.9
                    }
                    // Melodic pulse
                    val notes = doubleArrayOf(220.0, 261.63, 329.63, 392.0)
                    val note = notes[stepIndex % notes.size]
                    val synth = sin(2.0 * PI * note * localT) * exp(-localT * 9.0) * 0.25
                    left += synth
                    right += synth
                }

                2 -> {
                    // Heavy sub bass + double clap
                    val isSub = stepIndex % 4 == 0 || stepIndex % 4 == 2
                    val isClap = stepIndex % 4 == 3
                    if (isSub) {
                        val sub = sin(2.0 * PI * 54.0 * localT) * exp(-localT * 4.5) * 0.92
                        left += sub
                        right += sub
                    }
                    if (isClap) {
                        val clap = (rng.nextDouble() * 2.0 - 1.0) * exp(-localT * 18.0) * 0.65
                        val tone = sin(2.0 * PI * 1850.0 * localT) * exp(-localT * 22.0) * 0.35
                        left += clap + tone
                        right += clap + tone
                    }
                }

                else -> {
                    // Alternating left/right stereo hits for testing stereo mode
                    val isLeft = stepIndex % 2 == 0
                    val freq = if (isLeft) 90.0 + 70.0 * exp(-localT * 22.0) else 1900.0
                    val sig = if (isLeft) {
                        sin(2.0 * PI * freq * localT) * exp(-localT * 10.0) * 0.9
                    } else {
                        (sin(2.0 * PI * freq * localT) * 0.5 + (rng.nextDouble() * 2.0 - 1.0) * 0.4) *
                            exp(-localT * 15.0)
                    }
                    if (isLeft) {
                        left += sig
                        right += sig * 0.1
                    } else {
                        right += sig
                        left += sig * 0.1
                    }
                }
            }

            val lSample = (left.coerceIn(-0.98, 0.98) * 32767.0).toInt().toShort()
            val rSample = (right.coerceIn(-0.98, 0.98) * 32767.0).toInt().toShort()
            val idx = i * 4
            pcm[idx] = (lSample.toInt() and 0xFF).toByte()
            pcm[idx + 1] = ((lSample.toInt() shr 8) and 0xFF).toByte()
            pcm[idx + 2] = (rSample.toInt() and 0xFF).toByte()
            pcm[idx + 3] = ((rSample.toInt() shr 8) and 0xFF).toByte()
        }

        val header = buildWavHeader(pcm.size, SAMPLE_RATE, 2, 16)
        FileOutputStream(target).use { out ->
            out.write(header)
            out.write(pcm)
        }
    }

    private fun buildWavHeader(
        dataSize: Int,
        sampleRate: Int,
        channels: Int,
        bitsPerSample: Int
    ): ByteArray {
        val byteRate = sampleRate * channels * bitsPerSample / 8
        val blockAlign = channels * bitsPerSample / 8
        val chunkSize = 36 + dataSize
        val out = ByteArrayOutputStream(44)
        fun writeStr(s: String) = out.write(s.toByteArray(Charsets.US_ASCII))
        fun writeInt(v: Int) {
            out.write(v and 0xFF)
            out.write((v shr 8) and 0xFF)
            out.write((v shr 16) and 0xFF)
            out.write((v shr 24) and 0xFF)
        }
        fun writeShort(v: Int) {
            out.write(v and 0xFF)
            out.write((v shr 8) and 0xFF)
        }
        writeStr("RIFF")
        writeInt(chunkSize)
        writeStr("WAVE")
        writeStr("fmt ")
        writeInt(16)
        writeShort(1)
        writeShort(channels)
        writeInt(sampleRate)
        writeInt(byteRate)
        writeShort(blockAlign)
        writeShort(bitsPerSample)
        writeStr("data")
        writeInt(dataSize)
        return out.toByteArray()
    }
}
