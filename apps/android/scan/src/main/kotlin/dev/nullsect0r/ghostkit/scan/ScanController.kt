package dev.nullsect0r.ghostkit.scan

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Handler
import android.os.HandlerThread
import android.os.PowerManager
import android.os.SystemClock
import androidx.core.content.ContextCompat
import dev.nullsect0r.ghostkit.core.detect.AccessPoint
import dev.nullsect0r.ghostkit.core.detect.Advert
import dev.nullsect0r.ghostkit.core.detect.DetectionPipeline
import dev.nullsect0r.ghostkit.core.detect.LiveDevice
import dev.nullsect0r.ghostkit.core.detect.PipelineEvent
import dev.nullsect0r.ghostkit.core.scan.ScanMode
import dev.nullsect0r.ghostkit.core.scan.ScanPolicy
import dev.nullsect0r.ghostkit.core.scan.WifiHealth
import dev.nullsect0r.ghostkit.core.sig.SignatureDb
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

/** What the live screen and the notification show; published at most once a second. */
data class LiveState(
    val running: Boolean = false,
    val mode: ScanMode = ScanMode.WALK,
    val devices: List<LiveDevice> = emptyList(),
    val unmatched: Long = 0,
    /** Radio name -> why it isn't running ("permission", "bluetooth_off", "location_off", "unsupported"). */
    val problems: Map<String, String> = emptyMap(),
    val hasLocation: Boolean = false,
    /** Unrecognised Wi-Fi access points nearby (memory only), strongest first. */
    val accessPoints: List<AccessPoint> = emptyList(),
    val wifiHealth: WifiHealth.Snapshot? = null,
)

/**
 * Runs the radios for a mode and feeds one [DetectionPipeline] on a single background thread (PLAN §5.1, §5.4).
 * Screen on/off re-applies the policy (unfiltered BLE only with the screen on). The UI gets a snapshot once a
 * second, never per packet; events (alerts, patrol, follower) go out as they happen.
 */
class ScanController(
    private val ctx: Context,
    db: SignatureDb,
    private val pipeline: DetectionPipeline,
) {
    private val thread = HandlerThread("ghostkit-scan").apply { start() }
    private val worker = Handler(thread.looper)
    private val sink = AdvertSink { a -> worker.post { handle(a) } }
    private val ble = BleSource(ctx, db, sink)
    private val wifi = WifiSource(ctx, sink)
    private val sources: List<RadioSource> = listOf(ble, wifi, WifiAwareSource(ctx, sink), BtClassicSource(ctx, sink))
    val location = LocationTracker(ctx)

    private val _state = MutableStateFlow(LiveState())
    val state: StateFlow<LiveState> = _state.asStateFlow()
    private val _events = MutableSharedFlow<PipelineEvent>(extraBufferCapacity = 64)
    val events: SharedFlow<PipelineEvent> = _events.asSharedFlow()

    private var mode = ScanMode.WALK
    private var alwaysOn = false
    private var running = false
    private val power = ctx.getSystemService(PowerManager::class.java)

    private val screen = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) { reapply() }
    }

    private val publish = object : Runnable {
        override fun run() {
            if (!running) return
            ble.retryPending()
            _state.value = _state.value.copy(
                devices = pipeline.snapshot(System.currentTimeMillis()),
                unmatched = pipeline.unmatched,
                accessPoints = pipeline.accessPoints(System.currentTimeMillis()),
                wifiHealth = wifi.health.snapshot(SystemClock.elapsedRealtime()),
                problems = problems(),
                hasLocation = location.here != null,
            )
            worker.postDelayed(this, 1_000)
        }
    }

    fun start(mode: ScanMode, alwaysOnFull: Boolean) {
        this.mode = mode; alwaysOn = alwaysOnFull
        if (!running) {
            running = true
            ContextCompat.registerReceiver(ctx, screen, IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_ON); addAction(Intent.ACTION_SCREEN_OFF)
            }, ContextCompat.RECEIVER_NOT_EXPORTED)
            worker.post(publish)
        }
        reapply()
    }

    fun setMode(mode: ScanMode, alwaysOnFull: Boolean) {
        this.mode = mode; alwaysOn = alwaysOnFull
        if (running) reapply()
    }

    /** Re-check radios (after a permission grant or Bluetooth/location being switched on). */
    fun reapply() {
        if (!running) return
        val policy = ScanPolicy.of(mode, power?.isInteractive ?: true, alwaysOn)
        sources.forEach { it.apply(policy) }
        location.apply(if (alwaysOn) ScanMode.DRIVE else mode)
        _state.value = _state.value.copy(running = true, mode = mode, problems = problems())
    }

    fun stop() {
        if (!running) return
        running = false
        sources.forEach { it.stop() }
        location.stop()
        runCatching { ctx.unregisterReceiver(screen) }
        worker.removeCallbacks(publish)
        _state.value = _state.value.copy(running = false)
    }

    /** For tests and the ESP32/radar add-ons: inject an advert as if a radio heard it. */
    fun inject(a: Advert) = sink.onAdvert(a)

    fun clearLive() = worker.post { pipeline.clear() }

    /** The unrecognised devices heard in the last few minutes (memory only), handed to [done] on the scan thread. */
    fun unmatchedHeard(done: (List<dev.nullsect0r.ghostkit.core.capture.FieldCapture.Heard>) -> Unit) =
        worker.post { done(pipeline.unmatchedHeard(System.currentTimeMillis())) }

    /** An add-on's own classification (a radar alert), through the same rules. */
    fun injectClassified(c: dev.nullsect0r.ghostkit.core.detect.Classification) = worker.post {
        for (e in pipeline.onClassified(c, location.here)) _events.tryEmit(e)
    }

    private fun handle(a: Advert) {
        for (e in pipeline.onAdvert(a, location.here)) _events.tryEmit(e)
    }

    private fun problems(): Map<String, String> = sources.mapNotNull { s -> s.unavailable()?.let { s.name to it } }.toMap()
}
