package dev.nullsect0r.ghostkit.ui.live

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.BluetoothDisabled
import androidx.compose.material.icons.outlined.LocationOff
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.PauseCircle
import androidx.compose.material.icons.outlined.Sensors
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.nullsect0r.ghostkit.R
import dev.nullsect0r.ghostkit.core.Category
import dev.nullsect0r.ghostkit.core.alert.AlertSettings
import dev.nullsect0r.ghostkit.core.alert.CategoryMode
import dev.nullsect0r.ghostkit.core.alert.Trend
import dev.nullsect0r.ghostkit.core.alert.WatchlistEntry
import dev.nullsect0r.ghostkit.core.detect.AccessPoint
import dev.nullsect0r.ghostkit.core.detect.LiveDevice
import dev.nullsect0r.ghostkit.core.detect.LiveList
import dev.nullsect0r.ghostkit.core.scan.ScanMode
import dev.nullsect0r.ghostkit.core.scan.WifiHealth
import dev.nullsect0r.ghostkit.scan.LiveState
import dev.nullsect0r.ghostkit.ui.icon
import dev.nullsect0r.ghostkit.ui.label
import dev.nullsect0r.ghostkit.ui.theme.Banner
import dev.nullsect0r.ghostkit.ui.theme.ButtonKind
import dev.nullsect0r.ghostkit.ui.theme.Chip
import dev.nullsect0r.ghostkit.ui.theme.GkButton
import dev.nullsect0r.ghostkit.ui.theme.LabelRule
import dev.nullsect0r.ghostkit.ui.theme.ListRow
import dev.nullsect0r.ghostkit.ui.theme.Rule
import dev.nullsect0r.ghostkit.ui.theme.Segmented
import dev.nullsect0r.ghostkit.ui.theme.StateView
import dev.nullsect0r.ghostkit.ui.theme.Tokens
import dev.nullsect0r.ghostkit.ui.theme.Type
import kotlin.math.roundToInt

/** Callbacks from the live screen; the activity wires them to the graph. */
data class LiveActions(
    val setMode: (ScanMode) -> Unit = {},
    val resume: () -> Unit = {},
    val fix: (String) -> Unit = {},
    val watch: (LiveDevice, WatchlistEntry.Action) -> Unit = { _, _ -> },
    val mark: (LiveDevice, Boolean) -> Unit = { _, _ -> },
    val sweep: (Category) -> Unit = {},
    val update: () -> Unit = {},
    /** The detection has a place (its pin or where it was heard), so "Show on map" can go there. */
    val canShowOnMap: (LiveDevice) -> Boolean = { false },
    val showOnMap: (LiveDevice) -> Unit = {},
    val openGuides: () -> Unit = {},
)

