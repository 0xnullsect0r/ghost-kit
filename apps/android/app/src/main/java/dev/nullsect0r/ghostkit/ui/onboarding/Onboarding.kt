package dev.nullsect0r.ghostkit.ui.onboarding

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.Icon
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.nullsect0r.ghostkit.R
import dev.nullsect0r.ghostkit.ui.theme.ButtonKind
import dev.nullsect0r.ghostkit.ui.theme.GkButton
import dev.nullsect0r.ghostkit.ui.theme.LabelRule
import dev.nullsect0r.ghostkit.ui.theme.NumberedRow
import dev.nullsect0r.ghostkit.ui.theme.Panel
import dev.nullsect0r.ghostkit.ui.theme.Tokens
import dev.nullsect0r.ghostkit.ui.theme.Type

/**
 * First run: what Ghost Kit does and can't do, then the prominent disclosure (Google Play's User Data policy
 * shape: what is collected, why, that it runs in the background, that nothing leaves the phone) right before the
 * permission request. "Not now" leaves the app usable (guides, map) without scanning.
 */
@Composable
fun Onboarding(onAllow: () -> Unit, onNotNow: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxSize().background(Tokens.ink).systemBarsPadding().verticalScroll(rememberScrollState()).padding(Tokens.space3),
        verticalArrangement = Arrangement.spacedBy(Tokens.space3),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(painterResource(R.drawable.ic_launcher_foreground), null, Modifier.size(64.dp))
            Spacer(Modifier.width(Tokens.space2))
            Column {
                Text(stringResource(R.string.app_name).uppercase(), style = Type.wordmark, color = Tokens.bone, modifier = Modifier.semantics { heading() })
                Text(stringResource(R.string.tagline), style = Type.small, color = Tokens.paper)
            }
        }
        Column {
            NumberedRow(1, stringResource(R.string.tab_detector), stringResource(R.string.onb_detector))
            NumberedRow(2, stringResource(R.string.tab_map), stringResource(R.string.onb_map))
            NumberedRow(3, stringResource(R.string.tab_guides), stringResource(R.string.onb_guides))
        }
        LabelRule(stringResource(R.string.cant_do_title))
        Text(stringResource(R.string.cant_do_body), style = Type.body, color = Tokens.paper)
        WifiTip()
        Panel(Modifier.fillMaxWidth(), border = Tokens.lineStrong) {
            Text(stringResource(R.string.disclosure_title), style = Type.h3, color = Tokens.bone, modifier = Modifier.semantics { heading() })
            Spacer(Modifier.height(Tokens.space2))
            Text(stringResource(R.string.disclosure_body), style = Type.body, color = Tokens.bone)
        }
        GkButton(stringResource(R.string.disclosure_allow), onAllow, Modifier.fillMaxWidth())
        GkButton(stringResource(R.string.disclosure_not_now), onNotNow, Modifier.fillMaxWidth(), kind = ButtonKind.SECONDARY)
        Spacer(Modifier.height(Tokens.space4))
    }
}

/** The Wi-Fi scan throttling tip (PLAN §5.4), folded to one line until tapped; it's also in Settings, Tips. */
@Composable
private fun WifiTip() {
    var open by rememberSaveable { mutableStateOf(false) }
    val label = stringResource(if (open) R.string.tip_hide else R.string.tip_show)
    Row(
        Modifier.fillMaxWidth().border(1.dp, Tokens.line).clickable(onClickLabel = label, role = Role.Button) { open = !open }
            .heightIn(min = 48.dp).padding(horizontal = Tokens.space2, vertical = Tokens.space1),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(Icons.Outlined.Wifi, null, Modifier.padding(top = 12.dp).size(20.dp), tint = Tokens.paper)
        Spacer(Modifier.width(Tokens.space2))
        Column(Modifier.weight(1f).padding(vertical = 10.dp)) {
            Text(stringResource(R.string.tip_wifi_title), style = Type.bodyStrong, color = Tokens.bone)
            if (open) Text(stringResource(R.string.tip_wifi_body), style = Type.small, color = Tokens.paper, modifier = Modifier.padding(top = Tokens.space1))
        }
        Icon(if (open) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, null, Modifier.padding(top = 12.dp).size(20.dp), tint = Tokens.paper)
    }
}
