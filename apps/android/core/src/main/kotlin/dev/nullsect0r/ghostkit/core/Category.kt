package dev.nullsect0r.ghostkit.core

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * What a detection is, in the plan's signature order. [alertsByDefault] is the out-of-the-box alert setting; every
 * category can be set to alert, log only or hidden per user. Consumer trackers (AirTag, Tile, Chipolo, SmartTag...)
 * are everywhere in a city, so they are logged, not announced, by default: the "following you" check still alerts.
 */
@Serializable
enum class Category(val alertsByDefault: Boolean) {
    @SerialName("tracker") TRACKER(false),
    @SerialName("police") POLICE(true),
    @SerialName("drone") DRONE(true),
    @SerialName("camera") CAMERA(false),
    @SerialName("alpr") ALPR(true),
    @SerialName("audio_sensor") AUDIO_SENSOR(true),
    @SerialName("radar") RADAR(true),
    @SerialName("other") OTHER(false);

    /** Fixed infrastructure pins persist while confirmed; everything else is a mobile sighting (PLAN §7). */
    val fixed: Boolean get() = this == ALPR || this == CAMERA || this == AUDIO_SENSOR

    /** Consumer item finders: grouped into one row on the live list by default. */
    val consumer: Boolean get() = this == TRACKER

    /** Live-list order: police, surveillance and drones first, consumer trackers last. Lower comes first. */
    val priority: Int get() = when (this) {
        POLICE -> 0; DRONE -> 1; ALPR -> 2; AUDIO_SENSOR -> 3; RADAR -> 4; CAMERA -> 5; OTHER -> 6; TRACKER -> 7
    }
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
