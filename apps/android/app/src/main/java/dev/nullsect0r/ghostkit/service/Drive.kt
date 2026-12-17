package dev.nullsect0r.ghostkit.service

import android.os.Handler
import android.os.Looper
import dev.nullsect0r.ghostkit.core.scan.ScanMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Automatic Drive mode (PLAN §5.4): on while the chosen car's Bluetooth is connected (or Blindspot navigates, M6),
 * and for 5 minutes after it disconnects. It only switches the mode of the running service: it never starts a
 * location service from the background, which Android refuses.
 */
class DriveTrigger(private val graceMs: Long = 5 * 60_000) {
    private val main = Handler(Looper.getMainLooper())
    private val reasons = mutableSetOf<String>()
    private val _active = MutableStateFlow(false)
    val active: StateFlow<Boolean> = _active
    private val off = Runnable { _active.value = reasons.isNotEmpty() }

    fun on(reason: String) {
        main.removeCallbacks(off)
        reasons += reason
        _active.value = true
    }

    fun off(reason: String) {
        reasons -= reason
        if (reasons.isEmpty()) { main.removeCallbacks(off); main.postDelayed(off, graceMs) }
    }

    fun clear() { reasons.clear(); main.removeCallbacks(off); _active.value = false }

    fun effective(chosen: ScanMode): ScanMode = if (_active.value) ScanMode.DRIVE else chosen

    companion object { const val CAR = "car"; const val BLINDSPOT = "blindspot" }
}
