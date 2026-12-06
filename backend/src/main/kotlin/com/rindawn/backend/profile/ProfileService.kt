package com.rindawn.backend.profile

import com.rindawn.backend.common.ApiException
import com.rindawn.backend.common.GardenProfileDto
import com.rindawn.backend.common.ProfileSnapshot
import com.rindawn.backend.common.Vocab
import com.rindawn.backend.db.ProfilPengguna
import com.rindawn.backend.db.Users
import com.rindawn.backend.db.dbQuery
import org.jetbrains.exposed.sql.insert
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.update
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

/**
 * Menyimpan dan membaca preferensi taman user pada kolom `profil_pengguna.profil_taman` (JSONB).
 * Baris `profil_pengguna` otomatis dibuat oleh trigger `buat_profil_dari_users()` saat user mendaftar.
 */
class ProfileService(private val zone: ZoneId) {

    suspend fun get(userId: UUID): GardenProfileDto? = dbQuery {
        ProfilPengguna.selectAll().where { ProfilPengguna.userId eq userId }
            .singleOrNull()?.get(ProfilPengguna.profilTaman)
    }

    suspend fun upsert(userId: UUID, dto: GardenProfileDto): GardenProfileDto {
        validate(dto)
        val clean = dto.copy(
            customSizeText = if (dto.size == "custom") dto.customSizeText?.trim()?.take(60) else null,
            city = dto.city?.trim()?.take(100),
        )
        dbQuery {
            val existing = ProfilPengguna.selectAll().where { ProfilPengguna.userId eq userId }.singleOrNull()
            if (existing == null) {
                val userName = Users.selectAll().where { Users.id eq userId }.singleOrNull()?.get(Users.fullName)
                ProfilPengguna.insert {
                    it[ProfilPengguna.userId] = userId
                    it[nama] = userName
                    it[bahasa] = "en"
                    it[tier] = "free"
                    it[batasGenerate] = 3
                    it[batasPrompt] = 6
                    it[terpakaiGenerate] = 0
                    it[terpakaiPrompt] = 0
                    it[tanggalReset] = LocalDate.now(zone)
                    it[profilTaman] = clean
                    it[dibuat] = Instant.now()
                }
            } else {
                ProfilPengguna.update({ ProfilPengguna.userId eq userId }) {
                    it[profilTaman] = clean
                }
            }
        }
        return clean
    }

    private fun validate(dto: GardenProfileDto) {
        fun check(value: String?, allowed: Set<String>, field: String) {
            if (value != null && value !in allowed) throw ApiException.badRequest("Nilai '$field' tidak valid: $value")
        }
        check(dto.location, Vocab.LOCATIONS, "location")
        check(dto.size, Vocab.SIZES, "size")
        check(dto.sunlight, Vocab.SUNLIGHT, "sunlight")
        check(dto.atmosphere, Vocab.ATMOSPHERES, "atmosphere")
        check(dto.maintenance, Vocab.MAINTENANCE, "maintenance")
    }
}

fun GardenProfileDto?.toSnapshot(): ProfileSnapshot? = this?.let {
    ProfileSnapshot(it.location, it.size, it.customSizeText, it.sunlight, it.atmosphere, it.maintenance, it.city)
}
