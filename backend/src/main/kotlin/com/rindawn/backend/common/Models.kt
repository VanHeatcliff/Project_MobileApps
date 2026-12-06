package com.rindawn.backend.common

import kotlinx.serialization.Serializable

/**
 * Poin penting hasil ekstraksi narasi user oleh model NLP (TFLite / rules) di Android.
 * Semua field opsional. Mendukung input untuk fungsi DB `rekomendasi_dari_keywords(jsonb)`.
 */
@Serializable
data class KeyPoints(
    val location: String? = null,       // indoor | outdoor
    val sunlight: String? = null,       // full_sun | partial_shade | full_shade
    val style: String? = null,          // tropical | minimalist | japanese | cottage | modern | elegant | natural
    val maintenance: String? = null,    // low | medium | high
    val size: String? = null,           // small | medium | large
    val ukuranM2: Double? = null,       // luas taman dalam m2 (opsional)
    val amanAnak: Boolean? = null,      // true bila user minta ramah anak
    val amanHewan: Boolean? = null,     // true bila user minta ramah hewan peliharaan
    val iklim: String? = null,          // highland | lowland
    val plantTraits: List<String> = emptyList(),
    val confidence: Double? = null,
    val source: String? = null,         // tflite | rules
)

/** Salinan garden profile yang disimpan bersama desain. */
@Serializable
data class ProfileSnapshot(
    val location: String? = null,
    val size: String? = null,
    val customSizeText: String? = null,
    val sunlight: String? = null,
    val atmosphere: String? = null,
    val maintenance: String? = null,
    val city: String? = null,
)

object Vocab {
    val LOCATIONS = setOf("indoor", "outdoor")
    val SIZES = setOf("small", "medium", "large", "custom")
    val SUNLIGHT = setOf("full_sun", "partial_shade", "full_shade")
    val ATMOSPHERES = setOf("tropical", "minimalist", "elegant", "natural")
    val MOODS = setOf("minimalist", "tropical", "japanese", "cottage", "modern")
    val STYLES = setOf("tropical", "minimalist", "japanese", "cottage", "modern", "elegant", "natural")
    val MAINTENANCE = setOf("low", "medium", "high")
    val CLIMATES = setOf("highland", "lowland")
    val CATEGORIES = setOf("trees", "shrubs", "groundcover")
    val WATER = setOf("low", "moderate", "high")
    val PLACEMENTS = setOf("indoor", "outdoor", "both")
    val STOCK = setOf("in_stock", "low_stock", "preorder", "out_of_stock")
}
