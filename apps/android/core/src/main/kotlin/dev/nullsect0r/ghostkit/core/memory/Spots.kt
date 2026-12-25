package dev.nullsect0r.ghostkit.core.memory

import dev.nullsect0r.blindspot.core.geo.Geo
import dev.nullsect0r.blindspot.core.geo.LatLon
import dev.nullsect0r.ghostkit.core.Category
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
enum class SpotState {
    /** Alerts for this signal here are suppressed (logged, counted, silent). */
    @SerialName("muted") MUTED,
    /** Marked Real: alerts here are flagged as known; fixed gear gets a confidence boost. */
    @SerialName("confirmed") CONFIRMED,
    /** Being watched for auto-learn (not yet 3 trips). Invisible to the user. */
    @SerialName("candidate") CANDIDATE,
    /** An auto-mute the user undid: it never auto-mutes here again. */
    @SerialName("dismissed") DISMISSED,
}

@Serializable
enum class SpotOrigin { @SerialName("manual") MANUAL, @SerialName("auto") AUTO }

/** Uniden-style learned spot (PLAN §7). [signalKey] is the signature id; muting applies per signal kind. */
@Serializable
data class LearnedSpot(
    val id: String,
    val lat: Double,
    val lon: Double,
    val radiusM: Double = SpotRules.RADIUS_M,
    val signalKey: String,
    val category: Category,
    val label: String = "",
    val state: SpotState,
    val origin: SpotOrigin,
    val tripIds: Set<String> = emptySet(),
    val passCount: Int = 0,
    val lastPass: Long,
    /** "Muted N times": suppressed alerts since it was muted. */
    val mutedCount: Int = 0,
) {
    val pos: LatLon get() = LatLon(lat, lon)
}

object SpotRules {
    const val RADIUS_M = 150.0
    const val AUTO_TRIPS = 3
    const val DECAY_MS = 90L * 24 * 3_600_000

    fun near(spots: Collection<LearnedSpot>, key: String, pos: LatLon, vararg states: SpotState): LearnedSpot? =
        spots.filter { it.signalKey == key && (states.isEmpty() || it.state in states) }
            .map { it to Geo.distance(it.pos, pos) }.filter { it.second <= it.first.radiusM }.minByOrNull { it.second }?.first

    /** Is this signal muted here? (A *new* signal at a muted spot still alerts: the key is per signal.) */
    fun mutedAt(spots: Collection<LearnedSpot>, key: String, pos: LatLon?): LearnedSpot? =
        pos?.let { near(spots, key, it, SpotState.MUTED) }

    /** The user marks an alert False: a manual muted spot here (or an existing spot for this key turns muted). */
    fun markFalse(spots: Collection<LearnedSpot>, key: String, category: Category, label: String, pos: LatLon, nowMs: Long): LearnedSpot =
        near(spots, key, pos)?.copy(state = SpotState.MUTED, origin = SpotOrigin.MANUAL, lastPass = nowMs, label = label)
            ?: LearnedSpot(UUID.randomUUID().toString(), pos.lat, pos.lon, signalKey = key, category = category, label = label,
                state = SpotState.MUTED, origin = SpotOrigin.MANUAL, lastPass = nowMs)

    /** The user marks an alert Real: a confirmed spot (which also blocks auto-muting there). */
    fun markReal(spots: Collection<LearnedSpot>, key: String, category: Category, label: String, pos: LatLon, nowMs: Long): LearnedSpot =
        near(spots, key, pos)?.copy(state = SpotState.CONFIRMED, origin = SpotOrigin.MANUAL, lastPass = nowMs, label = label)
            ?: LearnedSpot(UUID.randomUUID().toString(), pos.lat, pos.lon, signalKey = key, category = category, label = label,
                state = SpotState.CONFIRMED, origin = SpotOrigin.MANUAL, lastPass = nowMs)

    /**
     * Auto-learn: record that [key] was seen here on [tripId]. The same key at the same spot on 3 *distinct* trips,
     * never marked Real, becomes an auto-muted spot. Mobile police gear never auto-mutes (a patrol car parked at
     * the same station is still a patrol car). Returns the spot to save, or null if nothing changes.
     */
    fun recordPass(spots: Collection<LearnedSpot>, key: String, category: Category, label: String, pos: LatLon, tripId: String, nowMs: Long): LearnedSpot? {
        val s = near(spots, key, pos)
        if (s == null) {
            if (category == Category.POLICE) return null
            return LearnedSpot(UUID.randomUUID().toString(), pos.lat, pos.lon, signalKey = key, category = category, label = label,
                state = SpotState.CANDIDATE, origin = SpotOrigin.AUTO, tripIds = setOf(tripId), passCount = 1, lastPass = nowMs)
        }
        if (tripId in s.tripIds) return null // one pass per trip: 3 passes on one trip are not 3 trips
        val trips = (s.tripIds + tripId).let { if (it.size > 10) it.toList().takeLast(10).toSet() else it }
        var next = s.copy(tripIds = trips, passCount = s.passCount + 1, lastPass = nowMs)
        if (s.state == SpotState.CANDIDATE && trips.size >= AUTO_TRIPS && category != Category.POLICE) next = next.copy(state = SpotState.MUTED)
        return next
    }

    /**
     * A suppressed alert: count it ("muted N times"). It is also a pass (a muted signal makes no pin, so
     * [recordPass] never runs for it): without this an auto-muted spot passed daily would decay after 90 days.
     */
    fun suppressed(s: LearnedSpot, nowMs: Long) = s.copy(mutedCount = s.mutedCount + 1, lastPass = maxOf(s.lastPass, nowMs))

    /** Undo an auto-mute (or un-mute a manual one): it stays known, and never auto-mutes again here. */
    fun undo(s: LearnedSpot) = s.copy(state = SpotState.DISMISSED, mutedCount = 0)

    /** Auto spots (muted or candidates) fade after 90 days without a pass. Manual marks stay until removed. */
    fun decayed(s: LearnedSpot, nowMs: Long) = s.origin == SpotOrigin.AUTO && s.state != SpotState.DISMISSED && nowMs - s.lastPass > DECAY_MS
}

/** Trips: a new one when Drive starts or stops, or after 30 minutes without any detection (PLAN §7 auto-learn). */
class TripClock(private val gapMs: Long = 30 * 60_000) {
    var current: String = UUID.randomUUID().toString()
        private set
    var startedAt: Long = 0
        private set
    private var last = Long.MIN_VALUE / 2

    /** Returns the trip id for activity at [nowMs], starting a new trip after a long gap or when [modeChanged]. */
    fun at(nowMs: Long, modeChanged: Boolean = false): String {
        if (modeChanged || nowMs - last > gapMs) { current = UUID.randomUUID().toString(); startedAt = nowMs }
        last = nowMs
        return current
    }
}
