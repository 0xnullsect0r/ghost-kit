package dev.nullsect0r.ghostkit.ui

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.semantics.SemanticsActions
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziATFAccessibilityCheckOptions
import com.github.takahirom.roborazzi.RoborazziATFAccessibilityChecker
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import com.github.takahirom.roborazzi.checkRoboAccessibility
import dev.nullsect0r.blindspot.core.geo.LatLon
import dev.nullsect0r.blindspot.core.model.Camera
import dev.nullsect0r.ghostkit.R
import dev.nullsect0r.ghostkit.core.Category
import dev.nullsect0r.ghostkit.core.Radio
import dev.nullsect0r.ghostkit.core.alert.Trend
import dev.nullsect0r.ghostkit.core.detect.AccessPoint
import dev.nullsect0r.ghostkit.core.detect.Advert
import dev.nullsect0r.ghostkit.core.detect.Classification
import dev.nullsect0r.ghostkit.core.detect.Hit
import dev.nullsect0r.ghostkit.core.detect.LiveDevice
import dev.nullsect0r.ghostkit.core.memory.LearnedSpot
import dev.nullsect0r.ghostkit.core.scan.WifiHealth
import dev.nullsect0r.ghostkit.core.memory.Pin
import dev.nullsect0r.ghostkit.core.memory.PinRules
import dev.nullsect0r.ghostkit.core.memory.SpotOrigin
import dev.nullsect0r.ghostkit.core.memory.SpotState
import dev.nullsect0r.ghostkit.core.scan.ScanMode
import dev.nullsect0r.ghostkit.core.sig.Match
import dev.nullsect0r.ghostkit.core.sig.Signature
import dev.nullsect0r.ghostkit.core.sig.SignatureDb
import dev.nullsect0r.ghostkit.data.Settings
import dev.nullsect0r.ghostkit.packs.RegionInfo
import dev.nullsect0r.ghostkit.scan.LiveState
import dev.nullsect0r.ghostkit.ui.guides.GuideActions
import dev.nullsect0r.ghostkit.ui.guides.GuidePage
import dev.nullsect0r.ghostkit.ui.guides.GuidesScreen
import dev.nullsect0r.ghostkit.ui.live.DeviceSheet
import dev.nullsect0r.ghostkit.ui.live.LiveActions
import dev.nullsect0r.ghostkit.ui.live.LiveScreen
import dev.nullsect0r.ghostkit.ui.live.SweepScreen
import dev.nullsect0r.ghostkit.ui.map.CameraSheet
import dev.nullsect0r.ghostkit.ui.map.MapActions
import dev.nullsect0r.ghostkit.ui.map.MapLayers
import dev.nullsect0r.ghostkit.ui.map.MapScreen
import dev.nullsect0r.ghostkit.ui.map.PinSheet
import dev.nullsect0r.ghostkit.ui.map.SpotSheet
import dev.nullsect0r.ghostkit.ui.settings.BondedDevice
import dev.nullsect0r.ghostkit.ui.settings.QrSheet
import dev.nullsect0r.ghostkit.ui.settings.QrShare
import dev.nullsect0r.ghostkit.ui.settings.SettingsActions
import dev.nullsect0r.ghostkit.ui.settings.SettingsScreen
import dev.nullsect0r.ghostkit.ui.theme.GhostKitTheme
import dev.nullsect0r.ghostkit.ui.theme.Tokens
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.Locale
import java.util.TimeZone

/**
 * The designed states [StatesScreenshotTest] doesn't reach (PLAN §10): every detection kind, each radio problem, the
 * map's sheets and state list, the settings dialogs and empty sections, the QR sheet's edge cases. Same rules: a
 * screenshot, then Google's Accessibility Test Framework at warning level.
 */
