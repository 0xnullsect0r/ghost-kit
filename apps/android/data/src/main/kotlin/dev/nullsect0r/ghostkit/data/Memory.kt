package dev.nullsect0r.ghostkit.data

import dev.nullsect0r.blindspot.core.geo.Geo
import dev.nullsect0r.blindspot.core.geo.LatLon
import dev.nullsect0r.ghostkit.core.alert.Decision
import dev.nullsect0r.ghostkit.core.alert.QuietReason
import dev.nullsect0r.ghostkit.core.alert.WatchlistEntry
import dev.nullsect0r.ghostkit.core.detect.Classification
import dev.nullsect0r.ghostkit.core.memory.LearnedSpot
import dev.nullsect0r.ghostkit.core.memory.Pin
import dev.nullsect0r.ghostkit.core.memory.PinKind
import dev.nullsect0r.ghostkit.core.memory.PinRules
import dev.nullsect0r.ghostkit.core.memory.Sighting
import dev.nullsect0r.ghostkit.core.memory.SpotRules
import dev.nullsect0r.ghostkit.core.memory.SpotState
import dev.nullsect0r.ghostkit.core.memory.TripClock
import dev.nullsect0r.ghostkit.core.memory.TripLine
import dev.nullsect0r.ghostkit.core.memory.TripLines
import dev.nullsect0r.ghostkit.core.memory.TripPoint
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import java.security.MessageDigest
import java.security.SecureRandom
import java.time.Instant
import java.time.ZoneOffset
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * Ghost Kit's memory (PLAN §7): detections, pins, learned spots, trips and the watchlist, in the encrypted database
 * with an in-memory copy of pins, spots and the watchlist (hundreds of rows) so the scanner can ask "muted here?"
 * synchronously. All writes go through one mutex.
 */
class Memory(private val db: Db, private val clock: () -> Long = System::currentTimeMillis) {
    private val dao = db.dao()
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val lock = Mutex()
    private val trips = TripClock()
    private var lastTripMode: String? = null
    private var lastTripId: String? = null

    private val _pins = MutableStateFlow<Map<String, Pin>>(emptyMap())
    val pins: StateFlow<Map<String, Pin>> = _pins
    private val _spots = MutableStateFlow<Map<String, LearnedSpot>>(emptyMap())
    val spots: StateFlow<Map<String, LearnedSpot>> = _spots
    private val _watchlist = MutableStateFlow<List<WatchlistEntry>>(emptyList())
    val watchlist: StateFlow<List<WatchlistEntry>> = _watchlist

    /** device hash + trip -> detection row id; and the last observation time per device (writes at most every 30 s). */
    private val detectionRows = HashMap<String, Long>()
    private val lastObservation = HashMap<String, Long>()
    private var salt: Pair<String, ByteArray>? = null

    suspend fun load() = lock.withLock {
        _pins.value = dao.pins().mapNotNull { runCatching { json.decodeFromString(Pin.serializer(), it.json) }.getOrNull() }.associateBy { it.id }
        _spots.value = dao.spots().mapNotNull { runCatching { json.decodeFromString(LearnedSpot.serializer(), it.json) }.getOrNull() }.associateBy { it.id }
        _watchlist.value = dao.watchlist().mapNotNull { runCatching { json.decodeFromString(WatchlistEntry.serializer(), it.json) }.getOrNull() }
    }

    /** For the alert policy, synchronously: the lead signature is muted at this spot. */
    fun mutedAt(c: Classification, here: LatLon?): Boolean = SpotRules.mutedAt(_spots.value.values, c.hits.first().signature.id, here) != null

    /** A known (marked Real) spot for this signal here. */
    fun confirmedAt(c: Classification, here: LatLon?): Boolean =
        here != null && SpotRules.near(_spots.value.values, c.hits.first().signature.id, here, SpotState.CONFIRMED) != null

