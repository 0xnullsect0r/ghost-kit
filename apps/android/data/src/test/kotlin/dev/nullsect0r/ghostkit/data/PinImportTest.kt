package dev.nullsect0r.ghostkit.data

import androidx.test.core.app.ApplicationProvider
import dev.nullsect0r.blindspot.core.geo.Geo
import dev.nullsect0r.blindspot.core.geo.LatLon
import dev.nullsect0r.ghostkit.core.Category
import dev.nullsect0r.ghostkit.core.memory.Pin
import dev.nullsect0r.ghostkit.core.memory.PinKind
import dev.nullsect0r.ghostkit.core.memory.PinRules
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Importing a friend's pin file or QR text (PLAN §7): strict parsing, caps, and a merge that never overrides the user. */
@RunWith(RobolectricTestRunner::class)
class PinImportTest {
    private val day = 24 * 3_600_000L
    private var now = 1_800_000_000_000L
    private val db = Db.inMemory(ApplicationProvider.getApplicationContext())
    private val m = Memory(db) { now }
    private val home = LatLon(45.5, -122.6)
    private fun at(meters: Double) = Geo.destination(home, 90.0, meters)

    private fun pin(c: Category, pos: LatLon, lastSeen: Long, confirmed: Boolean = false) = Pin(
        id = "gk:" + java.util.UUID.randomUUID(), category = c, kind = PinRules.kindFor(c), lat = pos.lat, lon = pos.lon,
        radiusM = PinRules.radiusFor(c), firstSeen = lastSeen, lastSeen = lastSeen,
        expiresAt = if (confirmed) null else lastSeen + PinRules.TTL_MS, confirmed = confirmed, vendor = "Axon",
    )

    @Test fun goodFileRoundTripsAndKeepsItsOwnClock() = runBlocking {
        val theirs = listOf(pin(Category.POLICE, home, now - 2 * day), pin(Category.ALPR, at(800.0), now - day, confirmed = true))
        val read = PinShare.read(PinFeed.write(theirs, now), now)
        assertEquals(0, read.skipped)
        assertEquals(2, read.pins.size)
        val r = m.importShared(read.pins)
        assertEquals(Memory.ImportReport(2, 0, 0), r)
        val mine = m.pins.value.values
        assertTrue(mine.all { it.shared && !it.confirmed })
        val police = mine.single { it.category == Category.POLICE }
        assertEquals(now - 2 * day + PinRules.TTL_MS, police.expiresAt)
        assertEquals("Axon", police.vendor)
        assertEquals(PinKind.FIXED, mine.single { it.category == Category.ALPR }.kind)
        // a confirmed camera on their phone is just a 7-day sighting on ours
        assertEquals(now - day + PinRules.TTL_MS, mine.single { it.category == Category.ALPR }.expiresAt)
        now += 5 * day + 60_000; m.retain(); assertEquals(1, m.pins.value.size)
    }

    @Test fun malformedFilesAreRefusedAndBadFeaturesSkipped() {
        assertFailsWith<PinImportException> { PinShare.read("not json at all", now) }
        assertFailsWith<PinImportException> { PinShare.read("""{"type":"Feature"}""", now) }
        assertFailsWith<PinImportException> { PinShare.read("""[1,2,3]""", now) }
        assertFailsWith<PinImportException> { PinShare.read("GK1:abc;p,1,2,3", now) }
        assertFailsWith<PinImportException> { PinShare.read(byteArrayOf(0xC3.toByte(), 0x28), now) }
        fun f(props: String, coords: String = "[-122.6,45.5]") =
            """{"type":"Feature","geometry":{"type":"Point","coordinates":$coords},"properties":{$props}}"""
        val ok = """"category":"police","last_seen":${now - day}"""
        val text = """{"type":"FeatureCollection","features":[
            ${f(ok)},
            ${f(""""category":"unicorn","last_seen":${now - day}""")},
            ${f(""""category":"police"""")},
            ${f(""""category":"police","last_seen":"yesterday"""")},
            ${f(""""category":"police","last_seen":${now + 30 * day}""")},
            ${f(ok, "[-122.6,95.0]")},
            ${f(ok, "[\"a\",\"b\"]")},
            {"type":"Feature","geometry":{"type":"LineString","coordinates":[[0,0],[1,1]]},"properties":{$ok}},
            42
        ]}"""
        val r = PinShare.read(text, now)
        assertEquals(1, r.pins.size)
        assertEquals(8, r.skipped)
    }