@OptIn(ExperimentalRoborazziApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = Application::class, sdk = [35], qualifiers = PHONE)
class MoreStatesScreenshotTest {
    @get:Rule val compose = createComposeRule()
    private val options = RoborazziOptions(compareOptions = RoborazziOptions.CompareOptions(changeThreshold = 0.005f))
    private val a11y = RoborazziATFAccessibilityCheckOptions(failureLevel = RoborazziATFAccessibilityChecker.CheckLevel.Warning)
    private val ctx get() = ApplicationProvider.getApplicationContext<Application>()
    private val now = 1_700_000_000_000L

    // Dates on the pin sheet are formatted in the default zone and locale: pin them so CI and laptops agree.
    @Before fun stableClock() { TimeZone.setDefault(TimeZone.getTimeZone("UTC")); Locale.setDefault(Locale.US) }

    private fun shot(name: String, before: () -> Unit = {}, content: @Composable () -> Unit) {
        compose.setContent { GhostKitTheme { Box(Modifier.fillMaxSize().background(Tokens.ink)) { content() } } }
        compose.waitForIdle()
        before()
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("src/test/screenshots/$name.png", roborazziOptions = options)
        compose.onRoot().checkRoboAccessibility(a11y, options)
    }

    /** A dialog over a screen: the whole window stack is captured, and the dialog's own tree goes through ATF. */
    private fun dialog(name: String, open: () -> Unit, frozenClock: Boolean = false, content: @Composable () -> Unit) {
        compose.setContent { GhostKitTheme { Box(Modifier.fillMaxSize().background(Tokens.ink)) { content() } } }
        compose.waitForIdle()
        open()
        if (frozenClock) {
            // The dialog's window is attached by a main-looper task, which the frozen compose clock doesn't run.
            repeat(3) { compose.mainClock.advanceTimeBy(500); org.robolectric.shadows.ShadowLooper.idleMainLooper() }
        } else compose.waitForIdle()
        captureScreenRoboImage("src/test/screenshots/$name.png", roborazziOptions = options)
        // ATF needs the UI to go idle, which the passphrase fields' running animation never does on a slow CI runner
        // (AppNotIdleException there, though it passes locally); those two dialogs are screenshot-checked only.
        if (!frozenClock) compose.onNode(isDialog()).checkRoboAccessibility(a11y, options)
    }

    /**
     * The passphrase dialog's text fields keep an animation running under Robolectric, so it never idles: scroll to the
     * row with the clock running, then freeze it before the click and step it by hand (see [dialog]'s frozenClock).
     */
    private fun openFrozen(row: String) {
        val node = compose.onNodeWithText(row).performScrollTo()
        compose.mainClock.autoAdvance = false
        node.performSemanticsAction(SemanticsActions.OnClick) // a touch click needs the clock to run
    }

    private fun str(id: Int, vararg args: Any) = ctx.getString(id, *args)

    // ---- Fake data: one device per detection kind, straight from the bundled signature database. ----

    private val db by lazy { SignatureDb.bundled() }

    // Radar comes from the radar add-on and "other" from weak evidence; neither has a bundled signature, so make one.
    private fun sigFor(cat: Category): Signature = db.signatures.firstOrNull { it.category == cat } ?: when (cat) {
        Category.RADAR -> Signature("radar-ka", cat, "Valentine One", "Ka band 34.7 GHz", Radio.RADAR, Match(), 0.9,
            source = "Valentine One Gen2 add-on", added = "2026-01-01", lastVerified = "2026-12-01")
        else -> Signature("esp32-oui", cat, "Espressif", "ESP32 module", Radio.BLE, Match(oui = listOf("24:6F:28")), 0.3, alone = false,
            source = "IEEE OUI registry", added = "2026-01-01", lastVerified = "2026-12-01")
    }

