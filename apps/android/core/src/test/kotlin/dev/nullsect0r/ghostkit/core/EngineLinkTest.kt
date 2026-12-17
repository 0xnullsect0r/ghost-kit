package dev.nullsect0r.ghostkit.core

import dev.nullsect0r.blindspot.core.feed.CameraFeed
import dev.nullsect0r.blindspot.core.geo.LatLon
import dev.nullsect0r.blindspot.core.model.Camera
import dev.nullsect0r.blindspot.core.model.CameraSource
import kotlin.test.Test
import kotlin.test.assertEquals

/** The shared engine is wired in (M1): a Ghost Kit pin id survives Blindspot's feed writer and parser. */
class EngineLinkTest {
    @Test fun ghostKitIdsRoundTripThroughTheEngine() {
        val cam = Camera("gk:3f2a", LatLon(45.5, -122.6), source = CameraSource.GHOSTKIT, confidence = 0.8)
        val back = CameraFeed.parse(CameraFeed.write(listOf(cam))).cameras.single()
        assertEquals("gk:3f2a", back.id)
        assertEquals(CameraSource.GHOSTKIT, back.source)
    }
}
