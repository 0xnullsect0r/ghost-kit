package dev.nullsect0r.ghostkit.core.alert

import dev.nullsect0r.ghostkit.core.Category
import dev.nullsect0r.ghostkit.core.detect.Classification
import kotlinx.serialization.Serializable
import kotlin.math.roundToInt

/** What the app does with one category: announce it, log it quietly, or keep it off the live list as well. */
enum class CategoryMode { ALERT, SILENT, HIDDEN }

/** Per-category alert settings (PLAN §5.1). [hidden] also keeps the category off the live list (still logged). */
@Serializable
data class CategoryAlert(val enabled: Boolean, val sound: Boolean = true, val haptic: Boolean = true, val hidden: Boolean = false) {
    val mode: CategoryMode get() = when { hidden -> CategoryMode.HIDDEN; enabled -> CategoryMode.ALERT; else -> CategoryMode.SILENT }
    fun withMode(m: CategoryMode) = copy(enabled = m == CategoryMode.ALERT, hidden = m == CategoryMode.HIDDEN)
}

@Serializable
data class AlertSettings(
    val categories: Map<Category, CategoryAlert> = Category.entries.associateWith { CategoryAlert(it.alertsByDefault) },
    /** Below this confidence an alertable match is logged, not announced. */
    val minConfidence: Double = 0.5,
    /** Alert once more inside the cooldown when the device is clearly getting closer (PLAN §5.1 RSSI trend). */
    val alertWhenCloser: Boolean = true,
    /** Collapse consumer trackers into one expandable row on the live list. */
    val groupTrackers: Boolean = true,
    /** Set once the tracker default (alerts off, 2026-12) has been applied to settings saved before it. */
    val trackersQuietApplied: Boolean = false,
) {
    fun of(c: Category) = categories[c] ?: CategoryAlert(c.alertsByDefault)
    fun mode(c: Category) = of(c).mode
    fun withMode(c: Category, m: CategoryMode) = copy(categories = categories + (c to of(c).withMode(m)))

    /**
     * Settings saved before trackers went quiet by default still say "alert" for them (that was the default, not a
     * choice), which is what flooded the notification shade with every AirTag on the street. Apply the new default once.
     */
    fun migrated(): AlertSettings = if (trackersQuietApplied) this else {
        val t = of(Category.TRACKER)
        copy(categories = categories + (Category.TRACKER to t.copy(enabled = false)), trackersQuietApplied = true)
    }
}

enum class Trend { CLOSER, STEADY, FARTHER, UNKNOWN }

/** What to do with one classified advert. */
sealed interface Decision {
    /** Show it as an alert: a notification with sound/haptic per settings. */
    data class Alert(val reason: String, val sound: Boolean, val haptic: Boolean, val trend: Trend, val closer: Boolean = false, val forced: Boolean = false) : Decision
    /** Record it (live list, history) without announcing: the reason says why it was quiet. */
    data class Quiet(val why: QuietReason) : Decision
}

enum class QuietReason { NOT_ALERTABLE, CATEGORY_OFF, LOW_CONFIDENCE, COOLDOWN, WATCHLIST_IGNORED, MUTED_SPOT }

/**
 * Decides, per advert, whether to alert (PLAN §5.1 alert rules): the watchlist first (ignore wins, then
 * always-alert), then learned-spot muting (passed in by the caller, PLAN §7), category switches, the confidence
 * floor and a per-device cooldown. Inside the cooldown a device that is clearly getting closer may alert once more
 * (see [closerDb]). Stateful only for the cooldowns and RSSI history; the clock is the advert's.
 */