    private fun kind(cat: Category, alertable: Boolean = true, rssi: Int = -64, trend: Trend = Trend.STEADY): LiveDevice {
        val sig = sigFor(cat)
        val addr = "%02X:10:20:30:40:%02X".format(0x40 + cat.ordinal, cat.ordinal)
        val ad = Advert(sig.radio, addr, false, rssi, now)
        val cl = Classification(ad, cat, sig.vendor, sig.device, sig.confidence, listOf(Hit(sig, "${sig.vendor} ${sig.device}: matched ${sig.id}")), alertable)
        val hist = (0 until 60).map { now - 300_000 + it * 5_000L to (rssi - 18 + (it * 7 % 24)) }
        return LiveDevice(addr, cl, now - 300_000, now - 4_000, rssi + 6, hist, trend, 31)
    }

    private val everyKind by lazy { Category.entries.mapIndexed { i, c -> kind(c, rssi = -55 - i * 4, trend = if (i % 3 == 0) Trend.CLOSER else Trend.STEADY) } }

    private fun pin(i: Int, cat: Category, vendor: String = "", confirmed: Boolean = false, count: Int = 3) = Pin(
        "gk:$i", cat, PinRules.kindFor(cat), 45.5 + i * 0.01, -122.6 - i * 0.01, 100.0,
        now - 3 * 86_400_000L, now - 3_600_000L, if (confirmed) null else now + 4 * 86_400_000L,
        confirmed = confirmed, detectionCount = count, vendor = vendor,
    )

    @Composable
    private fun sheet(content: @Composable () -> Unit) =
        Column(Modifier.fillMaxWidth().background(Tokens.ink2).padding(Tokens.space3)) { content() }

    // ---- Live: every kind, every radio problem, update banner, no location fix. ----

    @Config(qualifiers = PHONE_TALL)
    @Test fun liveEveryKind() = shot("live-every-kind") {
        LiveScreen(LiveState(running = true, devices = everyKind, unmatched = 88, hasLocation = true), ScanMode.WALK, false, now, LiveActions(), score = 0)
    }

    @Test fun liveWifiNetworks() = shot("live-wifi-networks") {
        val aps = listOf(
            AccessPoint("F0:9F:C2:00:00:02", null, -41, -38, "2.4 GHz", "Open", 6, now - 4_000),
            AccessPoint("F0:9F:C2:00:00:01", "Home-5G", -60, -55, "5 GHz", "WPA2", 9, now - 4_000),
        )
        LiveScreen(LiveState(running = true, devices = everyKind.take(2), unmatched = 2, hasLocation = true, accessPoints = aps,
            wifiHealth = WifiHealth.Snapshot(WifiHealth.State.HEALTHY, 12, 3, 9, 4, 20_000)), ScanMode.WALK, false, now, LiveActions())
    }

    @Test fun liveLocationOff() = shot("live-location-off") {
        LiveScreen(LiveState(running = true, problems = mapOf("wifi" to "location_off")), ScanMode.WALK, false, now, LiveActions())
    }

    @Test fun livePermissionMissing() = shot("live-permission") {
        LiveScreen(LiveState(running = true, problems = mapOf("ble" to "permission")), ScanMode.WALK, false, now, LiveActions())
    }

    @Test fun liveRadioUnsupported() = shot("live-unsupported") {
        LiveScreen(LiveState(running = true, problems = mapOf("btc" to "unsupported"), hasLocation = true), ScanMode.WALK, false, now, LiveActions())
    }

    @Test fun liveUpdateAndNoFix() = shot("live-update-no-fix") {
        LiveScreen(LiveState(running = true, mode = ScanMode.DRIVE, unmatched = 5, hasLocation = false), ScanMode.WALK, false, now, LiveActions(),
            updateText = str(R.string.update_install), score = 12)
    }

    @Test fun liveStopped() = shot("live-stopped") {
        LiveScreen(LiveState(running = false), ScanMode.LOW_POWER, false, now, LiveActions())
    }

    // ---- The device sheet for each detection kind the existing tests don't open. ----

