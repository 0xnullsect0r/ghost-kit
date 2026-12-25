package dev.nullsect0r.ghostkit.scan

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat

/** What each radio needs (Android's rules). The onboarding asks for these with the prominent disclosure. */
object Permissions {
    private fun has(ctx: Context, p: String) = ContextCompat.checkSelfPermission(ctx, p) == PackageManager.PERMISSION_GRANTED

    fun bleScan(ctx: Context) = if (Build.VERSION.SDK_INT >= 31) has(ctx, Manifest.permission.BLUETOOTH_SCAN) && has(ctx, Manifest.permission.ACCESS_FINE_LOCATION)
    else has(ctx, Manifest.permission.ACCESS_FINE_LOCATION)

    fun wifiScan(ctx: Context) = has(ctx, Manifest.permission.ACCESS_FINE_LOCATION)

    /**
     * Wi-Fi Aware (NaN Remote ID): Nearby Wi-Fi devices on Android 13+, plus fine location because we don't declare
     * it "neverForLocation" (detections go on the map at your location); fine location alone before 13.
     */
    fun wifiAware(ctx: Context) = has(ctx, Manifest.permission.ACCESS_FINE_LOCATION) &&
        (Build.VERSION.SDK_INT < 33 || has(ctx, Manifest.permission.NEARBY_WIFI_DEVICES))

    fun location(ctx: Context) = has(ctx, Manifest.permission.ACCESS_FINE_LOCATION)

    fun backgroundLocation(ctx: Context) = has(ctx, Manifest.permission.ACCESS_BACKGROUND_LOCATION)

    /** Whether this build asks for background location at all (the Play build doesn't: Drive resumes with one tap). */
    fun backgroundLocationDeclared(ctx: Context) = runCatching {
        ctx.packageManager.getPackageInfo(ctx.packageName, PackageManager.GET_PERMISSIONS).requestedPermissions
            ?.contains(Manifest.permission.ACCESS_BACKGROUND_LOCATION) == true
    }.getOrDefault(false)

    fun notifications(ctx: Context) = Build.VERSION.SDK_INT < 33 || has(ctx, Manifest.permission.POST_NOTIFICATIONS)

    fun locationOn(ctx: Context) = ctx.getSystemService(LocationManager::class.java)?.let { LocationManagerCompat.isLocationEnabled(it) } ?: false

    /** The runtime permissions to request, for this Android version. */
    fun needed(): Array<String> = buildList {
        add(Manifest.permission.ACCESS_FINE_LOCATION)
        add(Manifest.permission.ACCESS_COARSE_LOCATION)
        if (Build.VERSION.SDK_INT >= 31) { add(Manifest.permission.BLUETOOTH_SCAN); add(Manifest.permission.BLUETOOTH_CONNECT) }
        // Same "Nearby devices" group as Bluetooth scan, so no extra prompt; used only on phones with Wi-Fi Aware.
        if (Build.VERSION.SDK_INT >= 33) { add(Manifest.permission.NEARBY_WIFI_DEVICES); add(Manifest.permission.POST_NOTIFICATIONS) }
    }.toTypedArray()
}
