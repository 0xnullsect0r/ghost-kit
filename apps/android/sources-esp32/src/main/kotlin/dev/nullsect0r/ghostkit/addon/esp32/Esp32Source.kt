package dev.nullsect0r.ghostkit.addon.esp32

import android.content.Context
import dev.nullsect0r.ghostkit.core.addon.GhostsensorLines
import dev.nullsect0r.ghostkit.scan.AdvertSink
import dev.nullsect0r.ghostkit.scan.GattLink
import java.util.UUID

/**
 * The optional ghostsensor ESP32 (firmware/ghostsensor, docs/spec/esp32-link.md): it sees Wi-Fi probe requests a
 * phone can't (the Flock signal since late 2025) and streams them over BLE. The phone works fully without it.
 */
class Esp32Source(ctx: Context, private val sink: AdvertSink) {
    private val lines = GhostsensorLines()
    private val link = GattLink(ctx, SERVICE, LINES) { bytes ->
        lines.feed(bytes, System.currentTimeMillis()).forEach(sink::onAdvert)
    }
    val connected get() = link.connected

    fun connect(address: String?) { if (address == null) link.close() else link.connect(address) }
    fun close() = link.close()

    companion object {
        val SERVICE: UUID = UUID.fromString("8a16b63c-a42c-4d60-9122-dcee056d2233")
        val LINES: UUID = UUID.fromString("4e97afdf-95ec-49c2-9755-c8867bf210f2")
    }
}