    @Test fun oversizedFilesAreRefused() {
        assertFailsWith<PinImportException> { PinShare.read(ByteArray(PinShare.MAX_BYTES + 1) { ' '.code.toByte() }, now) }
        val many = (0..PinShare.MAX_PINS).map { pin(Category.POLICE, at(it * 500.0), now) }
        assertFailsWith<PinImportException> { PinShare.read(PinShare.compact(many, now, Int.MAX_VALUE).first, now) }
        val tooManyFeatures = """{"type":"FeatureCollection","features":[${(0..PinShare.MAX_PINS).joinToString(",") { "{}" }}]}"""
        assertFailsWith<PinImportException> { PinShare.read(tooManyFeatures, now) }
    }

    @Test fun duplicatesExpiredAndTheUsersMarksAreLeftAlone() = runBlocking {
        val mine = pin(Category.ALPR, home, now - day, confirmed = true)
        m.restore(BackupContent(createdAt = now, pins = listOf(mine), spots = emptyList(), watchlist = emptyList()))
        // the user marked a drone False 2 km east: a muted spot
        val falsePin = pin(Category.DRONE, at(2000.0), now - day).copy(signatureIds = setOf("dji"))
        m.restore(BackupContent(createdAt = now, pins = listOf(falsePin), spots = emptyList(), watchlist = emptyList()))
        m.markPin(falsePin, real = false)
        val incoming = listOf(
            pin(Category.ALPR, at(40.0), now - 3 * day),           // the user's own camera: duplicate
            pin(Category.DRONE, at(2010.0), now - day),            // where the user said False
            pin(Category.POLICE, at(5000.0), now - 8 * day),       // expired
            pin(Category.POLICE, at(9000.0), now - day),           // new
            pin(Category.POLICE, at(9050.0), now - day),           // repeats the one above in the same file
            pin(Category.TRACKER, at(40.0), now - day),            // same place, different category: new
        )
        val r = m.importShared(PinShare.read(PinFeed.write(incoming, now), now).pins)
        assertEquals(Memory.ImportReport(added = 2, duplicates = 3, expired = 1), r)
        val kept = m.pins.value[mine.id]!!
        assertTrue(kept.confirmed); assertEquals(null, kept.expiresAt); assertFalse(kept.shared)
        assertTrue(m.pins.value.values.none { it.category == Category.DRONE })
        // importing the same file again adds nothing
        assertEquals(0, m.importShared(PinShare.read(PinFeed.write(incoming, now), now).pins).added)
    }

    @Test fun qrTextHoldsTheNewestThatFitAndReadsBack() = runBlocking {
        val pins = (0 until 60).map { pin(Category.entries[it % Category.entries.size], at(it * 1000.0), now - it * 3_600_000L) }
        val (text, n) = PinShare.compact(pins, now)
        assertTrue(text.length <= PinShare.QR_MAX_CHARS)
        assertTrue(n in 10 until 60)
        val read = PinShare.read(text, now)
        assertEquals(n, read.pins.size)
        assertEquals(0, read.skipped)
        // newest first; position to about a metre; time to the minute
        pins.take(n).zip(read.pins).forEach { (a, b) ->
            assertEquals(a.category, b.category)
            assertTrue(Geo.distance(a.pos, b.pos) < 2.0)
            assertTrue(kotlin.math.abs(a.lastSeen - b.lastSeen) < 61_000)
        }
        assertEquals(n, m.importShared(read.pins).added)
    }

    @Test fun qrTimesThatOverflowAreSkippedNotWrappedIntoFreshPins() {
        val gen = now / 1000
        // 307445734561826 minutes is ~585 million years; times 60,000 ms it wraps a Long to +8,384 ms.
        val wrapAgo = PinShare.read("GK1:$gen;p,45.5,-122.6,307445734561826", now)
        assertEquals(0, wrapAgo.pins.size)
        assertEquals(1, wrapAgo.skipped)
        // A header that wraps seconds -> ms, or one centuries ahead: refused like any bad header.
        assertFailsWith<PinImportException> { PinShare.read("GK1:9223372036854776;p,45.5,-122.6,0", now) }
        assertFailsWith<PinImportException> { PinShare.read("GK1:9223372036854775;p,45.5,-122.6,0", now) }
    }
}
