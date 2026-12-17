package dev.nullsect0r.ghostkit.core

import dev.nullsect0r.ghostkit.core.addon.AlertTable
import dev.nullsect0r.ghostkit.core.addon.Arrow
import dev.nullsect0r.ghostkit.core.addon.Band
import dev.nullsect0r.ghostkit.core.addon.Esp
import dev.nullsect0r.ghostkit.core.addon.GhostsensorLines
import dev.nullsect0r.ghostkit.core.detect.Classifier
import dev.nullsect0r.ghostkit.core.sig.SignatureDb
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AddOnTest {
    /** A respAlertData packet from a V1 with checksums: [ic, fMSB, fLSB, front, rear, band|arrow, aux]. */
    private fun alertPacket(vararg rec: Int): ByteArray {
        val payload = rec.map { it.toByte() }.toByteArray()
        val head = byteArrayOf(Esp.SOF, 0xD6.toByte(), 0xEA.toByte(), Esp.RESP_ALERT_DATA.toByte(), (payload.size + 1).toByte()) + payload
        return head + head.fold(0) { a, b -> a + b }.toByte() + Esp.EOF
    }

    @Test fun requestFramingHasChecksumAndEof() {
        val r = Esp.request(Esp.REQ_START_ALERT_DATA)
        assertEquals(listOf(0xAA, 0xDA, 0xE6, 0x41, 0x01), r.take(5).map { it.toInt() and 0xFF })
        assertEquals(Esp.EOF, r.last())
        assertEquals(r.dropLast(2).fold(0) { a, b -> a + b }.toByte(), r[r.size - 2])
        assertEquals(6, Esp.request(Esp.REQ_START_ALERT_DATA, Esp.V1_NO_CHECKSUM).size)
    }

    @Test fun alertTableAssembly() {
        val t = AlertTable()
        // Two alerts: Ka 34.700 GHz front, priority; K 24.150 GHz rear.
        val p1 = Esp.parse(alertPacket(0x12, 0x87, 0x8C, 0xC0, 0x10, 0x22, 0x80)).single()
        val p2 = Esp.parse(alertPacket(0x22, 0x5E, 0x56, 0x05, 0x90, 0x84, 0x00)).single()
        assertNull(t.add(p1))
        val table = t.add(p2)!!
        assertEquals(2, table.size)
        val ka = table[0]
        assertEquals(Band.KA, ka.band); assertEquals(34700, ka.frequencyMhz); assertEquals(Arrow.FRONT, ka.arrow); assertTrue(ka.priority)
        assertEquals("Ka 34.700 GHz", ka.label)
        assertEquals(Band.K, table[1].band); assertEquals(Arrow.REAR, table[1].arrow); assertEquals(24150, table[1].frequencyMhz)
        assertEquals(emptyList(), t.add(Esp.parse(alertPacket(0x00, 0, 0, 0, 0, 0, 0)).single()))
    }

    @Test fun badChecksumAndJunkAreSkipped() {
        val good = alertPacket(0x11, 0, 0, 0, 0, 0x21, 0)
        val bad = good.copyOf().also { it[it.size - 2] = (it[it.size - 2] + 1).toByte() }
        assertEquals(1, Esp.parse(byteArrayOf(1, 2, 3) + bad + good + byteArrayOf(0xAA.toByte())).size)
        assertEquals(Band.LASER, Esp.parse(good).single().let { dev.nullsect0r.ghostkit.core.addon.RadarAlert.parse(it.payload)!!.band })
    }

    @Test fun ghostsensorProbeLinesHitTheFlockSignature() {
        val c = Classifier(SignatureDb.bundled())
        val lines = GhostsensorLines()
        val line = """{"radio":"wifi","frame":"probe","mac":"70:c9:4e:01:02:03","ssid":null,"ie":"2,12,127,221:506f9a16030103,45,191","rssi":-61,"chan":6}""" + "\n"
        // Split across two BLE notifications.
        assertTrue(lines.feed(line.substring(0, 40).toByteArray(), 0).isEmpty())
        val a = lines.feed(line.substring(40).toByteArray(), 0).single()
        assertEquals(Radio.ESP32, a.radio)
        assertEquals(Category.ALPR, c.classify(a)!!.category)
        val beacon = lines.feed("""{"radio":"wifi","frame":"beacon","mac":"b4:1e:52:00:00:09","ssid":"Flock-ABC123","rssi":-70,"chan":1}""".plus("\n").toByteArray(), 0).single()
        assertEquals(Radio.WIFI, beacon.radio)
        assertEquals(setOf("flock-oui-wifi", "flock-softap-ssid"), c.classify(beacon)!!.signatureIds.toSet())
        assertTrue(lines.feed("garbage\n{\"radio\":\"ble\"}\n".toByteArray(), 0).isEmpty())
    }
}
