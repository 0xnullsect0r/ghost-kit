package dev.nullsect0r.ghostkit.core

import dev.nullsect0r.blindspot.core.geo.Geo
import dev.nullsect0r.blindspot.core.geo.LatLon
import dev.nullsect0r.ghostkit.core.memory.TripLines
import dev.nullsect0r.ghostkit.core.memory.TripPoint
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TripLinesTest {
    private val home = LatLon(45.5, -122.6)
    private fun at(m: Double) = Geo.destination(home, 90.0, m)

    @Test fun groupsByTripInTimeOrder() {
        val pts = listOf(
            TripPoint("b", 30, at(200.0)), TripPoint("a", 20, at(100.0)), TripPoint("a", 10, at(0.0)),
            TripPoint("b", 20, at(0.0)), TripPoint("a", 30, at(200.0)),
        )
        val lines = TripLines.build(pts).associateBy { it.tripId }
        assertEquals(listOf(at(0.0), at(100.0), at(200.0)), lines.getValue("a").points)
        assertEquals(listOf(at(0.0), at(200.0)), lines.getValue("b").points)
    }

    @Test fun dropsRepeatsAndSinglePointTrips() {
        // Ten devices heard at the same place, then a short hop: one point, plus the final position.
        val pts = (0 until 10).map { TripPoint("a", it.toLong(), home) } + TripPoint("a", 20, at(5.0)) + TripPoint("a", 30, at(60.0)) +
            (0 until 5).map { TripPoint("parked", it.toLong(), home) }
        val lines = TripLines.build(pts)
        assertEquals(1, lines.size)
        assertEquals(listOf(home, at(60.0)), lines.single().points)
    }

    @Test fun thinsLongTripsKeepingTheEnds() {
        val pts = (0 until 5_000).map { TripPoint("long", it.toLong(), at(it * 20.0)) }
        val line = TripLines.build(pts, maxPoints = 100).single().points
        assertEquals(100, line.size)
        assertEquals(at(0.0), line.first())
        assertEquals(at(4_999 * 20.0), line.last())
        assertTrue(line.zipWithNext().all { (a, b) -> Geo.distance(a, b) > 0 })
    }

    @Test fun thinLeavesShortListsAlone() {
        assertEquals(listOf(1, 2, 3), TripLines.thin(listOf(1, 2, 3), 10))
        assertEquals(listOf(0, 5, 10), TripLines.thin((0..10).toList(), 3))
    }
}
