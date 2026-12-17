package dev.nullsect0r.ghostkit.core.wear

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Phone ↔ watch over the Wearable Data Layer (PLAN §5.6; play flavour and the watch app only). Messages are small
 * JSON payloads on these paths. Both apps share the application id and signing key, which the Data Layer requires.
 */
object WearProtocol {
    /** Phone → watch: one alert to show and vibrate. */
    const val ALERT = "/ghostkit/alert"
    /** Phone → watch (data item): mode, last detection, today's count; drives the tile and complication. */
    const val STATE = "/ghostkit/state"
    /** Watch → phone: Real / False on an alert. */
    const val MARK = "/ghostkit/mark"
    /** Watch → phone: switch mode (Walk / Drive / Low power). */
    const val MODE = "/ghostkit/mode"
    /** The capability the watch app advertises (res/values/wear.xml). */
    const val CAPABILITY = "ghostkit_wear"

    val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    @Serializable
    data class Alert(val key: String, val category: String, val title: String, val detail: String, val confidence: Int, val timeMs: Long)

    @Serializable
    data class State(val mode: String, val paused: Boolean, val lastTitle: String?, val lastTimeMs: Long?, val today: Int, val updatedMs: Long)

    @Serializable
    data class Mark(val key: String, val real: Boolean)

    @Serializable
    data class Mode(val mode: String)

    fun <T> encode(s: kotlinx.serialization.KSerializer<T>, v: T): ByteArray = json.encodeToString(s, v).toByteArray()
    fun <T> decode(s: kotlinx.serialization.KSerializer<T>, b: ByteArray): T? = runCatching { json.decodeFromString(s, String(b)) }.getOrNull()

    /** PLAN §5.6 haptics, as Android waveform timings (off, on, off, on...): tracker 3 short, police long-short-long, drone 2 rising, radar rapid 5. */
    fun haptic(category: String): LongArray = when (category) {
        "tracker" -> longArrayOf(0, 120, 120, 120, 120, 120)
        "police" -> longArrayOf(0, 500, 150, 150, 150, 500)
        "drone" -> longArrayOf(0, 150, 200, 350)
        "radar" -> longArrayOf(0, 70, 60, 70, 60, 70, 60, 70, 60, 70)
        else -> longArrayOf(0, 300)
    }
}
