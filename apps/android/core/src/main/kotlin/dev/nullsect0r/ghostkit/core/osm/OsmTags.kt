package dev.nullsect0r.ghostkit.core.osm

import dev.nullsect0r.ghostkit.core.Category
import dev.nullsect0r.ghostkit.core.memory.Pin
import dev.nullsect0r.ghostkit.core.memory.PinKind

/**
 * The tags Ghost Kit proposes for a camera on OpenStreetMap (docs/spec/osm.md). They follow the OSM wiki's
 * `man_made=surveillance` and `surveillance:type=ALPR` pages, which is what DeFlock reads, so a submitted ALPR shows up
 * on DeFlock and in Blindspot's packs. The user sees and can change every tag before anything is sent.
 */
object OsmTags {
    /** Categories that map onto a surveillance node. Audio sensors (Raven, ShotSpotter) have no settled tagging. */
    val SUBMITTABLE = setOf(Category.ALPR, Category.CAMERA)

    /** OSM's limit for keys and values (characters). */
    const val MAX_LEN = 255

    /** Wikidata ids of manufacturers Ghost Kit's signatures name, as the OSM wiki lists them. */
    private val WIKIDATA = mapOf(
        "Flock Safety" to "Q108485435",
        "Axis Communications" to "Q2347731",
    )

    /** A confirmed fixed camera the user hasn't submitted yet. Mobile sightings are never offered. */
    fun canSubmit(p: Pin) = p.kind == PinKind.FIXED && p.confirmed && p.category in SUBMITTABLE && p.osmNodeId == null

    /** The node tags proposed for [p], in a stable order. */
    fun forPin(p: Pin): LinkedHashMap<String, String> {
        val t = LinkedHashMap<String, String>()
        t["man_made"] = "surveillance"
        t["surveillance"] = "public"
        if (p.category == Category.ALPR) {
            t["surveillance:type"] = "ALPR"
            t["surveillance:zone"] = "traffic"
        } else {
            t["surveillance:type"] = "camera"
        }
        t["camera:type"] = "fixed"
        manufacturer(p.vendor)?.let { m ->
            t["manufacturer"] = m
            WIKIDATA[m]?.let { t["manufacturer:wikidata"] = it }
        }
        return t
    }

    /** "i-PRO (formerly Panasonic security)" -> "i-PRO": the name, not our note about it. */
    fun manufacturer(vendor: String): String? = vendor.substringBefore(" (").trim().takeIf { it.isNotEmpty() }

    /** The changeset comment Ghost Kit suggests (the user can edit it). DeFlock's mappers use the #deflock hashtag. */
    fun defaultComment(p: Pin): String {
        val what = if (p.category == Category.ALPR) "ALPR camera" else "surveillance camera"
        val by = manufacturer(p.vendor)?.let { " ($it)" } ?: ""
        return "Add $what$by" + if (p.category == Category.ALPR) " #deflock" else ""
    }

    /** The changeset's tags: what, by which app, and that it was seen on the ground. */
    fun changeset(comment: String, appVersion: String): LinkedHashMap<String, String> = linkedMapOf(
        "comment" to comment.trim().take(MAX_LEN),
        "created_by" to "Ghost Kit $appVersion",
        "source" to "survey",
    ).also { if ("#deflock" in comment) it["hashtags"] = "#deflock" }

    enum class Problem { EMPTY_KEY, EMPTY_VALUE, TOO_LONG, NOT_SURVEILLANCE, BAD_POSITION }

    /** Why these tags (and place) can't be sent as they are; empty when they can. */
    fun problems(tags: Map<String, String>, lat: Double?, lon: Double?): Set<Problem> = buildSet {
        for ((k, v) in tags) {
            if (k.isBlank()) add(Problem.EMPTY_KEY)
            if (v.isBlank()) add(Problem.EMPTY_VALUE)
            if (k.length > MAX_LEN || v.length > MAX_LEN) add(Problem.TOO_LONG)
        }
        if (tags["man_made"] != "surveillance") add(Problem.NOT_SURVEILLANCE)
        if (lat == null || lon == null || lat !in -90.0..90.0 || lon !in -180.0..180.0) add(Problem.BAD_POSITION)
    }

    /** Is this node (from the map call) a camera or other surveillance device? */
    fun isSurveillance(tags: Map<String, String>) = tags["man_made"] == "surveillance" || tags.containsKey("surveillance:type")
}
