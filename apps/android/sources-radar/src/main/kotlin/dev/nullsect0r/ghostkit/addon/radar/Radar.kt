package dev.nullsect0r.ghostkit.addon.radar

import android.content.Context
import dev.nullsect0r.ghostkit.core.addon.AlertTable
import dev.nullsect0r.ghostkit.core.addon.Esp
import dev.nullsect0r.ghostkit.core.addon.RadarAlert
import dev.nullsect0r.ghostkit.scan.GattLink
import java.util.UUID

/**
 * The radar plug-in API (PLAN §5.1, M10): a detector reports whole alert tables. Valentine One Gen2 first; others
 * (Uniden, Escort, Cobra) only if a documented link exists.
 */
interface RadarSource {
    val name: String
    val connected: Boolean
    fun connect(address: String?)
    fun close()
}

/**
 * Valentine One Gen2 / V1connection LE over Bluetooth LE, using Valentine Research's published ESP protocol:
 * subscribe to "V1 out, client in (short)", ask for alert data, and read the alert tables.
 */
class ValentineOneSource(ctx: Context, private val onTable: (List<RadarAlert>) -> Unit) : RadarSource {
    override val name = "Valentine One"
    private val table = AlertTable()
    private val link = GattLink(ctx, SERVICE, V1_OUT, CLIENT_OUT,
        onReady = { it.send(Esp.request(Esp.REQ_START_ALERT_DATA)) },
        onData = { bytes -> Esp.parse(bytes).forEach { p -> if (p.fromV1) table.add(p)?.let(onTable) } })
    override val connected get() = link.connected

    override fun connect(address: String?) { if (address == null) link.close() else link.connect(address) }
    override fun close() { if (link.connected) link.send(Esp.request(Esp.REQ_STOP_ALERT_DATA)); link.close() }

    companion object {
        // From Valentine Research's AndroidESPLibrary2 (MIT): the V1connection LE service and its short characteristics.
        val SERVICE: UUID = UUID.fromString("92A0AFF4-9E05-11E2-AA59-F23C91AEC05E")
        val V1_OUT: UUID = UUID.fromString("92A0B2CE-9E05-11E2-AA59-F23C91AEC05E")
        val CLIENT_OUT: UUID = UUID.fromString("92A0B6D4-9E05-11E2-AA59-F23C91AEC05E")
    }
}
