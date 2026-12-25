package dev.nullsect0r.ghostkit.ui.lock

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.nullsect0r.ghostkit.R
import dev.nullsect0r.ghostkit.ui.theme.GkButton
import dev.nullsect0r.ghostkit.ui.theme.Tokens
import dev.nullsect0r.ghostkit.ui.theme.Type

/** The app lock (PLAN §7): nothing of the app shows until the phone's own lock says it's you. */
@Composable
fun LockScreen(onUnlock: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxSize().background(Tokens.ink).systemBarsPadding().padding(Tokens.space4),
        verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(painterResource(R.drawable.ic_launcher_foreground), null, Modifier.size(96.dp))
        Spacer(Modifier.height(Tokens.space3))
        Icon(Icons.Outlined.Lock, null, Modifier.size(20.dp), tint = Tokens.accentBright)
        Spacer(Modifier.height(Tokens.space2))
        Text(stringResource(R.string.lock_title), style = Type.h2, color = Tokens.bone, textAlign = TextAlign.Center, modifier = Modifier.semantics { heading() })
        Spacer(Modifier.height(Tokens.space2))
        Text(stringResource(R.string.lock_body), style = Type.body, color = Tokens.paper, textAlign = TextAlign.Center)
        Spacer(Modifier.height(Tokens.space5))
        GkButton(stringResource(R.string.lock_unlock), onUnlock, Modifier.fillMaxWidth())
    }
}
