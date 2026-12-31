package dev.nullsect0r.ghostkit.core

import dev.nullsect0r.ghostkit.core.detect.Advert
import dev.nullsect0r.ghostkit.core.detect.Classifier
import dev.nullsect0r.ghostkit.core.detect.DetectionPipeline
import dev.nullsect0r.ghostkit.core.detect.WifiInfo
import dev.nullsect0r.ghostkit.core.scan.WifiHealth
import dev.nullsect0r.ghostkit.core.sig.SignatureDb
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Wi-Fi parity with the Sophia detector (re/SPEC.md): unmatched access points, band, security, scan health. */
class WifiParityTest {
    @Test fun bands() {
        assertEquals("2.4 GHz", WifiInfo.band(2437))
        assertEquals("5 GHz", WifiInfo.band(5180))
        assertEquals("6 GHz", WifiInfo.band(5955))
        assertNull(WifiInfo.band(null))
        assertNull(WifiInfo.band(900))
    }

    @Test fun security() {
        assertEquals("Open", WifiInfo.security("[ESS]"))
        assertEquals("WEP", WifiInfo.security("[WEP][ESS]"))
        assertEquals("WPA2", WifiInfo.security("[WPA2-PSK-CCMP][RSN-PSK-CCMP][ESS]"))
        assertEquals("WPA2/WPA3", WifiInfo.security("[RSN-PSK+SAE-CCMP][ESS]"))
        assertEquals("WPA3", WifiInfo.security("[RSN-SAE-CCMP][ESS]"))
        assertEquals("WPA2 Enterprise", WifiInfo.security("[WPA2-EAP/SHA1-CCMP][RSN-EAP/SHA1-CCMP][ESS]"))
        assertEquals("OWE", WifiInfo.security("[OWE][ESS]"))
        assertNull(WifiInfo.security(null))
    }

    @Test fun unmatchedAccessPointsAreListedStrongestFirst() {
        val p = DetectionPipeline(Classifier(SignatureDb.bundled()))
        fun ap(bssid: String, ssid: String?, rssi: Int, mhz: Int, caps: String) =
            Advert(Radio.WIFI, bssid, true, rssi, 1_000, ssid = ssid, frequencyMhz = mhz, capabilities = caps)
        p.onAdvert(ap("F0:9F:C2:00:00:01", "Home-5G", -60, 5180, "[RSN-PSK-CCMP][ESS]"), null)
        p.onAdvert(ap("F0:9F:C2:00:00:02", null, -40, 2412, "[ESS]"), null)
        p.onAdvert(Fixtures.flockWifi, null) // matched: on the live list, not here
        p.onAdvert(Fixtures.ble("7A:00:00:00:00:09"), null) // unmatched Bluetooth: not a Wi-Fi network
        val aps = p.accessPoints(2_000)
        assertEquals(listOf("F0:9F:C2:00:00:02", "F0:9F:C2:00:00:01"), aps.map { it.bssid })
        assertEquals("5 GHz", aps[1].band)
        assertEquals("WPA2", aps[1].security)
        assertEquals("Open", aps[0].security)
        assertEquals(emptyList(), p.accessPoints(10 * 60_000).map { it.bssid }) // gone after 5 minutes
    }

    @Test fun scanHealth() {
        val h = WifiHealth(staleMs = 180_000)
        assertEquals(WifiHealth.State.IDLE, h.snapshot(0).state)
        h.onRequest(true); h.onResults(true, 1_000)
        assertEquals(WifiHealth.State.HEALTHY, h.snapshot(2_000).state)
        assertEquals(1_000L, h.snapshot(2_000).freshAgoMs)
        h.onRequest(false); h.onResults(false, 30_000)
        val t = h.snapshot(31_000)
        assertEquals(WifiHealth.State.THROTTLED, t.state)
        assertEquals(listOf(2, 1, 1, 1), listOf(t.requested, t.refused, t.fresh, t.cached))
        h.onResults(true, 60_000) // another app's scan brings fresh results
        assertEquals(WifiHealth.State.HEALTHY, h.snapshot(61_000).state)
        assertEquals(WifiHealth.State.STALE, h.snapshot(60_000 + 181_000).state)
    }
}
