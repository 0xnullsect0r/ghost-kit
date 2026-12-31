package dev.nullsect0r.ghostkit.core

import dev.nullsect0r.blindspot.core.geo.Geo
import dev.nullsect0r.blindspot.core.geo.LatLon
import dev.nullsect0r.ghostkit.core.alert.AlertGate
import dev.nullsect0r.ghostkit.core.alert.AlertPolicy
import dev.nullsect0r.ghostkit.core.alert.CategoryMode
import dev.nullsect0r.ghostkit.core.alert.AlertSettings
import dev.nullsect0r.ghostkit.core.alert.CategoryAlert
import dev.nullsect0r.ghostkit.core.alert.Decision
import dev.nullsect0r.ghostkit.core.alert.QuietReason
import dev.nullsect0r.ghostkit.core.alert.Trend
import dev.nullsect0r.ghostkit.core.alert.WatchlistEntry
import dev.nullsect0r.ghostkit.core.detect.Classifier
import dev.nullsect0r.ghostkit.core.detect.DetectionPipeline
import dev.nullsect0r.ghostkit.core.detect.LiveList
import dev.nullsect0r.ghostkit.core.detect.PipelineEvent
import dev.nullsect0r.ghostkit.core.scan.BleScan
import dev.nullsect0r.ghostkit.core.scan.RateBudget
import dev.nullsect0r.ghostkit.core.scan.ScanMode
import dev.nullsect0r.ghostkit.core.scan.ScanPolicy
import dev.nullsect0r.ghostkit.core.sig.SignatureDb
import dev.nullsect0r.ghostkit.core.detect.Advert
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AlertAndScanTest {
    private val c = Classifier(SignatureDb.bundled())
    private fun cam(t: Long, rssi: Int = -70) = c.classify(Fixtures.ble("5A:00:00:00:00:01", sd = mapOf("fe6c" to "BWCDEVICE".toByteArray()), rssi = rssi, t = t))!!

    @Test fun alertsThenCoolsDown() {
        val p = AlertPolicy()
        assertIs<Decision.Alert>(p.decide("k", cam(0), AlertSettings()))
        assertEquals(Decision.Quiet(QuietReason.COOLDOWN), p.decide("k", cam(60_000), AlertSettings()))
        assertIs<Decision.Alert>(p.decide("k", cam(11 * 60_000), AlertSettings()))
    }

    @Test fun categorySwitchConfidenceFloorAndSupportOnly() {
        val off = AlertSettings(categories = Category.entries.associateWith { CategoryAlert(false) })
        assertEquals(Decision.Quiet(QuietReason.CATEGORY_OFF), AlertPolicy().decide("k", cam(0), off))
        val router = c.classify(Fixtures.cradlepoint)!!
        assertEquals(Decision.Quiet(QuietReason.NOT_ALERTABLE), AlertPolicy().decide("r", router, AlertSettings()))
        val weak = c.classify(Fixtures.wifi("00:1C:3F:00:00:01"))!!.copy(confidence = 0.4) // alertable, but below the floor
        assertEquals(Decision.Quiet(QuietReason.LOW_CONFIDENCE), AlertPolicy().decide("w", weak, AlertSettings()))
        val radio = c.classify(Fixtures.motorolaRadio)!!
        assertEquals(Decision.Quiet(QuietReason.NOT_ALERTABLE), AlertPolicy().decide("m", radio, AlertSettings()))
        assertEquals(Decision.Quiet(QuietReason.MUTED_SPOT), AlertPolicy().decide("k", cam(0), AlertSettings(), mutedHere = true))
    }

    @Test fun watchlistIgnoreAndAlwaysAlert() {
        val mine = WatchlistEntry("1", "My AirTag", WatchlistEntry.Matcher(address = "D1:22:33:44:55:66"), WatchlistEntry.Action.IGNORE)
        val tag = c.classify(Fixtures.airTag)!!
        assertEquals(Decision.Quiet(QuietReason.WATCHLIST_IGNORED), AlertPolicy().decide("t", tag, AlertSettings(), listOf(mine)))
        val van = WatchlistEntry("2", "That van", WatchlistEntry.Matcher(signatureId = "motorola-solutions-ble"), WatchlistEntry.Action.ALWAYS_ALERT)
        val d = AlertPolicy().decide("m", c.classify(Fixtures.motorolaRadio)!!, AlertSettings(), listOf(van))
        assertIs<Decision.Alert>(d)
        assertTrue(d.reason.startsWith("On your watchlist (That van)"))
        assertFalse(WatchlistEntry.Matcher().matches(tag)) // an empty matcher matches nothing
    }

    @Test fun rssiTrendGettingCloser() {
        val p = AlertPolicy(cooldownMs = { 0 })
        var last: Decision? = null
        for (i in 0 until 8) last = p.decide("k", cam(i * 1000L, -90 + i * 3), AlertSettings())
        assertEquals(Trend.CLOSER, (last as Decision.Alert).trend)
    }

    /** Feeds one reading every 2 s from [start] ms on; returns every decision after the first. */
    private fun feed(p: AlertPolicy, rssis: List<Int>, start: Long = 0, s: AlertSettings = AlertSettings()) =
        rssis.mapIndexed { i, r -> p.decide("k", cam(start + i * 2_000L, r), s) }

    @Test fun closerReAlertsOnceInsideTheCooldown() {
        val p = AlertPolicy()
        val ds = feed(p, listOf(-88, -88, -87, -88, -85, -83, -80, -78, -76, -74, -72, -70, -68, -66))
        assertIs<Decision.Alert>(ds.first())
        val closer = ds.drop(1).filterIsInstance<Decision.Alert>()
        assertEquals(1, closer.size) // one "getting closer" alert, however much closer it keeps getting
        assertTrue(closer.single().closer)
        assertEquals(Trend.CLOSER, closer.single().trend)
        assertTrue(closer.single().reason.startsWith("Getting closer"))
        // Still closing in a minute later: still the cooldown.
        assertTrue(feed(p, listOf(-62, -60, -58, -56, -54, -52), start = 60_000).all { it == Decision.Quiet(QuietReason.COOLDOWN) })
        // After the cooldown a normal alert, and the closer allowance is back.
        val after = feed(p, listOf(-90, -90, -90, -90, -88, -84, -80, -76, -72, -70), start = 11 * 60_000L)
        assertIs<Decision.Alert>(after.first())
        assertFalse((after.first() as Decision.Alert).closer)
        assertEquals(1, after.drop(1).count { it is Decision.Alert && it.closer })
    }

    @Test fun noCloserAlertOnNoiseFlatOrReceding() {
        fun quietAfterFirst(rssis: List<Int>) {
            val ds = feed(AlertPolicy(), rssis)
            assertIs<Decision.Alert>(ds.first())
            assertTrue(ds.drop(1).all { it == Decision.Quiet(QuietReason.COOLDOWN) }, "re-alerted on $rssis")
        }
        quietAfterFirst(List(14) { -75 }) // flat
        quietAfterFirst(List(14) { i -> if (i % 2 == 0) -80 else -71 }) // noisy but not approaching
        quietAfterFirst(listOf(-84, -86, -85, -84, -86, -85, -84, -86, -85, -62, -85, -84, -86)) // one strong packet
        quietAfterFirst(List(14) { i -> -60 - i * 2 }) // moving away
    }

    @Test fun oneWeakFirstPacketIsNotAnApproach() {
        // The first packet of a parked device came in weak (edge of range, a body in the way); then steady readings.
        // The alert baseline must not be that one packet, or the next few seconds look like 15 dB of "getting closer".
        listOf(-95, -92).forEach { first ->
            val ds = feed(AlertPolicy(), listOf(first) + List(13) { -80 })
            assertIs<Decision.Alert>(ds.first())
            assertTrue(ds.drop(1).all { it == Decision.Quiet(QuietReason.COOLDOWN) }, "re-alerted after a weak $first")
        }
    }

    @Test fun closerAlertCanBeTurnedOff() {
        val off = AlertSettings(alertWhenCloser = false)
        val ds = feed(AlertPolicy(), listOf(-88, -88, -87, -88, -85, -83, -80, -78, -76, -74, -72, -70, -68, -66), s = off)
        assertIs<Decision.Alert>(ds.first())
        assertTrue(ds.drop(1).all { it == Decision.Quiet(QuietReason.COOLDOWN) })
    }

    @Test fun scanPolicies() {
        val walkOff = ScanPolicy.of(ScanMode.WALK, screenOn = false)
        assertFalse(walkOff.bleUnfiltered) // unfiltered scans are suspended screen-off anyway
        assertNull(walkOff.wifiIntervalMs)
        assertFalse(walkOff.wifiAware)
        assertTrue(ScanPolicy.of(ScanMode.WALK, screenOn = true).wifiAware)
        assertFalse(ScanPolicy.of(ScanMode.LOW_POWER, screenOn = true).wifiAware)
        val drive = ScanPolicy.of(ScanMode.DRIVE, screenOn = false)
        assertEquals(BleScan.LOW_LATENCY, drive.ble)
        assertEquals(30_000L, drive.wifiIntervalMs)
        assertTrue(drive.btClassicIntervalMs != null && drive.addOns && drive.wifiAware)
        assertEquals(drive, ScanPolicy.of(ScanMode.LOW_POWER, screenOn = false, alwaysOnFull = true))
        assertEquals(BleScan.OPPORTUNISTIC, ScanPolicy.of(ScanMode.LOW_POWER, screenOn = false).ble)
    }

    @Test fun budgetsStayUnderAndroidsLimits() {
        val w = RateBudget.wifi()
        assertEquals(listOf(true, true, true, true, false), (0 until 5).map { w.tryAcquire(it * 1000L) })
        assertTrue(w.tryAcquire(120_000))
        val b = RateBudget.bleStarts()
        assertEquals(4, (0 until 10).count { b.tryAcquire(it * 100L) })
    }

    @Test fun pipelineSortsAndDecides() {
        val p = DetectionPipeline(c)
        val here = LatLon(45.5, -122.6)
        p.onAdvert(Fixtures.cradlepoint, here)
        val ev = p.onAdvert(Fixtures.ble("5A:00:00:00:00:01", sd = mapOf("fe6c" to "BWCDEVICE".toByteArray()), t = 1000), here)
        assertIs<Decision.Alert>((ev.first() as PipelineEvent.Detected).decision)
        assertTrue(ev.any { it is PipelineEvent.Patrol }) // a body camera next to a fleet router
        p.onAdvert(Fixtures.homeRouter, here)
        assertEquals(1, p.unmatched)
        val live = p.snapshot(2000)
        assertEquals(listOf("5A:00:00:00:00:01", "00:30:44:AA:BB:CC"), live.map { it.key })
        assertTrue(p.snapshot(10 * 60_000).isEmpty()) // pruned after 5 minutes
    }

    @Test fun pipelineRaisesAFollowerAlertOnce() {
        val p = DetectionPipeline(c)
        val home = LatLon(45.5, -122.6)
        val follows = (0..14).flatMap { i ->
            val t = i * 60_000L
            p.onAdvert(Fixtures.ble("D1:22:33:44:55:66", mfg = Fixtures.airTag.manufacturerData, t = t), Geo.destination(home, 90.0, i * 400.0))
        }.filterIsInstance<PipelineEvent.Following>()
        assertEquals(1, follows.size)
        assertEquals("D1:22:33:44:55:66", follows.single().alert.identity)
    }

    private fun tag(addr: String, t: Long) = Fixtures.ble(addr, mfg = Fixtures.airTag.manufacturerData, t = t)

    @Test fun aWatchlistIgnoredTrackerNeverRaisesAFollowerAlert() {
        val mine = WatchlistEntry("w", "My AirTag", WatchlistEntry.Matcher(address = "D1:22:33:44:55:66"), WatchlistEntry.Action.IGNORE)
        val p = DetectionPipeline(c, watchlist = { listOf(mine) })
        val home = LatLon(45.5, -122.6)
        val follows = (0..20).flatMap { i ->
            p.onAdvert(tag("D1:22:33:44:55:66", i * 60_000L), Geo.destination(home, 90.0, i * 400.0))
        }.filterIsInstance<PipelineEvent.Following>()
        assertTrue(follows.isEmpty())
    }

    @Test fun aFollowerAlertNamesTheRotatedTrackerNotWhateverWasHeardLast() {
        val p = DetectionPipeline(c)
        val home = LatLon(45.5, -122.6)
        fun pos(t: Long) = Geo.destination(home, 90.0, t / 60_000.0 * 400.0)
        val events = ArrayList<PipelineEvent>()
        // The tag as A for 5 minutes, then (rotated) as B; a Tile rides along 40 s after each B sighting.
        for (i in 0..5) events += p.onAdvert(tag("D1:00:00:00:00:0A", i * 60_000L), pos(i * 60_000L))
        for (k in 0..8) {
            val t = 310_000L + k * 60_000L
            events += p.onAdvert(tag("D1:00:00:00:00:0B", t), pos(t))
            p.snapshot(t + 40_000) // the UI prunes devices not heard for 5 minutes (A)
            events += p.onAdvert(Fixtures.ble("E4:15:F6:00:11:22", sd = Fixtures.tile.serviceData, t = t + 40_000), pos(t + 40_000))
        }
        val f = events.filterIsInstance<PipelineEvent.Following>().first { it.alert.identity == "D1:00:00:00:00:0A" }
        assertEquals("D1:00:00:00:00:0B", f.classification.advert.address)
    }

    @Test fun aClockSetBackDoesNotStallFollowerChecks() {
        val p = DetectionPipeline(c)
        val home = LatLon(45.5, -122.6)
        val t0 = 10 * 3_600_000L
        p.onAdvert(tag("D1:22:33:44:55:66", t0), home)
        val back = t0 - 3_600_000L // the wall clock is corrected an hour back
        val follows = (0..14).flatMap { i ->
            p.onAdvert(tag("D1:22:33:44:55:77", back + i * 60_000L), Geo.destination(home, 90.0, i * 400.0))
        }.filterIsInstance<PipelineEvent.Following>()
        assertTrue(follows.isNotEmpty())
    }

    @Test fun aClockSetBackDoesNotStretchTheCooldown() {
        val policy = AlertPolicy()
        val t0 = 10 * 3_600_000L
        assertIs<Decision.Alert>(policy.decide("k", cam(t0), AlertSettings()))
        // An hour back: the cooldown measured from the future would stay quiet for 70 minutes.
        assertIs<Decision.Alert>(policy.decide("k", cam(t0 - 3_600_000L), AlertSettings()))
    }

    // --- Notification flood (800 alerts in the first second) ---

    /** 800 AirTags, each with its own rotated address, and a handful of police gear, all inside the first second. */
    private fun firstScan(): List<Advert> =
        (0 until 800).map { i -> Fixtures.ble("D1:22:33:%02X:%02X:66".format(i / 256, i % 256), mfg = Fixtures.airTag.manufacturerData, t = i.toLong()) } +
            (0 until 5).map { i -> Fixtures.ble("5A:00:00:00:00:%02X".format(i), sd = mapOf("fe6c" to "BWCDEVICE".toByteArray()), t = 800L + i) }

    /** Runs adverts through the pipeline and the gate the way ScanService does; returns (posted, last summary). */
    private fun notify(adverts: List<Advert>, s: AlertSettings): Pair<List<Category>, AlertGate.Summary?> {
        val p = DetectionPipeline(c, settings = { s })
        val gate = AlertGate()
        val posted = ArrayList<Category>()
        var summary: AlertGate.Summary? = null
        for (a in adverts) for (e in p.onAdvert(a, null)) {
            val d = (e as? PipelineEvent.Detected)?.decision as? Decision.Alert ?: continue
            if (gate.offer(e.classification.category, a.timeMs, d.forced) == AlertGate.Out.Post) posted += e.classification.category
            gate.summaryDue(a.timeMs)?.let { summary = it }
        }
        gate.summaryDue(adverts.last().timeMs + 1_000)?.let { summary = it }
        return posted to summary
    }

    @Test fun consumerTrackersAreQuietByDefaultAndPoliceStillAlerts() {
        assertEquals(CategoryMode.SILENT, AlertSettings().mode(Category.TRACKER))
        listOf(Category.POLICE, Category.DRONE, Category.ALPR, Category.RADAR, Category.AUDIO_SENSOR).forEach {
            assertEquals(CategoryMode.ALERT, AlertSettings().mode(it), it.name)
        }
        val (posted, summary) = notify(firstScan(), AlertSettings())
        assertEquals(listOf(Category.POLICE), posted) // one police alert; the other four are folded, no AirTag at all
        assertEquals(4, summary?.count)
    }

    @Test fun aFirstScanBurstNeverFloodsTheShade() {
        // Even with trackers switched on, 805 alert decisions become two notifications plus one summary.
        val loud = AlertSettings().withMode(Category.TRACKER, CategoryMode.ALERT)
        val (posted, summary) = notify(firstScan(), loud)
        assertEquals(listOf(Category.TRACKER, Category.POLICE), posted)
        assertEquals(803, summary?.count)
        assertEquals(799, summary?.byCategory?.get(Category.TRACKER))
    }

    @Test fun gateLimitsPerSecondAndPerCategoryWindow() {
        val g = AlertGate(categoryWindowMs = 60_000, maxPerSecond = 2)
        assertEquals(AlertGate.Out.Post, g.offer(Category.POLICE, 0))
        assertEquals(AlertGate.Out.Post, g.offer(Category.DRONE, 10))
        assertEquals(AlertGate.Out.Folded, g.offer(Category.ALPR, 20)) // third in one second
        assertEquals(AlertGate.Out.Post, g.offer(Category.ALPR, 1_100)) // next second
        assertEquals(AlertGate.Out.Folded, g.offer(Category.POLICE, 30_000)) // inside the police window
        assertEquals(AlertGate.Out.Post, g.offer(Category.POLICE, 30_000, forced = true)) // watchlist: always
        assertEquals(AlertGate.Out.Post, g.offer(Category.POLICE, 91_000))
        assertEquals(2, g.summaryDue(91_000)?.count)
        assertNull(g.summaryDue(91_500)) // nothing new
        g.offer(Category.POLICE, 91_600)
        assertNull(g.summaryDue(91_700)) // summary updates at most once a second
        assertEquals(3, g.summaryDue(92_100)?.count)
    }

    @Test fun savedSettingsFromBeforeTheChangeGetTrackersQuietOnce() {
        val old = AlertSettings(categories = Category.entries.associateWith { CategoryAlert(true) })
        val m = old.migrated()
        assertEquals(CategoryMode.SILENT, m.mode(Category.TRACKER))
        assertEquals(CategoryMode.ALERT, m.mode(Category.CAMERA)) // a real choice stays
        val chosen = m.withMode(Category.TRACKER, CategoryMode.ALERT)
        assertEquals(CategoryMode.ALERT, chosen.migrated().mode(Category.TRACKER)) // applied once, never again
    }

    @Test fun hiddenCategoriesAreQuietAndOffTheListOnBothRadios() {
        val s = AlertSettings().withMode(Category.ALPR, CategoryMode.HIDDEN)
        val flock = c.classify(Fixtures.flockWifi)!!
        assertEquals(Category.ALPR, flock.category)
        assertEquals(Decision.Quiet(QuietReason.CATEGORY_OFF), AlertPolicy().decide("f", flock, s))
        val p = DetectionPipeline(c, settings = { s })
        p.onAdvert(Fixtures.flockWifi, null); p.onAdvert(Fixtures.axonSsid, null)
        val view = LiveList.arrange(p.snapshot(1_000), s)
        assertEquals(listOf(Category.POLICE), view.top.map { it.latest.category })
        assertEquals(1, view.hidden)
    }

    @Test fun trackersCollapseIntoOneGroupBelowPriorityGear() {
        val p = DetectionPipeline(c)
        val chipolo = Fixtures.ble("7A:00:00:00:00:02", uuids = Fixtures.chipolo.serviceUuids)
        val smartTag = Fixtures.ble("7A:00:00:00:00:03", sd = Fixtures.smartTag.serviceData)
        listOf(Fixtures.airTag, Fixtures.tile, chipolo, smartTag, Fixtures.cradlepoint, Fixtures.flockWifi,
            Fixtures.ble("5A:00:00:00:00:01", sd = mapOf("fe6c" to "BWCDEVICE".toByteArray()))).forEach { p.onAdvert(it, null) }
        val live = p.snapshot(1_000)
        assertTrue(live.takeLast(4).all { it.latest.category == Category.TRACKER }) // trackers sort last
        val grouped = LiveList.arrange(live, AlertSettings())
        assertTrue(grouped.grouped)
        assertEquals(4, grouped.trackers.size)
        assertTrue(grouped.top.none { it.latest.category.consumer })
        assertEquals(Category.POLICE, grouped.top.first().latest.category)
        val flat = LiveList.arrange(live, AlertSettings(groupTrackers = false))
        assertEquals(live, flat.top)
        val hidden = LiveList.arrange(live, AlertSettings().withMode(Category.TRACKER, CategoryMode.HIDDEN))
        assertEquals(4, hidden.hidden)
        assertTrue(hidden.trackers.isEmpty())
    }
}
