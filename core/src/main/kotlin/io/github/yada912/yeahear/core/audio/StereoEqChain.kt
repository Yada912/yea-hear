package io.github.yada912.yeahear.core.audio

import kotlinx.serialization.Serializable
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin

/**
 * Independent Left/Right 10-band EQ profile with attenuation-only balance and optional peak limiter.
 * Negative [balanceDb] shifts perceived image Left by attenuating Right; positive shifts Right.
 */
@Serializable
data class StereoEqProfile(
    val leftBands: List<Float> = List(StereoEqChain.BANDS.size) { 0f },
    val rightBands: List<Float> = List(StereoEqChain.BANDS.size) { 0f },
    val linked: Boolean = true,
    val balanceDb: Float = 0f,
    val preampDb: Float = 0f,
    val limiterEnabled: Boolean = true,
    val presetName: String = "Flat",
) {
    fun normalized(): StereoEqProfile {
        val count = StereoEqChain.BANDS.size
        val clampedL = List(count) { i -> leftBands.getOrElse(i) { 0f }.coerceIn(StereoEqChain.MIN_DB, StereoEqChain.MAX_DB) }
        val clampedR = if (linked) clampedL else List(count) { i -> rightBands.getOrElse(i) { 0f }.coerceIn(StereoEqChain.MIN_DB, StereoEqChain.MAX_DB) }
        return copy(
            leftBands = clampedL,
            rightBands = clampedR,
            balanceDb = balanceDb.coerceIn(StereoEqChain.MIN_BALANCE_DB, StereoEqChain.MAX_BALANCE_DB),
            preampDb = preampDb.coerceIn(StereoEqChain.MIN_PREAMP_DB, StereoEqChain.MAX_PREAMP_DB),
        )
    }

    fun setBand(channel: EqChannel, index: Int, gainDb: Float): StereoEqProfile {
        if (index !in StereoEqChain.BANDS.indices) return this
        val value = gainDb.coerceIn(StereoEqChain.MIN_DB, StereoEqChain.MAX_DB)
        return when {
            linked || channel == EqChannel.BOTH -> copy(
                leftBands = leftBands.toMutableList().apply { this[index] = value },
                rightBands = rightBands.toMutableList().apply { this[index] = value },
                presetName = "Custom",
            )
            channel == EqChannel.LEFT -> copy(
                leftBands = leftBands.toMutableList().apply { this[index] = value },
                presetName = "Custom",
            )
            else -> copy(
                rightBands = rightBands.toMutableList().apply { this[index] = value },
                presetName = "Custom",
            )
        }
    }

    fun withLinked(enable: Boolean): StereoEqProfile =
        if (enable) copy(linked = true, rightBands = leftBands.toList())
        else copy(linked = false)
}

enum class EqChannel { BOTH, LEFT, RIGHT }

/** Single-channel Direct Form II Transposed biquad filter (zero allocations per sample). */
class ChannelBiquad {
    private var b0 = 1.0
    private var b1 = 0.0
    private var b2 = 0.0
    private var a1 = 0.0
    private var a2 = 0.0
    private var z1 = 0.0
    private var z2 = 0.0
    var active: Boolean = false
        private set

    fun configurePeak(sampleRate: Int, hz: Double, q: Double, gainDb: Double) {
        if (abs(gainDb) < StereoEqChain.EPSILON_DB || hz >= sampleRate * 0.49) {
            active = false
            return
        }
        val w0 = 2.0 * PI * hz / sampleRate
        val cosW0 = cos(w0)
        val alpha = sin(w0) / (2.0 * q)
        val a = 10.0.pow(gainDb / 40.0)
        val a0 = 1.0 + alpha / a
        b0 = (1.0 + alpha * a) / a0
        b1 = (-2.0 * cosW0) / a0
        b2 = (1.0 - alpha * a) / a0
        a1 = (-2.0 * cosW0) / a0
        a2 = (1.0 - alpha / a) / a0
        active = true
    }

    fun reset() {
        z1 = 0.0
        z2 = 0.0
    }

    fun step(x: Double): Double {
        if (!active) return x
        val y = b0 * x + z1
        z1 = b1 * x - a1 * y + z2
        z2 = b2 * x - a2 * y
        return y
    }
}

/**
 * Zero-allocation lookahead true-peak stereo limiter (linked channels preserve stereo imaging).
 * Default 64-frame lookahead = 1.33 ms at 48 kHz.
 */
