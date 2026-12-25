package dev.nullsect0r.ghostkit

import android.app.Application
import dev.nullsect0r.blindspot.core.geo.LatLon
import dev.nullsect0r.ghostkit.core.detect.Classification
import dev.nullsect0r.ghostkit.core.detect.Classifier
import dev.nullsect0r.ghostkit.core.detect.DetectionPipeline
import dev.nullsect0r.ghostkit.core.sig.SignatureDb
import dev.nullsect0r.ghostkit.data.Db
import dev.nullsect0r.ghostkit.data.Memory
import dev.nullsect0r.ghostkit.data.MemoryHolder
import dev.nullsect0r.ghostkit.data.RetentionWorker
import dev.nullsect0r.ghostkit.data.SettingsRepo
import dev.nullsect0r.ghostkit.scan.ScanController
import dev.nullsect0r.ghostkit.service.DriveTrigger
import dev.nullsect0r.ghostkit.service.Notifier
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

open class App : Application(), MemoryHolder {
    lateinit var graph: Graph
    override val memory: Memory get() = graph.memory

    override fun onCreate() {
        super.onCreate()
        graph = Graph(this)
        graph.scope.launch {
            graph.memory.load()
            graph.memory.retain()
        }
        graph.reloadCameras()
        graph.refreshDeltas()
        // Blindspot re-reads the pins whenever they change.
        graph.scope.launch { graph.memory.pins.collect { dev.nullsect0r.ghostkit.share.BlindspotLink.pinsChanged(this@App) } }
        RetentionWorker.schedule(this)
        dev.nullsect0r.ghostkit.sigupdate.SignatureUpdates.schedule(this, graph.settings.now.signatureUpdates)
    }
}

/** An alert the user may still mark Real or False (from the notification or the live screen). */
data class Marked(val classification: Classification, val at: LatLon?, val pinId: String?, val timeMs: Long)

/** The app's singletons, created once (no DI framework). */
class Graph(val app: Application, memoryOverride: Memory? = null) {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val settings = SettingsRepo(app, scope)
    val signatures: SignatureDb by lazy { dev.nullsect0r.ghostkit.sigupdate.SignatureUpdates.best(app) }
    val classifier by lazy { Classifier(signatures) }
    val db: Db by lazy { Db.open(app) }
    val memory: Memory by lazy { memoryOverride ?: Memory(db) }
    val scanner by lazy {
        ScanController(app, signatures, DetectionPipeline(
            classifier,
            settings = { settings.now.alerts },
            watchlist = { memory.watchlist.value },
            mutedAt = { c, here -> memory.mutedAt(c, here) },
        ))
    }
    val notifier by lazy { Notifier(app) }
    val guides by lazy { dev.nullsect0r.ghostkit.guides.GuideBundle.bundled() }
    val drive = DriveTrigger(app)
    val addOns by lazy { dev.nullsect0r.ghostkit.service.AddOns(app) }
    val http by lazy { dev.nullsect0r.ghostkit.packs.Http() }
    /** OpenStreetMap submission (docs/spec/osm.md). */
    val osm by lazy { dev.nullsect0r.ghostkit.osm.Osm(app) { memory } }
    val packs by lazy { dev.nullsect0r.ghostkit.packs.PackStore(app) }
    /** region -> download progress 0..1 */
    val packProgress = kotlinx.coroutines.flow.MutableStateFlow<Map<String, Float>>(emptyMap())
    private val _cameras = kotlinx.coroutines.flow.MutableStateFlow<List<dev.nullsect0r.blindspot.core.model.Camera>>(emptyList())
    /** ALPR cameras from the installed packs (OpenStreetMap / DeFlock via Blindspot's pipeline), merged by the engine. */
    val cameras: kotlinx.coroutines.flow.StateFlow<List<dev.nullsect0r.blindspot.core.model.Camera>> = _cameras

    fun reloadCameras() { scope.launch { _cameras.value = runCatching { packs.cameras() }.getOrDefault(emptyList()) } }

    /** Fresh camera deltas for installed packs (small files; at most every 6 hours). */
    fun refreshDeltas() = scope.launch(Dispatchers.IO) {
        for (m in packs.installed.value) {
            val f = packs.file(m.region, "delta.json.gz")
            if (f.exists() && System.currentTimeMillis() - f.lastModified() < 6 * 3_600_000) continue
            runCatching { f.writeBytes(http.get(dev.nullsect0r.ghostkit.packs.PackWorker.BASE + "${m.region}/cameras-${m.region}.delta.json.gz")) }
        }
        reloadCameras()
    }

    /** device key -> the latest detection of it, for Real/False (kept 1 hour). */
    val recent = ConcurrentHashMap<String, Marked>()

    fun remember(key: String, m: Marked) {
        recent[key] = m
        val cutoff = m.timeMs - 3_600_000
        recent.entries.removeIf { it.value.timeMs < cutoff }
    }
}

val android.content.Context.graph: Graph get() = (applicationContext as App).graph
