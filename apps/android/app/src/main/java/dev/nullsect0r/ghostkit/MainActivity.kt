package dev.nullsect0r.ghostkit

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothManager
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings as AndroidSettings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.nullsect0r.ghostkit.core.alert.WatchlistEntry
import dev.nullsect0r.ghostkit.scan.Permissions
import dev.nullsect0r.ghostkit.service.Resume
import dev.nullsect0r.ghostkit.service.ScanService
import dev.nullsect0r.ghostkit.ui.ComingSoon
import dev.nullsect0r.ghostkit.ui.Shell
import dev.nullsect0r.ghostkit.ui.Tab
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

class MainActivity : ComponentActivity() {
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

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val g = graph
        if (g.settings.now.onboarded) startScanning()
        setContent {
            GhostKitTheme {
                val s by g.settings.flow.collectAsStateWithLifecycle()
                if (!s.onboarded) {
                    Onboarding(onAllow = { permissions.launch(Permissions.needed()) }, onNotNow = { g.settings.update { it.copy(onboarded = true) } })
                } else {
                    val live by g.scanner.state.collectAsStateWithLifecycle()
                    var sweep by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf<dev.nullsect0r.ghostkit.core.Category?>(null) }
                    var guidePage by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<GuidePage>(GuidePage.Home) }
                    var tab by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf(Tab.DETECTOR) }
                    var focus by remember { androidx.compose.runtime.mutableStateOf<MapFocus?>(null) }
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
                            ), m, updateText = updText?.takeIf { it.second }?.first)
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
                                wipe = ::wipe,
                                findAddOn = { kind, found, done ->
                                    val svc = if (kind == "radar") dev.nullsect0r.ghostkit.addon.radar.ValentineOneSource.SERVICE else dev.nullsect0r.ghostkit.addon.esp32.Esp32Source.SERVICE
                                    dev.nullsect0r.ghostkit.scan.GattLink.find(this, svc, 8_000, found, done)
                                },
                                bonded = ::bonded,
                                requestBackgroundLocation = { backgroundLocation.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION) },
                                openSource = { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/${BuildConfig.REPO}"))) },
                                checkUpdates = { g.scope.launch { StoreUpdates.checkNow(this@MainActivity) } },
                            ), m, watch, spots.values.toList(), pins.size, updText?.first, g.signatures.updated)
                        },
                        tab = tab, onTab = { tab = it },
                    )
                }
            }
        }
        handle(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handle(intent)
    }

    override fun onResume() {
        super.onResume()
        graph.scanner.reapply() // a permission or radio may have changed while we were away
    }

    private fun handle(i: Intent?) {
        if (i?.action == ACTION_RESUME_SCAN) { Resume.dismiss(this); startScanning() }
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
