package dev.nullsect0r.ghostkit.core.memory

import dev.nullsect0r.blindspot.core.geo.Geo
import dev.nullsect0r.blindspot.core.geo.LatLon

/** One recorded position on a trip (from an observation with a place). */
data class TripPoint(val tripId: String, val timeMs: Long, val pos: LatLon)

/** A trip as a line on the map ("Your trips", PLAN §5.2), oldest point first. */
data class TripLine(val tripId: String, val points: List<LatLon>)

/**
 * Turns raw trip points into lines worth drawing: grouped by trip in time order, points closer than [minStepM] to
 * the last kept one dropped (observations repeat the same place for every device heard there), then evenly thinned
 * to at most [maxPoints] per trip, always keeping the first and last. Trips with fewer than two points are skipped.
 */
object TripLines {
    const val MIN_STEP_M = 15.0
    const val MAX_POINTS = 400

    fun build(points: List<TripPoint>, minStepM: Double = MIN_STEP_M, maxPoints: Int = MAX_POINTS): List<TripLine> =
        points.groupBy { it.tripId }.mapNotNull { (id, ps) ->
            val kept = ArrayList<LatLon>()
            for (p in ps.sortedBy { it.timeMs }) {
                if (kept.isEmpty() || Geo.distance(kept.last(), p.pos) >= minStepM) kept += p.pos
            }
            // The trip's final position, even if it is a short step from the last kept one.
            ps.maxByOrNull { it.timeMs }?.pos?.let { last -> if (kept.size > 1 && kept.last() != last) kept += last }
            thin(kept, maxPoints).takeIf { it.size >= 2 }?.let { TripLine(id, it) }
        }

    /** At most [max] points, evenly spaced through [ps], first and last kept. */
    fun <T> thin(ps: List<T>, max: Int): List<T> {
        if (ps.size <= max || max < 2) return ps
        val step = (ps.size - 1).toDouble() / (max - 1)
        return (0 until max).map { ps[Math.round(it * step).toInt()] }
    }
}
