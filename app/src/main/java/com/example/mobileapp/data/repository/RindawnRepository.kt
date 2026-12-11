package com.example.mobileapp.data.repository

import com.example.mobileapp.data.local.TokenStorage
import com.example.mobileapp.data.mlkit.NarrativeKeyPointExtractor
import com.example.mobileapp.data.remote.api.RindawnApiService
import com.example.mobileapp.data.remote.dto.AuthResponseDto
import com.example.mobileapp.data.remote.dto.ContactPartnerRequestDto
import com.example.mobileapp.data.remote.dto.ContactPartnerResponseDto
import com.example.mobileapp.data.remote.dto.CuratedPlantDto
import com.example.mobileapp.data.remote.dto.ErrorResponseDto
import com.example.mobileapp.data.remote.dto.GardenDesignDto
import com.example.mobileapp.data.remote.dto.GardenProfileDto
import com.example.mobileapp.data.remote.dto.GenerateGardenRequestDto
import com.example.mobileapp.data.remote.dto.GoogleLoginRequestDto
import com.example.mobileapp.data.remote.dto.LoginRequestDto
import com.example.mobileapp.data.remote.dto.PartnerRecommendationsDto
import com.example.mobileapp.data.remote.dto.PlantDetailDto
import com.example.mobileapp.data.remote.dto.PlantRecommendationsDto
import com.example.mobileapp.data.remote.dto.PlantSellerDto
import com.example.mobileapp.data.remote.dto.QuotaDto
import com.example.mobileapp.data.remote.dto.RefreshRequestDto
import com.example.mobileapp.data.remote.dto.RegisterRequestDto
import com.example.mobileapp.data.remote.dto.SupplierProfileSummaryDto
import com.example.mobileapp.data.remote.dto.UserDto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.json.Json
import retrofit2.HttpException
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Single source of truth untuk seluruh komunikasi FE Android <-> BE Ktor,
 * termasuk menyimpan state desain aktif & kuota agar dibagikan antar-layar.
 */
