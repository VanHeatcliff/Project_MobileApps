package com.rindawn.backend.profile

import com.rindawn.backend.common.ApiException
import com.rindawn.backend.common.GardenProfileDto
import com.rindawn.backend.common.ProfileSnapshot
import com.rindawn.backend.common.Vocab
import com.rindawn.backend.db.GardenProfiles
import com.rindawn.backend.db.dbQuery
import org.jetbrains.exposed.sql.ResultRow
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.upsert
import java.time.Instant
import java.util.UUID

class ProfileService {

    suspend fun get(userId: UUID): GardenProfileDto? = dbQuery {
        GardenProfiles.selectAll().where { GardenProfiles.userId eq userId }.singleOrNull()?.toDto()
    }

    suspend fun upsert(userId: UUID, dto: GardenProfileDto): GardenProfileDto {
        validate(dto)
        val customSize = if (dto.size == "custom") dto.customSizeText?.trim()?.take(60) else null
        dbQuery {
            GardenProfiles.upsert {
                it[GardenProfiles.userId] = userId
                it[location] = dto.location
                it[size] = dto.size
                it[customSizeText] = customSize
                it[sunlight] = dto.sunlight
                it[atmosphere] = dto.atmosphere
                it[maintenance] = dto.maintenance
                it[city] = dto.city?.trim()?.take(100)
                it[latitude] = dto.latitude
                it[longitude] = dto.longitude
                it[updatedAt] = Instant.now()
            }
        }
        return get(userId)!!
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

    private fun ResultRow.toDto() = GardenProfileDto(
        location = this[GardenProfiles.location],
        size = this[GardenProfiles.size],
        customSizeText = this[GardenProfiles.customSizeText],
        sunlight = this[GardenProfiles.sunlight],
        atmosphere = this[GardenProfiles.atmosphere],
        maintenance = this[GardenProfiles.maintenance],
        city = this[GardenProfiles.city],
        latitude = this[GardenProfiles.latitude],
        longitude = this[GardenProfiles.longitude],
    )
}

fun GardenProfileDto?.toSnapshot(): ProfileSnapshot? = this?.let {
    ProfileSnapshot(it.location, it.size, it.customSizeText, it.sunlight, it.atmosphere, it.maintenance, it.city)
}
