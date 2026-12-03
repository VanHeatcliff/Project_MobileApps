package com.rindawn.backend.partners

import com.rindawn.backend.catalog.CatalogRepository
import com.rindawn.backend.common.ApiException
import com.rindawn.backend.common.ContactPartnerRequest
import com.rindawn.backend.common.ContactPartnerResponse
import com.rindawn.backend.common.ContractorDto
import com.rindawn.backend.common.PartnerDetailDto
import com.rindawn.backend.common.PartnerRecommendationsDto
import com.rindawn.backend.common.SupplierDto
import com.rindawn.backend.db.Contractors
import com.rindawn.backend.db.GardenDesignPlants
import com.rindawn.backend.db.GardenDesigns
import com.rindawn.backend.db.Nurseries
import com.rindawn.backend.db.PartnerLeads
import com.rindawn.backend.db.dbQuery
import com.rindawn.backend.garden.GardenService
import com.rindawn.backend.profile.ProfileService
import com.rindawn.backend.recommendation.MatchContext
import com.rindawn.backend.recommendation.PartnerRecommender
import com.rindawn.backend.recommendation.UserLocation
import org.jetbrains.exposed.sql.insert
import org.jetbrains.exposed.sql.selectAll
import java.net.URLEncoder
import java.time.Instant
import java.util.UUID

