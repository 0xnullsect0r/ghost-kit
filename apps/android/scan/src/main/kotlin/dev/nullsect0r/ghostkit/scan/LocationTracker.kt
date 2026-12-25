package dev.nullsect0r.ghostkit.scan

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Looper
import dev.nullsect0r.blindspot.core.geo.LatLon
import dev.nullsect0r.ghostkit.core.scan.LocationPlan
import dev.nullsect0r.ghostkit.core.scan.ScanMode

/**
 * Where the phone is, only to place pins and learned spots (PLAN §5.4). Android's own LocationManager: no Google
 * services. Drive uses GPS every 5 s; Walk and Low power take the network/passive providers every 30-60 s
 * ([LocationPlan]; Walk falls back to a slow GPS only without a network provider). A fix older than 2 minutes is
 * not used.
 */
@SuppressLint("MissingPermission")
class LocationTracker(private val ctx: Context) {
    private val lm = ctx.getSystemService(LocationManager::class.java)
    @Volatile private var last: Location? = null
    private var mode: ScanMode? = null

    private val listener = LocationListener { l -> if (better(l)) last = l }

    val here: LatLon?
        get() = last?.takeIf { System.currentTimeMillis() - it.time < 120_000 }?.let { LatLon(it.latitude, it.longitude) }

    /** Accuracy of [here] in metres, if known. */
    val accuracyM: Float? get() = last?.takeIf { it.hasAccuracy() }?.accuracy

    fun apply(m: ScanMode) {
        if (m == mode || lm == null || !Permissions.location(ctx)) return
        stop()
        mode = m
        val enabled = { p: String -> runCatching { lm.isProviderEnabled(p) }.getOrDefault(false) }
        val plan = LocationPlan.of(m, networkAvailable = enabled(LocationManager.NETWORK_PROVIDER))
        for (p in plan.providers) {
            if (enabled(p)) {
                runCatching { lm.requestLocationUpdates(p, plan.intervalMs, plan.minDistanceM, listener, Looper.getMainLooper()) }
                runCatching { lm.getLastKnownLocation(p) }.getOrNull()?.let { if (better(it)) last = it }
            }
        }
    }

    fun stop() {
        runCatching { lm?.removeUpdates(listener) }
        mode = null
    }

    private fun better(l: Location): Boolean {
        val cur = last ?: return true
        if (l.time - cur.time > 30_000) return true
        return !cur.hasAccuracy() || (l.hasAccuracy() && l.accuracy <= cur.accuracy * 1.5f)
    }
}
