package dev.nullsect0r.ghostkit.core.scan

/**
 * When the BLE scan may (re)start (PLAN §8): one long-running scan, restarted only for a policy change, at most
 * [RateBudget.bleStarts] times in 30 s. A change the budget holds back is kept as [pending] and retried; if the
 * wanted policy goes back to the one already running before the retry, the held-back change is dropped (otherwise
 * a quick screen off/on would later apply the stale screen-off or screen-on policy). A failed start is retried
 * through the same budget.
 */
class BleStartGate(private val starts: RateBudget = RateBudget.bleStarts()) {
    var running: ScanPolicy? = null
        private set
    var pending: ScanPolicy? = null
        private set

    /** The policy to start now, or null: already running, or held back as [pending]. */
    @Synchronized fun request(policy: ScanPolicy, nowMs: Long): ScanPolicy? {
        if (policy == running) { pending = null; return null }
        if (!starts.tryAcquire(nowMs)) { pending = policy; return null }
        pending = null
        return policy
    }

    /** The held-back change, if the budget now allows it. */
    @Synchronized fun retry(nowMs: Long): ScanPolicy? = pending?.let { request(it, nowMs) }

    @Synchronized fun started(policy: ScanPolicy) { running = policy }

    /** The start failed (or Android stopped the scan): try [policy] again when the budget allows. */
    @Synchronized fun failed(policy: ScanPolicy?) {
        if (running == policy) running = null
        if (policy != null && pending == null) pending = policy
    }

    @Synchronized fun stopped() { running = null; pending = null }
}

/** Which location providers a mode asks for, and how often (PLAN §5.4: location only places pins). */
data class LocationPlan(val providers: List<String>, val intervalMs: Long, val minDistanceM: Float = 10f) {
    companion object {
        const val GPS = "gps"
        const val NETWORK = "network"
        const val PASSIVE = "passive"

        /**
         * Drive: GPS every 5 s (the phone is charging in the car). Walk: the network provider every 30 s, and GPS
         * (every 2 minutes, so the chip sleeps between fixes) only when the phone has no network provider, as on
         * some Google-free ROMs. Low power: whatever other apps ask for, plus the network provider each minute.
         */
        fun of(mode: ScanMode, networkAvailable: Boolean): LocationPlan = when (mode) {
            ScanMode.DRIVE -> LocationPlan(listOf(GPS, NETWORK), 5_000)
            ScanMode.WALK -> if (networkAvailable) LocationPlan(listOf(NETWORK), 30_000) else LocationPlan(listOf(GPS), 120_000)
            ScanMode.LOW_POWER -> LocationPlan(listOf(PASSIVE, NETWORK), 60_000)
        }
    }
}

/**
 * Automatic Drive (PLAN §5.4): on while any reason holds (car Bluetooth, Blindspot navigating) and for [graceMs]
 * after the last one ends. Time is the elapsed-since-boot clock, which keeps counting while the phone sleeps (a
 * Handler delay does not, so a 5-minute grace could otherwise keep Drive-level scanning on for hours).
 */
class DriveGrace(private val graceMs: Long = 5 * 60_000) {
    private val reasons = mutableSetOf<String>()
    /** When the grace period ends, or null when none is running. */
    var offAtMs: Long? = null
        private set

    @Synchronized fun on(reason: String) { reasons += reason; offAtMs = null }

    @Synchronized fun off(reason: String, nowMs: Long) {
        val wasActive = active(nowMs)
        reasons -= reason
        if (reasons.isEmpty()) offAtMs = if (wasActive) nowMs + graceMs else null
    }

    @Synchronized fun clear() { reasons.clear(); offAtMs = null }

    @Synchronized fun active(nowMs: Long): Boolean = reasons.isNotEmpty() || (offAtMs?.let { nowMs < it } ?: false)
}
