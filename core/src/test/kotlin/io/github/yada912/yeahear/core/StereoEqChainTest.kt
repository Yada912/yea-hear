package io.github.yada912.yeahear.core

import io.github.yada912.yeahear.core.audio.EqChannel
import io.github.yada912.yeahear.core.audio.LightweightSpectrum
import io.github.yada912.yeahear.core.audio.StereoEqChain
import io.github.yada912.yeahear.core.audio.StereoEqProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.math.sqrt

class StereoEqChainTest {
    @Test
    fun flatProfileTriggersZeroCpuBypass() {
        assertTrue(StereoEqChain.isBypass(StereoEqProfile()))
        assertFalse(StereoEqChain.isBypass(StereoEqProfile(balanceDb = -1.5f)))
        assertFalse(StereoEqChain.isBypass(StereoEqProfile(preampDb = -0.5f)))
        assertFalse(StereoEqChain.isBypass(StereoEqProfile().setBand(EqChannel.LEFT, 0, 2.0f)))
    }

    @Test
    fun linkedAndUnlinkedBandsBehaveIndependently() {
        val linked = StereoEqProfile().setBand(EqChannel.LEFT, 2, 4.5f)
        assertEquals(4.5f, linked.leftBands[2], 0.001f)
        assertEquals(4.5f, linked.rightBands[2], 0.001f)

        val unlinked = linked.withLinked(false).setBand(EqChannel.RIGHT, 2, -3.0f)
        assertEquals(4.5f, unlinked.leftBands[2], 0.001f)
        assertEquals(-3.0f, unlinked.rightBands[2], 0.001f)
    }

    @Test
    fun balanceIsAttenuationOnlyAndNeverBoostsAboveUnity() {
        val (lLeft, rLeft) = StereoEqChain.targetChannelGains(0f, -6f)
        assertEquals(1.0, lLeft, 1e-6)
        assertEquals(0.501187, rLeft, 1e-4)

        val (lRight, rRight) = StereoEqChain.targetChannelGains(0f, 6f)
        assertEquals(0.501187, lRight, 1e-4)
        assertEquals(1.0, rRight, 1e-6)
    }

    @Test
    fun independentLeftRightEqBoostsOnlySelectedChannel() {
        val rate = 48_000
        val frames = 4096
        val samples = FloatArray(frames * 2)
        for (i in 0 until frames) {
            val v = (0.25 * sin(2.0 * PI * 1000.0 * i / rate)).toFloat()
            samples[i * 2] = v
            samples[i * 2 + 1] = v
        }
        val profile = StereoEqProfile(linked = false, limiterEnabled = false)
            .setBand(EqChannel.LEFT, StereoEqChain.BANDS.indexOf(1000), 6.0f)

        val chain = StereoEqChain(rate, 2)
        chain.process(samples, samples.size, profile)

        val rmsL = channelRms(samples, 0, frames / 2, frames)
        val rmsR = channelRms(samples, 1, frames / 2, frames)
        // +6 dB is roughly 2x RMS on Left while Right stays ~1x.
        assertTrue("Expected Left ($rmsL) to be significantly louder than Right ($rmsR)", rmsL / rmsR > 1.8)
    }

    @Test
    fun limiterPreventsHardClippingAboveCeiling() {
        val rate = 48_000
        val frames = 2048
        val samples = FloatArray(frames * 2) { i ->
            (1.8 * sin(2.0 * PI * 440.0 * (i / 2) / rate)).toFloat()
        }
        val profile = StereoEqProfile(preampDb = 3.0f, limiterEnabled = true)
        StereoEqChain(rate, 2).process(samples, samples.size, profile)
        var maxSample = 0f
        for (i in 512 until samples.size) maxSample = maxOf(maxSample, abs(samples[i]))
        assertTrue("Expected limiter ceiling <= 0.96, got $maxSample", maxSample <= 0.96f)
    }

    @Test
    fun spectrumFftDetectsActiveEnergy() {
        val rate = 48_000
        val spectrum = LightweightSpectrum(rate)
        val samples = FloatArray(LightweightSpectrum.FFT_SIZE * 2)
        for (i in 0 until LightweightSpectrum.FFT_SIZE) {
            val v = (0.5 * sin(2.0 * PI * 1000.0 * i / rate)).toFloat()
            samples[i * 2] = v
            samples[i * 2 + 1] = v
        }
        val bars = spectrum.push(samples, samples.size, 2)
        assertNotNull(bars)
        assertEquals(LightweightSpectrum.BAR_COUNT, bars!!.size)
        val maxBar = bars.maxOrNull() ?: -100f
        assertTrue("Expected audible peak bar > -20 dB, got $maxBar", maxBar > -20f)
    }

    private fun channelRms(samples: FloatArray, channel: Int, fromFrame: Int, toFrame: Int): Double {
        var sum = 0.0
        for (f in fromFrame until toFrame) {
            val v = samples[f * 2 + channel].toDouble()
            sum += v * v
        }
        return sqrt(sum / (toFrame - fromFrame))
    }
}
