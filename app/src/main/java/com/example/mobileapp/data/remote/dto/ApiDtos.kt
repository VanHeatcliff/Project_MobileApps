package com.example.mobileapp.data.remote.dto

import kotlinx.serialization.Serializable

/**
 * Kontrak JSON 1:1 dengan Back End Ktor (`backend/.../common/Dtos.kt`).
 */

@Serializable
data class ErrorResponseDto(val code: String = "UNKNOWN", val message: String = "Terjadi kesalahan.")

// ---------- Auth ----------
@Serializable
data class LoginRequestDto(val email: String, val password: String)

@Serializable
data class RegisterRequestDto(val fullName: String, val email: String, val password: String)

@Serializable
data class GoogleLoginRequestDto(val idToken: String)

@Serializable
data class RefreshRequestDto(val refreshToken: String)

@Serializable
data class UserDto(val id: String, val email: String, val name: String, val avatarUrl: String? = null)

@Serializable
data class AuthResponseDto(
    val accessToken: String,
    val refreshToken: String,
    val expiresIn: Long,
    val user: UserDto,
    val hasGardenProfile: Boolean = false,
)

// ---------- Garden Profile ----------
@Serializable
data class GardenProfileDto(
    val location: String? = null,
    val size: String? = null,
    val customSizeText: String? = null,
    val sunlight: String? = null,
    val atmosphere: String? = null,
    val maintenance: String? = null,
    val city: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
)

// ---------- Quota ----------
@Serializable
data class QuotaDto(
    val quotaRemaining: Int,
    val quotaTotal: Int,
    val resetAt: String,
    val promptRemaining: Int = 0,
    val promptTotal: Int = 6,
    val tier: String = "free",
)

// ---------- NLP Key Points (On-Device TFLite / Rules) ----------
@Serializable
data class ExtractedKeyPointsDto(
    val location: String? = null,
    val sunlight: String? = null,
    val style: String? = null,
    val maintenance: String? = null,
    val size: String? = null,
    val ukuranM2: Double? = null,
    val amanAnak: Boolean? = null,
    val amanHewan: Boolean? = null,
    val iklim: String? = null,
    val plantTraits: List<String> = emptyList(),
    val confidence: Double? = null,
    val source: String? = null,
)

// ---------- Garden Design ----------
@Serializable
data class GenerateGardenRequestDto(
    val description: String? = null,
    val mood: String? = null,
    val extractedKeyPoints: ExtractedKeyPointsDto? = null,
    val imageBase64: String? = null,
    val selectedPlantIds: List<String> = emptyList(),
)

@Serializable
data class DesignTagsDto(val style: String, val light: String, val maintenance: String)

@Serializable
data class DesignPlantDto(
    val id: String,
    val order: String,
    val name: String,
    val description: String,
    val lightLabel: String,
    val waterLabel: String,
    val imageUrl: String? = null,
    val matchPercent: Int = 90,
)

@Serializable
data class GardenDesignDto(
    val designId: String,
    val title: String,
    val subtitle: String,
    val heroImageUrl: String? = null,
    val imageStatus: String = "pending",
    val tags: DesignTagsDto,
    val plants: List<DesignPlantDto>,
    val isSaved: Boolean = false,
    val createdAt: String = "",
    val quotaRemaining: Int = 12,
    val quotaTotal: Int = 12,
)

@Serializable
data class SaveStateDto(val designId: String, val isSaved: Boolean)

// ---------- Plants ----------
@Serializable
data class PlantCountsDto(val all: Int, val trees: Int, val shrubs: Int, val groundcover: Int)

@Serializable
data class CuratedPlantDto(
    val id: String,
    val matchPercent: Int,
    val name: String,
    val localName: String? = null,
    val scientificName: String? = null,
    val description: String,
    val category: String,
    val lightLabel: String,
    val waterLabel: String,
    val careLabel: String,
    val imageUrl: String? = null,
    val priceMinIdr: Int? = null,
    val priceMaxIdr: Int? = null,
    val isAdded: Boolean = false,
)

@Serializable
data class PlantRecommendationsDto(
    val profileSummary: String,
    val counts: PlantCountsDto,
    val plants: List<CuratedPlantDto>,
)

@Serializable
data class SelectedPlantsDto(val plantIds: List<String>)

@Serializable
data class PlantDetailDto(
    val id: String,
    val name: String,
    val englishName: String? = null,
    val scientificName: String? = null,
    val category: String,
    val categoryLabel: String,
    val description: String,
    val careGuide: String? = null,
    val lightLabel: String,
    val waterLabel: String,
    val careLabel: String,
    val climateLabel: String? = null,
    val growthSpeedLabel: String? = null,
    val matureHeightCm: Int? = null,
    val canopyWidthCm: Int? = null,
    val spacingCm: Int? = null,
    val plantingMedia: List<String> = emptyList(),
    val resilience: List<String> = emptyList(),
    val safetyWarnings: List<String> = emptyList(),
    val isSafe: Boolean = true,
    val priceMinIdr: Int? = null,
    val priceMaxIdr: Int? = null,
    val imageUrl: String? = null,
    val isAdded: Boolean = false,
    val sellers: List<PlantSellerDto> = emptyList(),
)

@Serializable
data class PlantSellerDto(
    val id: String,
    val name: String,
    val address: String? = null,
    val priceIdr: Int = 0,
    val stock: Int = 0,
    val unit: String = "pcs",
    val productUrl: String? = null,
    val referralCode: String? = null,
    val statusMitra: String = "free",
    val badge: String? = null,
    val rating: String = "-",
)

// ---------- Partners ----------
@Serializable
data class ContractorDto(
    val id: String,
    val name: String,
    val location: String,
    val description: String,
    val rating: String,
    val reviewCount: Int,
    val imageUrl: String? = null,
    val services: List<String> = emptyList(),
    val budgetRange: String? = null,
    val distanceKm: Double? = null,
    val matchPercent: Int = 90,
)

@Serializable
data class SupplierDto(
    val id: String,
    val name: String,
    val stockBadge: String,
    val rating: String,
    val subtitle: String,
    val imageUrl: String? = null,
    val matchingPlantCount: Int = 0,
    val distanceKm: Double? = null,
    val matchPercent: Int = 90,
)

@Serializable
data class PartnerRecommendationsDto(
    val totalPartners: Int,
    val contractors: List<ContractorDto>,
    val suppliers: List<SupplierDto>,
)

@Serializable
data class ContactPartnerRequestDto(
    val designId: String? = null,
    val plantId: String? = null,
    val asalKlik: String? = null,
    val message: String? = null,
)

@Serializable
data class ContactPartnerResponseDto(
    val leadId: String,
    val whatsappUrl: String? = null,
    val phone: String? = null,
    val email: String? = null,
)

@Serializable
data class SupplierProfileSummaryDto(
    val id: String,
    val name: String,
    val city: String,
    val address: String? = null,
    val description: String? = null,
    val imageUrl: String? = null,
    val rating: String = "-",
    val reviewCount: Int = 0,
    val statusMitra: String = "free",
    val labelTampil: String? = null,
    val whatsapp: String? = null,
    val speciesCount: Long = 0,
)
