package dev.nullsect0r.ghostkit.core.detect

import dev.nullsect0r.ghostkit.core.alert.AlertSettings
import dev.nullsect0r.ghostkit.core.alert.CategoryMode

/**
 * The live list as shown: [top] (priority gear first, Bluetooth and Wi-Fi together), then consumer trackers either
 * collapsed into one expandable group ([trackers], when [grouped]) or inline in [top]. Categories set to Hidden are
 * left out and only counted in [hidden].
 */
data class LiveView(val top: List<LiveDevice>, val trackers: List<LiveDevice>, val grouped: Boolean, val hidden: Int) {
    val shown: Int get() = top.size + trackers.size
}

object LiveList {
    /** [devices] in [DetectionPipeline.snapshot] order. */
    fun arrange(devices: List<LiveDevice>, settings: AlertSettings): LiveView {
        val visible = devices.filter { settings.mode(it.latest.category) != CategoryMode.HIDDEN }
        val hidden = devices.size - visible.size
        if (!settings.groupTrackers) return LiveView(visible, emptyList(), grouped = false, hidden = hidden)
        val (consumer, rest) = visible.partition { it.latest.category.consumer }
        return LiveView(rest, consumer, grouped = true, hidden = hidden)
    }
}
