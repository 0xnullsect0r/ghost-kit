package dev.nullsect0r.ghostkit.ui.guides

import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import dev.nullsect0r.ghostkit.ui.theme.PlexMono
import dev.nullsect0r.ghostkit.ui.theme.Rule
import dev.nullsect0r.ghostkit.ui.theme.Tokens
import dev.nullsect0r.ghostkit.ui.theme.Type
import org.commonmark.ext.gfm.tables.TableBlock
import org.commonmark.ext.gfm.tables.TableCell
import org.commonmark.ext.gfm.tables.TableHead
import org.commonmark.ext.gfm.tables.TableRow
import org.commonmark.ext.gfm.tables.TablesExtension
import org.commonmark.node.BlockQuote
import org.commonmark.node.BulletList
import org.commonmark.node.Code
import org.commonmark.node.Emphasis
import org.commonmark.node.FencedCodeBlock
import org.commonmark.node.HardLineBreak
import org.commonmark.node.Heading
import org.commonmark.node.IndentedCodeBlock
import org.commonmark.node.Link
import org.commonmark.node.ListItem
import org.commonmark.node.Node
import org.commonmark.node.OrderedList
import org.commonmark.node.Paragraph
import org.commonmark.node.SoftLineBreak
import org.commonmark.node.StrongEmphasis
import org.commonmark.node.Text as MdText
import org.commonmark.node.ThematicBreak
import org.commonmark.parser.Parser

/**
 * A small Markdown renderer for the guides (headings, paragraphs, lists, tables, quotes, code, links), in the house
 * type. Links to other guide files call [onLink] with the path; web links too (the caller opens a browser).
 * Task-list markers ("[ ] ") are shown as plain list items: the real checklists are on the layer screens.
 */
@Composable
fun Markdown(text: String, onLink: (String) -> Unit, modifier: Modifier = Modifier) {
    val doc = remember(text) { Parser.builder().extensions(listOf(TablesExtension.create())).build().parse(text) }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Tokens.space2)) { Blocks(doc, onLink) }
}

@Composable
private fun Blocks(parent: Node, onLink: (String) -> Unit) {
    var n = parent.firstChild
    while (n != null) { Block(n, onLink); n = n.next }
}

@Composable
private fun Block(n: Node, onLink: (String) -> Unit) {
    when (n) {
        is Heading -> Text(inline(n, onLink), style = when (n.level) { 1 -> Type.h1; 2 -> Type.h2; else -> Type.h3 }, color = Tokens.bone,
            modifier = Modifier.padding(top = if (n.level <= 2) Tokens.space3 else Tokens.space2).semantics { heading() })
        is Paragraph -> Text(inline(n, onLink), style = Type.body, color = Tokens.bone)
        is BulletList, is OrderedList -> Column(verticalArrangement = Arrangement.spacedBy(Tokens.space1)) {
            var i = (n as? OrderedList)?.markerStartNumber ?: 1
            var c = n.firstChild
            while (c != null) {
                if (c is ListItem) {
                    Row {
                        Text(if (n is OrderedList) "${i++}." else "–", style = Type.body, color = Tokens.label, modifier = Modifier.width(28.dp))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Tokens.space1)) { Blocks(c, onLink) }
                    }
                }
                c = c.next
            }
        }
        is BlockQuote -> Column(Modifier.padding(start = Tokens.space2).border(0.dp, Tokens.line).padding(start = Tokens.space2)) { Blocks(n, onLink) }
        is FencedCodeBlock -> Text(n.literal.trimEnd(), style = Type.small.copy(fontFamily = PlexMono), color = Tokens.paper)
        is IndentedCodeBlock -> Text(n.literal.trimEnd(), style = Type.small.copy(fontFamily = PlexMono), color = Tokens.paper)
        is ThematicBreak -> Rule()
        is TableBlock -> Table(n, onLink)
        else -> Blocks(n, onLink)
    }
}

@Composable
private fun Table(t: TableBlock, onLink: (String) -> Unit) {
    val rows = ArrayList<Pair<Boolean, List<TableCell>>>()
    var sec = t.firstChild
    while (sec != null) {
        var r = sec.firstChild
        while (r != null) {
            if (r is TableRow) {
                val cells = ArrayList<TableCell>()
                var c = r.firstChild
                while (c != null) { if (c is TableCell) cells += c; c = c.next }
                rows += (sec is TableHead) to cells
            }
            r = r.next
        }
        sec = sec.next
    }
    // On a phone, a table reads best as cards: the first cell as the title, every other cell under its header.
    val head = rows.firstOrNull { it.first }?.second?.map { inline(it, onLink).text }
    Column(Modifier.border(1.dp, Tokens.line)) {
        rows.filter { !it.first }.forEach { (_, cells) ->
            Column(Modifier.padding(horizontal = Tokens.space2, vertical = Tokens.space2)) {
                cells.firstOrNull()?.let { Text(inline(it, onLink), style = Type.bodyStrong, color = Tokens.bone) }
                cells.drop(1).forEachIndexed { i, c ->
                    val h = head?.getOrNull(i + 1)
                    Text(buildAnnotatedString {
                        if (!h.isNullOrBlank()) withStyle(SpanStyle(color = Tokens.label)) { append("$h: ") }
                        append(inline(c, onLink))
                    }, style = Type.small, color = Tokens.paper)
                }
            }
            Rule()
        }
    }
}

private fun inline(n: Node, onLink: (String) -> Unit): AnnotatedString = buildAnnotatedString {
    fun walk(x: Node) {
        var c = x.firstChild
        while (c != null) {
            when (c) {
                is MdText -> append(c.literal.replace("[ ] ", "").replace("[x] ", ""))
                is SoftLineBreak -> append(" ")
                is HardLineBreak -> append("\n")
                is Code -> withStyle(SpanStyle(fontFamily = PlexMono, color = Tokens.paper)) { append(c.literal) }
                is Emphasis -> withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { walk(c) }
                is StrongEmphasis -> withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { walk(c) }
                is Link -> {
                    val dest = c.destination
                    withLink(LinkAnnotation.Clickable(dest, TextLinkStyles(SpanStyle(color = Tokens.accentBright))) { onLink(dest) }) { walk(c) }
                }
                else -> walk(c)
            }
            c = c.next
        }
    }
    walk(n)
}
