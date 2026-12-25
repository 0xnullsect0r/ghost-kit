package dev.nullsect0r.ghostkit

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothManager
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings as AndroidSettings
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.compose.runtime.mutableStateOf
import androidx.fragment.app.FragmentActivity
import dev.nullsect0r.ghostkit.data.PinShare
import dev.nullsect0r.ghostkit.lock.AppLock
import dev.nullsect0r.ghostkit.ui.lock.LockScreen
import dev.nullsect0r.ghostkit.ui.settings.QrSheet
import dev.nullsect0r.ghostkit.ui.settings.QrShare
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.nullsect0r.ghostkit.core.alert.WatchlistEntry
import dev.nullsect0r.ghostkit.scan.Permissions
import dev.nullsect0r.ghostkit.service.Resume
import dev.nullsect0r.ghostkit.service.ScanService
import dev.nullsect0r.ghostkit.ui.ComingSoon
import dev.nullsect0r.ghostkit.ui.Shell
import dev.nullsect0r.ghostkit.ui.Tab
import dev.nullsect0r.ghostkit.guides.GhostScore
import dev.nullsect0r.ghostkit.ui.live.LiveActions
import dev.nullsect0r.ghostkit.ui.live.LiveScreen
import dev.nullsect0r.ghostkit.ui.onboarding.Onboarding
import dev.nullsect0r.ghostkit.ui.settings.BondedDevice
import dev.nullsect0r.ghostkit.ui.settings.SettingsActions
import dev.nullsect0r.ghostkit.ui.settings.SettingsScreen
import dev.nullsect0r.ghostkit.ui.theme.GhostKitTheme
import kotlinx.coroutines.delay
import java.util.UUID
import kotlinx.coroutines.launch
import dev.nullsect0r.ghostkit.data.Db
import dev.nullsect0r.ghostkit.data.DbKey
import dev.nullsect0r.ghostkit.data.Gkx
import dev.nullsect0r.ghostkit.data.PinFeed
import dev.nullsect0r.ghostkit.packs.PackWorker
import dev.nullsect0r.ghostkit.ui.guides.GuideActions
import dev.nullsect0r.ghostkit.ui.guides.GuidePage
import dev.nullsect0r.ghostkit.ui.guides.GuidesScreen
import dev.nullsect0r.ghostkit.ui.live.SweepScreen
import dev.nullsect0r.ghostkit.ui.map.MapActions
import dev.nullsect0r.ghostkit.ui.map.MapFocus
import dev.nullsect0r.ghostkit.ui.map.MapLayers
import dev.nullsect0r.ghostkit.ui.map.MapScreen

/**
 * A FragmentActivity (still a ComponentActivity, so Compose and edge-to-edge are unchanged) because the system
 * BiometricPrompt behind the optional app lock needs one.
 */
