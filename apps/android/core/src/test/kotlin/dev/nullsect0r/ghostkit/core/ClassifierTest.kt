package dev.nullsect0r.ghostkit.core

import dev.nullsect0r.ghostkit.core.Fixtures.hex
import dev.nullsect0r.ghostkit.core.detect.Classifier
import dev.nullsect0r.ghostkit.core.detect.RemoteId
import dev.nullsect0r.ghostkit.core.sig.SignatureDb
import dev.nullsect0r.ghostkit.core.sig.Status
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ClassifierTest {
    private val db = SignatureDb.bundled()
    private val c = Classifier(db)
    private fun ids(a: dev.nullsect0r.ghostkit.core.detect.Advert) = c.classify(a)?.signatureIds?.toSet().orEmpty()

    @Test fun everySignatureHasAPublicSourceAndDates() {
        assertTrue(db.signatures.size >= 40)
        db.signatures.forEach {
            assertTrue(it.source.startsWith("https://"), it.id)
            assertTrue(it.confidence > 0 && it.confidence <= 1, it.id)
        }
        assertEquals(db.signatures.size, db.signatures.map { it.id }.toSet().size)
    }

    @Test fun trackers() {
        val tag = c.classify(Fixtures.airTag)!!
        assertEquals(Category.TRACKER, tag.category)
        assertEquals("Apple", tag.vendor) // the more specific AirTag signature leads
        assertEquals(setOf("airtag-separated", "findmy-separated"), tag.signatureIds.toSet())
        assertEquals(0.85, tag.confidence, 1e-9) // same evidence twice does not double-count
        assertEquals(setOf("findmy-separated", "findmy-accessory-separated"), ids(Fixtures.findMyThirdParty))
        assertEquals("findmy-accessory-separated", c.classify(Fixtures.findMyThirdParty)!!.signatureIds.first())
        assertEquals(setOf("tile", "tile-service"), ids(Fixtures.tile))
        assertEquals(setOf("samsung-smarttag-separated", "samsung-smarttag"), ids(Fixtures.smartTag))
        assertEquals(setOf("google-fmdn-separated", "google-fmdn"), ids(Fixtures.fmdn))
        assertEquals(setOf("dult-separated"), ids(Fixtures.dult))
        assertEquals(setOf("chipolo"), ids(Fixtures.chipolo))
        assertEquals(setOf("pebblebee"), ids(Fixtures.pebblebee))
        assertNull(c.classify(Fixtures.iphoneNearby)) // phones are not trackers
        assertTrue(c.classify(Fixtures.airTag)!!.reason.contains("company ID 0x004C"))
    }

    @Test fun trackerStatesAndModels() {
        // Apple: the status byte's device type picks the model; AirPods no longer pass as an AirTag.
        val pods = c.classify(Fixtures.airPodsSeparated)!!
        assertEquals(setOf("airpods-separated", "findmy-separated"), pods.signatureIds.toSet())
        assertEquals("airpods-separated", pods.signatureIds.first())
        assertEquals(setOf("findmy-separated"), ids(Fixtures.appleDeviceOffline))
        assertNull(c.classify(Fixtures.airTagNearOwner)) // near its owner: not a separated tracker

        // Find Hub: unwanted tracking protection mode (0x41) leads; same vendor, so no double count.
        val utp = c.classify(Fixtures.fmdn)!!
        assertEquals("google-fmdn-separated", utp.signatureIds.first())
        assertEquals(0.85, utp.confidence, 1e-9)
        assertEquals(setOf("google-fmdn"), ids(Fixtures.fmdnNormal))

        // DULT: the near-owner bit set means the owner is nearby.
        assertNull(c.classify(Fixtures.dultNearOwner))

        // Samsung: separated states vs connected, and the SmartTag2 by name.
        assertEquals("samsung-smarttag-separated", c.classify(Fixtures.smartTag)!!.signatureIds.first())
        assertEquals(setOf("samsung-smarttag"), ids(Fixtures.smartTagConnected))
        val tag2 = c.classify(Fixtures.smartTag2)!!
        assertEquals("samsung-smarttag2", tag2.signatureIds.first())
        assertEquals(setOf("samsung-smarttag2", "samsung-smarttag"), tag2.signatureIds.toSet())
        assertNull(c.classify(Fixtures.ble(name = "Smart Tag2"))) // the name alone is not enough

        // Member UUIDs and cheap key finders.
        assertEquals(setOf("tile-service"), ids(Fixtures.tileFd84))
        assertEquals(setOf("chipolo-service"), ids(Fixtures.chipoloFe65))
        val itag = c.classify(Fixtures.iTag)!!
        assertEquals(setOf("itag-keyfinder"), itag.signatureIds.toSet())
        assertEquals(Category.TRACKER, itag.category)
        assertTrue(itag.confidence < 0.5)
        assertNull(c.classify(Fixtures.ble(name = "Pixel 9", uuids = listOf("ffe0")))) // 0xFFE0 alone is generic
    }

    @Test fun policeGear() {
        val cam = c.classify(Fixtures.axonPayload)!!
        assertEquals(Category.POLICE, cam.category)
        assertEquals("axon-bwcdevice", cam.signatureIds.first())
        assertEquals(0.9, cam.confidence, 1e-9) // the TASER service UUID also matches, but it is the same vendor: no boost
        assertTrue(cam.alertable)
        assertEquals(setOf("axon-oui"), ids(Fixtures.axonPublic))
        assertNull(c.classify(Fixtures.axonRandomLookalike)) // random address: the prefix means nothing
        assertEquals(setOf("axon-wifi-ssid"), ids(Fixtures.axonSsid))
        assertEquals(setOf("bodyworn-remote-name"), ids(Fixtures.bodywornRemote))
        val router = c.classify(Fixtures.cradlepoint)!!
        assertTrue(!router.alertable && router.confidence < 0.6) // fleet routers are weight only, never an alert
    }

    @Test fun supportOnlySignaturesNeverAlertAlone() {
        val radio = c.classify(Fixtures.motorolaRadio)!!
        assertFalse(radio.alertable)
        assertEquals(Category.POLICE, radio.category)
        assertFalse(c.classify(Fixtures.tuyaPlug)!!.alertable)
    }

    @Test fun audioSensorsAndAlpr() {
        assertEquals(Category.AUDIO_SENSOR, c.classify(Fixtures.raven)!!.category)
        assertEquals(setOf("shotspotter"), ids(Fixtures.shotspotter))
        val flock = c.classify(Fixtures.flockWifi)!!
        assertEquals(Category.ALPR, flock.category)
        assertEquals(setOf("flock-oui-wifi", "flock-softap-ssid"), flock.signatureIds.toSet())
        assertNull(c.classify(Fixtures.flockLookalikeSsid))
        val battery = c.classify(Fixtures.flockBattery)!!
        assertEquals("flock-battery-serial", battery.signatureIds.single())
        assertEquals(Status.REPORTED_DEAD, battery.hits.single().signature.status)
        assertEquals(0.75 * 0.8, battery.confidence, 1e-9) // dead signatures count for less
        // The fixture's Liteon prefix adds support weight to the fingerprint but never alerts on its own.
        assertEquals(setOf("flock-probe-fingerprint", "flock-probe-module-oui"), ids(Fixtures.flockProbe))
        val probe = c.classify(Fixtures.flockProbe)!!
        assertEquals("flock-probe-fingerprint", probe.hits.first { it.signature.alone }.signature.id)
        assertTrue(probe.confidence > 0.75)
        assertEquals(setOf("flock-probe-fingerprint", "flock-oui-esp32"), ids(Fixtures.flockProbeOwnOui))
        val moduleOnly = c.classify(Fixtures.liteonProbeOnly)!!
        assertFalse(moduleOnly.alertable)
        assertEquals(Category.ALPR, moduleOnly.category)
        assertEquals(setOf("elsag-alpr"), ids(Fixtures.elsag))
        assertNull(c.classify(Fixtures.notElsag))
        assertNull(c.classify(Fixtures.genetecTokyo))
    }

    @Test fun dronesAndRemoteIdDecoding() {
        val loc = c.classify(Fixtures.ridLocation)!!
        assertEquals(Category.DRONE, loc.category)
        val d = loc.drone!!
        assertEquals(45.5, d.lat!!, 1e-7); assertEquals(-122.6, d.lon!!, 1e-7)
        assertEquals(120.0, d.altitudeGeoM!!, 1e-9); assertEquals(50.0, d.heightM!!, 1e-9)
        assertEquals(5.0, d.speedMps!!, 1e-9); assertEquals(90.0, d.directionDeg!!, 1e-9)
        assertEquals("1581F3ABCDEFGH", c.classify(Fixtures.ridBasicId)!!.drone!!.uasId)
        val w = c.classify(Fixtures.ridWifi)!!
        assertEquals(setOf("remote-id-wifi", "dji-wifi"), w.signatureIds.toSet())
        assertEquals("1581F3ABCDEFGH", w.drone!!.uasId)
        assertEquals(45.5, w.drone!!.lat!!, 1e-7)
        assertEquals(setOf("dji-wifi"), ids(Fixtures.djiController))
    }

    @Test fun remoteIdNeverThrowsOnGarbage() {
        repeat(500) { n ->
            val junk = ByteArray(n % 40) { (it * 37 + n).toByte() }
            RemoteId.message(junk, 0)
            RemoteId.message(hex("F2 19 09") + junk, 0)
        }
    }

    @Test fun camerasForTheSweep() {
        assertEquals(Category.CAMERA, c.classify(Fixtures.hikvision)!!.category)
        assertEquals(setOf("camera-ssid-hint"), ids(Fixtures.cheapCam))
        assertFalse(Category.CAMERA.alertsByDefault)
        assertNull(c.classify(Fixtures.homeRouter))
        assertEquals(setOf("v380-hotspot"), ids(Fixtures.v380Hotspot))
        assertEquals(setOf("yoosee-hotspot"), ids(Fixtures.yooseeHotspot))
        assertTrue("tapo-cam-setup" in ids(Fixtures.tapoSetup))
        assertEquals(setOf("ezviz-setup"), ids(Fixtures.ezvizSetup))
        assertEquals(setOf("ring-setup"), ids(Fixtures.ringSetup))
        assertEquals(setOf("blink-setup"), ids(Fixtures.blinkSetup))
        assertEquals(setOf("ezviz"), ids(Fixtures.ezvizCam))
        assertEquals(setOf("cheap-camera-oem"), ids(Fixtures.jooanCam))
        assertEquals(setOf("arlo-ble"), ids(Fixtures.arloBle))
        assertEquals(setOf("verkada-ble"), ids(Fixtures.verkadaBle))
        listOf(Fixtures.v380Hotspot, Fixtures.ezvizCam, Fixtures.arloBle).forEach {
            assertEquals(Category.CAMERA, c.classify(it)!!.category)
        }
        // Lookalike names that must not match: a home network called Ring, a Tapo plug, a phone named MV.
        assertNull(c.classify(Fixtures.wifi("12:00:00:00:00:06", ssid = "Ringo's WiFi")))
        assertNull(c.classify(Fixtures.wifi("12:00:00:00:00:07", ssid = "Tapo_Plug_1A2B")))
        assertNull(c.classify(Fixtures.wifi("12:00:00:00:00:08", ssid = "MV-Guest")))
    }

    @Test fun everyCategoryWithSignaturesIsCoveredByAFixture() {
        val fixtures = Fixtures::class.java.declaredFields.filter { it.type == dev.nullsect0r.ghostkit.core.detect.Advert::class.java }
            .map { f -> f.isAccessible = true; f.get(Fixtures) as dev.nullsect0r.ghostkit.core.detect.Advert }
        val seen = fixtures.mapNotNull { c.classify(it)?.category }.toSet()
        val want = db.signatures.map { it.category }.toSet()
        assertEquals(want, seen)
    }

    @Test fun regexesAreAllSafeOnHostileInput() {
        val evil = "A".repeat(5000) + "!"
        val t = System.nanoTime()
        c.classify(Fixtures.ble(name = evil))
        c.classify(Fixtures.wifi("0E:00:00:00:00:02", ssid = evil))
        assertTrue(System.nanoTime() - t < 500_000_000)
        assertNotNull(db)
    }
}
