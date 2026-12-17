package dev.nullsect0r.ghostkit.core.alert

import dev.nullsect0r.ghostkit.core.Category
import dev.nullsect0r.ghostkit.core.detect.Classification
import kotlinx.serialization.Serializable

/** Per-category alert settings (PLAN §5.1). */
@Serializable
data class CategoryAlert(val enabled: Boolean, val sound: Boolean = true, val haptic: Boolean = true)

@Serializable
data class AlertSettings(
    val categories: Map<Category, CategoryAlert> = Category.entries.associateWith { CategoryAlert(it.alertsByDefault) },
    /** Below this confidence an alertable match is logged, not announced. */
    val minConfidence: Double = 0.5,
) {
    fun of(c: Category) = categories[c] ?: CategoryAlert(c.alertsByDefault)
}

enum class Trend { CLOSER, STEADY, FARTHER, UNKNOWN }

/** What to do with one classified advert. */
sealed interface Decision {
    /** Show it as an alert: a notification with sound/haptic per settings. */
    data class Alert(val reason: String, val sound: Boolean, val haptic: Boolean, val trend: Trend) : Decision
    /** Record it (live list, history) without announcing: the reason says why it was quiet. */
    data class Quiet(val why: QuietReason) : Decision
}

enum class QuietReason { NOT_ALERTABLE, CATEGORY_OFF, LOW_CONFIDENCE, COOLDOWN, WATCHLIST_IGNORED, MUTED_SPOT }

/**
 * Decides, per advert, whether to alert (PLAN §5.1 alert rules): the watchlist first (ignore wins, then
 * always-alert), then learned-spot muting (passed in by the caller, PLAN §7), category switches, the confidence
 * floor and a per-device cooldown. Stateful only for the cooldowns and RSSI history; the clock is the advert's.
 */
class AlertPolicy(
    private val cooldownMs: (Category) -> Long = ::defaultCooldown,
    private val historyMs: Long = 60_000,
) {
    private val lastAlert = HashMap<String, Long>()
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
            if (!cat.enabled) return Decision.Quiet(QuietReason.CATEGORY_OFF)
            if (c.confidence < settings.minConfidence) return Decision.Quiet(QuietReason.LOW_CONFIDENCE)
        }
        val last = lastAlert[key]
        if (last != null && now - last < cooldownMs(c.category)) return Decision.Quiet(QuietReason.COOLDOWN)
        lastAlert[key] = now
        val why = (if (forced) "On your watchlist (${w!!.label}). " else "") + c.reason
        return Decision.Alert(why, cat.sound, cat.haptic, trend)
    }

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
        /** Trackers re-alert every 15 min; mobile gear every 10 (BWCDEVICE only shows in some packets: hold 2+ min); fixed gear every hour. */
        fun defaultCooldown(c: Category): Long = when (c) {
            Category.TRACKER -> 15 * 60_000L
            Category.POLICE, Category.DRONE, Category.RADAR -> 10 * 60_000L
            Category.ALPR, Category.CAMERA, Category.AUDIO_SENSOR -> 60 * 60_000L
            Category.OTHER -> 30 * 60_000L
        }
    }
}
