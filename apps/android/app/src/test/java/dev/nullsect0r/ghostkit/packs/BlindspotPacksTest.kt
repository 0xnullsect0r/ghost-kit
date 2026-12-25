package dev.nullsect0r.ghostkit.packs

import android.app.Application
import android.content.ContentProvider
import android.content.ContentValues
import android.content.pm.ProviderInfo
import android.database.Cursor
import android.net.Uri
import android.os.Bundle
import android.util.Base64
import androidx.test.core.app.ApplicationProvider
import dev.nullsect0r.ghostkit.Blindspot
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import org.bouncycastle.crypto.generators.Ed25519KeyPairGenerator
import org.bouncycastle.crypto.params.Ed25519KeyGenerationParameters
import org.bouncycastle.crypto.params.Ed25519PrivateKeyParameters
import org.bouncycastle.crypto.params.Ed25519PublicKeyParameters
import org.bouncycastle.crypto.signers.Ed25519Signer
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File
import java.security.SecureRandom
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class BlindspotPacksTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()

    private val keys = Ed25519KeyPairGenerator().apply { init(Ed25519KeyGenerationParameters(SecureRandom())) }.generateKeyPair()
    private val pub = (keys.public as Ed25519PublicKeyParameters).encoded

    private fun sign(msg: String, priv: Ed25519PrivateKeyParameters = keys.private as Ed25519PrivateKeyParameters): String {
        val s = Ed25519Signer().apply { init(true, priv); val b = msg.encodeToByteArray(); update(b, 0, b.size) }
        return Base64.encodeToString(s.generateSignature(), Base64.NO_WRAP)
    }

    private fun sha(s: String) = PackStore.sha256(s.byteInputStream())
    private fun pf(body: String) = PackFile(body.length.toLong(), sha(body))

    private fun manifest(region: String, files: Map<String, String>) =
        """{"schema":"blindspot-pack/1","region":"$region","name":"X","build":"2026-12-01","bbox":[0,0,1,1],"files":{""" +
            files.entries.joinToString(",") { (n, b) -> """"$n":{"size":${b.length},"sha256":"${sha(b)}"}""" } + "}}"

    private val bodies = mapOf("basemap.pmtiles" to "tiles", "cameras.geojson.gz" to "cams", "valhalla.tar" to "routing")

    private fun shared(region: String = "oregon", sig: String? = null, files: Map<String, String> = bodies.filterKeys { it in PackStore.WANTED }): BlindspotPacks.Shared {
        val m = manifest(region, bodies)
        return BlindspotPacks.Shared(region, "2026-12-01", m, sig ?: sign(m), files.mapValues { pf(it.value) })
    }

    // --- the provider answer and the fallback ---

    @Test fun malformedOrForeignAnswersMeanNothingShared() {
        assertTrue(BlindspotPacks.parse(null).isEmpty())
        assertTrue(BlindspotPacks.parse("not json").isEmpty())
        assertTrue(BlindspotPacks.parse("""{"schema":"blindspot-shared-packs/2","packs":[{"region":"x","manifest":"{}"}]}""").isEmpty())
        assertTrue(BlindspotPacks.parse("""{"schema":"blindspot-shared-packs/1","packs":[]}""").isEmpty())
        val one = BlindspotPacks.parse("""{"schema":"blindspot-shared-packs/1","packs":[{"region":"dc","build":"b","manifest":"{}","later":1,"files":{"basemap.pmtiles":{"size":5,"sha256":"ab"}}}]}""")
        assertEquals("dc", one.single().region)
        assertNull(one.single().signature)
        assertEquals(PackFile(5, "ab"), one.single().files["basemap.pmtiles"])
    }

    @Test fun withoutBlindspotNothingIsSharedAndNothingThrows() {
        assertTrue(BlindspotPacks.list(app).isEmpty())
        assertNull(BlindspotPacks.shared(app, "oregon"))
        assertFalse(BlindspotPacks.covers(app, "oregon"))
        assertNull(BlindspotPacks.open(app, "oregon", "basemap.pmtiles"))
    }

    private fun register(pkg: String, answer: () -> Bundle?) {
        FakeProvider.answer = answer
        val info = ProviderInfo().apply { authority = BlindspotPacks.AUTHORITY; packageName = pkg; name = FakeProvider::class.java.name }
        Robolectric.buildContentProvider(FakeProvider::class.java).create(info)
        shadowOf(app.packageManager).addOrUpdateProvider(info)
    }

    private fun listing(vararg s: BlindspotPacks.Shared) = Bundle().apply {
        putString("packs", """{"schema":"${BlindspotPacks.SCHEMA}","packs":${Json.encodeToString(ListSerializer(BlindspotPacks.Shared.serializer()), s.toList())}}""")
    }

    @Test fun readsBlindspotsListing() {
        register(Blindspot.PACKAGE) { listing(shared()) }
        assertEquals("oregon", BlindspotPacks.list(app).single().region)
        assertNotNull(BlindspotPacks.shared(app, "oregon"))
        assertNull(BlindspotPacks.shared(app, "dc"))
    }

    @Test fun anImpostorClaimingTheAuthorityIsIgnored() {
        register("com.example.impostor") { listing(shared()) }
        assertTrue(BlindspotPacks.list(app).isEmpty())
    }

    @Test fun anOldBlindspotOrARefusedPermissionFallsBackSilently() {
        register(Blindspot.PACKAGE) { null }
        assertTrue(BlindspotPacks.list(app).isEmpty())
        FakeProvider.answer = { throw SecurityException("requires dev.nullsect0r.ghostkit.permission.LINK") }
        assertTrue(BlindspotPacks.list(app).isEmpty())
    }

    // --- Ghost Kit's own checks ---

    @Test fun trustsOnlyAManifestSignedWithOurKeyForTheRightRegion() {
        val t = BlindspotPacks.trust(shared(), pub, "oregon")
        assertNotNull(t)
        assertTrue(t.complete)
        assertEquals(PackStore.WANTED, t.manifest.wanted.keys)

        val other = Ed25519KeyPairGenerator().apply { init(Ed25519KeyGenerationParameters(SecureRandom())) }.generateKeyPair()
        val m = manifest("oregon", bodies)
        assertNull(BlindspotPacks.trust(shared(sig = sign(m, other.private as Ed25519PrivateKeyParameters)), pub, "oregon"))
        assertNull(BlindspotPacks.trust(shared().copy(signature = null), pub, "oregon"))
        assertNull(BlindspotPacks.trust(shared().copy(manifest = m.replace("\"X\"", "\"Y\"")), pub, "oregon"))
        assertNull(BlindspotPacks.trust(shared(), pub, "dc"))
        assertNull(BlindspotPacks.trust(shared(region = "dc"), pub, "oregon"))
    }

    @Test fun aPackMissingAWantedFileIsNotComplete() {
        val t = BlindspotPacks.trust(shared(files = mapOf("basemap.pmtiles" to "tiles")), pub, "oregon")!!
        assertFalse(t.complete)
        val stale = shared(files = mapOf("basemap.pmtiles" to "tiles", "cameras.geojson.gz" to "older"))
        assertFalse(BlindspotPacks.trust(stale, pub, "oregon")!!.complete)
    }

    @Test fun keepsACopyOnlyIfItMatchesTheManifest() {
        val part = File(app.cacheDir, "basemap.pmtiles.part")
        assertTrue(BlindspotPacks.copyVerified("tiles".byteInputStream(), part, pf("tiles")))
        assertEquals("tiles", part.readText())

        // Same size, different bytes (Blindspot's file changed or is not what it claims): rejected and removed.
        assertFalse(BlindspotPacks.copyVerified("tilez".byteInputStream(), part, pf("tiles")))
        assertFalse(part.exists())
        // Longer or shorter than the manifest says.
        assertFalse(BlindspotPacks.copyVerified("tiles and more".byteInputStream(), part, pf("tiles")))
        assertFalse(part.exists())
        assertFalse(BlindspotPacks.copyVerified("til".byteInputStream(), part, pf("tiles")))
        assertFalse(part.exists())
        // The provider went away mid-read.
        val dying = object : java.io.InputStream() {
            var n = 0
            override fun read(): Int = if (n++ < 2) 'x'.code else throw java.io.IOException("provider died")
        }
        assertFalse(BlindspotPacks.copyVerified(dying, part, pf("tiles")))
        assertFalse(part.exists())
        assertFalse(BlindspotPacks.copyVerified(null, part, pf("tiles")))
    }

    class FakeProvider : ContentProvider() {
        companion object { var answer: () -> Bundle? = { null } }
        override fun onCreate() = true
        override fun call(method: String, arg: String?, extras: Bundle?): Bundle? = if (method == "packs") answer() else null
        override fun query(uri: Uri, p: Array<out String>?, s: String?, a: Array<out String>?, o: String?): Cursor? = null
        override fun getType(uri: Uri): String? = null
        override fun insert(uri: Uri, values: ContentValues?): Uri? = null
        override fun delete(uri: Uri, s: String?, a: Array<out String>?) = 0
        override fun update(uri: Uri, values: ContentValues?, s: String?, a: Array<out String>?) = 0
    }
}
