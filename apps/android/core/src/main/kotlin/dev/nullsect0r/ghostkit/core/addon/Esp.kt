package dev.nullsect0r.ghostkit.core.addon

/**
 * Valentine One ESP (Extended Serial Protocol) framing and alert data, receive-side, as published by Valentine
 * Research (ESP Specification and ESP Bluetooth Addendum; their MIT-licensed AndroidESPLibrary2). Written from
 * those public documents; no code copied.
 *
 * Packet: 0xAA SOF · 0xD0|dest · 0xE0|origin · packet id · payload length (incl. checksum when used) · payload ·
 * [checksum = byte sum of everything before it] · 0xAB EOF. A V1 with origin 0x0A uses checksums; 0x09 doesn't.
 */
object Esp {
    const val SOF = 0xAA.toByte()
    const val EOF = 0xAB.toByte()
    const val V1_CHECKSUM = 0x0A
    const val V1_NO_CHECKSUM = 0x09
    const val V1CONNECTION = 0x06
    const val INF_DISPLAY_DATA = 0x31
    const val REQ_START_ALERT_DATA = 0x41
    const val REQ_STOP_ALERT_DATA = 0x42
    const val RESP_ALERT_DATA = 0x43

    data class Packet(val dest: Int, val origin: Int, val id: Int, val payload: ByteArray) {
        val fromV1 get() = origin == V1_CHECKSUM || origin == V1_NO_CHECKSUM
        override fun equals(other: Any?) = other is Packet && dest == other.dest && origin == other.origin && id == other.id && payload.contentEquals(other.payload)
        override fun hashCode() = id
    }

    /** A request from us (posing as the V1connection, as Valentine's library does) to the V1. */
    fun request(id: Int, v1: Int = V1_CHECKSUM, payload: ByteArray = ByteArray(0)): ByteArray {
        val checksum = v1 == V1_CHECKSUM
        val len = payload.size + if (checksum) 1 else 0
        val head = byteArrayOf(SOF, (0xD0 or v1).toByte(), (0xE0 or V1CONNECTION).toByte(), id.toByte(), len.toByte()) + payload
        val sum = head.fold(0) { a, b -> a + b }.toByte()
        return head + (if (checksum) byteArrayOf(sum) else ByteArray(0)) + EOF
    }

    /** Parses every complete packet in [data]; bad framing or checksum is skipped, never thrown. */
    fun parse(data: ByteArray): List<Packet> {
        val out = ArrayList<Packet>()
        var i = 0
        while (i < data.size) {
            if (data[i] != SOF || i + 5 > data.size) { i++; continue }
            val len = data[i + 4].toInt() and 0xFF
            val end = i + 5 + len // index of EOF
            if (end >= data.size || data[end] != EOF) { i++; continue }
            val dest = data[i + 1].toInt() and 0xFF; val orig = data[i + 2].toInt() and 0xFF
            if (dest and 0xF0 != 0xD0 || orig and 0xF0 != 0xE0) { i++; continue }
            val origin = orig and 0x0F
            val checksum = origin == V1_CHECKSUM
            if (checksum && len == 0) { i++; continue } // no room for the checksum byte
            val payloadEnd = if (checksum) end - 1 else end
            if (checksum) {
                val sum = (i until end - 1).fold(0) { a, k -> a + data[k] }.toByte()
                if (sum != data[end - 1]) { i++; continue }
            }
            out += Packet(dest and 0x0F, origin, data[i + 3].toInt() and 0xFF, data.copyOfRange(i + 5, payloadEnd))
            i = end + 1
        }
        return out
    }
}

enum class Band { X, K, KA, KU, LASER, PHOTO, UNKNOWN }
enum class Arrow { FRONT, SIDE, REAR, UNKNOWN }

/** One radar/laser alert from the detector. Strength is the raw byte (0-255); [bars] is 0-8 as the V1 shows it. */
data class RadarAlert(val band: Band, val frequencyMhz: Int, val front: Int, val rear: Int, val arrow: Arrow, val priority: Boolean, val junk: Boolean) {
    val strength get() = maxOf(front, rear)
    val bars: Int get() = if (band == Band.LASER) 8 else (strength * 8 / 255).coerceIn(if (strength > 0) 1 else 0, 8)
    val label: String get() = when (band) {
        Band.LASER -> "Laser"
        Band.KA -> "Ka %.3f GHz".format(java.util.Locale.ROOT, frequencyMhz / 1000.0)
        Band.K -> "K %.3f GHz".format(java.util.Locale.ROOT, frequencyMhz / 1000.0)
        Band.X -> "X %.3f GHz".format(java.util.Locale.ROOT, frequencyMhz / 1000.0)
        Band.KU -> "Ku %.3f GHz".format(java.util.Locale.ROOT, frequencyMhz / 1000.0)
        Band.PHOTO -> "Photo radar"
        Band.UNKNOWN -> "Radar"
    }

