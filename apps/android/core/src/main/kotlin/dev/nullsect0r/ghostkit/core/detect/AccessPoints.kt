package dev.nullsect0r.ghostkit.core.detect

/** Band and security of a Wi-Fi access point, in words. Pure, so it is tested. */
object WifiInfo {
    fun band(mhz: Int?): String? = when (mhz) {
        null -> null
        in 2400..2500 -> "2.4 GHz"
        in 4900..5899 -> "5 GHz"
        in 5925..7125 -> "6 GHz"
        in 57000..71000 -> "60 GHz"
        else -> null
    }

    /** "Open", "WEP", "WPA", "WPA2", "WPA3", "WPA2/WPA3", "OWE", with " Enterprise" for 802.1X networks; null if unknown. */
    fun security(capabilities: String?): String? {
        val c = capabilities?.uppercase() ?: return null
        val enterprise = "EAP" in c || "802.1X" in c
        val wpa3 = "SAE" in c || "EAP_SUITE_B" in c || "SUITE_B_192" in c
        val wpa2 = "RSN" in c || "WPA2" in c
        val base = when {
            "OWE" in c && !wpa2 -> "OWE"
            wpa3 && ("PSK" in c || ("EAP" in c && "SUITE_B" !in c && "WPA2" in c)) -> "WPA2/WPA3"
            wpa3 -> "WPA3"
            wpa2 -> "WPA2"
            "WPA" in c -> "WPA"
            "WEP" in c -> "WEP"
            else -> "Open"
        }
        return if (enterprise && base != "Open") "$base Enterprise" else base
    }
}

/**
 * An access point that matched no signature, as the live list's "other Wi-Fi networks" group shows it. Kept in
 * memory only, like every unmatched device (PLAN §6): nothing about it is written anywhere.
 */
data class AccessPoint(
    val bssid: String,
    val ssid: String?,
    val rssi: Int,
    val rssiMax: Int,
    val band: String?,
    val security: String?,
    val heard: Int,
    val lastSeenMs: Long,
)
