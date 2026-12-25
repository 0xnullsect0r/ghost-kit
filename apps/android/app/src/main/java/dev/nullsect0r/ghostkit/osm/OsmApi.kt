package dev.nullsect0r.ghostkit.osm

import dev.nullsect0r.blindspot.core.geo.LatLon
import dev.nullsect0r.ghostkit.core.osm.OsmAuth
import dev.nullsect0r.ghostkit.core.osm.OsmNearby
import dev.nullsect0r.ghostkit.core.osm.OsmXml
import okhttp3.FormBody
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

/** OSM answered with an HTTP error. 401/403: the token is no good any more (revoked, or lacks write_api). */
class OsmHttpException(val code: Int, message: String) : IOException(message) {
    val unauthorized get() = code == 401 || code == 403
}

/**
 * The OpenStreetMap calls Ghost Kit makes (docs/spec/osm.md), all user-initiated: the token exchange at the end of
 * sign-in, the map call around one camera (the duplicate check), and changeset create -> node create -> changeset
 * close for that one camera. Nothing else is ever sent: no location history, no device data.
 *
 * [web] is www.openstreetmap.org (OAuth), [api] is api.openstreetmap.org (API 0.6). The User-Agent is
 * "GhostKit/<version>" as the OSMF API usage policy asks; no cookies.
 */
class OsmApi(
    private val web: String,
    private val api: String,
    private val version: String,
    private val client: OkHttpClient = OkHttpClient.Builder().connectTimeout(20, TimeUnit.SECONDS).readTimeout(60, TimeUnit.SECONDS).build(),
) {
    private val ua = "GhostKit/$version"
    private val xml = "text/xml; charset=utf-8".toMediaType()

    /** Exchanges the redirect's code for an access token (public client: the PKCE verifier instead of a secret). */
    fun exchange(clientId: String, code: String, verifier: String): String {
        val form = FormBody.Builder().apply { OsmAuth.tokenForm(clientId, code, verifier).forEach { (k, v) -> add(k, v) } }.build()
        val body = call(Request.Builder().url("${web.trimEnd('/')}/oauth2/token").post(form), null)
        return OsmAuth.parseToken(body) ?: throw IOException("No write_api token in the response")
    }

    /** Surveillance nodes already mapped within [radiusM] of [p], nearest first (no token needed). */
    fun nearby(p: LatLon, radiusM: Double = DUPLICATE_RADIUS_M): List<OsmNearby> {
        val body = call(Request.Builder().url("${api.trimEnd('/')}/api/0.6/map?bbox=${OsmXml.bbox(p, radiusM)}").get(), null)
        return OsmXml.nearbySurveillance(body, p, radiusM)
    }

    /**
     * Adds one node in its own changeset and returns the new node's id. The changeset is closed even if the node is
     * refused, so nothing is left open on the user's account.
     */
    fun submit(token: String, lat: Double, lon: Double, tags: Map<String, String>, changesetTags: Map<String, String>): Long {
        val base = "${api.trimEnd('/')}/api/0.6"
        val cs = call(Request.Builder().url("$base/changeset/create").put(OsmXml.changeset(changesetTags).toRequestBody(xml)), token).trim().toLongOrNull()
            ?: throw IOException("No changeset id in the response")
        try {
            return call(Request.Builder().url("$base/node/create").put(OsmXml.node(cs, lat, lon, tags).toRequestBody(xml)), token).trim().toLongOrNull()
                ?: throw IOException("No node id in the response")
        } finally {
            runCatching { call(Request.Builder().url("$base/changeset/$cs/close").put(ByteArray(0).toRequestBody(null)), token) }
        }
    }

    private fun call(rb: Request.Builder, token: String?): String {
        rb.header("User-Agent", ua)
        token?.let { rb.header("Authorization", "Bearer $it") }
        client.newCall(rb.build()).execute().use { r ->
            val text = r.body?.string().orEmpty()
            if (!r.isSuccessful) throw OsmHttpException(r.code, "OpenStreetMap: HTTP ${r.code} ${text.take(200)}".trim())
            return text
        }
    }

    companion object {
        /** How close an existing surveillance node has to be to count as a possible duplicate. */
        const val DUPLICATE_RADIUS_M = 30.0
    }
}
