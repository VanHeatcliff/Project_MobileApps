package com.rindawn.backend.config

import io.github.cdimascio.dotenv.dotenv
import java.time.ZoneId

/**
 * Semua konfigurasi dibaca dari file `backend/.env` (lihat `.env.example`)
 * atau dari environment variable OS (environment variable OS menang).
 */
data class AppConfig(
    val port: Int,
    val publicBaseUrl: String,
    val db: DbConfig,
    val jwt: JwtConfig,
    val googleClientId: String,
    val imageProvider: String,
    val cloudflare: CloudflareConfig,
    val huggingFace: HuggingFaceConfig,
    val aiDailyQuota: Int,
    val timezone: ZoneId,
    val datasetDir: String,
    val storageDir: String,
    val seedOnStart: Boolean,
) {
    data class DbConfig(val url: String, val user: String, val password: String, val poolSize: Int)

    data class JwtConfig(
        val secret: String,
        val issuer: String,
        val audience: String,
        val accessTtlMinutes: Long,
        val refreshTtlDays: Long,
    )

    data class CloudflareConfig(
        val accountId: String,
        val apiToken: String,
        val imageModel: String,
        val steps: Int,
    ) {
        val isEnabled: Boolean get() = accountId.isNotBlank() && apiToken.isNotBlank()
    }

    data class HuggingFaceConfig(
        val apiToken: String,
        val imageModel: String,
        val baseUrl: String,
    ) {
        val isEnabled: Boolean get() = apiToken.isNotBlank()
    }

    val isImageGenerationEnabled: Boolean
        get() = when (imageProvider) {
            "huggingface" -> huggingFace.isEnabled
            else -> cloudflare.isEnabled
        }

    companion object {
        fun load(): AppConfig {
            val env = dotenv {
                ignoreIfMissing = true
                directory = "./"
            }
            fun get(key: String, default: String? = null): String =
                System.getenv(key)?.takeIf { it.isNotBlank() }
                    ?: env[key]?.takeIf { it.isNotBlank() }
                    ?: default
                    ?: error("Konfigurasi '$key' belum diisi di backend/.env")

            val jwtSecret = get("JWT_SECRET")
            require(jwtSecret.length >= 32) { "JWT_SECRET minimal 32 karakter." }

            return AppConfig(
                port = get("PORT", "8080").toInt(),
                publicBaseUrl = get("PUBLIC_BASE_URL", "http://127.0.0.1:8080").trimEnd('/'),
                db = DbConfig(
                    url = get("DB_URL", "jdbc:postgresql://localhost:5432/rindawn"),
                    user = get("DB_USER", "rindawn"),
                    password = get("DB_PASSWORD", "rindawn"),
                    poolSize = get("DB_POOL_SIZE", "10").toInt(),
                ),
                jwt = JwtConfig(
                    secret = jwtSecret,
                    issuer = get("JWT_ISSUER", "rindawn-backend"),
                    audience = get("JWT_AUDIENCE", "rindawn-android"),
                    accessTtlMinutes = get("JWT_ACCESS_TTL_MINUTES", "60").toLong(),
                    refreshTtlDays = get("JWT_REFRESH_TTL_DAYS", "30").toLong(),
                ),
                googleClientId = get("GOOGLE_CLIENT_ID", ""),
                imageProvider = get("IMAGE_PROVIDER", "cloudflare").lowercase(),
                cloudflare = CloudflareConfig(
                    accountId = get("CF_ACCOUNT_ID", ""),
                    apiToken = get("CF_API_TOKEN", ""),
                    imageModel = get("CF_IMAGE_MODEL", "@cf/black-forest-labs/flux-1-schnell"),
                    steps = get("CF_IMAGE_STEPS", "4").toInt().coerceIn(1, 8),
                ),
                huggingFace = HuggingFaceConfig(
                    apiToken = get("HF_API_TOKEN", ""),
                    imageModel = get("HF_IMAGE_MODEL", "black-forest-labs/FLUX.1-schnell"),
                    baseUrl = get("HF_BASE_URL", "https://router.huggingface.co/hf-inference/models").trimEnd('/'),
                ),
                aiDailyQuota = get("AI_DAILY_QUOTA", "12").toInt(),
                timezone = ZoneId.of(get("APP_TIMEZONE", "Asia/Jakarta")),
                datasetDir = get("DATASET_DIR", "./datasets"),
                storageDir = get("STORAGE_DIR", "./storage"),
                seedOnStart = get("SEED_ON_START", "true").toBoolean(),
            )
        }
    }
}
