package com.rindawn.backend.plants

import com.rindawn.backend.catalog.CatalogRepository
import com.rindawn.backend.common.ApiException
import com.rindawn.backend.common.CuratedPlantDto
import com.rindawn.backend.common.GardenProfileDto
import com.rindawn.backend.common.PlantCountsDto
import com.rindawn.backend.common.PlantDetailDto
import com.rindawn.backend.common.PlantRecommendationsDto
import com.rindawn.backend.common.PlantSellerDto
import com.rindawn.backend.common.SelectedPlantsDto
import com.rindawn.backend.common.Vocab
import com.rindawn.backend.db.DesainTersimpan
import com.rindawn.backend.db.SupabaseFunctions
import com.rindawn.backend.db.Tanaman
import com.rindawn.backend.db.UserSelectedPlants
import com.rindawn.backend.db.dbQuery
import com.rindawn.backend.garden.GardenService
import com.rindawn.backend.profile.ProfileService
import com.rindawn.backend.recommendation.MatchContext
import com.rindawn.backend.recommendation.PlantRecommender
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
    /**
     * Memanggil `rekomendasi_dari_keywords(?::jsonb)` langsung di database Supabase
     * (urutan hasil DB dipertahankan, foto list memakai `/thumb/`).
     */
    suspend fun recommendations(userId: UUID, category: String?, designId: UUID?, limit: Int): PlantRecommendationsDto {
        val cat = category?.lowercase()?.takeIf { it != "all" }
        if (cat != null && cat !in Vocab.CATEGORIES) throw ApiException.badRequest("Kategori tidak dikenal: $category")
        val profile = profiles.get(userId)
        return dbQuery {
            val design = gardens.latestDesignRowInTx(userId, designId)
            val kp = design?.get(DesainTersimpan.keywords)
            val rawCtx = MatchContext.from(profile, kp, kp?.style)
            val kwJson = gardens.buildKeywordsJson(profile, kp, kp?.style)

            val dbRows = runCatching {
                SupabaseFunctions.rekomendasiDariKeywords(kwJson, min = 5, max = limit.coerceAtLeast(20))
            }.getOrElse {
                // Jika user belum pernah isi profil atau desain, pakai default outdoor agar layar Plants tidak kosong
                SupabaseFunctions.rekomendasiDariKeywords("""{"lokasi":"outdoor","lang":"en"}""", min = 5, max = limit.coerceAtLeast(20))
            }

            val detailsMap = catalog.plantsByIds(dbRows.map { it.plantId })
            val selected = selectedIds(userId)

            val allDtos = dbRows.map { row ->
                val detail = detailsMap[row.plantId]
                val mappedCat = mapJenisToCategory(row.jenis)
                CuratedPlantDto(
                    id = row.plantId,
                    matchPercent = row.persenCocok.coerceIn(0, 99),
                    name = row.namaLokal.ifBlank { row.namaEn.orEmpty() },
                    localName = row.namaLokal,
                    scientificName = detail?.scientificName,
                    description = row.deskripsiSingkatId?.takeIf { it.isNotBlank() }
                        ?: row.deskripsiSingkatEn.orEmpty(),
                    category = mappedCat,
                    lightLabel = detail?.let(PlantRecommender::lightLabel) ?: "Teduh Sebagian",
                    waterLabel = detail?.let(PlantRecommender::waterLabel) ?: "Air Sedang",
                    careLabel = detail?.let(PlantRecommender::careLabel) ?: "Sedang",
                    imageUrl = SupabaseFunctions.toThumbUrl(row.fotoTanaman),
                    priceMinIdr = detail?.priceMinIdr,
                    priceMaxIdr = detail?.priceMaxIdr,
                    isAdded = row.plantId in selected,
                )
            }

            val visible = allDtos.filter { cat == null || it.category == cat }.take(limit)
            PlantRecommendationsDto(
                profileSummary = summary(profile, rawCtx),
                counts = PlantCountsDto(
                    all = allDtos.size,
                    trees = allDtos.count { it.category == "trees" },
                    shrubs = allDtos.count { it.category == "shrubs" },
                    groundcover = allDtos.count { it.category == "groundcover" },
                ),
                plants = visible,
            )
        }
    }

    /** Detail satu tanaman: membaca tabel `tanaman` dengan URL foto penuh (`/foto/`). */
    suspend fun detail(userId: UUID, plantId: String): CuratedPlantDto = dbQuery {
        val plant = catalog.plantsByIds(listOf(plantId))[plantId]
            ?: throw ApiException.notFound("Tanaman tidak ditemukan.", "PLANT_NOT_FOUND")
        CuratedPlantDto(
            id = plant.id,
            matchPercent = 95,
            name = plant.name,
            localName = plant.localName,
            scientificName = plant.scientificName,
            description = plant.description.orEmpty(),
            category = plant.category,
            lightLabel = PlantRecommender.lightLabel(plant),
            waterLabel = PlantRecommender.waterLabel(plant),
            careLabel = PlantRecommender.careLabel(plant),
            imageUrl = plant.imageUrl, // foto penuh (/foto/), bukan /thumb/
            priceMinIdr = plant.priceMinIdr,
            priceMaxIdr = plant.priceMaxIdr,
            isAdded = plantId in selectedIds(userId),
        )
    }

    /** Detail lengkap satu tanaman (prioritas Bahasa Indonesia) + daftar penjual dari `daftar_penjual(plant_id)`. */
    suspend fun fullDetail(userId: UUID, plantId: String): PlantDetailDto = dbQuery {
        val row = Tanaman.selectAll().where { Tanaman.plantId eq plantId }.singleOrNull()
            ?: throw ApiException.notFound("Tanaman tidak ditemukan.", "PLANT_NOT_FOUND")
        val cat = mapJenisToCategory(row[Tanaman.jenis])
        val catLabel = when (cat) {
            "trees" -> "Pohon"
            "groundcover" -> "Penutup Tanah"
            else -> "Semak & Bunga"
        }
        val lightLabel = when (row[Tanaman.cahaya].firstOrNull()?.lowercase()) {
            "full_sun" -> "Matahari Penuh"
            "partial_shade" -> "Teduh Sebagian"
            "full_shade" -> "Teduh Penuh"
            else -> "Semua Cahaya"
        }
        val waterLabel = when (row[Tanaman.kebutuhanAir]?.lowercase()) {
            "low" -> "Air Sedikit"
            "high" -> "Air Rutin"
            else -> "Air Sedang"
        }
        val careLabel = when (row[Tanaman.tingkatPerawatan]?.lowercase()) {
            "low" -> "Mudah"
            "high" -> "Ahli"
            else -> "Sedang"
        }
        val climateLabel = when (row[Tanaman.iklim]?.lowercase()) {
            "lowland" -> "Dataran Rendah"
            "highland" -> "Dataran Tinggi"
            "all" -> "Semua Iklim"
            else -> null
        }
        val growthLabel = when (row[Tanaman.kecepatanTumbuh]?.lowercase()) {
            "slow" -> "Lambat"
            "fast" -> "Cepat"
            "medium" -> "Sedang"
            else -> null
        }
        val rawSafety = row[Tanaman.peringatanKeamanan].orEmpty().map { it.lowercase() }
        val isSafe = rawSafety.isEmpty() || rawSafety.all { it == "safe" }
        val safetyLabels = rawSafety.filter { it != "safe" }.map {
            when (it) {
                "toxic_for_children" -> "Hati-hati untuk anak-anak"
                "toxic_for_pets" -> "Beracun bagi hewan peliharaan"
                "irritant_sap" -> "Getah dapat menyebabkan iritasi"
                "thorny" -> "Memiliki duri"
                else -> it.replace('_', ' ').replaceFirstChar { c -> c.uppercase() }
            }
        }
        val mediaLabels = row[Tanaman.mediaTanam].orEmpty().map {
            when (it.lowercase()) {
                "garden_loam" -> "Tanah Kebun Gembur"
                "well_draining" -> "Media Porous / Drainase Baik"
                "sandy" -> "Berpasir"
                "peat_moss" -> "Gambut / Sekam"
                "hydroponic" -> "Hidroponik / Air"
                else -> it.replace('_', ' ').replaceFirstChar { c -> c.uppercase() }
            }
        }
        val resilienceLabels = row[Tanaman.ketahanan].orEmpty().map {
            when (it.lowercase()) {
                "heat_tolerant" -> "Tahan Panas"
                "rain_tolerant" -> "Tahan Hujan"
                "wind_tolerant" -> "Tahan Angin"
                "shade_tolerant" -> "Tahan Teduh"
                "drought_tolerant" -> "Tahan Kering"
                else -> it.replace('_', ' ').replaceFirstChar { c -> c.uppercase() }
            }
        }
        val sellers = runCatching { SupabaseFunctions.daftarPenjual(plantId, 6) }.getOrDefault(emptyList())

        PlantDetailDto(
            id = row[Tanaman.plantId],
            name = row[Tanaman.namaLokal].ifBlank { row[Tanaman.namaEn].orEmpty() },
            englishName = row[Tanaman.namaEn]?.takeIf { it.isNotBlank() },
            scientificName = row[Tanaman.namaIlmiah]?.takeIf { it.isNotBlank() },
            category = cat,
            categoryLabel = catLabel,
            description = row[Tanaman.deskripsiSingkatId]?.takeIf { it.isNotBlank() }
                ?: row[Tanaman.deskripsiSingkatEn].orEmpty(),
            careGuide = row[Tanaman.caraRawatId]?.takeIf { it.isNotBlank() }
                ?: row[Tanaman.caraRawatEn],
            lightLabel = lightLabel,
            waterLabel = waterLabel,
            careLabel = careLabel,
            climateLabel = climateLabel,
            growthSpeedLabel = growthLabel,
            matureHeightCm = row[Tanaman.tinggiDewasaCm],
            canopyWidthCm = row[Tanaman.lebarTajukCm],
            spacingCm = row[Tanaman.jarakTanamCm],
            plantingMedia = mediaLabels,
            resilience = resilienceLabels,
            safetyWarnings = safetyLabels,
            isSafe = isSafe,
            priceMinIdr = row[Tanaman.hargaMinimalRp],
            priceMaxIdr = row[Tanaman.hargaMaksimalRp],
            imageUrl = row[Tanaman.fotoTanaman]?.takeIf { it.isNotBlank() }, // foto penuh (/foto/)
            isAdded = plantId in selectedIds(userId),
            sellers = sellers,
        )
    }

    /** Penjual untuk satu tanaman menggunakan fungsi DB `daftar_penjual(plant_id)`. */
    suspend fun sellers(plantId: String, limit: Int = 10): List<PlantSellerDto> = dbQuery {
        SupabaseFunctions.daftarPenjual(plantId, limit)
    }

    suspend fun selected(userId: UUID) = dbQuery { SelectedPlantsDto(selectedIds(userId).toList()) }

    suspend fun add(userId: UUID, plantId: String) = dbQuery {
        val exists = Tanaman.selectAll().where { Tanaman.plantId eq plantId }.any()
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

    private fun mapJenisToCategory(jenis: String?): String = when (jenis?.lowercase()) {
        "tree" -> "trees"
        "ground_cover", "grass", "succulent" -> "groundcover"
        else -> "shrubs"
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
}