    /**
     * Records one classified advert: the observation (rate-limited), the detection row for this trip, the pin it
     * creates or extends (alertable, confident, placed), and a pass for auto-learn. Returns the pin id, if any.
     */
    suspend fun record(key: String, c: Classification, decision: Decision, here: LatLon?, accuracyM: Float?, mode: String, minConfidence: Double): String? = lock.withLock {
        val now = c.advert.timeMs
        val trip = trips.at(now, modeChanged = lastTripMode != null && lastTripMode != mode)
        if (trip != lastTripId) {
            lastTripId?.let { old -> dao.trips().firstOrNull { it.id == old }?.let { dao.trip(it.copy(endedAt = now)) } }
            dao.trip(TripRow(trip, trips.startedAt, null, mode))
            lastTripId = trip
        }
        lastTripMode = mode
        val hash = addressHash(key, now)
        val lead = c.hits.first().signature

        if (now - (lastObservation[hash] ?: 0) >= 30_000) {
            lastObservation[hash] = now
            val a = c.advert
            dao.observation(ObservationRow(
                time = now, radio = a.radio.name.lowercase(), addressHash = hash, oui = a.oui, name = a.name,
                uuids = (a.serviceUuids + a.serviceData.keys).distinct().joinToString(","),
                companyId = a.manufacturerData.keys.firstOrNull(), payloadDigest = digest(a.manufacturerData.values + a.serviceData.values),
                rssi = a.rssi, lat = here?.lat?.round5(), lon = here?.lon?.round5(), accuracyM = accuracyM, tripId = trip,
            ))
        }

        if (decision is Decision.Quiet && decision.why == QuietReason.MUTED_SPOT && here != null) {
            SpotRules.mutedAt(_spots.value.values, lead.id, here)?.let { saveSpot(SpotRules.suppressed(it, now)) }
        }

        var pinId: String? = null
        if (here != null && c.alertable && c.confidence >= minConfidence && !(decision is Decision.Quiet && decision.why in QUIET_NO_PIN)) {
            val pin = PinRules.apply(_pins.value.values, Sighting(c.category, lead.id, c.vendor, here, now))
            savePin(pin); pinId = pin.id
            SpotRules.recordPass(_spots.value.values, lead.id, c.category, "${c.vendor} · ${c.device}", here, trip, now)?.let { saveSpot(it) }
        }

        val rowKey = "$hash|$trip"
        val existing = detectionRows[rowKey]?.let { dao.detection(it) }
        val row = (existing ?: DetectionRow(
            deviceHash = hash, signatureIds = c.signatureIds.joinToString(","), category = c.category.name, vendor = c.vendor,
            device = c.device, confidence = c.confidence, firstSeen = now, lastSeen = now, bestRssi = c.advert.rssi,
            lat = here?.lat?.round5(), lon = here?.lon?.round5(), tripId = trip, reason = c.reason,
        )).let { d ->
            d.copy(lastSeen = now, bestRssi = maxOf(d.bestRssi, c.advert.rssi), confidence = maxOf(d.confidence, c.confidence),
                lat = d.lat ?: here?.lat?.round5(), lon = d.lon ?: here?.lon?.round5(), pinId = pinId ?: d.pinId)
        }
        detectionRows[rowKey] = dao.detection(row).let { if (it > 0) it else row.id }
        pinId
    }

    /**
     * Real / False on something the user saw (an alert, a live device, a pin). Real: a confirmed spot, and a fixed
     * pin becomes permanent. False: a muted spot (manual), and the pin is removed with its detections.
     */
    suspend fun mark(c: Classification, here: LatLon?, real: Boolean, pinId: String? = null) = lock.withLock {
        val now = clock()
        val lead = c.hits.first().signature
        val label = "${c.vendor} · ${c.device}"
        val pos = here ?: pinId?.let { _pins.value[it]?.pos }
        if (pos != null) {
            val spots = _spots.value.values
            saveSpot(if (real) SpotRules.markReal(spots, lead.id, c.category, label, pos, now) else SpotRules.markFalse(spots, lead.id, c.category, label, pos, now))
        }
        val pin = pinId?.let { _pins.value[it] } ?: pos?.let { p -> _pins.value.values.firstOrNull { it.category == c.category && lead.id in it.signatureIds && dev.nullsect0r.blindspot.core.geo.Geo.distance(it.pos, p) <= it.radiusM } }
        if (pin != null) {
            if (real) savePin(PinRules.confirm(pin)) else deletePin(pin.id)
        }
        Unit
    }

