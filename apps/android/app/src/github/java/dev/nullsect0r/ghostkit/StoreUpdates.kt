package dev.nullsect0r.ghostkit

import android.content.Context
import kotlinx.coroutines.flow.StateFlow

/** GitHub build: the self-updater (docs/spec/updates.md). */
object StoreUpdates {
    const val SELF_UPDATING = true
    val state: StateFlow<Updater.State> get() = Updater.state
    suspend fun onLaunch(ctx: Context) { if (!Updater.launchChecked) { Updater.launchChecked = true; Updater.check(ctx, quiet = true) } }
    suspend fun checkNow(ctx: Context) = Updater.check(ctx)
    suspend fun install(ctx: Context) {
        val r = (Updater.state.value as? Updater.State.Available)?.release ?: (Updater.state.value as? Updater.State.Failed)?.release ?: return
        if (!Updater.canInstall(ctx)) { Updater.openInstallPermission(ctx); return }
        Updater.install(ctx, r)
    }
    fun dismiss() = Updater.dismiss()
}
