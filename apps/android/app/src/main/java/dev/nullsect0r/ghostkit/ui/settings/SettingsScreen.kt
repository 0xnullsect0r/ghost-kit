package dev.nullsect0r.ghostkit.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BatteryAlert
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.NearMe
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Radar
import androidx.compose.material.icons.outlined.Sensors
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import dev.nullsect0r.ghostkit.R
import dev.nullsect0r.ghostkit.core.Category
import dev.nullsect0r.ghostkit.core.alert.CategoryAlert
import dev.nullsect0r.ghostkit.core.alert.CategoryMode
import dev.nullsect0r.ghostkit.core.alert.WatchlistEntry
import dev.nullsect0r.ghostkit.core.scan.ScanMode
import dev.nullsect0r.ghostkit.data.Settings
import dev.nullsect0r.ghostkit.ui.icon
import dev.nullsect0r.ghostkit.ui.label
import dev.nullsect0r.ghostkit.ui.theme.Banner
import dev.nullsect0r.ghostkit.ui.theme.GkTextField
import dev.nullsect0r.ghostkit.core.memory.LearnedSpot
import dev.nullsect0r.ghostkit.core.memory.SpotOrigin
import dev.nullsect0r.ghostkit.core.memory.SpotState
import androidx.compose.ui.res.pluralStringResource
import dev.nullsect0r.ghostkit.ui.theme.ButtonKind
import dev.nullsect0r.ghostkit.ui.theme.GkButton
import dev.nullsect0r.ghostkit.ui.theme.LabelRule
import dev.nullsect0r.ghostkit.ui.theme.ListRow
import dev.nullsect0r.ghostkit.ui.theme.Rule
import dev.nullsect0r.ghostkit.ui.theme.Segmented
import dev.nullsect0r.ghostkit.ui.theme.ToggleRow
import dev.nullsect0r.ghostkit.ui.theme.Tokens
import dev.nullsect0r.ghostkit.ui.theme.Type

data class BondedDevice(val address: String, val name: String)

data class SettingsActions(
    val update: ((Settings) -> Settings) -> Unit = {},
    val removeWatch: (String) -> Unit = {},
    val undoSpot: (String) -> Unit = {},
    val removeSpot: (String) -> Unit = {},
    val exportBackup: (CharArray) -> Unit = {},
    val importBackup: (CharArray) -> Unit = {},
    val sharePins: () -> Unit = {},
    val showQr: () -> Unit = {},
    /** Share what unrecognised devices nearby broadcast (vendor prefixes only), for a new signature. */
    val exportCapture: () -> Unit = {},
    val importPins: () -> Unit = {},
    val pastePins: () -> Unit = {},
    /** Turn the app lock on (after the prompt succeeds) or off. */
    val setAppLock: (Boolean) -> Unit = {},
    val wipe: () -> Unit = {},
    /** Scan for an add-on ("radar" | "esp32"): found(address, name) for each, then done(). */
    val findAddOn: (String, (String, String) -> Unit, () -> Unit) -> Unit = { _, _, done -> done() },
    val bonded: () -> List<BondedDevice> = { emptyList() },
    val requestBackgroundLocation: () -> Unit = {},
    val openSource: () -> Unit = {},
    val checkUpdates: () -> Unit = {},
    val osmSignIn: () -> Unit = {},
    val osmSignOut: () -> Unit = {},
)

