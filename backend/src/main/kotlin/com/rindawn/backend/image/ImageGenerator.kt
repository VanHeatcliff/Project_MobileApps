package com.rindawn.backend.image

/**
 * Kontrak generator foto desain taman.
 * Implementasi gratis yang didukung:
 * - [CloudflareImageClient] (`IMAGE_PROVIDER=cloudflare`)
 * - [HuggingFaceImageClient] (`IMAGE_PROVIDER=huggingface`)
 */
interface ImageGenerator {
    val providerName: String
    val isEnabled: Boolean

    data class GeneratedImage(val bytes: ByteArray, val mimeType: String)

    /** @return gambar hasil generate, atau null bila gagal / token belum diisi. */
    suspend fun generate(
        prompt: String,
        sourcePhoto: ByteArray? = null,
        sourceMime: String = "image/jpeg",
    ): GeneratedImage?
}
