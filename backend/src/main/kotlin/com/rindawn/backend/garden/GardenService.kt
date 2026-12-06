package com.rindawn.backend.garden

import com.rindawn.backend.catalog.CatalogRepository
import com.rindawn.backend.common.ApiException
import com.rindawn.backend.common.DesignPlantDto
import com.rindawn.backend.common.DesignTagsDto
import com.rindawn.backend.common.GardenDesignDto
import com.rindawn.backend.common.GardenProfileDto
import com.rindawn.backend.common.GenerateGardenRequest
import com.rindawn.backend.common.KeyPoints
import com.rindawn.backend.common.QuotaDto
import com.rindawn.backend.common.SaveStateDto
import com.rindawn.backend.common.Vocab
import com.rindawn.backend.db.DesainTersimpan
import com.rindawn.backend.db.SupabaseFunctions
import com.rindawn.backend.db.dbQuery
import com.rindawn.backend.image.ImageGenerator
import com.rindawn.backend.profile.ProfileService
import com.rindawn.backend.profile.toSnapshot
import com.rindawn.backend.quota.QuotaService
import com.rindawn.backend.recommendation.DesignComposer
import com.rindawn.backend.recommendation.MatchContext
import com.rindawn.backend.recommendation.PlantRecord
import com.rindawn.backend.recommendation.PlantRecommender
import com.rindawn.backend.storage.FileStorage
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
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
        private val M2_REGEX = Regex("(\\d+(?:[.,]\\d+)?)\\s*(?:m2|m²|meter)", RegexOption.IGNORE_CASE)
    }

    /**
     * Urutan wajib sesuai spesifikasi DB Yasmin:
     * 1. Validasi input & panggil `rekomendasi_dari_keywords(?::jsonb)` DULU
     *    (bila INPUT_KOSONG / INPUT_TIDAK_DIKENALI -> HTTP 400 dengan HINT, kuota TIDAK terpotong).
     * 2. Potong kuota `'prompt'` via `pakai_kuota(user_id, 'prompt')`.
     * 3. Potong kuota `'generate'` HANYA saat gambar benar-benar akan dibuat;
     *    bila generate gambar gagal -> panggil `kembalikan_kuota(user_id, 'generate')`.
     */
    suspend fun generate(userId: UUID, req: GenerateGardenRequest): GardenDesignDto {
        val mood = req.mood?.lowercase()?.takeIf { it.isNotBlank() }
        if (mood != null && mood !in Vocab.MOODS) throw ApiException.badRequest("Mood tidak dikenal: $mood")
        var description = req.description?.trim().orEmpty()
        if (description.length > DESCRIPTION_MAX) throw ApiException.badRequest("Deskripsi maksimal $DESCRIPTION_MAX karakter.")
        if (description.isBlank() && req.selectedPlantIds.isEmpty()) {
            throw ApiException.badRequest("Deskripsi taman wajib diisi.")
        }
        val keyPoints = req.extractedKeyPoints?.sanitized()?.copy(
            style = req.extractedKeyPoints.style ?: mood,
        )
        val photo = req.imageBase64?.let { decodeImage(it) }
        val profile = profiles.get(userId)

        // 1. Panggil fungsi DB rekomendasi_dari_keywords DULU (sebelum potong kuota!)
        val (recommended, plantsMap, ctx) = dbQuery {
            if (description.isBlank()) {
                description = DesainTersimpan.selectAll().where { DesainTersimpan.userId eq userId }
                    .orderBy(DesainTersimpan.dibuat, SortOrder.DESC).limit(1)
                    .firstOrNull()?.get(DesainTersimpan.inputTeks) ?: "A garden built from my selected plants."
            }
            val kwJson = buildKeywordsJson(profile, keyPoints, mood)
            val dbRows = SupabaseFunctions.rekomendasiDariKeywords(kwJson, min = 5, max = 15)

            // Prioritaskan tanaman yang dipilih user ('+'), sisanya ikuti urutan DB (tanpa sort ulang)
            val selectedSet = req.selectedPlantIds.toSet()
            val orderedRows = (dbRows.filter { it.plantId in selectedSet } +
                dbRows.filter { it.plantId !in selectedSet }).take(PLANTS_PER_DESIGN)

            val allIds = (orderedRows.map { it.plantId } + req.selectedPlantIds).distinct()
            val detailsMap = catalog.plantsByIds(allIds)
            val finalIds = (req.selectedPlantIds.filter { it in detailsMap } +
                orderedRows.map { it.plantId }).distinct().take(PLANTS_PER_DESIGN)
            val rowById = dbRows.associateBy { it.plantId }

            val picked = finalIds.map { id ->
                rowById[id] ?: run {
                    val p = detailsMap[id]!!
                    SupabaseFunctions.DbPlantRecommendation(
                        plantId = p.id, namaLokal = p.localName ?: p.name, namaEn = p.name,
                        jenis = p.category, peranTaman = null,
                        deskripsiSingkatEn = p.description, deskripsiSingkatId = p.description,
                        fotoTanaman = p.imageUrl, skor = 90, persenCocok = 90, cocokPenuh = true,
                    )
                }
            }
            Triple(picked, detailsMap, MatchContext.from(profile, keyPoints, mood))
        }

        // 2. Potong kuota 'prompt' setelah rekomendasi DB sukses
        var latestQuota = quota.consume(userId, "prompt")
        var consumedGenerate = false

        try {
            val plantRecords: List<PlantRecord> = recommended.mapNotNull { plantsMap[it.plantId] }
            val text = DesignComposer.compose(ctx, plantRecords)
            val prompt = DesignComposer.imagePrompt(description, ctx, keyPoints, plantRecords, photo != null)
            val designId = UUID.randomUUID()
            photo?.let { storage.saveUpload(designId.toString(), it.first, it.second) }

            // 3. Potong kuota 'generate' HANYA saat gambar benar-benar akan dibuat
            var heroUrl: String? = null
            var dbStatus = "selesai"
            if (imageGenerator.isEnabled) {
                latestQuota = quota.consume(userId, "generate")
                consumedGenerate = true
                val image = imageGenerator.generate(prompt, photo?.first, photo?.second ?: "image/jpeg")
                if (image != null) {
                    heroUrl = storage.saveGenerated(designId.toString(), image.bytes, image.mimeType)
                    dbStatus = "selesai"
                } else {
                    quota.refund(userId, "generate")
                    consumedGenerate = false
                    latestQuota = quota.get(userId)
                    dbStatus = "gagal"
                }
            }

            dbQuery {
                DesainTersimpan.insert {
                    it[id] = designId
                    it[DesainTersimpan.userId] = userId
                    it[lang] = "en"
                    it[judul] = text.title
                    it[deskripsi] = text.subtitle
                    it[tags] = listOf(text.styleTag, text.lightTag, text.maintenanceTag)
                    it[inputTeks] = description
                    it[panel] = profile.toSnapshot()
                    it[keywords] = keyPoints
                    it[plantIds] = recommended.map { r -> r.plantId }
                    it[gambarUrl] = heroUrl
                    it[status] = dbStatus
                    it[disimpan] = false
                    it[dibuat] = Instant.now()
                }
            }
            return get(userId, designId, latestQuota)
        } catch (e: Exception) {
            if (consumedGenerate) runCatching { quota.refund(userId, "generate") }
            runCatching { quota.refund(userId, "prompt") }
            throw e
        }
    }

    suspend fun latest(userId: UUID): GardenDesignDto? {
        val id = dbQuery {
            DesainTersimpan.selectAll().where { DesainTersimpan.userId eq userId }
                .orderBy(DesainTersimpan.dibuat, SortOrder.DESC).limit(1)
                .firstOrNull()?.get(DesainTersimpan.id)
        } ?: return null
        return get(userId, id)
    }

    suspend fun saved(userId: UUID): List<GardenDesignDto> {
        val ids = dbQuery {
            DesainTersimpan.selectAll().where { (DesainTersimpan.userId eq userId) and (DesainTersimpan.disimpan eq true) }
                .orderBy(DesainTersimpan.dibuat, SortOrder.DESC).map { it[DesainTersimpan.id] }
        }
        val q = quota.get(userId)
        return ids.map { get(userId, it, q) }
    }

    suspend fun get(userId: UUID, designId: UUID, knownQuota: QuotaDto? = null): GardenDesignDto {
        val q = knownQuota ?: quota.get(userId)
        return dbQuery {
            val row = findOwned(userId, designId)
            val ids = row[DesainTersimpan.plantIds].orEmpty()
            val plantsMap = catalog.plantsByIds(ids)
            val plants = ids.mapIndexedNotNull { idx, pid ->
                val p = plantsMap[pid] ?: return@mapIndexedNotNull null
                DesignPlantDto(
                    id = p.id,
                    order = (idx + 1).toString().padStart(2, '0'),
                    name = p.name,
                    description = p.description.orEmpty(),
                    lightLabel = PlantRecommender.lightLabel(p),
                    waterLabel = PlantRecommender.waterLabel(p),
                    imageUrl = SupabaseFunctions.toThumbUrl(p.imageUrl),
                    matchPercent = 95 - idx * 2,
                )
            }
            row.toDto(plants, q)
        }
    }

    suspend fun setSaved(userId: UUID, designId: UUID, saved: Boolean): SaveStateDto = dbQuery {
        findOwned(userId, designId)
        DesainTersimpan.update({ DesainTersimpan.id eq designId }) { it[disimpan] = saved }
        SaveStateDto(designId.toString(), saved)
    }

    fun latestDesignRowInTx(userId: UUID, designId: UUID?): ResultRow? =
        if (designId != null) {
            DesainTersimpan.selectAll().where { (DesainTersimpan.id eq designId) and (DesainTersimpan.userId eq userId) }.singleOrNull()
        } else {
            DesainTersimpan.selectAll().where { DesainTersimpan.userId eq userId }
                .orderBy(DesainTersimpan.dibuat, SortOrder.DESC).limit(1).firstOrNull()
        }

    /** Menyusun JSON `p_kw` sesuai kontrak `rekomendasi_dari_keywords(p_kw jsonb)`. */
    fun buildKeywordsJson(profile: GardenProfileDto?, kp: KeyPoints?, mood: String?, lang: String = "en"): String {
        val lokasi = kp?.location ?: profile?.location
        val cahaya = kp?.sunlight ?: profile?.sunlight
        val perawatan = kp?.maintenance ?: profile?.maintenance
        val ukuranM2 = kp?.ukuranM2 ?: profile?.customSizeText?.let(::parseAreaM2)
        val ukuran = kp?.size ?: profile?.size?.takeIf { it != "custom" }
        val gayaList = listOfNotNull(kp?.style, mood, profile?.atmosphere).map { it.lowercase() }.distinct()
        val amanAnak = kp?.amanAnak
        val amanHewan = kp?.amanHewan ?: kp?.plantTraits?.contains("pet_safe")?.takeIf { it }
        val iklim = kp?.iklim?.takeIf { it in Vocab.CLIMATES }

        return buildJsonObject {
            lokasi?.let { put("lokasi", it) }
            cahaya?.let { put("cahaya", it) }
            perawatan?.let { put("perawatan", it) }
            if (ukuranM2 != null && ukuranM2 > 0) {
                put("ukuran_m2", ukuranM2)
            } else if (ukuran != null) {
                put("ukuran", ukuran)
            }
            if (gayaList.isNotEmpty()) {
                put("gaya", JsonArray(gayaList.map { JsonPrimitive(it) }))
            }
            if (amanAnak == true) put("aman_anak", true)
            if (amanHewan == true) put("aman_hewan", true)
            iklim?.let { put("iklim", it) }
            put("lang", lang)
        }.toString()
    }

    // ---------------------------------------------------------------------

    private fun parseAreaM2(text: String): Double? =
        M2_REGEX.find(text)?.groupValues?.getOrNull(1)?.replace(',', '.')?.toDoubleOrNull()

    private fun findOwned(userId: UUID, designId: UUID): ResultRow =
        DesainTersimpan.selectAll().where { (DesainTersimpan.id eq designId) and (DesainTersimpan.userId eq userId) }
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
        ukuranM2 = ukuranM2?.takeIf { it > 0 },
        amanAnak = amanAnak,
        amanHewan = amanHewan,
        iklim = iklim?.takeIf { it in Vocab.CLIMATES },
        plantTraits = plantTraits.map { it.trim().lowercase() }.filter { it.isNotBlank() }.distinct().take(15),
        confidence = confidence,
        source = source,
    )

    private fun ResultRow.toDto(plants: List<DesignPlantDto>, quota: QuotaDto): GardenDesignDto {
        val tagList = this[DesainTersimpan.tags].orEmpty()
        val heroUrl = this[DesainTersimpan.gambarUrl]
        val imgStatus = when {
            !heroUrl.isNullOrBlank() -> "generated"
            this[DesainTersimpan.status] == "gagal" -> "failed"
            else -> "skipped"
        }
        return GardenDesignDto(
            designId = this[DesainTersimpan.id].toString(),
            title = this[DesainTersimpan.judul] ?: "Personal Garden Sanctuary",
            subtitle = this[DesainTersimpan.deskripsi].orEmpty(),
            heroImageUrl = heroUrl,
            imageStatus = imgStatus,
            tags = DesignTagsDto(
                style = tagList.getOrElse(0) { "Personal" },
                light = tagList.getOrElse(1) { "Mixed Light" },
                maintenance = tagList.getOrElse(2) { "Flexible Care" },
            ),
            plants = plants,
            isSaved = this[DesainTersimpan.disimpan],
            createdAt = this[DesainTersimpan.dibuat]?.toString().orEmpty(),
            quotaRemaining = quota.quotaRemaining,
            quotaTotal = quota.quotaTotal,
        )
    }
}
