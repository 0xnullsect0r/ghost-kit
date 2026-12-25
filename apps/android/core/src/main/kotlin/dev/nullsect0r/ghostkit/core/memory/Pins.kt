package dev.nullsect0r.ghostkit.core.memory

import dev.nullsect0r.blindspot.core.geo.Geo
import dev.nullsect0r.blindspot.core.geo.LatLon
import dev.nullsect0r.ghostkit.core.Category
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
enum class PinKind { @SerialName("mobile") MOBILE, @SerialName("fixed") FIXED }

/**
 * A map pin made from detections (PLAN §7). Mobile pins (a police car around a corner, a drone) expire 7 days after
 * their last detection; a fresh detection resets the clock. Fixed pins (cameras, ALPR, audio sensors) persist while
 * [confirmed]; unconfirmed ones expire like mobile pins.
 */
@Serializable
data class Pin(
    val id: String,
    val category: Category,
    val kind: PinKind,
    val lat: Double,
    val lon: Double,
    val radiusM: Double,
    val firstSeen: Long,
    val lastSeen: Long,
    val expiresAt: Long?,
    val confirmed: Boolean = false,
    val detectionCount: Int = 1,
    val signatureIds: Set<String> = emptySet(),
    val vendor: String = "",
    val note: String? = null,
    val shared: Boolean = false,
    /** The OpenStreetMap node this pin was submitted as (docs/spec/osm.md); null if never submitted. */
    val osmNodeId: Long? = null,
) {
    val pos: LatLon get() = LatLon(lat, lon)
}

/** One detection with a place, as the pin rules need it. */
data class Sighting(val category: Category, val signatureId: String, val vendor: String, val pos: LatLon, val timeMs: Long)

object PinRules {
    const val TTL_MS = 7L * 24 * 3_600_000

    /** Merge radius: 200 m for things on wheels (patrol cars), 100 m otherwise. */
    fun radiusFor(c: Category) = if (c == Category.POLICE) 200.0 else 100.0

    fun kindFor(c: Category) = if (c.fixed) PinKind.FIXED else PinKind.MOBILE

    /**
     * The pin this sighting creates or extends: a same-category pin within the radius absorbs it (count + 1,
     * last seen now, expiry now + 7 d; a confirmed fixed pin keeps no expiry). Otherwise a new pin. An expired pin the
     * daily cleanup has not removed yet is not revived.
     */
    fun apply(pins: Collection<Pin>, s: Sighting): Pin {
        val r = radiusFor(s.category)
        val near = pins.filter { it.category == s.category && !isExpired(it, s.timeMs) }
            .map { it to Geo.distance(it.pos, s.pos) }.filter { it.second <= r }.minByOrNull { it.second }?.first
        return if (near != null) near.copy(
            lastSeen = maxOf(near.lastSeen, s.timeMs),
            expiresAt = if (near.kind == PinKind.FIXED && near.confirmed) null else maxOf(near.lastSeen, s.timeMs) + TTL_MS,
            detectionCount = near.detectionCount + 1,
            signatureIds = near.signatureIds + s.signatureId,
        ) else Pin(
            id = "gk:" + UUID.randomUUID(), category = s.category, kind = kindFor(s.category),
            lat = s.pos.lat, lon = s.pos.lon, radiusM = r, firstSeen = s.timeMs, lastSeen = s.timeMs,
            expiresAt = s.timeMs + TTL_MS, signatureIds = setOf(s.signatureId), vendor = s.vendor,
        )
    }

    fun isExpired(p: Pin, nowMs: Long) = p.expiresAt != null && nowMs >= p.expiresAt

    /** Real on a fixed pin confirms it (no expiry). Real on a mobile pin changes nothing but the mark. */
    fun confirm(p: Pin): Pin = if (p.kind == PinKind.FIXED) p.copy(confirmed = true, expiresAt = null) else p

    /** Un-confirming (or a confirmed pin's evidence going away) puts the 7-day clock back. */
    fun unconfirm(p: Pin, nowMs: Long): Pin = p.copy(confirmed = false, expiresAt = maxOf(p.lastSeen, nowMs) + TTL_MS)
}
