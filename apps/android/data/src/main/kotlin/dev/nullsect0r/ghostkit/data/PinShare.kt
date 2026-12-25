package dev.nullsect0r.ghostkit.data

import dev.nullsect0r.ghostkit.core.Category
import dev.nullsect0r.ghostkit.core.memory.Pin
import dev.nullsect0r.ghostkit.core.memory.PinRules
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.longOrNull
import java.util.Locale
import java.util.UUID

/** A pin file or QR text that isn't one we can read. The message is for logs, not the user. */
class PinImportException(message: String) : Exception(message)

/** What a friend's file held: the pins we could read and how many features we skipped as malformed. */
data class SharedPins(val pins: List<Pin>, val skipped: Int)

/**
 * Reading a friend's pins (PLAN §7 "GeoJSON pin file for friends"): the GeoJSON [PinFeed] writes, or the compact
 * text a QR code carries ([compact]). Strict: a size cap, a pin cap, known categories, real coordinates and times.
 * Imported pins are never confirmed and expire 7 days after their own last sighting, like any mobile pin.
 */
object PinShare {
    /** Refuse anything bigger before parsing it. Ghost Kit's own export is ~400 bytes a pin. */
    const val MAX_BYTES = 512 * 1024
    const val MAX_PINS = 500
    /** QR text budget: about a version 15 code at low error correction, still easy to scan off a phone screen. */
    const val QR_MAX_CHARS = 500
    const val COMPACT_PREFIX = "GK1:"

    private val json = Json { ignoreUnknownKeys = true }
    private val codes = mapOf(
        Category.TRACKER to 't', Category.POLICE to 'p', Category.DRONE to 'd', Category.CAMERA to 'c',
        Category.ALPR to 'a', Category.AUDIO_SENSOR to 's', Category.RADAR to 'r', Category.OTHER to 'o',
    )
    private val byCode = codes.entries.associate { (k, v) -> v to k }
    private val byWire = Category.entries.associateBy { it.name.lowercase(Locale.ROOT) }

    /** Reads a pin file (GeoJSON) or QR text (`GK1:`). Throws [PinImportException] if it isn't either. */
    fun read(bytes: ByteArray, nowMs: Long): SharedPins {
        if (bytes.size > MAX_BYTES) throw PinImportException("file too large")
        val text = runCatching { Charsets.UTF_8.newDecoder().decode(java.nio.ByteBuffer.wrap(bytes)).toString() }
            .getOrElse { throw PinImportException("not text") }.trim().removePrefix("﻿")
        return if (text.startsWith(COMPACT_PREFIX)) readCompact(text, nowMs) else readGeoJson(text, nowMs)
    }

    fun read(text: String, nowMs: Long): SharedPins = read(text.toByteArray(), nowMs)

    private fun readGeoJson(text: String, nowMs: Long): SharedPins {
        val root = runCatching { json.parseToJsonElement(text) }.getOrNull() as? JsonObject ?: throw PinImportException("not JSON")
        if (root.str("type") != "FeatureCollection") throw PinImportException("not a FeatureCollection")
        val feats = root["features"] as? JsonArray ?: throw PinImportException("no features")
        if (feats.size > MAX_PINS) throw PinImportException("too many pins")
        var skipped = 0
        val pins = feats.mapNotNull { f -> runCatching { feature(f as JsonObject, nowMs) }.getOrNull().also { if (it == null) skipped++ } }
        return SharedPins(pins, skipped)
    }

    private fun feature(f: JsonObject, nowMs: Long): Pin? {
        if (f.str("type") != "Feature") return null
        val g = f["geometry"] as? JsonObject ?: return null
        if (g.str("type") != "Point") return null
        val c = g["coordinates"] as? JsonArray ?: return null
        if (c.size < 2) return null
        val lon = (c[0] as? JsonPrimitive)?.doubleOrNull ?: return null
        val lat = (c[1] as? JsonPrimitive)?.doubleOrNull ?: return null
        val p = f["properties"] as? JsonObject ?: return null
        val category = byWire[p.str("category")] ?: return null
        val lastSeen = (p["last_seen"] as? JsonPrimitive)?.longOrNull ?: return null
        val firstSeen = (p["first_seen"] as? JsonPrimitive)?.longOrNull?.takeIf { it in 1..lastSeen } ?: lastSeen
        val count = (p["detection_count"] as? JsonPrimitive)?.longOrNull?.coerceIn(1, 10_000)?.toInt() ?: 1
        val brand = p.str("brand")?.filter { !it.isISOControl() }?.take(60)?.trim().orEmpty()
        return pin(category, lat, lon, lastSeen, nowMs, firstSeen, count, brand)
    }

