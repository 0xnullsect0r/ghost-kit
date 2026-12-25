package dev.nullsect0r.ghostkit.scan

import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.wifi.aware.AttachCallback
import android.net.wifi.aware.DiscoverySessionCallback
import android.net.wifi.aware.PeerHandle
import android.net.wifi.aware.SubscribeConfig
import android.net.wifi.aware.SubscribeDiscoverySession
import android.net.wifi.aware.WifiAwareManager
import android.net.wifi.aware.WifiAwareSession
import android.os.Handler
import android.os.Looper
import androidx.core.content.ContextCompat
import dev.nullsect0r.ghostkit.core.detect.RemoteIdNan
import dev.nullsect0r.ghostkit.core.scan.ScanPolicy

/**
 * Remote ID over Wi-Fi NaN (PLAN §5.1): a passive Wi-Fi Aware subscription to the Open Drone ID service. Each
 * discovery's service-specific info becomes a Wi-Fi advert for the usual Remote ID signature ([RemoteIdNan]).
 *
 * Only on phones with Wi-Fi Aware (FEATURE_WIFI_AWARE), only while Aware is available (it drops out with a hotspot
 * or some Wi-Fi Direct use; ACTION_WIFI_AWARE_STATE_CHANGED says when it comes back), and only when the policy
 * asks for it. Passive: Ghost Kit never transmits a subscribe frame. A phone without Aware is not a problem worth a
 * banner (most phones), so [unavailable] only reports a missing permission on phones that have it.
 */
@SuppressLint("MissingPermission")
class WifiAwareSource(private val ctx: Context, private val sink: AdvertSink) : RadioSource {
    override val name = "wifi_aware"
    private val supported = ctx.packageManager.hasSystemFeature(PackageManager.FEATURE_WIFI_AWARE)
    private val aware: WifiAwareManager? =
        if (supported) ctx.applicationContext.getSystemService(WifiAwareManager::class.java) else null
    private val main = Handler(Looper.getMainLooper())
    private var wanted = false
    private var listening = false
    private var attaching = false
    private var session: WifiAwareSession? = null
    private var subscription: SubscribeDiscoverySession? = null

    private val stateReceiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) = sync()
    }

    override fun unavailable(): String? {
        if (aware == null) return null
        if (!Permissions.wifiAware(ctx)) return "permission"
        return null
    }

    override fun apply(policy: ScanPolicy) {
        wanted = policy.wifiAware && aware != null && unavailable() == null
        if (wanted && !listening) {
            ContextCompat.registerReceiver(ctx, stateReceiver, IntentFilter(WifiAwareManager.ACTION_WIFI_AWARE_STATE_CHANGED),
                ContextCompat.RECEIVER_NOT_EXPORTED)
            listening = true
        } else if (!wanted && listening) {
            runCatching { ctx.unregisterReceiver(stateReceiver) }; listening = false
        }
        sync()
    }

    override fun stop() {
        wanted = false
        if (listening) { runCatching { ctx.unregisterReceiver(stateReceiver) }; listening = false }
        sync()
    }

    /** Attach and subscribe when wanted and available; tear down otherwise. */
    private fun sync() {
        val m = aware
        if (m == null || !wanted || !m.isAvailable) { close(); return }
        if (session != null || attaching) return
        attaching = true
        runCatching { m.attach(attach, main) }.onFailure { attaching = false }
    }

    private fun close() {
        subscription?.let { runCatching { it.close() } }; subscription = null
        session?.let { runCatching { it.close() } }; session = null
    }

    private val attach = object : AttachCallback() {
        override fun onAttached(s: WifiAwareSession) {
            attaching = false
            if (!wanted) { runCatching { s.close() }; return }
            session = s
            val config = SubscribeConfig.Builder()
                .setServiceName(RemoteIdNan.SERVICE_NAME)
                .setSubscribeType(SubscribeConfig.SUBSCRIBE_TYPE_PASSIVE)
                .build()
            runCatching { s.subscribe(config, discovery, main) }.onFailure { close() }
        }

        override fun onAttachFailed() { attaching = false } // retried on the next reapply or state change

        override fun onAwareSessionTerminated() { attaching = false; close(); main.postDelayed({ sync() }, 10_000) }
    }

    private val discovery = object : DiscoverySessionCallback() {
        override fun onSubscribeStarted(s: SubscribeDiscoverySession) {
            if (session == null) { runCatching { s.close() }; return }
            subscription = s
        }

        override fun onSessionConfigFailed() { close() }

        // The framework ended the subscription: start over in a while (not at once, in case it keeps refusing).
        override fun onSessionTerminated() { subscription = null; close(); main.postDelayed({ sync() }, 10_000) }

        override fun onServiceDiscovered(peer: PeerHandle, serviceSpecificInfo: ByteArray?, matchFilter: List<ByteArray>?) {
            val ssi = serviceSpecificInfo ?: return
            RemoteIdNan.toAdvert(ssi, peer.hashCode(), System.currentTimeMillis())?.let(sink::onAdvert)
        }
    }
}
