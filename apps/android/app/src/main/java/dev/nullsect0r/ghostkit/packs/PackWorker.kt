package dev.nullsect0r.ghostkit.packs

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.ServiceInfo
import androidx.core.app.NotificationCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.ForegroundInfo
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import dev.nullsect0r.ghostkit.R
import dev.nullsect0r.ghostkit.graph
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Downloads one state's map and cameras: the signed manifest first (rejected if the signature fails), then each
 * wanted file with Range resume into `.part`, checked against the manifest's size and SHA-256. Then the camera
 * delta (small, unsigned, schema-checked by the engine), refreshed by [refreshDeltas].
 */
class PackWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    private val region get() = inputData.getString(KEY_REGION)!!

    override suspend fun getForegroundInfo(): ForegroundInfo = foreground(0, 0)

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val g = applicationContext.graph
        val store = g.packs
        val dir = store.dir(region).apply { mkdirs() }
        try {
            runCatching { setForeground(foreground(0, 0)) }
            val manifestBytes = g.http.get(BASE + "$region/manifest.json")
            val sig = g.http.get(BASE + "$region/manifest.json.sig").decodeToString()
            if (!PackStore.verifySignature(PackStore.publicKey(applicationContext), manifestBytes, sig)) throw PackException("bad signature")
            val manifest = store.json.decodeFromString<Manifest>(manifestBytes.decodeToString())
            if (manifest.region != region) throw PackException("wrong region")
            val files = manifest.wanted
            val total = files.values.sumOf { it.size }
            var done = 0L
            for ((name, pf) in files.entries.sortedBy { it.value.size }) {
                ensureActive()
                val target = File(dir, name)
                if (target.exists() && target.length() == pf.size && File(dir, "$name.ok").takeIf { it.exists() }?.readText() == pf.sha256) { done += pf.size; continue }
                val part = File(dir, "$name.part")
                g.http.download(BASE + "$region/$name", part, pf.size) { got ->
                    g.packProgress.value = g.packProgress.value + (region to ((done + got).toFloat() / total))
                    notify(done + got, total)
                }
                if (part.length() != pf.size || PackStore.sha256(part) != pf.sha256) { part.delete(); throw PackException("integrity check failed: $name") }
                target.delete(); part.renameTo(target)
                File(dir, "$name.ok").writeText(pf.sha256)
                done += pf.size
            }
            runCatching { File(dir, "delta.json.gz").writeBytes(g.http.get(BASE + "$region/cameras-$region.delta.json.gz")) }
            File(dir, "manifest.json").writeBytes(manifestBytes)
            File(dir, ".installed").writeText(manifest.build)
            store.refresh()
            g.packProgress.value = g.packProgress.value - region
            g.reloadCameras()
            Result.success()
        } catch (e: PackException) {
            g.packProgress.value = g.packProgress.value - region
            Result.failure(workDataOf(KEY_ERROR to e.message))
        } catch (e: kotlinx.coroutines.CancellationException) {
            g.packProgress.value = g.packProgress.value - region
            throw e
        } catch (e: Exception) {
            if (runAttemptCount < 5) Result.retry() else { g.packProgress.value = g.packProgress.value - region; Result.failure(workDataOf(KEY_ERROR to (e.message ?: "download failed"))) }
        }
    }

    private fun notify(done: Long, total: Long) {
        applicationContext.getSystemService(NotificationManager::class.java).notify(NOTIF_ID, notification(done, total).build())
    }

    private fun notification(done: Long, total: Long): NotificationCompat.Builder {
        ensureChannel(applicationContext)
        val name = applicationContext.graph.packs.bundledRegions.firstOrNull { it.id == region }?.name ?: region
        val pct = if (total > 0) (done * 100 / total).toInt() else 0
        return NotificationCompat.Builder(applicationContext, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_ghost)
            .setContentTitle(applicationContext.getString(R.string.packs_downloading, name))
            .setContentText(if (total > 0) applicationContext.getString(R.string.packs_progress, (done / 1_000_000).toInt(), (total / 1_000_000).toInt()) else "")
            .setProgress(100, pct, total <= 0)
            .setOngoing(true).setOnlyAlertOnce(true).setSilent(true)
            .addAction(0, applicationContext.getString(R.string.action_pause), WorkManager.getInstance(applicationContext).createCancelPendingIntent(id))
    }

    private fun foreground(done: Long, total: Long) = ForegroundInfo(NOTIF_ID, notification(done, total).build(), ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)

    companion object {
        const val BASE = "https://blindspot.aricummings.com/downloads/blindspot/packs/"
        const val KEY_REGION = "region"
        const val KEY_ERROR = "error"
        const val CHANNEL = "downloads"
        private const val NOTIF_ID = 41

        fun ensureChannel(ctx: Context) {
            val nm = ctx.getSystemService(NotificationManager::class.java)
            if (nm.getNotificationChannel(CHANNEL) == null) nm.createNotificationChannel(NotificationChannel(CHANNEL, ctx.getString(R.string.channel_downloads), NotificationManager.IMPORTANCE_LOW))
        }

        fun start(ctx: Context, region: String) {
            val req = OneTimeWorkRequestBuilder<PackWorker>()
                .setInputData(workDataOf(KEY_REGION to region))
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).setRequiresStorageNotLow(true).build())
                .addTag("pack").build()
            WorkManager.getInstance(ctx).enqueueUniqueWork("pack:$region", ExistingWorkPolicy.KEEP, req)
        }

        fun cancel(ctx: Context, region: String) = WorkManager.getInstance(ctx).cancelUniqueWork("pack:$region")
    }
}
