package com.rindawn.backend.auth

import at.favre.lib.crypto.bcrypt.BCrypt
import com.rindawn.backend.common.ApiException
import com.rindawn.backend.common.AuthResponse
import com.rindawn.backend.common.LoginRequest
import com.rindawn.backend.common.RegisterRequest
import com.rindawn.backend.common.UserDto
import com.rindawn.backend.db.ProfilPengguna
import com.rindawn.backend.db.RefreshTokens
import com.rindawn.backend.db.Users
import com.rindawn.backend.db.dbQuery
import io.ktor.http.HttpStatusCode
import org.jetbrains.exposed.sql.ResultRow
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import org.jetbrains.exposed.sql.and
import org.jetbrains.exposed.sql.insert
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.update
import java.time.Instant
import java.util.UUID

class AuthService(
    private val jwt: JwtService,
    private val google: GoogleTokenVerifier,
) {
    private val emailRegex = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    suspend fun register(req: RegisterRequest): AuthResponse {
        val email = req.email.trim().lowercase()
        val name = req.fullName.trim()
        if (name.isBlank() || name.length > 120) throw ApiException.badRequest("Nama lengkap wajib diisi (maks 120 karakter).")
        if (!emailRegex.matches(email)) throw ApiException.badRequest("Format email tidak valid.", "INVALID_EMAIL")
        if (req.password.length < 6) throw ApiException.badRequest("Kata sandi minimal 6 karakter.", "WEAK_PASSWORD")

        val hash = BCrypt.withDefaults().hashToString(12, req.password.toCharArray())
        val userId = dbQuery {
            val exists = Users.selectAll().where { Users.email eq email }.any()
            if (exists) throw ApiException.conflict("Email sudah terdaftar.", "EMAIL_TAKEN")
            val now = Instant.now()
            Users.insert {
                it[Users.fullName] = name
                it[Users.email] = email
                it[passwordHash] = hash
                it[createdAt] = now
                it[updatedAt] = now
            }[Users.id]
        }
        return issueTokens(userId)
    }

    suspend fun login(req: LoginRequest): AuthResponse {
        val email = req.email.trim().lowercase()
        val row = dbQuery { Users.selectAll().where { Users.email eq email }.singleOrNull() }
        val hash = row?.get(Users.passwordHash)
        val ok = hash != null && BCrypt.verifyer().verify(req.password.toCharArray(), hash).verified
        if (!ok) throw ApiException(HttpStatusCode.Unauthorized, "INVALID_CREDENTIALS", "Email atau kata sandi salah.")
        return issueTokens(row!![Users.id])
    }

    suspend fun loginWithGoogle(idToken: String): AuthResponse {
        val identity = google.verify(idToken)
        val email = identity.email.lowercase()
        val userId = dbQuery {
            val bySub = Users.selectAll().where { Users.googleSub eq identity.sub }.singleOrNull()
            val byEmail = bySub ?: Users.selectAll().where { Users.email eq email }.singleOrNull()
            when {
                byEmail != null -> {
                    val id = byEmail[Users.id]
                    // Tautkan akun email lama dengan akun Google.
                    Users.update({ Users.id eq id }) {
                        it[googleSub] = identity.sub
                        if (byEmail[avatarUrl] == null) it[avatarUrl] = identity.picture
                        it[updatedAt] = Instant.now()
                    }
                    id
                }
                else -> {
                    val now = Instant.now()
                    Users.insert {
                        it[fullName] = identity.name ?: email.substringBefore('@')
                        it[Users.email] = email
                        it[googleSub] = identity.sub
                        it[avatarUrl] = identity.picture
                        it[createdAt] = now
                        it[updatedAt] = now
                    }[Users.id]
                }
            }
        }
        return issueTokens(userId)
    }

    /** Rotasi refresh token: token lama dicabut, token baru diterbitkan. */
    suspend fun refresh(refreshToken: String): AuthResponse {
        val hash = JwtService.sha256(refreshToken)
        val userId = dbQuery {
            val row = RefreshTokens.selectAll().where {
                (RefreshTokens.tokenHash eq hash) and RefreshTokens.revokedAt.isNull()
            }.singleOrNull() ?: throw ApiException.unauthorized(code = "INVALID_REFRESH_TOKEN")
            if (row[RefreshTokens.expiresAt].isBefore(Instant.now())) throw ApiException.unauthorized(code = "INVALID_REFRESH_TOKEN")
            RefreshTokens.update({ RefreshTokens.id eq row[RefreshTokens.id] }) { it[revokedAt] = Instant.now() }
            row[RefreshTokens.userId]
        }
        return issueTokens(userId)
    }

    suspend fun logout(refreshToken: String) {
        val hash = JwtService.sha256(refreshToken)
        dbQuery {
            RefreshTokens.update({ RefreshTokens.tokenHash eq hash }) { it[revokedAt] = Instant.now() }
        }
    }

    suspend fun me(userId: UUID): UserDto = dbQuery {
        Users.selectAll().where { Users.id eq userId }.singleOrNull()?.toUserDto()
            ?: throw ApiException.unauthorized()
    }

    private suspend fun issueTokens(userId: UUID): AuthResponse {
        val refresh = jwt.createRefreshToken()
        return dbQuery {
            RefreshTokens.insert {
                it[RefreshTokens.userId] = userId
                it[tokenHash] = JwtService.sha256(refresh)
                it[expiresAt] = jwt.refreshExpiry()
                it[createdAt] = Instant.now()
            }
            val user = Users.selectAll().where { Users.id eq userId }.single().toUserDto()
            val hasProfile = ProfilPengguna.selectAll().where { ProfilPengguna.userId eq userId }
                .singleOrNull()?.get(ProfilPengguna.profilTaman) != null
            AuthResponse(
                accessToken = jwt.createAccessToken(userId),
                refreshToken = refresh,
                expiresIn = jwt.accessTtlSeconds,
                user = user,
                hasGardenProfile = hasProfile,
            )
        }
    }

    private fun ResultRow.toUserDto() = UserDto(
        id = this[Users.id].toString(),
        email = this[Users.email],
        name = this[Users.fullName],
        avatarUrl = this[Users.avatarUrl],
    )
}
