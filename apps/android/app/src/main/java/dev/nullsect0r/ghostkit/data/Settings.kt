package dev.nullsect0r.ghostkit.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dev.nullsect0r.ghostkit.core.alert.AlertSettings
import dev.nullsect0r.ghostkit.core.scan.ScanMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class Settings(
    val onboarded: Boolean = false,
    /** The user's chosen mode (Walk by default). Drive may also be on temporarily: see [driveUntil]. */
    val mode: ScanMode = ScanMode.WALK,
    /** Scanning paused from the notification or the app. */
    val paused: Boolean = false,
    val alwaysOnFull: Boolean = false,
    val alerts: AlertSettings = AlertSettings(),
    /** The car's Bluetooth: connecting it switches to Drive; disconnecting returns 5 minutes later. */
    val carAddress: String? = null,
    val carName: String? = null,
    /** Add-ons (PLAN §5.1): a Valentine One Gen2 / V1connection LE, a ghostsensor ESP32. */
    val radarAddress: String? = null,
    val radarName: String? = null,
    val esp32Address: String? = null,
    val esp32Name: String? = null,
    /** Weekly signature-database updates from the public repository (PLAN §7; opt-out). */
    val signatureUpdates: Boolean = true,
    /** Optional app lock (PLAN §7): the phone's screen lock or biometrics to open the app. Alerts still arrive. */
    val appLock: Boolean = false,
    /** Guide checklist items done (ids from content/guides/checklists). */
    val guideDone: Set<String> = emptySet(),
    /** The map's "Your trips" layer (PLAN §5.2; off by default). */
    val mapTrips: Boolean = false,
    /** Submit confirmed fixed cameras to OpenStreetMap, one at a time after a review (PLAN §1 Sharing; off by default). */
    val osmSubmit: Boolean = false,
)

internal val Context.store by preferencesDataStore("settings")
private val KEY = stringPreferencesKey("settings_json")

/** Settings as one JSON document in DataStore; [now] is always current (read synchronously by the scanner). */
class SettingsRepo(private val ctx: Context, private val scope: CoroutineScope) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = false }
    private val _flow = MutableStateFlow(runBlocking { load() })
    val flow: StateFlow<Settings> = _flow
    val now: Settings get() = _flow.value

    private suspend fun load(): Settings = ctx.store.data.map { p ->
        p[KEY]?.let { runCatching { json.decodeFromString(Settings.serializer(), it) }.getOrNull() } ?: Settings()
    }.first().let { it.copy(alerts = it.alerts.migrated()) }

    fun update(f: (Settings) -> Settings) {
        val next = f(_flow.value)
        _flow.value = next
        scope.launch { ctx.store.edit { it[KEY] = json.encodeToString(Settings.serializer(), next) } }
    }
}
