package io.github.yada912.yeahear.core

import io.github.yada912.yeahear.core.audio.StereoEqProfile
import io.github.yada912.yeahear.core.sync.ClockSyncFilter
import io.github.yada912.yeahear.core.sync.DriftAction
import io.github.yada912.yeahear.core.sync.DriftController
import io.github.yada912.yeahear.core.sync.SyncCodec
import io.github.yada912.yeahear.core.sync.SyncMessage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SyncProtocolTest {
    @Test
    fun syncMessagesRoundTripAsNdjson() {
        val msg: SyncMessage = SyncMessage.SetEqCommand(
            target = "peer-2",
            eq = StereoEqProfile(balanceDb = -1.5f, presetName = "Harman IEM"),
        )
        val wire = SyncCodec.encode(msg)
        assertTrue(!wire.contains('\n'))
        val decoded = SyncCodec.decode(wire)
        assertEquals(msg, decoded)
    }

    @Test
    fun clockFilterRejectsHighRttWifiSpike() {
        val filter = ClockSyncFilter(windowSize = 5, alpha = 0.5)
        // True offset is +1000 ms (host clock is 1000 ms ahead of client).
        filter.addMeasurement(clientSendMs = 100, hostRecvMs = 1105, hostSendMs = 1106, clientRecvMs = 111)
        assertEquals(1000.0, filter.offsetMs, 1.0)
        assertEquals(10L, filter.bestRttMs)

        // Asymmetric Wi-Fi spike with huge RTT should be ignored in favor of min-RTT sample.
        filter.addMeasurement(clientSendMs = 200, hostRecvMs = 1400, hostSendMs = 1401, clientRecvMs = 450)
        assertEquals(1000.0, filter.offsetMs, 1.0)
        assertEquals(10L, filter.bestRttMs)
    }

    @Test
    fun driftControllerUsesDeadbandSpeedNudgeAndHardSeek() {
        assertEquals(DriftAction.Hold, DriftController.evaluate(2.5, 5000))
        assertEquals(DriftAction.Hold, DriftController.evaluate(-3.9, 5000))

        val slowDown = DriftController.evaluate(20.0, 5000) as DriftAction.AdjustSpeed
        assertTrue("Expected speed < 1.0 when ahead, got ${slowDown.speed}", slowDown.speed < 1.0f)

        val speedUp = DriftController.evaluate(-20.0, 5000) as DriftAction.AdjustSpeed
        assertTrue("Expected speed > 1.0 when behind, got ${speedUp.speed}", speedUp.speed > 1.0f)

        assertEquals(DriftAction.HardSeek(5000), DriftController.evaluate(120.0, 5000))
        assertEquals(DriftAction.HardSeek(5000), DriftController.evaluate(-150.0, 5000))
    }
}
