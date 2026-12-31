package dev.nullsect0r.ghostkit.service

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationChannelGroup
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import dev.nullsect0r.ghostkit.MainActivity
import dev.nullsect0r.ghostkit.R
import dev.nullsect0r.ghostkit.core.Category
import dev.nullsect0r.ghostkit.core.alert.AlertGate
import dev.nullsect0r.ghostkit.core.alert.Decision
import dev.nullsect0r.ghostkit.core.alert.Trend
import dev.nullsect0r.ghostkit.core.detect.Classification
import dev.nullsect0r.ghostkit.core.detect.FollowerAlert
import dev.nullsect0r.ghostkit.core.detect.PatrolEstimate
import dev.nullsect0r.ghostkit.core.scan.ScanMode
import dev.nullsect0r.ghostkit.scan.Permissions
import dev.nullsect0r.ghostkit.wear.WearBridge
import kotlin.math.roundToInt

/**
 * Notifications: the persistent scanning one (mode, counts, pause and mode actions) and one channel per alert
 * category, so the user can tune each in Android's settings too. Every alert says why it fired and how sure it is.
 * Haptics use a distinct pattern per kind (PLAN §5.6), the same patterns the watch uses.
 */
class Notifier(private val ctx: Context) {
    private val nm = ctx.getSystemService(NotificationManager::class.java)

    init {
        nm.createNotificationChannelGroup(NotificationChannelGroup(GROUP, ctx.getString(R.string.channel_group_alerts)))
        nm.createNotificationChannel(NotificationChannel(CH_SCAN, ctx.getString(R.string.channel_scanning), NotificationManager.IMPORTANCE_LOW).apply { setShowBadge(false) })
        for (c in Category.entries) {
            // Each kind has its own vibration pattern on the channel, so a bridged notification buzzes the same on a watch.
            nm.createNotificationChannel(NotificationChannel(channel(c), ctx.getString(categoryName(c)), NotificationManager.IMPORTANCE_HIGH).apply {
                group = GROUP; enableVibration(true); vibrationPattern = pattern(c)
            })
        }
        nm.createNotificationChannel(NotificationChannel(CH_FOLLOW, ctx.getString(R.string.channel_following), NotificationManager.IMPORTANCE_HIGH).apply { group = GROUP; enableVibration(true); vibrationPattern = pattern(Category.TRACKER) })
        nm.createNotificationChannel(NotificationChannel(CH_SUMMARY, ctx.getString(R.string.channel_summary), NotificationManager.IMPORTANCE_HIGH).apply { group = GROUP })
        nm.createNotificationChannel(NotificationChannel(CH_PATROL, ctx.getString(R.string.channel_patrol), NotificationManager.IMPORTANCE_HIGH).apply { group = GROUP; enableVibration(true); vibrationPattern = pattern(Category.POLICE) })
    }

