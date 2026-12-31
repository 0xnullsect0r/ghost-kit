package dev.nullsect0r.ghostkit.core.detect

import dev.nullsect0r.blindspot.core.geo.LatLon
import dev.nullsect0r.ghostkit.core.Category
import dev.nullsect0r.ghostkit.core.Radio
import dev.nullsect0r.ghostkit.core.capture.FieldCapture
import dev.nullsect0r.ghostkit.core.alert.AlertPolicy
import dev.nullsect0r.ghostkit.core.alert.AlertSettings
import dev.nullsect0r.ghostkit.core.alert.Decision
import dev.nullsect0r.ghostkit.core.alert.QuietReason
import dev.nullsect0r.ghostkit.core.alert.Trend
import dev.nullsect0r.ghostkit.core.alert.WatchlistEntry

/** One device on the live screen. [history] is (time, RSSI), at most one point per second, last 5 minutes. */
data class LiveDevice(
    val key: String,
    val latest: Classification,
    val firstSeenMs: Long,
    val lastSeenMs: Long,
    val bestRssi: Int,
    val history: List<Pair<Long, Int>>,
    val trend: Trend,
    val seen: Int,
)

sealed interface PipelineEvent {
    data class Detected(val key: String, val classification: Classification, val decision: Decision, val at: LatLon?) : PipelineEvent
    data class Patrol(val estimate: PatrolEstimate, val at: LatLon?) : PipelineEvent
    data class Following(val alert: FollowerAlert, val classification: Classification, val at: LatLon?) : PipelineEvent
}

/**
 * Everything between the radios and the UI/notifications (PLAN §5.1), pure Kotlin so it is unit-tested:
 * classify each advert, keep the live device table, decide alerts, infer patrol vehicles and followers.
 * Not thread-safe: the scanner feeds it from one thread. The UI reads [snapshot] at most once a second, so a busy
 * street never re-sorts on every packet.
 *
 * [mutedAt] answers "is this signal muted at this spot?" (learned spots, PLAN §7); M4 wires it to the database.
 */
