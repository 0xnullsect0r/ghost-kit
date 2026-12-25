package dev.nullsect0r.ghostkit.core.osm

import dev.nullsect0r.blindspot.core.geo.BBox
import dev.nullsect0r.blindspot.core.geo.Geo
import dev.nullsect0r.blindspot.core.geo.LatLon
import org.xml.sax.Attributes
import org.xml.sax.InputSource
import org.xml.sax.helpers.DefaultHandler
import java.io.StringReader
import java.util.Locale
import javax.xml.parsers.SAXParserFactory

/** A node from the OSM API's map call. */
data class OsmNode(val id: Long, val lat: Double, val lon: Double, val tags: Map<String, String>) {
    val pos: LatLon get() = LatLon(lat, lon)
}

/** A surveillance node already on the map near the one about to be added. */
data class OsmNearby(val node: OsmNode, val distanceM: Double)

/** Request bodies for API 0.6 and a reader for its map response (docs/spec/osm.md). */
object OsmXml {
    fun esc(s: String): String = buildString(s.length) {
        for (c in s) when (c) {
            '&' -> append("&amp;"); '<' -> append("&lt;"); '>' -> append("&gt;")
            '"' -> append("&quot;"); '\'' -> append("&apos;")
            '\n' -> append("&#10;"); '\r' -> append("&#13;"); '\t' -> append("&#9;")
            // Other control characters aren't allowed in XML 1.0 at all.
            else -> if (c < ' ') Unit else append(c)
        }
    }

    private fun tags(t: Map<String, String>) = t.entries.joinToString("") { (k, v) -> "<tag k=\"${esc(k)}\" v=\"${esc(v)}\"/>" }

    /** 7 decimals (about 1 cm), always with a dot. */
    fun coord(d: Double): String = String.format(Locale.ROOT, "%.7f", d)

    fun changeset(t: Map<String, String>): String = "<osm><changeset>${tags(t)}</changeset></osm>"

    fun node(changeset: Long, lat: Double, lon: Double, t: Map<String, String>): String =
        "<osm><node changeset=\"$changeset\" lat=\"${coord(lat)}\" lon=\"${coord(lon)}\">${tags(t)}</node></osm>"

    /** The `bbox` query value (left,bottom,right,top) of a box [radiusM] around [p]. */
    fun bbox(p: LatLon, radiusM: Double): String {
        val b = BBox(p.lon, p.lat, p.lon, p.lat).expand(radiusM)
        return listOf(b.west, b.south, b.east, b.north).joinToString(",") { coord(it) }
    }

    /** Every node in a map response that has tags. Ways and relations are ignored; DTDs are refused. */
    fun nodes(xml: String): List<OsmNode> {
        val f = SAXParserFactory.newInstance()
        // Harden where the platform's parser supports it (Android's ignores what it doesn't know).
        runCatching { f.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }
        runCatching { f.setFeature("http://xml.org/sax/features/external-general-entities", false) }
        runCatching { f.setFeature("http://xml.org/sax/features/external-parameter-entities", false) }
        val out = ArrayList<OsmNode>()
        f.newSAXParser().parse(InputSource(StringReader(xml)), object : DefaultHandler() {
            var id: Long? = null; var lat = 0.0; var lon = 0.0
            var t = LinkedHashMap<String, String>()
            override fun startElement(uri: String?, local: String?, qName: String, a: Attributes) {
                when (qName) {
                    "node" -> {
                        id = a.getValue("id")?.toLongOrNull()
                        lat = a.getValue("lat")?.toDoubleOrNull() ?: Double.NaN
                        lon = a.getValue("lon")?.toDoubleOrNull() ?: Double.NaN
                        t = LinkedHashMap()
                    }
                    "tag" -> if (id != null) { val k = a.getValue("k"); val v = a.getValue("v"); if (k != null && v != null) t[k] = v }
                }
            }
            override fun endElement(uri: String?, local: String?, qName: String) {
                if (qName != "node") return
                val i = id; id = null
                if (i != null && t.isNotEmpty() && lat in -90.0..90.0 && lon in -180.0..180.0) out += OsmNode(i, lat, lon, t)
            }
        })
        return out
    }

    /** Surveillance nodes within [radiusM] of [p], nearest first: the duplicate warning before an upload. */
    fun nearbySurveillance(xml: String, p: LatLon, radiusM: Double): List<OsmNearby> =
        nodes(xml).filter { OsmTags.isSurveillance(it.tags) }
            .map { OsmNearby(it, Geo.distance(p, it.pos)) }
            .filter { it.distanceM <= radiusM }
            .sortedBy { it.distanceM }
}
