package com.rindawn.backend.plants

import com.rindawn.backend.catalog.CatalogRepository
import com.rindawn.backend.common.ApiException
import com.rindawn.backend.common.CuratedPlantDto
import com.rindawn.backend.common.GardenProfileDto
import com.rindawn.backend.common.PlantCountsDto
import com.rindawn.backend.common.PlantRecommendationsDto
import com.rindawn.backend.common.SelectedPlantsDto
import com.rindawn.backend.common.Vocab
import com.rindawn.backend.db.GardenDesigns
import com.rindawn.backend.db.Plants
import com.rindawn.backend.db.UserSelectedPlants
import com.rindawn.backend.db.dbQuery
import com.rindawn.backend.garden.GardenService
import com.rindawn.backend.profile.ProfileService
import com.rindawn.backend.recommendation.MatchContext
import com.rindawn.backend.recommendation.PlantRecommender
import com.rindawn.backend.recommendation.ScoredPlant
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import org.jetbrains.exposed.sql.and
import org.jetbrains.exposed.sql.deleteWhere
import org.jetbrains.exposed.sql.insertIgnore
import org.jetbrains.exposed.sql.selectAll
import java.time.Instant
import java.util.UUID

class PlantService(
    private val catalog: CatalogRepository,
    private val profiles: ProfileService,
    private val gardens: GardenService,
) {
    suspend fun recommendations(userId: UUID, category: String?, designId: UUID?, limit: Int): PlantRecommendationsDto {
        val cat = category?.lowercase()?.takeIf { it != "all" }
        if (cat != null && cat !in Vocab.CATEGORIES) throw ApiException.badRequest("Kategori tidak dikenal: $category")
        val profile = profiles.get(userId)
        return dbQuery {
            val design = gardens.latestDesignRowInTx(userId, designId)
            val ctx = MatchContext.from(profile, design?.get(GardenDesigns.keyPoints), design?.get(GardenDesigns.mood))
            val rankedAll = PlantRecommender.rank(catalog.activePlants(), ctx)
            val selected = selectedIds(userId)
            val visible = rankedAll.filter { cat == null || it.plant.category == cat }.take(limit)
            PlantRecommendationsDto(
                profileSummary = summary(profile, ctx),
                counts = PlantCountsDto(
                    all = rankedAll.size,
                    trees = rankedAll.count { it.plant.category == "trees" },
                    shrubs = rankedAll.count { it.plant.category == "shrubs" },
                    groundcover = rankedAll.count { it.plant.category == "groundcover" },
                ),
                plants = visible.map { it.toDto(it.plant.id in selected) },
            )
        }
    }

    suspend fun detail(userId: UUID, plantId: String): CuratedPlantDto {
        val profile = profiles.get(userId)
        return dbQuery {
            val plant = catalog.plantsByIds(listOf(plantId))[plantId]
                ?: throw ApiException.notFound("Tanaman tidak ditemukan.", "PLANT_NOT_FOUND")
            val design = gardens.latestDesignRowInTx(userId, null)
            val ctx = MatchContext.from(profile, design?.get(GardenDesigns.keyPoints), design?.get(GardenDesigns.mood))
            ScoredPlant(plant, PlantRecommender.score(plant, ctx)).toDto(plantId in selectedIds(userId))
        }
    }

    suspend fun selected(userId: UUID) = dbQuery { SelectedPlantsDto(selectedIds(userId).toList()) }

    suspend fun add(userId: UUID, plantId: String) = dbQuery {
        val exists = Plants.selectAll().where { Plants.id eq plantId }.any()
        if (!exists) throw ApiException.notFound("Tanaman tidak ditemukan.", "PLANT_NOT_FOUND")
        UserSelectedPlants.insertIgnore {
            it[UserSelectedPlants.userId] = userId
            it[UserSelectedPlants.plantId] = plantId
            it[addedAt] = Instant.now()
        }
        SelectedPlantsDto(selectedIds(userId).toList())
    }

    suspend fun remove(userId: UUID, plantId: String) = dbQuery {
        UserSelectedPlants.deleteWhere { (UserSelectedPlants.userId eq userId) and (UserSelectedPlants.plantId eq plantId) }
        SelectedPlantsDto(selectedIds(userId).toList())
    }

    private fun selectedIds(userId: UUID): Set<String> =
        UserSelectedPlants.selectAll().where { UserSelectedPlants.userId eq userId }
            .map { it[UserSelectedPlants.plantId] }.toSet()

    private fun summary(profile: GardenProfileDto?, ctx: MatchContext): String {
        val parts = listOfNotNull(
            ctx.location?.replaceFirstChar { it.uppercase() },
            ctx.sunlight?.replace('_', ' ')?.replaceFirstChar { it.uppercase() },
            ctx.primaryStyle?.replaceFirstChar { it.uppercase() },
            ctx.maintenance?.let { "$it care" }?.replaceFirstChar { it.uppercase() },
            profile?.city,
        )
        return if (parts.isEmpty()) "Complete your garden profile for sharper matches" else parts.joinToString(" • ")
    }

    private fun ScoredPlant.toDto(isAdded: Boolean) = CuratedPlantDto(
        id = plant.id,
        matchPercent = matchPercent,
        name = plant.name,
        localName = plant.localName,
        scientificName = plant.scientificName,
        description = plant.description.orEmpty(),
        category = plant.category,
        lightLabel = PlantRecommender.lightLabel(plant),
        waterLabel = PlantRecommender.waterLabel(plant),
        careLabel = PlantRecommender.careLabel(plant),
        imageUrl = plant.imageUrl,
        priceMinIdr = plant.priceMinIdr,
        priceMaxIdr = plant.priceMaxIdr,
        isAdded = isAdded,
    )
}