/**
 * The live screen (PLAN §5.1): the mode, what's wrong with the radios (with a fix), category filters, and the
 * devices sorted by threat and then proximity. Tap one for why it matched, its signal history and actions.
 * The overall ghost score (PLAN §5.3) sits under the list, so it never pushes a detection down.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiveScreen(state: LiveState, chosenMode: ScanMode, paused: Boolean, nowMs: Long, actions: LiveActions, modifier: Modifier = Modifier, updateText: String? = null, score: Int? = null,
               alerts: AlertSettings = AlertSettings()) {
    var filter by rememberSaveable { mutableStateOf<Category?>(null) }
    var open by remember { mutableStateOf<String?>(null) }
    var trackersOpen by rememberSaveable { mutableStateOf(false) }
    var wifiOpen by rememberSaveable { mutableStateOf(false) }
    // Bluetooth and Wi-Fi detections in one list; consumer trackers collapse into one row (or stay hidden).
    val view = LiveList.arrange(state.devices.filter { filter == null || it.latest.category == filter },
        if (filter == null) alerts else alerts.copy(groupTrackers = false))
    val devices = view.top
    Column(modifier.fillMaxSize().background(Tokens.ink)) {
        Column(Modifier.padding(horizontal = Tokens.space3).padding(top = Tokens.space3)) {
            Segmented(
                listOf(ScanMode.WALK to stringResource(R.string.mode_walk), ScanMode.DRIVE to stringResource(R.string.mode_drive),
                    ScanMode.LOW_POWER to stringResource(R.string.mode_low_power)),
                chosenMode, actions.setMode, Modifier.fillMaxWidth(),
            )
            if (state.mode != chosenMode && state.running) {
                Text(stringResource(R.string.live_auto_drive), style = Type.small, color = Tokens.paper, modifier = Modifier.padding(top = Tokens.space2))
            }
            Spacer(Modifier.height(Tokens.space2))
            updateText?.let { Banner(it, Icons.Outlined.Sensors, action = stringResource(R.string.update_install), onAction = actions.update); Spacer(Modifier.height(Tokens.space2)) }
            when {
                paused -> Banner(stringResource(R.string.live_paused), Icons.Outlined.PauseCircle, action = stringResource(R.string.action_resume), onAction = actions.resume)
                else -> state.problems.entries.firstOrNull()?.let { (radio, why) ->
                    val (text, icon) = problemText(radio, why)
                    Banner(text, icon, tone = Tokens.danger, action = stringResource(R.string.action_fix), onAction = { actions.fix(why) })
                }
            }
            Row(Modifier.padding(top = Tokens.space2), horizontalArrangement = Arrangement.spacedBy(Tokens.space2)) {
                GkButton(stringResource(R.string.live_sweep_trackers), { actions.sweep(Category.TRACKER) }, Modifier.weight(1f), kind = ButtonKind.SECONDARY, dense = true)
                GkButton(stringResource(R.string.live_sweep_room), { actions.sweep(Category.CAMERA) }, Modifier.weight(1f), kind = ButtonKind.SECONDARY, dense = true)
            }
            if (state.running && !state.hasLocation && !paused) {
                Text(stringResource(R.string.live_no_location), style = Type.small, color = Tokens.label, modifier = Modifier.padding(top = Tokens.space1))
            }
        }
        val present = state.devices.map { it.latest.category }.filter { alerts.mode(it) != CategoryMode.HIDDEN }.toSet()
        if (present.size > 1) {
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = Tokens.space3, vertical = Tokens.space2), horizontalArrangement = Arrangement.spacedBy(Tokens.space2)) {
                Chip(stringResource(R.string.filter_all), color = if (filter == null) Tokens.accentBright else Tokens.paper, onClick = { filter = null }, selected = filter == null)
                Category.entries.filter { it in present }.forEach { c ->
                    Chip(stringResource(c.label()), icon = c.icon(), color = if (filter == c) Tokens.accentBright else Tokens.paper, onClick = { filter = if (filter == c) null else c }, selected = filter == c)
                }
            }
        }
        LabelRule(pluralStringResource(R.plurals.live_count, view.shown, view.shown), Modifier.padding(horizontal = Tokens.space3))
        if (view.shown == 0 && state.accessPoints.isEmpty()) {
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                StateView(Icons.Outlined.Sensors, stringResource(R.string.live_empty_title),
                    if (state.running) pluralStringResource(R.plurals.live_empty_body, state.unmatched.toInt(), state.unmatched.toInt())
                    else stringResource(R.string.live_stopped_body))
                score?.let { Rule(); ScoreRow(it, actions.openGuides); Rule() }
            }
        } else {
            LazyColumn(Modifier.fillMaxSize()) {
                items(devices, key = { it.key }) { d -> DeviceRow(d, nowMs) { open = d.key }; Rule() }
                if (view.trackers.isNotEmpty()) {
                    item(key = "trackers") { TrackerGroupRow(view.trackers.size, trackersOpen) { trackersOpen = !trackersOpen }; Rule() }
                    if (trackersOpen) items(view.trackers, key = { it.key }) { d -> DeviceRow(d, nowMs) { open = d.key }; Rule() }
                }
                if (filter == null && state.accessPoints.isNotEmpty()) {
                    item(key = "wifi") { WifiGroupRow(state.accessPoints.size, state.wifiHealth, wifiOpen) { wifiOpen = !wifiOpen }; Rule() }
                    if (wifiOpen) items(state.accessPoints, key = { "ap:" + it.bssid }) { ap -> AccessPointRow(ap); Rule() }
                }
                if (view.hidden > 0) item(key = "hidden") {
                    Text(pluralStringResource(R.plurals.live_hidden, view.hidden, view.hidden), style = Type.small, color = Tokens.label,
                        modifier = Modifier.padding(horizontal = Tokens.space3, vertical = Tokens.space2))
                }
                score?.let { item(key = "score") { ScoreRow(it, actions.openGuides); Rule() } }
            }
        }
    }
    val sel = open?.let { k -> state.devices.firstOrNull { it.key == k } }
    if (sel != null) {
        ModalBottomSheet(onDismissRequest = { open = null }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = Tokens.ink2, shape = androidx.compose.ui.graphics.RectangleShape) {
            DeviceSheet(sel, nowMs, onWatch = { a -> actions.watch(sel, a); open = null }, onMark = { r -> actions.mark(sel, r); open = null },
                onShowOnMap = if (actions.canShowOnMap(sel)) ({ open = null; actions.showOnMap(sel) }) else null)
        }
    }
}

/** Consumer trackers (AirTag, Tile, Chipolo, SmartTag...) folded into one row; tap to show or fold them. */
@Composable
private fun TrackerGroupRow(count: Int, expanded: Boolean, onClick: () -> Unit) {
    ListRow(pluralStringResource(R.plurals.live_trackers_group, count, count),
        subtitle = stringResource(if (expanded) R.string.live_trackers_hide else R.string.live_trackers_show),
        icon = Category.TRACKER.icon(), onClick = onClick) {
        Text("$count", style = Type.num(16.sp), color = Tokens.label)
    }
}

