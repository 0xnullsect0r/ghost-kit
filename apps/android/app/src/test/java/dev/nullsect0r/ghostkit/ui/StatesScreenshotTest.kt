package dev.nullsect0r.ghostkit.ui

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziATFAccessibilityCheckOptions
import com.github.takahirom.roborazzi.RoborazziATFAccessibilityChecker
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.checkRoboAccessibility
import dev.nullsect0r.ghostkit.core.Radio
import dev.nullsect0r.ghostkit.core.Category
import dev.nullsect0r.ghostkit.core.alert.WatchlistEntry
import dev.nullsect0r.ghostkit.core.memory.LearnedSpot
import dev.nullsect0r.ghostkit.core.memory.SpotOrigin
import dev.nullsect0r.ghostkit.core.memory.SpotState
import dev.nullsect0r.ghostkit.core.alert.Trend
import dev.nullsect0r.ghostkit.core.detect.Advert
import dev.nullsect0r.ghostkit.core.detect.Classifier
import dev.nullsect0r.ghostkit.core.detect.LiveDevice
import dev.nullsect0r.ghostkit.core.scan.ScanMode
import dev.nullsect0r.ghostkit.core.sig.SignatureDb
import dev.nullsect0r.ghostkit.data.Settings
import dev.nullsect0r.ghostkit.scan.LiveState
import dev.nullsect0r.ghostkit.ui.live.DeviceSheet
import dev.nullsect0r.ghostkit.ui.live.LiveActions
import dev.nullsect0r.ghostkit.ui.live.LiveScreen
import dev.nullsect0r.ghostkit.ui.onboarding.Onboarding
import dev.nullsect0r.ghostkit.ui.settings.SettingsActions
import dev.nullsect0r.ghostkit.ui.settings.SettingsScreen
import dev.nullsect0r.ghostkit.ui.theme.GhostKitTheme
import dev.nullsect0r.ghostkit.ui.theme.Tokens
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

const val PHONE = "w411dp-h891dp-xxhdpi"
const val PHONE_TALL = "w411dp-h1800dp-xxhdpi"
const val PHONE_XTALL = "w411dp-h3000dp-xxhdpi"
const val PHONE_ES = "es-$PHONE"
const val PHONE_TALL_ES = "es-$PHONE_TALL"

/** Every designed state as a screenshot, each one also through Google's Accessibility Test Framework (PLAN §10). */
@OptIn(ExperimentalRoborazziApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = Application::class, sdk = [35], qualifiers = PHONE)
class StatesScreenshotTest {
    @get:Rule val compose = createComposeRule()
    private val options = RoborazziOptions(compareOptions = RoborazziOptions.CompareOptions(changeThreshold = 0.005f))
    private val a11y = RoborazziATFAccessibilityCheckOptions(failureLevel = RoborazziATFAccessibilityChecker.CheckLevel.Warning)
    private val c = Classifier(SignatureDb.bundled())
    private val now = 1_700_000_000_000L

    private fun shot(name: String, before: () -> Unit = {}, content: @Composable () -> Unit) {
        compose.setContent { GhostKitTheme { Box(Modifier.fillMaxSize().background(Tokens.ink)) { content() } } }
        compose.waitForIdle()
        before()
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("src/test/screenshots/$name.png", roborazziOptions = options)
        compose.onRoot().checkRoboAccessibility(a11y, options)
    }

    private fun hex(s: String) = s.replace(" ", "").chunked(2).map { it.toInt(16).toByte() }.toByteArray()

    private fun device(a: Advert, trend: Trend = Trend.STEADY, ago: Long = 3_000): LiveDevice {
        val cl = c.classify(a)!!
        val hist = (0 until 60).map { now - 300_000 + it * 5_000L to (-85 + (it % 20)) }
        return LiveDevice(a.address ?: "k", cl, now - 300_000, now - ago, -58, hist, trend, 42)
    }

