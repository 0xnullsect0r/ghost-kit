package dev.nullsect0r.ghostkit.core.alert

import dev.nullsect0r.ghostkit.core.Category

/**
 * The last step before the notification shade. [AlertPolicy] decides per device, but devices are many (a busy
 * street on the first scan) and their keys change with every address rotation, so per-device cooldowns alone let
 * hundreds of alerts out in the first second. The gate lets through at most one notification per category per
 * [categoryWindowMs] and at most [maxPerSecond] overall; everything else is folded into one summary notification
 * ("12 new devices nearby") that is updated at most once per [summaryEveryMs]. Watchlist "always alert" entries
 * skip the category window but not the global limit. Pure, so it is tested; feed it a monotonic clock (adverts from
 * different radios arrive slightly out of time order).
 */
class AlertGate(
    private val categoryWindowMs: Long = 60_000,
    private val maxPerSecond: Int = 2,
    private val summaryEveryMs: Long = 1_000,
    /** After this long without anything new the summary count starts again from zero. */
    private val summaryResetMs: Long = 10 * 60_000,
) {
    sealed interface Out {
        /** Post this alert as its own notification. */
        data object Post : Out
        /** Folded into the summary; [summaryDue] says when to (re)post it. */
        data object Folded : Out
    }

    /** "[count] new devices nearby", with the count per category. */
    data class Summary(val count: Int, val byCategory: Map<Category, Int>)

    private val lastPost = HashMap<Category, Long>()
    private val recent = ArrayDeque<Long>()
    private val folded = LinkedHashMap<Category, Int>()
    private var lastFoldMs = Long.MIN_VALUE / 2
    private var lastSummaryMs = Long.MIN_VALUE / 2
    private var summaryDirty = false

    fun offer(category: Category, nowMs: Long, forced: Boolean = false): Out {
        while (recent.isNotEmpty() && nowMs - recent.first() >= 1_000) recent.removeFirst()
        val last = lastPost[category]
        val inWindow = last != null && nowMs - last < categoryWindowMs
        if ((inWindow && !forced) || recent.size >= maxPerSecond) return fold(category, nowMs)
        lastPost[category] = nowMs
        recent.addLast(nowMs)
        return Out.Post
    }

    private fun fold(category: Category, nowMs: Long): Out {
        if (nowMs - lastFoldMs >= summaryResetMs) folded.clear()
        folded[category] = (folded[category] ?: 0) + 1
        lastFoldMs = nowMs
        summaryDirty = true
        return Out.Folded
    }

    /** The summary to post now, or null (nothing new, or posted less than [summaryEveryMs] ago). Call after [offer] and on a timer. */
    fun summaryDue(nowMs: Long): Summary? {
        if (!summaryDirty) return null
        if (nowMs - lastSummaryMs < summaryEveryMs) return null
        lastSummaryMs = nowMs
        summaryDirty = false
        return Summary(folded.values.sum(), folded.toMap())
    }

    /** The user dismissed the summary: start counting again. */
    fun summaryDismissed() { folded.clear(); summaryDirty = false }
}
