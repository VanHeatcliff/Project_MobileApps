package com.rindawn.backend.auth

import com.auth0.jwt.JWT
import com.auth0.jwt.JWTVerifier
import com.auth0.jwt.algorithms.Algorithm
import com.rindawn.backend.config.AppConfig
import java.security.MessageDigest
import java.security.SecureRandom
import java.time.Instant
import java.util.Base64
import java.util.Date
import java.util.UUID

class JwtService(private val config: AppConfig.JwtConfig) {

    private val algorithm = Algorithm.HMAC256(config.secret)
    private val random = SecureRandom()

    val verifier: JWTVerifier = JWT.require(algorithm)
        .withIssuer(config.issuer)
        .withAudience(config.audience)
        .build()

    val accessTtlSeconds: Long get() = config.accessTtlMinutes * 60

    fun createAccessToken(userId: UUID): String = JWT.create()
        .withIssuer(config.issuer)
        .withAudience(config.audience)
        .withSubject(userId.toString())
        .withIssuedAt(Date())
        .withExpiresAt(Date.from(Instant.now().plusSeconds(accessTtlSeconds)))
        .sign(algorithm)

    /** Refresh token = string acak; yang disimpan di DB hanya hash SHA-256-nya. */
    fun createRefreshToken(): String {
        val bytes = ByteArray(48).also(random::nextBytes)
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
    }

    fun refreshExpiry(): Instant = Instant.now().plusSeconds(config.refreshTtlDays * 86_400)

    companion object {
        fun sha256(value: String): String =
            MessageDigest.getInstance("SHA-256").digest(value.toByteArray())
                .joinToString("") { "%02x".format(it) }
    }
}
