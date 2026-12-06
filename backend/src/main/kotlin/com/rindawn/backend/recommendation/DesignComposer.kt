package com.rindawn.backend.recommendation

import com.rindawn.backend.common.KeyPoints

/** Menyusun judul, subjudul, tag, dan prompt gambar Gemini dari hasil rekomendasi. */
object DesignComposer {

    data class DesignText(
        val title: String,
        val subtitle: String,
        val styleTag: String,
        val lightTag: String,
        val maintenanceTag: String,
    )

    private val titles = mapOf(
        "tropical" to "Lush Tropical Retreat",
        "minimalist" to "Calm Minimalist Courtyard",
        "japanese" to "Serene Zen Sanctuary",
        "cottage" to "Blooming Cottage Haven",
        "modern" to "Modern Green Lounge",
        "elegant" to "Elegant Garden Terrace",
        "natural" to "Wild Natural Hideaway",
    )

    private val styleTags = mapOf(
        "tropical" to "Tropical",
        "minimalist" to "Minimalist",
        "japanese" to "Japanese Zen",
        "cottage" to "Cottage",
        "modern" to "Modern",
        "elegant" to "Elegant",
        "natural" to "Natural",
    )

    fun compose(ctx: MatchContext, plants: List<PlantRecord>): DesignText {
        val style = ctx.primaryStyle
        val indoor = ctx.location == "indoor"
        val baseTitle = titles[style] ?: if (indoor) "Indoor Green Sanctuary" else "Personal Garden Sanctuary"
        val title = if (indoor && style != null) baseTitle.replace("Courtyard", "Corner").replace("Terrace", "Room") else baseTitle

        val lightPhrase = when (ctx.sunlight) {
            "full_sun" -> "sun-drenched"
            "partial_shade" -> "softly dappled"
            "full_shade" -> "cool, shaded"
            else -> "balanced"
        }
        val carePhrase = when (ctx.maintenance) {
            "low" -> "effortless, low-care beauty"
            "high" -> "hands-on gardeners who love daily rituals"
            else -> "easy weekly care"
        }
        val names = plants.take(3).map { it.name }
        val plantPhrase = when (names.size) {
            0 -> "carefully curated plants"
            1 -> names[0]
            else -> names.dropLast(1).joinToString(", ") + " and " + names.last()
        }
        val place = if (indoor) "indoor space" else "garden"
        val subtitle = "A $lightPhrase $place featuring $plantPhrase, designed for $carePhrase."

        return DesignText(
            title = title,
            subtitle = subtitle,
            styleTag = styleTags[style] ?: "Personal",
            lightTag = when (ctx.sunlight) {
                "full_sun" -> "Full Sun"
                "partial_shade" -> "Part Shade"
                "full_shade" -> "Full Shade"
                else -> "Mixed Light"
            },
            maintenanceTag = when (ctx.maintenance) {
                "low" -> "Low Maintenance"
                "high" -> "High Maintenance"
                "medium" -> "Medium Maintenance"
                else -> "Flexible Care"
            },
        )
    }

    /** Prompt untuk model gambar AI (FLUX / SDXL) — ketat hanya merender tanaman yang masuk daftar Included Plants. */
    fun imagePrompt(
        description: String,
        ctx: MatchContext,
        keyPoints: KeyPoints?,
        plants: List<PlantRecord>,
        hasSourcePhoto: Boolean,
    ): String {
        val allowedPlants = plants.take(5)
        val plantList = allowedPlants.mapIndexed { idx, p ->
            val sci = p.scientificName?.takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()
            val role = when (p.category) {
                "trees" -> "tree"
                "groundcover" -> "groundcover"
                else -> "shrub"
            }
            "${idx + 1}. ${p.name}$sci [$role]"
        }.joinToString("; ")

        val place = if (ctx.location == "indoor") "indoor plant corner / indoor courtyard" else "residential outdoor home garden"
        val size = ctx.size?.let { "$it-sized " } ?: ""
        val style = ctx.primaryStyle?.let { "$it style" } ?: "clean natural style"
        val light = when (ctx.sunlight) {
            "full_sun" -> "bright natural full sunlight"
            "partial_shade" -> "soft dappled partial shade"
            "full_shade" -> "gentle full shade"
            else -> "soft natural daylight"
        }
        val intro = if (hasSourcePhoto) {
            "Photorealistic garden redesign keeping the original layout and walls."
        } else {
            "Photorealistic architectural landscape photograph."
        }
        return """
            $intro
            A ${size}$place in $style in Indonesia, lit by $light.
            STRICT PLANT LIST — populate the garden EXCLUSIVELY with ONLY these ${allowedPlants.size} exact plant species: $plantList.
            CRITICAL CONSTRAINT: Do NOT add any other plant species, no extra trees, no unmentioned flowers, no random hedges, and no background jungle foliage outside the strict plant list above.
            Fill remaining space only with clean non-plant hardscape materials (natural stone stepping path, gravel, wooden deck, ceramic planters, neat dark soil mulch, minimalist wall).
            Layout mood reference: "${description.take(160)}".
            Eye-level wide shot, realistic botanical accuracy, natural colors, crisp detail. No text, no watermark, no labels, no people.
        """.trimIndent()
    }
}
