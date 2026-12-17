package dev.nullsect0r.ghostkit.ui

import android.app.Application
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziATFAccessibilityCheckOptions
import com.github.takahirom.roborazzi.RoborazziATFAccessibilityChecker
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.checkRoboAccessibility
import dev.nullsect0r.ghostkit.ui.theme.GhostKitTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

const val PHONE = "w411dp-h891dp-xxhdpi"

/** Every designed state as a screenshot, each one also through Google's Accessibility Test Framework (PLAN §10). */
@OptIn(ExperimentalRoborazziApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = Application::class, sdk = [35], qualifiers = PHONE)
class StatesScreenshotTest {
    @get:Rule val compose = createComposeRule()
    private val options = RoborazziOptions()
    private val a11y = RoborazziATFAccessibilityCheckOptions(failureLevel = RoborazziATFAccessibilityChecker.CheckLevel.Warning)

    private fun shot(name: String) {
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("src/test/screenshots/$name.png", roborazziOptions = options)
        compose.onRoot().checkRoboAccessibility(a11y, options)
    }

    @Test fun home() {
        compose.setContent { GhostKitTheme { HomeScreen() } }
        shot("home")
    }
}
