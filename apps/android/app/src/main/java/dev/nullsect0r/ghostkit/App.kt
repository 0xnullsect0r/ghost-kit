package dev.nullsect0r.ghostkit

import android.app.Application
import dev.nullsect0r.ghostkit.core.detect.Classifier
import dev.nullsect0r.ghostkit.core.detect.DetectionPipeline
import dev.nullsect0r.ghostkit.core.sig.SignatureDb
import dev.nullsect0r.ghostkit.data.SettingsRepo
import dev.nullsect0r.ghostkit.scan.ScanController
import dev.nullsect0r.ghostkit.service.Notifier
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.Dispatchers

class App : Application() {
    lateinit var graph: Graph

    override fun onCreate() {
        super.onCreate()
        graph = Graph(this)
    }
}

/** The app's singletons, created once (no DI framework). */
class Graph(val app: Application) {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val settings = SettingsRepo(app, scope)
    val signatures: SignatureDb by lazy { SignatureDb.bundled() }
    val classifier by lazy { Classifier(signatures) }
    val scanner by lazy {
        ScanController(app, signatures, DetectionPipeline(classifier, settings = { settings.now.alerts }, watchlist = { settings.now.watchlist }))
    }
    val notifier by lazy { Notifier(app) }
    val drive = dev.nullsect0r.ghostkit.service.DriveTrigger()
}

val android.content.Context.graph: Graph get() = (applicationContext as App).graph