/** Every other Wi-Fi network nearby (matched nothing), folded into one row with the Wi-Fi scan health under it. */
@Composable
private fun WifiGroupRow(count: Int, health: WifiHealth.Snapshot?, expanded: Boolean, onClick: () -> Unit) {
    ListRow(pluralStringResource(R.plurals.live_wifi_group, count, count), subtitle = health?.let { wifiHealthText(it) },
        icon = Icons.Outlined.Wifi, onClick = onClick) {
        Text(stringResource(if (expanded) R.string.live_group_fold else R.string.live_group_show), style = Type.small, color = Tokens.label)
    }
}

@Composable
private fun wifiHealthText(h: WifiHealth.Snapshot): String {
    val state = stringResource(when (h.state) {
        WifiHealth.State.IDLE -> R.string.wifi_health_idle
        WifiHealth.State.HEALTHY -> R.string.wifi_health_healthy
        WifiHealth.State.THROTTLED -> R.string.wifi_health_throttled
        WifiHealth.State.STALE -> R.string.wifi_health_stale
    })
    val ago = h.freshAgoMs?.let { " · " + stringResource(R.string.wifi_health_ago, it / 1000) } ?: ""
    return stringResource(R.string.wifi_health_line, state, h.fresh, h.cached, h.refused) + ago
}

/** One unrecognised access point: its name (or hidden), address, band, security and signal. */
@Composable
private fun AccessPointRow(ap: AccessPoint) {
    val parts = listOfNotNull(ap.bssid, ap.band, ap.security, "${ap.rssi} dBm")
    ListRow(ap.ssid ?: stringResource(R.string.live_wifi_hidden), subtitle = parts.joinToString(" · "))
}

