package dev.nullsect0r.ghostkit.guides

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class GuidesTest {
    private val b = GuideBundle.bundled()

    @Test fun fiveScoredLayersWithEverySection() {
        assertEquals(listOf("phone", "vehicle", "face", "money", "home"), b.scored.map { it.layer })
        b.scored.forEach { l ->
            assertTrue(l.items.isNotEmpty(), l.layer)
            assertNotNull(b.doc(l.article), "article for ${l.layer}")
            assertTrue(l.items.map { it.section }.toSet().containsAll(listOf(Section.SETUP, Section.TRIP)), l.layer)
        }
        assertNotNull(b.doc("legal.md"))
        assertTrue(b.layers.any { it.layer == "stalker" && !it.scored && it.items.any { i -> i.action == "tracker_sweep" } })
    }

    @Test fun scoreIsRatingWeighted() {
        val items = listOf(Item("a", Section.SETUP, "a", 5), Item("b", Section.SETUP, "b", 1), Item("z", Section.SETUP, "z", 0))
        assertEquals(0, GhostScore.of(items, emptySet()))
        assertEquals(83, GhostScore.of(items, setOf("a")))
        assertEquals(17, GhostScore.of(items, setOf("b")))
        assertEquals(100, GhostScore.of(items, setOf("a", "b")))
        assertEquals(0, GhostScore.of(emptyList(), emptySet()))
    }

    @Test fun overallAndNext() {
        val all = b.scored.flatMap { it.items }.map { it.id }.toSet()
        assertEquals(100, GhostScore.overall(b, all))
        val phone = b.scored.first()
        assertEquals(5, GhostScore.next(phone, emptySet())!!.rating)
        assertEquals(null, GhostScore.next(phone, all))
    }
}
