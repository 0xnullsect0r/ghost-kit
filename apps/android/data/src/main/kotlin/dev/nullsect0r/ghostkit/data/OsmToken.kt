package dev.nullsect0r.ghostkit.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.io.File
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * The OpenStreetMap access token (docs/spec/osm.md) and the PKCE verifier/state of a sign-in in progress, each stored
 * only encrypted by an AES-GCM key that never leaves the Android Keystore (the same pattern as [DbKey]).
 * "Sign out of OpenStreetMap" and "Wipe everything" delete the files and the key.
 */
object OsmToken {
    private const val ALIAS = "ghostkit-osm"
    private const val TOKEN = "osm.token"
    private const val PENDING = "osm.pending"

    fun get(ctx: Context): String? = read(ctx, TOKEN)
    fun save(ctx: Context, token: String) = write(ctx, TOKEN, token)
    fun signedIn(ctx: Context): Boolean = File(ctx.noBackupFilesDir, TOKEN).exists()

    /** Remembers the verifier and state of a sign-in that just went to the browser. */
    fun savePending(ctx: Context, verifier: String, state: String) = write(ctx, PENDING, "$verifier\n$state")

    /** The pending sign-in's (verifier, state), consumed: a redirect can be used once. */
    fun takePending(ctx: Context): Pair<String, String>? {
        val s = read(ctx, PENDING) ?: return null
        File(ctx.noBackupFilesDir, PENDING).delete()
        val parts = s.split('\n')
        return if (parts.size == 2) parts[0] to parts[1] else null
    }

    /** Sign out, or part of "Wipe everything". */
    fun delete(ctx: Context) {
        File(ctx.noBackupFilesDir, TOKEN).delete()
        File(ctx.noBackupFilesDir, PENDING).delete()
        runCatching { KeyStore.getInstance("AndroidKeyStore").apply { load(null) }.deleteEntry(ALIAS) }
    }

    private fun write(ctx: Context, name: String, value: String) {
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.ENCRYPT_MODE, key())
        File(ctx.noBackupFilesDir, name).writeBytes(c.iv + c.doFinal(value.toByteArray(Charsets.UTF_8)))
    }

    private fun read(ctx: Context, name: String): String? {
        val f = File(ctx.noBackupFilesDir, name)
        if (!f.exists()) return null
        return runCatching {
            val b = f.readBytes()
            val c = Cipher.getInstance("AES/GCM/NoPadding")
            c.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, b.copyOfRange(0, 12)))
            String(c.doFinal(b.copyOfRange(12, b.size)), Charsets.UTF_8)
        }.getOrElse { f.delete(); null } // the Keystore key is gone: sign in again
    }

    private fun key(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        return (ks.getKey(ALIAS, null) as? SecretKey) ?: KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").apply {
            init(KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).setKeySize(256).build())
        }.generateKey()
    }
}
