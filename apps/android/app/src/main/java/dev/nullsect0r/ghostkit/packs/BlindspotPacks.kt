package dev.nullsect0r.ghostkit.packs

import android.content.Context
import android.net.Uri
import dev.nullsect0r.ghostkit.Blindspot
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.io.InputStream
import java.security.MessageDigest

/**
 * Blindspot's already-downloaded packs (docs/spec/app-link.md §5): when Blindspot has a state, its `basemap.pmtiles`
 * and `cameras.geojson.gz` are copied over the on-device link instead of downloaded again. Blindspot is a cache, not
 * a trust root: the manifest must carry a valid signature under Ghost Kit's own pinned key, and every copied file must
 * match that manifest's size and sha256. Blindspot absent, too old, signed differently, or answering garbage all mean
 * "nothing shared", silently.
 */
object BlindspotPacks {
    const val AUTHORITY = "dev.nullsect0r.blindspot.packs"
    const val SCHEMA = "blindspot-shared-packs/1"
    private val ROOT: Uri = Uri.parse("content://$AUTHORITY")
    private val json = Json { ignoreUnknownKeys = true }

    @Serializable
    data class Shared(
        val region: String, val build: String? = null, val manifest: String,
        val signature: String? = null, val files: Map<String, PackFile> = emptyMap(),
    )

    @Serializable
    private data class Listing(val schema: String, val packs: List<Shared> = emptyList())

    /** A manifest from Blindspot that passed Ghost Kit's own signature check. */
    class Trusted(val bytes: ByteArray, val manifest: Manifest, val shared: Shared) {
        /** Blindspot has every file Ghost Kit wants, as this manifest describes it: no network needed. */
        val complete get() = manifest.wanted.all { (name, pf) -> shared.files[name] == pf }
    }

    /** The `packs` answer, or empty if it is missing, of another schema or malformed. */
    fun parse(text: String?): List<Shared> = text?.let {
        runCatching { json.decodeFromString<Listing>(it).takeIf { l -> l.schema == SCHEMA }?.packs }.getOrNull()
    }.orEmpty()

    /** Blindspot's provider is used only if it really is Blindspot's (an impostor claiming the authority is ignored). */
    private fun available(ctx: Context): Boolean = runCatching {
        ctx.packageManager.resolveContentProvider(AUTHORITY, 0)?.packageName == Blindspot.PACKAGE
    }.getOrDefault(false)

    /** Blindspot's installed packs, or empty without Blindspot, the provider or the permission. */
    fun list(ctx: Context): List<Shared> {
        if (!available(ctx)) return emptyList()
        return parse(runCatching { ctx.contentResolver.call(ROOT, "packs", null, null)?.getString("packs") }.getOrNull())
    }

    fun shared(ctx: Context, region: String): Shared? = list(ctx).firstOrNull { it.region == region }

    /** [s]'s manifest if its signature checks out under [key] and it is for [region]; else null. */
    fun trust(s: Shared, key: ByteArray, region: String): Trusted? {
        val sig = s.signature ?: return null
        val bytes = s.manifest.encodeToByteArray()
        if (!PackStore.verifySignature(key, bytes, sig)) return null
        val m = runCatching { json.decodeFromString<Manifest>(s.manifest) }.getOrNull() ?: return null
        return if (m.region == region && s.region == region) Trusted(bytes, m, s) else null
    }

    /** Whether a download of [region] can be served entirely by Blindspot (then it needs no network). */
    fun covers(ctx: Context, region: String): Boolean =
        shared(ctx, region)?.let { trust(it, PackStore.publicKey(ctx), region) }?.complete == true

    fun open(ctx: Context, region: String, name: String): InputStream? = if (!available(ctx)) null else runCatching {
        ctx.contentResolver.openInputStream(ROOT.buildUpon().appendPath(region).appendPath(name).build())
    }.getOrNull()

    /**
     * Copy-on-read: streams [input] into [part] while hashing it and keeps it only if it is exactly [pf] (size and
     * sha256); otherwise [part] is deleted. Blindspot swapping or deleting the file mid-read, or vanishing, fails here
     * and the caller downloads instead.
     */
    fun copyVerified(input: InputStream?, part: File, pf: PackFile): Boolean {
        if (input == null) return false
        val ok = runCatching {
            val md = MessageDigest.getInstance("SHA-256")
            var n = 0L
            input.use { i ->
                part.outputStream().use { o ->
                    val buf = ByteArray(1 shl 16)
                    while (true) {
                        val r = i.read(buf)
                        if (r < 0) break
                        n += r
                        if (n > pf.size) return@runCatching false
                        md.update(buf, 0, r)
                        o.write(buf, 0, r)
                    }
                }
            }
            n == pf.size && md.digest().joinToString("") { "%02x".format(it) } == pf.sha256
        }.getOrDefault(false)
        if (!ok) part.delete()
        return ok
    }
}
