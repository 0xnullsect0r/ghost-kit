package dev.nullsect0r.ghostkit.share

import android.content.BroadcastReceiver
import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.Bundle
import dev.nullsect0r.ghostkit.Blindspot
import dev.nullsect0r.ghostkit.core.alert.Decision
import dev.nullsect0r.ghostkit.core.detect.Classification
import dev.nullsect0r.ghostkit.data.PinFeed
import dev.nullsect0r.ghostkit.graph
import dev.nullsect0r.ghostkit.service.DriveTrigger

/**
 * The on-device channel to Blindspot (PLAN §4, docs/spec/app-link.md). Everything here is guarded by the
 * signature-level permission `dev.nullsect0r.ghostkit.permission.LINK`: only apps signed with the same key
 * (Blindspot) can read pins, receive alerts or switch Ghost Kit to Drive. No network.
 */
object BlindspotLink {
    const val AUTHORITY = "dev.nullsect0r.ghostkit.pins"
    const val PERMISSION = "dev.nullsect0r.ghostkit.permission.LINK"
    val PINS_URI: Uri = Uri.parse("content://$AUTHORITY/pins")

    const val ACTION_ALERT = "dev.nullsect0r.ghostkit.ALERT"
    const val ACTION_NAV_STARTED = "dev.nullsect0r.blindspot.NAV_STARTED"
    const val ACTION_NAV_STOPPED = "dev.nullsect0r.blindspot.NAV_STOPPED"

    /** Tell Blindspot (only Blindspot, only with the permission) about a live alert. */
    fun sendAlert(ctx: Context, c: Classification, d: Decision.Alert, lat: Double?, lon: Double?) {
        val i = Intent(ACTION_ALERT).setPackage(Blindspot.PACKAGE)
            .putExtra("category", c.category.name.lowercase())
            .putExtra("vendor", c.vendor).putExtra("device", c.device)
            .putExtra("confidence", c.confidence).putExtra("reason", d.reason)
            .putExtra("trend", d.trend.name.lowercase())
            .putExtra("time", c.advert.timeMs)
        if (lat != null && lon != null) i.putExtra("lat", lat).putExtra("lon", lon)
        runCatching { ctx.sendBroadcast(i, PERMISSION) }
    }

    /** Pins changed: Blindspot re-reads them (observers of [PINS_URI]). */
    fun pinsChanged(ctx: Context) = runCatching { ctx.contentResolver.notifyChange(PINS_URI, null) }
}

/**
 * Serves the active pins as the pin feed (docs/spec/pin-feed.md). `call(method = "pins")` returns a Bundle with
 * `geojson`; `query(.../pins)` returns one row, one column `geojson`. Read-only.
 */
class PinProvider : ContentProvider() {
    override fun onCreate() = true

    private fun feed(): String = context!!.graph.memory.pins.value.values.let { PinFeed.write(it, System.currentTimeMillis()) }

    // The framework doesn't apply read/writePermission to call(): check LINK here too (Android's ContentProvider docs).
    override fun call(method: String, arg: String?, extras: Bundle?): Bundle? {
        context!!.enforceCallingOrSelfPermission(BlindspotLink.PERMISSION, "pins need ${BlindspotLink.PERMISSION}")
        return if (method == "pins") Bundle().apply { putString("geojson", feed()) } else null
    }

    override fun query(uri: Uri, projection: Array<out String>?, selection: String?, selectionArgs: Array<out String>?, sortOrder: String?): Cursor =
        MatrixCursor(arrayOf("geojson")).apply { addRow(arrayOf(feed())) }.also { it.setNotificationUri(context!!.contentResolver, BlindspotLink.PINS_URI) }

    override fun getType(uri: Uri) = "application/geo+json"
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?) = 0
    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?) = 0
}

/** Blindspot starts or stops navigating: Drive mode on (or back after the 5-minute grace). */
class BlindspotNavReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val g = ctx.graph
        when (intent.action) {
            BlindspotLink.ACTION_NAV_STARTED -> g.drive.on(DriveTrigger.BLINDSPOT)
            BlindspotLink.ACTION_NAV_STOPPED -> g.drive.off(DriveTrigger.BLINDSPOT)
        }
    }
}
