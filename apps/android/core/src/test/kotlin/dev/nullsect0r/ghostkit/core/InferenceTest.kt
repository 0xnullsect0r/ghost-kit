package dev.nullsect0r.ghostkit.core

import dev.nullsect0r.blindspot.core.geo.Geo
import dev.nullsect0r.blindspot.core.geo.LatLon
import dev.nullsect0r.ghostkit.core.detect.Classifier
import dev.nullsect0r.ghostkit.core.detect.FollowerDetector
import dev.nullsect0r.ghostkit.core.detect.PatrolInference
import dev.nullsect0r.ghostkit.core.sig.SignatureDb
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class InferenceTest {
    private val c = Classifier(SignatureDb.bundled())
    private val now = 1_000_000L

    private fun bodycam(t: Long, rssi: Int) = c.classify(Fixtures.ble(sd = mapOf("fe6c" to "BWCDEVICE".toByteArray()), rssi = rssi, t = t))!!
    private fun radio(t: Long, rssi: Int) = c.classify(Fixtures.ble(mfg = mapOf(0x04EC to byteArrayOf(1)), rssi = rssi, t = t))!!
    private fun router(t: Long, rssi: Int) = c.classify(Fixtures.wifi("00:30:44:AA:BB:CC", rssi = rssi, t = t))!!

    @Test fun twoPoliceDevicesTogetherSuggestAPatrolVehicle() {
        val p = PatrolInference().infer(mapOf("cam" to listOf(bodycam(now - 5_000, -60)), "router" to listOf(router(now - 2_000, -65))), now)
        assertNotNull(p)
        assertEquals(setOf("cam", "router"), p.deviceKeys)
        assertTrue(!p.coMoving && p.confidence in 0.6..0.8)
    }

    @Test fun signalsRisingAndFallingTogetherRaiseConfidence() {
        val curve = (0 until 20).map { -90 + (if (it < 10) it * 3 else (20 - it) * 3) }
        val cam = curve.mapIndexed { i, r -> bodycam(now - 20_000 + i * 1000L, r) }
        val rad = curve.mapIndexed { i, r -> radio(now - 20_000 + i * 1000L, r - 4) }
        val p = PatrolInference().infer(mapOf("cam" to cam, "radio" to rad), now)!!
        assertTrue(p.coMoving)
        assertTrue(p.confidence > 0.75)
    }

    @Test fun supportOnlyGearCannotStartIt() {
        assertNull(PatrolInference().infer(mapOf("r1" to listOf(radio(now, -60)), "r2" to listOf(radio(now, -62))), now))
    }

    @Test fun oneDeviceOrStaleSightingsAreNotAPatrol() {
        assertNull(PatrolInference().infer(mapOf("cam" to listOf(bodycam(now, -60))), now))
        assertNull(PatrolInference().infer(mapOf("cam" to listOf(bodycam(now, -60)), "router" to listOf(router(now - 120_000, -60))), now))
    }

    private val home = LatLon(45.5, -122.6)
    private fun along(m: Double) = Geo.destination(home, 90.0, m)

    @Test fun aTrackerThatTravelsWithYouIsFollowing() {
        val f = FollowerDetector()
        // Every minute for 12 minutes while driving east at ~400 m/min.
        for (i in 0..12) f.observe("tag-1", "airtag-separated", along(i * 400.0), now + i * 60_000L)
        val alerts = f.evaluate(now + 12 * 60_000L)
        val a = alerts.single()
        assertEquals("tag-1", a.identity)
        assertTrue(a.maxDistanceM > 4000)
        assertTrue(a.lastSeenMs - a.firstSeenMs <= 15 * 60_000) // acceptance: within 15 min of co-travel
    }

    @Test fun aTrackerThatStaysPutIsNot() {
        val f = FollowerDetector()
        for (i in 0..30) f.observe("neighbour", "tile", along((i % 3) * 20.0), now + i * 60_000L)
        assertTrue(f.evaluate(now + 30 * 60_000L).isEmpty())
    }

    @Test fun threePlacesCountEvenWithoutDistance() {
        val f = FollowerDetector()
        val places = listOf(0.0, 400.0, 800.0, 400.0, 0.0) // shop, cafe, park... all within 1 km
        places.forEachIndexed { i, m -> f.observe("t", "tile", along(m), now + i * 3 * 60_000L) }
        assertEquals(3, f.evaluate(now + 12 * 60_000L).single().places)
    }

    @Test fun shortCoTravelIsNotEnough() {
        val f = FollowerDetector()
        for (i in 0..5) f.observe("bus-rider", "tile", along(i * 500.0), now + i * 60_000L)
        assertTrue(f.evaluate(now + 5 * 60_000L).isEmpty())
    }

    @Test fun rotatingAddressesAreLinkedByTheirPayloadWindow() {
        val f = FollowerDetector()
        // The same Find Hub tag under three addresses, each rotation 10 s after the last sighting.
        var t = now
        for ((k, id) in listOf("a1", "a2", "a3").withIndex()) {
            repeat(5) { j -> f.observe(id, "google-fmdn", along((k * 5 + j) * 300.0), t); t += 60_000 }
            t = t - 60_000 + 10_000
        }
        val a = f.evaluate(t).single()
        assertEquals("a1", a.identity)
        assertEquals(15, a.sightings)
    }

    @Test fun twoTrackersAtOnceAreNotMerged() {
        val f = FollowerDetector()
        f.observe("x", "tile", home, now)
        f.observe("y", "tile", home, now + 200) // still talking: not a rotation
        for (i in 1..12) { f.observe("x", "tile", along(i * 400.0), now + i * 60_000L) }
        assertEquals(listOf("x"), f.evaluate(now + 12 * 60_000L).map { it.identity })
    }

    @Test fun oldTracksAreForgotten() {
        val f = FollowerDetector()
        for (i in 0..12) f.observe("t", "tile", along(i * 400.0), now + i * 60_000L)
        assertTrue(f.evaluate(now + 3 * 3_600_000L).isEmpty())
    }
}
