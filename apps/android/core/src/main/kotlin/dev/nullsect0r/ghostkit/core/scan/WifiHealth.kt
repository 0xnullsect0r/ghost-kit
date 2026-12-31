package dev.nullsect0r.ghostkit.core.scan

/**
 * Wi-Fi scan health for the live screen (re/SPEC.md diagnostics): how many scans we asked for, how many Android
 * refused (throttling), how many result sets were fresh against cached, and when results were last fresh.
 * Clock-driven (a monotonic clock) and pure, so it is tested; the Wi-Fi source feeds it on the main thread and the
 * scan thread reads [snapshot], hence the lock.
 */
class WifiHealth(private val staleMs: Long = 3 * 60_000) {
    enum class State { IDLE, HEALTHY, THROTTLED, STALE }

    data class Snapshot(
        val state: State, val requested: Int, val refused: Int, val fresh: Int, val cached: Int,
        /** Milliseconds since the last fresh result set, or null if none yet. */
        val freshAgoMs: Long?,
    )

    private var requested = 0
    private var refused = 0
    private var fresh = 0
    private var cached = 0
    private var lastFreshMs: Long? = null
    private var lastRequestRefused = false

    /** We asked Android for a scan; [accepted] is what startScan() returned (false: throttled or busy). */
    @Synchronized fun onRequest(accepted: Boolean) {
        requested++
        if (!accepted) refused++
        lastRequestRefused = !accepted
    }

    /** A scan-results broadcast; [updated] is EXTRA_RESULTS_UPDATED (false: Android handed back the old results). */
    @Synchronized fun onResults(updated: Boolean, nowMs: Long) {
        if (updated) { fresh++; lastFreshMs = nowMs; lastRequestRefused = false } else cached++
    }

    @Synchronized fun snapshot(nowMs: Long): Snapshot {
        val ago = lastFreshMs?.let { nowMs - it }
        val state = when {
            requested == 0 && fresh == 0 && cached == 0 -> State.IDLE
            lastRequestRefused -> State.THROTTLED
            ago == null || ago > staleMs -> State.STALE
            else -> State.HEALTHY
        }
        return Snapshot(state, requested, refused, fresh, cached, ago)
    }
}
