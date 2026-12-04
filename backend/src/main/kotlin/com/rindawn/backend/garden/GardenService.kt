package com.rindawn.backend.garden

import com.rindawn.backend.catalog.CatalogRepository
import com.rindawn.backend.common.ApiException
import com.rindawn.backend.common.DesignPlantDto
import com.rindawn.backend.common.DesignTagsDto
import com.rindawn.backend.common.GardenDesignDto
import com.rindawn.backend.common.GenerateGardenRequest
import com.rindawn.backend.common.KeyPoints
import com.rindawn.backend.common.QuotaDto
import com.rindawn.backend.common.SaveStateDto
import com.rindawn.backend.common.Vocab
import com.rindawn.backend.db.GardenDesignPlants
import com.rindawn.backend.db.GardenDesigns
import com.rindawn.backend.db.dbQuery
import com.rindawn.backend.image.ImageGenerator
import com.rindawn.backend.profile.ProfileService
import com.rindawn.backend.profile.toSnapshot
import com.rindawn.backend.quota.QuotaService
import com.rindawn.backend.recommendation.DesignComposer
import com.rindawn.backend.recommendation.MatchContext
import com.rindawn.backend.recommendation.PlantRecommender
import com.rindawn.backend.recommendation.ScoredPlant
import com.rindawn.backend.storage.FileStorage
import org.jetbrains.exposed.sql.ResultRow
import org.jetbrains.exposed.sql.SortOrder
import org.jetbrains.exposed.sql.and
import org.jetbrains.exposed.sql.insert
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.update
import java.time.Instant
import java.util.Base64
import java.util.UUID