    private val devices by lazy {
        listOf(
            device(Advert(Radio.BLE, "5A:11:22:33:44:55", false, -61, now, serviceData = mapOf("fe6c" to "..BWCDEVICE..".toByteArray())), Trend.CLOSER),
            device(Advert(Radio.BLE, "D1:22:33:44:55:66", false, -72, now, manufacturerData = mapOf(0x004C to hex("12 19 10" + " AB".repeat(22) + " 01 00")))),
            device(Advert(Radio.BLE, "4B:00:00:00:00:01", false, -80, now, serviceData = mapOf("fffa" to hex("0D 07 12 20 5A 14 00 C0 BF 1E 1B 80 B9 EC B6 00 00 C0 08 34 08 00 00 00 00 00 00")))),
            device(Advert(Radio.WIFI, "00:30:44:AA:BB:CC", true, -77, now, ssid = "IBR900-4F2")),
            device(Advert(Radio.BLE, "6C:00:00:00:00:09", false, -88, now, manufacturerData = mapOf(0x04EC to byteArrayOf(1, 2))), Trend.FARTHER, 40_000),
        )
    }

    @Test fun mapNoPack() = shot("map-no-pack") {
        val dc = dev.nullsect0r.ghostkit.packs.RegionInfo("district-of-columbia", "District of Columbia", listOf(-77.12, 38.79, -76.9, 39.0))
        dev.nullsect0r.ghostkit.ui.map.MapScreen(dev.nullsect0r.ghostkit.ui.map.MapLayers(), listOf(dc), emptySet(), emptyMap(), dc, now, dev.nullsect0r.ghostkit.ui.map.MapActions())
    }

    private val guides by lazy { dev.nullsect0r.ghostkit.guides.GuideBundle.bundled() }
    private val done by lazy { guides.scored.first().items.take(5).map { it.id }.toSet() + guides.scored[3].items.take(3).map { it.id } }

    @Config(qualifiers = PHONE_TALL)
    @Test fun guides() = shot("guides") {
        dev.nullsect0r.ghostkit.ui.guides.GuidesScreen(guides, done, dev.nullsect0r.ghostkit.ui.guides.GuidePage.Home, {}, dev.nullsect0r.ghostkit.ui.guides.GuideActions())
    }

    @Config(qualifiers = PHONE_XTALL)
    @Test fun guideLayer() = shot("guide-layer") {
        dev.nullsect0r.ghostkit.ui.guides.GuidesScreen(guides, done, dev.nullsect0r.ghostkit.ui.guides.GuidePage.OfLayer("phone"), {}, dev.nullsect0r.ghostkit.ui.guides.GuideActions())
    }

    @Config(qualifiers = PHONE_TALL)
    @Test fun guideStalker() = shot("guide-stalker") {
        dev.nullsect0r.ghostkit.ui.guides.GuidesScreen(guides, emptySet(), dev.nullsect0r.ghostkit.ui.guides.GuidePage.OfLayer("stalker"), {}, dev.nullsect0r.ghostkit.ui.guides.GuideActions())
    }

    @Config(qualifiers = PHONE_XTALL)
    @Test fun guideArticle() = shot("guide-article") {
        dev.nullsect0r.ghostkit.ui.guides.GuidesScreen(guides, done, dev.nullsect0r.ghostkit.ui.guides.GuidePage.Article("ratings.md"), {}, dev.nullsect0r.ghostkit.ui.guides.GuideActions())
    }

    @Test fun trackerSweep() = shot("sweep-trackers") {
        dev.nullsect0r.ghostkit.ui.live.SweepScreen(Category.TRACKER, LiveState(running = true, devices = devices), now, {})
    }

    @Config(qualifiers = PHONE_TALL)
    @Test fun onboarding() = shot("onboarding") { Onboarding({}, {}) }

    @Config(qualifiers = PHONE_TALL)
    @Test fun onboardingWifiTip() = shot("onboarding-wifi-tip", before = { compose.onNodeWithText("Faster Wi-Fi scanning").performClick() }) { Onboarding({}, {}) }

    @Config(qualifiers = PHONE_TALL)
    @Test fun live() = shot("live") {
        LiveScreen(LiveState(running = true, mode = ScanMode.WALK, devices = devices, unmatched = 214, hasLocation = true), ScanMode.WALK, false, now, LiveActions(), score = 42)
    }

    @Test fun liveEmpty() = shot("live-empty") {
        LiveScreen(LiveState(running = true, unmatched = 37, hasLocation = true), ScanMode.WALK, false, now, LiveActions(), score = 0)
    }

