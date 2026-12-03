package com.rindawn.backend.auth

import com.rindawn.backend.common.ApiException
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.http.isSuccess
import kotlinx.serialization.Serializable

/**
 * Verifikasi Google ID token (dari Credential Manager di Android)
 * memakai endpoint resmi `tokeninfo` milik Google.
 */
class GoogleTokenVerifier(
    private val http: HttpClient,
    private val clientId: String,
) {
    @Serializable
    data class GoogleIdentity(
        val sub: String,
        val email: String,
        val name: String? = null,
        val picture: String? = null,
        val aud: String? = null,
        val email_verified: String? = null,
    )

    suspend fun verify(idToken: String): GoogleIdentity {
        if (clientId.isBlank()) {
            throw ApiException.badRequest("Google Sign-In belum dikonfigurasi di server (GOOGLE_CLIENT_ID).", "GOOGLE_NOT_CONFIGURED")
        }
        val response = http.get("https://oauth2.googleapis.com/tokeninfo") { parameter("id_token", idToken) }
        if (!response.status.isSuccess()) throw ApiException.unauthorized("Token Google tidak valid.", "INVALID_GOOGLE_TOKEN")
        val identity = response.body<GoogleIdentity>()
        if (identity.aud != clientId) throw ApiException.unauthorized("Token Google bukan untuk aplikasi ini.", "INVALID_GOOGLE_TOKEN")
        if (identity.email_verified != "true") throw ApiException.unauthorized("Email Google belum terverifikasi.", "INVALID_GOOGLE_TOKEN")
        return identity
    }
}
