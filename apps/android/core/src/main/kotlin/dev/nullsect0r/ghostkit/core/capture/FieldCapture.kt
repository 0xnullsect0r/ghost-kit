package dev.nullsect0r.ghostkit.core.capture

import dev.nullsect0r.ghostkit.core.Radio
import dev.nullsect0r.ghostkit.core.detect.Advert
import dev.nullsect0r.ghostkit.core.detect.isLocallyAdministered
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * A field capture (PLAN §6, §10 item 10): what nearby unrecognised devices broadcast, as a JSON snippet someone can
 * attach to a "new signature" issue. It is built only when the user asks, from what is in memory at that moment.
 *
 * It keeps what a signature can match on and drops what could identify a person or a place:
 * - no address: only the vendor prefix of a public address (random/private addresses have none);
 * - no location and no time of day, only the date;
 * - manufacturer and service data cut to their first [PAYLOAD_BYTES] bytes (enough for a type byte or a frame
 *   header, not a tracker's key or a serial number);
 * - names and Wi-Fi network names that look personal ("Ari's iPhone", "Smith Family WiFi") are left out, and so are
 *   names that spell out a hardware address ("BT_A4C138D2E1F0");
 * - the network name a phone probes for is never kept: it is a place its owner has been.
 */
object FieldCapture {
    const val PAYLOAD_BYTES = 4
    const val MAX_DEVICES = 200
    const val FORMAT = "ghostkit-capture/1"
    const val NOTE = "Vendor prefixes only: no addresses, no location, no time of day."

    @Serializable
    data class Device(
        val radio: String,
        val oui: String? = null,
        val name: String? = null,
        val ssid: String? = null,
        val serviceUuids: List<String> = emptyList(),
        /** Service UUID -> the first bytes of its data, hex. */
        val serviceData: Map<String, String> = emptyMap(),
        /** Bluetooth SIG company ID (4 hex digits) -> the first bytes of its manufacturer data, hex. */
        val manufacturer: Map<String, String> = emptyMap(),
        /** Wi-Fi vendor elements: OUI + type, hex (e.g. "506f9a16"). */
        val wifiVendorElements: List<String> = emptyList(),
        val probeFingerprint: String? = null,
        val heard: Int,
        val rssiMin: Int,
        val rssiMax: Int,
    )

    @Serializable
    data class Capture(
        val format: String,
        val app: String,
        val signatures: String,
        val date: String,
        val note: String,
        val devices: List<Device>,
    )

    /** One unrecognised device as the pipeline remembers it: its latest broadcast and how often it was heard. */
    class Heard(val latest: Advert, val count: Int, val rssiMin: Int, val rssiMax: Int)

    private val json = Json { prettyPrint = true; encodeDefaults = false; explicitNulls = false }

    fun build(heard: Collection<Heard>, appVersion: String, signaturesVersion: String, date: String): Capture =
        Capture(
            format = FORMAT, note = NOTE,
            app = appVersion, signatures = signaturesVersion, date = date,
            devices = heard.sortedByDescending { it.rssiMax }.take(MAX_DEVICES).map(::device)
                .distinct()
                .filter { it.oui != null || it.name != null || it.ssid != null || it.serviceUuids.isNotEmpty() ||
                    it.manufacturer.isNotEmpty() || it.serviceData.isNotEmpty() || it.wifiVendorElements.isNotEmpty() || it.probeFingerprint != null },
        )

    fun toJson(c: Capture): String = json.encodeToString(Capture.serializer(), c)

    private fun device(h: Heard): Device {
        val a = h.latest
        return Device(
            radio = a.radio.name.lowercase(),
            oui = a.oui?.takeIf { !isLocallyAdministered(it) },
            name = a.name?.trim()?.takeIf { it.isNotEmpty() && !looksPersonal(it) },
            ssid = a.ssid?.trim()?.takeIf { it.isNotEmpty() && !looksPersonal(it) && a.probeFingerprint == null && a.radio != Radio.ESP32 },
            serviceUuids = a.serviceUuids.distinct().sorted(),
            serviceData = a.serviceData.mapValues { hexPrefix(it.value) }.toSortedMap(),
            manufacturer = a.manufacturerData.entries.associate { "%04x".format(it.key and 0xffff) to hexPrefix(it.value) }.toSortedMap(),
            wifiVendorElements = a.vendorIes.map { hexPrefix(it) }.distinct().sorted(),
            probeFingerprint = a.probeFingerprint,
            heard = h.count, rssiMin = h.rssiMin, rssiMax = h.rssiMax,
        )
    }

    private fun hexPrefix(b: ByteArray): String = b.take(PAYLOAD_BYTES).joinToString("") { "%02x".format(it) }

    private val possessive = Regex("""\p{L}['’]s\b""", RegexOption.IGNORE_CASE)
    private val personalWords = Regex("""\b(iphone|ipad|macbook|imac|galaxy|pixel|airpods|phone|laptop|apt|guest)\b""", RegexOption.IGNORE_CASE)
    private val homeWords = Regex("""(family|home|house|apartment)""", RegexOption.IGNORE_CASE)
    private val fullName = Regex("""^\p{Lu}\p{Ll}+ \p{Lu}\p{Ll}+$""")
    /** A first name in brackets, "Bose QC35 (Mike)"; product words like "(Pro)" are not names. */
    private val bracketName = Regex("""\((\p{Lu}\p{Ll}+)\)""")
    private val productWords = setOf("pro", "max", "plus", "mini", "lite", "ultra", "air", "home", "gen", "black", "white")
    /** "Echo Dot de María", "Bose von Jürgen": a device "of" someone. */
    private val ofName = Regex("""\b(de|del|da|di|do|du|von|van|of)\s+\p{Lu}\p{Ll}+""")
    /** Six hex bytes, bare or with one separator throughout: a hardware address spelt out in a name. */
    private val macInName = Regex("""(?<![0-9a-f])[0-9a-f]{2}([:._\- ]?)[0-9a-f]{2}(?:\1[0-9a-f]{2}){4}(?![0-9a-f])""", RegexOption.IGNORE_CASE)

    /** Names that are probably someone's own device or home network rather than a product's default name. */
    fun looksPersonal(s: String): Boolean = possessive.containsMatchIn(s) || personalWords.containsMatchIn(s) ||
        homeWords.containsMatchIn(s) || fullName.matches(s) || ofName.containsMatchIn(s) || macInName.containsMatchIn(s) ||
        bracketName.findAll(s).any { it.groupValues[1].lowercase() !in productWords }
}
