package io.github.yada912.yeahear.engine.audio

import android.content.Context
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.sin

/**
 * Generates a short, pleasant stereo test WAV in app cache so users and testers can immediately
 * verify playback, looping, independent L/R EQ bands, and L/R balance completely offline.
 */
object TestToneGenerator {
    private const val SAMPLE_RATE = 48_000
    private const val CHANNELS = 2
    private const val DURATION_SEC = 16

    fun ensureStereoTestWav(context: Context): File {
        val file = File(context.cacheDir, "yea_hear_stereo_test.wav")
        if (file.exists() && file.length() > 44L) return file

        val totalFrames = SAMPLE_RATE * DURATION_SEC
        val dataBytes = totalFrames * CHANNELS * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray())
            putInt(36 + dataBytes)
            put("WAVEfmt ".toByteArray())
            putInt(16)
            putShort(1) // PCM
            putShort(CHANNELS.toShort())
            putInt(SAMPLE_RATE)
            putInt(SAMPLE_RATE * CHANNELS * 2)
            putShort((CHANNELS * 2).toShort())
            putShort(16)
            put("data".toByteArray())
            putInt(dataBytes)
        }.array()

        val chunkFrames = 2048
        val pcm = ByteBuffer.allocate(chunkFrames * CHANNELS * 2).order(ByteOrder.LITTLE_ENDIAN)

        FileOutputStream(file).use { out ->
            out.write(header)
            var frame = 0
            while (frame < totalFrames) {
                val n = minOf(chunkFrames, totalFrames - frame)
                pcm.clear()
                for (i in 0 until n) {
                    val idx = frame + i
                    val t = idx.toDouble() / SAMPLE_RATE
                    // Warm A-minor 9 chord with subtle stereo separation so L/R balance & EQ are unmistakable.
                    val sub = 0.22 * sin(2.0 * PI * 110.0 * t)
                    val fifth = 0.16 * sin(2.0 * PI * 164.81 * t)
                    val third = 0.15 * sin(2.0 * PI * 261.63 * t)
                    val seventh = 0.12 * sin(2.0 * PI * 392.0 * t)
                    val air = 0.10 * sin(2.0 * PI * 493.88 * t)
                    val shimmerL = 0.08 * sin(2.0 * PI * 1975.53 * t) * (0.5 + 0.5 * sin(2.0 * PI * 0.25 * t))
                    val shimmerR = 0.08 * sin(2.0 * PI * 2637.02 * t) * (0.5 + 0.5 * sin(2.0 * PI * 0.33 * t))
                    val fade = when {
                        t < 0.25 -> t / 0.25
                        t > DURATION_SEC - 0.25 -> ((DURATION_SEC - t) / 0.25).coerceAtLeast(0.0)
                        else -> 1.0
                    }
                    val left = ((sub + fifth + third + shimmerL) * fade * 0.72).coerceIn(-0.98, 0.98)
                    val right = ((sub + fifth + seventh + air + shimmerR) * fade * 0.72).coerceIn(-0.98, 0.98)
                    pcm.putShort((left * 32767.0).toInt().toShort())
                    pcm.putShort((right * 32767.0).toInt().toShort())
                }
                out.write(pcm.array(), 0, n * CHANNELS * 2)
                frame += n
            }
        }
        return file
    }
}
