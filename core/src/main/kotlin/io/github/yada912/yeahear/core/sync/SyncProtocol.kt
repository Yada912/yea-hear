package io.github.yada912.yeahear.core.sync

import io.github.yada912.yeahear.core.audio.StereoEqProfile
import io.github.yada912.yeahear.core.playback.Track
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.math.abs

@Serializable
enum class SyncRole { OFF, HOST, CLIENT }

@Serializable
sealed interface SyncMessage {
    @Serializable
    @SerialName("hello")
    data class Hello(
        val peerId: String,
        val deviceName: String,
        val outputName: String,
        val role: SyncRole,
    ) : SyncMessage

    @Serializable
    @SerialName("clock_ping")
    data class ClockPing(
        val seq: Long,
        val clientSendMs: Long,
    ) : SyncMessage

    @Serializable
    @SerialName("clock_pong")
    data class ClockPong(
        val seq: Long,
        val clientSendMs: Long,
        val hostRecvMs: Long,
        val hostSendMs: Long,
    ) : SyncMessage

    @Serializable
    @SerialName("play_at_epoch")
    data class PlayAtEpoch(
        val target: String = BROADCAST_TARGET,
        val track: Track,
        val positionMs: Long,
        val targetHostEpochMs: Long,
    ) : SyncMessage

    @Serializable
    @SerialName("pause")
    data class PauseCommand(
        val target: String = BROADCAST_TARGET,
        val positionMs: Long,
    ) : SyncMessage

    @Serializable
    @SerialName("seek")
    data class SeekCommand(
        val target: String = BROADCAST_TARGET,
        val positionMs: Long,
        val targetHostEpochMs: Long,
    ) : SyncMessage

    @Serializable
    @SerialName("set_volume")
    data class SetVolumeCommand(
        val target: String = BROADCAST_TARGET,
        val volume01: Float,
    ) : SyncMessage

    @Serializable
    @SerialName("set_eq")
    data class SetEqCommand(
        val target: String = BROADCAST_TARGET,
        val eq: StereoEqProfile,
    ) : SyncMessage

    @Serializable
    @SerialName("set_balance")
    data class SetBalanceCommand(
        val target: String = BROADCAST_TARGET,
        val balanceDb: Float,
    ) : SyncMessage

    @Serializable
    @SerialName("peer_status")
    data class PeerStatus(
        val peerId: String,
        val deviceName: String,
        val outputName: String,
        val volume01: Float,
        val balanceDb: Float,
        val eqPresetName: String,
        val driftMs: Double,
        val rttMs: Long,
        val isPlaying: Boolean,
    ) : SyncMessage

    companion object {
        const val BROADCAST_TARGET = "*"
        const val DEFAULT_CONTROL_PORT = 41720
        const val DEFAULT_CLOCK_PORT = 41721
        const val NSD_SERVICE_TYPE = "_yeahear._tcp."
    }
}

object SyncCodec {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        classDiscriminator = "type"
    }

    fun encode(message: SyncMessage): String = json.encodeToString(message)

    fun decode(line: String): SyncMessage? =
        runCatching { json.decodeFromString<SyncMessage>(line.trim()) }.getOrNull()
}

data class ClockSample(
    val offsetMs: Double,
    val rttMs: Long,
)

/**
 * NTP-style 4-timestamp clock offset filter using a rolling minimum-RTT window + EWMA smoothing.
 * Selecting the lowest-RTT sample strongly rejects asymmetric Wi-Fi jitter spikes.
 */
class ClockSyncFilter(
    private val windowSize: Int = 8,
    private val alpha: Double = 0.25,
) {
    private val samples = ArrayDeque<ClockSample>()
    var offsetMs: Double = 0.0
        private set
    var bestRttMs: Long = Long.MAX_VALUE
        private set
    private var initialized = false

    fun addMeasurement(clientSendMs: Long, hostRecvMs: Long, hostSendMs: Long, clientRecvMs: Long): ClockSample {
        val rtt = ((clientRecvMs - clientSendMs) - (hostSendMs - hostRecvMs)).coerceAtLeast(0L)
        val rawOffset = ((hostRecvMs - clientSendMs) + (hostSendMs - clientRecvMs)) / 2.0
        val sample = ClockSample(rawOffset, rtt)
        if (samples.size >= windowSize) samples.removeFirst()
        samples.addLast(sample)

        val best = samples.minByOrNull { it.rttMs } ?: sample
        bestRttMs = best.rttMs
        offsetMs = if (!initialized) {
            initialized = true
            best.offsetMs
        } else {
            offsetMs + alpha * (best.offsetMs - offsetMs)
        }
        return sample
    }

    fun reset() {
        samples.clear()
        offsetMs = 0.0
        bestRttMs = Long.MAX_VALUE
        initialized = false
    }

    fun toHostTimeMs(localMonotonicMs: Long): Long = localMonotonicMs + Math.round(offsetMs)
}

sealed interface DriftAction {
    /** Within deadband: speed stays 1.0 so ExoPlayer's Sonic resampler uses zero extra CPU. */
    data object Hold : DriftAction
    data class AdjustSpeed(val speed: Float) : DriftAction
    data class HardSeek(val targetPosMs: Long) : DriftAction
}

/**
 * Deadband proportional drift controller.
 * - `|drift| < 4 ms`: Hold at 1.0x (zero resampling overhead).
 * - `4..80 ms`: gentle ±1.5% speed nudge to converge smoothly without audible pitch jump.
 * - `> 80 ms`: hard seek to target presentation position.
 */
object DriftController {
    const val DEADBAND_MS = 4.0
    const val HARD_SEEK_MS = 80.0
    const val PROPORTIONAL_GAIN = 0.00025
    const val MIN_SPEED = 0.985f
    const val MAX_SPEED = 1.015f

    /** @param driftMs `actualPositionMs - expectedPositionMs` (positive means device is ahead). */
    fun evaluate(driftMs: Double, expectedPositionMs: Long): DriftAction {
        val magnitude = abs(driftMs)
        return when {
            magnitude < DEADBAND_MS -> DriftAction.Hold
            magnitude <= HARD_SEEK_MS -> {
                val factor = (1.0 - driftMs * PROPORTIONAL_GAIN).coerceIn(MIN_SPEED.toDouble(), MAX_SPEED.toDouble())
                DriftAction.AdjustSpeed(factor.toFloat())
            }
            else -> DriftAction.HardSeek(expectedPositionMs.coerceAtLeast(0L))
        }
    }
}
