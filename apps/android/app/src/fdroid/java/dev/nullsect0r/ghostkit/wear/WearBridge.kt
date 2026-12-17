package dev.nullsect0r.ghostkit.wear

import android.content.Context
import dev.nullsect0r.ghostkit.core.detect.Classification

/**
 * GitHub and F-Droid builds: no Google Play services, so no Wearable Data Layer. Alerts reach a watch as bridged notifications
 * (with their Real / False actions and their per-kind vibration patterns); there is no tile data.
 */
object WearBridge {
    /** Returns true if the watch app will show this alert itself (never here). */
    fun alert(ctx: Context, key: String, c: Classification, title: String, body: String, confidence: Int): Boolean = false
    fun state(ctx: Context, mode: String, paused: Boolean, lastTitle: String?, lastTimeMs: Long?, today: Int) {}
}