@Composable
fun SettingsScreen(
    s: Settings, hasBackgroundLocation: Boolean, version: String, actions: SettingsActions, modifier: Modifier = Modifier,
    watchlist: List<WatchlistEntry> = emptyList(), spots: List<LearnedSpot> = emptyList(), pins: Int = 0,
    updateStatus: String? = null,
    signaturesDate: String = "",
    lockAvailable: Boolean = true,
    /** This build has an OpenStreetMap client id (docs/spec/osm.md). */
    osmAvailable: Boolean = false,
    osmSignedIn: Boolean = false,
) {
    var pickCar by remember { mutableStateOf(false) }
    var passFor by remember { mutableStateOf<String?>(null) } // "export" | "import"
    var confirmWipe by remember { mutableStateOf(false) }
    var noScreenLock by remember { mutableStateOf(false) }
    var pickAddOn by remember { mutableStateOf<String?>(null) }
    var expanded by remember { mutableStateOf<Category?>(null) }
    val up = actions.update
    Column(modifier.fillMaxSize().background(Tokens.ink).verticalScroll(rememberScrollState())) {
        LabelRule(stringResource(R.string.set_scanning), Modifier.padding(horizontal = Tokens.space3))
        Segmented(
            listOf(ScanMode.WALK to stringResource(R.string.mode_walk), ScanMode.DRIVE to stringResource(R.string.mode_drive),
                ScanMode.LOW_POWER to stringResource(R.string.mode_low_power)),
            s.mode, { m -> up { it.copy(mode = m) } }, Modifier.fillMaxWidth().padding(horizontal = Tokens.space3),
        )
        Text(stringResource(when (s.mode) { ScanMode.DRIVE -> R.string.mode_drive_desc; ScanMode.WALK -> R.string.mode_walk_desc; ScanMode.LOW_POWER -> R.string.mode_low_power_desc }),
            style = Type.small, color = Tokens.paper, modifier = Modifier.padding(Tokens.space3))
        ToggleRow(stringResource(R.string.set_always_on), s.alwaysOnFull, { v -> up { it.copy(alwaysOnFull = v) } }, stringResource(R.string.set_always_on_desc), Icons.Outlined.BatteryAlert)
        ToggleRow(stringResource(R.string.set_paused), s.paused, { v -> up { it.copy(paused = v) } })
        Rule()
        ListRow(stringResource(R.string.set_car), subtitle = s.carName ?: stringResource(R.string.set_car_none), icon = Icons.Outlined.DirectionsCar, onClick = { pickCar = true })
        if (s.carAddress != null && !hasBackgroundLocation) {
            Banner(stringResource(R.string.set_bg_location), Icons.Outlined.Info, Modifier.padding(horizontal = Tokens.space3),
                action = stringResource(R.string.action_allow), onAction = actions.requestBackgroundLocation)
        }
        Rule()

        LabelRule(stringResource(R.string.set_alerts), Modifier.padding(horizontal = Tokens.space3))
        Text(stringResource(R.string.set_alerts_desc), style = Type.small, color = Tokens.paper, modifier = Modifier.padding(horizontal = Tokens.space3))
        val trackers = s.alerts.mode(Category.TRACKER)
        ToggleRow(stringResource(R.string.set_hide_trackers), trackers == CategoryMode.HIDDEN,
            { v -> up { it.copy(alerts = it.alerts.withMode(Category.TRACKER, if (v) CategoryMode.HIDDEN else CategoryMode.SILENT)) } },
            stringResource(R.string.set_hide_trackers_desc), Category.TRACKER.icon())
        if (trackers != CategoryMode.HIDDEN) {
            ToggleRow(stringResource(R.string.set_group_trackers), s.alerts.groupTrackers, { v -> up { it.copy(alerts = it.alerts.copy(groupTrackers = v)) } },
                stringResource(R.string.set_group_trackers_desc))
        }
        Rule()
        // The categories in live-list order: Alert, Log only (in the list and history, no notification) or Hidden.
        Category.entries.sortedBy { it.priority }.forEach { c ->
            val a = s.alerts.of(c)
            fun set(n: CategoryAlert) = up { it.copy(alerts = it.alerts.copy(categories = it.alerts.categories + (c to n))) }
            ListRow(stringResource(c.label()), icon = c.icon(),
                subtitle = if (a.enabled) stringResource(R.string.set_alert_sub, onOff(a.sound), onOff(a.haptic)) else stringResource(modeDesc(a.mode)))
            Segmented(
                listOf(CategoryMode.ALERT to stringResource(R.string.set_mode_alert), CategoryMode.SILENT to stringResource(R.string.set_mode_silent),
                    CategoryMode.HIDDEN to stringResource(R.string.set_mode_hidden)),
                a.mode, { m -> set(a.withMode(m)) }, Modifier.fillMaxWidth().padding(start = 54.dp(), end = Tokens.space3, bottom = Tokens.space2),
                group = stringResource(c.label()),
            )
            if (a.enabled) {
                if (expanded == c) {
                    ToggleRow(stringResource(R.string.set_sound), a.sound, { set(a.copy(sound = it)) })
                    ToggleRow(stringResource(R.string.set_haptic), a.haptic, { set(a.copy(haptic = it)) })
                } else {
                    val desc = stringResource(R.string.set_customise_for, stringResource(c.label()))
                    GkButton(stringResource(R.string.set_customise), { expanded = c }, Modifier.padding(start = 54.dp()).semantics { contentDescription = desc }, kind = ButtonKind.GHOST, dense = true)
                }
            }
        }
        ToggleRow(stringResource(R.string.set_alert_closer), s.alerts.alertWhenCloser, { v -> up { it.copy(alerts = it.alerts.copy(alertWhenCloser = v)) } },
            stringResource(R.string.set_alert_closer_desc), Icons.Outlined.NearMe)
        Rule()

        LabelRule(stringResource(R.string.set_watchlist), Modifier.padding(horizontal = Tokens.space3))
        if (watchlist.isEmpty()) Text(stringResource(R.string.set_watchlist_empty), style = Type.small, color = Tokens.paper, modifier = Modifier.padding(horizontal = Tokens.space3))
        watchlist.forEach { w ->
            ListRow(w.label, subtitle = stringResource(if (w.action == WatchlistEntry.Action.IGNORE) R.string.watch_ignore else R.string.watch_always)) {
                val d = stringResource(R.string.action_remove_for, w.label)
                GkButton(stringResource(R.string.action_remove), { actions.removeWatch(w.id) }, Modifier.semantics { contentDescription = d }, kind = ButtonKind.GHOST, dense = true)
            }
        }
        Rule()

        LabelRule(stringResource(R.string.set_spots), Modifier.padding(horizontal = Tokens.space3))
        val shown = spots.filter { it.state == SpotState.MUTED || it.state == SpotState.CONFIRMED }.sortedByDescending { it.lastPass }
        if (shown.isEmpty()) Text(stringResource(R.string.set_spots_empty), style = Type.small, color = Tokens.paper, modifier = Modifier.padding(horizontal = Tokens.space3))
        shown.forEach { sp ->
            val what = when {
                sp.state == SpotState.CONFIRMED -> stringResource(R.string.spot_real)
                sp.origin == SpotOrigin.AUTO -> pluralStringResource(R.plurals.spot_auto_muted, sp.mutedCount, sp.mutedCount)
                else -> pluralStringResource(R.plurals.spot_muted, sp.mutedCount, sp.mutedCount)
            }
            ListRow(sp.label.ifEmpty { sp.signalKey }, subtitle = what, icon = sp.category.icon()) {
                val name = sp.label.ifEmpty { sp.signalKey }
                if (sp.state == SpotState.MUTED) {
                    val d = stringResource(R.string.action_undo_for, name)
                    GkButton(stringResource(R.string.action_undo), { actions.undoSpot(sp.id) }, Modifier.semantics { contentDescription = d }, kind = ButtonKind.GHOST, dense = true)
                } else {
                    val d = stringResource(R.string.action_remove_for, name)
                    GkButton(stringResource(R.string.action_remove), { actions.removeSpot(sp.id) }, Modifier.semantics { contentDescription = d }, kind = ButtonKind.GHOST, dense = true)
                }
            }
        }
        Rule()

        LabelRule(stringResource(R.string.set_data), Modifier.padding(horizontal = Tokens.space3))
        Text(stringResource(R.string.set_data_body), style = Type.small, color = Tokens.paper, modifier = Modifier.padding(horizontal = Tokens.space3))
        ToggleRow(stringResource(R.string.lock_setting), s.appLock, { v -> if (v && !lockAvailable) noScreenLock = true else actions.setAppLock(v) },
            stringResource(if (lockAvailable || s.appLock) R.string.lock_setting_desc else R.string.lock_setting_unavailable), Icons.Outlined.Lock)
        ListRow(stringResource(R.string.data_share_pins), subtitle = pluralStringResource(R.plurals.data_share_pins_sub, pins, pins), onClick = actions.sharePins)
        ListRow(stringResource(R.string.data_qr_pins), subtitle = stringResource(R.string.data_qr_pins_sub), icon = Icons.Outlined.QrCode2, onClick = actions.showQr)
        ListRow(stringResource(R.string.data_import_pins), subtitle = stringResource(R.string.data_import_pins_sub), onClick = actions.importPins)
        ListRow(stringResource(R.string.data_paste_pins), subtitle = stringResource(R.string.data_paste_pins_sub), onClick = actions.pastePins)
        ListRow(stringResource(R.string.data_capture), subtitle = stringResource(R.string.data_capture_sub), onClick = actions.exportCapture)
        ListRow(stringResource(R.string.data_export), subtitle = stringResource(R.string.data_export_sub), onClick = { passFor = "export" })
        ListRow(stringResource(R.string.data_import), subtitle = stringResource(R.string.data_import_sub), onClick = { passFor = "import" })
        GkButton(stringResource(R.string.data_wipe), { confirmWipe = true }, Modifier.fillMaxWidth().padding(Tokens.space3), kind = ButtonKind.DANGER)
        Rule()

        LabelRule(stringResource(R.string.set_osm), Modifier.padding(horizontal = Tokens.space3))
        if (osmAvailable) {
            ToggleRow(stringResource(R.string.osm_setting), s.osmSubmit, { v -> up { it.copy(osmSubmit = v) } }, stringResource(R.string.osm_setting_desc), Icons.Outlined.Public)
        } else {
            ListRow(stringResource(R.string.osm_setting), subtitle = stringResource(R.string.osm_unavailable), icon = Icons.Outlined.Public)
        }
        // Signing out stays possible even with the switch off or the feature gone, so a token is never stranded.
        if (osmSignedIn) ListRow(stringResource(R.string.osm_sign_out), subtitle = stringResource(R.string.osm_sign_out_sub), onClick = actions.osmSignOut)
        else if (osmAvailable && s.osmSubmit) ListRow(stringResource(R.string.osm_sign_in), subtitle = stringResource(R.string.osm_sign_in_sub), onClick = actions.osmSignIn)
        Rule()

        LabelRule(stringResource(R.string.set_addons), Modifier.padding(horizontal = Tokens.space3))
        Text(stringResource(R.string.set_addons_body), style = Type.small, color = Tokens.paper, modifier = Modifier.padding(horizontal = Tokens.space3))
        ListRow(stringResource(R.string.addon_radar), subtitle = s.radarName ?: stringResource(R.string.addon_radar_none), icon = Icons.Outlined.Radar, onClick = { pickAddOn = "radar" })
        ListRow(stringResource(R.string.addon_esp32), subtitle = s.esp32Name ?: stringResource(R.string.addon_esp32_none), icon = Icons.Outlined.Sensors, onClick = { pickAddOn = "esp32" })
        Rule()

        ToggleRow(stringResource(R.string.set_sig_updates), s.signatureUpdates, { v -> up { it.copy(signatureUpdates = v) } }, stringResource(R.string.set_sig_updates_desc, signaturesDate))
        Rule()

        LabelRule(stringResource(R.string.set_tips), Modifier.padding(horizontal = Tokens.space3))
        ListRow(stringResource(R.string.tip_wifi_title), subtitle = stringResource(R.string.tip_wifi_body), icon = Icons.Outlined.Wifi)
        ListRow(stringResource(R.string.cant_do_title), subtitle = stringResource(R.string.cant_do_body), icon = Icons.Outlined.Info)
        Rule()
        LabelRule(stringResource(R.string.set_about), Modifier.padding(horizontal = Tokens.space3))
        ListRow(stringResource(R.string.about_version, version), subtitle = stringResource(R.string.about_body), onClick = actions.openSource)
        ListRow(stringResource(R.string.update_check), subtitle = updateStatus, onClick = actions.checkUpdates)
    }
    passFor?.let { which ->
        PassphraseDialog(confirm = which == "export", onDone = { p -> passFor = null; if (which == "export") actions.exportBackup(p) else actions.importBackup(p) }, onCancel = { passFor = null })
    }
    if (noScreenLock) {
        AlertDialog(
            onDismissRequest = { noScreenLock = false }, containerColor = Tokens.ink2, shape = androidx.compose.ui.graphics.RectangleShape,
            title = { Text(stringResource(R.string.lock_none_title), style = Type.h3, color = Tokens.bone) },
            text = { Text(stringResource(R.string.lock_none_body), style = Type.body, color = Tokens.paper) },
            confirmButton = { TextButton({ noScreenLock = false }) { Text(stringResource(R.string.action_ok), style = Type.control, color = Tokens.accentBright) } },
        )
    }
    if (confirmWipe) {
        AlertDialog(
            onDismissRequest = { confirmWipe = false }, containerColor = Tokens.ink2, shape = androidx.compose.ui.graphics.RectangleShape,
            title = { Text(stringResource(R.string.data_wipe_title), style = Type.h3, color = Tokens.bone) },
            text = { Text(stringResource(R.string.data_wipe_body), style = Type.body, color = Tokens.paper) },
            confirmButton = { TextButton({ confirmWipe = false; actions.wipe() }) { Text(stringResource(R.string.data_wipe_confirm), style = Type.control, color = Tokens.danger) } },
            dismissButton = { TextButton({ confirmWipe = false }) { Text(stringResource(R.string.action_cancel), style = Type.control, color = Tokens.paper) } },
        )
    }
    pickAddOn?.let { kind ->
        val found = remember(kind) { androidx.compose.runtime.mutableStateListOf<BondedDevice>() }
        var searching by remember(kind) { mutableStateOf(true) }
        androidx.compose.runtime.LaunchedEffect(kind) { actions.findAddOn(kind, { a, n -> if (found.none { it.address == a }) found += BondedDevice(a, n) }, { searching = false }) }
        AlertDialog(
            onDismissRequest = { pickAddOn = null }, containerColor = Tokens.ink2, shape = androidx.compose.ui.graphics.RectangleShape,
            title = { Text(stringResource(if (kind == "radar") R.string.addon_radar else R.string.addon_esp32), style = Type.h3, color = Tokens.bone) },
            text = {
                Column {
                    Text(stringResource(if (searching) R.string.addon_searching else if (found.isEmpty()) R.string.addon_none_found else R.string.addon_pick), style = Type.small, color = Tokens.paper)
                    found.forEach { d ->
                        ListRow(d.name, subtitle = d.address, onClick = {
                            actions.update { if (kind == "radar") it.copy(radarAddress = d.address, radarName = d.name) else it.copy(esp32Address = d.address, esp32Name = d.name) }
                            pickAddOn = null
                        })
                    }
                }
            },
            confirmButton = { TextButton({ actions.update { if (kind == "radar") it.copy(radarAddress = null, radarName = null) else it.copy(esp32Address = null, esp32Name = null) }; pickAddOn = null }) {
                Text(stringResource(R.string.addon_forget), style = Type.control, color = Tokens.accentBright) } },
            dismissButton = { TextButton({ pickAddOn = null }) { Text(stringResource(R.string.action_cancel), style = Type.control, color = Tokens.paper) } },
        )
    }
    if (pickCar) {
        val list = remember { actions.bonded() }
        AlertDialog(
            onDismissRequest = { pickCar = false }, containerColor = Tokens.ink2, shape = androidx.compose.ui.graphics.RectangleShape,
            title = { Text(stringResource(R.string.set_car), style = Type.h3, color = Tokens.bone) },
            text = {
                Column {
                    if (list.isEmpty()) Text(stringResource(R.string.set_car_empty), style = Type.small, color = Tokens.paper)
                    list.forEach { d ->
                        ListRow(d.name, subtitle = d.address, onClick = { up { it.copy(carAddress = d.address, carName = d.name) }; pickCar = false })
                    }
                }
            },
            confirmButton = { TextButton({ up { it.copy(carAddress = null, carName = null) }; pickCar = false }) { Text(stringResource(R.string.set_car_clear), style = Type.control, color = Tokens.accentBright) } },
            dismissButton = { TextButton({ pickCar = false }) { Text(stringResource(R.string.action_cancel), style = Type.control, color = Tokens.paper) } },
        )
    }
}

