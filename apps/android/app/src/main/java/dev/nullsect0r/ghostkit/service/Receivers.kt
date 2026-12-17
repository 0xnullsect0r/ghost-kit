package dev.nullsect0r.ghostkit.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.IntentCompat
import dev.nullsect0r.ghostkit.MainActivity
import dev.nullsect0r.ghostkit.R
import dev.nullsect0r.ghostkit.graph
import dev.nullsect0r.ghostkit.scan.Permissions

/** The chosen car's Bluetooth connects: Drive. Disconnects: back after 5 minutes. */
class CarBluetoothReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val g = ctx.graph
        val want = g.settings.now.carAddress ?: return
        val dev = IntentCompat.getParcelableExtra(intent, BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java) ?: return
        if (!dev.address.equals(want, ignoreCase = true)) return
        when (intent.action) {
            BluetoothDevice.ACTION_ACL_CONNECTED -> {
                g.drive.on(DriveTrigger.CAR)
                // If the service isn't running (killed, or never resumed after a reboot), Android may refuse to start
                // it from here: then offer a one-tap resume instead of failing silently.
                if (!g.scanner.state.value.running && !ScanService.start(ctx)) Resume.offer(ctx)
            }
            BluetoothDevice.ACTION_ACL_DISCONNECTED -> g.drive.off(DriveTrigger.CAR)
        }
    }
}

/**
 * After a reboot: start scanning again. Android 15+ may refuse a location/connected-device service from
 * BOOT_COMPLETED; then a quiet notification offers to resume with one tap (PLAN §5.4, §8).
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED && intent.action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        val s = ctx.graph.settings.now
        if (!s.onboarded || s.paused) return
        val ok = Build.VERSION.SDK_INT < 35 && Permissions.backgroundLocation(ctx) && ScanService.start(ctx)
        if (!ok) Resume.offer(ctx)
    }
}

object Resume {
    private const val CHANNEL = "resume"
    private const val ID = 3

    fun offer(ctx: Context) {
        if (!Permissions.notifications(ctx)) return
        val nm = ctx.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CHANNEL, ctx.getString(R.string.channel_resume), NotificationManager.IMPORTANCE_DEFAULT))
        val open = PendingIntent.getActivity(ctx, ID, Intent(ctx, MainActivity::class.java).setAction(MainActivity.ACTION_RESUME_SCAN), PendingIntent.FLAG_IMMUTABLE)
        @Suppress("MissingPermission")
        nm.notify(ID, NotificationCompat.Builder(ctx, CHANNEL).setSmallIcon(R.drawable.ic_stat_ghost)
            .setContentTitle(ctx.getString(R.string.resume_title)).setContentText(ctx.getString(R.string.resume_text))
            .setContentIntent(open).setAutoCancel(true).build())
    }

    fun dismiss(ctx: Context) = ctx.getSystemService(NotificationManager::class.java).cancel(ID)
}
