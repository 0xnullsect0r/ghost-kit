package dev.nullsect0r.ghostkit.core.osm

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.net.URLEncoder
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

/**
 * PKCE (RFC 7636, S256) for OpenStreetMap's OAuth 2 sign-in (docs/spec/osm.md). Ghost Kit is a public client: there
 * is no client secret, so the verifier is what proves the redirect came back to the app that started the sign-in.
 */
object Pkce {
    private val b64 = Base64.getUrlEncoder().withoutPadding()

    /** 64 characters from 48 random bytes, in the unreserved set RFC 7636 §4.1 allows. */
    fun verifier(random: SecureRandom = SecureRandom()): String = b64.encodeToString(ByteArray(48).also { random.nextBytes(it) })

    fun challenge(verifier: String): String = b64.encodeToString(MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray(Charsets.US_ASCII)))

    /** An unguessable `state` that ties the redirect to this sign-in. */
    fun state(random: SecureRandom = SecureRandom()): String = b64.encodeToString(ByteArray(16).also { random.nextBytes(it) })
}

/** The pieces of the authorization-code flow that don't need Android or a network. */
object OsmAuth {
    /** Registered on openstreetmap.org as the app's only redirect URI (docs/spec/osm.md). */
    const val REDIRECT_URI = "dev.nullsect0r.ghostkit://osm-callback"
    const val REDIRECT_SCHEME = "dev.nullsect0r.ghostkit"
    const val REDIRECT_HOST = "osm-callback"
    /** Only what's needed to add a node: no profile, no messages, no GPS traces. */
    const val SCOPE = "write_api"

    /** The browser URL that starts sign-in on [web] (www.openstreetmap.org, or the dev server in debug builds). */
    fun authorizeUrl(web: String, clientId: String, challenge: String, state: String): String =
        "${web.trimEnd('/')}/oauth2/authorize?" + query(
            "response_type" to "code",
            "client_id" to clientId,
            "redirect_uri" to REDIRECT_URI,
            "scope" to SCOPE,
            "code_challenge" to challenge,
            "code_challenge_method" to "S256",
            "state" to state,
        )

    /** The form body for `POST /oauth2/token` (no client secret: public client). */
    fun tokenForm(clientId: String, code: String, verifier: String): List<Pair<String, String>> = listOf(
        "grant_type" to "authorization_code",
        "code" to code,
        "redirect_uri" to REDIRECT_URI,
        "client_id" to clientId,
        "code_verifier" to verifier,
    )

    /** What came back on the redirect. */
    sealed interface Redirect {
        data class Code(val code: String) : Redirect
        /** The user said no, or OSM refused (`error=access_denied` etc.). */
        data class Denied(val error: String) : Redirect
        /** Not ours (stale or forged `state`), or malformed. */
        data object Invalid : Redirect
    }

    /** Checks a redirect's query parameters against the [expectedState] saved when sign-in started. */
    fun parseRedirect(params: Map<String, String?>, expectedState: String?): Redirect {
        if (expectedState.isNullOrEmpty() || params["state"] != expectedState) return Redirect.Invalid
        params["error"]?.let { return Redirect.Denied(it) }
        val code = params["code"]?.takeIf { it.isNotBlank() } ?: return Redirect.Invalid
        return Redirect.Code(code)
    }

    /** The access token from the token endpoint's JSON; null when it isn't there or lacks the write scope. */
    fun parseToken(body: String): String? = runCatching {
        val o = Json.parseToJsonElement(body) as JsonObject
        val token = o["access_token"]?.jsonPrimitive?.content?.takeIf { it.isNotBlank() } ?: return null
        val scope = o["scope"]?.jsonPrimitive?.content
        if (scope != null && SCOPE !in scope.split(' ')) return null
        token
    }.getOrNull()

    private fun query(vararg p: Pair<String, String>) = p.joinToString("&") { (k, v) -> enc(k) + "=" + enc(v) }
    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8").replace("+", "%20")
}