/** The overall ghost score in one calm row; tap for the Guides tab. */
@Composable
private fun ScoreRow(score: Int, onClick: () -> Unit) {
    val desc = stringResource(R.string.score_desc, score)
    ListRow(stringResource(R.string.guides_score), subtitle = stringResource(R.string.live_score_sub), icon = Icons.AutoMirrored.Outlined.MenuBook, onClick = onClick) {
        Row(Modifier.clearAndSetSemantics { text = AnnotatedString(desc) }) {
            Text("$score", style = Type.num(22.sp), color = if (score > 0) Tokens.accentBright else Tokens.label, modifier = Modifier.alignByBaseline())
            Text(" / 100", style = Type.num(14.sp, androidx.compose.ui.text.font.FontWeight.Normal), color = Tokens.label, modifier = Modifier.alignByBaseline())
        }
    }
}

@Composable
private fun problemText(radio: String, why: String) = when (why) {
    "bluetooth_off" -> stringResource(R.string.problem_bluetooth_off) to Icons.Outlined.BluetoothDisabled
    "location_off" -> stringResource(R.string.problem_location_off) to Icons.Outlined.LocationOff
    "permission" -> stringResource(R.string.problem_permission) to Icons.Outlined.LocationOff
    else -> stringResource(R.string.problem_unsupported, radio) to Icons.Outlined.BluetoothDisabled
}

@Composable
fun DeviceRow(d: LiveDevice, nowMs: Long, onClick: () -> Unit) {
    val c = d.latest
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).heightIn(min = 64.dp).padding(horizontal = Tokens.space3, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(c.category.icon(), stringResource(c.category.label()), Modifier.size(24.dp), tint = if (c.alertable) Tokens.accentBright else Tokens.label)
        Spacer(Modifier.width(Tokens.space3))
        Column(Modifier.weight(1f)) {
            Text("${c.vendor} · ${c.device}", style = Type.bodyStrong, color = Tokens.bone, maxLines = 2)
            Text(summary(d, nowMs), style = Type.small, color = Tokens.paper)
        }
        Spacer(Modifier.width(Tokens.space2))
        Text("${(c.confidence * 100).roundToInt()}%", style = Type.num(16.sp),
            color = if (c.alertable) Tokens.bone else Tokens.label)
    }
}

@Composable
private fun summary(d: LiveDevice, nowMs: Long): String {
    val ago = ((nowMs - d.lastSeenMs) / 1000).coerceAtLeast(0)
    val trend = when (d.trend) {
        Trend.CLOSER -> " · " + stringResource(R.string.trend_closer)
        Trend.FARTHER -> " · " + stringResource(R.string.trend_farther)
        else -> ""
    }
    val quiet = if (!d.latest.alertable) " · " + stringResource(R.string.live_supporting) else ""
    return stringResource(R.string.live_row_summary, d.latest.advert.rssi, ago) + trend + quiet
}