class DetectionPipeline(
    private val classifier: Classifier,
    private val settings: () -> AlertSettings = { AlertSettings() },
    private val watchlist: () -> List<WatchlistEntry> = { emptyList() },
    private val mutedAt: (Classification, LatLon?) -> Boolean = { _, _ -> false },
    private val policy: AlertPolicy = AlertPolicy(),
    private val patrol: PatrolInference = PatrolInference(),
    private val follower: FollowerDetector = FollowerDetector(),
    private val keepMs: Long = 5 * 60_000,
) {
    private class Entry(val key: String, var latest: Classification, val first: Long) {
        var last = first
        var best = latest.advert.rssi
        var seen = 0
        var trend = Trend.UNKNOWN
        val history = ArrayDeque<Pair<Long, Int>>()
        val police = ArrayDeque<Classification>()
    }

    private val devices = LinkedHashMap<String, Entry>()
    private var lastPatrolMs = Long.MIN_VALUE / 2
    private var lastFollowerCheck = Long.MIN_VALUE / 2
    private val followerAlerted = HashMap<String, Long>()

    /**
     * Devices heard in the last [keepMs] that matched nothing: counted ("N other devices") and kept in memory only,
     * never written anywhere, so the user can export a field capture of them (PLAN §6).
     */
    private val others = HashMap<String, Other>()
    private class Other(var latest: Advert, var count: Int, var rssiMin: Int, var rssiMax: Int)
    val unmatched: Long get() = others.size.toLong()

    fun onAdvert(a: Advert, here: LatLon?): List<PipelineEvent> {
        val c = classifier.classify(a) ?: run { rememberOther(a); return emptyList() }
        return onClassified(c, here)
    }

    private fun rememberOther(a: Advert) {
        val key = a.address ?: a.name ?: a.ssid ?: "?"
        val o = others[key]
        if (o == null) {
            if (others.size >= FieldCapture.MAX_DEVICES) others.entries.minByOrNull { it.value.latest.timeMs }?.let { others.remove(it.key) }
            others[key] = Other(a, 1, a.rssi, a.rssi)
        } else {
            o.latest = a; o.count++; o.rssiMin = minOf(o.rssiMin, a.rssi); o.rssiMax = maxOf(o.rssiMax, a.rssi)
        }
    }

    /** The unrecognised devices heard in the last [keepMs], for a field capture. */
    fun unmatchedHeard(nowMs: Long): List<FieldCapture.Heard> {
        prune(nowMs)
        return others.values.map { FieldCapture.Heard(it.latest, it.count, it.rssiMin, it.rssiMax) }
    }

    /** Unrecognised Wi-Fi access points heard in the last [keepMs], strongest first. */
    fun accessPoints(nowMs: Long): List<AccessPoint> {
        prune(nowMs)
        return others.values.filter { it.latest.radio == Radio.WIFI && it.latest.address != null }.map {
            val a = it.latest
            AccessPoint(a.address!!, a.ssid, a.rssi, it.rssiMax, WifiInfo.band(a.frequencyMhz), WifiInfo.security(a.capabilities), it.count, a.timeMs)
        }.sortedByDescending { it.rssi }
    }

    /** Something an add-on classified itself (a radar detector's alert), through the same rules. */
    fun onClassified(classified: Classification, here: LatLon?): List<PipelineEvent> {
        val a = classified.advert
        val now = a.timeMs
        val key = DeviceKey.of(classified)
        val e = devices.getOrPut(key) { Entry(key, classified, now) }
        // Bluetooth 4 Remote ID sends one message per advert (ID, then position, then operator...): keep what the
        // drone said before, so the sheet shows all of it, not just the latest message.
        val prev = e.latest.drone
        val c = if (classified.drone != null && prev != null) classified.copy(drone = classified.drone.merge(prev)) else classified
        e.latest = c; e.last = now; e.seen++
        e.best = maxOf(e.best, a.rssi)
        if (e.history.isEmpty() || now / 1000 != e.history.last().first / 1000) e.history.addLast(now to a.rssi)
        while (e.history.isNotEmpty() && now - e.history.first().first > keepMs) e.history.removeFirst()

        val out = ArrayList<PipelineEvent>(2)
        val d = policy.decide(key, c, settings(), watchlist(), mutedAt(c, here))
        e.trend = (d as? Decision.Alert)?.trend ?: trendOf(e)
        out += PipelineEvent.Detected(key, c, d, here)

        if (c.category == Category.POLICE) {
            e.police.addLast(c)
            while (e.police.isNotEmpty() && now - e.police.first().advert.timeMs > 60_000) e.police.removeFirst()
            if (now - lastPatrolMs > 10 * 60_000 || now < lastPatrolMs) { // or the clock was set back
                val byDevice = devices.values.filter { it.police.isNotEmpty() }.associate { it.key to it.police.toList() }
                patrol.infer(byDevice, now)?.let { out += PipelineEvent.Patrol(it, here); lastPatrolMs = now }
            }
        }
        // A tracker the user told us to ignore ("my own AirTag") is never "following you" either.
        if (c.category == Category.TRACKER && here != null && (d as? Decision.Quiet)?.why != QuietReason.WATCHLIST_IGNORED) {
            follower.observe(key, c.hits.first().signature.id, here, now)
            if (now - lastFollowerCheck >= 30_000 || now < lastFollowerCheck) { // or the clock was set back
                lastFollowerCheck = now
                for (f in follower.evaluate(now)) {
                    val prev = followerAlerted[f.identity]
                    if (prev == null || now - prev > 15 * 60_000 || now < prev) {
                        // The rotated tracker's own classification, never just the advert that triggered the check.
                        val latest = devices[f.lastIdentity]?.latest ?: devices[f.identity]?.latest ?: continue
                        followerAlerted[f.identity] = now
                        out += PipelineEvent.Following(f, latest, here)
                    }
                }
            }
        }
        return out
    }

    private fun trendOf(e: Entry): Trend {
        val h = e.history.toList().takeLast(20)
        if (h.size < 4) return Trend.UNKNOWN
        val half = h.size / 2
        val old = h.take(half).map { it.second }.average(); val new = h.takeLast(half).map { it.second }.average()
        return when { new - old >= 4 -> Trend.CLOSER; old - new >= 4 -> Trend.FARTHER; else -> Trend.STEADY }
    }

    /** Drop devices not heard for [keepMs]. */
    fun prune(nowMs: Long) {
        devices.values.removeAll { nowMs - it.last > keepMs }
        others.values.removeAll { nowMs - it.latest.timeMs > keepMs }
    }

    /**
     * The live list: consumer trackers last, then alertable first, then category priority (police, drones,
     * surveillance), then likely over unlikely, then the strongest signal.
     */
    fun snapshot(nowMs: Long): List<LiveDevice> {
        prune(nowMs)
        return devices.values.map {
            LiveDevice(it.key, it.latest, it.first, it.last, it.best, it.history.toList(), it.trend, it.seen)
        }.sortedWith(
            compareBy<LiveDevice> { it.latest.category.consumer }
                .thenByDescending { it.latest.alertable }
                .thenBy { it.latest.category.priority }
                .thenByDescending { it.latest.confidence >= 0.5 }
                .thenByDescending { it.latest.advert.rssi },
        )
    }

    fun clear() { devices.clear(); others.clear() }
}
