package dev.nullsect0r.ghostkit

import android.content.Context
import android.content.Intent
import android.net.Uri
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Store build: the store updates the app; "Check for updates" opens its listing. */
object StoreUpdates {
    const val SELF_UPDATING = false
    sealed interface State { data object Idle : State }
    val state: StateFlow<State> = MutableStateFlow(State.Idle)
    suspend fun onLaunch(ctx: Context) {}
    suspend fun checkNow(ctx: Context) {
        runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=dev.nullsect0r.ghostkit")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }
    suspend fun install(ctx: Context) {}
    fun dismiss() {}
}
