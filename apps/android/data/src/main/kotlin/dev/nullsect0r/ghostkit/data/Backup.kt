package dev.nullsect0r.ghostkit.data

import dev.nullsect0r.ghostkit.core.alert.WatchlistEntry
import dev.nullsect0r.ghostkit.core.memory.LearnedSpot
import dev.nullsect0r.ghostkit.core.memory.Pin
import dev.nullsect0r.ghostkit.core.memory.PinKind
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/** What a backup holds: the things worth keeping. Raw observations are never exported. */
@Serializable
data class BackupContent(
    val version: Int = 1,
    val createdAt: Long,
    val pins: List<Pin>,
    val spots: List<LearnedSpot>,
    val watchlist: List<WatchlistEntry>,
)

/**
 * The encrypted `.gkx` backup (PLAN §7): "GKX1" + salt(16) + iv(12) + AES-256-GCM(JSON), the key from the
 * passphrase by PBKDF2-HMAC-SHA256 (310,000 rounds). A wrong passphrase or a damaged file fails authentication.
 */
object Gkx {
    private val MAGIC = "GKX1".toByteArray()
    private const val ROUNDS = 310_000
    /** Refuse bigger files before reading them: a backup of pins, spots and a watchlist is far smaller. */
    const val MAX_BYTES = 32 * 1024 * 1024
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    fun encrypt(content: BackupContent, passphrase: CharArray, rounds: Int = ROUNDS): ByteArray {
        require(passphrase.size >= 8) { "passphrase too short" }
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.ENCRYPT_MODE, key(passphrase, salt, rounds))
        c.updateAAD(MAGIC)
        val body = c.doFinal(json.encodeToString(BackupContent.serializer(), content).toByteArray())
        return MAGIC + salt + c.iv + body
    }

    fun decrypt(file: ByteArray, passphrase: CharArray, rounds: Int = ROUNDS): BackupContent {
        require(file.size > 4 + 16 + 12 + 16 && file.size <= MAX_BYTES && file.copyOfRange(0, 4).contentEquals(MAGIC)) { "not a Ghost Kit backup" }
        val salt = file.copyOfRange(4, 20); val iv = file.copyOfRange(20, 32)
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.DECRYPT_MODE, key(passphrase, salt, rounds), GCMParameterSpec(128, iv))
        c.updateAAD(MAGIC)
        return json.decodeFromString(BackupContent.serializer(), String(c.doFinal(file.copyOfRange(32, file.size))))
    }

    private fun key(p: CharArray, salt: ByteArray, rounds: Int) =
        SecretKeySpec(SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(PBEKeySpec(p, salt, rounds, 256)).encoded, "AES")
}

/**
 * Pins as GeoJSON in Blindspot's camera-feed schema with Ghost Kit's sighting fields (PLAN §7, docs/spec/pin-feed.md):
 * for sharing with friends (file or QR) and for Blindspot's provider. Muted spots are never exported.
 */
object PinFeed {
    fun write(pins: Collection<Pin>, nowMs: Long): String {
        val features = buildJsonArray {
            for (p in pins.sortedBy { it.id }) add(feature(p))
        }
        return buildJsonObject {
            put("type", "FeatureCollection")
            put("schema", "ghostkit-pins/1")
            put("generated_at", nowMs)
            put("features", features)
        }.toString()
    }

    private fun feature(p: Pin) = buildJsonObject {
        put("type", "Feature")
        putJsonObject("geometry") {
            put("type", "Point")
            putJsonArray("coordinates") { add(JsonPrimitive(p.lon)); add(JsonPrimitive(p.lat)) }
        }
        putJsonObject("properties") {
            put("id", p.id)
            put("source", "ghostkit")
            put("kind", p.kind.name.lowercase())
            put("category", p.category.name.lowercase())
            put("verified", p.confirmed)
            put("confidence", if (p.confirmed) 0.95 else 0.8)
            if (p.vendor.isNotEmpty()) put("brand", p.vendor)
            put("first_seen", p.firstSeen)
            put("last_seen", p.lastSeen)
            p.expiresAt?.let { put("expires_at", it) }
            put("detection_count", p.detectionCount)
            put("radius_m", p.radiusM)
        }
    }
}
