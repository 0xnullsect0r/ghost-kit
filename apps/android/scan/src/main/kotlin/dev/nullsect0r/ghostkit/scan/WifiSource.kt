package dev.nullsect0r.ghostkit.scan

import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.wifi.ScanResult
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.core.content.ContextCompat
import dev.nullsect0r.ghostkit.core.Radio
import dev.nullsect0r.ghostkit.core.detect.Advert
import dev.nullsect0r.ghostkit.core.detect.isLocallyAdministered
import dev.nullsect0r.ghostkit.core.scan.RateBudget
import dev.nullsect0r.ghostkit.core.scan.ScanPolicy
import dev.nullsect0r.ghostkit.core.scan.WifiHealth

/**
 * Wi-Fi access points (PLAN §5.1, §8). Always listens to scan results that the system or other apps trigger (free,
 * no throttling); requests its own scans only as often as the policy says and never past Android's 4 per 2 minutes.
 * Each access point is reported once per scan; results older than 2 minutes are dropped, so nothing stale shows.
 */
@SuppressLint("MissingPermission")
class WifiSource(private val ctx: Context, private val sink: AdvertSink) : RadioSource {
    override val name = "wifi"
    private val wifi = ctx.applicationContext.getSystemService(WifiManager::class.java)
    private val budget = RateBudget.wifi()
    private val main = Handler(Looper.getMainLooper())
    private var interval: Long? = null
    private var listening = false
    private val seenAt = HashMap<String, Long>() // BSSID -> scan timestamp (µs) already reported
    /** Requests, refusals, fresh and cached result sets: the live screen's Wi-Fi health line. */
    val health = WifiHealth()

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) {
            health.onResults(i.getBooleanExtra(WifiManager.EXTRA_RESULTS_UPDATED, false), SystemClock.elapsedRealtime())
            deliver()
        }
    }

    private val tick = object : Runnable {
        override fun run() {
            val iv = interval ?: return
            if (budget.tryAcquire(SystemClock.elapsedRealtime())) {
                @Suppress("DEPRECATION") health.onRequest(runCatching { wifi?.startScan() == true }.getOrDefault(false))
            }
            main.postDelayed(this, iv)
        }
    }

    override fun unavailable(): String? {
        if (wifi == null) return "unsupported"
        if (!Permissions.wifiScan(ctx)) return "permission"
        if (!Permissions.locationOn(ctx)) return "location_off"
        return null
    }

    override fun apply(policy: ScanPolicy) {
        if (unavailable() != null) { stop(); return }
        if (!listening) {
            ContextCompat.registerReceiver(ctx, receiver, IntentFilter(WifiManager.SCAN_RESULTS_AVAILABLE_ACTION), ContextCompat.RECEIVER_NOT_EXPORTED)
            listening = true
            deliver() // whatever the last scan found
        }
        if (policy.wifiIntervalMs != interval) {
            main.removeCallbacks(tick)
            interval = policy.wifiIntervalMs
            if (interval != null) main.post(tick)
        }
    }

    override fun stop() {
        main.removeCallbacks(tick)
        interval = null
        if (listening) { runCatching { ctx.unregisterReceiver(receiver) }; listening = false }
    }

    private fun deliver() {
        val results = runCatching { wifi?.scanResults }.getOrNull() ?: return
        val nowUs = SystemClock.elapsedRealtime() * 1000
        val now = System.currentTimeMillis()
        for (r in results) {
            if (nowUs - r.timestamp > 120_000_000) continue // older than 2 minutes: stale
            val bssid = r.BSSID?.uppercase() ?: continue
            if (seenAt[bssid] == r.timestamp) continue
            seenAt[bssid] = r.timestamp
            sink.onAdvert(toAdvert(r, bssid, now))
        }
        if (seenAt.size > 2000) seenAt.clear()
    }

    private fun toAdvert(r: ScanResult, bssid: String, now: Long): Advert {
        val ssid = if (Build.VERSION.SDK_INT >= 33) r.wifiSsid?.toString()?.removeSurrounding("\"") else @Suppress("DEPRECATION") r.SSID
        val ies = if (Build.VERSION.SDK_INT >= 30) {
            r.informationElements.filter { it.id == 221 }.map { e ->
                val b = e.bytes; ByteArray(b.remaining()).also { b.duplicate().get(it) }
            }
        } else emptyList()
        return Advert(Radio.WIFI, bssid, !isLocallyAdministered(bssid), r.level, now, ssid = ssid?.takeIf { it.isNotEmpty() && it != "<unknown ssid>" }, vendorIes = ies,
            frequencyMhz = r.frequency, capabilities = r.capabilities)
    }
}
