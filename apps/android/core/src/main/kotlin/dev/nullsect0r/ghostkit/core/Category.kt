package dev.nullsect0r.ghostkit.core

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * What a detection is, in the plan's priority order (PLAN §1: trackers and police gear first).
 * [alertsByDefault] is the out-of-the-box alert setting; every category can be switched per user.
 */
@Serializable
enum class Category(val alertsByDefault: Boolean) {
    @SerialName("tracker") TRACKER(true),
    @SerialName("police") POLICE(true),
    @SerialName("drone") DRONE(true),
    @SerialName("camera") CAMERA(false),
    @SerialName("alpr") ALPR(true),
    @SerialName("audio_sensor") AUDIO_SENSOR(true),
    @SerialName("radar") RADAR(true),
    @SerialName("other") OTHER(false);

    /** Fixed infrastructure pins persist while confirmed; everything else is a mobile sighting (PLAN §7). */
    val fixed: Boolean get() = this == ALPR || this == CAMERA || this == AUDIO_SENSOR
}

/** The radio a signal arrived on. RID is Remote ID over Bluetooth (it arrives as a BLE advert). */
@Serializable
enum class Radio {
    @SerialName("ble") BLE,
    @SerialName("wifi") WIFI,
    @SerialName("btc") BTC,
    @SerialName("rid") RID,
    @SerialName("radar") RADAR,
    @SerialName("esp32") ESP32,
}
