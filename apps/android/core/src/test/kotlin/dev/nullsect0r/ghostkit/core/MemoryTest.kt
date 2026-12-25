package dev.nullsect0r.ghostkit.core

import dev.nullsect0r.blindspot.core.geo.Geo
import dev.nullsect0r.blindspot.core.geo.LatLon
import dev.nullsect0r.ghostkit.core.memory.LearnedSpot
import dev.nullsect0r.ghostkit.core.memory.Pin
import dev.nullsect0r.ghostkit.core.memory.PinKind
import dev.nullsect0r.ghostkit.core.memory.PinRules
import dev.nullsect0r.ghostkit.core.memory.Sighting
import dev.nullsect0r.ghostkit.core.memory.SpotOrigin
import dev.nullsect0r.ghostkit.core.memory.SpotRules
import dev.nullsect0r.ghostkit.core.memory.SpotState
import dev.nullsect0r.ghostkit.core.memory.TripClock
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Pins and learned spots with a time-travel clock (PLAN §10). */
class MemoryTest {
    private val day = 24 * 3_600_000L
    private val t0 = 1_800_000_000_000L
    private val here = LatLon(45.5, -122.6)
    private fun at(m: Double, bearing: Double = 90.0) = Geo.destination(here, bearing, m)
    private fun police(t: Long, pos: LatLon = here) = Sighting(Category.POLICE, "axon-bwcdevice", "Axon", pos, t)

    private class Book { val pins = LinkedHashMap<String, Pin>(); fun add(s: Sighting) = PinRules.apply(pins.values, s).also { pins[it.id] = it } }

    @Test fun day6DetectionResetsDay7PlusAMinuteExpires() {
        val b = Book()
        val p = b.add(police(t0))
        assertEquals(t0 + 7 * day, p.expiresAt)
        val renewed = b.add(police(t0 + 6 * day, at(150.0))) // within the 200 m vehicle radius: same pin
        assertEquals(p.id, renewed.id)
        assertEquals(2, renewed.detectionCount)
        assertFalse(PinRules.isExpired(renewed, t0 + 7 * day + 60_000)) // would have expired without the renewal
        assertFalse(PinRules.isExpired(renewed, t0 + 13 * day - 60_000))
        assertTrue(PinRules.isExpired(renewed, t0 + 13 * day + 60_000)) // day 6 + 7 d + 1 min
    }

    @Test fun anExpiredPinIsNotRenewedBeforeTheCleanupRuns() {
        val b = Book()
        val p = b.add(police(t0))
        // Day 8, before the daily job removed it: a new sighting there starts a new pin, it doesn't revive the old one.
        val later = b.add(police(t0 + 8 * day, at(50.0)))
        assertNotEquals(p.id, later.id)
        assertEquals(1, later.detectionCount)
        assertEquals(t0 + 8 * day, later.firstSeen)
    }

    @Test fun suppressedPassesKeepAnAutoMutedSpotFromDecaying() {
        val s = learn("hikvision", Category.CAMERA, listOf("a", "b", "c"))!!
        val passed = SpotRules.suppressed(s, s.lastPass + 80 * day) // muted, so no pin and no recordPass: still a pass
        assertEquals(1, passed.mutedCount)
        assertFalse(SpotRules.decayed(passed, s.lastPass + 120 * day))
    }

    @Test fun mergeRadiusAndCategory() {
        val b = Book()
        b.add(police(t0)); b.add(police(t0, at(250.0)))
        assertEquals(2, b.pins.size) // beyond 200 m: a second pin
        b.add(Sighting(Category.DRONE, "remote-id-ble", "Drone", here, t0))
        assertEquals(3, b.pins.size) // other category: never merged
        val cam = b.add(Sighting(Category.ALPR, "flock-oui-wifi", "Flock Safety", at(1000.0, 0.0), t0))
        assertEquals(PinKind.FIXED, cam.kind)
        assertEquals(100.0, cam.radiusM)
        assertEquals(cam.id, b.add(Sighting(Category.ALPR, "flock-softap-ssid", "Flock Safety", at(1080.0, 0.0), t0 + day)).id)
        assertNotEquals(cam.id, b.add(Sighting(Category.ALPR, "flock-oui-wifi", "Flock Safety", at(1150.0, 0.0), t0 + day)).id)
    }

