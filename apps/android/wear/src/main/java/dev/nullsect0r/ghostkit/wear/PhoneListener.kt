package dev.nullsect0r.ghostkit.wear

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.os.VibrationEffect
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import com.google.android.gms.wearable.DataEvent
import com.google.android.gms.wearable.DataEventBuffer
import com.google.android.gms.wearable.DataMapItem
import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.WearableListenerService
import dev.nullsect0r.ghostkit.core.wear.WearProtocol

/** Phone → watch: an alert (vibrate the kind's pattern, post a high-priority notification that opens it) or the state for the tile. */
class PhoneListener : WearableListenerService() {
    override fun onMessageReceived(e: MessageEvent) {
        if (e.path != WearProtocol.ALERT) return
        val a = WearProtocol.decode(WearProtocol.Alert.serializer(), e.data) ?: return
        vibrate(WearProtocol.haptic(a.category))
        val open = Intent(this, AlertActivity::class.java).putExtra(AlertActivity.EXTRA, String(e.data)).putExtra(AlertActivity.EXTRA_NODE, e.sourceNodeId)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val pi = PendingIntent.getActivity(this, a.key.hashCode(), open, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CHANNEL, getString(R.string.channel_alerts), NotificationManager.IMPORTANCE_HIGH).apply { enableVibration(false) })
        runCatching {
            nm.notify(a.key.hashCode(), NotificationCompat.Builder(this, CHANNEL).setSmallIcon(R.drawable.ic_stat_ghost)
                .setContentTitle(a.title).setContentText(getString(R.string.sure, a.confidence))
                .setContentIntent(pi).setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_HIGH).setCategory(NotificationCompat.CATEGORY_STATUS).build())
        }
    }

    override fun onDataChanged(events: DataEventBuffer) {
        for (ev in events) {
            if (ev.type != DataEvent.TYPE_CHANGED || ev.dataItem.uri.path != WearProtocol.STATE) continue
            val bytes = DataMapItem.fromDataItem(ev.dataItem).dataMap.getByteArray("state") ?: continue
            WearProtocol.decode(WearProtocol.State.serializer(), bytes)?.let { WearState.save(this, it) }
        }
    }

    private fun vibrate(p: LongArray) {
        runCatching {
            val v = if (android.os.Build.VERSION.SDK_INT >= 31) getSystemService(VibratorManager::class.java).defaultVibrator
            else @Suppress("DEPRECATION") getSystemService(android.os.Vibrator::class.java)
            v.vibrate(VibrationEffect.createWaveform(p, -1))
        }
    }

    companion object { const val CHANNEL = "alerts" }
}
