package dev.nullsect0r.ghostkit.core.detect

import dev.nullsect0r.ghostkit.core.Radio

/**
 * One received signal, radio-agnostic: a BLE advertisement, a Wi-Fi scan result, a Bluetooth Classic discovery,
 * or an ESP32-relayed frame. The scanner fills in what its radio gives; everything else stays empty.
 *
 * [address] is upper-case "AA:BB:CC:DD:EE:FF" when known. [publicAddress] is false for BLE random/private
 * addresses (and locally administered Wi-Fi BSSIDs): those carry no vendor prefix, so OUI signatures skip them.
 * Service UUIDs are lower-case; 16-bit SIG UUIDs may be given short ("fd5a") or as the full base UUID.
 */
class Advert(
    val radio: Radio,
    val address: String?,
    val publicAddress: Boolean,
    val rssi: Int,
    val timeMs: Long,
    val name: String? = null,
    serviceUuids: List<String> = emptyList(),
    serviceData: Map<String, ByteArray> = emptyMap(),
    val manufacturerData: Map<Int, ByteArray> = emptyMap(),
    val ssid: String? = null,
    /** Wi-Fi vendor-specific information elements, each as OUI + type + payload (without element id/length). */
    val vendorIes: List<ByteArray> = emptyList(),
    /** ESP32 probe-request fingerprint, e.g. "2,12,127,221:506f9a16030103,45,...". */
    val probeFingerprint: String? = null,
    /** Wi-Fi channel centre frequency in MHz (2412, 5180, 5955...). */
    val frequencyMhz: Int? = null,
    /** Wi-Fi security as Android reports it ("[WPA2-PSK-CCMP][RSN-SAE-CCMP][ESS]"); see [WifiInfo.security]. */
    val capabilities: String? = null,
) {
    val serviceUuids: List<String> = serviceUuids.map(Uuids::short)
    val serviceData: Map<String, ByteArray> = serviceData.mapKeys { Uuids.short(it.key) }

    /** The vendor prefix of a public address ("AA:BB:CC"), or null. */
    val oui: String? get() = if (publicAddress) address?.take(8)?.uppercase() else null
}

object Uuids {
    private const val BASE_SUFFIX = "-0000-1000-8000-00805f9b34fb"

    /** "0000fd5a-0000-1000-8000-00805f9b34fb" -> "fd5a"; other 128-bit UUIDs stay full, lower-case. */
    fun short(uuid: String): String {
        val u = uuid.lowercase()
        return if (u.length == 36 && u.startsWith("0000") && u.endsWith(BASE_SUFFIX)) u.substring(4, 8) else u
    }
}

/** True when a MAC address has the locally administered bit set (random/private: no vendor prefix). */
fun isLocallyAdministered(mac: String): Boolean = ((mac.take(2).toIntOrNull(16) ?: 0) and 0x02) != 0

internal fun hex(s: String): ByteArray = ByteArray(s.length / 2) { s.substring(it * 2, it * 2 + 2).toInt(16).toByte() }
