package dev.nullsect0r.ghostkit.ui.settings

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.common.BitMatrix
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import dev.nullsect0r.ghostkit.R
import dev.nullsect0r.ghostkit.ui.theme.ButtonKind
import dev.nullsect0r.ghostkit.ui.theme.GkButton
import dev.nullsect0r.ghostkit.ui.theme.Tokens
import dev.nullsect0r.ghostkit.ui.theme.Type

/** The QR text and how many of the user's pins it holds. */
data class QrShare(val text: String, val included: Int, val total: Int)

/** The QR's modules, no quiet zone (the sheet draws its own on [Tokens.qrPaper]). */
fun qrMatrix(text: String): BitMatrix = QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, 0, 0,
    mapOf(EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.L, EncodeHintType.MARGIN to 0, EncodeHintType.CHARACTER_SET to "UTF-8"))

/**
 * "Show as QR" (PLAN §7): the newest pins as text in a QR code, for a friend standing next to you. Any QR reader
 * gives the text; Ghost Kit on the other phone imports it from Settings. No network, no server.
 */
@Composable
fun QrSheet(share: QrShare, onCopy: () -> Unit, onClose: () -> Unit, modifier: Modifier = Modifier) {
    val matrix = remember(share.text) { runCatching { qrMatrix(share.text) }.getOrNull() }
    Column(modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(Tokens.space3), verticalArrangement = Arrangement.spacedBy(Tokens.space3)) {
        Text(stringResource(R.string.qr_title), style = Type.h3, color = Tokens.bone, modifier = Modifier.semantics { heading() })
        val counted = if (share.included < share.total) pluralStringResource(R.plurals.qr_some, share.total, share.included, share.total)
            else pluralStringResource(R.plurals.qr_all, share.included, share.included)
        Text(counted, style = Type.body, color = Tokens.bone)
        if (matrix != null && share.included > 0) {
            val desc = pluralStringResource(R.plurals.qr_desc, share.included, share.included)
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Box(Modifier.widthIn(max = 360.dp).fillMaxWidth().aspectRatio(1f).background(Tokens.qrPaper).padding(Tokens.space4)
                    .semantics { contentDescription = desc }) {
                    Canvas(Modifier.fillMaxWidth().aspectRatio(1f)) {
                        val cell = size.width / matrix.width
                        for (y in 0 until matrix.height) for (x in 0 until matrix.width) {
                            if (matrix[x, y]) drawRect(Tokens.ink, Offset(x * cell, y * cell), Size(cell + 0.5f, cell + 0.5f))
                        }
                    }
                }
            }
        }
        Text(stringResource(R.string.qr_body), style = Type.small, color = Tokens.paper)
        GkButton(stringResource(R.string.qr_copy), onCopy, Modifier.fillMaxWidth(), kind = ButtonKind.SECONDARY)
        GkButton(stringResource(R.string.action_done), onClose, Modifier.fillMaxWidth())
    }
}