class PartnerService(
    private val catalog: CatalogRepository,
    private val profiles: ProfileService,
    private val gardens: GardenService,
) {
    suspend fun recommendations(
        userId: UUID,
        designId: UUID?,
        lat: Double?,
        lng: Double?,
        city: String?,
        limit: Int,
    ): PartnerRecommendationsDto {
        val profile = profiles.get(userId)
        val location = UserLocation(
            latitude = lat ?: profile?.latitude,
            longitude = lng ?: profile?.longitude,
            city = city ?: profile?.city,
        )
        return dbQuery {
            val design = gardens.latestDesignRowInTx(userId, designId)
            val ctx = MatchContext.from(profile, design?.get(GardenDesigns.keyPoints), design?.get(GardenDesigns.mood))
            val designPlantIds = design?.let { d ->
                GardenDesignPlants.selectAll().where { GardenDesignPlants.designId eq d[GardenDesigns.id] }
                    .map { it[GardenDesignPlants.plantId] }.toSet()
            }.orEmpty()

            val suppliers = PartnerRecommender.rankNurseries(
                nurseries = catalog.activeNurseries(),
                stockByNursery = catalog.stockFor(designPlantIds),
                designPlantIds = designPlantIds,
                styles = ctx.styles,
                user = location,
                limit = limit,
            ).map { s ->
                val n = s.nursery
                SupplierDto(
                    id = n.id,
                    name = n.name,
                    stockBadge = if (s.matchingPlants > 0) "${s.matchingPlants} of your plants in stock"
                    else n.speciesCount?.let { "$it+ species in stock" } ?: "Local plant supplier",
                    rating = n.rating?.let { "%.1f".format(java.util.Locale.US, it) } ?: "-",
                    subtitle = listOfNotNull(n.city, n.specialties.take(3).joinToString(", ").ifBlank { null })
                        .joinToString(" • "),
                    imageUrl = n.imageUrl,
                    matchingPlantCount = s.matchingPlants,
                    distanceKm = s.distanceKm,
                    matchPercent = s.matchPercent,
                )
            }

            val contractors = PartnerRecommender.rankContractors(catalog.activeContractors(), ctx.styles, location, limit)
                .map { s ->
                    val c = s.contractor
                    ContractorDto(
                        id = c.id,
                        name = c.name,
                        location = listOfNotNull(c.city, c.province).joinToString(", "),
                        description = c.description.orEmpty(),
                        rating = c.rating?.let { "%.1f".format(java.util.Locale.US, it) } ?: "-",
                        reviewCount = c.reviewCount,
                        imageUrl = c.imageUrl,
                        services = c.services,
                        budgetRange = budget(c.minBudgetIdr, c.maxBudgetIdr),
                        distanceKm = s.distanceKm,
                        matchPercent = s.matchPercent,
                    )
                }
            PartnerRecommendationsDto(contractors.size + suppliers.size, contractors, suppliers)
        }
    }

    suspend fun detail(type: String, id: String): PartnerDetailDto = dbQuery {
        when (type) {
            "contractor" -> {
                val r = catalog.contractorRow(id) ?: throw ApiException.notFound("Kontraktor tidak ditemukan.")
                PartnerDetailDto(
                    id = id, type = type, name = r[Contractors.name], description = r[Contractors.description],
                    city = r[Contractors.city], province = r[Contractors.province], address = r[Contractors.address],
                    phone = r[Contractors.phone], whatsapp = r[Contractors.whatsapp], email = r[Contractors.email],
                    instagram = r[Contractors.instagram], website = r[Contractors.website],
                    rating = r[Contractors.rating]?.toPlainString() ?: "-", reviewCount = r[Contractors.reviewCount],
                    imageUrl = catalog.resolveImage("contractors", r[Contractors.imageUrl]),
                    tags = r[Contractors.services] + r[Contractors.styles],
                )
            }
            "nursery" -> {
                val r = catalog.nurseryRow(id) ?: throw ApiException.notFound("Toko tanaman tidak ditemukan.")
                PartnerDetailDto(
                    id = id, type = type, name = r[Nurseries.name], description = r[Nurseries.description],
                    city = r[Nurseries.city], province = r[Nurseries.province], address = r[Nurseries.address],
                    phone = r[Nurseries.phone], whatsapp = r[Nurseries.whatsapp], email = r[Nurseries.email],
                    instagram = r[Nurseries.instagram], website = r[Nurseries.website],
                    rating = r[Nurseries.rating]?.toPlainString() ?: "-", reviewCount = r[Nurseries.reviewCount],
                    imageUrl = catalog.resolveImage("nurseries", r[Nurseries.imageUrl]),
                    tags = r[Nurseries.specialties] + r[Nurseries.styles],
                )
            }
            else -> throw ApiException.badRequest("Tipe partner harus 'contractor' atau 'nursery'.")
        }
    }

    suspend fun contact(userId: UUID, type: String, id: String, req: ContactPartnerRequest): ContactPartnerResponse {
        val detail = detail(type, id)
        val designUuid = req.designId?.let { runCatching { UUID.fromString(it) }.getOrNull() }
        val message = req.message?.take(500)
            ?: "Halo ${detail.name}, saya menemukan Anda melalui aplikasi Rindawn dan ingin berkonsultasi tentang desain taman saya."
        val leadId = dbQuery {
            PartnerLeads.insert {
                it[PartnerLeads.userId] = userId
                it[partnerType] = type
                it[partnerId] = id
                it[designId] = designUuid
                it[PartnerLeads.message] = message
                it[channel] = if (detail.whatsapp != null) "whatsapp" else "phone"
                it[createdAt] = Instant.now()
            }[PartnerLeads.id]
        }
        val wa = detail.whatsapp?.filter(Char::isDigit)?.takeIf { it.isNotBlank() }
            ?.let { "https://wa.me/$it?text=" + URLEncoder.encode(message, Charsets.UTF_8).replace("+", "%20") }
        return ContactPartnerResponse(leadId.toString(), wa, detail.phone, detail.email)
    }

    private fun budget(min: Long?, max: Long?): String? {
        fun fmt(v: Long) = if (v >= 1_000_000) "Rp ${v / 1_000_000} jt" else "Rp ${v / 1_000} rb"
        return when {
            min != null && max != null -> "${fmt(min)} – ${fmt(max)}"
            min != null -> "Mulai ${fmt(min)}"
            else -> null
        }
    }
}
