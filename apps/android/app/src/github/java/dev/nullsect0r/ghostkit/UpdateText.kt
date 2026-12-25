package dev.nullsect0r.ghostkit

import android.content.Context
import kotlin.math.roundToInt

/** What the update state says, and whether to offer "Update now". */
fun updateTextFor(ctx: Context, s: Any): Pair<String, Boolean>? = when (s) {
    is Updater.State.Available -> ctx.getString(R.string.update_available_body, s.release.version, BuildConfig.VERSION_NAME) to true
    is Updater.State.Downloading -> ctx.getString(R.string.update_downloading_progress, (s.fraction * 100).roundToInt()) to false
    is Updater.State.Installing -> ctx.getString(R.string.update_installing) to false
    is Updater.State.UpToDate -> ctx.getString(R.string.update_up_to_date_body, BuildConfig.VERSION_NAME) to false
    is Updater.State.Failed -> s.message to (s.release != null)
    is Updater.State.Checking -> null
    else -> null
}
