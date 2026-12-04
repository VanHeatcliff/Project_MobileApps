package com.rindawn.backend.image

import com.rindawn.backend.config.AppConfig
import io.ktor.client.HttpClient
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.client.statement.readBytes
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.serialization.Serializable
import org.slf4j.LoggerFactory

/**
 * Client Hugging Face Inference API (alternatif gratis tanpa kartu kredit).
 *
 * Kredensial dibaca dari `backend/.env`:
 *   IMAGE_PROVIDER=huggingface
 *   HF_API_TOKEN=hf_...
 *   HF_IMAGE_MODEL=black-forest-labs/FLUX.1-schnell
 */
class HuggingFaceImageClient(
    private val http: HttpClient,
    private val config: AppConfig.HuggingFaceConfig,
) : ImageGenerator {

    private val log = LoggerFactory.getLogger(HuggingFaceImageClient::class.java)

    override val providerName: String = "huggingface"
    override val isEnabled: Boolean get() = config.isEnabled

    override suspend fun generate(
        prompt: String,
        sourcePhoto: ByteArray?,
        sourceMime: String,
    ): ImageGenerator.GeneratedImage? {
        if (!isEnabled) {
            log.warn("HF_API_TOKEN kosong -> generate gambar Hugging Face dilewati.")
            return null
        }

        val url = "${config.baseUrl}/${config.imageModel}"
        return try {
            val response = http.post(url) {
                header(HttpHeaders.Authorization, "Bearer ${config.apiToken}")
                header(HttpHeaders.Accept, "image/png")
                contentType(ContentType.Application.Json)
                setBody(HfRequest(inputs = prompt))
            }

            if (!response.status.isSuccess()) {
                log.error("Hugging Face error ${response.status}: ${response.bodyAsText().take(500)}")
                return null
            }

            val bytes = response.readBytes()
            if (bytes.isEmpty()) {
                log.warn("Hugging Face mengembalikan respons kosong.")
                return null
            }
            val respMime = response.headers[HttpHeaders.ContentType]
                ?.substringBefore(';')
                ?.takeIf { it.startsWith("image/") }
                ?: detectMime(bytes)
            ImageGenerator.GeneratedImage(bytes, respMime)
        } catch (e: Exception) {
            log.error("Gagal memanggil Hugging Face: ${e.message}", e)
            null
        }
    }

    private fun detectMime(bytes: ByteArray): String = when {
        bytes.size > 3 && bytes[0] == 0x89.toByte() && bytes[1] == 0x50.toByte() -> "image/png"
        bytes.size > 3 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte() -> "image/jpeg"
        else -> "image/png"
    }

    @Serializable
    private data class HfRequest(val inputs: String)
}
