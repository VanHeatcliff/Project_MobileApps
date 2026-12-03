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

    /** Prompt untuk model gambar Gemini. */
    fun imagePrompt(
        description: String,
        ctx: MatchContext,
        keyPoints: KeyPoints?,
        plants: List<PlantRecord>,
        hasSourcePhoto: Boolean,
    ): String {
        val plantList = plants.take(6).joinToString(", ") { p ->
            p.scientificName?.let { "${p.name} ($it)" } ?: p.name
        }
        val place = if (ctx.location == "indoor") "indoor garden / indoor plant corner" else "outdoor home garden"
        val size = ctx.size?.let { "$it-sized " } ?: ""
        val style = ctx.primaryStyle?.let { "$it style" } ?: "harmonious style"
        val light = when (ctx.sunlight) {
            "full_sun" -> "bright full sun"
            "partial_shade" -> "soft dappled partial shade"
            "full_shade" -> "gentle full shade"
            else -> "natural daylight"
        }
        val traits = keyPoints?.plantTraits?.takeIf { it.isNotEmpty() }?.joinToString(", ")?.let { " Emphasize: $it." } ?: ""
        val intro = if (hasSourcePhoto) {
            "Redesign the garden space shown in the attached photo, keeping its layout, walls and perspective."
        } else {
            "Create a photorealistic landscape design photograph."
        }
        return """
            $intro
            A ${size}$place in $style, located in Indonesia (tropical climate), lit by $light.
            Include these plants: $plantList.$traits
            User wish: "${description.take(300)}".
            Eye-level view, natural colors, high detail, realistic materials. No text, no watermark, no people.
        """.trimIndent()
    }
}
