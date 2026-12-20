package dev.nullsect0r.ghostkit.ui.live

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import dev.nullsect0r.ghostkit.R
import dev.nullsect0r.ghostkit.core.Category
import dev.nullsect0r.ghostkit.scan.LiveState
import dev.nullsect0r.ghostkit.ui.theme.GkIconButton
import dev.nullsect0r.ghostkit.ui.theme.LabelRule
import dev.nullsect0r.ghostkit.ui.theme.Panel
import dev.nullsect0r.ghostkit.ui.theme.Rule
import dev.nullsect0r.ghostkit.ui.theme.Tokens
import dev.nullsect0r.ghostkit.ui.theme.Type

/**
 * A guided sweep (PLAN §5.1): trackers (the anti-stalker flow) or hidden cameras (a room). It lists only that kind,
 * strongest first, with the honest limits: a camera that doesn't radiate can't be found this way.
 */
@Composable
fun SweepScreen(kind: Category, state: LiveState, nowMs: Long, onBack: () -> Unit, onOpen: (String) -> Unit = {}, modifier: Modifier = Modifier) {
    val found = state.devices.filter { it.latest.category == kind }.sortedByDescending { it.latest.advert.rssi }
    Column(modifier.fillMaxSize().background(Tokens.ink).systemBarsPadding()) {
        Row(Modifier.padding(Tokens.space3), verticalAlignment = Alignment.CenterVertically) {
            GkIconButton(Icons.AutoMirrored.Outlined.ArrowBack, stringResource(R.string.action_back), onBack, filled = false)
            Spacer(Modifier.width(Tokens.space2))
            Text(stringResource(if (kind == Category.TRACKER) R.string.sweep_trackers_title else R.string.sweep_cameras_title), style = Type.h2, color = Tokens.bone,
                modifier = Modifier.semantics { heading() })
        }
        Panel(Modifier.fillMaxWidth().padding(horizontal = Tokens.space3)) {
            Text(stringResource(if (kind == Category.TRACKER) R.string.sweep_trackers_how else R.string.sweep_cameras_how), style = Type.body, color = Tokens.bone)
            Spacer(Modifier.padding(Tokens.space1))
            Text(stringResource(if (kind == Category.TRACKER) R.string.sweep_trackers_limits else R.string.sweep_cameras_limits), style = Type.small, color = Tokens.paper)
        }
        LabelRule(pluralStringResource(R.plurals.sweep_found, found.size, found.size), Modifier.padding(horizontal = Tokens.space3))
        LazyColumn(Modifier.fillMaxSize()) {
            items(found, key = { it.key }) { d -> DeviceRow(d, nowMs) { onOpen(d.key) }; Rule() }
        }
    }
}
