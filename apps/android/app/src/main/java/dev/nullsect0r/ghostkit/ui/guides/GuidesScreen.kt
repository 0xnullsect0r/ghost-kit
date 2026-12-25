package dev.nullsect0r.ghostkit.ui.guides

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.nullsect0r.ghostkit.R
import dev.nullsect0r.ghostkit.guides.GhostScore
import dev.nullsect0r.ghostkit.guides.GuideBundle
import dev.nullsect0r.ghostkit.guides.Item
import dev.nullsect0r.ghostkit.guides.Layer
import dev.nullsect0r.ghostkit.guides.Section
import dev.nullsect0r.ghostkit.ui.theme.ButtonKind
import dev.nullsect0r.ghostkit.ui.theme.GkButton
import dev.nullsect0r.ghostkit.ui.theme.GkIconButton
import dev.nullsect0r.ghostkit.ui.theme.LabelRule
import dev.nullsect0r.ghostkit.ui.theme.NumberedRow
import dev.nullsect0r.ghostkit.ui.theme.Rule
import dev.nullsect0r.ghostkit.ui.theme.Tokens
import dev.nullsect0r.ghostkit.ui.theme.Type

/** Where the guides tab is: the overview, a layer's checklist, or an article. */
sealed interface GuidePage {
    data object Home : GuidePage
    data class OfLayer(val layer: String) : GuidePage
    data class Article(val path: String) : GuidePage
}

data class GuideActions(
    val toggle: (String, Boolean) -> Unit = { _, _ -> },
    val action: (String) -> Unit = {},
    val openWeb: (String) -> Unit = {},
)

/** The guides (PLAN §5.3): overall ghost score, five layers with their scores, the anti-stalker list, legal. */
@Composable
fun GuidesScreen(b: GuideBundle, done: Set<String>, page: GuidePage, go: (GuidePage) -> Unit, actions: GuideActions, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize().background(Tokens.ink)) {
        when (page) {
            GuidePage.Home -> Home(b, done, go)
            is GuidePage.OfLayer -> b.layers.firstOrNull { it.layer == page.layer }?.let { LayerPage(it, done, go, actions) }
            is GuidePage.Article -> ArticlePage(b, page.path, go, actions)
        }
    }
}

@Composable
private fun Home(b: GuideBundle, done: Set<String>, go: (GuidePage) -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Tokens.space3)) {
        Text(stringResource(R.string.guides_score).uppercase(), style = Type.label, color = Tokens.label)
        val overall = GhostScore.overall(b, done)
        val overallDesc = stringResource(R.string.score_desc, overall)
        Row(Modifier.clearAndSetSemantics { text = AnnotatedString(overallDesc) }, verticalAlignment = Alignment.Bottom) {
            Text("$overall", style = Type.num(56.sp), color = Tokens.accentBright)
            Text(" / 100", style = Type.num(20.sp, androidx.compose.ui.text.font.FontWeight.Normal), color = Tokens.label, modifier = Modifier.padding(bottom = 8.dp))
        }
        Text(stringResource(R.string.guides_score_body), style = Type.small, color = Tokens.paper)
        Spacer(Modifier.height(Tokens.space3))
        LabelRule(stringResource(R.string.guides_layers))
        b.scored.forEach { l ->
            val s = GhostScore.layer(l, done)
            val sDesc = stringResource(R.string.score_desc, s)
            NumberedRow(l.order, l.title, l.summary, onClick = { go(GuidePage.OfLayer(l.layer)) }, trailing = {
                Box(Modifier.clearAndSetSemantics { text = AnnotatedString(sDesc) }) {
                    Text("$s", style = Type.num(22.sp), color = if (s > 0) Tokens.accentBright else Tokens.label, modifier = Modifier.padding(start = Tokens.space2))
                }
            })
        }
        Spacer(Modifier.height(Tokens.space3))
        b.layers.filter { !it.scored }.forEach { l ->
            GkButton(l.title, { go(GuidePage.OfLayer(l.layer)) }, Modifier.fillMaxWidth(), kind = ButtonKind.DANGER)
            Spacer(Modifier.height(Tokens.space2))
        }
        LabelRule(stringResource(R.string.guides_read))
        listOf("living.md" to R.string.guides_living, "ratings.md" to R.string.guides_ratings, "threat-model.md" to R.string.guides_threat, "legal.md" to R.string.guides_legal).forEach { (p, t) ->
            Row(Modifier.fillMaxWidth().clickable { go(GuidePage.Article(p)) }.heightIn(min = 48.dp).padding(vertical = Tokens.space2), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(t), style = Type.bodyStrong, color = Tokens.accentBright)
            }
            Rule()
        }
        Spacer(Modifier.height(Tokens.space3))
        Text(stringResource(R.string.guides_ground_rules), style = Type.small, color = Tokens.label)
    }
}

