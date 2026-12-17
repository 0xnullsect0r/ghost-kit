package dev.nullsect0r.ghostkit.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.Image
import dev.nullsect0r.ghostkit.R
import dev.nullsect0r.ghostkit.ui.theme.Tokens
import dev.nullsect0r.ghostkit.ui.theme.Type

/** The M0 home: the three parts of the kit and the honest limits. Replaced by the real screens from M3. */
@Composable
fun HomeScreen() {
    Column(
        Modifier.fillMaxSize().background(Tokens.ink).safeDrawingPadding().verticalScroll(rememberScrollState())
            .padding(horizontal = Tokens.space3, vertical = Tokens.space4),
        verticalArrangement = Arrangement.spacedBy(Tokens.space3),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(painterResource(R.drawable.ic_launcher_foreground), contentDescription = null, Modifier.size(56.dp()))
            Spacer(Modifier.width(Tokens.space2))
            Column {
                Text(stringResource(R.string.app_name).uppercase(), style = Type.wordmark, color = Tokens.bone,
                    modifier = Modifier.semantics { heading() })
                Text(stringResource(R.string.tagline), style = Type.small, color = Tokens.paper)
            }
        }
        Text(stringResource(R.string.home_status).uppercase(), style = Type.label, color = Tokens.accentBright)
        Card(R.string.tab_detector, R.string.home_detector_body)
        Card(R.string.tab_map, R.string.home_map_body)
        Card(R.string.tab_guides, R.string.home_guides_body)
        Card(R.string.cant_do_title, R.string.cant_do_body)
    }
}

@Composable
private fun Card(title: Int, body: Int) {
    Column(Modifier.fillMaxWidth().background(Tokens.ink2).border(1.dp(), Tokens.line).padding(Tokens.space3)) {
        Text(stringResource(title), style = Type.h3, color = Tokens.bone, modifier = Modifier.semantics { heading() })
        Spacer(Modifier.height(Tokens.space1))
        Text(stringResource(body), style = Type.body, color = Tokens.paper)
    }
}

private fun Int.dp() = androidx.compose.ui.unit.Dp(this.toFloat())