@Composable
fun DeviceSheet(d: LiveDevice, nowMs: Long, onMark: (Boolean) -> Unit = {}, onShowOnMap: (() -> Unit)? = null, onWatch: (WatchlistEntry.Action) -> Unit) {
    val c = d.latest
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(Tokens.space3), verticalArrangement = Arrangement.spacedBy(Tokens.space2)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(c.category.icon(), null, Modifier.size(28.dp), tint = Tokens.accentBright)
            Spacer(Modifier.width(Tokens.space2))
            Column {
                Text(stringResource(c.category.label()).uppercase(), style = Type.label, color = Tokens.label)
                Text("${c.vendor} · ${c.device}", style = Type.h3, color = Tokens.bone, modifier = Modifier.semantics { heading() })
            }
        }
        Text(stringResource(R.string.sheet_confidence, (c.confidence * 100).roundToInt()), style = Type.body, color = Tokens.bone)
        Text(stringResource(if (c.alertable) R.string.sheet_evidence else R.string.sheet_supporting), style = Type.small, color = Tokens.paper)
        Row(horizontalArrangement = Arrangement.spacedBy(Tokens.space2)) {
            GkButton(stringResource(R.string.mark_real), { onMark(true) }, Modifier.weight(1f), dense = true)
            GkButton(stringResource(R.string.mark_false), { onMark(false) }, Modifier.weight(1f), kind = ButtonKind.SECONDARY, dense = true)
        }
        Text(stringResource(R.string.sheet_mark_help), style = Type.small, color = Tokens.label)
        onShowOnMap?.let { GkButton(stringResource(R.string.sheet_show_on_map), it, Modifier.fillMaxWidth(), kind = ButtonKind.SECONDARY, icon = Icons.Outlined.Map, dense = true) }
        LabelRule(stringResource(R.string.sheet_why))
        c.hits.forEach { h ->
            Text(h.reason, style = Type.small, color = Tokens.bone)
            Text(h.signature.source, style = Type.small, color = Tokens.label)
        }
        c.drone?.let { dr ->
            LabelRule(stringResource(R.string.sheet_remote_id))
            dr.uasId?.let { Text(stringResource(R.string.sheet_uas_id, it), style = Type.small, color = Tokens.bone) }
            if (dr.lat != null && dr.lon != null) Text(stringResource(R.string.sheet_drone_pos, "%.5f, %.5f".format(dr.lat, dr.lon), dr.heightM?.roundToInt() ?: 0), style = Type.small, color = Tokens.bone)
            dr.manufacturer?.let { Text(stringResource(R.string.sheet_drone_maker, it), style = Type.small, color = Tokens.bone) }
            if (dr.operatorLat != null && dr.operatorLon != null) Text(stringResource(R.string.sheet_operator_pos, "%.5f, %.5f".format(dr.operatorLat, dr.operatorLon)), style = Type.small, color = Tokens.bone)
            dr.operatorId?.let { Text(stringResource(R.string.sheet_operator_id, it), style = Type.small, color = Tokens.bone) }
            dr.description?.let { Text(stringResource(R.string.sheet_drone_note, it), style = Type.small, color = Tokens.bone) }
        }
        LabelRule(stringResource(R.string.sheet_signal))
        SignalGraph(d.history, nowMs, Modifier.fillMaxWidth().height(96.dp))
        Text(stringResource(R.string.sheet_seen, d.seen, d.bestRssi, c.advert.oui ?: stringResource(R.string.sheet_private_address)), style = Type.small, color = Tokens.paper)
        LabelRule(stringResource(R.string.sheet_watchlist))
        Row(horizontalArrangement = Arrangement.spacedBy(Tokens.space2)) {
            GkButton(stringResource(R.string.sheet_ignore), { onWatch(WatchlistEntry.Action.IGNORE) }, Modifier.weight(1f), kind = ButtonKind.SECONDARY, dense = true)
            GkButton(stringResource(R.string.sheet_always), { onWatch(WatchlistEntry.Action.ALWAYS_ALERT) }, Modifier.weight(1f), kind = ButtonKind.SECONDARY, dense = true)
        }
        Spacer(Modifier.height(Tokens.space4))
    }
}

/** RSSI over the last 5 minutes: -100 dBm at the bottom, -30 at the top. */
@Composable
fun SignalGraph(history: List<Pair<Long, Int>>, nowMs: Long, modifier: Modifier = Modifier) {
    val line = Tokens.accentBright; val grid = Tokens.line
    val desc = stringResource(R.string.sheet_graph_desc, history.lastOrNull()?.second ?: 0, history.maxOfOrNull { it.second } ?: 0)
    Canvas(modifier.background(Tokens.ink).semantics { contentDescription = desc }) {
        for (i in 1..3) drawLine(grid, Offset(0f, size.height * i / 4), Offset(size.width, size.height * i / 4))
        if (history.size < 2) return@Canvas
        val span = 5 * 60_000f
        val p = Path()
        history.forEachIndexed { i, (t, r) ->
            val x = size.width * (1 - (nowMs - t).coerceIn(0, span.toLong()) / span)
            val y = size.height * (1 - ((r + 100).coerceIn(0, 70) / 70f))
            if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
        }
        drawPath(p, line, style = Stroke(2.dp.toPx()))
    }
}
