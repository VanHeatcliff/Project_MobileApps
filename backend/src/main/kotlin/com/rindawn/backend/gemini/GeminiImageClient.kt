package com.rindawn.backend.gemini

import com.rindawn.backend.config.AppConfig
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.serialization.Serializable
import org.slf4j.LoggerFactory
import java.util.Base64

/**
 * Client REST Gemini API untuk generate foto desain taman.
 *
 * API key dibaca dari `GEMINI_API_KEY` di file `backend/.env`.
 * Model dari `GEMINI_IMAGE_MODEL` (default: gemini-2.5-flash-image).
 * Dok: https://ai.google.dev/gemini-api/docs/image-generation
 */
class GeminiImageClient(
    private val http: HttpClient,
    private val config: AppConfig.GeminiConfig,
) {
    private val log = LoggerFactory.getLogger(GeminiImageClient::class.java)

    val isEnabled: Boolean get() = config.isEnabled

    data class GeneratedImage(val bytes: ByteArray, val mimeType: String)

    /** @return gambar hasil generate, atau null bila gagal / API key belum diisi. */
    suspend fun generate(prompt: String, sourcePhoto: ByteArray? = null, sourceMime: String = "image/jpeg"): GeneratedImage? {
        if (!config.isEnabled) {
            log.warn("GEMINI_API_KEY kosong -> generate gambar dilewati.")
            return null
        }
        val parts = buildList {
            add(Part(text = prompt))
            if (sourcePhoto != null) {
                add(Part(inlineData = InlineData(sourceMime, Base64.getEncoder().encodeToString(sourcePhoto))))
            }
        }
        val request = GenerateRequest(
            contents = listOf(Content(role = "user", parts = parts)),
            generationConfig = GenerationConfig(responseModalities = listOf("TEXT", "IMAGE")),
        )
        return try {
            val response = http.post("${config.baseUrl}/models/${config.imageModel}:generateContent") {
                header("x-goog-api-key", config.apiKey)
                contentType(ContentType.Application.Json)
                setBody(request)
            }
            if (!response.status.isSuccess()) {
                log.error("Gemini error ${response.status}: ${response.bodyAsText().take(500)}")
                return null
            }
            val body = response.body<GenerateResponse>()
            val image = body.candidates.orEmpty()
                .flatMap { it.content?.parts.orEmpty() }
                .firstNotNullOfOrNull { it.inlineData }
            if (image == null) {
                log.warn("Gemini tidak mengembalikan gambar (mungkin diblokir safety filter).")
                null
            } else {
                GeneratedImage(Base64.getDecoder().decode(image.data), image.mimeType)
            }
        } catch (e: Exception) {
            log.error("Gagal memanggil Gemini: ${e.message}", e)
            null
        }
    }

    // ---------- Model JSON Gemini ----------
    @Serializable
    data class GenerateRequest(val contents: List<Content>, val generationConfig: GenerationConfig)

    @Serializable
    data class Content(val role: String? = null, val parts: List<Part> = emptyList())

    @Serializable
    data class Part(val text: String? = null, val inlineData: InlineData? = null)

    @Serializable
    data class InlineData(val mimeType: String, val data: String)

    @Serializable
    data class GenerationConfig(val responseModalities: List<String>)

    @Serializable
    data class GenerateResponse(val candidates: List<Candidate>? = null)

    @Serializable
    data class Candidate(val content: Content? = null, val finishReason: String? = null)
}