class AlertPolicy(
    private val cooldownMs: (Category) -> Long = ::defaultCooldown,
    private val historyMs: Long = 60_000,
    /** How much stronger (dB, smoothed) than at the last alert a CLOSER device must be to alert again in its cooldown. */
    private val closerDb: Double = 8.0,
) {
    private val lastAlert = HashMap<String, Long>()
    /** Smoothed RSSI at each device's last alert. */
    private val alertRssi = HashMap<String, Double>()
    /** How many readings went into [alertRssi]; until it is [SMOOTH_N], the baseline follows the readings. */
    private val baselineN = HashMap<String, Int>()
    /** Devices that already had their one "getting closer" alert in the current cooldown. */
    private val closerSent = HashSet<String>()
    private val rssi = HashMap<String, ArrayDeque<Pair<Long, Int>>>()

    fun decide(
        key: String,
        c: Classification,
        settings: AlertSettings,
        watchlist: List<WatchlistEntry> = emptyList(),
        mutedHere: Boolean = false,
    ): Decision {
        val now = c.advert.timeMs
        val trend = recordRssi(key, now, c.advert.rssi)
        val w = watchlist.actionFor(c)
        if (w?.action == WatchlistEntry.Action.IGNORE) return Decision.Quiet(QuietReason.WATCHLIST_IGNORED)
        val forced = w?.action == WatchlistEntry.Action.ALWAYS_ALERT
        val cat = settings.of(c.category)
        if (!forced) {
            if (!c.alertable) return Decision.Quiet(QuietReason.NOT_ALERTABLE)
            if (mutedHere) return Decision.Quiet(QuietReason.MUTED_SPOT)
            if (!cat.enabled || cat.hidden) return Decision.Quiet(QuietReason.CATEGORY_OFF)
            if (c.confidence < settings.minConfidence) return Decision.Quiet(QuietReason.LOW_CONFIDENCE)
        }
        val watch = if (forced) "On your watchlist (${w.label}). " else ""
        val smoothed = smoothedRssi(key)
        val last = lastAlert[key]
        if (last != null && now - last in 0 until cooldownMs(c.category)) { // a clock set back ends the cooldown
            val n = rssi[key].orEmpty().size.coerceAtMost(SMOOTH_N)
            if ((baselineN[key] ?: SMOOTH_N) < SMOOTH_N) {
                // The alert came on the first packet or two: one weak reading must not be the yardstick for "closer".
                alertRssi[key] = smoothed
                baselineN[key] = n
                return Decision.Quiet(QuietReason.COOLDOWN)
            }
            val rise = smoothed - (alertRssi[key] ?: return Decision.Quiet(QuietReason.COOLDOWN))
            if (!settings.alertWhenCloser || trend != Trend.CLOSER || key in closerSent || rise < closerDb) return Decision.Quiet(QuietReason.COOLDOWN)
            closerSent += key
            alertRssi[key] = smoothed
            baselineN[key] = n
            val why = "Getting closer: the signal is ${rise.roundToInt()} dB stronger than at the last alert. " + watch + c.reason
            return Decision.Alert(why, cat.sound, cat.haptic, trend, closer = true, forced = forced)
        }
        lastAlert[key] = now
        alertRssi[key] = smoothed
        baselineN[key] = rssi[key].orEmpty().size.coerceAtMost(SMOOTH_N)
        closerSent -= key
        return Decision.Alert(watch + c.reason, cat.sound, cat.haptic, trend, forced = forced)
    }

    /** The mean of the last few readings, so one strong packet doesn't count as an approach. */
    private fun smoothedRssi(key: String): Double = rssi[key].orEmpty().takeLast(SMOOTH_N).map { it.second }.average()

    /** Signal trend over the last [historyMs]: the mean of the newer half against the older half (>= 4 dB). */
    private fun recordRssi(key: String, t: Long, r: Int): Trend {
        val q = rssi.getOrPut(key) { ArrayDeque() }
        q.addLast(t to r)
        while (q.isNotEmpty() && t - q.first().first > historyMs) q.removeFirst()
        if (q.size < 4) return Trend.UNKNOWN
        val half = q.size / 2
        val old = q.take(half).map { it.second }.average()
        val new = q.drop(q.size - half).map { it.second }.average()
        return when {
            new - old >= 4 -> Trend.CLOSER
            old - new >= 4 -> Trend.FARTHER
            else -> Trend.STEADY
        }
    }

    companion object {
        private const val SMOOTH_N = 4

        /** Trackers re-alert every 15 min; mobile gear every 10 (BWCDEVICE only shows in some packets: hold 2+ min); fixed gear every hour. */
        fun defaultCooldown(c: Category): Long = when (c) {
            Category.TRACKER -> 15 * 60_000L
            Category.POLICE, Category.DRONE, Category.RADAR -> 10 * 60_000L
            Category.ALPR, Category.CAMERA, Category.AUDIO_SENSOR -> 60 * 60_000L
            Category.OTHER -> 30 * 60_000L
        }
    }
}