class StereoLimiter(sampleRate: Int, private val channels: Int, ceilingDb: Double = -0.5) {
    private val ceiling = 10.0.pow(ceilingDb / 20.0)
    private val lookahead = LOOKAHEAD_FRAMES
    private val delay = FloatArray(lookahead * channels)
    private val allowed = DoubleArray(lookahead) { 1.0 }
    private val eased = DoubleArray(lookahead) { 1.0 }
    private var sum = lookahead.toDouble()
    private var level = 1.0
    private var at = 0
    private val release = 1.0 - exp(-1.0 / (0.12 * sampleRate.coerceAtLeast(8000)))

    fun reset() {
        delay.fill(0f)
        allowed.fill(1.0)
        eased.fill(1.0)
        sum = lookahead.toDouble()
        level = 1.0
        at = 0
    }

    fun process(samples: FloatArray, count: Int) {
        val frames = count / channels
        for (f in 0 until frames) {
            val base = f * channels
            var peak = 0.0
            for (c in 0 until channels) {
                val v = abs(samples[base + c].toDouble())
                if (v > peak) peak = v
            }
            allowed[at] = if (peak > ceiling) ceiling / peak else 1.0
            var lowest = 1.0
            for (i in 0 until lookahead) {
                val a = allowed[i]
                if (a < lowest) lowest = a
            }
            level = minOf(lowest, level + (1.0 - level) * release)
            sum += level - eased[at]
            eased[at] = level
            val gain = minOf(1.0, sum / lookahead)
            for (c in 0 until channels) {
                delay[baseWrap(at) * channels + c] = samples[base + c]
            }
            at = (at + 1) % lookahead
            for (c in 0 until channels) {
                samples[base + c] = (delay[at * channels + c] * gain).toFloat()
            }
        }
        var recomputed = 0.0
        for (i in 0 until lookahead) recomputed += eased[i]
        sum = recomputed
    }

    private fun baseWrap(i: Int) = i

    companion object {
        const val LOOKAHEAD_FRAMES = 64
    }
}

/**
 * Pure-Kotlin 10-band independent Left/Right parametric peaking EQ + attenuation-only balance + limiter.
 * Untouched bands (`abs(db) < 0.05`) are skipped completely; flat profiles trigger zero-CPU bypass.
 */
class StereoEqChain(private val sampleRate: Int, private val channels: Int) {
    private val leftFilters = Array(BANDS.size) { ChannelBiquad() }
    private val rightFilters = Array(BANDS.size) { ChannelBiquad() }
    private val limiter = StereoLimiter(sampleRate, channels.coerceAtLeast(1))
    private var lastProfile: StereoEqProfile? = null
    private var currentLeftGain = 1.0
    private var currentRightGain = 1.0
    private var activeLeftIndices = IntArray(0)
    private var activeRightIndices = IntArray(0)

    fun reset() {
        leftFilters.forEach { it.reset() }
        rightFilters.forEach { it.reset() }
        limiter.reset()
        lastProfile = null
        currentLeftGain = 1.0
        currentRightGain = 1.0
    }

    /** Processes interleaved float PCM in place. Zero heap allocations during steady state. */
    fun process(samples: FloatArray, count: Int, rawProfile: StereoEqProfile) {
        if (count <= 0 || channels <= 0) return
        val profile = rawProfile
        if (lastProfile != profile) {
            configure(profile)
        }
        if (isBypass(profile)) return

        val (targetL, targetR) = targetChannelGains(profile.preampDb, profile.balanceDb)
        val frames = count / channels
        val stepL = (targetL - currentLeftGain) / frames.coerceAtLeast(1)
        val stepR = (targetR - currentRightGain) / frames.coerceAtLeast(1)
        val activeL = activeLeftIndices
        val activeR = activeRightIndices

        for (f in 0 until frames) {
            currentLeftGain += stepL
            currentRightGain += stepR
            val base = f * channels
            // Channel 0 = Left (or Mono)
            var sL = samples[base].toDouble()
            for (k in activeL.indices) {
                sL = leftFilters[activeL[k]].step(sL)
            }
            samples[base] = (sL * currentLeftGain).toFloat()

            if (channels >= 2) {
                var sR = samples[base + 1].toDouble()
                for (k in activeR.indices) {
                    sR = rightFilters[activeR[k]].step(sR)
                }
                samples[base + 1] = (sR * currentRightGain).toFloat()
            }
            // Any extra surround channels get the average preamp/unity safely untouched.
        }
        currentLeftGain = targetL
        currentRightGain = targetR

        if (profile.limiterEnabled) {
            limiter.process(samples, count)
        }
    }

