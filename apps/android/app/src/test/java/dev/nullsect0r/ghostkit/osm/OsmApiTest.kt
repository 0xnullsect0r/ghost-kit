package dev.nullsect0r.ghostkit.osm

import dev.nullsect0r.blindspot.core.geo.LatLon
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Before
import java.net.URLDecoder
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The OpenStreetMap client against a mock server (docs/spec/osm.md): plain JVM, no Android. */
class OsmApiTest {
    private lateinit var server: MockWebServer
    private lateinit var api: OsmApi

    @Before fun start() {
        server = MockWebServer().apply { start() }
        val base = server.url("/").toString()
        api = OsmApi(web = base, api = base, version = "9.9.9")
    }

    @After fun stop() = server.shutdown()

    @Test fun `token exchange posts the PKCE form with no secret`() {
        server.enqueue(MockResponse().setBody("""{"access_token":"tok","token_type":"Bearer","scope":"write_api"}"""))
        assertEquals("tok", api.exchange("cid", "c0de", "ver"))
        val r = server.takeRequest()
        assertEquals("POST", r.method); assertEquals("/oauth2/token", r.path)
        assertEquals("GhostKit/9.9.9", r.getHeader("User-Agent"))
        assertNull(r.getHeader("Authorization"))
        val form = r.body.readUtf8().split('&').associate { it.substringBefore('=') to URLDecoder.decode(it.substringAfter('='), "UTF-8") }
        assertEquals(mapOf("grant_type" to "authorization_code", "code" to "c0de", "redirect_uri" to "dev.nullsect0r.ghostkit://osm-callback",
            "client_id" to "cid", "code_verifier" to "ver"), form)
    }

    @Test fun `token exchange refused`() {
        server.enqueue(MockResponse().setResponseCode(400).setBody("""{"error":"invalid_grant"}"""))
        assertEquals(400, assertFailsWith<OsmHttpException> { api.exchange("cid", "x", "y") }.code)
    }

    @Test fun `duplicate check is one small map call`() {
        server.enqueue(MockResponse().setBody("""<osm version="0.6">
            <node id="11" lat="38.9001" lon="-77.03"><tag k="man_made" v="surveillance"/><tag k="surveillance:type" v="ALPR"/></node>
            <node id="12" lat="38.90002" lon="-77.03"><tag k="amenity" v="bench"/></node>
            <node id="13" lat="38.905" lon="-77.03"><tag k="man_made" v="surveillance"/></node></osm>"""))
        val near = api.nearby(LatLon(38.9, -77.03))
        assertEquals(listOf(11L), near.map { it.node.id })
        val r = server.takeRequest()
        assertEquals("GET", r.method)
        assertTrue(r.path!!.startsWith("/api/0.6/map?bbox="))
        val box = r.requestUrl!!.queryParameter("bbox")!!.split(',').map { it.toDouble() }
        assertTrue(box[0] < -77.03 && box[1] < 38.9 && box[2] > -77.03 && box[3] > 38.9 && box[3] - box[1] < 0.001)
        assertNull(r.getHeader("Authorization"))
    }

    @Test fun `submit creates a changeset, one node, and closes it`() {
        server.enqueue(MockResponse().setBody("101"))
        server.enqueue(MockResponse().setBody("202\n"))
        server.enqueue(MockResponse())
        val id = api.submit("tok", 38.9, -77.03, linkedMapOf("man_made" to "surveillance", "surveillance:type" to "ALPR"),
            linkedMapOf("comment" to "Add ALPR camera", "created_by" to "Ghost Kit 9.9.9", "source" to "survey"))
        assertEquals(202L, id)

        val cs = server.takeRequest()
        assertEquals("PUT", cs.method); assertEquals("/api/0.6/changeset/create", cs.path)
        assertEquals("Bearer tok", cs.getHeader("Authorization")); assertEquals("GhostKit/9.9.9", cs.getHeader("User-Agent"))
        assertEquals("""<osm><changeset><tag k="comment" v="Add ALPR camera"/><tag k="created_by" v="Ghost Kit 9.9.9"/><tag k="source" v="survey"/></changeset></osm>""", cs.body.readUtf8())

        val node = server.takeRequest()
        assertEquals("PUT", node.method); assertEquals("/api/0.6/node/create", node.path)
        assertEquals("""<osm><node changeset="101" lat="38.9000000" lon="-77.0300000"><tag k="man_made" v="surveillance"/><tag k="surveillance:type" v="ALPR"/></node></osm>""", node.body.readUtf8())
        assertTrue(node.getHeader("Content-Type")!!.startsWith("text/xml"))

        val close = server.takeRequest()
        assertEquals("PUT", close.method); assertEquals("/api/0.6/changeset/101/close", close.path)
        assertEquals(3, server.requestCount)
    }

    @Test fun `a refused node still closes the changeset`() {
        server.enqueue(MockResponse().setBody("101"))
        server.enqueue(MockResponse().setResponseCode(400).setBody("Precondition failed"))
        server.enqueue(MockResponse())
        val e = assertFailsWith<OsmHttpException> { api.submit("tok", 1.0, 2.0, mapOf("man_made" to "surveillance"), mapOf("comment" to "x")) }
        assertEquals(400, e.code); assertFalse(e.unauthorized)
        server.takeRequest(); server.takeRequest()
        assertEquals("/api/0.6/changeset/101/close", server.takeRequest().path)
    }

    @Test fun `a revoked token is reported as unauthorized and nothing else is sent`() {
        server.enqueue(MockResponse().setResponseCode(401))
        assertTrue(assertFailsWith<OsmHttpException> { api.submit("old", 1.0, 2.0, mapOf("man_made" to "surveillance"), mapOf("comment" to "x")) }.unauthorized)
        assertEquals(1, server.requestCount)
    }
}
