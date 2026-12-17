package dev.nullsect0r.ghostkit.ui.theme

import androidx.compose.ui.graphics.toArgb

/** Map-only shades between the brand neutrals (roads, water, parks); Blindspot's dark map. */
object MapPalette {
    data class P(
        val ground: String, val water: String, val park: String, val urban: String, val building: String,
        val minor: String, val medium: String, val major: String, val highway: String, val casing: String,
        val label: String, val labelMajor: String, val halo: String, val boundary: String, val rail: String,
    )

    fun hex(c: androidx.compose.ui.graphics.Color): String = "#%06X".format(c.toArgb() and 0xFFFFFF)

    val dark: P get() {
        val t = Tokens
        return P(hex(t.ink), "#0E1A1C", "#0F150E", hex(t.ink2), hex(t.ink3), "#2A2E26", "#3A3E34", "#545848", "#6E6A58", hex(t.ink), hex(t.label), hex(t.paper), hex(t.ink), hex(t.lineStrong), "#33362E")
    }
}
