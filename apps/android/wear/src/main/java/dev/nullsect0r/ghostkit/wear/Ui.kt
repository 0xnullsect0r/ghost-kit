package dev.nullsect0r.ghostkit.wear

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.material3.ColorScheme
import com.google.android.gms.wearable.Wearable
import dev.nullsect0r.ghostkit.core.wear.WearProtocol
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

/** The brand on the watch: ink ground, bone text, phosphor green accent (generated from the shared tokens). */
private val W = dev.nullsect0r.ghostkit.wear.ui.theme.WearTokens

@Composable
private fun GkWearTheme(content: @Composable () -> Unit) = MaterialTheme(
    colorScheme = ColorScheme(primary = W.accent, onPrimary = W.ink, background = W.ink, onBackground = W.bone, onSurface = W.bone, surfaceContainer = W.ink2),
    content = content,
)

/** One alert, with big Real / False buttons sent back to the phone (PLAN §5.6). */
class AlertActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val a = intent.getStringExtra(EXTRA)?.let { WearProtocol.decode(WearProtocol.Alert.serializer(), it.toByteArray()) } ?: run { finish(); return }
        val node = intent.getStringExtra(EXTRA_NODE)
        setContent {
            GkWearTheme {
                AppScaffold { ScreenScaffold {
                    Column(Modifier.fillMaxSize().padding(horizontal = 14.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        Text(a.title, color = W.bone, fontSize = 15.sp, textAlign = TextAlign.Center, maxLines = 3)
                        Text(stringResource(R.string.sure, a.confidence), color = W.paper, fontSize = 13.sp)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button({ send(node, a.key, true) }, Modifier.width(72.dp).height(52.dp), colors = ButtonDefaults.buttonColors(containerColor = W.accent, contentColor = W.ink)) {
                                Text(stringResource(R.string.mark_real), fontSize = 15.sp)
                            }
                            Button({ send(node, a.key, false) }, Modifier.width(72.dp).height(52.dp), colors = ButtonDefaults.buttonColors(containerColor = W.ink2, contentColor = W.bone)) {
                                Text(stringResource(R.string.mark_false), fontSize = 15.sp)
                            }
                        }
                    }
                } }
            }
        }
    }

    private fun send(node: String?, key: String, real: Boolean) {
        lifecycleScope.launch {
            runCatching {
                val target = node ?: Wearable.getNodeClient(this@AlertActivity).connectedNodes.await().firstOrNull()?.id ?: return@runCatching
                Wearable.getMessageClient(this@AlertActivity).sendMessage(target, WearProtocol.MARK, WearProtocol.encode(WearProtocol.Mark.serializer(), WearProtocol.Mark(key, real))).await()
            }
            getSystemService(android.app.NotificationManager::class.java).cancel(key.hashCode())
            finish()
        }
    }

    companion object { const val EXTRA = "alert"; const val EXTRA_NODE = "node" }
}

/** The app screen: mode (tap to switch), the last detection and today's count. */
class StatusActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WearState.load(this)
        setContent {
            GkWearTheme {
                val s by WearState.state.collectAsState()
                AppScaffold { ScreenScaffold {
                    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        Text("GHOST KIT", color = W.paper, fontSize = 12.sp)
                        val st = s
                        if (st == null) Text(stringResource(R.string.no_phone), color = W.bone, fontSize = 14.sp, textAlign = TextAlign.Center)
                        else {
                            Text(if (st.paused) stringResource(R.string.paused) else modeName(st.mode), color = W.accentBright, fontSize = 20.sp)
                            Text(stringResource(R.string.today, WearState.todayCount(st)), color = W.bone, fontSize = 14.sp)
                            Text(st.lastTitle?.let { stringResource(R.string.last, it) } ?: stringResource(R.string.none_yet), color = W.paper, fontSize = 12.sp, textAlign = TextAlign.Center, maxLines = 2)
                            Spacer(Modifier.height(6.dp))
                            Button({ ModeActivity.toggle(this@StatusActivity, st.mode) }, Modifier.fillMaxWidth().height(48.dp)) {
                                Text(modeName(if (st.mode == "drive") "walk" else "drive"), fontSize = 15.sp)
                            }
                        }
                    }
                } }
            }
        }
    }

    @Composable private fun modeName(m: String) = stringResource(when (m) { "drive" -> R.string.mode_drive; "low_power" -> R.string.mode_low_power; else -> R.string.mode_walk })
}

/** Invisible: sends a mode switch to the phone (from the tile's button) and closes. */
class ModeActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        toggle(this, WearState.load(this)?.mode ?: "walk")
        finish()
    }

    companion object {
        fun toggle(ctx: android.content.Context, current: String) {
            val next = if (current == "drive") "walk" else "drive"
            val app = ctx.applicationContext
            kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                runCatching {
                    Wearable.getNodeClient(app).connectedNodes.await().forEach { n ->
                        Wearable.getMessageClient(app).sendMessage(n.id, WearProtocol.MODE, WearProtocol.encode(WearProtocol.Mode.serializer(), WearProtocol.Mode(next))).await()
                    }
                }
            }
        }
    }
}
