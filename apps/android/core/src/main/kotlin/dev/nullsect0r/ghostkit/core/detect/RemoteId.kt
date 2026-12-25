package dev.nullsect0r.ghostkit.core.detect

import dev.nullsect0r.ghostkit.core.Radio

/** What a Remote ID broadcast says about the drone (ASTM F3411; message layouts as in opendroneid-core-c). */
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
) {
    fun merge(o: DroneInfo) = DroneInfo(
        uasId ?: o.uasId, idType ?: o.idType, uaType ?: o.uaType, lat ?: o.lat, lon ?: o.lon,
        altitudeGeoM ?: o.altitudeGeoM, heightM ?: o.heightM, speedMps ?: o.speedMps, directionDeg ?: o.directionDeg,
        status ?: o.status,
    )
}

/**
 * Decodes Open Drone ID frames passively. Bluetooth: service data 0xFFFA = [0x0D app code][counter][25-byte
 * message]. Wi-Fi beacon: vendor element FA:0B:BC type 0x0D = [counter][message pack]. Only Basic ID (0) and
 * Location (1) are read; Packed (0xF) is unpacked. Malformed input gives null fields, never an exception.
 */
object RemoteId {
    const val MESSAGE_SIZE = 25
    internal val WIFI_PREFIX = byteArrayOf(0xFA.toByte(), 0x0B, 0xBC.toByte(), 0x0D)

    fun decode(a: Advert): DroneInfo? = when (a.radio) {
        Radio.BLE, Radio.RID -> a.serviceData["fffa"]?.let { d ->
            if (d.size >= 2 + MESSAGE_SIZE && d[0] == 0x0D.toByte()) message(d, 2) else null
        }
        Radio.WIFI -> a.vendorIes.firstOrNull { it.size > 5 && it.copyOfRange(0, 4).contentEquals(WIFI_PREFIX) }
            ?.let { message(it, 5) }
        else -> null
    }

    /** One message at [off] (or a pack of them). */
    fun message(d: ByteArray, off: Int): DroneInfo? {
        if (off >= d.size) return null
        return when (u8(d, off) shr 4) {
            0 -> if (d.size >= off + MESSAGE_SIZE) basicId(d, off) else null
            1 -> if (d.size >= off + MESSAGE_SIZE) location(d, off) else null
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
        val id = String(d, off + 2, 20, Charsets.US_ASCII).trimEnd('\u0000', ' ').filter { it in ' '..'~' }
        return DroneInfo(uasId = id.ifEmpty { null }, idType = b shr 4, uaType = b and 0x0F)
    }

    private fun location(d: ByteArray, off: Int): DroneInfo {
        val flags = u8(d, off + 1)
        val ew = (flags shr 1) and 1
        val mult = flags and 1
        val dirRaw = u8(d, off + 2)
        val dir = if (dirRaw > 180) null else (dirRaw + if (ew == 1) 180 else 0).toDouble()
        val spRaw = u8(d, off + 3)
        val speed = when {
            spRaw == 255 -> null
            mult == 0 -> spRaw * 0.25
            else -> spRaw * 0.75 + 255 * 0.25
        }
        val lat = i32(d, off + 5) * 1e-7
        val lon = i32(d, off + 9) * 1e-7
        val valid = lat in -90.0..90.0 && lon in -180.0..180.0 && !(lat == 0.0 && lon == 0.0)
        return DroneInfo(
            lat = if (valid) lat else null, lon = if (valid) lon else null,
            altitudeGeoM = alt(u16(d, off + 15)), heightM = alt(u16(d, off + 17)),
            speedMps = speed, directionDeg = dir, status = flags shr 4,
        )
    }

    private fun alt(raw: Int) = if (raw == 0) null else raw * 0.5 - 1000
    private fun u8(d: ByteArray, i: Int) = d[i].toInt() and 0xFF
    private fun u16(d: ByteArray, i: Int) = u8(d, i) or (u8(d, i + 1) shl 8)
    private fun i32(d: ByteArray, i: Int) = u8(d, i) or (u8(d, i + 1) shl 8) or (u8(d, i + 2) shl 16) or (u8(d, i + 3) shl 24)
}
