package dev.nullsect0r.ghostkit.ui.map

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import androidx.compose.ui.graphics.toArgb
import dev.nullsect0r.ghostkit.core.Category
import dev.nullsect0r.ghostkit.ui.theme.Tokens

/** Map symbols drawn in code from the tokens: square, flat, never colour alone (each has a shape or a letter). */
object MapIcons {
    private fun paint(c: androidx.compose.ui.graphics.Color, stroke: Float = 0f) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = c.toArgb()
        if (stroke > 0) { style = Paint.Style.STROKE; strokeWidth = stroke } else style = Paint.Style.FILL
    }

    /** A mapped ALPR camera (OpenStreetMap/DeFlock via the engine): Blindspot's danger square with a camera glyph. */
    fun camera(d: Float): Bitmap {
        val s = (20 * d).toInt()
        val b = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(b)
        c.drawRect(0f, 0f, s.toFloat(), s.toFloat(), paint(Tokens.ink))
        c.drawRect(1.5f * d, 1.5f * d, s - 1.5f * d, s - 1.5f * d, paint(Tokens.danger))
        val ink = paint(Tokens.ink)
        c.drawRect(4.5f * d, 7 * d, 12.5f * d, 13.5f * d, ink)
        c.drawPath(Path().apply { moveTo(12.5f * d, 9 * d); lineTo(16 * d, 7 * d); lineTo(16 * d, 14 * d); lineTo(12.5f * d, 12 * d); close() }, ink)
        return b
    }

    fun letter(c: Category) = when (c) {
        Category.TRACKER -> "T"; Category.POLICE -> "P"; Category.DRONE -> "D"; Category.CAMERA -> "C"
        Category.ALPR -> "A"; Category.AUDIO_SENSOR -> "S"; Category.RADAR -> "R"; Category.OTHER -> "?"
    }

    /** A Ghost Kit pin: a square with the category letter. Mobile sightings are accent; confirmed fixed gear bone. */
    fun pin(d: Float, c: Category, fixed: Boolean): Bitmap {
        val s = (26 * d).toInt()
        val b = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val cv = Canvas(b)
        cv.drawRect(0f, 0f, s.toFloat(), s.toFloat(), paint(Tokens.ink))
        cv.drawRect(2 * d, 2 * d, s - 2 * d, s - 2 * d, paint(if (fixed) Tokens.bone else Tokens.accent))
        val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Tokens.ink.toArgb(); textSize = 15 * d; textAlign = Paint.Align.CENTER; isFakeBoldText = true; typeface = android.graphics.Typeface.MONOSPACE
        }
        cv.drawText(letter(c), s / 2f, s / 2f + 5 * d, tp)
        return b
    }

    /** You: a bone square with an ink centre. */
    fun me(d: Float): Bitmap {
        val s = (18 * d).toInt()
        val b = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(b)
        c.drawRect(0f, 0f, s.toFloat(), s.toFloat(), paint(Tokens.ink))
        c.drawRect(2 * d, 2 * d, s - 2 * d, s - 2 * d, paint(Tokens.bone))
        c.drawRect(6 * d, 6 * d, s - 6 * d, s - 6 * d, paint(Tokens.ink))
        return b
    }
}