@Composable
private fun PassphraseDialog(confirm: Boolean, onDone: (CharArray) -> Unit, onCancel: () -> Unit) {
    var a by remember { mutableStateOf("") }
    var b by remember { mutableStateOf("") }
    val ok = a.length >= 8 && (!confirm || a == b)
    AlertDialog(
        onDismissRequest = onCancel, containerColor = Tokens.ink2, shape = androidx.compose.ui.graphics.RectangleShape,
        title = { Text(stringResource(if (confirm) R.string.pass_title_export else R.string.pass_title_import), style = Type.h3, color = Tokens.bone) },
        text = {
            Column {
                Text(stringResource(R.string.pass_body), style = Type.small, color = Tokens.paper)
                GkTextField(a, { a = it }, label = stringResource(R.string.pass_label), password = true)
                if (confirm) GkTextField(b, { b = it }, label = stringResource(R.string.pass_again), password = true)
            }
        },
        confirmButton = { TextButton({ onDone(a.toCharArray()) }, enabled = ok) { Text(stringResource(R.string.action_continue), style = Type.control, color = if (ok) Tokens.accentBright else Tokens.label) } }, // muted is under 4.5:1 on the dialog
        dismissButton = { TextButton(onCancel) { Text(stringResource(R.string.action_cancel), style = Type.control, color = Tokens.paper) } },
    )
}

@Composable private fun onOff(b: Boolean) = stringResource(if (b) R.string.common_on else R.string.common_off)
private fun Int.dp() = androidx.compose.ui.unit.Dp(this.toFloat())

private fun modeDesc(m: CategoryMode) = when (m) {
    CategoryMode.ALERT -> R.string.set_mode_alert
    CategoryMode.SILENT -> R.string.set_mode_silent_desc
    CategoryMode.HIDDEN -> R.string.set_mode_hidden_desc
}
