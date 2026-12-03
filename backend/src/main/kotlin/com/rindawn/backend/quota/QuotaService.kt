package com.rindawn.backend.quota

import com.rindawn.backend.common.ApiException
import com.rindawn.backend.common.QuotaDto
import com.rindawn.backend.db.AiQuotas
import com.rindawn.backend.db.dbQuery
import org.jetbrains.exposed.sql.insert
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.update
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

/** Kuota token AI harian per user, di-reset setiap tengah malam zona APP_TIMEZONE. */
class QuotaService(private val dailyQuota: Int, private val zone: ZoneId) {

    suspend fun get(userId: UUID): QuotaDto = dbQuery { currentRow(userId) }

    /** Harus dipanggil di dalam `dbQuery {}`. Melempar 429 bila kuota habis. */
    fun consumeInTransaction(userId: UUID): QuotaDto {
        val q = currentRow(userId)
        if (q.quotaRemaining <= 0) throw ApiException.quotaExceeded()
        AiQuotas.update({ AiQuotas.userId eq userId }) {
            it[quotaUsed] = q.quotaTotal - q.quotaRemaining + 1
        }
        return q.copy(quotaRemaining = q.quotaRemaining - 1)
    }

    /** Kembalikan 1 token (mis. bila proses generate gagal total). */
    suspend fun refund(userId: UUID) = dbQuery {
        val q = currentRow(userId)
        val used = q.quotaTotal - q.quotaRemaining
        if (used > 0) AiQuotas.update({ AiQuotas.userId eq userId }) { it[quotaUsed] = used - 1 }
    }

    private fun currentRow(userId: UUID): QuotaDto {
        val today = LocalDate.now(zone)
        val row = AiQuotas.selectAll().where { AiQuotas.userId eq userId }.forUpdate().singleOrNull()
        val (total, used) = when {
            row == null -> {
                AiQuotas.insert {
                    it[AiQuotas.userId] = userId
                    it[quotaTotal] = dailyQuota
                    it[quotaUsed] = 0
                    it[periodStart] = today
                }
                dailyQuota to 0
            }
            row[AiQuotas.periodStart].isBefore(today) -> {
                AiQuotas.update({ AiQuotas.userId eq userId }) {
                    it[quotaTotal] = dailyQuota
                    it[quotaUsed] = 0
                    it[periodStart] = today
                }
                dailyQuota to 0
            }
            else -> row[AiQuotas.quotaTotal] to row[AiQuotas.quotaUsed]
        }
        val resetAt = today.plusDays(1).atStartOfDay(zone).toInstant().toString()
        return QuotaDto(quotaRemaining = (total - used).coerceAtLeast(0), quotaTotal = total, resetAt = resetAt)
    }
}
