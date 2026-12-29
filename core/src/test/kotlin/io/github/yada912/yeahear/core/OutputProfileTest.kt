package io.github.yada912.yeahear.core

import io.github.yada912.yeahear.core.audio.EqChannel
import io.github.yada912.yeahear.core.audio.StereoEqProfile
import io.github.yada912.yeahear.core.device.AudioOutputDescriptor
import io.github.yada912.yeahear.core.device.OutputKeyResolver
import io.github.yada912.yeahear.core.device.OutputKind
import io.github.yada912.yeahear.core.device.OutputProfileManager
import io.github.yada912.yeahear.core.device.OutputProfileStoreData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OutputProfileTest {
    @Test
    fun keysAreDeterministicAndPriorityPrefersUsbOverWiredOverBtOverSpeaker() {
        val usbKey = OutputKeyResolver.resolve(OutputKind.USB_DAC, "Qudelix-5K", usbVendorId = 0x1234, usbProductId = 0x00ab)
        assertEquals("usb:1234:00ab:qudelix_5k", usbKey)
        assertEquals("speaker:builtin", OutputKeyResolver.resolve(OutputKind.SPEAKER))
        assertEquals("wired:headphones", OutputKeyResolver.resolve(OutputKind.WIRED_HEADPHONES))
        assertEquals("bt:aa_bb_cc_dd_ee_ff", OutputKeyResolver.resolve(OutputKind.BLUETOOTH_A2DP, btAddressOrName = "AA:BB:CC:DD:EE:FF"))

        assertTrue(OutputKeyResolver.priority(OutputKind.USB_DAC) > OutputKeyResolver.priority(OutputKind.WIRED_HEADPHONES))
        assertTrue(OutputKeyResolver.priority(OutputKind.WIRED_HEADPHONES) > OutputKeyResolver.priority(OutputKind.BLUETOOTH_A2DP))
        assertTrue(OutputKeyResolver.priority(OutputKind.BLUETOOTH_A2DP) > OutputKeyResolver.priority(OutputKind.SPEAKER))
    }

    @Test
    fun distinctDevicesKeepSeparateEqAndAnalogSlotsWork() {
        val wired = AudioOutputDescriptor("wired:headphones", "3.5mm", OutputKind.WIRED_HEADPHONES)
        val bt = AudioOutputDescriptor("bt:sony_wh1000", "WH-1000XM5", OutputKind.BLUETOOTH_A2DP)

        var store = OutputProfileStoreData()
        val wiredEq = StereoEqProfile(linked = false, balanceDb = -2.0f).setBand(EqChannel.LEFT, 0, 3.0f)
        val btEq = StereoEqProfile(balanceDb = 1.5f).setBand(EqChannel.BOTH, 9, -2.0f)

        store = OutputProfileManager.updateEq(store, wired, wiredEq)
        store = OutputProfileManager.updateEq(store, bt, btEq)

        assertEquals(-2.0f, store.profiles.getValue(wired.key).eq.balanceDb, 0.001f)
        assertEquals(1.5f, store.profiles.getValue(bt.key).eq.balanceDb, 0.001f)

        // Add second IEM slot on the same 3.5mm jack
        store = OutputProfileManager.selectSlot(store, wired, "Moondrop Chu")
        val chuEq = StereoEqProfile(presetName = "Chu").setBand(EqChannel.BOTH, 1, 2.5f)
        store = OutputProfileManager.updateEq(store, wired, chuEq)
        assertEquals("Moondrop Chu", store.profiles.getValue(wired.key).activeSlot)

        // Switch back to Default slot and verify original EQ is intact
        store = OutputProfileManager.selectSlot(store, wired, "Default")
        assertEquals(-2.0f, store.profiles.getValue(wired.key).eq.balanceDb, 0.001f)
    }
}
