package dev.nullsect0r.ghostkit.wear

import android.content.ComponentName
import android.content.Context
import androidx.wear.tiles.TileService
import androidx.wear.watchface.complications.datasource.ComplicationDataSourceUpdateRequester
import dev.nullsect0r.ghostkit.core.wear.WearProtocol
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** The last state the phone sent (mode, last detection, today's count), kept for the tile and complication. */
object WearState {
    private const val PREFS = "state"
    private val _state = MutableStateFlow<WearProtocol.State?>(null)
    val state: StateFlow<WearProtocol.State?> = _state

    fun load(ctx: Context): WearProtocol.State? {
        _state.value?.let { return it }
        val b = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("json", null) ?: return null
        return WearProtocol.decode(WearProtocol.State.serializer(), b.toByteArray()).also { _state.value = it }
    }

    fun save(ctx: Context, s: WearProtocol.State) {
        _state.value = s
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("json", String(WearProtocol.encode(WearProtocol.State.serializer(), s))).apply()
        runCatching { TileService.getUpdater(ctx).requestUpdate(GhostTileService::class.java) }
        runCatching { ComplicationDataSourceUpdateRequester.create(ctx, ComponentName(ctx, CountComplicationService::class.java)).requestUpdateAll() }
    }

    /** "today" only counts if the phone said it today. */
    fun todayCount(s: WearProtocol.State?): Int =
        if (s == null || java.time.Instant.ofEpochMilli(s.updatedMs).atZone(java.time.ZoneId.systemDefault()).toLocalDate() != java.time.LocalDate.now()) 0 else s.today
}
