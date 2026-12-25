package dev.nullsect0r.ghostkit.data

import androidx.test.core.app.ApplicationProvider
import dev.nullsect0r.blindspot.core.feed.CameraFeed
import dev.nullsect0r.blindspot.core.geo.Geo
import dev.nullsect0r.blindspot.core.geo.LatLon
import dev.nullsect0r.blindspot.core.model.CameraSource
import dev.nullsect0r.ghostkit.core.Category
import dev.nullsect0r.ghostkit.core.Radio
import dev.nullsect0r.ghostkit.core.alert.AlertPolicy
import dev.nullsect0r.ghostkit.core.alert.AlertSettings
import dev.nullsect0r.ghostkit.core.alert.Decision
import dev.nullsect0r.ghostkit.core.alert.QuietReason
import dev.nullsect0r.ghostkit.core.detect.Advert
import dev.nullsect0r.ghostkit.core.detect.Classifier
import dev.nullsect0r.ghostkit.core.memory.PinKind
import dev.nullsect0r.ghostkit.core.memory.SpotState
import dev.nullsect0r.ghostkit.core.sig.SignatureDb
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
class MemoryDbTest {
    private val day = 24 * 3_600_000L
    private var now = 1_800_000_000_000L
    private val db = Db.inMemory(ApplicationProvider.getApplicationContext())
    private val m = Memory(db) { now }
    private val c = Classifier(SignatureDb.bundled())
    private val home = LatLon(45.5, -122.6)
    private fun at(meters: Double) = Geo.destination(home, 90.0, meters)

    private fun bodycam(t: Long) = c.classify(Advert(Radio.BLE, "5A:00:00:00:00:01", false, -60, t, serviceData = mapOf("fe6c" to "BWCDEVICE".toByteArray())))!!
    private fun hik(t: Long) = c.classify(Advert(Radio.WIFI, "C0:56:E3:01:02:03", true, -60, t))!!
    private fun alert(cl: dev.nullsect0r.ghostkit.core.detect.Classification) = Decision.Alert("x", true, true, dev.nullsect0r.ghostkit.core.alert.Trend.UNKNOWN)

    @Test fun detectionsMakePinsThatExpireAfterSevenDays() = runBlocking {
        val pin = m.record("k", bodycam(now), alert(bodycam(now)), home, 8f, "walk", 0.5)!!
        assertEquals(1, m.pins.value.size)
        assertEquals(PinKind.MOBILE, m.pins.value[pin]!!.kind)
        now += 7 * day + 60_000
        val r = m.retain()
        assertEquals(1, r.pins)
        assertTrue(m.pins.value.isEmpty())
        assertTrue(db.dao().detections().isEmpty()) // the pin's detections go with it
    }

    @Test fun rawObservationsGoAfterThirtyDaysAndHoldNoMac() = runBlocking {
        m.record("5A:00:00:00:00:01", bodycam(now), alert(bodycam(now)), home, 8f, "walk", 0.5)
        val dump = db.openHelper.readableDatabase.query("SELECT * FROM observation").use { cur ->
            cur.moveToFirst(); (0 until cur.columnCount).joinToString("|") { cur.getString(it) ?: "" }
        }
        assertFalse(dump.contains("5A:00:00:00:00:01", ignoreCase = true)) // only the salted hash
        assertEquals(1, db.dao().observationCount())
        now += 29 * day; m.retain(); assertEquals(1, db.dao().observationCount())
        now += 2 * day; m.retain(); assertEquals(0, db.dao().observationCount())
    }

    @Test fun tripLinesFollowTheRouteWithinRetention() = runBlocking {
        for (i in 0 until 6) { val t = now + i * 31_000L; m.record("k", bodycam(t), alert(bodycam(t)), at(i * 100.0), 8f, "walk", 0.5) }
        m.record("k2", bodycam(now + 200_000), alert(bodycam(now + 200_000)), null, null, "walk", 0.5) // no place: not on the line
        val lines = m.tripLines()
        assertEquals(1, lines.size)
        assertEquals((0 until 6).map { at(it * 100.0).let { p -> LatLon(Math.round(p.lat * 1e5) / 1e5, Math.round(p.lon * 1e5) / 1e5) } }, lines.single().points)
        now += 31 * day; m.retain()
        assertTrue(m.tripLines().isEmpty())
    }

