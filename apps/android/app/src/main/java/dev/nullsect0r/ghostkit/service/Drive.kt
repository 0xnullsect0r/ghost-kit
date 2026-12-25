package dev.nullsect0r.ghostkit.service

import android.app.AlarmManager
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import dev.nullsect0r.ghostkit.core.scan.DriveGrace
import dev.nullsect0r.ghostkit.core.scan.ScanMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Automatic Drive mode (PLAN §5.4): on while the chosen car's Bluetooth is connected (or Blindspot navigates, M6),
 * and for 5 minutes after it disconnects. It only switches the mode of the running service: it never starts a
 * location service from the background, which Android refuses.
 *
 * The 5 minutes are real time ([DriveGrace] uses the elapsed-since-boot clock). A Handler delay alone stops counting
 * while the phone sleeps, which could keep Drive-level scanning and GPS running long after leaving the car, so a
 * non-waking alarm also ends it the next time the phone is awake anyway.
 */
class DriveTrigger(private val ctx: Context? = null, graceMs: Long = 5 * 60_000) {
    private val main = Handler(Looper.getMainLooper())
    private val grace = DriveGrace(graceMs)
    private val _active = MutableStateFlow(false)
    val active: StateFlow<Boolean> = _active
    private val check = Runnable { evaluate() }
    private val alarm = AlarmManager.OnAlarmListener { evaluate() }
    private val alarms get() = ctx?.getSystemService(AlarmManager::class.java)

    fun on(reason: String) {
        cancelTimers()
        grace.on(reason)
        _active.value = true
    }

    fun off(reason: String) {
        val now = SystemClock.elapsedRealtime()
        grace.off(reason, now)
        cancelTimers()
        val offAt = grace.offAtMs
        if (offAt == null) { evaluate(); return }
        main.postDelayed(check, offAt - now)
        // Not a wakeup alarm and not exact (no permission needed): it fires within a minute of the deadline, or at
        // the next moment the phone is awake for something else.
        runCatching { alarms?.setWindow(AlarmManager.ELAPSED_REALTIME, offAt, 60_000, "ghostkit:drive-off", alarm, main) }
    }

    fun clear() { grace.clear(); cancelTimers(); _active.value = false }

    fun effective(chosen: ScanMode): ScanMode = if (_active.value) ScanMode.DRIVE else chosen

    private fun evaluate() {
        val now = SystemClock.elapsedRealtime()
        val on = grace.active(now)
        _active.value = on
        main.removeCallbacks(check)
        if (!on) runCatching { alarms?.cancel(alarm) }
        else grace.offAtMs?.let { main.postDelayed(check, it - now) }
    }

    private fun cancelTimers() {
        main.removeCallbacks(check)
        runCatching { alarms?.cancel(alarm) }
    }

    companion object { const val CAR = "car"; const val BLINDSPOT = "blindspot" }
}
