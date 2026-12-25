package dev.nullsect0r.ghostkit.core.scan

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** The background modes (PLAN §5.4). Walk is the default. */
@Serializable
enum class ScanMode {
    @SerialName("drive") DRIVE,
    @SerialName("walk") WALK,
    @SerialName("low_power") LOW_POWER,
}

enum class BleScan { OFF, OPPORTUNISTIC, LOW_POWER, BALANCED, LOW_LATENCY }

/**
 * What the radios do, for a mode and the screen state. Android facts behind it (PLAN §8):
 * unfiltered BLE scans are suspended with the screen off, so screen-off scans always carry filters; Wi-Fi scans are
 * throttled to 4 per 2 minutes in the foreground (our service counts), so Drive spends that budget and the others
 * mostly listen to other apps' scans; Bluetooth Classic discovery is expensive and only runs in Drive. Wi-Fi Aware
 * (NaN Remote ID) keeps the Wi-Fi radio waking for NAN discovery windows, so it runs in Drive and in Walk with the
 * screen on, never in Low power (and only on phones that have it).
 */
data class ScanPolicy(
    val ble: BleScan,
    /** false: only the signature-derived ScanFilters (company IDs, service UUIDs), which keep working screen-off. */
    val bleUnfiltered: Boolean,
    /** Interval between our own Wi-Fi scans, or null to only listen to scans other apps and the system run. */
    val wifiIntervalMs: Long?,
    /** Interval between Bluetooth Classic discoveries, or null for none. */
    val btClassicIntervalMs: Long?,
    /** A passive Wi-Fi Aware subscription for Remote ID over NaN (where the phone supports it). */
    val wifiAware: Boolean,
    /** Radar and ESP32 add-ons (when connected). */
    val addOns: Boolean,
) {
    companion object {
        /** [alwaysOnFull]: the opt-in "Always-on full scanning" (Drive-level scanning all the time). */
        fun of(mode: ScanMode, screenOn: Boolean, alwaysOnFull: Boolean = false): ScanPolicy {
            val m = if (alwaysOnFull) ScanMode.DRIVE else mode
            return when (m) {
                ScanMode.DRIVE -> ScanPolicy(BleScan.LOW_LATENCY, bleUnfiltered = screenOn, wifiIntervalMs = 30_000,
                    btClassicIntervalMs = 120_000, wifiAware = true, addOns = true)
                ScanMode.WALK -> ScanPolicy(if (screenOn) BleScan.BALANCED else BleScan.LOW_POWER, bleUnfiltered = screenOn,
                    wifiIntervalMs = if (screenOn) 60_000 else null, btClassicIntervalMs = null, wifiAware = screenOn, addOns = false)
                ScanMode.LOW_POWER -> ScanPolicy(if (screenOn) BleScan.LOW_POWER else BleScan.OPPORTUNISTIC,
                    bleUnfiltered = false, wifiIntervalMs = null, btClassicIntervalMs = null, wifiAware = false, addOns = false)
            }
        }
    }
}

/**
 * Android's Wi-Fi scan budget (4 per 120 s for a foreground app) and BLE start quota (5 starts per 30 s, silently
 * throttled beyond). A request is allowed only if it stays inside the window, so we never get throttled into stale
 * results.
 */
class RateBudget(private val max: Int, private val windowMs: Long) {
    private val times = ArrayDeque<Long>()

    @Synchronized fun tryAcquire(nowMs: Long): Boolean {
        while (times.isNotEmpty() && nowMs - times.first() >= windowMs) times.removeFirst()
        if (times.size >= max) return false
        times.addLast(nowMs)
        return true
    }

    companion object {
        fun wifi() = RateBudget(4, 120_000)
        /** One under Android's limit of 5, to leave room for a restart the system makes. */
        fun bleStarts() = RateBudget(4, 30_000)
    }
}
