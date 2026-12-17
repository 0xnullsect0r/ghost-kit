package dev.nullsect0r.ghostkit.sigupdate

import android.content.Context
import android.content.pm.PackageManager
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import dev.nullsect0r.ghostkit.core.sig.SignatureDb
import dev.nullsect0r.ghostkit.graph
import java.io.ByteArrayInputStream
import java.io.File
import java.security.Signature
import java.security.cert.CertificateFactory
import java.util.concurrent.TimeUnit

/**
 * Signature-database updates between app releases (PLAN §7, §8): a weekly fetch of `signatures.json` and its
 * signature from the public repository's `signatures-latest` release. The signature is made in CI with the app's own
 * release key, so the app verifies it against its own signing certificate: no extra key, and a debug build (or anyone
 * else) can't feed it a database. Opt-out in Settings. A newer, valid database replaces the bundled one at next start.
 */
object SignatureUpdates {
    const val URL = "https://github.com/0xnullsect0r/ghost-kit/releases/download/signatures-latest/"
    private const val FILE = "signatures.json"

    fun file(ctx: Context) = File(ctx.filesDir, FILE)

    /** The newest valid database: the downloaded one if it is newer than the bundled one. */
    fun best(ctx: Context): SignatureDb {
        val bundled = SignatureDb.bundled()
        val f = file(ctx)
        val dl = if (f.exists()) runCatching { SignatureDb.parse(f.readText()) }.getOrNull() else null
        return if (dl != null && dl.updated > bundled.updated && dl.signatures.isNotEmpty()) dl else bundled
    }

    /** Verifies [sig] over [data] with this app's own signing certificate(s). */
    fun verify(ctx: Context, data: ByteArray, sig: ByteArray): Boolean = runCatching {
        val pi = ctx.packageManager.getPackageInfo(ctx.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
        val certs = pi.signingInfo?.apkContentsSigners.orEmpty()
        val cf = CertificateFactory.getInstance("X.509")
        certs.any { c ->
            val pub = cf.generateCertificate(ByteArrayInputStream(c.toByteArray())).publicKey
            val alg = if (pub.algorithm == "EC") "SHA256withECDSA" else "SHA256with${pub.algorithm}"
            Signature.getInstance(alg).run { initVerify(pub); update(data); verify(sig) }
        }
    }.getOrDefault(false)

    fun schedule(ctx: Context, enabled: Boolean) {
        val wm = WorkManager.getInstance(ctx)
        if (!enabled) { wm.cancelUniqueWork("signatures"); return }
        wm.enqueueUniquePeriodicWork("signatures", ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<Worker>(7, TimeUnit.DAYS)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.UNMETERED).build()).build())
    }

    class Worker(ctx: Context, p: WorkerParameters) : CoroutineWorker(ctx, p) {
        override suspend fun doWork(): Result {
            val ctx = applicationContext
            if (!ctx.graph.settings.now.signatureUpdates) return Result.success()
            return runCatching {
                val http = ctx.graph.http
                val data = http.get(URL + FILE)
                val sig = http.get("$URL$FILE.sig")
                if (!verify(ctx, data, sig)) return Result.success() // not ours: ignore it
                val db = SignatureDb.parse(String(data))
                if (db.signatures.isEmpty() || db.updated <= best(ctx).updated) return Result.success()
                val tmp = File(ctx.filesDir, "$FILE.tmp"); tmp.writeBytes(data); tmp.renameTo(file(ctx))
                Result.success()
            }.getOrElse { Result.retry() }
        }
    }
}
