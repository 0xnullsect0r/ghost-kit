package dev.nullsect0r.ghostkit.core

import dev.nullsect0r.ghostkit.core.update.AppUpdate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AppUpdateTest {
    @Test fun versions() {
        assertEquals(10203, AppUpdate.versionCode("v1.2.3"))
        assertNull(AppUpdate.versionCode("v1.2.3-rc.1"))
        assertTrue(AppUpdate.isNewer("v0.2.0", 100))
        assertFalse(AppUpdate.isNewer("v0.2.0", 1)) // local builds never update
        assertFalse(AppUpdate.isNewer("v0.1.0", 100))
    }

    @Test fun picksTheUniversalApkAndItsHash() {
        val names = listOf("GhostKit-1.0.0-arm64-v8a.apk", "GhostKit-1.0.0.apk", "GhostKit-1.0.0-play.aab", "SHA256SUMS")
        assertEquals("GhostKit-1.0.0.apk", AppUpdate.pickApk("v1.0.0", names))
        assertEquals("abc123", AppUpdate.sha256For("ABC123  GhostKit-1.0.0.apk\nfff  other.apk\n", "GhostKit-1.0.0.apk"))
    }
}
