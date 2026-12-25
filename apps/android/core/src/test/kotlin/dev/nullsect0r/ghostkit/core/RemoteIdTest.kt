package dev.nullsect0r.ghostkit.core

import dev.nullsect0r.ghostkit.core.Fixtures.hex
import dev.nullsect0r.ghostkit.core.detect.Classifier
import dev.nullsect0r.ghostkit.core.detect.DetectionPipeline
import dev.nullsect0r.ghostkit.core.detect.RemoteId
import dev.nullsect0r.ghostkit.core.sig.SignatureDb
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Remote ID and DJI DroneID decoding (ASTM F3411 layouts per opendroneid-core-c; DJI per Kismet). */
class RemoteIdTest {
    private val c = Classifier(SignatureDb.bundled())
    private fun ids(a: dev.nullsect0r.ghostkit.core.detect.Advert) = c.classify(a)?.signatureIds?.toSet().orEmpty()

    /** A 25-byte Location message with the given flags byte, direction and speed bytes, at 45.5, -122.6. */
    private fun location(flags: Int, dir: Int, speed: Int) =
        hex("12 %02X %02X %02X 00 C0 BF 1E 1B 80 B9 EC B6 00 00 C0 08 34 08 00 00 00 00 00 00".format(flags, dir, speed))

    @Test fun bluetooth4OtherMessages() {
        val sys = c.classify(Fixtures.ridSystem)!!.drone!!
        assertEquals(45.4, sys.operatorLat!!, 1e-7); assertEquals(-122.5, sys.operatorLon!!, 1e-7)
        assertNull(sys.lat)
        assertEquals("Police search", c.classify(Fixtures.ridSelfId)!!.drone!!.description)
        assertEquals("FIN87astrdge12k8", c.classify(Fixtures.ridOperatorId)!!.drone!!.operatorId)
    }

    @Test fun serialNumberMaker() {
        val d = c.classify(Fixtures.ridBasicId)!!.drone!!
        assertEquals(1, d.idType); assertEquals(2, d.uaType)
        assertEquals("DJI", d.manufacturer)
        // A CAA registration (ID type 2) is not a serial number: no maker even if it starts with digits.
        val reg = RemoteId.message(hex("22 02 " + "31 35 38 31 41 42 43 00 00 00 00 00 00 00 00 00 00 00 00 00" + " 00 00 00"), 0)!!
        assertNull(reg.manufacturer)
    }

    @Test fun bluetooth5LongRangePack() {
        val lr = c.classify(Fixtures.ridLongRange)!!
        assertEquals(setOf("remote-id-ble"), lr.signatureIds.toSet())
        assertEquals("1581F3ABCDEFGH", lr.drone!!.uasId)
        assertEquals(45.4, lr.drone!!.operatorLat!!, 1e-7)
    }

    @Test fun speedAndDirectionEdgeCases() {
        // Multiplier off: 255 is 63.75 m/s (a real speed), not "unknown".
        assertEquals(63.75, RemoteId.message(location(0x20, 90, 255), 0)!!.speedMps!!, 1e-9)
        // Multiplier on: 255 is INV_SPEED_H; 10 is 10 * 0.75 + 63.75.
        assertNull(RemoteId.message(location(0x21, 90, 255), 0)!!.speedMps)
        assertEquals(71.25, RemoteId.message(location(0x21, 90, 10), 0)!!.speedMps!!, 1e-9)
        // East/west bit adds 180; 181 with it set is INV_DIR (361).
        assertEquals(270.0, RemoteId.message(location(0x22, 90, 0), 0)!!.directionDeg!!, 1e-9)
        assertNull(RemoteId.message(location(0x22, 181, 0), 0)!!.directionDeg)
    }

    @Test fun parrotWifiBeacon() {
        val p = c.classify(Fixtures.ridWifiParrot)!!
        assertEquals(Category.DRONE, p.category)
        assertEquals(setOf("remote-id-wifi-parrot"), p.signatureIds.toSet())
        assertEquals("PI040ABCDEFGHI", p.drone!!.uasId)
        assertEquals(45.5, p.drone!!.lat!!, 1e-7)
    }

