package dev.nullsect0r.ghostkit.core

import dev.nullsect0r.ghostkit.core.scan.BleStartGate
import dev.nullsect0r.ghostkit.core.scan.DriveGrace
import dev.nullsect0r.ghostkit.core.scan.LocationPlan
import dev.nullsect0r.ghostkit.core.scan.ScanMode
import dev.nullsect0r.ghostkit.core.scan.ScanPolicy
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Battery behaviour of the scan scheduling (PLAN §8, §10 battery, §11 Walk ≤ ~4%/h). */
class ScanSchedulingTest {
    private val on = ScanPolicy.of(ScanMode.WALK, screenOn = true)
    private val off = ScanPolicy.of(ScanMode.WALK, screenOn = false)

    /** Starts [gate] on whatever it hands back, like BleSource does. */
    private fun BleStartGate.apply(p: ScanPolicy, t: Long): ScanPolicy? = request(p, t)?.also { started(it) }

    @Test fun bleNeverStartsMoreThanFourTimesIn30sHoweverOftenTheScreenFlips() {
        val g = BleStartGate()
        var starts = 0
        for (i in 0 until 40) { // the screen flipping every 250 ms for 10 s
            if (g.apply(if (i % 2 == 0) on else off, i * 250L) != null) starts++
            if (g.retry(i * 250L)?.also { g.started(it) } != null) starts++
        }
        assertEquals(4, starts)
        assertTrue(g.pending != null || g.running != null)
    }

    @Test fun samePolicyAgainDoesNotRestartTheScan() {
        val g = BleStartGate()
        assertEquals(on, g.apply(on, 0))
        assertNull(g.apply(on, 1_000))
        assertNull(g.apply(on, 2_000))
        assertEquals(on, g.running)
    }

    @Test fun aHeldBackChangeIsDroppedWhenThePolicyGoesBack() {
        val g = BleStartGate()
        g.apply(on, 0); g.apply(off, 1); g.apply(on, 2); g.apply(off, 3) // 4 starts: budget spent, `off` running
        assertNull(g.apply(on, 4)) // screen on: held back
        assertEquals(on, g.pending)
        assertNull(g.apply(off, 5)) // screen off again before the retry: nothing to do
        assertNull(g.pending)
        assertNull(g.retry(31_000)) // so the stale screen-on policy (unfiltered, suspended screen-off) never starts
        assertEquals(off, g.running)
    }

    @Test fun aHeldBackChangeStartsOnceTheBudgetAllows() {
        val g = BleStartGate()
        g.apply(on, 0); g.apply(off, 1); g.apply(on, 2); g.apply(off, 3)
        assertNull(g.apply(on, 4))
        assertNull(g.retry(10_000))
        assertEquals(on, g.retry(30_000))
    }

    @Test fun aFailedStartIsRetriedWithinTheBudget() {
        val g = BleStartGate()
        val p = g.request(on, 0)!!
        g.failed(p)
        assertNull(g.running)
        assertEquals(on, g.retry(1_000)?.also { g.started(it) })
        assertEquals(on, g.running)
        g.stopped()
        assertNull(g.running); assertNull(g.pending)
    }

    @Test fun walkLocationUsesTheNetworkProviderNotGps() {
        val walk = LocationPlan.of(ScanMode.WALK, networkAvailable = true)
        assertEquals(listOf(LocationPlan.NETWORK), walk.providers)
        assertTrue(walk.intervalMs >= 30_000)
        // Without a network provider (some Google-free ROMs): GPS, slow enough for the chip to sleep between fixes.
        val noNlp = LocationPlan.of(ScanMode.WALK, networkAvailable = false)
        assertEquals(listOf(LocationPlan.GPS), noNlp.providers)
        assertTrue(noNlp.intervalMs >= 60_000)
        assertFalse(LocationPlan.GPS in LocationPlan.of(ScanMode.LOW_POWER, true).providers)
        assertFalse(LocationPlan.GPS in LocationPlan.of(ScanMode.LOW_POWER, false).providers)
        assertEquals(LocationPlan.GPS, LocationPlan.of(ScanMode.DRIVE, true).providers.first())
    }

    @Test fun driveGraceIsFiveRealMinutes() {
        val d = DriveGrace(5 * 60_000)
        assertFalse(d.active(0))
        d.on("car")
        assertTrue(d.active(1_000))
        d.off("car", 10_000)
        assertTrue(d.active(10_000 + 4 * 60_000))
        assertFalse(d.active(10_000 + 5 * 60_000)) // measured on the clock that counts sleep
        d.on("car")
        assertTrue(d.active(10_000 + 6 * 60_000))
        assertNull(d.offAtMs)
    }

    @Test fun driveGraceWaitsForEveryReason() {
        val d = DriveGrace(60_000)
        d.on("car"); d.on("blindspot")
        d.off("car", 0)
        assertNull(d.offAtMs)
        assertTrue(d.active(10 * 60_000))
        d.off("blindspot", 10 * 60_000)
        assertTrue(d.active(10 * 60_000 + 59_999))
        assertFalse(d.active(11 * 60_000))
    }

    @Test fun aDisconnectWithoutAConnectDoesNotTurnDriveOn() {
        val d = DriveGrace(60_000)
        d.off("car", 0) // e.g. the car disconnects right after the app restarted
        assertFalse(d.active(1))
        assertNull(d.offAtMs)
    }
}
