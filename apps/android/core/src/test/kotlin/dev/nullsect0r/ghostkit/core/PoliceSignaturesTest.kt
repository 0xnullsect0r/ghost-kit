package dev.nullsect0r.ghostkit.core

import dev.nullsect0r.ghostkit.core.Fixtures.ble
import dev.nullsect0r.ghostkit.core.Fixtures.wifi
import dev.nullsect0r.ghostkit.core.detect.Advert
import dev.nullsect0r.ghostkit.core.detect.Classifier
import dev.nullsect0r.ghostkit.core.sig.SignatureDb
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Police-gear adverts for the 2026-12-25 sweep (IEEE blocks, SIG IDs and factory network names each entry cites). */
object PoliceFixtures {
    val zepcam = wifi("48:46:8D:10:20:30")
    val zepcamBle = ble("48:46:8D:10:20:31", public = true)
    val vievu = wifi("FC:01:9E:01:02:03")
    val mobileVision = wifi("38:73:EA:01:02:03") // inside the 28-bit 38:73:EA:0 block
    val mobileVisionNeighbour = wifi("38:73:EA:F1:02:03") // same 24 bits, another registrant's block
    val icop = wifi("00:1B:BE:01:02:03")
    val ipt = wifi("00:1C:3F:01:02:03")
    val kustom = wifi("58:E8:76:C1:02:03")
    val kustomNeighbour = wifi("58:E8:76:01:02:03")
    val stalker = wifi("1C:82:59:D1:02:03")
    val decatur = wifi("6C:18:11:01:02:03")
    val cyberkar = wifi("8C:1F:64:DF:01:02") // inside the 36-bit 8C:1F:64:DF:0 block
    val cyberkarNeighbour = wifi("8C:1F:64:DF:11:02")
    val safetyVision = wifi("E4:1E:0A:B1:02:03")
    val proVision = wifi("9C:83:BF:01:02:03")
    val federalSignal = wifi("08:3C:03:01:02:03")
    val motorolaUuid = ble(uuids = listOf("0000fd8e-0000-1000-8000-00805f9b34fb"))
    val harrisRadio = wifi("00:17:F3:01:02:03")
    val sepura = wifi("00:1E:96:01:02:03")
    val tait = wifi("8C:1F:64:A7:81:02")
    val taitBle = ble(mfg = mapOf(0x088F to Fixtures.hex("01 02 03")))
    // Cradlepoint factory network name with a randomised (locally administered) BSSID: only the name can match.
    val cradlepointSsid = wifi("0A:11:22:33:44:55", ssid = "IBR1700-a1b")
    val cradlepointRenamed = wifi("0A:11:22:33:44:56", ssid = "IBR1700 guest")
    val sierra = wifi("00:A0:D5:01:02:03")
}

class PoliceSignaturesTest {
    private val c = Classifier(SignatureDb.bundled())
    private fun ids(a: Advert) = c.classify(a)?.signatureIds?.toSet().orEmpty()

    @Test fun policeMakersAlertOnTheirOwn() {
        mapOf(
            PoliceFixtures.zepcam to "zepcam", PoliceFixtures.zepcamBle to "zepcam-ble", PoliceFixtures.vievu to "vievu",
            PoliceFixtures.mobileVision to "l3-mobile-vision", PoliceFixtures.icop to "icop-digital",
            PoliceFixtures.ipt to "ipt-visionhawk", PoliceFixtures.kustom to "kustom-signals",
            PoliceFixtures.stalker to "stalker-applied-concepts", PoliceFixtures.decatur to "decatur-radar",
            PoliceFixtures.cyberkar to "cyberkar",
        ).forEach { (advert, id) ->
            val r = c.classify(advert)!!
            assertEquals(setOf(id), r.signatureIds.toSet(), id)
            assertEquals(Category.POLICE, r.category, id)
            assertTrue(r.alertable && r.confidence >= 0.5, id)
        }
    }

    @Test fun shortBlocksMatchAllTheirBits() {
        assertNull(c.classify(PoliceFixtures.mobileVisionNeighbour))
        assertNull(c.classify(PoliceFixtures.kustomNeighbour))
        assertNull(c.classify(PoliceFixtures.cyberkarNeighbour))
    }

    @Test fun fleetRadiosAndSharedMakersAreWeightOnly() {
        mapOf(
            PoliceFixtures.safetyVision to "safety-vision", PoliceFixtures.proVision to "pro-vision",
            PoliceFixtures.federalSignal to "federal-signal", PoliceFixtures.motorolaUuid to "motorola-solutions-ble-uuids",
            PoliceFixtures.harrisRadio to "l3harris-radio", PoliceFixtures.sepura to "sepura-radio",
            PoliceFixtures.tait to "tait-radio", PoliceFixtures.taitBle to "tait-ble",
            PoliceFixtures.cradlepointSsid to "cradlepoint-default-ssid", PoliceFixtures.sierra to "sierra-wireless",
        ).forEach { (advert, id) ->
            val r = c.classify(advert)!!
            assertEquals(setOf(id), r.signatureIds.toSet(), id)
            assertEquals(Category.POLICE, r.category, id)
            assertFalse(r.alertable, id)
        }
        assertNull(c.classify(PoliceFixtures.cradlepointRenamed))
    }

    @Test fun cradlepointPrefixAndFactoryNameAddUp() {
        val r = c.classify(Fixtures.cradlepoint)!! // 00:30:44 prefix and "IBR900-ABC"
        assertEquals(setOf("cradlepoint", "cradlepoint-default-ssid"), r.signatureIds.toSet())
        assertFalse(r.alertable)
    }

    @Test fun aBodyCameraNextToWeightOnlyGearIsBoosted() {
        // Support-only hits on the same advert raise the lead's confidence (noisy-OR), here a Zepcam with a
        // Motorola Solutions accessory UUID.
        val both = c.classify(ble("48:46:8D:10:20:31", public = true, uuids = listOf("fe04")))!!
        assertEquals("zepcam-ble", both.signatureIds.first())
        assertEquals(1 - 0.3 * 0.7, both.confidence, 1e-9)
    }
}
