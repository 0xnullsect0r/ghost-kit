package dev.nullsect0r.ghostkit.core.detect

import dev.nullsect0r.ghostkit.core.Category
import dev.nullsect0r.ghostkit.core.Radio
import dev.nullsect0r.ghostkit.core.sig.Match
import dev.nullsect0r.ghostkit.core.sig.Signature
import dev.nullsect0r.ghostkit.core.sig.SignatureDb
import dev.nullsect0r.ghostkit.core.sig.Status

/** One signature that matched one advert, and why (shown to the user on every alert). */
data class Hit(val signature: Signature, val reason: String)

/**
 * What one advert is, all things considered. [confidence] is in 0..1; [alertable] is false when only
 * `alone: false` signatures matched (they add weight, never alert by themselves; PLAN §8 false positives).
 */
data class Classification(
    val advert: Advert,
    val category: Category,
    val vendor: String,
    val device: String,
    val confidence: Double,
    val hits: List<Hit>,
    val alertable: Boolean,
    val drone: DroneInfo? = null,
) {
    val signatureIds: List<String> get() = hits.map { it.signature.id }

    /** "Axon body camera: ASCII BWCDEVICE in the advert (Axon)" and so on, one line per hit. */
    val reason: String get() = hits.joinToString("\n") { it.reason }
}

/**
 * Matches adverts against the signature database (PLAN §5.1). Pure and thread-safe after construction: regexes
 * are compiled once, and the signatures are indexed by radio.
 */
class Classifier(db: SignatureDb) {
    private class Compiled(val sig: Signature, val name: Regex?, val ssid: Regex?, val payload: Regex?,
                           val payloadHex: ByteArray?, val payloadMask: ByteArray?, val ie: ByteArray?, val ascii: ByteArray?)

    private val byRadio: Map<Radio, List<Compiled>> = db.signatures.map { s ->
        val m = s.match
        Compiled(
            s,
            m.nameRegex?.let(::Regex), m.ssidRegex?.let(::Regex), m.payloadRegex?.let(::Regex),
            m.payloadHex?.let(::hex), m.payloadMask?.let(::hex), m.wifiIe?.let(::hex),
            m.payloadAscii?.toByteArray(Charsets.US_ASCII),
        )
    }.groupBy { radioOf(it.sig.radio) }

    val size: Int = db.signatures.size

    fun classify(a: Advert): Classification? {
        val candidates = byRadio[radioOf(a.radio)].orEmpty()
        val hits = candidates.mapNotNull { c -> reasonIfMatch(c, a)?.let { Hit(c.sig, it) } }
        if (hits.isEmpty()) return null
        val standalone = hits.filter { it.signature.alone }
        val lead = (standalone.ifEmpty { hits }).maxBy { effective(it.signature) }
        val category = lead.signature.category
        // The lead's confidence, raised (noisy-OR) by other evidence for the same category from other vendors'
        // signatures or from supporting ("alone: false") signatures. Two Apple signatures on one AirTag don't
        // double-count: same-vendor standalone hits are the same evidence.
        val support = hits.filter {
            it !== lead && it.signature.category == category &&
                (!it.signature.alone || it.signature.vendor != lead.signature.vendor)
        }
        val miss = support.fold(1 - effective(lead.signature)) { acc, h -> acc * (1 - effective(h.signature)) }
        val drone = if (category == Category.DRONE) RemoteId.decode(a) else null
        return Classification(
            advert = a, category = category, vendor = lead.signature.vendor, device = lead.signature.device,
            confidence = (1 - miss).coerceIn(0.0, 0.99), hits = listOf(lead) + (hits - lead),
            alertable = standalone.isNotEmpty(), drone = drone,
        )
    }

    /** A signature reported dead still matches (old units exist) but counts for less. */
    private fun effective(s: Signature) = if (s.status == Status.REPORTED_DEAD) s.confidence * 0.8 else s.confidence

    private fun radioOf(r: Radio) = if (r == Radio.RID) Radio.BLE else r

    private fun reasonIfMatch(c: Compiled, a: Advert): String? {
        val m: Match = c.sig.match
        val why = mutableListOf<String>()
        m.oui?.let { list ->
            val addr = a.address?.uppercase() ?: return null
            if (!a.publicAddress || isLocallyAdministered(addr)) return null
            val o = list.firstOrNull { addr.startsWith(it) } ?: return null
            why += "vendor prefix $o"
        }
        c.name?.let { rx -> val n = a.name ?: return null; if (!rx.containsMatchIn(n)) return null; why += "name \"$n\"" }
        c.ssid?.let { rx -> val s = a.ssid ?: return null; if (!rx.containsMatchIn(s)) return null; why += "network name \"$s\"" }
        m.serviceUuid?.let { list ->
            val u = list.firstOrNull { it in a.serviceUuids || it in a.serviceData.keys } ?: return null
            why += "service ${label(u)}"
        }
        m.serviceDataUuid?.let { list ->
            val u = list.firstOrNull { it in a.serviceData.keys } ?: return null
            why += "service data ${label(u)}"
        }
        m.companyId?.let { id ->
            if (id !in a.manufacturerData) return null
            why += "company ID 0x%04X".format(id)
        }
        c.payloadHex?.let { want ->
            val data = when {
                m.companyId != null -> a.manufacturerData[m.companyId]
                else -> m.serviceDataUuid?.firstNotNullOfOrNull { a.serviceData[it] }
            } ?: return null
            if (!prefixMatches(data, want, c.payloadMask)) return null
            why += "payload ${m.payloadHex}" + (m.payloadMask?.let { "/$it" } ?: "")
        }
        c.ascii?.let { needle ->
            val all = a.manufacturerData.values + a.serviceData.values
            if (all.none { contains(it, needle) }) return null
            why += "\"${m.payloadAscii}\" in the advert"
        }
        c.payload?.let { rx ->
            val data = (m.companyId?.let { listOfNotNull(a.manufacturerData[it]) } ?: a.manufacturerData.values.toList())
            if (data.none { rx.containsMatchIn(String(it, Charsets.ISO_8859_1)) }) return null
            why += "payload matches ${m.payloadRegex}"
        }
        c.ie?.let { want ->
            if (a.vendorIes.none { prefixMatches(it, want, null) }) return null
            why += "vendor element ${m.wifiIe}"
        }
        m.probeIePrefix?.let { p ->
            if (a.probeFingerprint?.startsWith(p) != true) return null
            why += "probe-request fingerprint"
        }
        if (why.isEmpty()) return null
        val dev = c.sig.device
        val what = if (dev.startsWith(c.sig.vendor.substringBefore(' '), ignoreCase = true)) dev else "${c.sig.vendor} ${if (dev.length > 1 && dev[1].isLowerCase()) dev.replaceFirstChar { it.lowercase() } else dev}"
        return "$what: ${why.joinToString(", ")}"
    }

    private fun label(u: String) = if (u.length == 4) "0x${u.uppercase()}" else u

    private fun prefixMatches(data: ByteArray, want: ByteArray, mask: ByteArray?): Boolean {
        if (data.size < want.size) return false
        for (i in want.indices) {
            val mk = mask?.get(i)?.toInt() ?: 0xFF
            if ((data[i].toInt() and mk) != (want[i].toInt() and mk)) return false
        }
        return true
    }

    private fun contains(hay: ByteArray, needle: ByteArray): Boolean {
        if (needle.isEmpty() || hay.size < needle.size) return false
        outer@ for (i in 0..hay.size - needle.size) {
            for (j in needle.indices) if (hay[i + j] != needle[j]) continue@outer
            return true
        }
        return false
    }
}
