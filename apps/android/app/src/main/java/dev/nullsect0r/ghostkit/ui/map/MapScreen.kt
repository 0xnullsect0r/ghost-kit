package dev.nullsect0r.ghostkit.ui.map

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import dev.nullsect0r.blindspot.core.geo.LatLon
import dev.nullsect0r.blindspot.core.model.Camera
import dev.nullsect0r.ghostkit.R
import dev.nullsect0r.ghostkit.core.memory.LearnedSpot
import dev.nullsect0r.ghostkit.core.memory.Pin
import dev.nullsect0r.ghostkit.core.memory.PinKind
import dev.nullsect0r.ghostkit.core.memory.SpotOrigin
import dev.nullsect0r.ghostkit.core.memory.SpotState
import dev.nullsect0r.ghostkit.core.osm.OsmTags
import dev.nullsect0r.ghostkit.packs.RegionInfo
import dev.nullsect0r.ghostkit.ui.label
import dev.nullsect0r.ghostkit.ui.theme.ButtonKind
import dev.nullsect0r.ghostkit.ui.theme.Chip
import dev.nullsect0r.ghostkit.ui.theme.GkButton
import dev.nullsect0r.ghostkit.ui.theme.GkIconButton
import dev.nullsect0r.ghostkit.ui.theme.LabelRule
import dev.nullsect0r.ghostkit.ui.theme.ListRow
import dev.nullsect0r.ghostkit.ui.theme.Rule
import dev.nullsect0r.ghostkit.ui.theme.StateView
import dev.nullsect0r.ghostkit.ui.theme.Tokens
import dev.nullsect0r.ghostkit.ui.theme.Type
import java.text.DateFormat
import java.util.Date
import kotlin.math.ceil

data class MapActions(
    val download: (RegionInfo) -> Unit = {},
    val cancel: (RegionInfo) -> Unit = {},
    val delete: (RegionInfo) -> Unit = {},
    val markPin: (Pin, Boolean) -> Unit = { _, _ -> },
    val deletePin: (Pin) -> Unit = {},
    val routeAround: (LatLon, String) -> Unit = { _, _ -> },
    val undoSpot: (LearnedSpot) -> Unit = {},
    val showTrips: (Boolean) -> Unit = {},
)

/** A place to open the map on (a detection's "Show on map"); [pinId] opens that pin's sheet too. Used once per [id]. */
data class MapFocus(val p: LatLon, val pinId: String? = null, val id: Long = System.nanoTime())

enum class MapLayer { CAMERAS, PINS, SPOTS, TRIPS }

