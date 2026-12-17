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

class App : Application(), MemoryHolder {
    lateinit var graph: Graph
    override val memory: Memory get() = graph.memory

    override fun onCreate() {
        super.onCreate()
        graph = Graph(this)
        graph.scope.launch {
            graph.memory.load()
            graph.memory.retain()
        }
        RetentionWorker.schedule(this)
    }
}

/** An alert the user may still mark Real or False (from the notification or the live screen). */
data class Marked(val classification: Classification, val at: LatLon?, val pinId: String?, val timeMs: Long)

/** The app's singletons, created once (no DI framework). */
class Graph(val app: Application) {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val settings = SettingsRepo(app, scope)
    val signatures: SignatureDb by lazy { SignatureDb.bundled() }
    val classifier by lazy { Classifier(signatures) }
    val db: Db by lazy { Db.open(app) }
    val memory: Memory by lazy { Memory(db) }
    val scanner by lazy {
        ScanController(app, signatures, DetectionPipeline(
            classifier,
            settings = { settings.now.alerts },
            watchlist = { memory.watchlist.value },
            mutedAt = { c, here -> memory.mutedAt(c, here) },
        ))
    }
    val notifier by lazy { Notifier(app) }
    val drive = DriveTrigger()

    /** device key -> the latest detection of it, for Real/False (kept 1 hour). */
    val recent = ConcurrentHashMap<String, Marked>()

    fun remember(key: String, m: Marked) {
        recent[key] = m
        val cutoff = m.timeMs - 3_600_000
        recent.entries.removeIf { it.value.timeMs < cutoff }
    }
}

val android.content.Context.graph: Graph get() = (applicationContext as App).graph
