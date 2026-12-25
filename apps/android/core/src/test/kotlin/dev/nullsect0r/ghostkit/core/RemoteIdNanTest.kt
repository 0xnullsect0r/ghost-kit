package dev.nullsect0r.ghostkit.core

import dev.nullsect0r.ghostkit.core.Fixtures.hex
import dev.nullsect0r.ghostkit.core.detect.Classifier
import dev.nullsect0r.ghostkit.core.detect.DetectionPipeline
import dev.nullsect0r.ghostkit.core.detect.RemoteIdNan
import dev.nullsect0r.ghostkit.core.detect.isLocallyAdministered
import dev.nullsect0r.ghostkit.core.sig.SignatureDb
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RemoteIdNanTest {
    private val c = Classifier(SignatureDb.bundled())

    // NAN service-specific info as a drone publishes it: counter 0x2A, then a message pack (0xF2, 25-byte messages,
    // 2 of them): Basic ID (serial 1581F3ABCDEFGH, ID type 1, UA type 2) + Location (45.5, -122.6, 120 m geo,
    // 50 m height, 5 m/s, heading 90°). Same message bytes as the beacon fixture, without the vendor element header.
    private val ssi = hex("2A F2 19 02 " +
        "02 12 " + "31 35 38 31 46 33 41 42 43 44 45 46 47 48 00 00 00 00 00 00" + " 00 00 00 " +
        "12 20 5A 14 00 C0 BF 1E 1B 80 B9 EC B6 00 00 C0 08 34 08 00 00 00 00 00 00")

    @Test fun serviceIdIsTheHashOfTheServiceName() {
        // As listed in opendroneid-core-c wifi.c for "org.opendroneid.remoteid".
        assertContentEquals(hex("88 69 19 9D 92 09"), RemoteIdNan.SERVICE_ID)
    }

    @Test fun parsesCounterAndPack() {
        val d = assertNotNull(RemoteIdNan.decode(ssi))
        assertEquals("1581F3ABCDEFGH", d.uasId)
        assertEquals(1, d.idType); assertEquals(2, d.uaType)
        assertEquals(45.5, d.lat!!, 1e-7); assertEquals(-122.6, d.lon!!, 1e-7)
        assertEquals(120.0, d.altitudeGeoM!!, 1e-9); assertEquals(50.0, d.heightM!!, 1e-9)
        assertEquals(5.0, d.speedMps!!, 1e-9); assertEquals(90.0, d.directionDeg!!, 1e-9)
    }

    @Test fun aSingleMessageAfterTheCounterAlsoDecodes() {
        val loc = hex("07 12 20 5A 14 00 C0 BF 1E 1B 80 B9 EC B6 00 00 C0 08 34 08 00 00 00 00 00 00")
        assertEquals(45.5, RemoteIdNan.decode(loc)!!.lat!!, 1e-7)
    }

    @Test fun classifiesAsADroneThroughTheExistingSignature() {
        val a = assertNotNull(RemoteIdNan.toAdvert(ssi, peerId = 0x01020304, timeMs = 1_000))
        assertEquals(Radio.WIFI, a.radio)
        assertEquals("02:4E:01:02:03:04", a.address)
        assertTrue(isLocallyAdministered(a.address!!)); assertFalse(a.publicAddress); assertNull(a.oui)
        val cl = assertNotNull(c.classify(a))
        assertEquals(Category.DRONE, cl.category)
        assertEquals(listOf("remote-id-wifi"), cl.signatureIds) // no OUI, so no vendor (DJI) guess
        assertEquals("1581F3ABCDEFGH", cl.drone!!.uasId)
        assertEquals(-122.6, cl.drone!!.lon!!, 1e-7)
        // And through the whole pipeline, as ScanController feeds it.
        val p = DetectionPipeline(c)
        p.onAdvert(a, null)
        assertEquals(Category.DRONE, p.snapshot(1_000).single().latest.category)
    }

    @Test fun negativePeerIdsGiveAValidAddress() {
        assertEquals("02:4E:FF:FF:FF:FE", RemoteIdNan.address(-2))
    }

    @Test fun rejectsWhatIsntOpenDroneId() {
        assertNull(RemoteIdNan.decode(ByteArray(0)))
        assertNull(RemoteIdNan.decode(hex("2A")))
        assertNull(RemoteIdNan.decode(hex("2A 90 00 00"))) // message type 9 doesn't exist
        assertNull(RemoteIdNan.decode(hex("2A F2 18 02"))) // pack with the wrong message size
        assertNull(RemoteIdNan.decode(hex("2A 02 12 31 35"))) // truncated Basic ID
        assertNull(RemoteIdNan.toAdvert(hex("2A 90 00 00"), 1, 0))
    }

    @Test fun neverThrowsOnGarbage() {
        repeat(1000) { n ->
            val junk = ByteArray(n % 60) { (it * 31 + n * 7).toByte() }
            RemoteIdNan.toAdvert(junk, n, 0)?.let { c.classify(it) }
            RemoteIdNan.decode(hex("00 F2 19 09") + junk)
        }
    }
}
