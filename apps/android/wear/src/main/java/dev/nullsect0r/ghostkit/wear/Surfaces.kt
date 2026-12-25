package dev.nullsect0r.ghostkit.wear

import android.app.PendingIntent
import android.content.Intent
import android.graphics.drawable.Icon
import androidx.wear.protolayout.ActionBuilders
import androidx.wear.protolayout.ColorBuilders.argb
import androidx.wear.protolayout.DimensionBuilders.dp
import androidx.wear.protolayout.DimensionBuilders.expand
import androidx.wear.protolayout.DimensionBuilders.sp
import androidx.wear.protolayout.LayoutElementBuilders
import androidx.wear.protolayout.ModifiersBuilders
import androidx.wear.protolayout.ResourceBuilders
import androidx.wear.protolayout.TimelineBuilders
import androidx.wear.tiles.RequestBuilders
import androidx.wear.tiles.TileBuilders
import androidx.wear.tiles.TileService
import androidx.wear.watchface.complications.data.ComplicationData
import androidx.wear.watchface.complications.data.ComplicationType
import androidx.wear.watchface.complications.data.MonochromaticImage
import androidx.wear.watchface.complications.data.PlainComplicationText
import androidx.wear.watchface.complications.data.ShortTextComplicationData
import androidx.wear.watchface.complications.datasource.ComplicationRequest
import androidx.wear.watchface.complications.datasource.SuspendingComplicationDataSourceService
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture

/** The tile (PLAN §5.6): scan mode, last detection, and a one-tap Walk / Drive switch. */
class GhostTileService : TileService() {
    override fun onTileRequest(req: RequestBuilders.TileRequest): ListenableFuture<TileBuilders.Tile> {
        val s = WearState.load(this)
        val mode = when { s == null -> "–"; s.paused -> getString(R.string.paused); s.mode == "drive" -> getString(R.string.mode_drive); s.mode == "low_power" -> getString(R.string.mode_low_power); else -> getString(R.string.mode_walk) }
        val last = s?.lastTitle ?: getString(if (s == null) R.string.no_phone else R.string.none_yet)
        val toggle = ModifiersBuilders.Clickable.Builder().setId("mode").setOnClick(
            ActionBuilders.LaunchAction.Builder().setAndroidActivity(
                ActionBuilders.AndroidActivity.Builder().setPackageName(packageName).setClassName(ModeActivity::class.java.name).build(),
            ).build(),
        ).build()
        val button = LayoutElementBuilders.Box.Builder().setWidth(dp(120f)).setHeight(dp(48f))
            .setModifiers(ModifiersBuilders.Modifiers.Builder().setClickable(toggle)
                .setBackground(ModifiersBuilders.Background.Builder().setColor(argb(ACCENT)).build())
                .setSemantics(ModifiersBuilders.Semantics.Builder().setContentDescription(getString(R.string.switch_to, getString(if (s?.mode == "drive") R.string.mode_walk else R.string.mode_drive))).build()).build())
            .addContent(text(getString(if (s?.mode == "drive") R.string.mode_walk else R.string.mode_drive).uppercase(), 14f, INK, true)).build()
        val col = LayoutElementBuilders.Column.Builder().setHorizontalAlignment(LayoutElementBuilders.HORIZONTAL_ALIGN_CENTER)
            .addContent(text("GHOST KIT", 12f, LABEL, true))
            .addContent(text(mode, 22f, BRIGHT, true))
            .addContent(text(getString(R.string.today, WearState.todayCount(s)), 14f, BONE))
            .addContent(LayoutElementBuilders.Box.Builder().setWidth(dp(170f)).addContent(
                LayoutElementBuilders.Text.Builder().setText(last).setMaxLines(2).setMultilineAlignment(LayoutElementBuilders.TEXT_ALIGN_CENTER)
                    .setFontStyle(LayoutElementBuilders.FontStyle.Builder().setSize(sp(12f)).setColor(argb(PAPER)).build()).build()).build())
            .addContent(LayoutElementBuilders.Spacer.Builder().setHeight(dp(8f)).build())
        if (s != null) col.addContent(button)
        val root = LayoutElementBuilders.Box.Builder().setWidth(expand()).setHeight(expand())
            .setModifiers(ModifiersBuilders.Modifiers.Builder().setSemantics(ModifiersBuilders.Semantics.Builder().setContentDescription(getString(R.string.tile_desc, mode, last)).build()).build())
            .addContent(col.build()).build()
        return Futures.immediateFuture(TileBuilders.Tile.Builder().setResourcesVersion("1").setFreshnessIntervalMillis(15 * 60_000)
            .setTileTimeline(TimelineBuilders.Timeline.fromLayoutElement(root)).build())
    }

    override fun onTileResourcesRequest(req: RequestBuilders.ResourcesRequest): ListenableFuture<ResourceBuilders.Resources> =
        Futures.immediateFuture(ResourceBuilders.Resources.Builder().setVersion("1").build())

    private fun text(s: String, size: Float, color: Int, bold: Boolean = false) = LayoutElementBuilders.Text.Builder().setText(s)
        .setFontStyle(LayoutElementBuilders.FontStyle.Builder().setSize(sp(size)).setColor(argb(color))
            .setWeight(if (bold) LayoutElementBuilders.FONT_WEIGHT_BOLD else LayoutElementBuilders.FONT_WEIGHT_NORMAL).build()).build()

    private companion object {
        val T = dev.nullsect0r.ghostkit.wear.ui.theme.WearTokens
        val INK = T.inkArgb; val ACCENT = T.accentArgb; val BRIGHT = T.accentBrightArgb
        val BONE = T.boneArgb; val PAPER = T.paperArgb; val LABEL = T.labelArgb
    }
}

/** The complication (PLAN §5.6): today's alert count. Tap opens the app. */
class CountComplicationService : SuspendingComplicationDataSourceService() {
    override fun getPreviewData(type: ComplicationType): ComplicationData? = data(type, 3)

    override suspend fun onComplicationRequest(request: ComplicationRequest): ComplicationData? = data(request.complicationType, WearState.todayCount(WearState.load(this)))

    private fun data(type: ComplicationType, n: Int): ComplicationData? {
        if (type != ComplicationType.SHORT_TEXT) return null
        val open = PendingIntent.getActivity(this, 0, Intent(this, StatusActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        return ShortTextComplicationData.Builder(PlainComplicationText.Builder("$n").build(), PlainComplicationText.Builder(getString(R.string.complication_desc, n)).build())
            .setTitle(PlainComplicationText.Builder(getString(R.string.complication_title)).build())
            .setMonochromaticImage(MonochromaticImage.Builder(Icon.createWithResource(this, R.drawable.ic_stat_ghost)).build())
            .setTapAction(open).build()
    }
}
