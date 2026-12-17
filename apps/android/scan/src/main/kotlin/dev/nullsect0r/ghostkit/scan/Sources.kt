package dev.nullsect0r.ghostkit.scan

import dev.nullsect0r.ghostkit.core.detect.Advert
import dev.nullsect0r.ghostkit.core.scan.ScanPolicy

/** One radio. [apply] (re)configures it for a policy; it reports through the sink given at construction. */
interface RadioSource {
    val name: String
    /** Why it can't run right now (permission, radio off, unsupported), or null when it can. */
    fun unavailable(): String?
    fun apply(policy: ScanPolicy)
    fun stop()
}

fun interface AdvertSink { fun onAdvert(a: Advert) }
