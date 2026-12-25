package dev.nullsect0r.ghostkit.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.Upsert
import androidx.sqlite.db.SupportSQLiteOpenHelper
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory
import java.io.File
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** A raw observation (PLAN §7): no MAC, only a salted hash that changes daily, and the vendor prefix. 30 days. */
@Entity(tableName = "observation", indices = [Index("time")])
data class ObservationRow(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val time: Long,
    val radio: String,
    val addressHash: String?,
    val oui: String?,
    val name: String?,
    val uuids: String,
    val companyId: Int?,
    val payloadDigest: String?,
    val rssi: Int,
    val lat: Double?,
    val lon: Double?,
    val accuracyM: Float?,
    val tripId: String,
)

/** A detection: one row per device per trip, updated as it is heard again. */
@Entity(tableName = "detection", indices = [Index("lastSeen"), Index("pinId")])
data class DetectionRow(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val deviceHash: String,
    val signatureIds: String,
    val category: String,
    val vendor: String,
    val device: String,
    val confidence: Double,
    val firstSeen: Long,
    val lastSeen: Long,
    val bestRssi: Int,
    val lat: Double?,
    val lon: Double?,
    val tripId: String,
    val reason: String,
    /** none | real | false */
    val userMark: String = "none",
    val pinId: String? = null,
)

@Entity(tableName = "pin", indices = [Index("expiresAt")])
data class PinRow(@PrimaryKey val id: String, val json: String, val expiresAt: Long?)

@Entity(tableName = "spot")
data class SpotRow(@PrimaryKey val id: String, val json: String, val lastPass: Long)

@Entity(tableName = "trip", indices = [Index("startedAt")])
data class TripRow(@PrimaryKey val id: String, val startedAt: Long, val endedAt: Long?, val mode: String)

@Entity(tableName = "watchlist")
data class WatchRow(@PrimaryKey val id: String, val json: String)

@Entity(tableName = "kv")
data class KvRow(@PrimaryKey val key: String, val value: String)

/** A position recorded on a trip, for the "Your trips" map layer. */
data class TripPointRow(val tripId: String, val time: Long, val lat: Double, val lon: Double)

@Dao
interface GhostDao {
    @Upsert suspend fun observation(o: ObservationRow): Long
    @Upsert suspend fun detection(d: DetectionRow): Long
    @Upsert suspend fun pin(p: PinRow)
    @Upsert suspend fun spot(s: SpotRow)
    @Upsert suspend fun trip(t: TripRow)
    @Upsert suspend fun watch(w: WatchRow)
    @Upsert suspend fun kv(k: KvRow)

    @Query("SELECT * FROM pin") suspend fun pins(): List<PinRow>
    @Query("SELECT * FROM spot") suspend fun spots(): List<SpotRow>
    @Query("SELECT * FROM watchlist") suspend fun watchlist(): List<WatchRow>
    @Query("SELECT * FROM detection ORDER BY lastSeen DESC LIMIT :limit") suspend fun detections(limit: Int = 500): List<DetectionRow>
    @Query("SELECT * FROM detection WHERE id = :id") suspend fun detection(id: Long): DetectionRow?
    @Query("SELECT * FROM trip ORDER BY startedAt DESC") suspend fun trips(): List<TripRow>
    /** Every placed observation since [since] on a recorded trip, ordered by trip and then time. */
    @Query("SELECT o.tripId AS tripId, o.time AS time, o.lat AS lat, o.lon AS lon FROM observation o JOIN trip t ON t.id = o.tripId " +
        "WHERE o.time >= :since AND o.lat IS NOT NULL AND o.lon IS NOT NULL ORDER BY o.tripId, o.time")
    suspend fun tripPoints(since: Long): List<TripPointRow>
    @Query("SELECT value FROM kv WHERE `key` = :key") suspend fun kv(key: String): String?
    @Query("SELECT COUNT(*) FROM observation") suspend fun observationCount(): Int