    @Config(qualifiers = PHONE_TALL) @Test fun sheetTracker() = shot("sheet-tracker") { DeviceSheet(kind(Category.TRACKER, trend = Trend.CLOSER), now) {} }
    @Config(qualifiers = PHONE_TALL) @Test fun sheetCamera() = shot("sheet-camera") { DeviceSheet(kind(Category.CAMERA), now) {} }
    @Config(qualifiers = PHONE_TALL) @Test fun sheetAlpr() = shot("sheet-alpr") { DeviceSheet(kind(Category.ALPR), now, onShowOnMap = {}) {} }
    @Config(qualifiers = PHONE_TALL) @Test fun sheetAudioSensor() = shot("sheet-audio-sensor") { DeviceSheet(kind(Category.AUDIO_SENSOR), now) {} }
    @Config(qualifiers = PHONE_TALL) @Test fun sheetRadar() = shot("sheet-radar") { DeviceSheet(kind(Category.RADAR), now) {} }
    @Config(qualifiers = PHONE_TALL) @Test fun sheetSupporting() = shot("sheet-supporting") { DeviceSheet(kind(Category.OTHER, alertable = false, rssi = -90), now) {} }

    // ---- Sweeps: the camera sweep with nothing found. ----

    @Test fun cameraSweepEmpty() = shot("sweep-cameras-empty") { SweepScreen(Category.CAMERA, LiveState(running = true), now, {}) }

    // ---- Map: downloading, the state list, and the pin / camera / spot sheets. ----

    private val regions = listOf(
        RegionInfo("district-of-columbia", "District of Columbia", listOf(-77.12, 38.79, -76.9, 39.0)),
        RegionInfo("oregon", "Oregon", listOf(-124.6, 41.9, -116.4, 46.3)),
        RegionInfo("washington", "Washington", listOf(-124.8, 45.5, -116.9, 49.0)),
    )

    @Test fun mapDownloading() = shot("map-downloading") {
        MapScreen(MapLayers(), regions, emptySet(), mapOf("oregon" to 0.42f), regions[1], now, MapActions())
    }

    @Test fun mapStateList() = shot("map-states", before = { compose.onNodeWithText(str(R.string.map_pick_state), ignoreCase = true).performClick() }) {
        MapScreen(MapLayers(), regions, emptySet(), mapOf("washington" to 0.1f), null, now, MapActions())
    }

    @Config(qualifiers = PHONE_TALL)
    @Test fun pinSheetSighting() = shot("pin-sheet") { sheet { PinSheet(pin(1, Category.POLICE, "Axon"), now, false, MapActions(), dev.nullsect0r.ghostkit.ui.map.OsmHooks(), {}) {} } }

    @Config(qualifiers = PHONE_TALL)
    @Test fun pinSheetConfirmedFixed() = shot("pin-sheet-fixed") { sheet { PinSheet(pin(2, Category.ALPR, "Flock Safety", confirmed = true, count = 14), now, true, MapActions(), dev.nullsect0r.ghostkit.ui.map.OsmHooks(), {}) {} } }

    @Test fun cameraSheet() = shot("camera-sheet") {
        sheet { CameraSheet(Camera("c1", LatLon(45.5, -122.6), brand = "Flock Safety", operator = "Portland Police Bureau"), false, MapActions()) {} }
    }

    @Test fun spotSheetMuted() = shot("spot-sheet") {
        sheet { SpotSheet(LearnedSpot("s", 45.5, -122.6, signalKey = "hikvision", category = Category.CAMERA, label = "Hikvision · IP camera / recorder",
            state = SpotState.MUTED, origin = SpotOrigin.AUTO, lastPass = now, mutedCount = 9), MapActions()) {} }
    }

    // ---- Guides: nothing done yet. ----

    @Config(qualifiers = PHONE_TALL)
    @Test fun guidesFresh() = shot("guides-fresh") {
        GuidesScreen(dev.nullsect0r.ghostkit.guides.GuideBundle.bundled(), emptySet(), GuidePage.Home, {}, GuideActions())
    }

    // ---- Settings: empty sections, the background-location banner, lock unavailable, and every dialog. ----

