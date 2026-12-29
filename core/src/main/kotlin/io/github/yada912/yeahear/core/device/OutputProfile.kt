package io.github.yada912.yeahear.core.device

import io.github.yada912.yeahear.core.audio.StereoEqProfile
import kotlinx.serialization.Serializable

@Serializable
enum class OutputKind(val isWired: Boolean, val label: String) {
    SPEAKER(false, "Speaker"),
    WIRED_HEADPHONES(true, "3.5mm Headphones"),
    WIRED_HEADSET(true, "3.5mm Headset"),
    WIRED_LINE_OUT(true, "Line Out"),
    USB_DAC(true, "USB-C DAC"),
    BLUETOOTH_A2DP(false, "Bluetooth"),
    BLUETOOTH_LE(false, "BT LE Audio"),
    WIFI_SYNC(false, "Wi-Fi Sync"),
}

@Serializable
data class AudioOutputDescriptor(
    val key: String,
    val displayName: String,
    val kind: OutputKind,
    val isWired: Boolean = kind.isWired,
    val active: Boolean = false,
)

/**
 * Generates deterministic, reboot-stable keys for wired, USB DAC, Bluetooth, and Wi-Fi audio outputs.
 * Intentionally avoids volatile ALSA strings like `card=1;device=0` that change across hot-plugs.
 */
object OutputKeyResolver {
    private val NON_ALNUM = Regex("[^a-z0-9]+")

    fun normalize(raw: String): String =
        raw.trim().lowercase().replace(NON_ALNUM, "_").trim('_').ifEmpty { "generic" }

    fun resolve(
        kind: OutputKind,
        productName: String = "",
        btAddressOrName: String = "",
        usbVendorId: Int? = null,
        usbProductId: Int? = null,
        peerId: String? = null,
    ): String = when (kind) {
        OutputKind.SPEAKER -> "speaker:builtin"
        OutputKind.WIRED_HEADPHONES -> "wired:headphones"
        OutputKind.WIRED_HEADSET -> "wired:headset"
        OutputKind.WIRED_LINE_OUT -> "wired:lineout"
        OutputKind.USB_DAC -> {
            if (usbVendorId != null && usbProductId != null && (usbVendorId > 0 || usbProductId > 0)) {
                val vid = usbVendorId.toString(16).padStart(4, '0')
                val pid = usbProductId.toString(16).padStart(4, '0')
                "usb:$vid:$pid:${normalize(productName)}"
            } else {
                "usb:name:${normalize(productName)}"
            }
        }
        OutputKind.BLUETOOTH_A2DP, OutputKind.BLUETOOTH_LE -> {
            val id = btAddressOrName.ifBlank { productName }
            "bt:${normalize(id)}"
        }
        OutputKind.WIFI_SYNC -> "wifi:${normalize(peerId ?: productName)}"
    }

    /** Routing priority matches user expectations when multiple outputs are connected simultaneously. */
    fun priority(kind: OutputKind): Int = when (kind) {
        OutputKind.USB_DAC -> 100
        OutputKind.WIRED_HEADPHONES -> 90
        OutputKind.WIRED_HEADSET -> 88
        OutputKind.WIRED_LINE_OUT -> 85
        OutputKind.BLUETOOTH_LE -> 70
        OutputKind.BLUETOOTH_A2DP -> 65
        OutputKind.WIFI_SYNC -> 50
        OutputKind.SPEAKER -> 10
    }
}

/**
 * Per-device saved audio profile. Analog 3.5mm jacks lack hardware IDs, so [slots] lets the user
 * keep named EQ profiles (e.g. "Moondrop Chu", "HD600") on the same physical output key.
 */
@Serializable
data class DeviceAudioProfile(
    val deviceKey: String,
    val displayName: String,
    val kind: OutputKind,
    val eq: StereoEqProfile = StereoEqProfile(),
    val activeSlot: String = DEFAULT_SLOT,
    val slots: Map<String, StereoEqProfile> = mapOf(DEFAULT_SLOT to StereoEqProfile()),
) {
    companion object {
        const val DEFAULT_SLOT = "Default"
    }
}

@Serializable
data class OutputProfileStoreData(
    val version: Int = 1,
    val profiles: Map<String, DeviceAudioProfile> = emptyMap(),
)

/** Pure-Kotlin store manager for per-device EQ and named analog IEM slots. */
object OutputProfileManager {
    fun ensureProfile(
        store: OutputProfileStoreData,
        output: AudioOutputDescriptor,
    ): Pair<OutputProfileStoreData, DeviceAudioProfile> {
        val existing = store.profiles[output.key]
        if (existing != null) {
            return if (existing.displayName != output.displayName && output.displayName.isNotBlank()) {
                val updated = existing.copy(displayName = output.displayName)
                store.copy(profiles = store.profiles + (output.key to updated)) to updated
            } else {
                store to existing
            }
        }
        val created = DeviceAudioProfile(
            deviceKey = output.key,
            displayName = output.displayName.ifBlank { output.kind.label },
            kind = output.kind,
        )
        return store.copy(profiles = store.profiles + (output.key to created)) to created
    }

    fun updateEq(
        store: OutputProfileStoreData,
        output: AudioOutputDescriptor,
        eq: StereoEqProfile,
    ): OutputProfileStoreData {
        val (ensured, current) = ensureProfile(store, output)
        val norm = eq.normalized()
        val updated = current.copy(
            eq = norm,
            slots = current.slots + (current.activeSlot to norm),
        )
        return ensured.copy(profiles = ensured.profiles + (output.key to updated))
    }

    fun selectSlot(
        store: OutputProfileStoreData,
        output: AudioOutputDescriptor,
        slotName: String,
    ): OutputProfileStoreData {
        val clean = slotName.trim().ifEmpty { DeviceAudioProfile.DEFAULT_SLOT }
        val (ensured, current) = ensureProfile(store, output)
        val slotEq = current.slots[clean] ?: current.eq
        val updated = current.copy(
            activeSlot = clean,
            eq = slotEq,
            slots = current.slots + (clean to slotEq),
        )
        return ensured.copy(profiles = ensured.profiles + (output.key to updated))
    }

    fun renameSlot(
        store: OutputProfileStoreData,
        deviceKey: String,
        oldName: String,
        newName: String,
    ): OutputProfileStoreData {
        val clean = newName.trim()
        val current = store.profiles[deviceKey] ?: return store
        if (clean.isEmpty() || clean == oldName || oldName !in current.slots) return store
        val moved = current.slots[oldName] ?: return store
        val newSlots = (current.slots - oldName) + (clean to moved)
        val updated = current.copy(
            activeSlot = if (current.activeSlot == oldName) clean else current.activeSlot,
            slots = newSlots,
        )
        return store.copy(profiles = store.profiles + (deviceKey to updated))
    }

    fun deleteSlot(
        store: OutputProfileStoreData,
        deviceKey: String,
        slotName: String,
    ): OutputProfileStoreData {
        val current = store.profiles[deviceKey] ?: return store
        if (current.slots.size <= 1 || slotName !in current.slots) return store
        val remaining = current.slots - slotName
        val nextActive = if (current.activeSlot == slotName) remaining.keys.first() else current.activeSlot
        val updated = current.copy(
            activeSlot = nextActive,
            eq = remaining.getValue(nextActive),
            slots = remaining,
        )
        return store.copy(profiles = store.profiles + (deviceKey to updated))
    }
}