    @Query("DELETE FROM pin WHERE id = :id") suspend fun deletePin(id: String)
    @Query("DELETE FROM spot WHERE id = :id") suspend fun deleteSpot(id: String)
    @Query("DELETE FROM watchlist WHERE id = :id") suspend fun deleteWatch(id: String)
    @Query("DELETE FROM detection WHERE pinId = :pinId") suspend fun deleteDetectionsOf(pinId: String)
    @Query("UPDATE detection SET userMark = :mark WHERE id = :id") suspend fun mark(id: Long, mark: String)

    // Retention (PLAN §7)
    @Query("DELETE FROM observation WHERE time < :before") suspend fun dropObservations(before: Long): Int
    @Query("DELETE FROM trip WHERE startedAt < :before") suspend fun dropTrips(before: Long): Int
    @Query("DELETE FROM pin WHERE expiresAt IS NOT NULL AND expiresAt <= :now") suspend fun dropExpiredPins(now: Long): Int
    @Query("DELETE FROM detection WHERE lastSeen < :before AND (pinId IS NULL OR pinId NOT IN (SELECT id FROM pin))") suspend fun dropOrphanDetections(before: Long): Int
    @Query("DELETE FROM kv WHERE `key` LIKE 'salt:%' AND `key` < :keep") suspend fun dropSalts(keep: String): Int
}

class SetConverter {
    @TypeConverter fun toS(v: Set<String>?): String? = v?.joinToString(",")
    @TypeConverter fun fromS(s: String?): Set<String>? = s?.split(',')?.filter { it.isNotEmpty() }?.toSet()
}

@Database(
    entities = [ObservationRow::class, DetectionRow::class, PinRow::class, SpotRow::class, TripRow::class, WatchRow::class, KvRow::class],
    version = 1, exportSchema = true,
)
@TypeConverters(SetConverter::class)
abstract class Db : RoomDatabase() {
    abstract fun dao(): GhostDao

    companion object {
        const val NAME = "ghostkit.db"

        /** The encrypted database. [factory] is replaceable for tests (plain in-memory SQLite). */
        fun open(ctx: Context, factory: SupportSQLiteOpenHelper.Factory? = null): Db {
            val f = factory ?: run {
                System.loadLibrary("sqlcipher")
                SupportOpenHelperFactory(DbKey.get(ctx))
            }
            return Room.databaseBuilder(ctx, Db::class.java, NAME).openHelperFactory(f).build()
        }

        fun inMemory(ctx: Context): Db = Room.inMemoryDatabaseBuilder(ctx, Db::class.java).allowMainThreadQueries().build()
    }
}

/**
 * The database passphrase: 32 random bytes, stored only encrypted by an AES-GCM key that never leaves the Android
 * Keystore. "Wipe everything" deletes both; uninstalling loses both.
 */
object DbKey {
    private const val ALIAS = "ghostkit-db"
    private const val FILE = "db.key"

    fun get(ctx: Context): ByteArray {
        val f = File(ctx.noBackupFilesDir, FILE)
        val sk = keystoreKey()
        if (f.exists()) {
            val b = f.readBytes()
            runCatching {
                val c = Cipher.getInstance("AES/GCM/NoPadding")
                c.init(Cipher.DECRYPT_MODE, sk, GCMParameterSpec(128, b.copyOfRange(0, 12)))
                return c.doFinal(b.copyOfRange(12, b.size))
            }
            // The key can't be unwrapped (Keystore reset): the old database is unreadable, start a new one.
            ctx.deleteDatabase(Db.NAME)
        }
        val raw = ByteArray(32).also { SecureRandom().nextBytes(it) }
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.ENCRYPT_MODE, sk)
        f.writeBytes(c.iv + c.doFinal(raw))
        return raw
    }

    fun delete(ctx: Context) {
        File(ctx.noBackupFilesDir, FILE).delete()
        runCatching { KeyStore.getInstance("AndroidKeyStore").apply { load(null) }.deleteEntry(ALIAS) }
    }

    private fun keystoreKey(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        return (ks.getKey(ALIAS, null) as? SecretKey) ?: KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").apply {
            init(KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).setKeySize(256).build())
        }.generateKey()
    }
}
