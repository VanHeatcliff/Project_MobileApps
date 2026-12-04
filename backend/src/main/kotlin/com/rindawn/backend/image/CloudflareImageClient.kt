package com.rindawn.backend.image

import com.rindawn.backend.config.AppConfig
import io.ktor.client.HttpClient
import io.ktor.client.call.body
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
import java.util.Base64

/**
 * Client Cloudflare Workers AI (GRATIS 10.000 Neurons/hari, tanpa kartu kredit).
 *
 * Kredensial dibaca dari `backend/.env`:
 *   CF_ACCOUNT_ID=...
 *   CF_API_TOKEN=...
 *   CF_IMAGE_MODEL=@cf/black-forest-labs/flux-1-schnell
 *
 * Mendukung 2 format balasan Cloudflare:
 * - JSON `{ "result": { "image": "<base64>" } }` (model FLUX.1-schnell)
 * - Binary image langsung `image/png` atau `image/jpeg` (model Stable Diffusion XL / Lightning)
 */
class CloudflareImageClient(
    private val http: HttpClient,
    private val config: AppConfig.CloudflareConfig,
) : ImageGenerator {

    private val log = LoggerFactory.getLogger(CloudflareImageClient::class.java)

    override val providerName: String = "cloudflare"
    override val isEnabled: Boolean get() = config.isEnabled

    override suspend fun generate(
        prompt: String,
        sourcePhoto: ByteArray?,
        sourceMime: String,
    ): ImageGenerator.GeneratedImage? {
        if (!isEnabled) {
            log.warn("CF_ACCOUNT_ID / CF_API_TOKEN kosong -> generate gambar Cloudflare dilewati.")
            return null
        }

        val url = "https://api.cloudflare.com/client/v4/accounts/${config.accountId}/ai/run/${config.imageModel}"
        val isFlux = config.imageModel.contains("flux", ignoreCase = true)

        return try {
            val response = http.post(url) {
                header(HttpHeaders.Authorization, "Bearer ${config.apiToken}")
                contentType(ContentType.Application.Json)
                if (isFlux) {
                    setBody(FluxRequest(prompt = prompt, steps = config.steps))
                } else {
                    setBody(SdxlRequest(prompt = prompt))
                }
            }

            if (!response.status.isSuccess()) {
                log.error("Cloudflare Workers AI error ${response.status}: ${response.bodyAsText().take(500)}")
                return null
            }

            val respContentType = response.headers[HttpHeaders.ContentType].orEmpty().lowercase()
            if (respContentType.contains("application/json")) {
                val parsed = response.body<FluxResponse>()
                val b64 = parsed.result?.image
                if (b64.isNullOrBlank()) {
                    log.warn("Cloudflare tidak mengembalikan field result.image.")
                    return null
                }
                val bytes = Base64.getDecoder().decode(b64)
                ImageGenerator.GeneratedImage(bytes, detectMime(bytes))
            } else {
                val bytes = response.readBytes()
                if (bytes.isEmpty()) return null
                val mime = respContentType.substringBefore(';').ifBlank { detectMime(bytes) }
                ImageGenerator.GeneratedImage(bytes, mime)
            }
        } catch (e: Exception) {
            log.error("Gagal memanggil Cloudflare Workers AI: ${e.message}", e)
            null
        }
    }

    private fun detectMime(bytes: ByteArray): String = when {
        bytes.size > 3 && bytes[0] == 0x89.toByte() && bytes[1] == 0x50.toByte() -> "image/png"
        bytes.size > 3 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte() -> "image/jpeg"
        else -> "image/jpeg"
    }

    @Serializable
    private data class FluxRequest(val prompt: String, val steps: Int = 4)

    @Serializable
    private data class SdxlRequest(val prompt: String)

    @Serializable
    private data class FluxResult(val image: String? = null)

    @Serializable
    private data class FluxResponse(val result: FluxResult? = null, val success: Boolean = false)
}
