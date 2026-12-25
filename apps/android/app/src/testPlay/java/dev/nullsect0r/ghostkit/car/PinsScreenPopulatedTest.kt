package dev.nullsect0r.ghostkit.car

import androidx.car.app.model.PaneTemplate
import androidx.car.app.model.PlaceListMapTemplate
import androidx.car.app.model.Row
import androidx.car.app.testing.TestCarContext
import androidx.test.core.app.ApplicationProvider
import dev.nullsect0r.ghostkit.R
import dev.nullsect0r.ghostkit.core.Category
import dev.nullsect0r.ghostkit.core.memory.Pin
import dev.nullsect0r.ghostkit.core.memory.PinRules
import dev.nullsect0r.ghostkit.graph
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * The car's designed states past "no pins yet" (PLAN §5.5, §10): a populated POI list (at most six, each a place with
 * a spoken title and a kind line) and a pin's detail with its one action, Navigate. Car templates have no pixels to
 * screenshot on the JVM; what the host reads aloud is the accessible surface, so that is what is checked.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = TestApp::class)
class PinsScreenPopulatedTest {
    private val now = System.currentTimeMillis()

    private fun pin(i: Int, cat: Category, vendor: String) = Pin("gk:$i", cat, PinRules.kindFor(cat), 45.5 + i * 0.05, -122.6 - i * 0.05, 100.0,
        now - 3_600_000L, now - i * 60_000L, now + 86_400_000L, detectionCount = i + 1, vendor = vendor)

    @Test fun populatedListIsAPoiTemplateOfPlaces() {
        val car = TestCarContext.createCarContext(ApplicationProvider.getApplicationContext())
        val pins = listOf(pin(1, Category.ALPR, "Flock Safety"), pin(2, Category.POLICE, "Axon"), pin(3, Category.TRACKER, "")) +
            (4..9).map { pin(it, Category.CAMERA, "Hikvision $it") }
        runBlocking { car.graph.memory.importShared(pins) }

        val t = PinsScreen(car).onGetTemplate() as PlaceListMapTemplate
        val rows = t.itemList!!.items.map { it as Row }
        assertEquals(6, rows.size, "the car shows at most six pins")
        rows.forEach { r ->
            assertTrue(r.title!!.toString().isNotBlank(), "every row has a title for the car's voice")
            assertTrue(r.texts.single().toString().isNotBlank(), "and a kind line")
            assertNotNull(r.metadata?.place, "and is a place on the map")
        }
        // With no location, newest first: the vendor-less tracker's title falls back to its category, never blank.
        assertTrue(rows.any { it.title.toString().trim() == car.getString(R.string.cat_tracker) }, rows.map { it.title.toString() }.toString())
    }

    @Test fun detailHasOneNavigateAction() {
        val car = TestCarContext.createCarContext(ApplicationProvider.getApplicationContext())
        val t = PinDetail(car, pin(1, Category.ALPR, "Flock Safety")).onGetTemplate() as PaneTemplate
        assertEquals("Flock Safety", t.title.toString())
        val actions = t.pane.actions
        assertEquals(1, actions.size)
        assertEquals(car.getString(R.string.car_navigate), actions.single().title.toString())
        assertEquals(car.resources.getQuantityString(R.plurals.car_seen, 2, 2), (t.pane.rows.single() as Row).texts.single().toString())
    }
}