    suspend fun markDetection(id: Long, real: Boolean) = lock.withLock { dao.mark(id, if (real) "real" else "false") }

    /** Real / False on a map pin (no live advert): Real confirms a fixed pin; False removes it and mutes its signals there. */
    suspend fun markPin(p: Pin, real: Boolean) = lock.withLock {
        val now = clock()
        val pin = _pins.value[p.id] ?: return@withLock
        if (real) { savePin(PinRules.confirm(pin)); return@withLock }
        for (key in pin.signatureIds) saveSpot(SpotRules.markFalse(_spots.value.values, key, pin.category, pin.vendor, pin.pos, now))
        deletePin(pin.id)
    }

    suspend fun undoSpot(id: String) = lock.withLock { _spots.value[id]?.let { saveSpot(SpotRules.undo(it)) } }
    suspend fun removeSpot(id: String) = lock.withLock { dao.deleteSpot(id); _spots.value = _spots.value - id }
    suspend fun removePin(id: String) = lock.withLock { deletePin(id) }
    suspend fun setPinNote(id: String, note: String?) = lock.withLock { _pins.value[id]?.let { savePin(it.copy(note = note)) } }
    /** After a successful OpenStreetMap upload (docs/spec/osm.md): the pin can't be offered again. */
    suspend fun setPinOsmNode(id: String, nodeId: Long) = lock.withLock { _pins.value[id]?.let { savePin(it.copy(osmNodeId = nodeId)) } }

    suspend fun addWatch(w: WatchlistEntry) = lock.withLock { dao.watch(WatchRow(w.id, json.encodeToString(WatchlistEntry.serializer(), w))); _watchlist.value = _watchlist.value + w }
    suspend fun removeWatch(id: String) = lock.withLock { dao.deleteWatch(id); _watchlist.value = _watchlist.value.filter { it.id != id } }

    suspend fun detections(limit: Int = 500) = dao.detections(limit)

    /** Recent trips (within the retention window) as thinned lines for the map's "Your trips" layer. */
    suspend fun tripLines(): List<TripLine> = TripLines.build(
        dao.tripPoints(clock() - RETENTION_MS).map { TripPoint(it.tripId, it.time, LatLon(it.lat, it.lon)) })

    fun backup(): BackupContent = BackupContent(createdAt = clock(), pins = _pins.value.values.toList(),
        spots = _spots.value.values.toList(), watchlist = _watchlist.value)

    /** Merges a backup: entries with the same id are replaced, others added. Expired pins are skipped. */
    suspend fun restore(b: BackupContent): Int = lock.withLock {
        val now = clock()
        val pins = b.pins.filterNot { PinRules.isExpired(it, now) }
        pins.forEach { savePin(it) }
        b.spots.forEach { saveSpot(it) }
        b.watchlist.forEach { w -> dao.watch(WatchRow(w.id, json.encodeToString(WatchlistEntry.serializer(), w))) }
        _watchlist.value = (_watchlist.value.filter { o -> b.watchlist.none { it.id == o.id } } + b.watchlist)
        pins.size + b.spots.size + b.watchlist.size
    }

    /**
     * Adds a friend's pins (PLAN §7), marked shared. Never touches the user's own pins or marks: a pin that matches an
     * existing one (same category within its radius), lands on a spot the user marked False for that category, has
     * already expired, or repeats one earlier in the same file is skipped.
     */
    suspend fun importShared(incoming: List<Pin>): ImportReport = lock.withLock {
        val now = clock()
        var added = 0; var duplicates = 0; var expired = 0
        for (p in incoming.take(PinShare.MAX_PINS)) {
            if (PinRules.isExpired(p, now)) { expired++; continue }
            val r = PinRules.radiusFor(p.category)
            val dup = _pins.value.values.any { it.category == p.category && Geo.distance(it.pos, p.pos) <= maxOf(r, it.radiusM) }
            val muted = _spots.value.values.any { it.state == SpotState.MUTED && it.category == p.category && Geo.distance(LatLon(it.lat, it.lon), p.pos) <= it.radiusM }
            if (dup || muted) { duplicates++; continue }
            savePin(p.copy(shared = true, confirmed = false, expiresAt = p.lastSeen + PinRules.TTL_MS)); added++
        }
        ImportReport(added, duplicates, expired)
    }