    @Config(qualifiers = PHONE_XTALL)
    @Test fun settingsFresh() = shot("settings-fresh") {
        SettingsScreen(Settings(onboarded = true, carAddress = "00:11:22:33:44:55", carName = "Yukon", radarName = "V1G2-1234"), false, "0.2.1",
            SettingsActions(), lockAvailable = false, signaturesDate = "2026-12-01", updateStatus = "Up to date")
    }

    private val settings = Settings(onboarded = true)

    @Test fun settingsExportPassphrase() = dialog("settings-export-pass", { openFrozen(str(R.string.data_export)) }, frozenClock = true) {
        SettingsScreen(settings, true, "0.2.1", SettingsActions())
    }

    @Test fun settingsImportPassphrase() = dialog("settings-import-pass", { openFrozen(str(R.string.data_import)) }, frozenClock = true) {
        SettingsScreen(settings, true, "0.2.1", SettingsActions())
    }

    @Test fun settingsWipeConfirm() = dialog("settings-wipe", { compose.onNodeWithText(str(R.string.data_wipe), ignoreCase = true).performScrollTo().performClick() }) {
        SettingsScreen(settings, true, "0.2.1", SettingsActions())
    }

    @Test fun settingsNoScreenLock() = dialog("settings-no-screen-lock", { compose.onNodeWithText(str(R.string.lock_setting)).performScrollTo().performClick() }) {
        SettingsScreen(settings, true, "0.2.1", SettingsActions(), lockAvailable = false)
    }

    @Test fun settingsAddOnSearching() = dialog("settings-addon-searching", { compose.onNodeWithText(str(R.string.addon_radar)).performScrollTo().performClick() }) {
        SettingsScreen(settings, true, "0.2.1", SettingsActions(findAddOn = { _, _, _ -> }))
    }

    @Test fun settingsAddOnFound() = dialog("settings-addon-found", { compose.onNodeWithText(str(R.string.addon_esp32)).performScrollTo().performClick() }) {
        SettingsScreen(settings, true, "0.2.1", SettingsActions(findAddOn = { _, found, done -> found("24:6F:28:AA:BB:CC", "ghostsensor-7"); done() }))
    }

    @Test fun settingsAddOnNoneFound() = dialog("settings-addon-none", { compose.onNodeWithText(str(R.string.addon_radar)).performScrollTo().performClick() }) {
        SettingsScreen(settings, true, "0.2.1", SettingsActions())
    }

    @Test fun settingsCarPicker() = dialog("settings-car", { compose.onNodeWithText(str(R.string.set_car)).performScrollTo().performClick() }) {
        SettingsScreen(settings, true, "0.2.1", SettingsActions(bonded = { listOf(BondedDevice("00:11:22:33:44:55", "Yukon"), BondedDevice("66:77:88:99:AA:BB", "Pixel Buds")) }))
    }

    @Test fun settingsCarPickerEmpty() = dialog("settings-car-empty", { compose.onNodeWithText(str(R.string.set_car)).performScrollTo().performClick() }) {
        SettingsScreen(settings, true, "0.2.1", SettingsActions())
    }

    // ---- QR share: more pins than fit, and none at all. ----

    @Config(qualifiers = PHONE_TALL)
    @Test fun qrSheetEmpty() = shot("qr-sheet-empty") {
        Box(Modifier.background(Tokens.ink2)) { QrSheet(QrShare("gk1:${now / 1000}", 0, 0), {}, {}) }
    }

    @Config(qualifiers = PHONE_TALL)
    @Test fun qrSheetPartial() = shot("qr-sheet-partial") {
        val pins = (0 until 400).map { i -> pin(i, Category.entries[i % Category.entries.size]) }
        val (text, n) = dev.nullsect0r.ghostkit.data.PinShare.compact(pins, now)
        Box(Modifier.background(Tokens.ink2)) { QrSheet(QrShare(text, n, pins.size), {}, {}) }
    }
}
