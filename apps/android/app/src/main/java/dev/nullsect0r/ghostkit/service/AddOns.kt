package dev.nullsect0r.ghostkit.service

import android.content.Context
import dev.nullsect0r.ghostkit.addon.esp32.Esp32Source
import dev.nullsect0r.ghostkit.addon.radar.ValentineOneSource
import dev.nullsect0r.ghostkit.core.addon.Band
import dev.nullsect0r.ghostkit.core.addon.RadarAlert
import dev.nullsect0r.ghostkit.core.addon.RadarClassification
import dev.nullsect0r.ghostkit.graph

/**
 * The optional add-ons (PLAN §5.1, M10), connected while scanning runs and the user has picked one: a radar detector
 * (alerts become RADAR detections) and the ghostsensor ESP32 (its Wi-Fi frames join the scan). Without them,
 * nothing changes.
 */
class AddOns(private val ctx: Context) {
    private val g get() = ctx.graph
    private val radar = ValentineOneSource(ctx) { table -> onRadar(table) }
    private val esp32 = Esp32Source(ctx) { a -> g.scanner.inject(a) }
    private val lastSeen = HashMap<String, Int>()

    val radarConnected get() = radar.connected
    val esp32Connected get() = esp32.connected

    fun apply(running: Boolean) {
        val s = g.settings.now
        radar.connect(s.radarAddress.takeIf { running })
        esp32.connect(s.esp32Address.takeIf { running })
    }

    fun close() { radar.close(); esp32.close() }

    /** A new alert, or one that got stronger by 2+ bars, goes to the pipeline (which applies the cooldown). */
    private fun onRadar(table: List<RadarAlert>) {
        val now = System.currentTimeMillis()
        val keys = HashSet<String>()
        for (a in table) {
            val key = a.band.name + (if (a.band == Band.LASER) "" else (a.frequencyMhz / 5).toString())
            keys += key
            val prev = lastSeen[key]
            if (prev == null || a.bars >= prev + 2) g.scanner.injectClassified(RadarClassification.of(a, "Valentine One", now))
            lastSeen[key] = maxOf(prev ?: 0, a.bars)
        }
        lastSeen.keys.retainAll(keys)
    }
}
