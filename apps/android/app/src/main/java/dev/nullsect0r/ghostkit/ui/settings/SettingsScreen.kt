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
import dev.nullsect0r.ghostkit.core.alert.WatchlistEntry
import dev.nullsect0r.ghostkit.core.scan.ScanMode
import dev.nullsect0r.ghostkit.data.Settings
import dev.nullsect0r.ghostkit.ui.icon
import dev.nullsect0r.ghostkit.ui.label
import dev.nullsect0r.ghostkit.ui.theme.Banner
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
    val bonded: () -> List<BondedDevice> = { emptyList() },
    val requestBackgroundLocation: () -> Unit = {},
    val openSource: () -> Unit = {},
)

@Composable
fun SettingsScreen(s: Settings, hasBackgroundLocation: Boolean, version: String, actions: SettingsActions, modifier: Modifier = Modifier) {
    var pickCar by remember { mutableStateOf(false) }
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
        Category.entries.forEach { c ->
            val a = s.alerts.of(c)
            fun set(n: CategoryAlert) = up { it.copy(alerts = it.alerts.copy(categories = it.alerts.categories + (c to n))) }
            ToggleRow(stringResource(c.label()), a.enabled, { set(a.copy(enabled = it)) }, icon = c.icon(),
                subtitle = if (a.enabled) stringResource(R.string.set_alert_sub, onOff(a.sound), onOff(a.haptic)) else null)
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
        Rule()

        LabelRule(stringResource(R.string.set_watchlist), Modifier.padding(horizontal = Tokens.space3))
        if (s.watchlist.isEmpty()) Text(stringResource(R.string.set_watchlist_empty), style = Type.small, color = Tokens.paper, modifier = Modifier.padding(horizontal = Tokens.space3))
        s.watchlist.forEach { w ->
            ListRow(w.label, subtitle = stringResource(if (w.action == WatchlistEntry.Action.IGNORE) R.string.watch_ignore else R.string.watch_always)) {
                GkButton(stringResource(R.string.action_remove), { up { it.copy(watchlist = it.watchlist - w) } }, kind = ButtonKind.GHOST, dense = true)
            }
        }
        Rule()

        LabelRule(stringResource(R.string.set_tips), Modifier.padding(horizontal = Tokens.space3))
        ListRow(stringResource(R.string.tip_wifi_title), subtitle = stringResource(R.string.tip_wifi_body), icon = Icons.Outlined.Wifi)
        ListRow(stringResource(R.string.cant_do_title), subtitle = stringResource(R.string.cant_do_body), icon = Icons.Outlined.Info)
        Rule()
        LabelRule(stringResource(R.string.set_about), Modifier.padding(horizontal = Tokens.space3))
        ListRow(stringResource(R.string.about_version, version), subtitle = stringResource(R.string.about_body), onClick = actions.openSource)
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

@Composable private fun onOff(b: Boolean) = stringResource(if (b) R.string.common_on else R.string.common_off)
private fun Int.dp() = androidx.compose.ui.unit.Dp(this.toFloat())