    private fun configure(profile: StereoEqProfile) {
        val norm = profile.normalized()
        lastProfile = profile
        val lIdx = mutableListOf<Int>()
        val rIdx = mutableListOf<Int>()
        for (i in BANDS.indices) {
            val hz = BANDS[i].toDouble()
            val dbL = norm.leftBands[i].toDouble()
            val dbR = norm.rightBands[i].toDouble()
            leftFilters[i].configurePeak(sampleRate, hz, DEFAULT_Q, dbL)
            rightFilters[i].configurePeak(sampleRate, hz, DEFAULT_Q, dbR)
            if (leftFilters[i].active) lIdx.add(i)
            if (rightFilters[i].active) rIdx.add(i)
        }
        activeLeftIndices = lIdx.toIntArray()
        activeRightIndices = rIdx.toIntArray()
    }

    companion object {
        val BANDS = listOf(31, 62, 125, 250, 500, 1000, 2000, 4000, 8000, 16000)
        const val DEFAULT_Q = 1.414
        const val EPSILON_DB = 0.05f
        const val MIN_DB = -12f
        const val MAX_DB = 12f
        const val MIN_BALANCE_DB = -12f
        const val MAX_BALANCE_DB = 12f
        const val MIN_PREAMP_DB = -12f
        const val MAX_PREAMP_DB = 6f

        /** True when all bands, preamp, and balance are effectively zero (enables zero-CPU pass-through). */
        fun isBypass(profile: StereoEqProfile): Boolean {
            if (abs(profile.balanceDb) >= EPSILON_DB) return false
            if (abs(profile.preampDb) >= EPSILON_DB) return false
            for (i in BANDS.indices) {
                if (abs(profile.leftBands.getOrElse(i) { 0f }) >= EPSILON_DB) return false
                if (abs(profile.rightBands.getOrElse(i) { 0f }) >= EPSILON_DB) return false
            }
            return true
        }

        /**
         * Computes linear Left/Right gains using attenuation-only balance so shifting L/R never
         * boosts a channel into digital clipping.
         */
        fun targetChannelGains(preampDb: Float, balanceDb: Float): Pair<Double, Double> {
            val preamp = 10.0.pow(preampDb.coerceIn(MIN_PREAMP_DB, MAX_PREAMP_DB) / 20.0)
            val clampedBal = balanceDb.coerceIn(MIN_BALANCE_DB, MAX_BALANCE_DB).toDouble()
            val leftGain = if (clampedBal > 0.0) preamp * 10.0.pow(-clampedBal / 20.0) else preamp
            val rightGain = if (clampedBal < 0.0) preamp * 10.0.pow(clampedBal / 20.0) else preamp
            return leftGain to rightGain
        }

        fun formatBandLabel(hz: Int): String =
            if (hz < 1000) "$hz" else "${hz / 1000}k"

        fun formatBalanceReadout(balanceDb: Float): String = when {
            abs(balanceDb) < 0.05f -> "0.0 dB C"
            balanceDb < 0f -> "L ${"%.1f".format(java.util.Locale.US, abs(balanceDb))} dB"
            else -> "R ${"%.1f".format(java.util.Locale.US, balanceDb)} dB"
        }

        private fun preset(name: String, bands: List<Float>, preampDb: Float = 0f): StereoEqProfile =
            StereoEqProfile(
                leftBands = bands,
                rightBands = bands,
                linked = true,
                balanceDb = 0f,
                preampDb = preampDb,
                limiterEnabled = true,
                presetName = name,
            )

        val PRESETS: List<StereoEqProfile> = listOf(
            preset("Flat", List(10) { 0f }, 0f),
            preset("Harman IEM", listOf(3.0f, 3.5f, 1.5f, 0.0f, -0.5f, 0.0f, 1.5f, 2.5f, 1.5f, 0.5f), -2.5f),
            preset("Bass Shelf", listOf(5.0f, 4.5f, 2.5f, 0.5f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f), -3.5f),
            preset("Vocal Clarity", listOf(-1.5f, -1.0f, -0.5f, 0.0f, 1.0f, 2.5f, 3.0f, 2.0f, 0.5f, 0.0f), -2.0f),
            preset("Late Night", listOf(2.5f, 2.0f, 0.5f, -1.0f, -1.0f, 0.0f, 0.5f, 1.0f, 0.5f, -0.5f), -1.5f),
            preset("Studio", listOf(0.5f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.5f, 0.5f, 1.0f, 0.5f), -1.0f),
        )
    }
}

