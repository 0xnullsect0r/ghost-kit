package dev.nullsect0r.ghostkit.guides

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.math.roundToInt

/** The guides bundle (content/guides, built by scripts/build-guides.py): checklists plus every article. */
@Serializable
data class GuideBundle(val version: Int, val license: String = "", val layers: List<Layer>, val docs: Map<String, String>) {
    /** The five scored layers (the anti-stalker list is not part of the ghost score). */
    val scored: List<Layer> get() = layers.filter { it.scored }

    fun doc(path: String): String? = docs[path.substringBefore('#')]

    companion object {
        private val json = Json { ignoreUnknownKeys = true }
        fun parse(text: String): GuideBundle = json.decodeFromString(serializer(), text)
        fun bundled(): GuideBundle = parse(
            requireNotNull(GuideBundle::class.java.getResourceAsStream("/guides.json")) { "guides.json missing" }.bufferedReader().use { it.readText() },
        )
    }
}

@Serializable
data class Layer(
    val layer: String,
    val order: Int,
    val title: String,
    val article: String,
    val summary: String,
    val items: List<Item>,
    val scored: Boolean = true,
)

@Serializable
data class Item(
    val id: String,
    val section: Section,
    val text: String,
    val rating: Int,
    val cost: String = "",
    val legal: String = "L",
    val action: String? = null,
)

@Serializable
enum class Section { @SerialName("setup") SETUP, @SerialName("habit") HABIT, @SerialName("trip") TRIP, @SerialName("maintenance") MAINTENANCE }

/**
 * The ghost score (PLAN §5.3): the rating-weighted share of a layer's items that are done, 0-100. An item rated 5
 * counts five times one rated 1; items rated 0 don't count. The overall score weighs all scored layers' items alike.
 */
object GhostScore {
    fun of(items: List<Item>, done: Set<String>): Int {
        val total = items.sumOf { it.rating }
        if (total == 0) return 0
        return (100.0 * items.filter { it.id in done }.sumOf { it.rating } / total).roundToInt()
    }

    fun layer(l: Layer, done: Set<String>) = of(l.items, done)

    fun overall(b: GuideBundle, done: Set<String>) = of(b.scored.flatMap { it.items }, done)

    /** The next most valuable thing to do in a layer: the highest-rated item not done, setup first. */
    fun next(l: Layer, done: Set<String>): Item? = l.items.filter { it.id !in done }.sortedWith(compareByDescending<Item> { it.rating }.thenBy { it.section.ordinal }).firstOrNull()
}
