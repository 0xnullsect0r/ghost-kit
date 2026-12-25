package dev.nullsect0r.ghostkit.wear

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.material3.ScreenScaffold
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziATFAccessibilityCheckOptions
import com.github.takahirom.roborazzi.RoborazziATFAccessibilityChecker
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.checkRoboAccessibility
import dev.nullsect0r.ghostkit.core.wear.WearProtocol
import dev.nullsect0r.ghostkit.wear.ui.theme.WearTokens
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

const val WATCH = "w227dp-h227dp-small-notlong-round-watch-xhdpi-keyshidden-nonav"

/** The watch's designed states (PLAN §5.6, §10): the alert with Real / False, and the status screen. Each through ATF. */
@OptIn(ExperimentalRoborazziApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = Application::class, sdk = [35], qualifiers = WATCH)
class WearScreenshotTest {
    @get:Rule val compose = createComposeRule()
    private val options = RoborazziOptions(compareOptions = RoborazziOptions.CompareOptions(changeThreshold = 0.005f))
    private val a11y = RoborazziATFAccessibilityCheckOptions(failureLevel = RoborazziATFAccessibilityChecker.CheckLevel.Warning)
    private val now = 1_700_000_000_000L

    private fun shot(name: String, content: @Composable () -> Unit) {
        compose.setContent { GkWearTheme { Box(Modifier.fillMaxSize().background(WearTokens.ink)) { AppScaffold { ScreenScaffold { content() } } } } }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("src/test/screenshots/$name.png", roborazziOptions = options)
        compose.onRoot().checkRoboAccessibility(a11y, options)
    }

    @Test fun alert() = shot("wear-alert") {
        AlertContent(WearProtocol.Alert("k", "tracker", "Apple · AirTag (separated)", "Following you for 12 min", 87, now), {}, {})
    }

    @Test fun alertLongTitle() = shot("wear-alert-long") {
        AlertContent(WearProtocol.Alert("k", "police", "Axon · Body camera, signal holding steady nearby", "", 64, now), {}, {})
    }

    @Test fun statusNoPhone() = shot("wear-status-no-phone") { StatusContent(null, 0) {} }

    @Test fun statusWalk() = shot("wear-status-walk") {
        StatusContent(WearProtocol.State("walk", false, "Flock Safety · ALPR camera", now, 4, now), 4) {}
    }

    @Test fun statusDrivePausedNothingYet() = shot("wear-status-paused") {
        StatusContent(WearProtocol.State("drive", true, null, null, 0, now), 0) {}
    }
}