class MainActivity : FragmentActivity() {
    private val permissions = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        graph.settings.update { it.copy(onboarded = true) }
        startScanning()
    }
    private val backgroundLocation = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }
    private var pendingPass: CharArray? = null
    private val exportTo = registerForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        val p = pendingPass ?: return@registerForActivityResult; pendingPass = null
        if (uri != null) graph.scope.launch {
            val ok = runCatching { contentResolver.openOutputStream(uri)!!.use { it.write(Gkx.encrypt(graph.memory.backup(), p)) } }.isSuccess
            p.fill(' ')
            toast(if (ok) getString(R.string.data_done_export) else getString(R.string.data_failed_import))
        }
    }
    private val importFrom = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val p = pendingPass ?: return@registerForActivityResult; pendingPass = null
        if (uri != null) graph.scope.launch {
            val n = runCatching { graph.memory.restore(Gkx.decrypt(contentResolver.openInputStream(uri)!!.use { it.readBytes() }, p)) }.getOrNull()
            p.fill(' ')
            toast(if (n != null) getString(R.string.data_done_import, n) else getString(R.string.data_failed_import))
        }
    }

    /** A friend's pin file (PLAN §7). Read at most just over the cap: anything bigger is refused unparsed. */
    private val importPinsFrom = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) graph.scope.launch {
            val bytes = runCatching { contentResolver.openInputStream(uri)!!.use { readCapped(it, PinShare.MAX_BYTES + 1) } }.getOrNull()
            importPins(bytes)
        }
    }
    private var qr by mutableStateOf<QrShare?>(null)

    @OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val g = graph
        if (g.settings.now.onboarded) startScanning()
        setContent {
            GhostKitTheme {
                val s by g.settings.flow.collectAsStateWithLifecycle()
                val locked by AppLock.locked.collectAsStateWithLifecycle()
                if (s.appLock && locked) {
                    // Only the screens are gated: the scanner, its notifications and their actions carry on.
                    LockScreen(onUnlock = ::unlock)
                    LaunchedEffect(Unit) { unlock() }
                    return@GhostKitTheme
                }
                if (!s.onboarded) {
                    Onboarding(onAllow = { permissions.launch(Permissions.needed()) }, onNotNow = { g.settings.update { it.copy(onboarded = true) } })
                } else {
                    val live by g.scanner.state.collectAsStateWithLifecycle()
                    var sweep by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf<dev.nullsect0r.ghostkit.core.Category?>(null) }
                    var guidePage by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<GuidePage>(GuidePage.Home) }
                    var tab by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf(Tab.DETECTOR) }
                    var focus by remember { androidx.compose.runtime.mutableStateOf<MapFocus?>(null) }
                    val score = remember(s.guideDone) { GhostScore.overall(g.guides, s.guideDone) }
                    val osmSignedIn by g.osm.signedIn.collectAsStateWithLifecycle()
                    val osmResult by g.osm.lastSignIn.collectAsStateWithLifecycle()
                    LaunchedEffect(osmResult) {
                        osmResult?.let { r ->
                            toast(getString(when (r) {
                                dev.nullsect0r.ghostkit.osm.Osm.SignIn.OK -> R.string.osm_signed_in
                                dev.nullsect0r.ghostkit.osm.Osm.SignIn.DENIED -> R.string.osm_sign_in_denied
                                dev.nullsect0r.ghostkit.osm.Osm.SignIn.FAILED -> R.string.osm_sign_in_failed
                            }))
                            g.osm.lastSignIn.value = null
                        }
                    }
                    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
                    LaunchedEffect(Unit) { while (true) { delay(1000); now = System.currentTimeMillis() } }
                    LaunchedEffect(Unit) { StoreUpdates.onLaunch(this@MainActivity) }
                    val upd by StoreUpdates.state.collectAsStateWithLifecycle()
                    val updText = updateText(upd)
                    sweep?.let { k ->
                        androidx.activity.compose.BackHandler { sweep = null }
                        SweepScreen(k, live, now, onBack = { sweep = null })
                        return@GhostKitTheme
                    }
                    Shell(
                        detector = { m ->
                            LiveScreen(live, s.mode, s.paused, now, LiveActions(
                                setMode = { mode -> g.settings.update { it.copy(mode = mode) }; startScanning() },
                                resume = { g.settings.update { it.copy(paused = false) }; startScanning() },
                                fix = ::fix,
                                sweep = { k -> sweep = k },
                                watch = { d, action ->
                                    val label = "${d.latest.vendor} · ${d.latest.device}"
                                    val matcher = WatchlistEntry.Matcher(address = d.latest.advert.address, name = d.latest.advert.name.takeIf { d.latest.advert.address == null })
                                    g.scope.launch { g.memory.addWatch(WatchlistEntry(UUID.randomUUID().toString(), label, matcher, action)) }
                                },
                                mark = { d, real ->
                                    val m = g.recent[d.key]
                                    g.scope.launch { g.memory.mark(d.latest, m?.at ?: g.scanner.location.here, real, m?.pinId) }
                                },
                                update = { g.scope.launch { StoreUpdates.install(this@MainActivity) } },
                                canShowOnMap = { d -> placeOf(d.key) != null },
                                showOnMap = { d -> placeOf(d.key)?.let { focus = it; tab = Tab.MAP } },
                                openGuides = { guidePage = GuidePage.Home; tab = Tab.GUIDES },
                            ), m, updateText = updText?.takeIf { it.second }?.first, score = score)
                        },
                        map = { m ->
                            val pins by g.memory.pins.collectAsStateWithLifecycle()
                            val spots by g.memory.spots.collectAsStateWithLifecycle()
                            val cams by g.cameras.collectAsStateWithLifecycle()
                            val installed by g.packs.installed.collectAsStateWithLifecycle()
                            val progress by g.packProgress.collectAsStateWithLifecycle()
                            val here = g.scanner.location.here
                            // Your trips: read when the layer is on, refreshed each minute while the map is open.
                            val trips by androidx.compose.runtime.produceState(emptyList<dev.nullsect0r.ghostkit.core.memory.TripLine>(), s.mapTrips) {
                                while (s.mapTrips) {
                                    value = runCatching { kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { g.memory.tripLines() } }.getOrDefault(value)
                                    delay(60_000)
                                }
                            }
                            MapScreen(
                                MapLayers(g.packs.basemaps, cams, pins.values.toList(), spots.values.toList(), here, trips = trips, showTrips = s.mapTrips),
                                g.packs.bundledRegions, installed.map { it.region }.toSet(), progress,
                                here?.let { g.packs.regionAt(it) }, now,
                                MapActions(
                                    download = { r -> g.packProgress.value = g.packProgress.value + (r.id to 0f); PackWorker.start(this, r.id) },
                                    cancel = { r -> PackWorker.cancel(this, r.id); g.packProgress.value = g.packProgress.value - r.id },
                                    delete = { r -> g.packs.delete(r.id); g.reloadCameras() },
                                    markPin = { p, real -> g.scope.launch { g.memory.markPin(p, real) } },
                                    deletePin = { p -> g.scope.launch { g.memory.removePin(p.id) } },
                                    routeAround = ::routeAround,
                                    undoSpot = { sp -> g.scope.launch { g.memory.undoSpot(sp.id) } },
                                    showTrips = { on -> g.settings.update { it.copy(mapTrips = on) } },
                                ), m, blindspotInstalled = Blindspot.installed(this),
                                focus = focus, onFocused = { focus = null },
                                osm = dev.nullsect0r.ghostkit.ui.map.OsmHooks(
                                    enabled = s.osmSubmit && dev.nullsect0r.ghostkit.osm.Osm.available,
                                    signedIn = osmSignedIn,
                                    signIn = { g.osm.signIn(this) },
                                    nearby = { p -> g.osm.nearby(p) },
                                    submit = { p, t, c -> g.osm.submit(p, t, c) },
                                    openNode = { id -> runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(dev.nullsect0r.ghostkit.osm.Osm.nodeUrl(id)))) } },
                                ),
                                startAt = installed.firstOrNull()?.box?.let { b -> dev.nullsect0r.blindspot.core.geo.LatLon((b.south + b.north) / 2, (b.west + b.east) / 2) },
                            )
                        },
                        guides = { m ->
                            androidx.activity.compose.BackHandler(enabled = guidePage != GuidePage.Home) { guidePage = GuidePage.Home }
                            GuidesScreen(g.guides, s.guideDone, guidePage, { guidePage = it }, GuideActions(
                                toggle = { id, on -> g.settings.update { it.copy(guideDone = if (on) it.guideDone + id else it.guideDone - id) } },
                                action = { a ->
                                    when (a) {
                                        "tracker_sweep" -> sweep = dev.nullsect0r.ghostkit.core.Category.TRACKER
                                        "camera_sweep" -> sweep = dev.nullsect0r.ghostkit.core.Category.CAMERA
                                        "call_hotline" -> runCatching { startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:18007997233"))) }
                                    }
                                },
                                openWeb = { url -> runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) } },
                            ), m)
                        },
                        settings = { m ->
                            val watch by g.memory.watchlist.collectAsStateWithLifecycle()
                            val spots by g.memory.spots.collectAsStateWithLifecycle()
                            val pins by g.memory.pins.collectAsStateWithLifecycle()
                            SettingsScreen(s, Permissions.backgroundLocation(this) || !Permissions.backgroundLocationDeclared(this), BuildConfig.VERSION_NAME, SettingsActions(
                                update = { f -> g.settings.update(f); dev.nullsect0r.ghostkit.sigupdate.SignatureUpdates.schedule(this, g.settings.now.signatureUpdates) },
                                removeWatch = { id -> g.scope.launch { g.memory.removeWatch(id) } },
                                undoSpot = { id -> g.scope.launch { g.memory.undoSpot(id) } },
                                removeSpot = { id -> g.scope.launch { g.memory.removeSpot(id) } },
                                exportBackup = { p -> pendingPass = p; exportTo.launch("ghostkit-${java.time.LocalDate.now()}.gkx") },
                                importBackup = { p -> pendingPass = p; importFrom.launch(arrayOf("*/*")) },
                                sharePins = ::sharePins,
                                exportCapture = ::exportCapture,
                                showQr = {
                                    val all = g.memory.pins.value.values
                                    if (all.isEmpty()) toast(getString(R.string.qr_none))
                                    else PinShare.compact(all, System.currentTimeMillis()).let { (t, n) -> qr = QrShare(t, n, all.size) }
                                },
                                importPins = { importPinsFrom.launch(arrayOf("application/geo+json", "application/json", "text/plain", "*/*")) },
                                pastePins = ::pastePins,
                                setAppLock = ::setAppLock,
                                wipe = ::wipe,
                                findAddOn = { kind, found, done ->
                                    val svc = if (kind == "radar") dev.nullsect0r.ghostkit.addon.radar.ValentineOneSource.SERVICE else dev.nullsect0r.ghostkit.addon.esp32.Esp32Source.SERVICE
                                    dev.nullsect0r.ghostkit.scan.GattLink.find(this, svc, 8_000, found, done)
                                },
                                bonded = ::bonded,
                                requestBackgroundLocation = { backgroundLocation.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION) },
                                openSource = { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/${BuildConfig.REPO}"))) },
                                checkUpdates = { g.scope.launch { StoreUpdates.checkNow(this@MainActivity) } },
                                osmSignIn = { g.osm.signIn(this) },
                                osmSignOut = { g.osm.signOut() },
                            ), m, watch, spots.values.toList(), pins.size, updText?.first, g.signatures.updated, lockAvailable = AppLock.available(this),
                                osmAvailable = dev.nullsect0r.ghostkit.osm.Osm.available, osmSignedIn = osmSignedIn)
                        },
                        tab = tab, onTab = { tab = it },
                    )
                    qr?.let { share ->
                        androidx.compose.material3.ModalBottomSheet(onDismissRequest = { qr = null },
                            sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true),
                            containerColor = dev.nullsect0r.ghostkit.ui.theme.Tokens.ink2, shape = androidx.compose.ui.graphics.RectangleShape) {
                            QrSheet(share, onCopy = { copyText(share.text) }, onClose = { qr = null })
                        }
                    }
                }
            }
        }
        handle(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handle(intent)
    }

    override fun onStart() {
        super.onStart()
        // The screen lock was removed since the lock was turned on: there's nothing to unlock with, so it goes off.
        if (graph.settings.now.appLock && !AppLock.available(this)) graph.settings.update { it.copy(appLock = false) }
        AppLock.onStart(graph.settings.now.appLock)
        hideFromRecents(graph.settings.now.appLock)
    }

    override fun onStop() {
        super.onStop()
        AppLock.onStop()
    }

    private fun unlock() = AppLock.unlock(this, getString(R.string.lock_prompt_title), getString(R.string.lock_prompt_sub))

    /** On only after the prompt succeeds, so nobody locks themselves out with a lock that doesn't work. */
    private fun setAppLock(on: Boolean) {
        if (!on) { graph.settings.update { it.copy(appLock = false) }; hideFromRecents(false); return }
        AppLock.prompt(this, getString(R.string.lock_prompt_title), getString(R.string.lock_prompt_on)) { ok ->
            if (ok) { AppLock.unlockNow(); graph.settings.update { it.copy(appLock = true) }; hideFromRecents(true) }
        }
    }

    /** With the lock on, the recent-apps thumbnail doesn't show the app's screens (Android 13+). */
    private fun hideFromRecents(hide: Boolean) {
        if (android.os.Build.VERSION.SDK_INT >= 33) setRecentsScreenshotEnabled(!hide)
    }

    private suspend fun importPins(bytes: ByteArray?) {
        val r = runCatching { graph.memory.importShared(PinShare.read(bytes!!, System.currentTimeMillis()).pins) }.getOrNull()
        toast(if (r != null) resources.getQuantityString(R.plurals.data_imported_pins, r.added, r.added, r.duplicates + r.expired) else getString(R.string.data_import_pins_failed))
    }

    /** The text of a Ghost Kit QR code, copied from any QR reader. */
    private fun pastePins() {
        val clip = getSystemService(android.content.ClipboardManager::class.java).primaryClip
        val text = clip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(this)?.toString()
        if (text.isNullOrBlank()) { toast(getString(R.string.data_paste_pins_empty)); return }
        graph.scope.launch { importPins(text.toByteArray()) }
    }

    private fun copyText(text: String) {
        getSystemService(android.content.ClipboardManager::class.java).setPrimaryClip(android.content.ClipData.newPlainText(getString(R.string.qr_title), text))
        if (android.os.Build.VERSION.SDK_INT < 33) toast(getString(R.string.qr_copied)) // newer Android shows its own
    }

    private fun readCapped(input: java.io.InputStream, max: Int): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        val buf = ByteArray(8192)
        while (out.size() < max) {
            val n = input.read(buf, 0, minOf(buf.size, max - out.size()))
            if (n < 0) break
            out.write(buf, 0, n)
        }
        return out.toByteArray()
    }

    override fun onResume() {
        super.onResume()
        graph.scanner.reapply() // a permission or radio may have changed while we were away
    }

    private fun handle(i: Intent?) {
        if (i?.action == ACTION_RESUME_SCAN) { Resume.dismiss(this); startScanning() }
        // The OpenStreetMap sign-in coming back from the browser (docs/spec/osm.md).
        val data = i?.data
        if (i != null && data != null && i.action == Intent.ACTION_VIEW && graph.osm.isRedirect(data)) {
            i.data = null // handled once, not again on recreation
            graph.scope.launch { graph.osm.onRedirect(data) }
        }
    }

    /** From the foreground, where Android allows starting a location/connected-device service. */
    private fun startScanning() {
        if (!graph.settings.now.paused) ScanService.start(this)
    }

    private fun fix(why: String) {
        val i = when (why) {
            "bluetooth_off" -> Intent(AndroidSettings.ACTION_BLUETOOTH_SETTINGS)
            "location_off" -> Intent(AndroidSettings.ACTION_LOCATION_SOURCE_SETTINGS)
            else -> Intent(AndroidSettings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))
        }
        if (why == "permission") permissions.launch(Permissions.needed()) else runCatching { startActivity(i) }
    }

    /** The update state as (text, offer an install button). Play/F-Droid builds always have nothing to say. */
    private fun updateText(s: Any): Pair<String, Boolean>? = updateTextFor(this, s)

    /** Hand-off to Blindspot (PLAN §4): a geo: intent to its own package, asking it to avoid Ghost Kit's pins. */
    private fun routeAround(p: dev.nullsect0r.blindspot.core.geo.LatLon, label: String) {
        if (!Blindspot.installed(this)) { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(Blindspot.SITE))); return }
        runCatching { startActivity(Blindspot.routeIntent(p, label)) }
    }

    /** Where a live detection is on the map: its pin, else where it was last heard. Null if it has no place. */
    private fun placeOf(key: String): MapFocus? {
        val m = graph.recent[key] ?: return null
        val pin = m.pinId?.let { graph.memory.pins.value[it] }
        return (pin?.pos ?: m.at)?.let { MapFocus(it, pin?.id) }
    }

    private fun toast(msg: String) = runOnUiThread { android.widget.Toast.makeText(this, msg, android.widget.Toast.LENGTH_LONG).show() }

    /** Pins as a GeoJSON file through the share sheet (PLAN §7 sharing: file to friends, nothing to a server). */
    /** A field capture of the unrecognised devices heard in the last few minutes (PLAN §6), shared as JSON text. */
    private fun exportCapture() {
        val g = graph
        g.scanner.unmatchedHeard { heard ->
            val cap = dev.nullsect0r.ghostkit.core.capture.FieldCapture.build(heard, BuildConfig.VERSION_NAME,
                g.signatures.updated, java.time.LocalDate.now().toString())
            val text = dev.nullsect0r.ghostkit.core.capture.FieldCapture.toJson(cap)
            runOnUiThread {
                if (cap.devices.isEmpty()) { toast(getString(R.string.capture_none)); return@runOnUiThread }
                val dir = java.io.File(cacheDir, "share").apply { mkdirs() }
                val f = java.io.File(dir, "ghostkit-capture-${cap.date}.json").apply { writeText(text) }
                val uri = androidx.core.content.FileProvider.getUriForFile(this, "$packageName.files", f)
                startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("application/json")
                    .putExtra(Intent.EXTRA_STREAM, uri).putExtra(Intent.EXTRA_TEXT, text)
                    .putExtra(Intent.EXTRA_SUBJECT, getString(R.string.capture_subject, cap.devices.size))
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION), getString(R.string.data_capture)))
            }
        }
    }

    private fun sharePins() {
        val dir = java.io.File(cacheDir, "share").apply { mkdirs() }
        val f = java.io.File(dir, "ghostkit-pins.geojson")
        f.writeText(PinFeed.write(graph.memory.pins.value.values, System.currentTimeMillis()))
        val uri = androidx.core.content.FileProvider.getUriForFile(this, "$packageName.files", f)
        startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("application/geo+json").putExtra(Intent.EXTRA_STREAM, uri)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION), getString(R.string.data_share_pins)))
    }

    /** "Wipe everything" (PLAN §7): the database, its key, settings and caches; then a fresh start. */
    private fun wipe() {
        ScanService.stop(this)
        graph.scanner.stop()
        runCatching { graph.memory.close() }
        deleteDatabase(Db.NAME)
        DbKey.delete(this)
        dev.nullsect0r.ghostkit.data.OsmToken.delete(this)
        java.io.File(filesDir, "datastore").deleteRecursively()
        cacheDir.deleteRecursively()
        androidx.work.WorkManager.getInstance(this).cancelAllWork()
        getSystemService(android.app.NotificationManager::class.java).cancelAll()
        val restart = Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        startActivity(restart)
        finishAffinity()
        Runtime.getRuntime().exit(0)
    }

    @SuppressLint("MissingPermission")
    private fun bonded(): List<BondedDevice> = runCatching {
        getSystemService(BluetoothManager::class.java).adapter.bondedDevices.map { BondedDevice(it.address, it.name ?: it.address) }.sortedBy { it.name }
    }.getOrDefault(emptyList())

    companion object {
        const val ACTION_RESUME_SCAN = "dev.nullsect0r.ghostkit.RESUME_SCAN"
    }
}
