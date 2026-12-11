package com.rindawn.backend.partners

import com.rindawn.backend.catalog.CatalogRepository
import com.rindawn.backend.common.ApiException
import com.rindawn.backend.common.ContactPartnerRequest
import com.rindawn.backend.common.ContactPartnerResponse
import com.rindawn.backend.common.ContractorDto
import com.rindawn.backend.common.PartnerDetailDto
import com.rindawn.backend.common.PartnerRecommendationsDto
import com.rindawn.backend.common.SupplierDto
import com.rindawn.backend.common.SupplierProfileSummaryDto
import com.rindawn.backend.db.DesainTersimpan
import com.rindawn.backend.db.KlikKontak
import com.rindawn.backend.db.Kontraktor
import com.rindawn.backend.db.Penjual
import com.rindawn.backend.db.PenjualRingkasan
import com.rindawn.backend.db.SupabaseFunctions
import com.rindawn.backend.db.dbQuery
import com.rindawn.backend.garden.GardenService
import com.rindawn.backend.profile.ProfileService
import com.rindawn.backend.recommendation.MatchContext
import org.jetbrains.exposed.sql.insert
import org.jetbrains.exposed.sql.selectAll
import java.net.URLEncoder
import java.time.Instant
import java.util.Locale
import java.util.UUID