    @Test fun confirmedFixedPersists() {
        val b = Book()
        val cam = PinRules.confirm(b.add(Sighting(Category.ALPR, "flock-oui-wifi", "Flock Safety", here, t0)))
        b.pins[cam.id] = cam
        assertNull(cam.expiresAt)
        assertFalse(PinRules.isExpired(cam, t0 + 400 * day))
        val again = b.add(Sighting(Category.ALPR, "flock-oui-wifi", "Flock Safety", here, t0 + 30 * day))
        assertNull(again.expiresAt) // a new detection doesn't put a confirmed camera back on the clock
        val un = PinRules.unconfirm(again, t0 + 31 * day)
        assertEquals(t0 + 38 * day, un.expiresAt)
        // Real on a mobile pin doesn't make it permanent
        assertEquals(t0 + 7 * day, PinRules.confirm(PinRules.apply(emptyList(), police(t0))).expiresAt)
    }

    @Test fun manualMarks() {
        val f = SpotRules.markFalse(emptyList(), "tile", Category.TRACKER, "Tile", here, t0)
        assertEquals(SpotState.MUTED, f.state); assertEquals(SpotOrigin.MANUAL, f.origin)
        assertNotNull(SpotRules.mutedAt(listOf(f), "tile", at(120.0)))
        assertNull(SpotRules.mutedAt(listOf(f), "tile", at(200.0)))         // outside 150 m
        assertNull(SpotRules.mutedAt(listOf(f), "airtag-separated", here))   // a new signal at a muted spot still alerts
        val r = SpotRules.markReal(listOf(f), "tile", Category.TRACKER, "Tile", here, t0)
        assertEquals(f.id, r.id); assertEquals(SpotState.CONFIRMED, r.state)
        assertEquals(1, SpotRules.suppressed(f, f.lastPass).mutedCount)
    }

    private fun learn(key: String, cat: Category, trips: List<String>): LearnedSpot? {
        val spots = LinkedHashMap<String, LearnedSpot>()
        trips.forEachIndexed { i, trip ->
            SpotRules.recordPass(spots.values, key, cat, key, at(i * 20.0), trip, t0 + i * day)?.let { spots[it.id] = it }
        }
        return spots.values.singleOrNull()
    }

    @Test fun autoLearnNeedsThreeDistinctTrips() {
        assertEquals(SpotState.CANDIDATE, learn("hikvision", Category.CAMERA, listOf("a", "a", "a"))!!.state) // 3 passes, 1 trip
        assertEquals(SpotState.CANDIDATE, learn("hikvision", Category.CAMERA, listOf("a", "b"))!!.state)
        val s = learn("hikvision", Category.CAMERA, listOf("a", "b", "a", "c"))!!
        assertEquals(SpotState.MUTED, s.state); assertEquals(SpotOrigin.AUTO, s.origin)
    }

    @Test fun mobilePoliceNeverAutoMutes() {
        assertNull(learn("axon-bwcdevice", Category.POLICE, listOf("a", "b", "c", "d")))
    }

    @Test fun markedRealNeverAutoMutes() {
        var spots = listOf(SpotRules.markReal(emptyList(), "cradlepoint", Category.POLICE, "x", here, t0))
        spots = listOf(SpotRules.markReal(emptyList(), "shotspotter", Category.AUDIO_SENSOR, "x", here, t0))
        var s = spots.single()
        for (trip in listOf("a", "b", "c", "d")) s = SpotRules.recordPass(listOf(s), "shotspotter", Category.AUDIO_SENSOR, "x", here, trip, t0) ?: s
        assertEquals(SpotState.CONFIRMED, s.state)
    }

    @Test fun undoStopsRelearningAndAutoSpotsDecay() {
        var s = learn("hikvision", Category.CAMERA, listOf("a", "b", "c"))!!
        s = SpotRules.undo(s)
        for (trip in listOf("d", "e", "f")) s = SpotRules.recordPass(listOf(s), "hikvision", Category.CAMERA, "x", here, trip, t0) ?: s
        assertEquals(SpotState.DISMISSED, s.state)
        val auto = learn("hikvision", Category.CAMERA, listOf("a", "b", "c"))!!
        assertFalse(SpotRules.decayed(auto, auto.lastPass + 89 * day))
        assertTrue(SpotRules.decayed(auto, auto.lastPass + 91 * day))
        assertFalse(SpotRules.decayed(SpotRules.markFalse(emptyList(), "k", Category.CAMERA, "x", here, t0), t0 + 900 * day))
    }

    @Test fun tripsSplitOnGapsAndModeChanges() {
        val c = TripClock()
        val a = c.at(t0); assertEquals(a, c.at(t0 + 20 * 60_000)); assertEquals(a, c.at(t0 + 45 * 60_000))
        val b = c.at(t0 + 80 * 60_000); assertNotEquals(a, b)
        assertNotEquals(b, c.at(t0 + 81 * 60_000, modeChanged = true))
    }
}