/** The map tab (PLAN §5.2). With no pack it offers the state you're in (and the others); layers are chips. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapScreen(
    layers: MapLayers,
    regions: List<RegionInfo>,
    installed: Set<String>,
    progress: Map<String, Float>,
    here: RegionInfo?,
    nowMs: Long,
    actions: MapActions,
    modifier: Modifier = Modifier,
    blindspotInstalled: Boolean = false,
    startAt: LatLon? = null,
    focus: MapFocus? = null,
    onFocused: () -> Unit = {},
    osm: OsmHooks = OsmHooks(),
) {
    var review by remember { mutableStateOf<Pin?>(null) }
    var cams by rememberSaveable { mutableStateOf(true) }
    var pinsOn by rememberSaveable { mutableStateOf(true) }
    var spotsOn by rememberSaveable { mutableStateOf(true) }
    var packs by rememberSaveable { mutableStateOf(false) }
    // First view: you, or the first state on the phone.
    var move by remember { mutableStateOf((layers.me ?: startAt)?.let { MapMoveTo(it, if (layers.me != null) 14.0 else 11.0) }) }
    var sel by remember { mutableStateOf<Any?>(null) }
    LaunchedEffect(focus?.id) {
        val f = focus ?: return@LaunchedEffect
        packs = false
        move = MapMoveTo(f.p, 16.0)
        f.pinId?.let { id -> layers.pins.firstOrNull { it.id == id } }?.let { pinsOn = true; sel = it }
        onFocused()
    }
    Box(modifier.fillMaxSize().background(Tokens.ink)) {
        if (installed.isEmpty() && !packs) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                StateView(Icons.Outlined.Download, stringResource(R.string.map_no_pack_title), stringResource(R.string.map_no_pack_body),
                    action = here?.let { stringResource(R.string.map_get_state, it.name) }, onAction = here?.let { r -> { actions.download(r) } },
                    secondary = stringResource(R.string.map_pick_state), onSecondary = { packs = true })
                progress.forEach { (id, f) -> Text(stringResource(R.string.map_downloading, regions.firstOrNull { it.id == id }?.name ?: id, (f * 100).toInt()),
                    style = Type.small, color = Tokens.paper, modifier = Modifier.padding(horizontal = Tokens.space4)) }
            }
        } else if (packs) {
            Column(Modifier.fillMaxSize()) {
                Row(Modifier.fillMaxWidth().padding(Tokens.space3), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.map_states), style = Type.h2, color = Tokens.bone, modifier = Modifier.weight(1f).semantics { heading() })
                    GkButton(stringResource(R.string.action_done), { packs = false }, kind = ButtonKind.GHOST, dense = true)
                }
                Text(stringResource(R.string.map_states_body), style = Type.small, color = Tokens.paper, modifier = Modifier.padding(horizontal = Tokens.space3))
                LazyColumn(Modifier.fillMaxSize()) {
                    items(regions, key = { it.id }) { r ->
                        val p = progress[r.id]
                        ListRow(r.name, subtitle = when {
                            p != null -> stringResource(R.string.map_downloading, r.name, (p * 100).toInt())
                            r.id in installed -> stringResource(R.string.map_installed)
                            else -> null
                        }) {
                            // TalkBack: every row's button says which state it acts on, not a list of identical "Get"s.
                            fun named(d: String) = Modifier.semantics { contentDescription = d }
                            when {
                                p != null -> GkButton(stringResource(R.string.action_cancel), { actions.cancel(r) }, named(stringResource(R.string.map_cancel_state, r.name)), kind = ButtonKind.GHOST, dense = true)
                                r.id in installed -> GkButton(stringResource(R.string.action_remove), { actions.delete(r) }, named(stringResource(R.string.map_remove_state, r.name)), kind = ButtonKind.GHOST, dense = true)
                                else -> GkButton(stringResource(R.string.action_get), { actions.download(r) }, named(stringResource(R.string.map_get_state, r.name)), kind = ButtonKind.GHOST, dense = true)
                            }
                        }
                        Rule()
                    }
                }
            }
        } else {
            val shown = layers.copy(showCameras = cams, showPins = pinsOn, showSpots = spotsOn)
            // TalkBack can't see what MapLibre draws: say what's on the map, and give the newest pins as actions.
            val mapDesc = stringResource(R.string.map_desc, if (pinsOn) layers.pins.size else 0, if (cams) layers.cameras.size else 0)
            val pinActions = if (!pinsOn) emptyList() else layers.pins.sortedByDescending { it.lastSeen }.take(MAX_PIN_ACTIONS).map { p ->
                CustomAccessibilityAction(stringResource(R.string.map_open_pin, p.vendor.ifEmpty { stringResource(p.category.label()) })) { sel = p; true }
            }
            GkMap(shown, move, nowMs, Modifier.fillMaxSize().semantics { contentDescription = mapDesc; customActions = pinActions },
                onPin = { sel = it }, onCamera = { sel = it }, onSpot = { sel = it })
            MapChips(shown, onToggle = { l ->
                when (l) {
                    MapLayer.CAMERAS -> cams = !cams
                    MapLayer.PINS -> pinsOn = !pinsOn
                    MapLayer.SPOTS -> spotsOn = !spotsOn
                    MapLayer.TRIPS -> actions.showTrips(!layers.showTrips)
                }
            }, onStates = { packs = true })
            layers.me?.let { me ->
                GkIconButton(Icons.Outlined.MyLocation, stringResource(R.string.map_my_location), { move = MapMoveTo(me, 15.0) },
                    Modifier.align(Alignment.BottomEnd).padding(Tokens.space3))
            }
        }
    }
    val s = sel
    if (s != null) {
        ModalBottomSheet(onDismissRequest = { sel = null; review = null }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = Tokens.ink2, shape = RectangleShape) {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(Tokens.space3), verticalArrangement = Arrangement.spacedBy(Tokens.space2)) {
                val r = review
                when {
                    r != null && s is Pin && r.id == s.id -> OsmReviewSheet(r, osm) { review = null; sel = null }
                    s is Pin -> PinSheet(s, nowMs, blindspotInstalled, actions, osm, onSubmit = { review = s }) { sel = null }
                    s is Camera -> CameraSheet(s, blindspotInstalled, actions) { sel = null }
                    s is LearnedSpot -> SpotSheet(s, actions) { sel = null }
                }
                Spacer(Modifier.height(Tokens.space4))
            }
        }
    }
}

private const val MAX_PIN_ACTIONS = 20

/** The layer chips over the map: lit when the layer is on. */
@Composable
fun MapChips(layers: MapLayers, onToggle: (MapLayer) -> Unit, onStates: () -> Unit, modifier: Modifier = Modifier) {
    fun tint(on: Boolean) = if (on) Tokens.accentBright else Tokens.label
    Row(modifier.horizontalScroll(rememberScrollState()).padding(Tokens.space2), horizontalArrangement = Arrangement.spacedBy(Tokens.space2)) {
        Chip(pluralStringResource(R.plurals.map_layer_cameras, layers.cameras.size, layers.cameras.size), color = tint(layers.showCameras), onClick = { onToggle(MapLayer.CAMERAS) }, selected = layers.showCameras)
        Chip(pluralStringResource(R.plurals.map_layer_pins, layers.pins.size, layers.pins.size), color = tint(layers.showPins), onClick = { onToggle(MapLayer.PINS) }, selected = layers.showPins)
        Chip(stringResource(R.string.map_layer_spots), color = tint(layers.showSpots), onClick = { onToggle(MapLayer.SPOTS) }, selected = layers.showSpots)
        Chip(stringResource(R.string.map_layer_trips), color = tint(layers.showTrips), onClick = { onToggle(MapLayer.TRIPS) }, selected = layers.showTrips)
        Chip(stringResource(R.string.map_states), onClick = onStates)
    }
}

