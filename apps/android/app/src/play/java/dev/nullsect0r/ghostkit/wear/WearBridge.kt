package dev.nullsect0r.ghostkit.wear

import android.content.Context
import com.google.android.gms.wearable.CapabilityClient
import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.PutDataMapRequest
import com.google.android.gms.wearable.Wearable
import com.google.android.gms.wearable.WearableListenerService
import dev.nullsect0r.ghostkit.core.detect.Classification
import dev.nullsect0r.ghostkit.core.scan.ScanMode
import dev.nullsect0r.ghostkit.core.wear.WearProtocol
import dev.nullsect0r.ghostkit.graph
import dev.nullsect0r.ghostkit.service.ScanService
import kotlinx.coroutines.launch

/**
 * Play build: the watch app over the Wearable Data Layer (PLAN §5.6). Alerts go as messages to watches that have
 * Ghost Kit (then the phone's notification stays local, so the watch doesn't buzz twice); the tile and complication
 * read a state data item. Failures are silent: the phone never depends on the watch.
 */
object WearBridge {
    @Volatile private var watchNodes: Set<String> = emptySet()
    @Volatile private var checkedAt = 0L

    private fun refreshNodes(ctx: Context) {
        val now = System.currentTimeMillis()
        if (now - checkedAt < 60_000) return
        checkedAt = now
        Wearable.getCapabilityClient(ctx).getCapability(WearProtocol.CAPABILITY, CapabilityClient.FILTER_REACHABLE)
            .addOnSuccessListener { info -> watchNodes = info.nodes.map { it.id }.toSet() }
    }

    fun alert(ctx: Context, key: String, c: Classification, title: String, body: String, confidence: Int): Boolean {
        refreshNodes(ctx)
        val nodes = watchNodes
        if (nodes.isEmpty()) return false
        val payload = WearProtocol.encode(WearProtocol.Alert.serializer(),
            WearProtocol.Alert(key, c.category.name.lowercase(), title, body.lineSequence().drop(1).firstOrNull() ?: "", confidence, c.advert.timeMs))
        val mc = Wearable.getMessageClient(ctx)
        nodes.forEach { n -> runCatching { mc.sendMessage(n, WearProtocol.ALERT, payload) } }
        return true
    }

    fun state(ctx: Context, mode: String, paused: Boolean, lastTitle: String?, lastTimeMs: Long?, today: Int) {
        runCatching {
            val s = WearProtocol.State(mode, paused, lastTitle, lastTimeMs, today, System.currentTimeMillis())
            val req = PutDataMapRequest.create(WearProtocol.STATE).apply {
                dataMap.putByteArray("state", WearProtocol.encode(WearProtocol.State.serializer(), s))
            }.asPutDataRequest().setUrgent()
            Wearable.getDataClient(ctx).putDataItem(req)
        }
    }
}

/** Watch → phone: Real / False on an alert, and mode switches from the tile. */
class WearListener : WearableListenerService() {
    override fun onMessageReceived(e: MessageEvent) {
        val g = applicationContext.graph
        when (e.path) {
            WearProtocol.MARK -> WearProtocol.decode(WearProtocol.Mark.serializer(), e.data)?.let { m ->
                val r = g.recent[m.key] ?: return
                g.scope.launch { g.memory.mark(r.classification, r.at, m.real, r.pinId) }
            }
            WearProtocol.MODE -> WearProtocol.decode(WearProtocol.Mode.serializer(), e.data)?.let { m ->
                val mode = ScanMode.entries.firstOrNull { it.name.equals(m.mode, true) } ?: return
                if (mode != ScanMode.DRIVE) g.drive.clear()
                g.settings.update { it.copy(mode = mode, paused = false) }
            }
        }
    }
}
