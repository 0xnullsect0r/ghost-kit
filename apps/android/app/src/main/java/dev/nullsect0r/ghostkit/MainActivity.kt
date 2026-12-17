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
import dev.nullsect0r.ghostkit.ui.live.LiveActions
import dev.nullsect0r.ghostkit.ui.live.LiveScreen
import dev.nullsect0r.ghostkit.ui.onboarding.Onboarding
import dev.nullsect0r.ghostkit.ui.settings.BondedDevice
import dev.nullsect0r.ghostkit.ui.settings.SettingsActions
import dev.nullsect0r.ghostkit.ui.settings.SettingsScreen
import dev.nullsect0r.ghostkit.ui.theme.GhostKitTheme
import kotlinx.coroutines.delay
import java.util.UUID

class MainActivity : ComponentActivity() {
    private val permissions = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        graph.settings.update { it.copy(onboarded = true) }
        startScanning()
    }
    private val backgroundLocation = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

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
                    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
                    LaunchedEffect(Unit) { while (true) { delay(1000); now = System.currentTimeMillis() } }
                    Shell(
                        detector = { m ->
                            LiveScreen(live, s.mode, s.paused, now, LiveActions(
                                setMode = { mode -> g.settings.update { it.copy(mode = mode) }; startScanning() },
                                resume = { g.settings.update { it.copy(paused = false) }; startScanning() },
                                fix = ::fix,
                                watch = { d, action ->
                                    val label = "${d.latest.vendor} · ${d.latest.device}"
                                    val matcher = WatchlistEntry.Matcher(address = d.latest.advert.address, name = d.latest.advert.name.takeIf { d.latest.advert.address == null })
                                    g.settings.update { it.copy(watchlist = it.watchlist + WatchlistEntry(UUID.randomUUID().toString(), label, matcher, action)) }
                                },
                            ), m)
                        },
                        map = { m -> ComingSoon(R.string.tab_map, R.string.home_map_body, m) },
                        guides = { m -> ComingSoon(R.string.tab_guides, R.string.home_guides_body, m) },
                        settings = { m ->
                            SettingsScreen(s, Permissions.backgroundLocation(this), BuildConfig.VERSION_NAME, SettingsActions(
                                update = g.settings::update,
                                bonded = ::bonded,
                                requestBackgroundLocation = { backgroundLocation.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION) },
                                openSource = { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/${BuildConfig.REPO}"))) },
                            ), m)
                        },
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

    @SuppressLint("MissingPermission")
    private fun bonded(): List<BondedDevice> = runCatching {
        getSystemService(BluetoothManager::class.java).adapter.bondedDevices.map { BondedDevice(it.address, it.name ?: it.address) }.sortedBy { it.name }
    }.getOrDefault(emptyList())

    companion object {
        const val ACTION_RESUME_SCAN = "dev.nullsect0r.ghostkit.RESUME_SCAN"
    }
}
