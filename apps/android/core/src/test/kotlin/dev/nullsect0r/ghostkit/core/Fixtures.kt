package dev.nullsect0r.ghostkit.core

import dev.nullsect0r.ghostkit.core.detect.Advert

/** Recorded-style advertisements and scan results (byte layouts from the public specs each signature cites). */
object Fixtures {
    fun hex(s: String): ByteArray = s.replace(" ", "").chunked(2).map { it.toInt(16).toByte() }.toByteArray()

    fun ble(addr: String = "7A:11:22:33:44:55", public: Boolean = false, name: String? = null, uuids: List<String> = emptyList(),
            sd: Map<String, ByteArray> = emptyMap(), mfg: Map<Int, ByteArray> = emptyMap(), rssi: Int = -70, t: Long = 0) =
        Advert(Radio.BLE, addr, public, rssi, t, name, uuids, sd, mfg)

    fun wifi(bssid: String, ssid: String? = null, ies: List<ByteArray> = emptyList(), rssi: Int = -70, t: Long = 0) =
        Advert(Radio.WIFI, bssid, true, rssi, t, ssid = ssid, vendorIes = ies)

    // Apple offline-finding advert of a separated AirTag: type 0x12, length 0x19, status 0x10 (AirTag), key bytes.
    val airTag = ble("D1:22:33:44:55:66", mfg = mapOf(0x004C to hex("12 19 10 " + "AB".repeat(22) + " 01 00")))
    // A third-party Find My accessory: status device-type bits 0x08.
    val findMyThirdParty = ble("D2:22:33:44:55:66", mfg = mapOf(0x004C to hex("12 19 08 " + "CD".repeat(22) + " 01 00")))
    // An iPhone's "nearby info" advert (type 0x10): must not match anything.
    val iphoneNearby = ble(mfg = mapOf(0x004C to hex("10 05 1B 18 AA BB CC")))
    val tile = ble("E4:15:F6:00:11:22", sd = mapOf("0000feed-0000-1000-8000-00805f9b34fb" to hex("02 00 11 22 33 44")))
    val smartTag = ble(sd = mapOf("fd5a" to hex("13 AA BB CC DD")))
    val fmdn = ble(sd = mapOf("feaa" to hex("41 " + "EE".repeat(20))))
    val dult = ble(sd = mapOf("fcb2" to hex("01 02 03 04")))
    val chipolo = ble(uuids = listOf("0000fe33-0000-1000-8000-00805f9b34fb"))
    val pebblebee = ble(uuids = listOf("fa25"))

    // Axon body camera: BWCDEVICE in service data (field-validated pattern), random address.
    val axonPayload = ble(sd = mapOf("fe6c" to "..BWCDEVICE..".toByteArray()))
    val axonPublic = ble("00:25:DF:12:34:56", public = true)
    val axonRandomLookalike = ble("00:25:DF:12:34:56", public = false) // same bytes, but random: no vendor prefix
    val axonSsid = wifi("0A:00:00:00:00:01", ssid = "AB3-X60A1234")
    val motorolaRadio = ble(mfg = mapOf(0x04EC to hex("01 02")))
    val cradlepoint = wifi("00:30:44:AA:BB:CC", ssid = "IBR900-ABC")
    val bodywornRemote = ble(name = "BodyWorn Remote 2")

    val raven = ble(uuids = listOf("00003100-0000-1000-8000-00805f9b34fb", "3300"))
    val shotspotter = wifi("D4:11:D6:01:02:03")
    val flockWifi = wifi("B4:1E:52:00:00:01", ssid = "Flock-1A2B3C")
    val flockLookalikeSsid = wifi("0E:00:00:00:00:01", ssid = "Flock-Hotel Guest")
    val flockBattery = ble(mfg = mapOf(0x09C8 to "TN72023022000771".toByteArray()))
    val flockProbe = Advert(Radio.ESP32, "70:C9:4E:01:02:03", true, -60, 0,
        probeFingerprint = "2,12,127,221:506f9a16030103,45,191,221:0050f208000000")

