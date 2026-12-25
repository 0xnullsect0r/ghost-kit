package dev.nullsect0r.ghostkit.core

import dev.nullsect0r.blindspot.core.geo.LatLon
import dev.nullsect0r.ghostkit.core.capture.FieldCapture
import dev.nullsect0r.ghostkit.core.detect.Advert
import dev.nullsect0r.ghostkit.core.detect.Classifier
import dev.nullsect0r.ghostkit.core.detect.DetectionPipeline
import dev.nullsect0r.ghostkit.core.sig.SignatureDb
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FieldCaptureTest {
    private val c = Classifier(SignatureDb.bundled())
    private val here = LatLon(45.5, -122.6)

    @Test fun keepsWhatASignatureNeedsAndNoAddressOrPlace() {
        val p = DetectionPipeline(c)
        // An unknown BLE gadget with a public address, a product-style name, a service and a long payload.
        p.onAdvert(Fixtures.ble("00:1B:2C:3D:4E:5F", public = true, name = "SN-CAM-7781", uuids = listOf("fff0"),
            mfg = mapOf(0x0999 to Fixtures.hex("01 02 03 04 05 06 07 08")), rssi = -80, t = 1000), here)
        p.onAdvert(Fixtures.ble("00:1B:2C:3D:4E:5F", public = true, name = "SN-CAM-7781", uuids = listOf("fff0"),
            mfg = mapOf(0x0999 to Fixtures.hex("01 02 03 04 05 06 07 08")), rssi = -62, t = 2000), here)
        val cap = FieldCapture.build(p.unmatchedHeard(3000), "0.2.1", "2026-12-17", "2026-12-24")
        val d = cap.devices.single()
        assertEquals("ble", d.radio)
        assertEquals("00:1B:2C", d.oui)
        assertEquals("SN-CAM-7781", d.name)
        assertEquals(listOf("fff0"), d.serviceUuids)
        assertEquals(mapOf("0999" to "01020304"), d.manufacturer) // cut to 4 bytes
        assertEquals(2, d.heard); assertEquals(-80, d.rssiMin); assertEquals(-62, d.rssiMax)

        val json = FieldCapture.toJson(cap)
        assertFalse(json.contains("4E:5F") || json.contains("4e:5f"), "no full address")
        assertFalse(json.contains("45.5") || json.contains("122.6"), "no location")
        assertFalse(json.contains("0506"), "payload beyond 4 bytes")
        assertTrue(json.contains("ghostkit-capture/1"))
    }

    @Test fun randomAddressesHaveNoVendorPrefix() {
        val p = DetectionPipeline(c)
        p.onAdvert(Fixtures.ble("7A:11:22:33:44:55", name = "BWX-100", t = 0), here)
        assertNull(FieldCapture.build(p.unmatchedHeard(1000), "v", "s", "d").devices.single().oui)
    }

    @Test fun personalNamesAndHomeNetworksAreLeftOut() {
        listOf("Ari's iPhone", "Ari’s AirPods", "Smith Family WiFi", "Jane Doe", "Galaxy S24", "MyHome-5G").forEach {
            assertTrue(FieldCapture.looksPersonal(it), it)
        }
        listOf("WYZE_3A1F", "Flock-12AB", "BWCDEVICE", "HIK-NVR", "DIRECT-xy-HP M15").forEach {
            assertFalse(FieldCapture.looksPersonal(it), it)
        }
        val p = DetectionPipeline(c)
        p.onAdvert(Fixtures.wifi("02:11:22:33:44:55", ssid = "Smith Family WiFi", t = 0), here)
        p.onAdvert(Fixtures.ble("7A:00:00:00:00:09", name = "Ari's iPhone", t = 0), here)
        // Nothing left to match on: both are dropped rather than exported empty.
        assertTrue(FieldCapture.build(p.unmatchedHeard(1000), "v", "s", "d").devices.isEmpty())
    }

    @Test fun realisticPersonalNamesAreLeftOut() {
        listOf(
            "Sarah's AirPods", "iPhone de Juan", "Galaxy Buds (Mike)", // already caught
            "SARAH'S JBL", "José's Speaker", "Zoë’s Kindle", // possessive in capitals or with a non-ASCII letter
            "Bose QC35 (Mike)", "Echo Dot (Renée)", // a first name in brackets
            "Echo Dot de María", "Bose von Jürgen", "Speaker van Daan", // "X of <name>"
            "José García", // a full name with accents
        ).forEach { assertTrue(FieldCapture.looksPersonal(it), it) }
        listOf("Speaker (LE)", "Buds2 (2nd gen)", "DIRECT-xy-HP M15", "SN-CAM-7781").forEach { assertFalse(FieldCapture.looksPersonal(it), it) }
    }

    @Test fun aNameCarryingAFullAddressIsLeftOut() {
        val p = DetectionPipeline(c)
        // Random addresses (no vendor prefix exported), but the names spell out a hardware address.
        p.onAdvert(Fixtures.ble("7A:00:00:00:00:01", name = "BT_A4C138D2E1F0", uuids = listOf("fff0"), t = 0), here)
        p.onAdvert(Fixtures.ble("7A:00:00:00:00:02", name = "Cam-A4:C1:38:D2:E1:F1", uuids = listOf("fff1"), t = 0), here)
        p.onAdvert(Fixtures.wifi("02:00:00:00:00:03", ssid = "setup-a4-c1-38-d2-e1-f2", ies = listOf(Fixtures.hex("00 11 22 01 05")), t = 0), here)
        val json = FieldCapture.toJson(FieldCapture.build(p.unmatchedHeard(1000), "v", "s", "d"))
        assertFalse(json.contains("A4C138", ignoreCase = true) || json.contains("A4:C1:38", ignoreCase = true) || json.contains("a4-c1-38"), json)
    }

    @Test fun probedNetworkNamesAreNeverExported() {
        // A phone probing for a network it remembers: the SSID is where its owner has been, whatever it looks like.
        val p = DetectionPipeline(c)
        p.onAdvert(Advert(Radio.ESP32, "00:1B:2C:00:00:07", true, -60, 0, ssid = "NETGEAR42-5G", probeFingerprint = "1,50,3,45"), here)
        val d = FieldCapture.build(p.unmatchedHeard(1000), "v", "s", "d").devices.single()
        assertNull(d.ssid)
        assertEquals("1,50,3,45", d.probeFingerprint)
        assertEquals("00:1B:2C", d.oui)
    }

    @Test fun recognisedDevicesAreNotInTheCaptureAndOldOnesExpire() {
        val p = DetectionPipeline(c)
        p.onAdvert(Fixtures.airTag, here) // recognised: a tracker, not part of an "unknown devices" capture
        p.onAdvert(Fixtures.ble("00:1B:2C:00:00:01", public = true, name = "GADGET-1", t = 0), here)
        assertEquals(listOf("GADGET-1"), FieldCapture.build(p.unmatchedHeard(1000), "v", "s", "d").devices.map { it.name })
        assertTrue(p.unmatchedHeard(10 * 60_000).isEmpty())
    }

    @Test fun memoryIsCapped() {
        val p = DetectionPipeline(c)
        repeat(FieldCapture.MAX_DEVICES + 50) { i ->
            p.onAdvert(Fixtures.ble("7A:00:00:00:%02X:%02X".format(i / 256, i % 256), name = "DEV-$i", t = i.toLong()), here)
        }
        assertEquals(FieldCapture.MAX_DEVICES.toLong(), p.unmatched)
    }
}