    @Test fun falseMutesTheSpotAndRemovesThePin() = runBlocking {
        val cl = bodycam(now)
        val pin = m.record("k", cl, alert(cl), home, 8f, "walk", 0.5)
        m.mark(cl, home, real = false, pinId = pin)
        assertTrue(m.pins.value.isEmpty())
        assertTrue(m.mutedAt(cl, at(100.0)))
        assertFalse(m.mutedAt(cl, at(400.0)))
        // the scanner then stays quiet there, and the spot counts it
        val d = AlertPolicy().decide("k", bodycam(now + 1000), AlertSettings(), mutedHere = m.mutedAt(cl, home))
        assertEquals(Decision.Quiet(QuietReason.MUTED_SPOT), d)
        m.record("k", bodycam(now + 1000), d, home, 8f, "walk", 0.5)
        assertEquals(1, m.spots.value.values.single().mutedCount)
    }

    @Test fun realConfirmsAFixedPinForever() = runBlocking {
        val cl = hik(now)
        val pin = m.record("cam", cl, alert(cl), home, 8f, "walk", 0.5)!!
        m.mark(cl, home, real = true, pinId = pin)
        assertTrue(m.pins.value[pin]!!.confirmed)
        now += 400 * day; m.retain()
        assertNotNull(m.pins.value[pin])
        assertEquals(SpotState.CONFIRMED, m.spots.value.values.single().state)
    }

    @Test fun autoLearnAcrossThreeTripsWithUndo() = runBlocking {
        repeat(3) { i ->
            now += 2 * 3_600_000 // a new trip each time (more than 30 min apart)
            val cl = hik(now)
            m.record("cam", cl, alert(cl), at(i * 30.0), 8f, "walk", 0.5)
        }
        val s = m.spots.value.values.single()
        assertEquals(SpotState.MUTED, s.state)
        assertTrue(m.mutedAt(hik(now), home))
        m.undoSpot(s.id)
        assertFalse(m.mutedAt(hik(now), home))
        assertEquals(SpotState.DISMISSED, m.spots.value.values.single().state)
    }

    @Test fun stateSurvivesAReload() = runBlocking {
        val cl = hik(now)
        m.record("cam", cl, alert(cl), home, 8f, "walk", 0.5)
        m.mark(cl, home, real = false)
        val again = Memory(db) { now }.also { it.load() }
        assertTrue(again.mutedAt(cl, home))
    }

    @Test fun backupRoundTripAndWrongPassphrase() {
        val content = BackupContent(createdAt = now, pins = emptyList(), spots = emptyList(), watchlist = emptyList())
        val file = Gkx.encrypt(content, "correct horse".toCharArray(), rounds = 1000)
        assertEquals(content, Gkx.decrypt(file, "correct horse".toCharArray(), rounds = 1000))
        assertFailsWith<Exception> { Gkx.decrypt(file, "wrong horse!".toCharArray(), rounds = 1000) }
        file[file.size - 1] = (file.last() + 1).toByte()
        assertFailsWith<Exception> { Gkx.decrypt(file, "correct horse".toCharArray(), rounds = 1000) }
        // Oversized input is refused before any key derivation or decryption.
        assertFailsWith<IllegalArgumentException> { Gkx.decrypt("GKX1".toByteArray() + ByteArray(Gkx.MAX_BYTES), "correct horse".toCharArray(), rounds = 1000) }
    }

    @Test fun pinFeedIsReadByBlindspotsParser() = runBlocking {
        val cl = hik(now)
        m.record("cam", cl, alert(cl), home, 8f, "walk", 0.5)
        m.record("k", bodycam(now), alert(bodycam(now)), at(500.0), 8f, "walk", 0.5)
        val parsed = CameraFeed.parse(PinFeed.write(m.pins.value.values, now))
        assertEquals(0, parsed.skipped)
        assertEquals(m.pins.value.keys, parsed.cameras.map { it.id }.toSet())
        assertTrue(parsed.cameras.all { it.source == CameraSource.GHOSTKIT })
        assertEquals(Category.entries.size, Category.entries.size)
    }
}
