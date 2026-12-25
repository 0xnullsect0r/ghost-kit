package dev.nullsect0r.ghostkit.lock

import android.app.Application
import android.view.WindowManager
import androidx.fragment.app.FragmentActivity
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * With the app lock on, the Recents thumbnail must not show the app. Android 13+ has setRecentsScreenshotEnabled;
 * on Android 10-12 (minSdk 29) the only way is FLAG_SECURE, which otherwise left the last screen readable there.
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [29])
class RecentsProtectionTest {
    @Test fun androidTenToTwelveUseFlagSecure() {
        val a = Robolectric.buildActivity(FragmentActivity::class.java).setup().get()
        fun secure() = a.window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE != 0
        AppLock.hideFromRecents(a, true)
        assertTrue(secure())
        AppLock.hideFromRecents(a, false)
        assertFalse(secure())
    }
}
