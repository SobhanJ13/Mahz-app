package com.example.audio

import android.content.Context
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
        // Clean up legacy v1 demo files if present
        listOf("beat_club_124.wav", "beat_bass_105.wav", "beat_stereo_128.wav").forEach { oldName ->
            runCatching { File(dir, oldName).takeIf { it.exists() }?.delete() }
        }

        val specs = listOf(
            Triple("beat_club_124_v2.wav", "بیت کلاب هوشمند · با اوج‌گیری و دراپ (۱۲۴ BPM)", 1),
            Triple("beat_bass_105_v2.wav", "باس سنگین خودرو (۱۰۵ BPM)", 2),
            Triple("beat_stereo_128_v2.wav", "تست استریو چپ و راست (۱۲۸ BPM)", 3)
        )
        specs.map { (fileName, title, mode) ->
            val file = File(dir, fileName)
            val durationSec = if (mode == 1) 20 else 16
            if (!file.exists() || file.length() < 1024) {
                generateWav(file, mode, durationSec)
            }
            AudioTrackItem(
                id = "demo_$mode",
                title = title,
                uri = file.toUri(),
                durationMs = durationSec * 1000L,
                isBuiltInDemo = true
            )
        }
    }

    private fun generateWav(target: File, mode: Int, durationSec: Int) {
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
            val barIndex = stepIndex / 8

            var left = 0.0
            var right = 0.0

            when (mode) {
                1 -> {
                    // Structured 10-bar club track: Groove (bars 0-3) -> Build-up (bars 4-5) -> Heavy Drop (bars 6-9)
                    val isGroove = barIndex < 4
                    val isBuildup = barIndex in 4..5
                    val isDrop = barIndex >= 6

                    val isQuarter = stepIndex % 2 == 0
                    val isOffbeat = stepIndex % 2 == 1
                    val isSnareBeat = stepIndex % 4 == 2

                    if (isGroove || isDrop) {
                        if (isQuarter) {
                            val punchGain = if (isDrop) 0.96 else 0.78
                            val freq = 46.0 + 102.0 * exp(-localT * 28.0)
                            val kick = sin(2.0 * PI * freq * localT) * exp(-localT * 10.5) * punchGain
                            left += kick
                            right += kick
                        }
                        if (isSnareBeat) {
                            val noise = (rng.nextDouble() * 2.0 - 1.0) * exp(-localT * 17.0) * (if (isDrop) 0.52 else 0.36)
                            val body = sin(2.0 * PI * 320.0 * localT) * exp(-localT * 22.0) * 0.30
                            left += noise + body
                            right += noise + body
                        }
                        if (isOffbeat) {
                            val hat = (rng.nextDouble() * 2.0 - 1.0) * exp(-localT * 28.0) * (if (isDrop) 0.44 else 0.28)
                            val sparkle = sin(2.0 * PI * 4200.0 * localT) * exp(-localT * 32.0) * 0.24
                            left += hat + sparkle
                            right += hat + sparkle
                        }
                        val notes = if (isDrop) doubleArrayOf(220.0, 261.63, 329.63, 440.0) else doubleArrayOf(196.0, 220.0, 261.63, 293.66)
                        val note = notes[stepIndex % notes.size]
                        val synth = sin(2.0 * PI * note * localT) * exp(-localT * 8.5) * (if (isDrop) 0.30 else 0.16)
                        left += synth
                        right += synth
                    } else if (isBuildup) {
                        // Rising snare roll + pitch riser to trigger BUILDUP -> DROP transition!
                        val buildProgress = ((stepIndex - 32) / 16.0).coerceIn(0.0, 1.0)
                        val rollFreq = if (barIndex == 4) 1 else 2 // doubles in bar 5
                        val subStep = if (rollFreq == 1) localT else (localT % (stepSec * 0.5))
                        val snare = (rng.nextDouble() * 2.0 - 1.0) * exp(-subStep * 20.0) * (0.28 + buildProgress * 0.45)
                        val riserFreq = 180.0 + buildProgress * 780.0
                        val riser = sin(2.0 * PI * riserFreq * t) * (0.12 + buildProgress * 0.25)
                        val hat = sin(2.0 * PI * 3600.0 * subStep) * exp(-subStep * 24.0) * 0.22
                        left += snare + riser + hat
                        right += snare + riser + hat
                    }
                }

                2 -> {
                    // Heavy sub bass + crisp double clap
                    val isSub = stepIndex % 4 == 0 || stepIndex % 4 == 2
                    val isClap = stepIndex % 4 == 3
                    if (isSub) {
                        val sub = sin(2.0 * PI * 54.0 * localT) * exp(-localT * 4.5) * 0.92
                        left += sub
                        right += sub
                    }
                    if (isClap) {
                        val clap = (rng.nextDouble() * 2.0 - 1.0) * exp(-localT * 18.0) * 0.65
                        val tone = sin(2.0 * PI * 1450.0 * localT) * exp(-localT * 20.0) * 0.35
                        left += clap + tone
                        right += clap + tone
                    }
                }

                else -> {
                    // Alternating left/right stereo hits for testing stereo mode
                    val isLeft = stepIndex % 2 == 0
                    val freq = if (isLeft) 92.0 + 70.0 * exp(-localT * 22.0) else 1900.0
                    val sig = if (isLeft) {
                        sin(2.0 * PI * freq * localT) * exp(-localT * 10.0) * 0.9
                    } else {
                        (sin(2.0 * PI * freq * localT) * 0.5 + (rng.nextDouble() * 2.0 - 1.0) * 0.4) *
                            exp(-localT * 15.0)
                    }
                    if (isLeft) {
                        left += sig
                        right += sig * 0.08
                    } else {
                        right += sig
                        left += sig * 0.08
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