    companion object {
        /** One 7-byte alert record: index/count, frequency MSB/LSB, front, rear, band+arrow, aux. */
        fun parse(b: ByteArray): RadarAlert? {
            if (b.size < 7) return null
            val bandBits = b[5].toInt() and 0x1F
            val band = when {
                bandBits and 0x01 != 0 -> Band.LASER
                bandBits and 0x02 != 0 -> Band.KA
                bandBits and 0x04 != 0 -> Band.K
                bandBits and 0x08 != 0 -> Band.X
                bandBits and 0x10 != 0 -> Band.KU
                else -> Band.UNKNOWN
            }
            val arrow = when (b[5].toInt() and 0xE0) { 0x20 -> Arrow.FRONT; 0x40 -> Arrow.SIDE; 0x80 -> Arrow.REAR; else -> Arrow.UNKNOWN }
            val aux = b[6].toInt() and 0xFF
            return RadarAlert(band, ((b[1].toInt() and 0xFF) shl 8) or (b[2].toInt() and 0xFF), b[3].toInt() and 0xFF, b[4].toInt() and 0xFF,
                arrow, priority = aux and 0x80 != 0, junk = aux and 0x40 != 0)
        }
    }
}

/**
 * Collects respAlertData packets into whole alert tables: each record says "index i of count n"; a table is complete
 * when 1..n have arrived. Count 0 means no alerts.
 */
class AlertTable {
    private val parts = HashMap<Int, RadarAlert>()
    private var expected = -1

    /** Returns the complete table when this packet finishes one, else null. */
    fun add(p: Esp.Packet): List<RadarAlert>? {
        if (p.id != Esp.RESP_ALERT_DATA || p.payload.size < 7) return null
        val ic = p.payload[0].toInt() and 0xFF
        val index = ic shr 4; val count = ic and 0x0F
        if (count == 0) { parts.clear(); expected = -1; return emptyList() }
        if (count != expected) { parts.clear(); expected = count }
        RadarAlert.parse(p.payload)?.let { parts[index] = it }
        if ((1..count).all { it in parts }) {
            val table = (1..count).map { parts.getValue(it) }
            parts.clear(); expected = -1
            return table
        }
        return null
    }
}

/** A radar alert as a classification, so it flows through the same alert rules, pins and learned spots. */
object RadarClassification {
    const val SOURCE = "https://github.com/ValentineResearch/AndroidESPLibrary2"

    fun of(a: RadarAlert, detector: String, timeMs: Long): dev.nullsect0r.ghostkit.core.detect.Classification {
        val key = "radar:${a.band.name.lowercase()}:" + (if (a.band == Band.LASER) "laser" else (a.frequencyMhz / 5 * 5).toString())
        val sig = dev.nullsect0r.ghostkit.core.sig.Signature(
            id = "radar-${a.band.name.lowercase()}", category = dev.nullsect0r.ghostkit.core.Category.RADAR, vendor = detector,
            device = a.label, radio = dev.nullsect0r.ghostkit.core.Radio.RADAR, match = dev.nullsect0r.ghostkit.core.sig.Match(),
            confidence = if (a.priority) 0.9 else 0.75, alone = !a.junk, source = SOURCE, added = "2026-12-17", lastVerified = "2026-12-17",
        )
        val advert = dev.nullsect0r.ghostkit.core.detect.Advert(dev.nullsect0r.ghostkit.core.Radio.RADAR, key, false, -100 + a.bars * 10, timeMs, name = a.label)
        val reason = "$detector: ${a.label}, ${a.bars}/8 ${a.arrow.name.lowercase()}" + (if (a.junk) " (flagged junk)" else "")
        return dev.nullsect0r.ghostkit.core.detect.Classification(advert, sig.category, detector, a.label, sig.confidence,
            listOf(dev.nullsect0r.ghostkit.core.detect.Hit(sig, reason)), alertable = !a.junk)
    }
}
