package com.example.mobileapp.data.mlkit

import android.content.Context
import com.example.mobileapp.data.remote.dto.ExtractedKeyPointsDto
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Ekstraksi key points terstruktur dari narasi bebas user (ON-DEVICE).
 *
 * Cara integrasi model TFLite Anda nanti:
 *  1. Letakkan model hasil training Python/Colab di:
 *     `app/src/main/assets/ml/garden_nlp.tflite`
 *     (+ `vocab.txt` & `labels.json` di folder yang sama).
 *  2. Tambahkan dependensi `org.tensorflow:tensorflow-lite` di `app/build.gradle.kts`.
 *  3. Isi fungsi [runTfliteModel] untuk menjalankan Interpreter dan kembalikan
 *     [ExtractedKeyPointsDto] dengan `source = "tflite"`.
 *
 * Selama file `.tflite` belum tersedia, kelas ini otomatis memakai fallback rule-based
 * (Bahasa Indonesia & Inggris) agar alur aplikasi langsung berjalan end-to-end.
 */
@Singleton
class NarrativeKeyPointExtractor @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val hasTfliteAsset: Boolean by lazy {
        runCatching { context.assets.list("ml")?.contains(MODEL_FILE) == true }.getOrDefault(false)
    }

    fun extract(narrative: String, moodHint: String? = null): ExtractedKeyPointsDto {
        if (hasTfliteAsset) {
            runTfliteModel(narrative)?.let { return it }
        }
        return extractWithRules(narrative, moodHint)
    }

    /**
     * Titik plug-in untuk TensorFlow Lite Interpreter.
     * Ganti isi fungsi ini setelah `app/src/main/assets/ml/garden_nlp.tflite` tersedia.
     */
    private fun runTfliteModel(@Suppress("UNUSED_PARAMETER") narrative: String): ExtractedKeyPointsDto? {
        // TODO: load MappedByteBuffer dari assets/ml/garden_nlp.tflite, tokenisasi dengan vocab.txt,
        // jalankan interpreter.runForMultipleInputsOutputs(...), lalu petakan ke ExtractedKeyPointsDto(source = "tflite").
        return null
    }

    private fun extractWithRules(narrative: String, moodHint: String?): ExtractedKeyPointsDto {
        val text = narrative.lowercase()

        val location = when {
            text.containsAny("indoor", "dalam ruangan", "ruang tamu", "kamar", "balkon dalam", "living room", "interior") -> "indoor"
            text.containsAny("outdoor", "halaman", "pekarangan", "teras", "patio", "courtyard", "backyard", "front yard", "luar ruangan") -> "outdoor"
            else -> null
        }

        val sunlight = when {
            text.containsAny("full sun", "panas", "matahari penuh", "terik", "sunny", "bright sun") -> "full_sun"
            text.containsAny("full shade", "teduh penuh", "gelap", "minim cahaya", "low light", "shaded", "deep shade") -> "full_shade"
            text.containsAny("part shade", "partial shade", "teduh", "dappled", "semi teduh", "bright indirect", "morning sun", "cahaya tidak langsung") -> "partial_shade"
            else -> null
        }

        val style = when {
            text.containsAny("tropical", "tropis", "lush", "bali") -> "tropical"
            text.containsAny("japanese", "zen", "jepang", "koi", "bambu", "bamboo") -> "japanese"
            text.containsAny("minimalist", "minimalis", "clean", "rapi", "simpel") -> "minimalist"
            text.containsAny("cottage", "bunga", "floral", "romantis", "colorful") -> "cottage"
            text.containsAny("modern", "kontemporer", "architectural", "sleek") -> "modern"
            text.containsAny("elegant", "elegan", "mewah", "formal") -> "elegant"
            text.containsAny("natural", "alami", "liar", "woodland", "hutan") -> "natural"
            else -> moodHint
        }

        val maintenance = when {
            text.containsAny("low maintenance", "mudah dirawat", "jarang disiram", "sibuk", "effortless", "easy care", "praktis") -> "low"
            text.containsAny("high maintenance", "rutin", "suka merawat", "koleksi", "daily care") -> "high"
            text.containsAny("medium maintenance", "sedang", "mingguan", "moderate") -> "medium"
            else -> null
        }

        val size = when {
            text.containsAny("small", "kecil", "sempit", "mungil", "compact", "corner", "pojok") -> "small"
            text.containsAny("large", "besar", "luas", "spacious", "wide") -> "large"
            text.containsAny("medium", "sedang") -> "medium"
            else -> null
        }

        val ukuranM2 = M2_REGEX.find(text)?.groupValues?.getOrNull(1)?.replace(',', '.')?.toDoubleOrNull()

        val amanAnak = if (text.containsAny("ramah anak", "aman anak", "kids friendly", "kid friendly", "child safe", "anak-anak", "balita")) {
            true
        } else {
            null
        }

        val amanHewan = if (text.containsAny("ramah hewan", "aman hewan", "pet friendly", "pet safe", "kucing", "anjing", "hewan peliharaan")) {
            true
        } else {
            null
        }

        val iklim = when {
            text.containsAny("dataran tinggi", "sejuk", "dingin", "pegunungan", "highland", "cool climate", "batu", "lembang", "puncak") -> "highland"
            text.containsAny("dataran rendah", "panas", "lowland", "hot climate", "pesisir") -> "lowland"
            else -> null
        }

        val traits = buildList {
            if (text.containsAny("flower", "bloom", "bunga", "berbunga")) add("flowering")
            if (text.containsAny("fragrant", "wangi", "harum", "scented")) add("fragrant")
            if (text.containsAny("fern", "pakis")) add("ferns")
            if (text.containsAny("palm", "palem")) add("palms")
            if (text.containsAny("broad-leaf", "broad leaf", "daun lebar", "monstera", "foliage")) add("broad_leaf")
            if (text.containsAny("air purifying", "bersihkan udara", "udara bersih")) add("air_purifying")
            if (text.containsAny("pet safe", "aman hewan", "kucing", "anjing")) add("pet_safe")
            if (text.containsAny("privacy", "pagar hidup", "privasi")) add("privacy_screen")
            if (text.containsAny("drought", "tahan kering", "jarang siram")) add("drought_tolerant")
        }

        return ExtractedKeyPointsDto(
            location = location,
            sunlight = sunlight,
            style = style,
            maintenance = maintenance,
            size = size,
            ukuranM2 = ukuranM2,
            amanAnak = amanAnak,
            amanHewan = amanHewan,
            iklim = iklim,
            plantTraits = traits,
            confidence = 0.75,
            source = "rules",
        )
    }

    private fun String.containsAny(vararg keywords: String): Boolean = keywords.any { this.contains(it) }

    companion object {
        const val MODEL_FILE = "garden_nlp.tflite"
        private val M2_REGEX = Regex("(\\d+(?:[.,]\\d+)?)\\s*(?:m2|m²|meter)", RegexOption.IGNORE_CASE)
    }
}
