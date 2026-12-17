package dev.nullsect0r.ghostkit.core

/**
 * What a detection is, in the plan's priority order (PLAN §1: trackers and police gear first).
 * [alertsByDefault] is the out-of-the-box alert setting; every category can be switched per user.
 */
enum class Category(val alertsByDefault: Boolean) {
    TRACKER(true),
    POLICE(true),
    DRONE(true),
    CAMERA(false),
    ALPR(true),
    AUDIO_SENSOR(true),
    RADAR(true),
    OTHER(false);

    /** Fixed infrastructure pins persist while confirmed; everything else is a mobile sighting (PLAN §7). */
    val fixed: Boolean get() = this == ALPR || this == CAMERA || this == AUDIO_SENSOR
}