class PartnerService(
    private val catalog: CatalogRepository,
    private val profiles: ProfileService,
    private val gardens: GardenService,
) {
    /**
     * Memanggil fungsi DB `penjual_untuk_rekomendasi(plant_ids)` dan `kontraktor_untuk_rekomendasi(atmosfer, ukuran)`.
     * Urutan hasil DB dipertahankan apa adanya (mitra paid dengan "Recommended by us" otomatis di atas).
     */
    suspend fun recommendations(
        userId: UUID,
        designId: UUID?,
        @Suppress("UNUSED_PARAMETER") lat: Double?,
        @Suppress("UNUSED_PARAMETER") lng: Double?,
        @Suppress("UNUSED_PARAMETER") city: String?,
        limit: Int,
    ): PartnerRecommendationsDto {
        val profile = profiles.get(userId)
        return dbQuery {
            val design = gardens.latestDesignRowInTx(userId, designId)
            val kp = design?.get(DesainTersimpan.keywords)
            val rawCtx = MatchContext.from(profile, kp, kp?.style)
            val styleMap = catalog.styleToAtmospheres()
            val atmosfer = rawCtx.styles.flatMap { s -> styleMap[s.lowercase()] ?: listOf(s.lowercase()) }.distinct()
            val ukuran = rawCtx.size?.takeIf { it in setOf("small", "medium", "large") }
            val designPlantIds = design?.get(DesainTersimpan.plantIds).orEmpty()

            val dbSellers = SupabaseFunctions.penjualUntukRekomendasi(designPlantIds, limit)
            val suppliers = dbSellers.map { s ->
                val badge = when {
                    !s.labelTampil.isNullOrBlank() -> s.labelTampil
                    s.jumlahTanamanCocok > 0 -> "${s.jumlahTanamanCocok} of your plants in stock"
                    s.stokHabis -> "Pre-order available"
                    else -> "Local plant supplier"
                }
                SupplierDto(
                    id = s.penjualId,
                    name = s.namaPenjual,
                    stockBadge = badge,
                    rating = s.ratingGoogle?.let { "%.1f".format(Locale.US, it) } ?: "-",
                    subtitle = listOfNotNull(
                        s.kota,
                        if (s.jumlahTanamanCocok > 0) "${s.jumlahTanamanCocok} matching plants" else null,
                    ).joinToString(" • ").ifBlank { "Local nursery" },
                    imageUrl = s.fotoSampulUrl,
                    matchingPlantCount = s.jumlahTanamanCocok,
                    distanceKm = null,
                    matchPercent = if (s.statusMitra == "paid") 99 else 90,
                )
            }

            val dbContractors = SupabaseFunctions.kontraktorUntukRekomendasi(atmosfer, ukuran, limit)
            val contractors = dbContractors.map { c ->
                val extra = catalog.contractorRow(c.kontraktorId)
                val desc = extra?.get(Kontraktor.deskripsiSingkat)
                    ?: c.layanan.joinToString(", ").replaceFirstChar { it.uppercase() }
                ContractorDto(
                    id = c.kontraktorId,
                    name = c.namaKontraktor,
                    location = c.kota.orEmpty(),
                    description = desc,
                    rating = c.ratingGoogle?.let { "%.1f".format(Locale.US, it) } ?: "-",
                    reviewCount = extra?.get(Kontraktor.jumlahUlasan) ?: 0,
                    imageUrl = c.fotoSampulUrl,
                    services = c.layanan,
                    budgetRange = formatTarif(c.tarifMulaiRp, c.satuanTarif),
                    distanceKm = null,
                    matchPercent = if (c.statusMitra == "paid") 99 else if (c.cocok) 95 else 85,
                )
            }

            PartnerRecommendationsDto(contractors.size + suppliers.size, contractors, suppliers)
        }
    }

    /** Profil ringkas penyedia tanaman langsung dari tabel/view `penjual_ringkasan`. */
    suspend fun supplierSummary(id: String): SupplierProfileSummaryDto = dbQuery {
        val r = PenjualRingkasan.selectAll()
            .where { PenjualRingkasan.penjualId eq id }
            .singleOrNull()
            ?: throw ApiException.notFound("Profil penyedia tanaman tidak ditemukan.")
        SupplierProfileSummaryDto(
            id = r[PenjualRingkasan.penjualId],
            name = r[PenjualRingkasan.namaPenjual],
            city = r[PenjualRingkasan.kota].orEmpty(),
            address = r[PenjualRingkasan.alamatSingkat],
            description = r[PenjualRingkasan.deskripsiSingkat],
            imageUrl = r[PenjualRingkasan.fotoSampulUrl]?.takeIf { it.isNotBlank() },
            rating = r[PenjualRingkasan.ratingGoogle]?.toDouble()?.let { "%.1f".format(Locale.US, it) } ?: "-",
            reviewCount = r[PenjualRingkasan.jumlahUlasan] ?: 0,
            statusMitra = r[PenjualRingkasan.statusMitra] ?: "free",
            labelTampil = r[PenjualRingkasan.labelTampil],
            whatsapp = r[PenjualRingkasan.kontakWa],
            speciesCount = r[PenjualRingkasan.jumlahSpesies],
        )
    }

    suspend fun detail(type: String, id: String): PartnerDetailDto = dbQuery {
        when (type) {
            "contractor", "kontraktor" -> {
                val r = catalog.contractorRow(id) ?: throw ApiException.notFound("Kontraktor tidak ditemukan.")
                PartnerDetailDto(
                    id = id, type = "contractor", name = r[Kontraktor.namaKontraktor],
                    description = r[Kontraktor.deskripsiSingkat],
                    city = r[Kontraktor.kota] ?: r[Kontraktor.areaLayanan].orEmpty(),
                    province = null, address = r[Kontraktor.areaLayanan],
                    phone = r[Kontraktor.telepon], whatsapp = r[Kontraktor.kontakWa],
                    email = null, instagram = null, website = r[Kontraktor.website] ?: r[Kontraktor.portofolioUrl],
                    rating = r[Kontraktor.ratingGoogle]?.toPlainString() ?: "-",
                    reviewCount = r[Kontraktor.jumlahUlasan] ?: 0,
                    imageUrl = r[Kontraktor.fotoSampulUrl]?.takeIf { it.isNotBlank() } ?: r[Kontraktor.logoUrl],
                    tags = r[Kontraktor.layanan].orEmpty() + r[Kontraktor.atmosferKeahlian].orEmpty(),
                )
            }
            "nursery", "penjual" -> {
                val r = catalog.nurseryRow(id) ?: throw ApiException.notFound("Toko tanaman tidak ditemukan.")
                PartnerDetailDto(
                    id = id, type = "nursery", name = r[Penjual.namaPenjual],
                    description = r[Penjual.deskripsiSingkat],
                    city = r[Penjual.kota].orEmpty(),
                    province = null, address = r[Penjual.alamatSingkat],
                    phone = r[Penjual.telepon], whatsapp = r[Penjual.kontakWa],
                    email = null, instagram = null, website = r[Penjual.linkHalamanToko] ?: r[Penjual.linkMarketplace],
                    rating = r[Penjual.ratingGoogle]?.toPlainString() ?: "-",
                    reviewCount = r[Penjual.jumlahUlasan] ?: 0,
                    imageUrl = r[Penjual.fotoSampulUrl]?.takeIf { it.isNotBlank() } ?: r[Penjual.logoUrl],
                    tags = listOfNotNull(r[Penjual.kategoriGoogle], r[Penjual.labelTampil]),
                )
            }
            else -> throw ApiException.badRequest("Tipe partner harus 'contractor' atau 'nursery'.")
        }
    }

    /** Catat setiap klik WhatsApp ke tabel `klik_kontak` (untuk hitungan komisi/referral). */
    suspend fun contact(userId: UUID, type: String, id: String, req: ContactPartnerRequest): ContactPartnerResponse {
        val isContractor = type == "contractor" || type == "kontraktor"
        val isNursery = type == "nursery" || type == "penjual"
        if (!isContractor && !isNursery) throw ApiException.badRequest("Tipe partner harus 'contractor' atau 'nursery'.")

        val detail = detail(type, id)
        val asalKlik = req.asalKlik?.takeIf { it in setOf("hasil_desain", "detail_tanaman", "menu_partner") } ?: "menu_partner"
        val message = req.message?.take(500)
            ?: "Halo ${detail.name}, saya menemukan Anda melalui aplikasi Rindawn dan ingin berkonsultasi tentang desain taman saya."

        val (leadId, presetLink) = dbQuery {
            val referral = if (isContractor) {
                catalog.contractorRow(id)?.get(Kontraktor.kodeReferral)
            } else {
                catalog.nurseryRow(id)?.get(Penjual.kodeReferral)
            }
            val preset = if (isContractor) catalog.contractorRow(id)?.get(Kontraktor.linkKontak) else null
            val insertedId = KlikKontak.insert {
                it[KlikKontak.userId] = userId
                it[jenisMitra] = if (isContractor) "kontraktor" else "penjual"
                it[mitraId] = id
                it[plantId] = if (isContractor) null else req.plantId
                it[jenisKontak] = "wa"
                it[KlikKontak.asalKlik] = asalKlik
                it[kodeReferral] = referral
                it[waktu] = Instant.now()
            }[KlikKontak.id]
            insertedId.toString() to preset
        }

        val wa = presetLink?.takeIf { it.isNotBlank() }
            ?: detail.whatsapp?.filter(Char::isDigit)?.takeIf { it.isNotBlank() }
                ?.let { "https://wa.me/$it?text=" + URLEncoder.encode(message, Charsets.UTF_8).replace("+", "%20") }
        return ContactPartnerResponse(leadId, wa, detail.phone, detail.email)
    }

    private fun formatTarif(tarif: Int?, satuan: String?): String? {
        if (tarif == null) return null
        val rp = if (tarif >= 1_000_000) "Rp ${tarif / 1_000_000} jt" else "Rp ${tarif / 1_000} rb"
        val unit = when (satuan) {
            "per_m2" -> "/m²"
            "per_proyek" -> "/proyek"
            else -> ""
        }
        return "Mulai $rp$unit"
    }
}
