package dev.nullsect0r.ghostkit

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dev.nullsect0r.ghostkit.core.Radio
import dev.nullsect0r.ghostkit.core.detect.Advert

/**
 * Debug builds only: inject a recorded-style advert, to exercise alerts, pins and marks on an emulator (which has
 * no Bluetooth to scan). adb shell am broadcast -n dev.nullsect0r.ghostkit/.DebugInject --es kind bodycam|airtag|drone|flock|unknown|personal
 * `--es pack <region id>` instead starts that region's map-pack download, as the Map tab would (scripts/net-audit.sh).
 */
class DebugInject : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        intent.getStringExtra("pack")?.let { dev.nullsect0r.ghostkit.packs.PackWorker.start(ctx, it); return }
        val now = System.currentTimeMillis()
        val rssi = intent.getIntExtra("rssi", -62)
        val a = when (intent.getStringExtra("kind")) {
            "airtag" -> Advert(Radio.BLE, "D1:22:33:44:55:66", false, rssi, now, manufacturerData = mapOf(0x004C to hex("121910" + "AB".repeat(22) + "0100")))
            "drone" -> Advert(Radio.BLE, "4B:00:00:00:00:01", false, rssi, now, serviceData = mapOf("fffa" to hex("0D0712205A1400C0BF1E1B80B9ECB60000C008340800000000000000")))
            // Matches nothing: shows up in a field capture (vendor prefix, name, UUID, payload cut to 4 bytes).
            "unknown" -> Advert(Radio.BLE, "00:1B:2C:3D:4E:5F", true, rssi, now, name = "SN-CAM-7781", serviceUuids = listOf("0000fff0-0000-1000-8000-00805f9b34fb"),
                manufacturerData = mapOf(0x0999 to hex("0102030405060708")))
            // Someone's phone on a random address: nothing a signature could use, left out of a capture.
            "personal" -> Advert(Radio.BLE, "7A:00:00:00:00:09", false, rssi, now, name = "Ari's iPhone")
            "flock" -> Advert(Radio.WIFI, "B4:1E:52:00:00:01", true, rssi, now, ssid = "Flock-1A2B3C")
            else -> Advert(Radio.BLE, "5A:11:22:33:44:55", false, rssi, now, serviceData = mapOf("fe6c" to "..BWCDEVICE..".toByteArray()))
        }
        ctx.graph.scanner.inject(a)
    }

    private fun hex(s: String) = ByteArray(s.length / 2) { s.substring(it * 2, it * 2 + 2).toInt(16).toByte() }
}
