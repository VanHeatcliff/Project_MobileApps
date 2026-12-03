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
    val gemini: GeminiConfig,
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

    data class GeminiConfig(val apiKey: String, val imageModel: String, val baseUrl: String) {
        val isEnabled: Boolean get() = apiKey.isNotBlank()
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
                publicBaseUrl = get("PUBLIC_BASE_URL", "http://10.0.2.2:8080").trimEnd('/'),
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
                gemini = GeminiConfig(
                    apiKey = get("GEMINI_API_KEY", ""),
                    imageModel = get("GEMINI_IMAGE_MODEL", "gemini-2.5-flash-image"),
                    baseUrl = get("GEMINI_BASE_URL", "https://generativelanguage.googleapis.com/v1beta").trimEnd('/'),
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
