package dev.nullsect0r.ghostkit.core.detect

/**
 * A stable key for "the same device" within a session. A public or static address is used as is. For random
 * addresses the key is the address too (trackers keep theirs for hours while separated, and the follower detector
 * links rotations); adverts without an address (ESP32 summaries) fall back to the name or the first signature.
 */
object DeviceKey {
    fun of(c: Classification): String = c.advert.address ?: c.advert.name ?: c.signatureIds.firstOrNull() ?: "unknown"
}