    fun scanning(mode: ScanMode, paused: Boolean, devices: Int, alerts: Int): Notification {
        val open = PendingIntent.getActivity(ctx, 0, Intent(ctx, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val text = if (paused) ctx.getString(R.string.notif_paused) else ctx.resources.getQuantityString(R.plurals.notif_counts, devices, devices, alerts)
        return NotificationCompat.Builder(ctx, CH_SCAN)
            .setSmallIcon(R.drawable.ic_stat_ghost)
            .setContentTitle(ctx.getString(R.string.notif_scanning_title, ctx.getString(modeName(mode))))
            .setContentText(text)
            .setOngoing(true).setOnlyAlertOnce(true).setSilent(true)
            .setContentIntent(open)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .addAction(0, ctx.getString(if (paused) R.string.action_resume else R.string.action_pause), ScanService.actionIntent(ctx, if (paused) ScanService.ACTION_RESUME else ScanService.ACTION_PAUSE))
            .addAction(0, ctx.getString(if (mode == ScanMode.DRIVE) R.string.action_walk else R.string.action_drive),
                ScanService.actionIntent(ctx, if (mode == ScanMode.DRIVE) ScanService.ACTION_WALK else ScanService.ACTION_DRIVE))
            .build()
    }

    @SuppressLint("MissingPermission")
    fun alert(key: String, c: Classification, d: Decision.Alert) {
        if (!Permissions.notifications(ctx)) return
        val pct = (c.confidence * 100).roundToInt()
        val title = ctx.getString(R.string.alert_title, c.vendor, c.device)
        val trend = when (d.trend) { Trend.CLOSER -> ctx.getString(R.string.trend_closer); Trend.FARTHER -> ctx.getString(R.string.trend_farther); else -> "" }
        val body = ctx.getString(R.string.alert_body, pct, trend).trim() + "\n" + d.reason
        // Sound and vibration both off: silent. (Android ties a channel's vibration to its alerts; "Alerts" in
        // Settings and Android's own channel settings both control it.)
        val watch = WearBridge.alert(ctx, key, c, title, body, pct)
        post(key.hashCode(), channel(c.category), title, body, sound = d.sound || d.haptic, markKey = key, localOnly = watch)
    }

    fun following(f: FollowerAlert, c: Classification) {
        post(("f" + f.identity).hashCode(), CH_FOLLOW, ctx.getString(R.string.alert_following_title, c.vendor), f.reason + "\n" + c.reason, sound = true)
    }

    fun patrol(p: PatrolEstimate) {
        post(PATROL_ID, CH_PATROL, ctx.getString(R.string.alert_patrol_title, (p.confidence * 100).roundToInt()), p.reason, sound = true)
    }

    /** "12 new devices nearby": the alerts [AlertGate] folded. Updated in place; it sounds once, not on every update. */
    fun summary(sm: AlertGate.Summary) {
        val title = ctx.resources.getQuantityString(R.plurals.notif_summary_title, sm.count, sm.count)
        val body = sm.byCategory.entries.sortedBy { it.key.priority }.joinToString(" · ") { (c, n) -> "${ctx.getString(categoryName(c))} $n" }
        post(SUMMARY_ID, CH_SUMMARY, title, body, sound = true, onlyAlertOnce = true)
    }

    fun cancel(id: Int) = nm.cancel(id)

    @SuppressLint("MissingPermission")
    private fun post(id: Int, channel: String, title: String, body: String, sound: Boolean, markKey: String? = null, localOnly: Boolean = false, onlyAlertOnce: Boolean = false) {
        if (!Permissions.notifications(ctx)) return
        val open = PendingIntent.getActivity(ctx, id, Intent(ctx, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        nm.notify(id, NotificationCompat.Builder(ctx, channel)
            .setSmallIcon(R.drawable.ic_stat_ghost)
            .setContentTitle(title).setContentText(body.lineSequence().first())
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setSilent(!sound).setOnlyAlertOnce(onlyAlertOnce).setAutoCancel(true).setContentIntent(open)
            // The watch app shows it itself (play build with Ghost Kit on the watch); otherwise Android bridges it.
            .setLocalOnly(localOnly)
            .apply {
                // Real / False right on the alert (PLAN §7): False mutes this signal at this spot.
                if (markKey != null) {
                    addAction(0, ctx.getString(R.string.mark_real), MarkReceiver.intent(ctx, markKey, id, real = true))
                    addAction(0, ctx.getString(R.string.mark_false), MarkReceiver.intent(ctx, markKey, id, real = false))
                }
            }
            .build())
    }

    companion object {
        const val CH_SCAN = "scanning"
        const val CH_FOLLOW = "following2"
        const val CH_PATROL = "patrol2"
        const val CH_SUMMARY = "summary"
        const val GROUP = "alerts"
        const val SCAN_ID = 1
        const val PATROL_ID = 2
        const val SUMMARY_ID = 4

        fun channel(c: Category) = "alert2_" + c.name.lowercase()

        /** PLAN §5.6: tracker 3 short; police long-short-long; drone 2 rising; radar rapid 5. Timings: off, on, off, on... */
        fun pattern(c: Category): LongArray = dev.nullsect0r.ghostkit.core.wear.WearProtocol.haptic(c.name.lowercase())

        fun categoryName(c: Category) = when (c) {
            Category.TRACKER -> R.string.cat_tracker
            Category.POLICE -> R.string.cat_police
            Category.DRONE -> R.string.cat_drone
            Category.CAMERA -> R.string.cat_camera
            Category.ALPR -> R.string.cat_alpr
            Category.AUDIO_SENSOR -> R.string.cat_audio_sensor
            Category.RADAR -> R.string.cat_radar
            Category.OTHER -> R.string.cat_other
        }

        fun modeName(m: ScanMode) = when (m) {
            ScanMode.DRIVE -> R.string.mode_drive
            ScanMode.WALK -> R.string.mode_walk
            ScanMode.LOW_POWER -> R.string.mode_low_power
        }
    }
}
