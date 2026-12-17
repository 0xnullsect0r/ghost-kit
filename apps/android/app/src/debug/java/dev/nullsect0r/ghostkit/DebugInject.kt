package dev.nullsect0r.ghostkit

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dev.nullsect0r.ghostkit.core.Radio
import dev.nullsect0r.ghostkit.core.detect.Advert

/**
 * Debug builds only: inject a recorded-style advert, to exercise alerts, pins and marks on an emulator (which has
 * no Bluetooth to scan). adb shell am broadcast -n dev.nullsect0r.ghostkit/.DebugInject --es kind bodycam|airtag|drone|flock
 */
class DebugInject : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val now = System.currentTimeMillis()
        val rssi = intent.getIntExtra("rssi", -62)
        val a = when (intent.getStringExtra("kind")) {
            "airtag" -> Advert(Radio.BLE, "D1:22:33:44:55:66", false, rssi, now, manufacturerData = mapOf(0x004C to hex("121910" + "AB".repeat(22) + "0100")))
            "drone" -> Advert(Radio.BLE, "4B:00:00:00:00:01", false, rssi, now, serviceData = mapOf("fffa" to hex("0D0712205A1400C0BF1E1B80B9ECB60000C008340800000000000000")))
            "flock" -> Advert(Radio.WIFI, "B4:1E:52:00:00:01", true, rssi, now, ssid = "Flock-1A2B3C")
            else -> Advert(Radio.BLE, "5A:11:22:33:44:55", false, rssi, now, serviceData = mapOf("fe6c" to "..BWCDEVICE..".toByteArray()))
        }
        ctx.graph.scanner.inject(a)
    }

    private fun hex(s: String) = ByteArray(s.length / 2) { s.substring(it * 2, it * 2 + 2).toInt(16).toByte() }
}
