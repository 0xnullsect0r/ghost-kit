package dev.nullsect0r.ghostkit

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import dev.nullsect0r.blindspot.core.geo.LatLon

/** The Blindspot app, for routing hand-offs (PLAN §4). No network: an intent on the phone. */
object Blindspot {
    const val PACKAGE = "dev.nullsect0r.blindspot"
    const val SITE = "https://blindspot.aricummings.com"
    /** Extra on the hand-off: Blindspot also avoids Ghost Kit's mobile pins (soft zones) for this route (M6). */
    const val EXTRA_AVOID_PINS = "dev.nullsect0r.ghostkit.AVOID_PINS"

    fun installed(ctx: Context): Boolean = runCatching { ctx.packageManager.getPackageInfo(PACKAGE, 0); true }.getOrDefault(false)

    /** Route to (or past) a place in Blindspot: geo URI with the label, sent only to Blindspot. */
    fun routeIntent(p: LatLon, label: String): Intent =
        Intent(Intent.ACTION_VIEW, Uri.parse("geo:${p.lat},${p.lon}?q=${p.lat},${p.lon}(${Uri.encode(label.ifEmpty { "Ghost Kit" })})"))
            .setPackage(PACKAGE).putExtra(EXTRA_AVOID_PINS, true)
}
