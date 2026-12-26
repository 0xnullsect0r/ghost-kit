package dev.nullsect0r.ghostkit.wear

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import androidx.wear.protolayout.LayoutElementBuilders
import androidx.wear.tiles.RequestBuilders
import dev.nullsect0r.ghostkit.core.wear.WearProtocol
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** The tile's two states, and what TalkBack says on each (PLAN §5.6, §10): the whole tile, and the mode button. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [35])
class TileTest {
    private val ctx get() = ApplicationProvider.getApplicationContext<Application>()

    @Before fun clear() {
        ctx.getSharedPreferences("state", 0).edit().clear().commit()
        WearState::class.java.getDeclaredField("_state").apply { isAccessible = true }
            .let { @Suppress("UNCHECKED_CAST") (it.get(WearState) as kotlinx.coroutines.flow.MutableStateFlow<WearProtocol.State?>).value = null }
    }

    private fun root(): LayoutElementBuilders.Box {
        // onTileRequest is protected (the tile host calls it): reach it the way the host does, by reflection here.
        val svc = Robolectric.setupService(GhostTileService::class.java)
        val m = GhostTileService::class.java.getDeclaredMethod("onTileRequest", RequestBuilders.TileRequest::class.java).apply { isAccessible = true }
        @Suppress("UNCHECKED_CAST")
        val tile = (m.invoke(svc, RequestBuilders.TileRequest.Builder().build()) as com.google.common.util.concurrent.ListenableFuture<androidx.wear.tiles.TileBuilders.Tile>).get()
        return tile.tileTimeline!!.timelineEntries.single().layout!!.root as LayoutElementBuilders.Box
    }

    private fun button(root: LayoutElementBuilders.Box): LayoutElementBuilders.Box? =
        (root.contents.single() as LayoutElementBuilders.Column).contents.filterIsInstance<LayoutElementBuilders.Box>()
            .firstOrNull { it.modifiers?.clickable != null }

    @Test fun noPhoneYet() {
        val r = root()
        assertEquals(ctx.getString(R.string.tile_desc, "–", ctx.getString(R.string.no_phone)), r.modifiers!!.semantics!!.contentDescription!!.value)
        assertNull(button(r), "no mode button before the phone has said anything")
    }

    @Test fun walkingWithALastDetection() {
        WearState.save(ctx, WearProtocol.State("walk", false, "Flock Safety · ALPR camera", 1L, 2, System.currentTimeMillis()))
        val r = root()
        assertEquals(ctx.getString(R.string.tile_desc, ctx.getString(R.string.mode_walk), "Flock Safety · ALPR camera"), r.modifiers!!.semantics!!.contentDescription!!.value)
        val b = assertNotNull(button(r))
        assertEquals(ctx.getString(R.string.switch_to, ctx.getString(R.string.mode_drive)), b.modifiers!!.semantics!!.contentDescription!!.value)
    }
}
