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
        assertEquals(setOf("findmy-separated"), ids(Fixtures.findMyThirdParty))
        assertEquals(setOf("tile", "tile-service"), ids(Fixtures.tile))
        assertEquals(setOf("samsung-smarttag"), ids(Fixtures.smartTag))
        assertEquals(setOf("google-fmdn"), ids(Fixtures.fmdn))
        assertEquals(setOf("dult-separated"), ids(Fixtures.dult))
        assertEquals(setOf("chipolo"), ids(Fixtures.chipolo))
        assertEquals(setOf("pebblebee"), ids(Fixtures.pebblebee))
        assertNull(c.classify(Fixtures.iphoneNearby)) // phones are not trackers
        assertTrue(c.classify(Fixtures.airTag)!!.reason.contains("company ID 0x004C"))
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
        assertEquals(setOf("flock-probe-fingerprint"), ids(Fixtures.flockProbe))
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
