package io.github.yada912.yeahear.engine.device

import android.content.Context
import android.hardware.usb.UsbManager
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import io.github.yada912.yeahear.core.device.AudioOutputDescriptor
import io.github.yada912.yeahear.core.device.OutputKeyResolver
import io.github.yada912.yeahear.core.device.OutputKind
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class OutputRouteState(
    val active: AudioOutputDescriptor,
    val available: List<AudioOutputDescriptor>,
)

/**
 * Watches wired (3.5mm, line-out, USB-C DAC), Bluetooth (A2DP, LE Audio), and built-in speaker
 * outputs via [AudioDeviceCallback] and enriches USB DAC entries with [UsbManager] VID:PID so
 * per-device EQ profiles remain stable across unplug/replug and reboots.
 */
class AudioOutputMonitor(context: Context) {
    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val usbManager = appContext.getSystemService(Context.USB_SERVICE) as? UsbManager
    private val handler = Handler(Looper.getMainLooper())

    private val defaultSpeaker = AudioOutputDescriptor(
        key = OutputKeyResolver.resolve(OutputKind.SPEAKER),
        displayName = "Phone Speaker",
        kind = OutputKind.SPEAKER,
        isWired = false,
        active = true,
    )

    private val _state = MutableStateFlow(OutputRouteState(defaultSpeaker, listOf(defaultSpeaker)))
    val state: StateFlow<OutputRouteState> = _state.asStateFlow()

    private var registered = false

    private val callback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) = refresh()
        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) = refresh()
    }

    fun start() {
        if (registered) return
        registered = true
        audioManager.registerAudioDeviceCallback(callback, handler)
        refresh()
    }

    fun stop() {
        if (!registered) return
        registered = false
        audioManager.unregisterAudioDeviceCallback(callback)
    }

    fun refresh() {
        val raw = runCatching { audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS) }.getOrNull().orEmpty()
        val usbDevices = runCatching { usbManager?.deviceList?.values?.toList().orEmpty() }.getOrDefault(emptyList())
        val map = LinkedHashMap<String, AudioOutputDescriptor>()

        for (info in raw) {
            val kind = mapKind(info.type) ?: continue
            val product = info.productName?.toString()?.trim().orEmpty()
            val address = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                runCatching { info.address }.getOrDefault("")
            } else {
                ""
            }

            var vid: Int? = null
            var pid: Int? = null
            var label = product.ifBlank { kind.label }

            if (kind == OutputKind.USB_DAC) {
                val matchedUsb = usbDevices.firstOrNull { dev ->
                    val usbName = dev.productName.orEmpty()
                    product.isNotBlank() && usbName.isNotBlank() &&
                        (usbName.contains(product, ignoreCase = true) || product.contains(usbName, ignoreCase = true))
                } ?: usbDevices.firstOrNull()
                if (matchedUsb != null) {
                    vid = matchedUsb.vendorId
                    pid = matchedUsb.productId
                    label = matchedUsb.productName?.trim().takeIf { !it.isNullOrBlank() } ?: label
                }
            }

            val key = OutputKeyResolver.resolve(
                kind = kind,
                productName = label,
                btAddressOrName = if (kind == OutputKind.BLUETOOTH_A2DP || kind == OutputKind.BLUETOOTH_LE) {
                    address.ifBlank { label }
                } else {
                    ""
                },
                usbVendorId = vid,
                usbProductId = pid,
            )
            if (key !in map) {
                map[key] = AudioOutputDescriptor(
                    key = key,
                    displayName = if (kind == OutputKind.SPEAKER) "Phone Speaker" else label,
                    kind = kind,
                    isWired = kind.isWired,
                    active = false,
                )
            }
        }

        if (map.isEmpty()) {
            map[defaultSpeaker.key] = defaultSpeaker
        }

        val sorted = map.values.sortedByDescending { OutputKeyResolver.priority(it.kind) }
        val activeKey = sorted.first().key
        val marked = sorted.map { it.copy(active = it.key == activeKey) }
        _state.value = OutputRouteState(
            active = marked.first { it.active },
            available = marked,
        )
    }

    private fun mapKind(type: Int): OutputKind? = when (type) {
        AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> OutputKind.SPEAKER
        AudioDeviceInfo.TYPE_WIRED_HEADPHONES -> OutputKind.WIRED_HEADPHONES
        AudioDeviceInfo.TYPE_WIRED_HEADSET -> OutputKind.WIRED_HEADSET
        AudioDeviceInfo.TYPE_LINE_ANALOG, AudioDeviceInfo.TYPE_AUX_LINE -> OutputKind.WIRED_LINE_OUT
        AudioDeviceInfo.TYPE_USB_DEVICE, AudioDeviceInfo.TYPE_USB_HEADSET -> OutputKind.USB_DAC
        AudioDeviceInfo.TYPE_BLUETOOTH_A2DP -> OutputKind.BLUETOOTH_A2DP
        AudioDeviceInfo.TYPE_BLE_HEADSET, AudioDeviceInfo.TYPE_BLE_SPEAKER -> OutputKind.BLUETOOTH_LE
        else -> null
    }
}
