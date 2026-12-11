package com.rindawn.backend.recommendation

import com.rindawn.backend.common.GardenProfileDto
import com.rindawn.backend.common.KeyPoints
import kotlin.math.roundToInt

/** Satu baris dari tabel `plants` (sumber: datasets/plants/plants.csv). */
data class PlantRecord(
    val id: String,
    val name: String,
    val localName: String?,
    val scientificName: String?,
    val category: String,
    val description: String?,
    val lightLevels: List<String>,
    val waterNeed: String,
    val maintenance: String,
    val placement: String,
    val styles: List<String>,
    val traits: List<String>,
    val suitableSizes: List<String>,
    val priceMinIdr: Int?,
    val priceMaxIdr: Int?,
    val lightLabel: String?,
    val waterLabel: String?,
    val careLabel: String?,
    val imageUrl: String?,
)

/** Kebutuhan taman user = gabungan garden profile + key points narasi + mood. */
data class MatchContext(
    val location: String? = null,
    val sunlight: String? = null,
    val styles: List<String> = emptyList(),   // urutan = prioritas (index 0 paling penting)
    val maintenance: String? = null,
    val size: String? = null,
    val traits: Set<String> = emptySet(),
) {
    val primaryStyle: String? get() = styles.firstOrNull()

    companion object {
        /** Key points dari narasi lebih spesifik, jadi menimpa nilai garden profile. */
        fun from(profile: GardenProfileDto?, keyPoints: KeyPoints?, mood: String?): MatchContext {
            val styles = listOfNotNull(keyPoints?.style, mood, profile?.atmosphere).distinct()
            return MatchContext(
                location = keyPoints?.location ?: profile?.location,
                sunlight = keyPoints?.sunlight ?: profile?.sunlight,
                styles = styles,
                maintenance = keyPoints?.maintenance ?: profile?.maintenance,
                size = keyPoints?.size ?: profile?.size?.takeIf { it != "custom" },
                traits = keyPoints?.plantTraits.orEmpty().map { it.trim().lowercase() }.toSet(),
            )
        }
    }
}

data class ScoredPlant(val plant: PlantRecord, val matchPercent: Int)

/**
 * Content-based recommender: setiap tanaman diberi skor 0..99 berdasarkan
 * kecocokan atribut dataset dengan [MatchContext]. Tidak perlu training.
 * Bobot bisa disetel di [Weights].
 */
object PlantRecommender {

    object Weights {
        const val SUNLIGHT = 30.0
        const val PLACEMENT = 20.0
        const val STYLE = 20.0
        const val MAINTENANCE = 15.0
        const val TRAITS = 10.0
        const val SIZE = 5.0
    }

    private val lightOrder = listOf("full_sun", "partial_shade", "full_shade")
    private val careOrder = listOf("low", "medium", "high")

    fun rank(plants: List<PlantRecord>, ctx: MatchContext, category: String? = null): List<ScoredPlant> =
        plants.asSequence()
            .filter { category == null || category == "all" || it.category == category }
            // Filter keras: tanaman outdoor tidak direkomendasikan untuk taman indoor (dan sebaliknya).
            .filter { ctx.location == null || it.placement == "both" || it.placement == ctx.location }
            .map { ScoredPlant(it, score(it, ctx)) }
            .sortedWith(compareByDescending<ScoredPlant> { it.matchPercent }.thenBy { it.plant.name })
            .toList()

    fun score(plant: PlantRecord, ctx: MatchContext): Int {
        var total = 0.0
        var max = 0.0
        fun add(weight: Double, value: Double) { total += weight * value; max += weight }

        ctx.sunlight?.let { want ->
            val value = when {
                want in plant.lightLevels -> 1.0
                plant.lightLevels.any { kotlin.math.abs(lightOrder.indexOf(it) - lightOrder.indexOf(want)) == 1 } -> 0.4
                else -> 0.0
            }
            add(Weights.SUNLIGHT, value)
        }
        ctx.location?.let { want ->
            add(Weights.PLACEMENT, if (plant.placement == want || plant.placement == "both") 1.0 else 0.0)
        }
        if (ctx.styles.isNotEmpty()) {
            val value = when {
                ctx.primaryStyle in plant.styles -> 1.0
                ctx.styles.any { it in plant.styles } -> 0.7
                else -> 0.0
            }
            add(Weights.STYLE, value)
        }
        ctx.maintenance?.let { want ->
            val diff = careOrder.indexOf(plant.maintenance) - careOrder.indexOf(want)
            add(Weights.MAINTENANCE, when { diff <= 0 -> 1.0; diff == 1 -> 0.4; else -> 0.0 })
        }
        if (ctx.traits.isNotEmpty()) {
            val haystack = plant.traits.map { it.lowercase() }.toSet()
            val hits = ctx.traits.count { t -> t in haystack || plant.name.contains(t, ignoreCase = true) }
            add(Weights.TRAITS, hits.toDouble() / ctx.traits.size)
        }
        ctx.size?.let { want -> add(Weights.SIZE, if (want in plant.suitableSizes) 1.0 else 0.0) }

        if (max == 0.0) return 70 // user belum memberi preferensi apa pun
        return (total / max * 100).roundToInt().coerceIn(0, 99)
    }

    // ---------- Label UI Bahasa Indonesia (dipakai bila kolom *_label di dataset kosong) ----------
    fun lightLabel(p: PlantRecord): String = p.lightLabel ?: when (p.lightLevels.firstOrNull()) {
        "full_sun" -> "Matahari Penuh"
        "partial_shade" -> "Teduh Sebagian"
        "full_shade" -> "Teduh Penuh"
        else -> "Semua Cahaya"
    }

    fun waterLabel(p: PlantRecord): String = p.waterLabel ?: when (p.waterNeed) {
        "low" -> "Air Sedikit"
        "high" -> "Air Rutin"
        else -> "Air Sedang"
    }

    fun careLabel(p: PlantRecord): String = p.careLabel ?: when (p.maintenance) {
        "low" -> "Mudah"
        "high" -> "Ahli"
        else -> "Sedang"
    }
}