    // Remote ID over Bluetooth: app code 0x0D, counter, then a Location message (type 1, protocol 2).
    // Lat 45.5 (455000000 LE C0 BF 1E 1B), lon -122.6 (-1226000000 LE 80 B9 EC B6),
    // geo altitude 120 m ((120+1000)*2 = 2240 = 0x08C0), height 50 m (2100 = 0x0834), speed 5 m/s (20 * 0.25).
    val ridLocation = ble(sd = mapOf("fffa" to hex("0D 07 12 20 5A 14 00 C0 BF 1E 1B 80 B9 EC B6 00 00 C0 08 34 08 00 00 00 00 00 00")))
    val ridBasicId = ble(sd = mapOf("fffa" to hex("0D 01 02 12 " + "31 35 38 31 46 33 41 42 43 44 45 46 47 48 00 00 00 00 00 00" + " 00 00 00")))
    // Remote ID in a Wi-Fi beacon: FA:0B:BC 0x0D, counter, a pack (0xF2) of 25-byte messages: Basic ID + Location.
    val ridWifi = wifi("60:60:1F:00:00:01", ies = listOf(hex("FA 0B BC 0D 05 F2 19 02 " +
        "02 12 " + "31 35 38 31 46 33 41 42 43 44 45 46 47 48 00 00 00 00 00 00" + " 00 00 00 " +
        "12 20 5A 14 00 C0 BF 1E 1B 80 B9 EC B6 00 00 C0 08 34 08 00 00 00 00 00 00")))
    val djiController = wifi("60:60:1F:AA:BB:CC", ssid = "DJI-RC")

    // More Remote ID messages over Bluetooth 4 (one per advert): System (operator at 45.4, -122.5), Self-ID, Operator ID.
    val ridSystem = ble(sd = mapOf("fffa" to hex("0D 08 42 01 80 7D 0F 1B C0 FB FB B6 01 00 00 00 00 00 00 00 00 00 00 00 00 00 00")))
    val ridSelfId = ble(sd = mapOf("fffa" to hex("0D 09 32 00 " + "Police search".toByteArray().joinToString(" ") { "%02X".format(it) } + " 00".repeat(10))))
    val ridOperatorId = ble(sd = mapOf("fffa" to hex("0D 0A 52 00 46 49 4E 38 37 61 73 74 72 64 67 65 31 32 6B 38 00 00 00 00 00 00 00")))
    // Bluetooth 5 long range / extended advertising: the same service data, but carrying a message pack.
    val ridLongRange = ble(sd = mapOf("fffa" to hex("0D 0B F2 19 02 " +
        "02 12 " + "31 35 38 31 46 33 41 42 43 44 45 46 47 48 00 00 00 00 00 00" + " 00 00 00 " +
        "42 01 80 7D 0F 1B C0 FB FB B6 01 00 00 00 00 00 00 00 00 00 00 00 00 00 00")))
    // Parrot's pre-standard Remote ID beacon: OUI 90:3A:E6, type 0x0D, counter, pack (Basic ID + Location).
    val ridWifiParrot = wifi("0A:00:00:00:00:02", ies = listOf(hex("90 3A E6 0D 05 F2 19 02 " +
        "02 12 " + "50 49 30 34 30 41 42 43 44 45 46 47 48 49 00 00 00 00 00 00" + " 00 00 00 " +
        "12 20 5A 14 00 C0 BF 1E 1B 80 B9 EC B6 00 00 C0 08 34 08 00 00 00 00 00 00")))
    // DJI Wi-Fi DroneID (OUI 26:37:12), layout per Kismet: flight registration (0x10) with serial 0K1CF4R0A20000,
    // state 0x0061 (serial valid, in air, GPS valid), lon/lat in radians x 1e7 (45.5, -122.6); then flight purpose (0x11).
    val djiDroneId = wifi("60:60:1F:00:00:02", ssid = "Mavic-123456", ies = listOf(hex("26 37 12 58 62 13 10 02 07 00 61 00 " +
        "30 4B 31 43 46 34 52 30 41 32 30 30 30 30 00 00 17 7F B9 FE 80 2C 79 00" + " 00".repeat(20))))
    val djiFlightPurpose = wifi("0A:00:00:00:00:03", ies = listOf(hex("26 37 12 58 62 13 11 " +
        "30 4B 31 43 46 34 52 30 41 32 30 30 30 30 00 00 04 41 42 43 44 00 00 00 00 00 00 0A " +
        "49 6E 73 70 65 63 74 69 6F 6E 00 00 00 00 00")))
    val skydio = wifi("38:1D:14:00:00:01", ssid = "Skydio-X10")
    val tello = wifi("0A:00:00:00:00:04", ssid = "TELLO-B5889D")
    val anafiUsa = wifi("0A:00:00:00:00:05", ssid = "AnafiUSA-K123456")

    val hikvision = wifi("C0:56:E3:01:02:03", ssid = "HIK-DS2CD")
    val cheapCam = wifi("12:34:56:78:9A:BC", ssid = "V380_A1B2C3")
    val tuyaPlug = wifi("D8:1F:12:00:00:01", ssid = "SmartLife-1234")
    val homeRouter = wifi("F0:9F:C2:00:00:01", ssid = "NETGEAR42")
}
