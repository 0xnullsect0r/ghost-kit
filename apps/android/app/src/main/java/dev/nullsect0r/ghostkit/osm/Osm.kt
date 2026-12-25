package dev.nullsect0r.ghostkit.osm

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.browser.customtabs.CustomTabsIntent
import dev.nullsect0r.ghostkit.BuildConfig
import dev.nullsect0r.ghostkit.core.memory.Pin
import dev.nullsect0r.ghostkit.core.osm.OsmAuth
import dev.nullsect0r.ghostkit.core.osm.OsmNearby
import dev.nullsect0r.ghostkit.core.osm.OsmTags
import dev.nullsect0r.ghostkit.core.osm.Pkce
import dev.nullsect0r.ghostkit.data.Memory
import dev.nullsect0r.ghostkit.data.OsmToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext

/**
 * Per-item OpenStreetMap submission (PLAN §1 Sharing, docs/spec/osm.md). Off by default (Settings), and unavailable
 * when the build has no OAuth client id ([available]). Sign-in is OAuth 2 authorization code + PKCE in a Custom Tab
 * (the user's browser, never a web view in the app) with the redirect [OsmAuth.REDIRECT_URI] back to MainActivity.
 */
class Osm(private val ctx: Context, private val memory: () -> Memory) {
    val api = OsmApi(BuildConfig.OSM_WEB, BuildConfig.OSM_API, BuildConfig.VERSION_NAME)
    private val _signedIn = MutableStateFlow(OsmToken.signedIn(ctx))
    val signedIn: StateFlow<Boolean> = _signedIn

    /** The result of the last sign-in redirect, for a message; null once shown. */
    val lastSignIn = MutableStateFlow<SignIn?>(null)
    enum class SignIn { OK, DENIED, FAILED }

    fun signIn(from: Context) {
        if (!available) return
        val verifier = Pkce.verifier()
        val state = Pkce.state()
        OsmToken.savePending(ctx, verifier, state)
        val url = Uri.parse(OsmAuth.authorizeUrl(BuildConfig.OSM_WEB, BuildConfig.OSM_CLIENT_ID, Pkce.challenge(verifier), state))
        runCatching { CustomTabsIntent.Builder().setShowTitle(true).build().launchUrl(from, url) }
            .onFailure { runCatching { from.startActivity(Intent(Intent.ACTION_VIEW, url).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }
    }

    /** True if [uri] is our redirect (then it is handled: the code is exchanged for a token off the main thread). */
    fun isRedirect(uri: Uri?) = uri != null && uri.scheme == OsmAuth.REDIRECT_SCHEME && uri.host == OsmAuth.REDIRECT_HOST

    suspend fun onRedirect(uri: Uri) {
        val pending = OsmToken.takePending(ctx)
        val params = uri.queryParameterNames.associateWith { uri.getQueryParameter(it) }
        lastSignIn.value = when (val r = OsmAuth.parseRedirect(params, pending?.second)) {
            is OsmAuth.Redirect.Code -> runCatching {
                val token = withContext(Dispatchers.IO) { api.exchange(BuildConfig.OSM_CLIENT_ID, r.code, pending!!.first) }
                OsmToken.save(ctx, token); _signedIn.value = true
                SignIn.OK
            }.getOrDefault(SignIn.FAILED)
            is OsmAuth.Redirect.Denied -> SignIn.DENIED
            OsmAuth.Redirect.Invalid -> SignIn.FAILED
        }
    }

    /** "Sign out of OpenStreetMap": the token and its Keystore key are deleted (revoke it on openstreetmap.org too). */
    fun signOut() {
        OsmToken.delete(ctx)
        _signedIn.value = false
    }

    suspend fun nearby(p: Pin): Result<List<OsmNearby>> = withContext(Dispatchers.IO) { runCatching { api.nearby(p.pos) } }

    /** Uploads [p] with the reviewed [tags] and [comment]; remembers the node id on the pin. */
    suspend fun submit(p: Pin, tags: Map<String, String>, comment: String): Result<Long> = withContext(Dispatchers.IO) {
        runCatching {
            val token = OsmToken.get(ctx) ?: throw OsmHttpException(401, "Not signed in")
            val id = api.submit(token, p.lat, p.lon, tags, OsmTags.changeset(comment, BuildConfig.VERSION_NAME))
            memory().setPinOsmNode(p.id, id)
            id
        }.onFailure { if (it is OsmHttpException && it.unauthorized) signOut() }
    }

    companion object {
        /** No client id in this build (forks, local builds): the feature shows as unavailable. */
        val available: Boolean get() = BuildConfig.OSM_CLIENT_ID.isNotBlank()
        fun nodeUrl(id: Long) = "${BuildConfig.OSM_WEB.trimEnd('/')}/node/$id"
    }
}