    @Test fun djiWifiDroneId() {
        val d = c.classify(Fixtures.djiDroneId)!!
        assertEquals(setOf("dji-droneid-wifi", "dji-wifi"), d.signatureIds.toSet())
        assertEquals("dji-droneid-wifi", d.signatureIds.first())
        val dr = d.drone!!
        assertEquals("0K1CF4R0A20000", dr.uasId); assertEquals("DJI", dr.manufacturer)
        assertEquals(45.5, dr.lat!!, 1e-5); assertEquals(-122.6, dr.lon!!, 1e-5)
        val fp = c.classify(Fixtures.djiFlightPurpose)!!.drone!!
        assertEquals("0K1CF4R0A20000", fp.uasId); assertEquals("Inspection", fp.description)
        // GPS not valid (state 0x0001): serial but no position.
        val noGps = Fixtures.wifi("0A:00:00:00:00:09", ies = listOf(hex("26 37 12 58 62 13 10 02 07 00 01 00 " +
            "30 4B 31 43 46 34 52 30 41 32 30 30 30 30 00 00 17 7F B9 FE 80 2C 79 00")))
        val n = c.classify(noGps)!!.drone!!
        assertEquals("0K1CF4R0A20000", n.uasId); assertNull(n.lat)
    }

    @Test fun droneMakerSignatures() {
        assertEquals(setOf("skydio-wifi"), ids(Fixtures.skydio))
        assertEquals(setOf("tello-ssid"), ids(Fixtures.tello))
        assertEquals(setOf("parrot-anafi-ssid"), ids(Fixtures.anafiUsa))
        // An MA-S (36-bit) prefix: 70:B3:D5:32:5 is BlueMark, 70:B3:D5:32:6 is not.
        assertEquals(setOf("bluemark-wifi"), ids(Fixtures.wifi("70:B3:D5:32:5A:BC")))
        assertEquals(emptySet(), ids(Fixtures.wifi("70:B3:D5:32:6A:BC")))
        assertEquals(emptySet(), ids(Fixtures.wifi("0A:00:00:00:00:06", ssid = "TELLOS-Home")))
        assertEquals(Category.DRONE, c.classify(Fixtures.tello)!!.category)
    }

    @Test fun pipelineKeepsEarlierMessagesFromTheSameDrone() {
        val p = DetectionPipeline(c)
        val addr = "4B:00:00:00:00:07"
        fun rid(sd: ByteArray, t: Long) = Fixtures.ble(addr, sd = mapOf("fffa" to sd), t = t)
        p.onAdvert(rid(Fixtures.ridBasicId.serviceData.getValue("fffa"), 0), null)
        p.onAdvert(rid(Fixtures.ridLocation.serviceData.getValue("fffa"), 100), null)
        p.onAdvert(rid(Fixtures.ridSystem.serviceData.getValue("fffa"), 200), null)
        val d = p.snapshot(300).single().latest.drone!!
        assertEquals("1581F3ABCDEFGH", d.uasId)
        assertEquals(45.5, d.lat!!, 1e-7)
        assertEquals(45.4, d.operatorLat!!, 1e-7)
    }

    @Test fun neverThrowsOnTruncatedDjiOrPacks() {
        repeat(300) { n ->
            val junk = ByteArray(n % 60) { (it * 31 + n).toByte() }
            RemoteId.decode(Fixtures.wifi("0A:00:00:00:00:08", ies = listOf(hex("26 37 12") + junk)))
            RemoteId.decode(Fixtures.wifi("0A:00:00:00:00:08", ies = listOf(hex("26 37 12 58 62 13 11") + junk)))
            RemoteId.decode(Fixtures.wifi("0A:00:00:00:00:08", ies = listOf(hex("26 37 12 58 62 13 10") + junk)))
            RemoteId.decode(Fixtures.ble(sd = mapOf("fffa" to hex("0D 00") + junk)))
        }
    }
}