class GardenService(
    private val catalog: CatalogRepository,
    private val profiles: ProfileService,
    private val quota: QuotaService,
    private val imageGenerator: ImageGenerator,
    private val storage: FileStorage,
) {
    companion object {
        const val DESCRIPTION_MAX = 300
        const val PLANTS_PER_DESIGN = 5
        private const val MAX_IMAGE_BYTES = 4 * 1024 * 1024
    }

    suspend fun generate(userId: UUID, req: GenerateGardenRequest): GardenDesignDto {
        // ---- 1. Validasi input ----
        val mood = req.mood?.lowercase()?.takeIf { it.isNotBlank() }
        if (mood != null && mood !in Vocab.MOODS) throw ApiException.badRequest("Mood tidak dikenal: $mood")
        var description = req.description?.trim().orEmpty()
        if (description.length > DESCRIPTION_MAX) throw ApiException.badRequest("Deskripsi maksimal $DESCRIPTION_MAX karakter.")
        if (description.isBlank() && req.selectedPlantIds.isEmpty()) throw ApiException.badRequest("Deskripsi taman wajib diisi.")
        val keyPoints = req.extractedKeyPoints?.sanitized()
        val photo = req.imageBase64?.let { decodeImage(it) }

        val profile = profiles.get(userId)

        // ---- 2. Potong kuota + hitung rekomendasi (1 transaksi) ----
        val prepared = dbQuery {
            val q = quota.consumeInTransaction(userId)
            if (description.isBlank()) {
                description = GardenDesigns.selectAll().where { GardenDesigns.userId eq userId }
                    .orderBy(GardenDesigns.createdAt, SortOrder.DESC).limit(1)
                    .firstOrNull()?.get(GardenDesigns.description) ?: "A garden built from my selected plants."
            }
            val ctx = MatchContext.from(profile, keyPoints, mood)
            val ranked = PlantRecommender.rank(catalog.activePlants(), ctx)
            val picked = pickPlants(ranked, req.selectedPlantIds.toSet())
            Triple(q, ctx, picked)
        }
        val (q, ctx, picked) = prepared

        try {
            // ---- 3. Teks desain + generate foto via AI (Cloudflare / Hugging Face) ----
            val text = DesignComposer.compose(ctx, picked.map { it.plant })
            val prompt = DesignComposer.imagePrompt(description, ctx, keyPoints, picked.map { it.plant }, photo != null)
            val designId = UUID.randomUUID()
            val sourcePhotoUrl = photo?.let { storage.saveUpload(designId.toString(), it.first, it.second) }

            val image = imageGenerator.generate(prompt, photo?.first, photo?.second ?: "image/jpeg")
            val heroUrl = image?.let { storage.saveGenerated(designId.toString(), it.bytes, it.mimeType) }
            val imageStatus = when {
                image != null -> "generated"
                !imageGenerator.isEnabled -> "skipped"
                else -> "failed"
            }

            // ---- 4. Simpan ----
            dbQuery {
                GardenDesigns.insert {
                    it[id] = designId
                    it[GardenDesigns.userId] = userId
                    it[GardenDesigns.description] = description
                    it[GardenDesigns.mood] = mood
                    it[GardenDesigns.keyPoints] = keyPoints
                    it[profileSnapshot] = profile.toSnapshot()
                    it[title] = text.title
                    it[subtitle] = text.subtitle
                    it[styleTag] = text.styleTag
                    it[lightTag] = text.lightTag
                    it[maintenanceTag] = text.maintenanceTag
                    it[heroImageUrl] = heroUrl
                    it[imagePrompt] = prompt
                    it[GardenDesigns.imageStatus] = imageStatus
                    it[GardenDesigns.sourcePhotoUrl] = sourcePhotoUrl
                    it[isSaved] = false
                    it[createdAt] = Instant.now()
                }
                picked.forEachIndexed { index, sp ->
                    GardenDesignPlants.insert {
                        it[GardenDesignPlants.designId] = designId
                        it[plantId] = sp.plant.id
                        it[position] = (index + 1).toShort()
                        it[matchPercent] = sp.matchPercent.toShort()
                    }
                }
            }
            return get(userId, designId, q)
        } catch (e: Exception) {
            quota.refund(userId) // jangan bebankan token bila proses gagal
            throw e
        }
    }

    suspend fun latest(userId: UUID): GardenDesignDto? {
        val id = dbQuery {
            GardenDesigns.selectAll().where { GardenDesigns.userId eq userId }
                .orderBy(GardenDesigns.createdAt, SortOrder.DESC).limit(1)
                .firstOrNull()?.get(GardenDesigns.id)
        } ?: return null
        return get(userId, id)
    }

    suspend fun saved(userId: UUID): List<GardenDesignDto> {
        val ids = dbQuery {
            GardenDesigns.selectAll().where { (GardenDesigns.userId eq userId) and (GardenDesigns.isSaved eq true) }
                .orderBy(GardenDesigns.savedAt, SortOrder.DESC).map { it[GardenDesigns.id] }
        }
        val q = quota.get(userId)
        return ids.map { get(userId, it, q) }
    }

    suspend fun get(userId: UUID, designId: UUID, knownQuota: QuotaDto? = null): GardenDesignDto {
        val q = knownQuota ?: quota.get(userId)
        return dbQuery {
            val row = findOwned(userId, designId)
            val links = GardenDesignPlants.selectAll().where { GardenDesignPlants.designId eq designId }
                .orderBy(GardenDesignPlants.position).toList()
            val plants = catalog.plantsByIds(links.map { it[GardenDesignPlants.plantId] })
            row.toDto(
                plants = links.mapNotNull { link ->
                    val p = plants[link[GardenDesignPlants.plantId]] ?: return@mapNotNull null
                    DesignPlantDto(
                        id = p.id,
                        order = link[GardenDesignPlants.position].toString().padStart(2, '0'),
                        name = p.name,
                        description = p.description.orEmpty(),
                        lightLabel = PlantRecommender.lightLabel(p),
                        waterLabel = PlantRecommender.waterLabel(p),
                        imageUrl = p.imageUrl,
                        matchPercent = link[GardenDesignPlants.matchPercent].toInt(),
                    )
                },
                quota = q,
            )
        }
    }

    suspend fun setSaved(userId: UUID, designId: UUID, saved: Boolean): SaveStateDto = dbQuery {
        findOwned(userId, designId)
        GardenDesigns.update({ GardenDesigns.id eq designId }) {
            it[isSaved] = saved
            it[savedAt] = if (saved) Instant.now() else null
        }
        SaveStateDto(designId.toString(), saved)
    }

    /** Desain terbaru milik user (dipakai modul plants & partners). */
    fun latestDesignRowInTx(userId: UUID, designId: UUID?): ResultRow? =
        if (designId != null) {
            GardenDesigns.selectAll().where { (GardenDesigns.id eq designId) and (GardenDesigns.userId eq userId) }.singleOrNull()
        } else {
            GardenDesigns.selectAll().where { GardenDesigns.userId eq userId }
                .orderBy(GardenDesigns.createdAt, SortOrder.DESC).limit(1).firstOrNull()
        }

    // ---------------------------------------------------------------------

    /** Pilih tanaman: yang dipilih user dulu, lalu variasi kategori (pohon, semak, penutup tanah), lalu skor tertinggi. */
    private fun pickPlants(ranked: List<ScoredPlant>, selected: Set<String>): List<ScoredPlant> {
        val result = LinkedHashMap<String, ScoredPlant>()
        ranked.filter { it.plant.id in selected }.forEach { result[it.plant.id] = it }
        if (result.size < PLANTS_PER_DESIGN) {
            Vocab.CATEGORIES.forEach { cat ->
                if (result.values.none { it.plant.category == cat }) {
                    ranked.firstOrNull { it.plant.category == cat && it.plant.id !in result }?.let { result[it.plant.id] = it }
                }
            }
        }
        ranked.asSequence().filter { it.plant.id !in result }
            .take((PLANTS_PER_DESIGN - result.size).coerceAtLeast(0))
            .forEach { result[it.plant.id] = it }
        return result.values.sortedByDescending { it.matchPercent }
    }

    private fun findOwned(userId: UUID, designId: UUID): ResultRow =
        GardenDesigns.selectAll().where { (GardenDesigns.id eq designId) and (GardenDesigns.userId eq userId) }
            .singleOrNull() ?: throw ApiException.notFound("Desain taman tidak ditemukan.", "DESIGN_NOT_FOUND")

    private fun decodeImage(base64: String): Pair<ByteArray, String> {
        val clean = base64.substringAfter("base64,", base64).trim()
        val bytes = runCatching { Base64.getDecoder().decode(clean) }
            .getOrElse { throw ApiException.badRequest("imageBase64 tidak valid.") }
        if (bytes.size > MAX_IMAGE_BYTES) throw ApiException.badRequest("Ukuran foto maksimal 4 MB.")
        val mime = when {
            bytes.size > 3 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte() -> "image/jpeg"
            bytes.size > 3 && bytes[0] == 0x89.toByte() && bytes[1] == 0x50.toByte() -> "image/png"
            else -> throw ApiException.badRequest("Foto harus berformat JPEG atau PNG.")
        }
        return bytes to mime
    }

    private fun KeyPoints.sanitized() = KeyPoints(
        location = location?.takeIf { it in Vocab.LOCATIONS },
        sunlight = sunlight?.takeIf { it in Vocab.SUNLIGHT },
        style = style?.takeIf { it in Vocab.STYLES },
        maintenance = maintenance?.takeIf { it in Vocab.MAINTENANCE },
        size = size?.takeIf { it in setOf("small", "medium", "large") },
        plantTraits = plantTraits.map { it.trim().lowercase() }.filter { it.isNotBlank() }.distinct().take(15),
        confidence = confidence,
        source = source,
    )

    private fun ResultRow.toDto(plants: List<DesignPlantDto>, quota: QuotaDto) = GardenDesignDto(
        designId = this[GardenDesigns.id].toString(),
        title = this[GardenDesigns.title],
        subtitle = this[GardenDesigns.subtitle],
        heroImageUrl = this[GardenDesigns.heroImageUrl],
        imageStatus = this[GardenDesigns.imageStatus],
        tags = DesignTagsDto(
            style = this[GardenDesigns.styleTag].orEmpty(),
            light = this[GardenDesigns.lightTag].orEmpty(),
            maintenance = this[GardenDesigns.maintenanceTag].orEmpty(),
        ),
        plants = plants,
        isSaved = this[GardenDesigns.isSaved],
        createdAt = this[GardenDesigns.createdAt].toString(),
        quotaRemaining = quota.quotaRemaining,
        quotaTotal = quota.quotaTotal,
    )
}
