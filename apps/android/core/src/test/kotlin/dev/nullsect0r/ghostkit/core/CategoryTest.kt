package dev.nullsect0r.ghostkit.core

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CategoryTest {
    @Test fun fixedInfrastructurePersists() {
        assertTrue(Category.ALPR.fixed)
        assertTrue(Category.AUDIO_SENSOR.fixed)
        assertFalse(Category.POLICE.fixed)
        assertFalse(Category.TRACKER.fixed)
    }
}
