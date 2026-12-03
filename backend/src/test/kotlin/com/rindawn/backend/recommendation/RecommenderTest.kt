package com.rindawn.backend.recommendation

import com.rindawn.backend.common.KeyPoints
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RecommenderTest {

    private val monstera = PlantRecord(
        id = "monstera_deliciosa", name = "Monstera Deliciosa", localName = "Janda Bolong",
        scientificName = "Monstera deliciosa", category = "shrubs", description = null,
        lightLevels = listOf("partial_shade", "full_shade"), waterNeed = "moderate",
        maintenance = "low", placement = "both", styles = listOf("tropical", "modern"),
        traits = listOf("broad_leaf", "air_purifying"), suitableSizes = listOf("small", "medium"),
        priceMinIdr = 75000, priceMaxIdr = 250000, lightLabel = null, waterLabel = null,
        careLabel = null, imageUrl = null,
    )

    private val bougainvillea = PlantRecord(
        id = "bougainvillea", name = "Bougainvillea", localName = "Bunga Kertas",
        scientificName = "Bougainvillea spectabilis", category = "shrubs", description = null,
        lightLevels = listOf("full_sun"), waterNeed = "low",
        maintenance = "low", placement = "outdoor", styles = listOf("tropical", "cottage"),
        traits = listOf("flowering"), suitableSizes = listOf("medium", "large"),
        priceMinIdr = 50000, priceMaxIdr = 200000, lightLabel = null, waterLabel = null,
        careLabel = null, imageUrl = null,
    )

    @Test
    fun `indoor filter removes outdoor-only plants and ranks tropical shade match high`() {
        val ctx = MatchContext.from(
            profile = null,
            keyPoints = KeyPoints(location = "indoor", sunlight = "partial_shade", style = "tropical", maintenance = "low"),
            mood = "tropical",
        )
        val ranked = PlantRecommender.rank(listOf(monstera, bougainvillea), ctx)
        assertEquals(1, ranked.size)
        assertEquals("monstera_deliciosa", ranked.first().plant.id)
        assertTrue(ranked.first().matchPercent >= 90)
    }

    @Test
    fun `partner recommender prioritizes nursery with matching stock and closer location`() {
        val near = NurseryRecord(
            id = "near", name = "Near Nursery", city = "Bogor", province = "Jawa Barat",
            latitude = -6.59, longitude = 106.80, specialties = listOf("tropical"),
            styles = listOf("tropical"), speciesCount = 100, rating = 4.9, reviewCount = 50,
            imageUrl = null, whatsapp = null, phone = null, email = null,
        )
        val far = near.copy(id = "far", name = "Far Nursery", city = "Surabaya", latitude = -7.25, longitude = 112.75)

        val ranked = PartnerRecommender.rankNurseries(
            nurseries = listOf(far, near),
            stockByNursery = mapOf("near" to setOf("monstera_deliciosa"), "far" to emptySet()),
            designPlantIds = setOf("monstera_deliciosa"),
            styles = listOf("tropical"),
            user = UserLocation(-6.60, 106.81, "Bogor"),
        )
        assertEquals("near", ranked.first().nursery.id)
        assertEquals(1, ranked.first().matchingPlants)
    }
}