@Singleton
class RindawnRepository @Inject constructor(
    private val api: RindawnApiService,
    private val tokenStorage: TokenStorage,
    private val extractor: NarrativeKeyPointExtractor,
    private val json: Json,
) {
    private val _activeDesign = MutableStateFlow<GardenDesignDto?>(null)
    val activeDesign: StateFlow<GardenDesignDto?> = _activeDesign.asStateFlow()

    private val _historyDesigns = MutableStateFlow<List<GardenDesignDto>>(emptyList())
    val historyDesigns: StateFlow<List<GardenDesignDto>> = _historyDesigns.asStateFlow()

    private val _conversations = MutableStateFlow<List<ConversationHistoryItem>>(emptyList())
    val conversations: StateFlow<List<ConversationHistoryItem>> = _conversations.asStateFlow()

    private val _resumedConversation = MutableStateFlow<ConversationHistoryItem?>(null)
    val resumedConversation: StateFlow<ConversationHistoryItem?> = _resumedConversation.asStateFlow()

    private val _quota = MutableStateFlow<QuotaDto?>(null)
    val quota: StateFlow<QuotaDto?> = _quota.asStateFlow()

    private val _plantRecommendations = MutableStateFlow<PlantRecommendationsDto?>(null)
    val plantRecommendations: StateFlow<PlantRecommendationsDto?> = _plantRecommendations.asStateFlow()

    private val _partnerRecommendations = MutableStateFlow<PartnerRecommendationsDto?>(null)
    val partnerRecommendations: StateFlow<PartnerRecommendationsDto?> = _partnerRecommendations.asStateFlow()

    val isLoggedIn: Boolean get() = tokenStorage.isLoggedIn
    val cachedUserName: String? get() = tokenStorage.userName
    val cachedUserEmail: String? get() = tokenStorage.userEmail
    val cachedUserAvatarUrl: String? get() = tokenStorage.userAvatarUrl

    // ---------- Auth ----------
    suspend fun login(email: String, password: String): Result<AuthResponseDto> = safeCall {
        api.login(LoginRequestDto(email, password)).also(::persistSession)
    }

    suspend fun register(fullName: String, email: String, password: String): Result<AuthResponseDto> = safeCall {
        api.register(RegisterRequestDto(fullName, email, password)).also(::persistSession)
    }

    suspend fun loginWithGoogle(idToken: String): Result<AuthResponseDto> = safeCall {
        api.googleLogin(GoogleLoginRequestDto(idToken)).also(::persistSession)
    }

    private fun persistSession(auth: AuthResponseDto) {
        tokenStorage.saveSession(
            access = auth.accessToken,
            refresh = auth.refreshToken,
            name = auth.user.name,
            email = auth.user.email,
            avatarUrl = auth.user.avatarUrl,
        )
    }

    suspend fun getMe(): Result<UserDto> = safeCall {
        api.getMe().also { user ->
            tokenStorage.userName = user.name
            tokenStorage.userEmail = user.email
            tokenStorage.userAvatarUrl = user.avatarUrl
        }
    }

    suspend fun logout() {
        val refresh = tokenStorage.refreshToken
        if (!refresh.isNullOrBlank()) {
            runCatching { api.logout(RefreshRequestDto(refresh)) }
        }
        tokenStorage.clear()
        _activeDesign.value = null
        _historyDesigns.value = emptyList()
        _conversations.value = emptyList()
        _resumedConversation.value = null
        _plantRecommendations.value = null
        _partnerRecommendations.value = null
        _quota.value = null
    }

    // ---------- Garden Profile ----------
    suspend fun getGardenProfile(): Result<GardenProfileDto> = safeCall {
        api.getGardenProfile()
    }

    suspend fun saveGardenProfile(profile: GardenProfileDto): Result<GardenProfileDto> = safeCall {
        api.saveGardenProfile(profile)
    }

    // ---------- Quota & Pro Simulation ----------
    suspend fun refreshQuota(): Result<QuotaDto> = safeCall {
        api.getQuota().also { _quota.value = it }
    }

    suspend fun simulateUpgradeToPro(): Result<QuotaDto> = safeCall {
        api.simulateUpgrade().also { _quota.value = it }
    }

    suspend fun simulateDowngradeToFree(): Result<QuotaDto> = safeCall {
        api.simulateDowngrade().also { _quota.value = it }
    }

    // ---------- Garden Generation & Results ----------
    suspend fun generateGarden(
        description: String?,
        mood: String?,
        imageBase64: String? = null,
        selectedPlantIds: List<String> = emptyList(),
    ): Result<GardenDesignDto> = safeCall {
        val keyPoints = description?.takeIf { it.isNotBlank() }?.let { extractor.extract(it, mood) }
        val design = api.generateGarden(
            GenerateGardenRequestDto(
                description = description,
                mood = mood,
                extractedKeyPoints = keyPoints,
                imageBase64 = imageBase64,
                selectedPlantIds = selectedPlantIds,
            ),
        )
        _activeDesign.value = design
        upsertHistoryDesign(design)
        if (!description.isNullOrBlank()) {
            val plantNames = design.plants.take(3).joinToString(", ") { it.name }
            val reply = if (plantNames.isNotBlank()) {
                "${design.subtitle} Rekomendasi utama: $plantNames."
            } else {
                design.subtitle
            }
            val conv = ConversationHistoryItem(
                id = design.designId,
                title = design.title.replace("\n", " "),
                userPrompt = description.trim(),
                botanistReply = reply,
                mood = mood,
                timestampLabel = "Baru saja",
                designId = design.designId,
            )
            _conversations.value = listOf(conv) + _conversations.value.filterNot { it.id == conv.id }
        }
        _quota.value = QuotaDto(
            quotaRemaining = design.quotaRemaining,
            quotaTotal = design.quotaTotal,
            resetAt = _quota.value?.resetAt.orEmpty(),
        )
        design
    }

    suspend fun loadLatestDesign(): Result<GardenDesignDto> = safeCall {
        api.getLatestGarden().also {
            _activeDesign.value = it
            upsertHistoryDesign(it)
        }
    }

    suspend fun getSavedDesigns(): Result<List<GardenDesignDto>> = safeCall {
        api.getSavedDesigns().also { savedList ->
            savedList.forEach(::upsertHistoryDesign)
        }
    }

    fun selectActiveDesign(design: GardenDesignDto) {
        _activeDesign.value = design
    }

    fun resumeConversation(item: ConversationHistoryItem) {
        _resumedConversation.value = item
    }

    fun clearResumedConversation() {
        _resumedConversation.value = null
    }

    private fun upsertHistoryDesign(design: GardenDesignDto) {
        val current = _historyDesigns.value
        _historyDesigns.value = listOf(design) + current.filterNot { it.designId == design.designId }
    }

    suspend fun getSelectedPlantIds(): Result<List<String>> = safeCall {
        api.getSelectedPlants().plantIds
    }

    suspend fun toggleSaveDesign(designId: String, save: Boolean): Result<Boolean> = safeCall {
        val res = if (save) api.saveDesign(designId) else api.unsaveDesign(designId)
        _activeDesign.value = _activeDesign.value?.takeIf { it.designId == designId }?.copy(isSaved = res.isSaved)
            ?: _activeDesign.value
        res.isSaved
    }

    // ---------- Plants ----------
    suspend fun getPlantRecommendations(category: String = "all"): Result<PlantRecommendationsDto> = safeCall {
        api.getPlantRecommendations(category = category, designId = _activeDesign.value?.designId).also { dto ->
            if (category == "all") {
                _plantRecommendations.value = dto
            }
        }
    }

    suspend fun getPlantDetail(plantId: String): Result<CuratedPlantDto> = safeCall {
        api.getPlantDetail(plantId)
    }

    suspend fun getPlantSellers(plantId: String, limit: Int = 20): Result<List<PlantSellerDto>> = safeCall {
        api.getPlantSellers(plantId = plantId, limit = limit)
    }

    suspend fun getPlantFullDetail(plantId: String): Result<PlantDetailDto> = safeCall {
        api.getPlantFullDetail(plantId)
    }

    suspend fun toggleSelectedPlant(plantId: String, add: Boolean): Result<List<String>> = safeCall {
        val res = if (add) api.addSelectedPlant(plantId) else api.removeSelectedPlant(plantId)
        val selectedSet = res.plantIds.toSet()
        _plantRecommendations.value = _plantRecommendations.value?.let { cached ->
            cached.copy(plants = cached.plants.map { it.copy(isAdded = it.id in selectedSet) })
        }
        res.plantIds
    }

    // ---------- Partners ----------
    suspend fun getPartnerRecommendations(
        city: String? = null,
        lat: Double? = null,
        lng: Double? = null,
    ): Result<PartnerRecommendationsDto> = safeCall {
        api.getPartnerRecommendations(
            designId = _activeDesign.value?.designId,
            city = city,
            lat = lat,
            lng = lng,
        ).also { dto ->
            _partnerRecommendations.value = dto
        }
    }

    suspend fun getSupplierSummary(partnerId: String): Result<SupplierProfileSummaryDto> = safeCall {
        api.getSupplierSummary(partnerId)
    }

    suspend fun contactPartner(
        type: String,
        partnerId: String,
        message: String? = null,
        plantId: String? = null,
        asalKlik: String? = null,
    ): Result<ContactPartnerResponseDto> = safeCall {
        api.contactPartner(
            type = type,
            partnerId = partnerId,
            body = ContactPartnerRequestDto(
                designId = _activeDesign.value?.designId,
                plantId = plantId,
                asalKlik = asalKlik,
                message = message,
            ),
        )
    }

    // ---------- Helper error parsing ----------
    private suspend fun <T> safeCall(block: suspend () -> T): Result<T> = try {
        Result.success(block())
    } catch (e: HttpException) {
        val raw = e.response()?.errorBody()?.string()
        val parsed = raw?.let { runCatching { json.decodeFromString<ErrorResponseDto>(it) }.getOrNull() }
        Result.failure(ApiCallException(parsed?.code ?: "HTTP_${e.code()}", parsed?.message ?: e.message()))
    } catch (e: Exception) {
        Result.failure(e)
    }
}

class ApiCallException(val code: String, override val message: String) : Exception(message)

data class ConversationHistoryItem(
    val id: String,
    val title: String,
    val userPrompt: String,
    val botanistReply: String,
    val mood: String? = null,
    val timestampLabel: String,
    val designId: String? = null,
)
