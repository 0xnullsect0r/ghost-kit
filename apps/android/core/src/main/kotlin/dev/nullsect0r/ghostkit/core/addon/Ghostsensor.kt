package dev.nullsect0r.ghostkit.core.addon

import dev.nullsect0r.ghostkit.core.Radio
import dev.nullsect0r.ghostkit.core.detect.Advert
import dev.nullsect0r.ghostkit.core.detect.isLocallyAdministered
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonNull

/**
 * The ghostsensor ESP32 link (docs/spec/esp32-link.md): newline-separated JSON lines, possibly split across BLE
 * notifications. Wi-Fi beacons become WIFI adverts (SSID, BSSID); probe requests become ESP32 adverts carrying the
 * information-element fingerprint, which the classifier matches (the Flock probe signature).
 */
class GhostsensorLines {
    private val buf = StringBuilder()
    private val json = Json { ignoreUnknownKeys = true }

    /** Feed raw bytes; returns the adverts for every complete line. */
    fun feed(bytes: ByteArray, nowMs: Long): List<Advert> {
        buf.append(String(bytes, Charsets.UTF_8))
        if (buf.length > 8192) buf.setLength(0) // a runaway line: start over
        val out = ArrayList<Advert>()
        while (true) {
            val nl = buf.indexOf("\n")
            if (nl < 0) break
            val line = buf.substring(0, nl).trim()
            buf.delete(0, nl + 1)
            parse(line, nowMs)?.let { out += it }
        }
        return out
    }

    fun parse(line: String, nowMs: Long): Advert? {
        // Anything the sensor sends is untrusted: a field of the wrong JSON type is "missing", never a throw.
        val o = runCatching { json.parseToJsonElement(line) }.getOrNull() as? JsonObject ?: return null
        fun str(k: String): String? = (o[k] as? JsonPrimitive)?.takeIf { it !is JsonNull }?.content
        if (str("radio") != "wifi") return null
        val mac = str("mac")?.uppercase() ?: return null
        val rssi = (o["rssi"] as? JsonPrimitive)?.intOrNull ?: -100
        val ssid = (o["ssid"] as? JsonPrimitive)?.takeIf { it.isString }?.content?.takeIf { it.isNotEmpty() }
        return when (str("frame")) {
            "probe" -> Advert(Radio.ESP32, mac, !isLocallyAdministered(mac), rssi, nowMs, ssid = ssid, probeFingerprint = str("ie"))
            "beacon" -> Advert(Radio.WIFI, mac, !isLocallyAdministered(mac), rssi, nowMs, ssid = ssid)
            else -> null
        }
    }
}
