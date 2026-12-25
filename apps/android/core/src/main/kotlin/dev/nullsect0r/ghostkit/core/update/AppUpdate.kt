package dev.nullsect0r.ghostkit.core.update

/** Release helpers for the GitHub self-updater (docs/spec/updates.md). */
object AppUpdate {
    /**
     * vX.Y.Z → X·10000 + Y·100 + Z; null for anything else (suffixes like -rc1 are ignored). Y and Z stay below 100,
     * or v0.100.0 would equal v1.0.0.
     */
    fun versionCode(tag: String): Int? {
        val m = Regex("""^v?(\d{1,4})\.(\d{1,2})\.(\d{1,2})$""").find(tag.trim()) ?: return null
        val (a, b, c) = m.destructured
        return a.toInt() * 10000 + b.toInt() * 100 + c.toInt()
    }

    /** Local builds (versionCode 1) never offer updates. */
    fun isNewer(tag: String, installed: Int): Boolean {
        if (installed <= 1) return false
        return (versionCode(tag) ?: return false) > installed
    }

    fun pickApk(tag: String, names: List<String>): String? {
        val v = tag.removePrefix("v")
        return names.firstOrNull { it == "GhostKit-$v.apk" } ?: names.filter { it.endsWith(".apk") }.singleOrNull()
    }

    /**
     * Only release assets of this repository over HTTPS: the release JSON names the download URLs, and nothing else
     * should be streamed into an install session or read as SHA256SUMS.
     */
    fun isReleaseAsset(url: String, repo: String): Boolean =
        url.startsWith("https://github.com/$repo/releases/download/") && !url.contains("..") && !url.contains('@')

    /** The hash for [file] in a SHA256SUMS text (`<hex>  <name>` per line). */
    fun sha256For(sums: String, file: String): String? = sums.lineSequence()
        .map { it.trim().split(Regex("""\s+\*?"""), limit = 2) }
        .firstOrNull { it.size == 2 && it[1].trim() == file }?.get(0)?.lowercase()
}
