package dev.nullsect0r.ghostkit.ui.map

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import dev.nullsect0r.ghostkit.R
import dev.nullsect0r.ghostkit.core.memory.Pin
import dev.nullsect0r.ghostkit.core.osm.OsmNearby
import dev.nullsect0r.ghostkit.core.osm.OsmTags
import dev.nullsect0r.ghostkit.core.osm.OsmXml
import dev.nullsect0r.ghostkit.ui.theme.Banner
import dev.nullsect0r.ghostkit.ui.theme.ButtonKind
import dev.nullsect0r.ghostkit.ui.theme.GkButton
import dev.nullsect0r.ghostkit.ui.theme.GkIconButton
import dev.nullsect0r.ghostkit.ui.theme.GkTextField
import dev.nullsect0r.ghostkit.ui.theme.LabelRule
import dev.nullsect0r.ghostkit.ui.theme.Tokens
import dev.nullsect0r.ghostkit.ui.theme.Type
import kotlinx.coroutines.launch

/** What the map needs for OpenStreetMap submission (docs/spec/osm.md); the default is "feature off". */
data class OsmHooks(
    /** Settings → "Submit cameras to OpenStreetMap" is on and this build has a client id. */
    val enabled: Boolean = false,
    val signedIn: Boolean = false,
    val signIn: () -> Unit = {},
    val nearby: suspend (Pin) -> Result<List<OsmNearby>> = { Result.success(emptyList()) },
    val submit: suspend (Pin, Map<String, String>, String) -> Result<Long> = { _, _, _ -> Result.failure(IllegalStateException()) },
    val openNode: (Long) -> Unit = {},
)

private sealed interface Dupes {
    data object Checking : Dupes
    data class Found(val list: List<OsmNearby>) : Dupes
    data object Failed : Dupes
}

/**
 * The review before an upload: exactly the point and tags that will be sent, every tag editable, the changeset
 * comment, and a warning when OSM already has a surveillance node within 30 m. Nothing is sent until "Upload".
 */
@Composable
fun OsmReviewSheet(p: Pin, osm: OsmHooks, close: () -> Unit) {
    val tags = remember(p.id) { mutableStateListOf<Pair<String, String>>().apply { addAll(OsmTags.forPin(p).toList()) } }
    var comment by remember(p.id) { mutableStateOf(OsmTags.defaultComment(p)) }
    var dupes by remember(p.id) { mutableStateOf<Dupes>(Dupes.Checking) }
    var sending by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var done by remember { mutableStateOf<Long?>(null) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(p.id) { dupes = osm.nearby(p).fold({ Dupes.Found(it) }, { Dupes.Failed }) }

    Text(stringResource(R.string.osm_review_label).uppercase(), style = Type.label, color = Tokens.label)
    Text(stringResource(R.string.osm_review_title), style = Type.h3, color = Tokens.bone, modifier = Modifier.semantics { heading() })
    done?.let { id ->
        Text(stringResource(R.string.osm_done, id), style = Type.body, color = Tokens.bone)
        GkButton(stringResource(R.string.osm_view), { osm.openNode(id) }, Modifier.fillMaxWidth(), kind = ButtonKind.SECONDARY)
        GkButton(stringResource(R.string.action_ok), close, Modifier.fillMaxWidth())
        return
    }
    Text(stringResource(R.string.osm_review_body), style = Type.small, color = Tokens.paper)

    LabelRule(stringResource(R.string.osm_position))
    Text("${OsmXml.coord(p.lat)}, ${OsmXml.coord(p.lon)}", style = Type.body, color = Tokens.bone)
    when (val d = dupes) {
        Dupes.Checking -> Text(stringResource(R.string.osm_dupes_checking), style = Type.small, color = Tokens.label)
        Dupes.Failed -> Banner(stringResource(R.string.osm_dupes_failed), Icons.Outlined.Info)
        is Dupes.Found -> if (d.list.isEmpty()) Text(stringResource(R.string.osm_dupes_none), style = Type.small, color = Tokens.paper)
        else Banner(pluralStringResource(R.plurals.osm_dupes_found, d.list.size, d.list.size, Math.round(d.list.first().distanceM).toInt()),
            Icons.Outlined.WarningAmber, tone = Tokens.danger, action = stringResource(R.string.osm_view), onAction = { osm.openNode(d.list.first().node.id) })
    }

    LabelRule(stringResource(R.string.osm_tags))
    tags.forEachIndexed { i, (k, v) ->
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Tokens.space2)) {
            GkTextField(k, { tags[i] = it to tags[i].second }, Modifier.weight(1f), label = stringResource(R.string.osm_key))
            GkTextField(v, { tags[i] = tags[i].first to it }, Modifier.weight(1f), label = stringResource(R.string.osm_value))
            GkIconButton(Icons.Outlined.Close, stringResource(R.string.osm_remove_tag, k), { tags.removeAt(i) }, filled = false)
        }
    }
    GkButton(stringResource(R.string.osm_add_tag), { tags.add("" to "") }, kind = ButtonKind.GHOST, dense = true)
    GkTextField(comment, { comment = it }, Modifier.fillMaxWidth(), label = stringResource(R.string.osm_comment), singleLine = false)

    val map = tags.toMap()
    val duplicateKeys = tags.size != map.size
    val problems = OsmTags.problems(map, p.lat, p.lon)
    val ok = problems.isEmpty() && !duplicateKeys && comment.isNotBlank()
    if (!ok) Text(stringResource(R.string.osm_fix_tags), style = Type.small, color = Tokens.danger)
    error?.let { Banner(it, Icons.Outlined.WarningAmber, tone = Tokens.danger) }

    if (!osm.signedIn) {
        GkButton(stringResource(R.string.osm_sign_in), osm.signIn, Modifier.fillMaxWidth())
    } else {
        val found = (dupes as? Dupes.Found)?.list?.isNotEmpty() == true
        GkButton(stringResource(if (sending) R.string.osm_uploading else if (found) R.string.osm_upload_anyway else R.string.osm_upload), {
            sending = true; error = null
            scope.launch {
                osm.submit(p, map, comment).fold({ done = it }, { error = it.message ?: it.javaClass.simpleName })
                sending = false
            }
        }, Modifier.fillMaxWidth(), enabled = ok && !sending && dupes != Dupes.Checking)
    }
    GkButton(stringResource(R.string.action_cancel), close, Modifier.fillMaxWidth(), kind = ButtonKind.SECONDARY, enabled = !sending)
}
