package dev.nullsect0r.ghostkit.service

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import android.util.Log
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import dev.nullsect0r.ghostkit.core.alert.AlertGate
import dev.nullsect0r.ghostkit.core.alert.Decision
import dev.nullsect0r.ghostkit.core.detect.PipelineEvent
import dev.nullsect0r.ghostkit.core.scan.ScanMode
import dev.nullsect0r.ghostkit.graph
import dev.nullsect0r.ghostkit.scan.Permissions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import dev.nullsect0r.ghostkit.Marked
import dev.nullsect0r.ghostkit.share.BlindspotLink

/**
 * The background scanner (PLAN §5.4): a foreground service of type connectedDevice|location with a persistent
 * notification (mode, counts, pause and mode actions). It runs in Walk by default; Drive comes from the user,
 * the car's Bluetooth or (M6) Blindspot starting navigation. Location is used only to place pins.
 */
class ScanService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var jobs: List<Job> = emptyList()
    private var alertsToday = 0
    private var alertsDay = java.time.LocalDate.now().toEpochDay()

    override fun onBind(intent: Intent?): IBinder? = null

    // The manifest declares connectedDevice|location (the merged play manifest keeps it); lint misreads the play variant.
    @SuppressLint("ForegroundServiceType")
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val g = graph
        when (intent?.action) {
            ACTION_PAUSE -> g.settings.update { it.copy(paused = true) }
            ACTION_RESUME -> g.settings.update { it.copy(paused = false) }
            ACTION_DRIVE -> g.settings.update { it.copy(mode = ScanMode.DRIVE) }
            ACTION_WALK -> { g.drive.clear(); g.settings.update { it.copy(mode = ScanMode.WALK) } }
            ACTION_STOP -> { stopSelf(); return START_NOT_STICKY }
        }
        val types = fgsTypes(this)
        if (types == 0) { stopSelf(); return START_NOT_STICKY }
        val s = g.settings.now
        try {
            ServiceCompat.startForeground(this, Notifier.SCAN_ID, g.notifier.scanning(g.drive.effective(s.mode), s.paused, 0, 0), types)
        } catch (e: Exception) { // background start refused (Android 12+), or a permission revoked meanwhile
            Log.w(TAG, "startForeground refused: $e")
            stopSelf(); return START_NOT_STICKY
        }
        Resume.dismiss(this)
        if (jobs.isEmpty()) observe()
        return START_STICKY
    }

    private fun observe() {
        val g = graph
        val mode = combine(g.settings.flow, g.drive.active) { s, _ -> Triple(g.drive.effective(s.mode), s.paused, s.alwaysOnFull) }.distinctUntilChanged()
        jobs = listOf(
            scope.launch {
                mode.collect { (m, paused, always) ->
                    if (paused) g.scanner.stop() else g.scanner.start(m, always)
                    g.addOns.apply(!paused)
                    refreshNotification()
                }
            },
            scope.launch {
                g.settings.flow.map { it.radarAddress to it.esp32Address }.distinctUntilChanged().collect { g.addOns.apply(!g.settings.now.paused) }
            },
            scope.launch {
                g.scanner.state.map { it.devices.count { d -> d.latest.alertable } }.distinctUntilChanged().collect { refreshNotification() }
            },
            scope.launch {
                while (true) { delay(1_000); postSummary(SystemClock.elapsedRealtime()) }
            },
            scope.launch {
                g.scanner.events.collect { e ->
                    when (e) {
                        is PipelineEvent.Detected -> {
                            // Stored first (encrypted), so the alert's Real/False knows its pin.
                            val mode = g.drive.effective(g.settings.now.mode).name.lowercase()
                            val pin = withContext(Dispatchers.IO) {
                                runCatching { g.memory.record(e.key, e.classification, e.decision, e.at, g.scanner.location.accuracyM, mode, g.settings.now.alerts.minConfidence) }.getOrNull()
                            }
                            g.remember(e.key, Marked(e.classification, e.at, pin, e.classification.advert.timeMs))
                            (e.decision as? Decision.Alert)?.let {
                                val day = java.time.LocalDate.now().toEpochDay()
                                if (day != alertsDay) { alertsDay = day; alertsToday = 0 }
                                alertsToday++
                                // One notification per category per minute and a couple a second at most; the rest
                                // go into one summary (a first scan on a busy street can decide hundreds at once).
                                val now = SystemClock.elapsedRealtime()
                                if (gate.offer(e.classification.category, now, it.forced) == AlertGate.Out.Post) {
                                    lastAlertTitle = "${e.classification.vendor} · ${e.classification.device}"; lastAlertAt = e.classification.advert.timeMs
                                    g.notifier.alert(e.key, e.classification, it)
                                    refreshNotification()
                                }
                                postSummary(now)
                                BlindspotLink.sendAlert(this@ScanService, e.classification, it, e.at?.lat, e.at?.lon)
                            }
                        }
                        is PipelineEvent.Patrol -> g.notifier.patrol(e.estimate)
                        is PipelineEvent.Following -> g.notifier.following(e.alert, e.classification)
                    }
                }
            },
        )
    }

    private val gate = AlertGate()

    private fun postSummary(now: Long) {
        gate.summaryDue(now)?.let { graph.notifier.summary(it); refreshNotification() }
    }

    private var lastAlertTitle: String? = null
    private var lastAlertAt: Long? = null

    private fun refreshNotification() {
        val g = graph
        val s = g.settings.now
        val st = g.scanner.state.value
        dev.nullsect0r.ghostkit.wear.WearBridge.state(this, g.drive.effective(s.mode).name.lowercase(), s.paused, lastAlertTitle, lastAlertAt, alertsToday)
        runCatching {
            getSystemService(android.app.NotificationManager::class.java)
                .notify(Notifier.SCAN_ID, g.notifier.scanning(g.drive.effective(s.mode), s.paused, st.devices.size, alertsToday))
        }
    }

    override fun onDestroy() {
        graph.scanner.stop()
        graph.addOns.close()
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val TAG = "GhostKitService"
        const val ACTION_PAUSE = "dev.nullsect0r.ghostkit.PAUSE"
        const val ACTION_RESUME = "dev.nullsect0r.ghostkit.RESUME"
        const val ACTION_DRIVE = "dev.nullsect0r.ghostkit.DRIVE"
        const val ACTION_WALK = "dev.nullsect0r.ghostkit.WALK"
        const val ACTION_STOP = "dev.nullsect0r.ghostkit.STOP"

        /** location when we may use it, connectedDevice when Bluetooth scanning is allowed; 0 = can't run. */
        fun fgsTypes(ctx: Context): Int {
            var t = 0
            if (Permissions.location(ctx)) t = t or ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
            if (Permissions.bleScan(ctx)) t = t or ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE
            return t
        }

        /** Start (or poke) the service. Safe from the foreground; from the background Android may refuse. */
        fun start(ctx: Context, action: String? = null): Boolean = runCatching {
            if (fgsTypes(ctx) == 0) return false
            ContextCompat.startForegroundService(ctx, Intent(ctx, ScanService::class.java).setAction(action))
        }.isSuccess

        fun stop(ctx: Context) { ctx.stopService(Intent(ctx, ScanService::class.java)) }

        fun actionIntent(ctx: Context, action: String): PendingIntent =
            PendingIntent.getForegroundService(ctx, action.hashCode(), Intent(ctx, ScanService::class.java).setAction(action), PendingIntent.FLAG_IMMUTABLE)
    }
}
