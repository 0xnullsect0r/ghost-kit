package dev.nullsect0r.ghostkit.core.detect

import dev.nullsect0r.ghostkit.core.Radio

/**
 * What a drone broadcast says about the drone (ASTM F3411 Remote ID, message layouts as in opendroneid-core-c; or
 * DJI's older Wi-Fi DroneID). [manufacturer] comes from the ANSI/CTA-2063-A serial number's maker code.
 */
data class DroneInfo(
    val uasId: String? = null,
    val idType: Int? = null,
    val uaType: Int? = null,
    val lat: Double? = null,
    val lon: Double? = null,
    val altitudeGeoM: Double? = null,
    val heightM: Double? = null,
    val speedMps: Double? = null,
    val directionDeg: Double? = null,
    val status: Int? = null,
    /** Where the pilot (or the take-off point) is, from the System message. */
    val operatorLat: Double? = null,
    val operatorLon: Double? = null,
    /** Operator registration number (Operator ID message). */
    val operatorId: String? = null,
    /** Free text from the Self-ID message (or DJI's flight purpose). */
    val description: String? = null,
    val manufacturer: String? = null,
) {
    /** Fields of this message win; [o] (an older message from the same drone) fills the gaps. */
    fun merge(o: DroneInfo) = DroneInfo(
        uasId = uasId ?: o.uasId, idType = idType ?: o.idType, uaType = uaType ?: o.uaType,
        lat = lat ?: o.lat, lon = lon ?: o.lon, altitudeGeoM = altitudeGeoM ?: o.altitudeGeoM,
        heightM = heightM ?: o.heightM, speedMps = speedMps ?: o.speedMps, directionDeg = directionDeg ?: o.directionDeg,
        status = status ?: o.status, operatorLat = operatorLat ?: o.operatorLat, operatorLon = operatorLon ?: o.operatorLon,
        operatorId = operatorId ?: o.operatorId, description = description ?: o.description,
        manufacturer = manufacturer ?: o.manufacturer,
    )
}

/**
 * Decodes drone broadcasts passively; malformed input gives null fields, never an exception.
 *
 * - Bluetooth (4 legacy and 5 long range / extended): service data 0xFFFA = [0x0D app code][counter][message],
 *   where the message is one 25-byte message (legacy) or a message pack (extended).
 * - Wi-Fi beacon: vendor element FA:0B:BC type 0x0D (or Parrot's pre-standard 90:3A:E6 0x0D) = [counter][pack].
 * - DJI Wi-Fi DroneID: vendor element 26:37:12, subcommand 0x10 (serial, position) or 0x11 (flight purpose), as
 *   documented by Kismet (dot11_ie_221_dji_droneid). DJI's OcuSync DroneID needs an SDR and is not attempted.
 *
 * ASTM messages read: Basic ID (0), Location (1), Self-ID (3), System (4), Operator ID (5) and Pack (0xF).
 * Authentication (2) carries signatures only and is skipped.
 */
object RemoteId {
    const val MESSAGE_SIZE = 25
    private val WIFI_PREFIXES = listOf(
        byteArrayOf(0xFA.toByte(), 0x0B, 0xBC.toByte(), 0x0D), // ASD-STAN
        byteArrayOf(0x90.toByte(), 0x3A, 0xE6.toByte(), 0x0D), // Parrot, before the ASD-STAN OUI
    )
    internal val WIFI_PREFIX = WIFI_PREFIXES[0]
    private val DJI_OUI = byteArrayOf(0x26, 0x37, 0x12)

    /**
     * ANSI/CTA-2063-A maker codes (the first four characters of a serial-number UAS ID), as listed by the FAA:
     * https://www.faasafety.gov/files/gslac/library/documents/2023/Aug/388879/Remote%20ID%20Talking%20Points%20FINAL%20v2.1.pdf
     */
    private val MAKERS = mapOf("1581" to "DJI", "1748" to "Autel Robotics", "1701" to "Percepto", "1587" to "AgEagle")

    fun decode(a: Advert): DroneInfo? = when (a.radio) {
        Radio.BLE, Radio.RID -> a.serviceData["fffa"]?.let { d ->
            if (d.size >= 2 + MESSAGE_SIZE && d[0] == 0x0D.toByte()) message(d, 2) else null
        }
        Radio.WIFI -> {
            val rid = a.vendorIes.firstOrNull { ie -> ie.size > 5 && WIFI_PREFIXES.any { startsWith(ie, it) } }
            rid?.let { message(it, 5) } ?: a.vendorIes.firstOrNull { startsWith(it, DJI_OUI) }?.let(::dji)
        }
        else -> null
    }

    /** One message at [off] (or a pack of them). */
    fun message(d: ByteArray, off: Int): DroneInfo? {
        if (off >= d.size) return null
        val type = u8(d, off) shr 4
        if (type != 0xF && d.size < off + MESSAGE_SIZE) return null
        return when (type) {
            0 -> basicId(d, off)
            1 -> location(d, off)
            3 -> DroneInfo(description = text(d, off + 2, 23))
            4 -> system(d, off)
            5 -> DroneInfo(operatorId = text(d, off + 2, 20))
            0xF -> pack(d, off)
            else -> DroneInfo()
        }
    }