    data class ImportReport(val added: Int, val duplicates: Int, val expired: Int)

    fun close() = db.close()

    /** The retention job (PLAN §7): raw observations and trips 30 days; expired pins; decayed spots; old salts. */
    suspend fun retain(): RetentionReport = lock.withLock {
        val now = clock()
        val cutoff = now - RETENTION_MS
        val obs = dao.dropObservations(cutoff)
        val tr = dao.dropTrips(cutoff)
        val expired = _pins.value.values.filter { PinRules.isExpired(it, now) }
        expired.forEach { deletePin(it.id) }
        dao.dropExpiredPins(now)
        val decayed = _spots.value.values.filter { SpotRules.decayed(it, now) }
        decayed.forEach { dao.deleteSpot(it.id) }
        _spots.value = _spots.value - decayed.map { it.id }.toSet()
        val det = dao.dropOrphanDetections(now - PinRules.TTL_MS)
        dao.dropSalts("salt:" + day(now))
        RetentionReport(obs, tr, expired.size, decayed.size, det)
    }

    private suspend fun savePin(p: Pin) {
        dao.pin(PinRow(p.id, json.encodeToString(Pin.serializer(), p), p.expiresAt))
        _pins.value = _pins.value + (p.id to p)
    }

    private suspend fun deletePin(id: String) {
        dao.deletePin(id); dao.deleteDetectionsOf(id)
        _pins.value = _pins.value - id
    }

    private suspend fun saveSpot(s: LearnedSpot) {
        dao.spot(SpotRow(s.id, json.encodeToString(LearnedSpot.serializer(), s), s.lastPass))
        _spots.value = _spots.value + (s.id to s)
    }

    /** HMAC of the device key with today's random salt: the same device links within a day, never across days. */
    private suspend fun addressHash(key: String, now: Long): String {
        val d = day(now)
        val s = salt?.takeIf { it.first == d }?.second ?: run {
            val stored = dao.kv("salt:$d")
            val bytes = stored?.let { hexToBytes(it) } ?: ByteArray(32).also { SecureRandom().nextBytes(it) }.also { dao.kv(KvRow("salt:$d", it.toHex())) }
            salt = d to bytes; bytes
        }
        val mac = Mac.getInstance("HmacSHA256").apply { init(SecretKeySpec(s, "HmacSHA256")) }
        return mac.doFinal(key.toByteArray()).copyOf(12).toHex()
    }

    data class RetentionReport(val observations: Int, val trips: Int, val pins: Int, val spots: Int, val detections: Int)

    companion object {
        const val RETENTION_MS = 30L * 24 * 3_600_000
        private val QUIET_NO_PIN = setOf(QuietReason.WATCHLIST_IGNORED, QuietReason.MUTED_SPOT, QuietReason.NOT_ALERTABLE)
        fun day(ms: Long): String = Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate().toString()
        private fun Double.round5() = Math.round(this * 1e5) / 1e5
        private fun ByteArray.toHex() = joinToString("") { "%02x".format(it) }
        private fun hexToBytes(s: String) = ByteArray(s.length / 2) { s.substring(it * 2, it * 2 + 2).toInt(16).toByte() }
        private fun digest(parts: Collection<ByteArray>): String? = if (parts.isEmpty()) null else
            MessageDigest.getInstance("SHA-256").apply { parts.forEach { update(it) } }.digest().copyOf(8).joinToString("") { "%02x".format(it) }
    }
}
