package dev.nullsect0r.ghostkit.car

import androidx.car.app.model.ListTemplate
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

    private fun seed(car: androidx.car.app.CarContext) {
        val pins = listOf(pin(1, Category.ALPR, "Flock Safety"), pin(2, Category.POLICE, "Axon"), pin(3, Category.TRACKER, "")) +
            (4..9).map { pin(it, Category.CAMERA, "Hikvision $it") }
        runBlocking { car.graph.memory.importShared(pins) }
    }

    /** A fresh fix near the pins, set the way the location listener would. */
    private fun fixAt(car: androidx.car.app.CarContext, lat: Double, lon: Double) {
        val l = android.location.Location("gps").apply { latitude = lat; longitude = lon; time = System.currentTimeMillis(); accuracy = 10f }
        car.graph.scanner.location.javaClass.getDeclaredField("last").apply { isAccessible = true }.set(car.graph.scanner.location, l)
    }

    private fun checkRows(car: androidx.car.app.CarContext, rows: List<Row>) {
        assertEquals(6, rows.size, "the car shows at most six pins")
        rows.forEach { r ->
            assertTrue(r.title!!.toString().isNotBlank(), "every row has a title for the car's voice")
            assertTrue(r.texts.single().toString().isNotBlank(), "and a kind line")
        }
    }

    @Test fun populatedWithAFixIsAPoiMapOfPlacesNearestFirst() {
        val car = TestCarContext.createCarContext(ApplicationProvider.getApplicationContext())
        seed(car); fixAt(car, 45.5, -122.6)
        val t = PinsScreen(car).onGetTemplate() as PlaceListMapTemplate
        val rows = t.itemList!!.items.map { it as Row }
        checkRows(car, rows)
        rows.forEach { assertNotNull(it.metadata?.place, "each is a place on the map") }
        assertEquals("Flock Safety", rows.first().title.toString().trim(), "nearest first")
        // A pin with no vendor falls back to its category's name, never an empty title.
        assertTrue(rows.any { it.title.toString().trim() == car.getString(R.string.cat_tracker) }, rows.map { it.title.toString() }.toString())
    }

    @Test fun populatedWithoutAFixIsAPlainListNotACrash() {
        val car = TestCarContext.createCarContext(ApplicationProvider.getApplicationContext())
        seed(car)
        val t = PinsScreen(car).onGetTemplate() as ListTemplate
        checkRows(car, t.singleList!!.items.map { it as Row })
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