    private fun pack(d: ByteArray, off: Int): DroneInfo? {
        if (d.size < off + 3) return null
        val size = u8(d, off + 1); val count = u8(d, off + 2)
        if (size != MESSAGE_SIZE || count !in 1..9) return null
        var info = DroneInfo()
        for (i in 0 until count) {
            val o = off + 3 + i * size
            if (o + size > d.size) break
            if (u8(d, o) shr 4 == 0xF) continue // no nested packs
            message(d, o)?.let { info = info.merge(it) }
        }
        return info
    }

    private fun basicId(d: ByteArray, off: Int): DroneInfo {
        val b = u8(d, off + 1)
        val id = text(d, off + 2, 20)
        val idType = b shr 4
        val maker = if (idType == 1 && id != null && id.length > 4) MAKERS[id.take(4)] else null
        return DroneInfo(uasId = id, idType = idType, uaType = b and 0x0F, manufacturer = maker)
    }

    private fun location(d: ByteArray, off: Int): DroneInfo {
        val flags = u8(d, off + 1)
        val ew = (flags shr 1) and 1
        val mult = flags and 1
        val dirRaw = u8(d, off + 2)
        // 361 (invalid) encodes as 181 with the E/W bit set; anything over 180 is out of range.
        val dir = if (dirRaw > 180) null else ((dirRaw + if (ew == 1) 180 else 0) % 360).toDouble()
        val spRaw = u8(d, off + 3)
        val speed = when {
            mult == 0 -> spRaw * 0.25 // 255 here is 63.75 m/s, a real value
            spRaw == 255 -> null // INV_SPEED_H (255 m/s) encodes as 255 with the multiplier set
            else -> spRaw * 0.75 + 255 * 0.25
        }
        val (lat, lon) = latLon(d, off + 5)
        return DroneInfo(
            lat = lat, lon = lon,
            altitudeGeoM = alt(u16(d, off + 15)), heightM = alt(u16(d, off + 17)),
            speedMps = speed, directionDeg = dir, status = flags shr 4,
        )
    }

    private fun system(d: ByteArray, off: Int): DroneInfo {
        val (lat, lon) = latLon(d, off + 2)
        return DroneInfo(operatorLat = lat, operatorLon = lon)
    }

    /**
     * DJI DroneID in a Wi-Fi beacon (Mavic Pro, Spark, Mavic Air and other Wi-Fi-linked DJI drones). After the OUI:
     * [vendor type][2 unknown][subcommand]. 0x10: [version][seq u16][state u16][serial 16][lon s32][lat s32], the
     * coordinates in radians x 1e7; state bit 0x40 = GPS valid, 0x01 = serial valid. 0x11: [serial 16][id length]
     * [id 10][purpose length][purpose]. Later fields are not reliably decodable (Kismet), so they are skipped.
     */
    private fun dji(ie: ByteArray): DroneInfo {
        if (ie.size < 7) return DroneInfo(manufacturer = "DJI")
        return when (u8(ie, 6)) {
            0x10 -> {
                if (ie.size < 28) return DroneInfo(manufacturer = "DJI")
                val state = u16(ie, 10)
                val serial = if (state and 0x01 != 0) text(ie, 12, 16) else null
                var lat: Double? = null; var lon: Double? = null
                if (ie.size >= 36 && state and 0x40 != 0) {
                    val la = Math.toDegrees(i32(ie, 32) / 1e7); val lo = Math.toDegrees(i32(ie, 28) / 1e7)
                    if (validPos(la, lo)) { lat = la; lon = lo }
                }
                DroneInfo(uasId = serial, lat = lat, lon = lon, manufacturer = "DJI")
            }
            0x11 -> {
                val serial = if (ie.size >= 23) text(ie, 7, 16) else null
                val purpose = if (ie.size > 35) text(ie, 35, minOf(u8(ie, 34), ie.size - 35, 100)) else null
                DroneInfo(uasId = serial, description = purpose, manufacturer = "DJI")
            }
            else -> DroneInfo(manufacturer = "DJI")
        }
    }

    private fun latLon(d: ByteArray, off: Int): Pair<Double?, Double?> {
        val lat = i32(d, off) * 1e-7
        val lon = i32(d, off + 4) * 1e-7
        return if (validPos(lat, lon)) lat to lon else null to null
    }

    private fun validPos(lat: Double, lon: Double) = lat in -90.0..90.0 && lon in -180.0..180.0 && !(lat == 0.0 && lon == 0.0)

    /** Printable ASCII, NUL/space padding trimmed; null when empty. */
    private fun text(d: ByteArray, off: Int, len: Int): String? {
        if (len <= 0 || off + len > d.size) return null
        return String(d, off, len, Charsets.ISO_8859_1).substringBefore('\u0000').filter { it in ' '..'~' }.trim().ifEmpty { null }
    }

    private fun startsWith(d: ByteArray, p: ByteArray) = d.size >= p.size && p.indices.all { d[it] == p[it] }
    private fun alt(raw: Int) = if (raw == 0) null else raw * 0.5 - 1000
    private fun u8(d: ByteArray, i: Int) = d[i].toInt() and 0xFF
    private fun u16(d: ByteArray, i: Int) = u8(d, i) or (u8(d, i + 1) shl 8)
    private fun i32(d: ByteArray, i: Int) = u8(d, i) or (u8(d, i + 1) shl 8) or (u8(d, i + 2) shl 16) or (u8(d, i + 3) shl 24)
}
