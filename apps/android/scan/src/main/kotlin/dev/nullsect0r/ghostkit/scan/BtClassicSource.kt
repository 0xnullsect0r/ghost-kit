package dev.nullsect0r.ghostkit.scan

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Handler
import android.os.Looper
import androidx.core.content.ContextCompat
import androidx.core.content.IntentCompat
import dev.nullsect0r.ghostkit.core.Radio
import dev.nullsect0r.ghostkit.core.detect.Advert
import dev.nullsect0r.ghostkit.core.scan.ScanPolicy

/** Bluetooth Classic discovery (Drive mode only: it is slow and costly). ~12 s inquiry every policy interval. */
@SuppressLint("MissingPermission")
class BtClassicSource(private val ctx: Context, private val sink: AdvertSink) : RadioSource {
    override val name = "btc"
    private val adapter = ctx.getSystemService(BluetoothManager::class.java)?.adapter
    private val main = Handler(Looper.getMainLooper())
    private var interval: Long? = null
    private var listening = false

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) {
            if (i.action != BluetoothDevice.ACTION_FOUND) return
            val d = IntentCompat.getParcelableExtra(i, BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java) ?: return
            if (d.type == BluetoothDevice.DEVICE_TYPE_LE) return // the BLE source has it
            val rssi = i.getShortExtra(BluetoothDevice.EXTRA_RSSI, Short.MIN_VALUE).toInt()
            val name = runCatching { i.getStringExtra(BluetoothDevice.EXTRA_NAME) ?: d.name }.getOrNull()
            sink.onAdvert(Advert(Radio.BTC, d.address.uppercase(), true, if (rssi == Short.MIN_VALUE.toInt()) -100 else rssi, System.currentTimeMillis(), name = name))
        }
    }

    private val tick = object : Runnable {
        override fun run() {
            val iv = interval ?: return
            runCatching { if (adapter?.isDiscovering == false) adapter.startDiscovery() }
            main.postDelayed(this, iv)
        }
    }

    override fun unavailable(): String? = when {
        adapter == null -> "unsupported"
        !Permissions.bleScan(ctx) -> "permission"
        !adapter.isEnabled -> "bluetooth_off"
        else -> null
    }

    override fun apply(policy: ScanPolicy) {
        if (policy.btClassicIntervalMs == null || unavailable() != null) { stop(); return }
        if (!listening) {
            ContextCompat.registerReceiver(ctx, receiver, IntentFilter(BluetoothDevice.ACTION_FOUND), ContextCompat.RECEIVER_EXPORTED)
            listening = true
        }
        if (interval != policy.btClassicIntervalMs) {
            main.removeCallbacks(tick); interval = policy.btClassicIntervalMs; main.post(tick)
        }
    }

    override fun stop() {
        main.removeCallbacks(tick); interval = null
        runCatching { adapter?.cancelDiscovery() }
        if (listening) { runCatching { ctx.unregisterReceiver(receiver) }; listening = false }
    }
}
