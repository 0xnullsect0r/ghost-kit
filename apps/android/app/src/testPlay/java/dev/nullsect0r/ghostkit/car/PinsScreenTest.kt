package dev.nullsect0r.ghostkit.car

import androidx.car.app.model.PlaceListMapTemplate
import androidx.car.app.testing.TestCarContext
import androidx.test.core.app.ApplicationProvider
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The car's pin list renders as a POI template (empty state: the "no pins yet" message). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = TestApp::class)
class PinsScreenTest {
    @Test fun emptyListUsesThePoiTemplate() {
        val car = TestCarContext.createCarContext(ApplicationProvider.getApplicationContext())
        val t = PinsScreen(car).onGetTemplate()
        assertTrue(t is PlaceListMapTemplate)
        assertEquals(0, t.itemList!!.items.size)
    }
}