@Composable
private fun LayerPage(l: Layer, done: Set<String>, go: (GuidePage) -> Unit, a: GuideActions) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Tokens.space3)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            GkIconButton(Icons.AutoMirrored.Outlined.ArrowBack, stringResource(R.string.action_back), { go(GuidePage.Home) }, filled = false)
            Spacer(Modifier.width(Tokens.space2))
            Text(l.title, style = Type.h2, color = Tokens.bone, modifier = Modifier.weight(1f).semantics { heading() })
            if (l.scored) {
                val ls = GhostScore.layer(l, done)
                val lsDesc = stringResource(R.string.score_desc, ls)
                Box(Modifier.clearAndSetSemantics { text = AnnotatedString(lsDesc) }) { Text("$ls", style = Type.num(28.sp), color = Tokens.accentBright) }
            }
        }
        Text(l.summary, style = Type.body, color = Tokens.paper, modifier = Modifier.padding(vertical = Tokens.space2))
        GhostScore.next(l, done)?.takeIf { l.scored }?.let { Text(stringResource(R.string.guides_next, it.text), style = Type.small, color = Tokens.bone) }
        Section.entries.forEach { sec ->
            val items = l.items.filter { it.section == sec }
            if (items.isEmpty()) return@forEach
            LabelRule(stringResource(when (sec) { Section.SETUP -> R.string.sec_setup; Section.HABIT -> R.string.sec_habit; Section.TRIP -> R.string.sec_trip; Section.MAINTENANCE -> R.string.sec_maintenance }))
            items.forEach { CheckRow(it, it.id in done, a) }
        }
        Spacer(Modifier.height(Tokens.space3))
        GkButton(stringResource(R.string.guides_read_layer), { go(GuidePage.Article(l.article)) }, Modifier.fillMaxWidth(), kind = ButtonKind.SECONDARY)
    }
}

@Composable
private fun CheckRow(it: Item, checked: Boolean, a: GuideActions) {
    val state = stringResource(if (checked) R.string.check_done else R.string.check_todo)
    Column {
        Row(
            Modifier.fillMaxWidth().toggleable(checked, role = Role.Checkbox) { v -> a.toggle(it.id, v) }
                .semantics { stateDescription = state }.heightIn(min = 56.dp).padding(vertical = Tokens.space2),
            verticalAlignment = Alignment.Top,
        ) {
            Box(Modifier.size(22.dp).background(if (checked) Tokens.accent else Tokens.lineStrong).padding(2.dp).clearAndSetSemantics {}, contentAlignment = Alignment.Center) {
                Box(Modifier.fillMaxSize().background(if (checked) Tokens.accent else Tokens.ink))
                if (checked) Text("✓", style = Type.label, color = Tokens.ink)
            }
            Spacer(Modifier.width(Tokens.space3))
            Column(Modifier.weight(1f)) {
                Text(it.text, style = Type.body, color = if (checked) Tokens.paper else Tokens.bone)
                Text(stringResource(R.string.check_meta, it.rating, it.cost.ifEmpty { "–" }, it.legal), style = Type.small, color = Tokens.label)
            }
        }
        it.action?.let { act ->
            GkButton(stringResource(when (act) { "tracker_sweep" -> R.string.action_tracker_sweep; "camera_sweep" -> R.string.action_camera_sweep; else -> R.string.action_call_hotline }),
                { a.action(act) }, Modifier.padding(start = 38.dp, bottom = Tokens.space2), kind = ButtonKind.SECONDARY, dense = true)
        }
        Rule()
    }
}

@Composable
private fun ArticlePage(b: GuideBundle, path: String, go: (GuidePage) -> Unit, a: GuideActions) {
    val text = b.doc(path) ?: return
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Tokens.space3)) {
        GkIconButton(Icons.AutoMirrored.Outlined.ArrowBack, stringResource(R.string.action_back), { go(GuidePage.Home) }, filled = false)
        Markdown(text, onLink = { dest ->
            when {
                dest.startsWith("http") -> a.openWeb(dest)
                dest.substringBefore('#').endsWith(".md") -> {
                    val base = path.substringBeforeLast('/', "")
                    val target = java.io.File(if (base.isEmpty()) dest else "$base/$dest").normalize().path.replace('\\', '/')
                    go(GuidePage.Article(target))
                }
            }
        })
        Spacer(Modifier.height(Tokens.space6))
    }
}
