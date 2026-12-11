package com.example.mobileapp.data.remote.api

import com.example.mobileapp.data.remote.dto.AuthResponseDto
import com.example.mobileapp.data.remote.dto.ContactPartnerRequestDto
import com.example.mobileapp.data.remote.dto.ContactPartnerResponseDto
import com.example.mobileapp.data.remote.dto.CuratedPlantDto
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
import com.example.mobileapp.data.remote.dto.SaveStateDto
import com.example.mobileapp.data.remote.dto.SelectedPlantsDto
import com.example.mobileapp.data.remote.dto.SupplierProfileSummaryDto
import com.example.mobileapp.data.remote.dto.UserDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Retrofit API client untuk Rindawn Backend (Ktor).
 * Base URL diatur via `BuildConfig.API_BASE_URL` di `app/build.gradle.kts`.
 */
interface RindawnApiService {

    // ---------- Auth ----------
    @POST("api/v1/auth/login")
    suspend fun login(@Body body: LoginRequestDto): AuthResponseDto

    @POST("api/v1/auth/register")
    suspend fun register(@Body body: RegisterRequestDto): AuthResponseDto

    @POST("api/v1/auth/google")
    suspend fun googleLogin(@Body body: GoogleLoginRequestDto): AuthResponseDto

    @POST("api/v1/auth/refresh")
    suspend fun refresh(@Body body: RefreshRequestDto): AuthResponseDto

    @POST("api/v1/auth/logout")
    suspend fun logout(@Body body: RefreshRequestDto): Response<Unit>

    // ---------- User & Garden Profile ----------
    @GET("api/v1/users/me")
    suspend fun getMe(): UserDto

    @GET("api/v1/users/me/garden-profile")
    suspend fun getGardenProfile(): GardenProfileDto

    @PUT("api/v1/users/me/garden-profile")
    suspend fun saveGardenProfile(@Body body: GardenProfileDto): GardenProfileDto

    // ---------- AI Quota & Pro Subscription Simulation ----------
    @GET("api/v1/ai/quota")
    suspend fun getQuota(): QuotaDto

    @POST("api/v1/subscription/simulate-upgrade")
    suspend fun simulateUpgrade(): QuotaDto

    @POST("api/v1/subscription/simulate-downgrade")
    suspend fun simulateDowngrade(): QuotaDto

    // ---------- Garden Designs ----------
    @POST("api/v1/gardens/generate")
    suspend fun generateGarden(@Body body: GenerateGardenRequestDto): GardenDesignDto

    @GET("api/v1/gardens/latest")
    suspend fun getLatestGarden(): GardenDesignDto

    @GET("api/v1/gardens/saved")
    suspend fun getSavedDesigns(): List<GardenDesignDto>

    @GET("api/v1/gardens/current/plants")
    suspend fun getSelectedPlants(): SelectedPlantsDto

    @POST("api/v1/gardens/{designId}/save")
    suspend fun saveDesign(@Path("designId") designId: String): SaveStateDto

    @DELETE("api/v1/gardens/{designId}/save")
    suspend fun unsaveDesign(@Path("designId") designId: String): SaveStateDto

    // ---------- Plant Recommendations ----------
    @GET("api/v1/plants/recommendations")
    suspend fun getPlantRecommendations(
        @Query("category") category: String = "all",
        @Query("designId") designId: String? = null,
    ): PlantRecommendationsDto

    @GET("api/v1/plants/{plantId}/detail")
    suspend fun getPlantFullDetail(@Path("plantId") plantId: String): PlantDetailDto

    @GET("api/v1/plants/{plantId}")
    suspend fun getPlantDetail(@Path("plantId") plantId: String): CuratedPlantDto

    @GET("api/v1/plants/{plantId}/sellers")
    suspend fun getPlantSellers(
        @Path("plantId") plantId: String,
        @Query("limit") limit: Int = 20,
    ): List<PlantSellerDto>

    @POST("api/v1/gardens/current/plants/{plantId}")
    suspend fun addSelectedPlant(@Path("plantId") plantId: String): SelectedPlantsDto

    @DELETE("api/v1/gardens/current/plants/{plantId}")
    suspend fun removeSelectedPlant(@Path("plantId") plantId: String): SelectedPlantsDto

    // ---------- Partner Recommendations ----------
    @GET("api/v1/partners/recommendations")
    suspend fun getPartnerRecommendations(
        @Query("designId") designId: String? = null,
        @Query("city") city: String? = null,
        @Query("lat") lat: Double? = null,
        @Query("lng") lng: Double? = null,
        @Query("limit") limit: Int = 500,
    ): PartnerRecommendationsDto

    @GET("api/v1/partners/nursery/{partnerId}/summary")
    suspend fun getSupplierSummary(
        @Path("partnerId") partnerId: String,
    ): SupplierProfileSummaryDto

    @POST("api/v1/partners/{type}/{partnerId}/contact")
    suspend fun contactPartner(
        @Path("type") type: String,
        @Path("partnerId") partnerId: String,
        @Body body: ContactPartnerRequestDto = ContactPartnerRequestDto(),
    ): ContactPartnerResponseDto
}
