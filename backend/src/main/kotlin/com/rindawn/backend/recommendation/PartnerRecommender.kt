package com.rindawn.backend.recommendation

import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

data class NurseryRecord(
    val id: String,
    val name: String,
    val city: String,
    val province: String?,
    val latitude: Double?,
    val longitude: Double?,
    val specialties: List<String>,
    val styles: List<String>,
    val speciesCount: Int?,
    val rating: Double?,
    val reviewCount: Int,
    val imageUrl: String?,
    val whatsapp: String?,
    val phone: String?,
    val email: String?,
)

data class ContractorRecord(
    val id: String,
    val name: String,
    val description: String?,
    val city: String,
    val province: String?,
    val latitude: Double?,
    val longitude: Double?,
    val services: List<String>,
    val styles: List<String>,
    val minBudgetIdr: Long?,
    val maxBudgetIdr: Long?,
    val rating: Double?,
    val reviewCount: Int,
    val imageUrl: String?,
    val whatsapp: String?,
    val phone: String?,
    val email: String?,
)

/** Lokasi user: koordinat GPS (opsional) dan/atau nama kota dari garden profile. */
data class UserLocation(val latitude: Double?, val longitude: Double?, val city: String?)

data class ScoredNursery(val nursery: NurseryRecord, val matchingPlants: Int, val distanceKm: Double?, val matchPercent: Int)
data class ScoredContractor(val contractor: ContractorRecord, val distanceKm: Double?, val matchPercent: Int)

/**
 * Rekomendasi toko tanaman & kontraktor (content-based + jarak).
 * Untuk dataset sangat besar, filter jarak bisa dipindah ke PostGIS (lihat laporan).
 */
object PartnerRecommender {

    fun rankNurseries(
        nurseries: List<NurseryRecord>,
        stockByNursery: Map<String, Set<String>>,   // nurseryId -> plantId yang tersedia
        designPlantIds: Set<String>,
        styles: List<String>,
        user: UserLocation,
        limit: Int = 5,
    ): List<ScoredNursery> = nurseries.map { n ->
        val stock = stockByNursery[n.id].orEmpty()
        val matching = designPlantIds.count { it in stock }
        val distance = distanceKm(user, n.latitude, n.longitude)
        var s = 0.0
        s += 50 * if (designPlantIds.isEmpty()) 0.5 else matching.toDouble() / designPlantIds.size
        s += 15 * if (styles.isEmpty()) 0.5 else (if (styles.any { it in n.styles }) 1.0 else 0.0)
        s += 25 * proximity(user, n.city, distance)
        s += 10 * ((n.rating ?: 3.5) / 5.0)
        ScoredNursery(n, matching, distance?.round1(), s.roundToInt().coerceIn(0, 99))
    }.sortedByDescending { it.matchPercent }.take(limit)

    fun rankContractors(
        contractors: List<ContractorRecord>,
        styles: List<String>,
        user: UserLocation,
        limit: Int = 5,
    ): List<ScoredContractor> = contractors.map { c ->
        val distance = distanceKm(user, c.latitude, c.longitude)
        var s = 0.0
        s += 35 * if (styles.isEmpty()) 0.5 else (if (styles.firstOrNull() in c.styles) 1.0 else if (styles.any { it in c.styles }) 0.7 else 0.0)
        s += 35 * proximity(user, c.city, distance)
        s += 20 * ((c.rating ?: 3.5) / 5.0)
        s += 10 * if (c.services.any { it == "design" || it == "installation" }) 1.0 else 0.3
        ScoredContractor(c, distance?.round1(), s.roundToInt().coerceIn(0, 99))
    }.sortedByDescending { it.matchPercent }.take(limit)

    private fun proximity(user: UserLocation, partnerCity: String, distanceKm: Double?): Double = when {
        distanceKm != null -> when {
            distanceKm <= 10 -> 1.0
            distanceKm <= 30 -> 0.75
            distanceKm <= 100 -> 0.4
            else -> 0.1
        }
        user.city != null -> if (partnerCity.equals(user.city.trim(), ignoreCase = true)) 1.0 else 0.2
        else -> 0.5
    }

    fun distanceKm(user: UserLocation, lat: Double?, lng: Double?): Double? {
        if (user.latitude == null || user.longitude == null || lat == null || lng == null) return null
        val r = 6371.0
        val dLat = Math.toRadians(lat - user.latitude)
        val dLng = Math.toRadians(lng - user.longitude)
        val a = sin(dLat / 2).pow(2) + cos(Math.toRadians(user.latitude)) * cos(Math.toRadians(lat)) * sin(dLng / 2).pow(2)
        return 2 * r * asin(sqrt(a))
    }

    private fun Double.round1() = (this * 10).roundToInt() / 10.0
}