    @Test fun liveBluetoothOff() = shot("live-bluetooth-off") {
        LiveScreen(LiveState(running = true, problems = mapOf("ble" to "bluetooth_off")), ScanMode.WALK, false, now, LiveActions())
    }

    @Test fun livePausedInDriveFromCar() = shot("live-paused") {
        LiveScreen(LiveState(running = false, mode = ScanMode.DRIVE), ScanMode.WALK, true, now, LiveActions())
    }

    @Config(qualifiers = PHONE_TALL)
    @Test fun deviceSheet() = shot("device-sheet") { DeviceSheet(devices[0], now) {} }

    @Config(qualifiers = PHONE_TALL)
    @Test fun deviceSheetShowOnMap() = shot("device-sheet-map") { DeviceSheet(devices[0], now, onShowOnMap = {}) {} }

    @Test fun mapChipsWithTrips() = shot("map-chips") {
        dev.nullsect0r.ghostkit.ui.map.MapChips(dev.nullsect0r.ghostkit.ui.map.MapLayers(showSpots = false, showTrips = true), {}, {})
    }

    @Config(qualifiers = PHONE_TALL)
    @Test fun droneSheet() = shot("drone-sheet") { DeviceSheet(devices[2], now) {} }

    @Test fun lockScreen() = shot("lock") { dev.nullsect0r.ghostkit.ui.lock.LockScreen({}) }

    @Config(qualifiers = PHONE_TALL)
    @Test fun qrSheet() = shot("qr-sheet") {
        val pins = (0 until 40).map { i ->
            val cat = Category.entries[i % Category.entries.size]
            dev.nullsect0r.ghostkit.core.memory.Pin("gk:$i", cat, dev.nullsect0r.ghostkit.core.memory.PinRules.kindFor(cat),
                45.5 + i * 0.0137, -122.6 - i * 0.0091, 100.0, now - i * 3_600_000L, now - i * 3_600_000L, null)
        }
        val (text, n) = dev.nullsect0r.ghostkit.data.PinShare.compact(pins, now)
        Box(Modifier.background(Tokens.ink2)) {
            dev.nullsect0r.ghostkit.ui.settings.QrSheet(dev.nullsect0r.ghostkit.ui.settings.QrShare(text, n, pins.size), {}, {})
        }
    }

    @Config(qualifiers = PHONE_XTALL)
    @Test fun settings() = shot("settings") {
        val spots = listOf(
            LearnedSpot("1", 45.5, -122.6, signalKey = "hikvision", category = Category.CAMERA, label = "Hikvision · IP camera / recorder",
                state = SpotState.MUTED, origin = SpotOrigin.AUTO, lastPass = now, mutedCount = 12),
            LearnedSpot("2", 45.5, -122.6, signalKey = "flock-oui-wifi", category = Category.ALPR, label = "Flock Safety · ALPR camera",
                state = SpotState.CONFIRMED, origin = SpotOrigin.MANUAL, lastPass = now),
        )
        val watch = listOf(WatchlistEntry("w", "Apple · AirTag (mine)", WatchlistEntry.Matcher(address = "D1:22:33:44:55:66"), WatchlistEntry.Action.IGNORE))
        SettingsScreen(Settings(onboarded = true, carAddress = "00:11:22:33:44:55", carName = "Yukon", appLock = true), false, "0.1.0", SettingsActions(),
            watchlist = watch, spots = spots, pins = 7)
    }

    // Spanish (values-es): the longest strings and the alert sheet, to catch overflow and missing translations.
    @Config(qualifiers = PHONE_TALL_ES)
    @Test fun liveEs() = shot("live_es") {
        LiveScreen(LiveState(running = true, mode = ScanMode.WALK, devices = devices, unmatched = 214, hasLocation = true), ScanMode.WALK, false, now, LiveActions(), score = 42)
    }

    @Config(qualifiers = PHONE_TALL_ES)
    @Test fun deviceSheetEs() = shot("device-sheet_es") { DeviceSheet(devices[0], now, onShowOnMap = {}) {} }

    @Config(qualifiers = PHONE_ES)
    @Test fun livePausedEs() = shot("live-paused_es") {
        LiveScreen(LiveState(running = false, mode = ScanMode.DRIVE), ScanMode.WALK, true, now, LiveActions())
    }
}
