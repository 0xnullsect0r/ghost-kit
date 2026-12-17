package dev.nullsect0r.ghostkit.service

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationChannelGroup
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.VibrationEffect
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import dev.nullsect0r.ghostkit.MainActivity
import dev.nullsect0r.ghostkit.R
import dev.nullsect0r.ghostkit.core.Category
import dev.nullsect0r.ghostkit.core.alert.Decision
import dev.nullsect0r.ghostkit.core.alert.Trend
import dev.nullsect0r.ghostkit.core.detect.Classification
import dev.nullsect0r.ghostkit.core.detect.FollowerAlert
import dev.nullsect0r.ghostkit.core.detect.PatrolEstimate
import dev.nullsect0r.ghostkit.core.scan.ScanMode
import dev.nullsect0r.ghostkit.scan.Permissions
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
            nm.createNotificationChannel(NotificationChannel(channel(c), ctx.getString(categoryName(c)), NotificationManager.IMPORTANCE_HIGH).apply {
                group = GROUP; enableVibration(false) // we vibrate ourselves, per kind
            })
        }
        nm.createNotificationChannel(NotificationChannel(CH_FOLLOW, ctx.getString(R.string.channel_following), NotificationManager.IMPORTANCE_HIGH).apply { group = GROUP; enableVibration(false) })
        nm.createNotificationChannel(NotificationChannel(CH_PATROL, ctx.getString(R.string.channel_patrol), NotificationManager.IMPORTANCE_HIGH).apply { group = GROUP; enableVibration(false) })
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
        post(key.hashCode(), channel(c.category), title, body, sound = d.sound, markKey = key)
        if (d.haptic) vibrate(pattern(c.category))
    }

    fun following(f: FollowerAlert, c: Classification) {
        post(("f" + f.identity).hashCode(), CH_FOLLOW, ctx.getString(R.string.alert_following_title, c.vendor), f.reason + "\n" + c.reason, sound = true)
        vibrate(pattern(Category.TRACKER))
    }

    fun patrol(p: PatrolEstimate) {
        post(PATROL_ID, CH_PATROL, ctx.getString(R.string.alert_patrol_title, (p.confidence * 100).roundToInt()), p.reason, sound = true)
        vibrate(pattern(Category.POLICE))
    }

    fun cancel(id: Int) = nm.cancel(id)

    @SuppressLint("MissingPermission")
    private fun post(id: Int, channel: String, title: String, body: String, sound: Boolean, markKey: String? = null) {
        if (!Permissions.notifications(ctx)) return
        val open = PendingIntent.getActivity(ctx, id, Intent(ctx, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        nm.notify(id, NotificationCompat.Builder(ctx, channel)
            .setSmallIcon(R.drawable.ic_stat_ghost)
            .setContentTitle(title).setContentText(body.lineSequence().first())
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setSilent(!sound).setAutoCancel(true).setContentIntent(open)
            .apply {
                // Real / False right on the alert (PLAN §7): False mutes this signal at this spot.
                if (markKey != null) {
                    addAction(0, ctx.getString(R.string.mark_real), MarkReceiver.intent(ctx, markKey, id, real = true))
                    addAction(0, ctx.getString(R.string.mark_false), MarkReceiver.intent(ctx, markKey, id, real = false))
                }
            }
            .build())
    }

    private fun vibrate(p: LongArray) {
        val v = if (android.os.Build.VERSION.SDK_INT >= 31) ctx.getSystemService(VibratorManager::class.java)?.defaultVibrator
        else @Suppress("DEPRECATION") ctx.getSystemService(android.os.Vibrator::class.java)
        if (v == null) return
        runCatching { v.vibrate(VibrationEffect.createWaveform(p, -1)) }
    }

    companion object {
        const val CH_SCAN = "scanning"
        const val CH_FOLLOW = "following"
        const val CH_PATROL = "patrol"
        const val GROUP = "alerts"
        const val SCAN_ID = 1
        const val PATROL_ID = 2

        fun channel(c: Category) = "alert_" + c.name.lowercase()

        /** PLAN §5.6: tracker 3 short; police long-short-long; drone 2 rising; radar rapid 5. Timings: off, on, off, on... */
        fun pattern(c: Category): LongArray = when (c) {
            Category.TRACKER -> longArrayOf(0, 120, 120, 120, 120, 120)
            Category.POLICE -> longArrayOf(0, 500, 150, 150, 150, 500)
            Category.DRONE -> longArrayOf(0, 150, 200, 350)
            Category.RADAR -> longArrayOf(0, 70, 60, 70, 60, 70, 60, 70, 60, 70)
            else -> longArrayOf(0, 300)
        }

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