@Composable
internal fun PinSheet(p: Pin, nowMs: Long, blindspot: Boolean, a: MapActions, osm: OsmHooks, onSubmit: () -> Unit, close: () -> Unit) {
    val df = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
    Text(stringResource(p.category.label()).uppercase(), style = Type.label, color = Tokens.label)
    Text(p.vendor.ifEmpty { stringResource(p.category.label()) }, style = Type.h3, color = Tokens.bone, modifier = Modifier.semantics { heading() })
    Text(pluralStringResource(R.plurals.pin_count, p.detectionCount, p.detectionCount, df.format(Date(p.firstSeen)), df.format(Date(p.lastSeen))), style = Type.body, color = Tokens.bone)
    Text(when {
        p.expiresAt == null -> stringResource(R.string.pin_permanent)
        else -> pluralStringResource(R.plurals.pin_expires, ceil((p.expiresAt!! - nowMs) / 86_400_000.0).toInt().coerceAtLeast(0), ceil((p.expiresAt!! - nowMs) / 86_400_000.0).toInt().coerceAtLeast(0))
    }, style = Type.small, color = Tokens.paper)
    if (p.kind == PinKind.MOBILE) Text(stringResource(R.string.pin_mobile_note), style = Type.small, color = Tokens.label)
    Row(horizontalArrangement = Arrangement.spacedBy(Tokens.space2)) {
        GkButton(stringResource(R.string.mark_real), { a.markPin(p, true); close() }, Modifier.weight(1f), dense = true)
        GkButton(stringResource(R.string.mark_false), { a.markPin(p, false); close() }, Modifier.weight(1f), kind = ButtonKind.SECONDARY, dense = true)
    }
    GkButton(stringResource(if (blindspot) R.string.route_around else R.string.get_blindspot), { a.routeAround(p.pos, p.vendor); close() }, Modifier.fillMaxWidth(), kind = ButtonKind.SECONDARY)
    p.osmNodeId?.let { id ->
        Text(stringResource(R.string.osm_pin_submitted, id), style = Type.small, color = Tokens.paper)
        GkButton(stringResource(R.string.osm_view), { osm.openNode(id) }, Modifier.fillMaxWidth(), kind = ButtonKind.SECONDARY)
    }
    // Only a confirmed fixed camera, only with sharing on, and only after the review sheet (docs/spec/osm.md).
    if (osm.enabled && OsmTags.canSubmit(p)) GkButton(stringResource(R.string.osm_submit), onSubmit, Modifier.fillMaxWidth(), kind = ButtonKind.SECONDARY)
    GkButton(stringResource(R.string.pin_delete), { a.deletePin(p); close() }, Modifier.fillMaxWidth(), kind = ButtonKind.DANGER)
}

@Composable
internal fun CameraSheet(c: Camera, blindspot: Boolean, a: MapActions, close: () -> Unit) {
    Text(stringResource(R.string.cat_alpr).uppercase(), style = Type.label, color = Tokens.label)
    Text(c.brand ?: stringResource(R.string.camera_unknown_brand), style = Type.h3, color = Tokens.bone, modifier = Modifier.semantics { heading() })
    c.operator?.let { Text(stringResource(R.string.camera_operator, it), style = Type.body, color = Tokens.bone) }
    Text(stringResource(R.string.camera_source, c.sources.joinToString(", ") { it.wire }), style = Type.small, color = Tokens.paper)
    GkButton(stringResource(if (blindspot) R.string.route_around else R.string.get_blindspot), { a.routeAround(c.pos, c.brand ?: ""); close() }, Modifier.fillMaxWidth(), kind = ButtonKind.SECONDARY)
}

@Composable
internal fun SpotSheet(s: LearnedSpot, a: MapActions, close: () -> Unit) {
    Text(stringResource(R.string.set_spots).uppercase(), style = Type.label, color = Tokens.label)
    Text(s.label.ifEmpty { s.signalKey }, style = Type.h3, color = Tokens.bone, modifier = Modifier.semantics { heading() })
    Text(when {
        s.state == SpotState.CONFIRMED -> stringResource(R.string.spot_real)
        s.origin == SpotOrigin.AUTO -> pluralStringResource(R.plurals.spot_auto_muted, s.mutedCount, s.mutedCount)
        else -> pluralStringResource(R.plurals.spot_muted, s.mutedCount, s.mutedCount)
    }, style = Type.body, color = Tokens.paper)
    if (s.state == SpotState.MUTED) GkButton(stringResource(R.string.action_undo), { a.undoSpot(s); close() }, Modifier.fillMaxWidth(), kind = ButtonKind.SECONDARY)
}

