package dev.nullsect0r.ghostkit.lock

import android.app.Activity
import android.content.Context
import android.view.WindowManager
import android.os.Build
import android.os.SystemClock
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * The optional app lock (PLAN §7). It gates only the app's screens: the scanner, its notifications and their
 * Real / False actions keep working while locked. State lives for the process, so a cold start is always locked
 * (when the setting is on) and coming back after more than [GRACE_MS] in the background locks again.
 * The prompt is the system's (AndroidX Biometric), so it works without Google services.
 */
object AppLock {
    const val GRACE_MS = 60_000L

    /** Strong biometrics or the screen lock. Android 10 can't combine strong biometrics with the PIN, so weak there. */
    val authenticators: Int get() = if (Build.VERSION.SDK_INT >= 30) BIOMETRIC_STRONG or DEVICE_CREDENTIAL else BIOMETRIC_WEAK or DEVICE_CREDENTIAL

    private val _locked = MutableStateFlow(true)
    val locked: StateFlow<Boolean> = _locked
    private var backgroundedAt: Long? = null
    /** The prompt (or the PIN screen it opens) is up: leaving the activity for it isn't "going to the background". */
    private var prompting = false

    /** The phone has a screen lock (or biometrics) this can use. */
    fun available(ctx: Context): Boolean = BiometricManager.from(ctx).canAuthenticate(authenticators) == BiometricManager.BIOMETRIC_SUCCESS

    fun onStop() { if (!prompting) backgroundedAt = SystemClock.elapsedRealtime() }

    /** On every start: lock again if the app was away longer than the grace period. */
    fun onStart(enabled: Boolean) {
        val away = backgroundedAt?.let { SystemClock.elapsedRealtime() - it }
        backgroundedAt = null
        if (!enabled) { _locked.value = false; return }
        if (away != null && away > GRACE_MS) _locked.value = true
    }

    /** The setting just changed in the open app: turning it on doesn't lock the screen the user is looking at. */
    fun unlockNow() { _locked.value = false }

    /** Shows the system prompt; [onResult] gets true on success, false if it was dismissed or failed. */
    fun prompt(activity: FragmentActivity, title: String, subtitle: String, onResult: (Boolean) -> Unit) {
        if (prompting) return
        prompting = true
        val p = BiometricPrompt(activity, ContextCompat.getMainExecutor(activity), object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) { prompting = false; onResult(true) }
            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) { prompting = false; onResult(false) }
        })
        val info = BiometricPrompt.PromptInfo.Builder().setTitle(title).setSubtitle(subtitle).setAllowedAuthenticators(authenticators).build()
        runCatching { p.authenticate(info) }.onFailure { prompting = false; onResult(false) }
    }

    /**
     * With the lock on, the recent-apps thumbnail doesn't show the app's screens. Android 13+ can turn off just the
     * thumbnail; on Android 10-12 the only way is FLAG_SECURE (which also blocks screenshots while the lock is on).
     */
    fun hideFromRecents(activity: Activity, hide: Boolean) {
        if (Build.VERSION.SDK_INT >= 33) activity.setRecentsScreenshotEnabled(!hide)
        else if (hide) activity.window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        else activity.window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
    }

    /** Unlocks with the prompt. */
    fun unlock(activity: FragmentActivity, title: String, subtitle: String) = prompt(activity, title, subtitle) { ok -> if (ok) _locked.value = false }
}
