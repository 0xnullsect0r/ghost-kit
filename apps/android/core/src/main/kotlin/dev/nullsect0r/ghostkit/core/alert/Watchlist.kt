package dev.nullsect0r.ghostkit.core.alert

import dev.nullsect0r.ghostkit.core.detect.Classification
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** A pinned device (PLAN §5.1 watchlist): "my own AirTag" to ignore, or "that van" to always alert on. */
@Serializable
data class WatchlistEntry(
    val id: String,
    val label: String,
    val matcher: Matcher,
    val action: Action,
) {
    @Serializable
    enum class Action { @SerialName("ignore") IGNORE, @SerialName("always_alert") ALWAYS_ALERT }

    /** Any non-null field must match. [address] is exact (upper case); [name] exact; [signatureId] exact. */
    @Serializable
    data class Matcher(val address: String? = null, val name: String? = null, val signatureId: String? = null) {
        fun matches(c: Classification): Boolean {
            if (address == null && name == null && signatureId == null) return false
            if (address != null && !address.equals(c.advert.address, ignoreCase = true)) return false
            if (name != null && name != c.advert.name) return false
            if (signatureId != null && signatureId !in c.signatureIds) return false
            return true
        }
    }
}

fun List<WatchlistEntry>.actionFor(c: Classification): WatchlistEntry? =
    firstOrNull { it.action == WatchlistEntry.Action.IGNORE && it.matcher.matches(c) }
        ?: firstOrNull { it.matcher.matches(c) }
