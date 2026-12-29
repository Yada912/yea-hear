package io.github.yada912.yeahear.engine.audio

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import io.github.yada912.yeahear.core.audio.LightweightSpectrum
import io.github.yada912.yeahear.core.audio.StereoEqChain
import io.github.yada912.yeahear.core.audio.StereoEqProfile
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Zero-allocation Float PCM Media3 AudioProcessor powering independent 10-band L/R EQ and
 * attenuation-only balance.
 *
 * When the active EQ profile is flat and no UI spectrum listener is attached, [isActive] returns
 * false so ExoPlayer completely bypasses this processor (true zero-CPU pass-through).
 */
@UnstableApi
class StereoEqAudioProcessor : BaseAudioProcessor() {
    @Volatile
    private var profile: StereoEqProfile = StereoEqProfile()

    @Volatile
    private var spectrumListener: ((FloatArray) -> Unit)? = null

    private var chain: StereoEqChain? = null
    private var spectrum: LightweightSpectrum? = null
    private var scratch: FloatArray = FloatArray(0)

    fun updateProfile(next: StereoEqProfile) {
        profile = next
    }

    fun currentProfile(): StereoEqProfile = profile

    fun setSpectrumListener(listener: ((FloatArray) -> Unit)?) {
        spectrumListener = listener
    }

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        if (inputAudioFormat.encoding == C.ENCODING_INVALID || inputAudioFormat.channelCount <= 0) {
            return AudioProcessor.AudioFormat.NOT_SET
        }
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT &&
            inputAudioFormat.encoding != C.ENCODING_PCM_FLOAT &&
            inputAudioFormat.encoding != C.ENCODING_PCM_24BIT &&
            inputAudioFormat.encoding != C.ENCODING_PCM_32BIT
        ) {
            return AudioProcessor.AudioFormat.NOT_SET
        }
        chain = StereoEqChain(inputAudioFormat.sampleRate, inputAudioFormat.channelCount)
        spectrum = LightweightSpectrum(inputAudioFormat.sampleRate)
        return AudioProcessor.AudioFormat(
            inputAudioFormat.sampleRate,
            inputAudioFormat.channelCount,
            C.ENCODING_PCM_FLOAT,
        )
    }

    override fun isActive(): Boolean {
        if (!super.isActive()) return false
        return !StereoEqChain.isBypass(profile) || spectrumListener != null
    }

    override fun onFlush(streamMetadata: AudioProcessor.StreamMetadata) {
        chain?.reset()
    }

    override fun onReset() {
        chain = null
        spectrum = null
        scratch = FloatArray(0)
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        val encoding = inputAudioFormat.encoding
        val bytesPerSample = when (encoding) {
            C.ENCODING_PCM_16BIT -> 2
            C.ENCODING_PCM_24BIT -> 3
            C.ENCODING_PCM_32BIT, C.ENCODING_PCM_FLOAT -> 4
            else -> return
        }
        val sampleCount = remaining / bytesPerSample
        if (sampleCount <= 0) return

        if (scratch.size < sampleCount) {
            scratch = FloatArray(sampleCount)
        }
        val buf = scratch
        inputBuffer.order(ByteOrder.LITTLE_ENDIAN)

        when (encoding) {
            C.ENCODING_PCM_FLOAT -> {
                val floatBuf = inputBuffer.asFloatBuffer()
                floatBuf.get(buf, 0, sampleCount)
                inputBuffer.position(inputBuffer.position() + sampleCount * 4)
            }
            C.ENCODING_PCM_16BIT -> {
                val scale = 1f / 32768f
                for (i in 0 until sampleCount) {
                    buf[i] = inputBuffer.short * scale
                }
            }
            C.ENCODING_PCM_24BIT -> {
                val scale = 1f / 8_388_608f
                for (i in 0 until sampleCount) {
                    val b0 = inputBuffer.get().toInt() and 0xFF
                    val b1 = inputBuffer.get().toInt() and 0xFF
                    val b2 = inputBuffer.get().toInt()
                    val v = (b2 shl 16) or (b1 shl 8) or b0
                    buf[i] = v * scale
                }
            }
            C.ENCODING_PCM_32BIT -> {
                val scale = 1f / 2_147_483_648f
                for (i in 0 until sampleCount) {
                    buf[i] = inputBuffer.int * scale
                }
            }
        }

        val activeProfile = profile
        if (!StereoEqChain.isBypass(activeProfile)) {
            chain?.process(buf, sampleCount, activeProfile)
        }

        val listener = spectrumListener
        if (listener != null) {
            val bars = spectrum?.push(buf, sampleCount, inputAudioFormat.channelCount)
            if (bars != null) listener(bars)
        }

        val outBytes = sampleCount * 4
        val output = replaceOutputBuffer(outBytes).order(ByteOrder.LITTLE_ENDIAN)
        output.asFloatBuffer().put(buf, 0, sampleCount)
        output.position(outBytes)
        output.flip()
    }
}
