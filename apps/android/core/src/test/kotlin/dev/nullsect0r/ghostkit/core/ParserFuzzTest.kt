package dev.nullsect0r.ghostkit.core

import dev.nullsect0r.ghostkit.core.addon.AlertTable
import dev.nullsect0r.ghostkit.core.addon.Esp
import dev.nullsect0r.ghostkit.core.addon.GhostsensorLines
import dev.nullsect0r.ghostkit.core.addon.RadarAlert
import dev.nullsect0r.ghostkit.core.detect.Advert
import dev.nullsect0r.ghostkit.core.detect.Classifier
import dev.nullsect0r.ghostkit.core.detect.RemoteId
import dev.nullsect0r.ghostkit.core.detect.isLocallyAdministered
import dev.nullsect0r.ghostkit.core.sig.SignatureDb
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Property tests: whatever a BLE peripheral (a V1, a ghostsensor ESP32, any advertiser nearby) sends, the parsers
 * return a result or nothing; they never throw, because a throw on a Bluetooth callback thread kills the app.
 * Seeded, so a failure reproduces.
 */
class ParserFuzzTest {
    private val rnd = Random(0x6b17)
    private fun bytes(max: Int) = ByteArray(rnd.nextInt(max + 1)) { rnd.nextInt(256).toByte() }

    /** Random bytes salted with framing bytes so the parser gets past its first checks often. */
    private fun espish(max: Int): ByteArray = ByteArray(rnd.nextInt(max + 1)) {
        when (rnd.nextInt(6)) {
            0 -> Esp.SOF; 1 -> Esp.EOF; 2 -> (0xD0 or rnd.nextInt(16)).toByte(); 3 -> (0xE0 or rnd.nextInt(16)).toByte()
            4 -> rnd.nextInt(4).toByte(); else -> rnd.nextInt(256).toByte()
        }
    }

    @Test fun espParseNeverThrows() {
        val table = AlertTable()
        repeat(50_000) {
            val d = if (it % 2 == 0) bytes(64) else espish(32)
            for (p in Esp.parse(d)) { table.add(p); RadarAlert.parse(p.payload) }
        }
    }

    /** A checksummed packet with length 0 has no room for its checksum: it was a crash (copyOfRange from > to). */
    @Test fun espZeroLengthChecksummedPacketIsSkipped() {
        // 0xAA + 0xD0 + 0xEA + 0x9C = 0x300, so the "checksum" byte (the length, 0) matches.
        assertEquals(emptyList(), Esp.parse(byteArrayOf(Esp.SOF, 0xD0.toByte(), 0xEA.toByte(), 0x9C.toByte(), 0x00, Esp.EOF)))
    }

    @Test fun ghostsensorLinesNeverThrow() {
        val lines = GhostsensorLines()
        val shapes = listOf(
            """{"radio":{}}""", """{"radio":[1]}""", """{"radio":"wifi","mac":{}}""", """{"radio":"wifi","mac":"ZZ:00"}""",
            """{"radio":"wifi","mac":"A","frame":[]}""", """{"radio":"wifi","mac":"AA:BB","rssi":{},"frame":"probe","ie":{}}""",
            """{"radio":"wifi","mac":"","frame":"beacon"}""", """[]""", """"x"""", """{"radio":null}""", "{", "\u0000",
        )
        for (s in shapes) lines.feed((s + "\n").toByteArray(), 0)
        repeat(20_000) {
            val chunk = if (it % 3 == 0) bytes(80) else (shapes.random(rnd).take(rnd.nextInt(40)) + if (rnd.nextBoolean()) "\n" else "").toByteArray()
            lines.feed(chunk, 0)
        }
    }

    @Test fun ghostsensorRejectsNonPrimitiveFields() {
        val l = GhostsensorLines()
        assertEquals(null, l.parse("""{"radio":{},"mac":"AA:BB:CC:DD:EE:FF","frame":"beacon"}""", 0))
        assertEquals(null, l.parse("""{"radio":"wifi","mac":["AA"],"frame":"beacon"}""", 0))
        assertEquals("AA:BB:CC:DD:EE:FF", l.parse("""{"radio":"wifi","mac":"aa:bb:cc:dd:ee:ff","rssi":"x","frame":"beacon"}""", 0)?.address)
    }

    @Test fun locallyAdministeredToleratesJunk() {
        assertFalse(isLocallyAdministered("ZZ:00:00:00:00:00"))
        assertFalse(isLocallyAdministered(""))
        assertTrue(isLocallyAdministered("02:00:00:00:00:00"))
    }

    @Test fun remoteIdAndClassifierNeverThrow() {
        val c = Classifier(SignatureDb.bundled())
        val uuids = listOf("fffa", "fd5a", "feaa", "fcb2", "fe6c", "feed", "fe33", "3100")
        repeat(20_000) {
            val radio = Radio.entries.random(rnd)
            val sd = buildMap { repeat(rnd.nextInt(3)) { put(uuids.random(rnd), if (rnd.nextBoolean()) byteArrayOf(0x0D) + bytes(40) else bytes(40)) } }
            val mfg = buildMap { repeat(rnd.nextInt(3)) { put(listOf(0x004C, 0x0075, 0x04EC, rnd.nextInt(0x10000)).random(rnd), bytes(30)) } }
            val ies = List(rnd.nextInt(3)) { if (rnd.nextBoolean()) byteArrayOf(0xFA.toByte(), 0x0B, 0xBC.toByte(), 0x0D) + bytes(60) else bytes(20) }
            val addr = if (rnd.nextBoolean()) "%02X:11:22:33:44:55".format(rnd.nextInt(256)) else String(bytes(6).map { (it.toInt() and 0x7F).toChar() }.toCharArray())
            val a = Advert(radio, addr, rnd.nextBoolean(), -rnd.nextInt(120), 0, name = String(bytes(12), Charsets.ISO_8859_1),
                serviceData = sd, manufacturerData = mfg, ssid = String(bytes(12), Charsets.ISO_8859_1), vendorIes = ies,
                probeFingerprint = String(bytes(20), Charsets.ISO_8859_1))
            RemoteId.decode(a)
            c.classify(a)
        }
    }
}
