package dev.nullsect0r.ghostkit.core.detect

import dev.nullsect0r.blindspot.core.geo.Geo
import dev.nullsect0r.blindspot.core.geo.LatLon

/** "This tracker is following you" (PLAN §5.1 follower logic). */
data class FollowerAlert(
    val identity: String,
    val signatureId: String,
    val firstSeenMs: Long,
    val lastSeenMs: Long,
    val sightings: Int,
    val maxDistanceM: Double,
    val places: Int,
    /** The identity the tracker was last heard under (after a rotation, not [identity], the track's first one). */
    val lastIdentity: String = identity,
) {
    val reason: String get() = "Seen $sightings times over ${(lastSeenMs - firstSeenMs) / 60_000} min, " +
        "across ${"%.1f".format(maxDistanceM / 1000)} km and $places places"
}

/**
 * The same tracker seen for at least [minSpanMs] and either across [minDistanceM] from where it was first seen or
 * at [minPlaces] distinct places (each [placeRadiusM] apart) is following you. In AirGuard's spirit, but with our
 * own thresholds: the plan's acceptance test is an alert within 15 min of co-travel.
 *
 * Rotating trackers: when an identity vanishes and a new one with the same signature appears within [linkGapMs],
 * and it is the only such candidate, the new identity is linked to the old one (an identity window on the payload
 * signature rather than on the MAC address, which rotates).
 */
class FollowerDetector(
    private val minSpanMs: Long = 10 * 60_000,
    private val minDistanceM: Double = 1_000.0,
    private val minPlaces: Int = 3,
    private val placeRadiusM: Double = 300.0,
    private val minSightings: Int = 4,
    private val linkGapMs: Long = 30_000,
    private val forgetAfterMs: Long = 60 * 60_000,
) {
    private class Point(val pos: LatLon, val timeMs: Long)
    private class Track(val root: String, val signatureId: String) {
        val points = ArrayList<Point>()
        var lastSeen = 0L
        var lastIdentity = root
    }

    private val tracks = HashMap<String, Track>()       // root identity -> track
    private val alias = HashMap<String, String>()        // identity -> root identity

    fun observe(identity: String, signatureId: String, pos: LatLon, timeMs: Long) {
        val root = alias[identity] ?: link(identity, signatureId, timeMs).also { alias[identity] = it }
        val t = tracks.getOrPut(root) { Track(root, signatureId) }
        t.points += Point(pos, timeMs)
        if (timeMs >= t.lastSeen) t.lastIdentity = identity
        t.lastSeen = maxOf(t.lastSeen, timeMs)
    }

    /** The root of a track that went quiet 1 s to [linkGapMs] ago with the same signature, if exactly one did. */
    private fun link(identity: String, signatureId: String, timeMs: Long): String {
        val candidates = tracks.values.filter { it.signatureId == signatureId && timeMs - it.lastSeen in 1_000..linkGapMs }
        return candidates.singleOrNull()?.root ?: identity
    }

    fun evaluate(nowMs: Long): List<FollowerAlert> {
        tracks.values.removeAll { nowMs - it.lastSeen > forgetAfterMs }
        alias.values.retainAll(tracks.keys)
        return tracks.values.mapNotNull { t ->
            val pts = t.points.sortedBy { it.timeMs }
            if (pts.size < minSightings) return@mapNotNull null
            val span = pts.last().timeMs - pts.first().timeMs
            if (span < minSpanMs) return@mapNotNull null
            val first = pts.first().pos
            val maxD = pts.maxOf { Geo.distance(first, it.pos) }
            val centres = ArrayList<LatLon>()
            for (p in pts) if (centres.none { Geo.distance(it, p.pos) < placeRadiusM }) centres += p.pos
            if (maxD < minDistanceM && centres.size < minPlaces) return@mapNotNull null
            FollowerAlert(t.root, t.signatureId, pts.first().timeMs, pts.last().timeMs, pts.size, maxD, centres.size, t.lastIdentity)
        }
    }
}
