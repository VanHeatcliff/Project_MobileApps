package com.rindawn.backend.common

import io.ktor.http.HttpStatusCode
import kotlinx.serialization.Serializable

/** Format error seragam untuk seluruh API: `{ "code": "...", "message": "..." }`. */
@Serializable
data class ErrorResponse(val code: String, val message: String)

class ApiException(
    val status: HttpStatusCode,
    val code: String,
    override val message: String,
) : RuntimeException(message) {
    companion object {
        fun badRequest(message: String, code: String = "VALIDATION_ERROR") =
            ApiException(HttpStatusCode.UnprocessableEntity, code, message)

        fun unauthorized(message: String = "Sesi Anda telah berakhir, silakan masuk kembali.", code: String = "UNAUTHORIZED") =
            ApiException(HttpStatusCode.Unauthorized, code, message)

        fun notFound(message: String, code: String = "NOT_FOUND") =
            ApiException(HttpStatusCode.NotFound, code, message)

        fun conflict(message: String, code: String) =
            ApiException(HttpStatusCode.Conflict, code, message)

        fun quotaExceeded() =
            ApiException(HttpStatusCode.TooManyRequests, "QUOTA_EXCEEDED", "Token AI Anda sudah habis.")
    }
}
