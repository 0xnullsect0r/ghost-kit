package dev.nullsect0r.ghostkit.core.detect

import dev.nullsect0r.ghostkit.core.Radio
import java.security.MessageDigest

/**
 * Remote ID over Wi-Fi NAN (Wi-Fi Aware), the third ASTM F3411 / ASD-STAN Wi-Fi transport. A drone publishes the
 * NAN service "org.opendroneid.remoteid" (service ID = the first 6 bytes of its SHA-256, 88:69:19:9D:92:09) and
 * puts the Remote ID data in the service-specific info: [message counter][message pack]. Facts from the public
 * opendroneid-core-c (`ODID_service_info` in odid_wifi.h) and receiver-android (WiFiNaNScanner), both Apache-2.0.
 *
 * A NAN discovery becomes a Wi-Fi [Advert] carrying the same vendor element a Remote ID beacon carries
 * (FA:0B:BC 0x0D + counter + pack), so it goes through the existing `remote-id-wifi` signature and [RemoteId]
 * decoder with no special case. Android hides the peer's MAC behind a PeerHandle, so the advert's address is a
 * locally administered stand-in derived from the handle (stable while the subscription lasts), and there's no RSSI.
 */
object RemoteIdNan {
    const val SERVICE_NAME = "org.opendroneid.remoteid"

    /** NAN discovery results carry no signal strength; same "far, unknown" value the ESP32 add-on uses. */
    const val NO_RSSI = -100

    val SERVICE_ID: ByteArray = MessageDigest.getInstance("SHA-256").digest(SERVICE_NAME.toByteArray(Charsets.US_ASCII)).copyOf(6)

    /** The drone data in one service-specific info, or null when it isn't Open Drone ID. Never throws. */
    fun decode(ssi: ByteArray): DroneInfo? {
        if (ssi.size < 2) return null
        val type = (ssi[1].toInt() and 0xFF) shr 4
        if (type !in 0..5 && type != 0xF) return null
        return RemoteId.message(ssi, 1)
    }

    /** The advert for one discovery from peer [peerId], or null when the service info isn't Open Drone ID. */
    fun toAdvert(ssi: ByteArray, peerId: Int, timeMs: Long): Advert? {
        decode(ssi) ?: return null
        return Advert(Radio.WIFI, address(peerId), publicAddress = false, rssi = NO_RSSI, timeMs = timeMs,
            vendorIes = listOf(RemoteId.WIFI_PREFIX + ssi))
    }

    /** "02:4E:" + the peer id: locally administered (no vendor prefix), "N" for NAN. */
    fun address(peerId: Int): String =
        "02:4E:" + (3 downTo 0).joinToString(":") { "%02X".format((peerId ushr (it * 8)) and 0xFF) }
}