    /** `GK1:<generated, epoch s>;<code>,<lat>,<lon>,<minutes before generated>;…` */
    private fun readCompact(text: String, nowMs: Long): SharedPins {
        val parts = text.removePrefix(COMPACT_PREFIX).split(';')
        // Exact arithmetic: a forged header or row must not wrap a Long into a plausible, fresh time.
        val generated = parts.first().toLongOrNull()?.takeIf { it > 0 }?.let { exact { Math.multiplyExact(it, 1000L) } }
            ?.takeIf { it <= nowMs + DAY_MS } ?: throw PinImportException("bad header")
        val rows = parts.drop(1).filter { it.isNotBlank() }
        if (rows.size > MAX_PINS) throw PinImportException("too many pins")
        var skipped = 0
        val pins = rows.mapNotNull { r ->
            val f = r.split(',')
            val pin = if (f.size != 4 || f[0].length != 1) null else {
                val cat = byCode[f[0][0]]; val lat = f[1].toDoubleOrNull(); val lon = f[2].toDoubleOrNull(); val ago = f[3].toLongOrNull()
                if (cat == null || lat == null || lon == null || ago == null || ago < 0) null
                else exact { Math.subtractExact(generated, Math.multiplyExact(ago, 60_000L)) }?.let { pin(cat, lat, lon, it, nowMs) }
            }
            pin.also { if (it == null) skipped++ }
        }
        return SharedPins(pins, skipped)
    }

    private fun pin(category: Category, lat: Double, lon: Double, lastSeen: Long, nowMs: Long, firstSeen: Long = lastSeen, count: Int = 1, vendor: String = ""): Pin? {
        if (!lat.isFinite() || !lon.isFinite() || lat !in -90.0..90.0 || lon !in -180.0..180.0) return null
        if (lastSeen <= 0 || lastSeen > nowMs + DAY_MS) return null // from the future: a broken clock or a forged file
        val seen = minOf(lastSeen, nowMs)
        return Pin(
            id = "gk:" + UUID.randomUUID(), category = category, kind = PinRules.kindFor(category), lat = lat, lon = lon,
            radiusM = PinRules.radiusFor(category), firstSeen = minOf(firstSeen, seen), lastSeen = seen,
            expiresAt = seen + PinRules.TTL_MS, confirmed = false, detectionCount = count, vendor = vendor, shared = true,
        )
    }

    /**
     * The QR text: the most recent pins that fit in [maxChars], coordinates to 5 decimals (about a metre).
     * Returns the text and how many pins it holds.
     */
    fun compact(pins: Collection<Pin>, nowMs: Long, maxChars: Int = QR_MAX_CHARS): Pair<String, Int> {
        val sb = StringBuilder(COMPACT_PREFIX).append(nowMs / 1000)
        var n = 0
        for (p in pins.sortedByDescending { it.lastSeen }) {
            val ago = ((nowMs - p.lastSeen) / 60_000).coerceAtLeast(0)
            val row = String.format(Locale.ROOT, ";%c,%.5f,%.5f,%d", codes.getValue(p.category), p.lat, p.lon, ago)
            if (sb.length + row.length > maxChars) break
            sb.append(row); n++
        }
        return sb.toString() to n
    }

    private inline fun exact(f: () -> Long): Long? = try { f() } catch (_: ArithmeticException) { null }

    private const val DAY_MS = 24 * 3_600_000L
    private fun JsonObject.str(k: String): String? = (this[k] as? JsonPrimitive)?.takeIf { it.isString }?.contentOrNull?.takeIf { it.isNotBlank() }
}