/**
 * Lightweight 1024-sample radix-2 FFT producing 24 log-spaced dB bars.
 * Only fed by the audio processor while the Equalizer screen is actively visible on screen.
 */
class LightweightSpectrum(private val sampleRate: Int) {
    private val ring = FloatArray(FFT_SIZE)
    private var at = 0
    private var fresh = 0
    private val re = DoubleArray(FFT_SIZE)
    private val im = DoubleArray(FFT_SIZE)
    private val window = DoubleArray(FFT_SIZE) { 0.5 - 0.5 * cos(2.0 * PI * it / FFT_SIZE) }
    private val output = FloatArray(BAR_COUNT) { FLOOR_DB }

    fun push(samples: FloatArray, count: Int, channels: Int): FloatArray? {
        if (channels <= 0 || count <= 0) return null
        val frames = count / channels
        for (f in 0 until frames) {
            val base = f * channels
            var mono = 0f
            for (c in 0 until channels) mono += samples[base + c]
            ring[at] = mono / channels
            at = (at + 1) % FFT_SIZE
        }
        fresh += frames
        if (fresh < HOP_SIZE) return null
        fresh = 0

        for (i in 0 until FFT_SIZE) {
            re[i] = ring[(at + i) % FFT_SIZE] * window[i]
            im[i] = 0.0
        }
        fft()

        val hzPerBin = sampleRate.toDouble() / FFT_SIZE
        val norm = (FFT_SIZE / 4.0) * (FFT_SIZE / 4.0)
        val half = FFT_SIZE / 2
        for (b in 0 until BAR_COUNT) {
            val fLo = bandFreq(b.toDouble())
            val fHi = bandFreq(b + 1.0)
            val iLo = (fLo / hzPerBin).toInt().coerceIn(1, half - 1)
            val iHi = (fHi / hzPerBin).toInt().coerceIn(iLo, half - 1)
            var peakPower = 0.0
            for (i in iLo..iHi) {
                val p = (re[i] * re[i] + im[i] * im[i]) / norm
                if (p > peakPower) peakPower = p
            }
            val db = (10.0 * log10(peakPower + 1e-12)).toFloat().coerceIn(FLOOR_DB, 0f)
            output[b] = db
        }
        return output.copyOf()
    }

    private fun fft() {
        var j = 0
        for (i in 1 until FFT_SIZE) {
            var bit = FFT_SIZE shr 1
            while (j and bit != 0) {
                j = j xor bit
                bit = bit shr 1
            }
            j = j xor bit
            if (i < j) {
                val tr = re[i]; re[i] = re[j]; re[j] = tr
                val ti = im[i]; im[i] = im[j]; im[j] = ti
            }
        }
        var len = 2
        while (len <= FFT_SIZE) {
            val half = len / 2
            val angle = -2.0 * PI / len
            for (k in 0 until half) {
                val wr = cos(angle * k)
                val wi = sin(angle * k)
                var i = k
                while (i < FFT_SIZE) {
                    val r = re[i + half] * wr - im[i + half] * wi
                    val m = re[i + half] * wi + im[i + half] * wr
                    re[i + half] = re[i] - r
                    im[i + half] = im[i] - m
                    re[i] += r
                    im[i] += m
                    i += len
                }
            }
            len *= 2
        }
    }

    companion object {
        const val FFT_SIZE = 1024
        const val HOP_SIZE = 1024
        const val BAR_COUNT = 24
        const val FLOOR_DB = -84f

        fun bandFreq(bar: Double): Double = 28.0 * (18000.0 / 28.0).pow(bar / BAR_COUNT)

        fun logPosition(hz: Double): Float =
            (log10(hz.coerceIn(20.0, 20_000.0) / 20.0) / 3.0).toFloat().coerceIn(0f, 1f)
    }
}
