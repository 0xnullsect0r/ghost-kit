package dev.nullsect0r.ghostkit.core

import dev.nullsect0r.blindspot.core.geo.LatLon
import dev.nullsect0r.ghostkit.core.memory.Pin
import dev.nullsect0r.ghostkit.core.memory.PinKind
import dev.nullsect0r.ghostkit.core.osm.OsmAuth
import dev.nullsect0r.ghostkit.core.osm.OsmTags
import dev.nullsect0r.ghostkit.core.osm.OsmXml
import dev.nullsect0r.ghostkit.core.osm.Pkce
import java.net.URI
import java.net.URLDecoder
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class OsmTest {
    private fun pin(category: Category = Category.ALPR, vendor: String = "Flock Safety", confirmed: Boolean = true, kind: PinKind = PinKind.FIXED, node: Long? = null) =
        Pin("gk:1", category, kind, 38.9, -77.03, 100.0, 0, 0, null, confirmed = confirmed, vendor = vendor, osmNodeId = node)

    // ---- PKCE ----

    @Test fun `PKCE challenge matches RFC 7636 appendix B`() {
        assertEquals("E9Melhoa2OwvFrEMTJguCHaoeK1t8URWbuGJSstw-cM", Pkce.challenge("dBjftJeZ4CVP-mB92K27uhbUJU1p1r_wW1gFWFOEjXk"))
    }

    @Test fun `verifier is 64 unreserved characters and fresh each time`() {
        val v = Pkce.verifier()
        assertEquals(64, v.length)
        assertTrue(v.all { it.isLetterOrDigit() || it == '-' || it == '_' })
        assertTrue(Pkce.verifier() != v)
        assertTrue(Pkce.state().length >= 20)
    }

    // ---- OAuth ----

    @Test fun `authorize URL asks only for write_api with S256`() {
        val u = URI(OsmAuth.authorizeUrl("https://www.openstreetmap.org/", "cid", "chal", "st"))
        assertEquals("https", u.scheme); assertEquals("www.openstreetmap.org", u.host); assertEquals("/oauth2/authorize", u.path)
        val q = u.rawQuery.split('&').associate { it.substringBefore('=') to URLDecoder.decode(it.substringAfter('='), "UTF-8") }
        assertEquals(mapOf("response_type" to "code", "client_id" to "cid", "redirect_uri" to "dev.nullsect0r.ghostkit://osm-callback",
            "scope" to "write_api", "code_challenge" to "chal", "code_challenge_method" to "S256", "state" to "st"), q)
    }

    @Test fun `token form has the verifier and no secret`() {
        val f = OsmAuth.tokenForm("cid", "c0de", "ver").toMap()
        assertEquals("authorization_code", f["grant_type"]); assertEquals("ver", f["code_verifier"])
        assertEquals(OsmAuth.REDIRECT_URI, f["redirect_uri"]); assertFalse("client_secret" in f)
    }

    @Test fun `redirect is checked against the saved state`() {
        assertIs<OsmAuth.Redirect.Code>(OsmAuth.parseRedirect(mapOf("code" to "abc", "state" to "s1"), "s1"))
        assertEquals(OsmAuth.Redirect.Invalid, OsmAuth.parseRedirect(mapOf("code" to "abc", "state" to "evil"), "s1"))
        assertEquals(OsmAuth.Redirect.Invalid, OsmAuth.parseRedirect(mapOf("code" to "abc", "state" to "s1"), null))
        assertEquals(OsmAuth.Redirect.Denied("access_denied"), OsmAuth.parseRedirect(mapOf("error" to "access_denied", "state" to "s1"), "s1"))
        assertEquals(OsmAuth.Redirect.Invalid, OsmAuth.parseRedirect(mapOf("state" to "s1"), "s1"))
    }

    @Test fun `token response parsing`() {
        assertEquals("tok", OsmAuth.parseToken("""{"access_token":"tok","token_type":"Bearer","scope":"write_api","created_at":1}"""))
        assertEquals("tok", OsmAuth.parseToken("""{"access_token":"tok"}"""))
        assertNull(OsmAuth.parseToken("""{"access_token":"tok","scope":"read_prefs"}"""))
        assertNull(OsmAuth.parseToken("""{"error":"invalid_grant"}"""))
        assertNull(OsmAuth.parseToken("<html>"))
    }

    // ---- Tags ----

    @Test fun `ALPR tags follow DeFlock and the OSM wiki`() {
        assertEquals(linkedMapOf("man_made" to "surveillance", "surveillance" to "public", "surveillance:type" to "ALPR", "surveillance:zone" to "traffic",
            "camera:type" to "fixed", "manufacturer" to "Flock Safety", "manufacturer:wikidata" to "Q108485435"), OsmTags.forPin(pin()))
        assertEquals("Add ALPR camera (Flock Safety) #deflock", OsmTags.defaultComment(pin()))
    }

    @Test fun `camera tags and a vendor note stripped`() {
        val t = OsmTags.forPin(pin(Category.CAMERA, "i-PRO (formerly Panasonic security)"))
        assertEquals("camera", t["surveillance:type"]); assertEquals("i-PRO", t["manufacturer"]); assertNull(t["manufacturer:wikidata"]); assertNull(t["surveillance:zone"])
        assertEquals("Add surveillance camera (i-PRO)", OsmTags.defaultComment(pin(Category.CAMERA, "i-PRO (formerly Panasonic security)")))
    }

    @Test fun `only confirmed fixed cameras not yet sent can be submitted`() {
        assertTrue(OsmTags.canSubmit(pin()))
        assertTrue(OsmTags.canSubmit(pin(Category.CAMERA)))
        assertFalse(OsmTags.canSubmit(pin(confirmed = false)))
        assertFalse(OsmTags.canSubmit(pin(Category.POLICE, kind = PinKind.MOBILE)))
        assertFalse(OsmTags.canSubmit(pin(Category.AUDIO_SENSOR)))
        assertFalse(OsmTags.canSubmit(pin(node = 42)))
    }

    @Test fun `changeset tags`() {
        val t = OsmTags.changeset(" Add ALPR camera #deflock ", "0.3.0")
        assertEquals(linkedMapOf("comment" to "Add ALPR camera #deflock", "created_by" to "Ghost Kit 0.3.0", "source" to "survey", "hashtags" to "#deflock"), t)
        assertNull(OsmTags.changeset("Add camera", "1")["hashtags"])
    }

    @Test fun `problems`() {
        val ok = OsmTags.forPin(pin())
        assertTrue(OsmTags.problems(ok, 1.0, 2.0).isEmpty())
        assertEquals(setOf(OsmTags.Problem.EMPTY_VALUE), OsmTags.problems(ok + ("operator" to " "), 1.0, 2.0))
        assertEquals(setOf(OsmTags.Problem.EMPTY_KEY), OsmTags.problems(ok + ("" to "x"), 1.0, 2.0))
        assertEquals(setOf(OsmTags.Problem.TOO_LONG), OsmTags.problems(ok + ("note" to "x".repeat(256)), 1.0, 2.0))
        assertEquals(setOf(OsmTags.Problem.NOT_SURVEILLANCE), OsmTags.problems(ok - "man_made", 1.0, 2.0))
        assertEquals(setOf(OsmTags.Problem.BAD_POSITION), OsmTags.problems(ok, 91.0, 2.0))
        assertEquals(setOf(OsmTags.Problem.BAD_POSITION), OsmTags.problems(ok, null, 2.0))
    }

    // ---- XML ----

    @Test fun `node and changeset XML escape everything`() {
        assertEquals("""<osm><node changeset="7" lat="38.9000000" lon="-77.0300000"><tag k="man_made" v="surveillance"/><tag k="note" v="a &amp; b &lt;c&gt; &quot;d&quot; &apos;e&apos;&#10;f"/></node></osm>""",
            OsmXml.node(7, 38.9, -77.03, linkedMapOf("man_made" to "surveillance", "note" to "a & b <c> \"d\" 'e'\nf\u0001")))
        assertEquals("""<osm><changeset><tag k="created_by" v="Ghost Kit 1"/></changeset></osm>""", OsmXml.changeset(mapOf("created_by" to "Ghost Kit 1")))
    }

    @Test fun `bbox is about 30 m each way`() {
        val parts = OsmXml.bbox(LatLon(38.9, -77.03), 30.0).split(',').map { it.toDouble() }
        assertEquals(4, parts.size)
        assertEquals(30.0 / 111_320, 38.9 - parts[1], 1e-5); assertEquals(30.0 / 111_320, parts[3] - 38.9, 1e-5)
        assertTrue(parts[0] < -77.03 && parts[2] > -77.03)
    }

    private val mapXml = """<?xml version="1.0" encoding="UTF-8"?>
        <osm version="0.6" generator="openstreetmap-cgimap">
          <bounds minlat="38.8997" minlon="-77.0304" maxlat="38.9003" maxlon="-77.0296"/>
          <node id="1" visible="true" version="2" lat="38.9001000" lon="-77.0300000">
            <tag k="man_made" v="surveillance"/><tag k="surveillance:type" v="ALPR"/><tag k="manufacturer" v="Flock Safety"/>
          </node>
          <node id="2" lat="38.9000500" lon="-77.0300000"><tag k="surveillance:type" v="camera"/></node>
          <node id="3" lat="38.9000100" lon="-77.0300000"><tag k="highway" v="traffic_signals"/></node>
          <node id="4" lat="38.9000000" lon="-77.0300100"/>
          <node id="5" lat="38.9010000" lon="-77.0300000"><tag k="man_made" v="surveillance"/></node>
          <way id="9"><nd ref="4"/><tag k="man_made" v="surveillance"/></way>
        </osm>"""

    @Test fun `map response parses tagged nodes only`() {
        val n = OsmXml.nodes(mapXml)
        assertEquals(listOf(1L, 2L, 3L, 5L), n.map { it.id })
        assertEquals("Flock Safety", n[0].tags["manufacturer"])
    }

    @Test fun `duplicate check finds surveillance nodes within 30 m, nearest first`() {
        val near = OsmXml.nearbySurveillance(mapXml, LatLon(38.9, -77.03), 30.0)
        assertEquals(listOf(2L, 1L), near.map { it.node.id }) // 3 isn't surveillance, 5 is ~111 m away
        assertEquals(5.6, near[0].distanceM, 0.5); assertEquals(11.1, near[1].distanceM, 0.5)
        assertTrue(OsmXml.nearbySurveillance("<osm/>", LatLon(0.0, 0.0), 30.0).isEmpty())
    }

    @Test fun `doctype is refused`() {
        assertFailsWith<Exception> { OsmXml.nodes("""<?xml version="1.0"?><!DOCTYPE osm [<!ENTITY x SYSTEM "file:///etc/passwd">]><osm><node id="1" lat="0" lon="0"><tag k="a" v="&x;"/></node></osm>""") }
    }
}
