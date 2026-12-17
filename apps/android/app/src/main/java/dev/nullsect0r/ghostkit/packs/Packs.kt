package dev.nullsect0r.ghostkit.packs

import android.content.Context
import android.util.Base64
import dev.nullsect0r.blindspot.core.feed.CameraFeed
import dev.nullsect0r.blindspot.core.geo.BBox
import dev.nullsect0r.blindspot.core.geo.LatLon
import dev.nullsect0r.blindspot.core.model.Camera
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.bouncycastle.crypto.params.Ed25519PublicKeyParameters
import org.bouncycastle.crypto.signers.Ed25519Signer
import java.io.File
import java.io.InputStream
import java.security.MessageDigest
import java.util.zip.GZIPInputStream

@Serializable
data class RegionInfo(val id: String, val name: String, val bbox: List<Double>, val size: Long? = null, val cameras: Int? = null, val build: String? = null) {
    val box get() = BBox(bbox[0], bbox[1], bbox[2], bbox[3])
}

@Serializable
data class RegionList(val schema: String? = null, val build: String? = null, val regions: List<RegionInfo> = emptyList())

@Serializable
data class PackFile(val size: Long, val sha256: String)

@Serializable
data class Manifest(
    val schema: String, val region: String, val name: String, val build: String, val bbox: List<Double>,
    val cameras: Int? = null, val files: Map<String, PackFile>,
) {
    val box get() = BBox(bbox[0], bbox[1], bbox[2], bbox[3])
    /** Ghost Kit takes only the map and the cameras (no routing tiles, no search index): PLAN §5.2. */
    val wanted get() = files.filterKeys { it in PackStore.WANTED }
}

class PackException(msg: String) : Exception(msg)

/**
 * Map packs (PLAN §5.2): Blindspot's region packs (its docs/spec/packs.md), of which Ghost Kit downloads only
 * `basemap.pmtiles` and `cameras.geojson.gz`, each checked against the Ed25519-signed manifest (the same pinned key
 * as Blindspot). `<external files>/packs/<region>/`, no storage permission.
 */
class PackStore(private val ctx: Context) {
    val json = Json { ignoreUnknownKeys = true }
    val root: File = File(ctx.getExternalFilesDir(null) ?: ctx.filesDir, "packs").apply { mkdirs() }

    private val _installed = MutableStateFlow(scan())
    val installed: StateFlow<List<Manifest>> = _installed

    fun dir(region: String) = File(root, region)
    fun file(region: String, name: String) = File(dir(region), name)

    val bundledRegions: List<RegionInfo> by lazy {
        json.decodeFromString<RegionList>(ctx.assets.open("regions.json").use { it.readBytes().decodeToString() }).regions
    }

    fun regionAt(p: LatLon): RegionInfo? = bundledRegions.filter { it.box.contains(p) }.minByOrNull { (it.bbox[2] - it.bbox[0]) * (it.bbox[3] - it.bbox[1]) }

    fun refresh() { _installed.value = scan() }

    val basemaps: List<File> get() = installed.value.map { file(it.region, "basemap.pmtiles") }.filter { it.exists() }

    /** Every installed pack's cameras with its deltas applied (engine parser and delta rule). */
    fun cameras(): List<Camera> = installed.value.flatMap { m ->
        val f = file(m.region, "cameras.geojson.gz")
        if (!f.exists()) return@flatMap emptyList()
        var cams = runCatching { CameraFeed.parse(GZIPInputStream(f.inputStream()).use { it.readBytes().decodeToString() }).cameras }.getOrDefault(emptyList())
        file(m.region, "delta.json.gz").takeIf { it.exists() }?.let { d ->
            runCatching { cams = CameraFeed.apply(cams, CameraFeed.parseDelta(GZIPInputStream(d.inputStream()).use { it.readBytes().decodeToString() })) }
        }
        cams
    }.distinctBy { it.id }

    private fun scan(): List<Manifest> = (root.listFiles() ?: emptyArray()).mapNotNull { d ->
        val m = File(d, "manifest.json").takeIf { File(d, ".installed").exists() } ?: return@mapNotNull null
        runCatching { json.decodeFromString<Manifest>(m.readText()) }.getOrNull()
    }.sortedBy { it.name }

    fun delete(region: String) { dir(region).deleteRecursively(); refresh() }

    fun usedBytes(): Long = root.walkTopDown().filter { it.isFile }.sumOf { it.length() }

    companion object {
        val WANTED = setOf("basemap.pmtiles", "cameras.geojson.gz")

        fun publicKey(ctx: Context): ByteArray = Base64.decode(ctx.assets.open("pack-key.pub").use { it.readBytes() }.decodeToString().trim(), Base64.DEFAULT)

        fun verifySignature(key: ByteArray, message: ByteArray, signatureB64: String): Boolean = runCatching {
            val sig = Base64.decode(signatureB64.trim(), Base64.DEFAULT)
            val v = Ed25519Signer()
            v.init(false, Ed25519PublicKeyParameters(key, 0))
            v.update(message, 0, message.size)
            v.verifySignature(sig)
        }.getOrDefault(false)

        fun sha256(f: File): String = f.inputStream().use { sha256(it) }

        fun sha256(input: InputStream): String {
            val md = MessageDigest.getInstance("SHA-256")
            val buf = ByteArray(1 shl 16)
            while (true) { val n = input.read(buf); if (n < 0) break; md.update(buf, 0, n) }
            return md.digest().joinToString("") { "%02x".format(it) }
        }
    }
}
