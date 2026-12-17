package dev.nullsect0r.ghostkit.core.detect

import dev.nullsect0r.ghostkit.core.Category
import kotlin.math.sqrt

/** "Likely patrol vehicle": several police-type devices together (PLAN §5.1 co-occurrence inference). */
data class PatrolEstimate(val deviceKeys: Set<String>, val confidence: Double, val coMoving: Boolean, val reason: String)

/**
 * Two or more distinct police-type devices heard within [windowMs] of each other, at least one of them
 * alert-worthy on its own, suggest a patrol vehicle. If their signal strengths rise and fall together
 * (Pearson r >= [minCorrelation] over >= [minSharedSeconds] shared seconds) they are moving together, which
 * raises the confidence. Supporting-only gear (radios, printers, routers) adds weight but can't start it.
 */
class PatrolInference(
    private val windowMs: Long = 60_000,
    private val minCorrelation: Double = 0.6,
    private val minSharedSeconds: Int = 8,
) {
    /** [byDevice]: each device's recent classifications (any order), keyed by a stable device key. */
    fun infer(byDevice: Map<String, List<Classification>>, nowMs: Long): PatrolEstimate? {
        val recent = byDevice.mapValues { (_, cs) ->
            cs.filter { it.category == Category.POLICE && it.advert.timeMs in (nowMs - windowMs)..nowMs }
        }.filterValues { it.isNotEmpty() }
        if (recent.size < 2 || recent.values.none { cs -> cs.any { it.alertable } }) return null
        val series = recent.mapValues { (_, cs) -> perSecond(cs) }
        val keys = series.keys.toList()
        var coMoving = false
        for (i in keys.indices) for (j in i + 1 until keys.size) {
            val r = pearson(series.getValue(keys[i]), series.getValue(keys[j]))
            if (r != null && r >= minCorrelation) coMoving = true
        }
        val vendors = recent.values.map { it.first().vendor }.toSet()
        val conf = (0.45 + 0.1 * recent.size + 0.05 * (vendors.size - 1) + if (coMoving) 0.15 else 0.0).coerceAtMost(0.95)
        val reason = "${recent.size} police-type devices together (${vendors.sorted().joinToString(", ")})" +
            if (coMoving) ", their signals moving together" else ""
        return PatrolEstimate(recent.keys, conf, coMoving, reason)
    }

    private fun perSecond(cs: List<Classification>): Map<Long, Double> =
        cs.groupBy { it.advert.timeMs / 1000 }.mapValues { (_, v) -> v.map { it.advert.rssi.toDouble() }.average() }

    private fun pearson(a: Map<Long, Double>, b: Map<Long, Double>): Double? {
        val shared = a.keys intersect b.keys
        if (shared.size < minSharedSeconds) return null
        val xs = shared.map { a.getValue(it) }; val ys = shared.map { b.getValue(it) }
        val mx = xs.average(); val my = ys.average()
        var sxy = 0.0; var sxx = 0.0; var syy = 0.0
        for (k in xs.indices) { val dx = xs[k] - mx; val dy = ys[k] - my; sxy += dx * dy; sxx += dx * dx; syy += dy * dy }
        if (sxx == 0.0 || syy == 0.0) return null
        return sxy / sqrt(sxx * syy)
    }
}
