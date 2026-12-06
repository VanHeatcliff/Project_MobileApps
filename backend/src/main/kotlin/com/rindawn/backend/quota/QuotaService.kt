package com.rindawn.backend.quota

import com.rindawn.backend.common.ApiException
import com.rindawn.backend.common.QuotaDto
import com.rindawn.backend.db.SupabaseFunctions
import com.rindawn.backend.db.dbQuery
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

/**
 * Kuota AI per user dikelola penuh oleh fungsi PostgreSQL di Supabase:
 * - Free: 3 generate & 6 prompt per hari
 * - Paid (Pro): 15 generate & 30 prompt per hari
 * - Reset otomatis setiap hari di sisi database.
 */
class QuotaService(private val zone: ZoneId) {

    suspend fun get(userId: UUID): QuotaDto = dbQuery { toDto(SupabaseFunctions.sisaKuota(userId)) }

    /** Potong kuota `'prompt'` atau `'generate'`. Melempar 429 bila kuota habis. */
    suspend fun consume(userId: UUID, jenis: String): QuotaDto = dbQuery {
        val ok = SupabaseFunctions.pakaiKuota(userId, jenis)
        if (!ok) throw ApiException.quotaExceeded()
        toDto(SupabaseFunctions.sisaKuota(userId))
    }

    /** Kembalikan kuota `'prompt'` atau `'generate'` bila proses gagal. */
    suspend fun refund(userId: UUID, jenis: String) = dbQuery {
        SupabaseFunctions.kembalikanKuota(userId, jenis)
    }

    /** Simulasi upgrade ke Pro (demo tanpa pembayaran). */
    suspend fun simulateUpgrade(userId: UUID): QuotaDto = dbQuery {
        SupabaseFunctions.simulasiUpgrade(userId)
        toDto(SupabaseFunctions.sisaKuota(userId))
    }

    /** Simulasi downgrade kembali ke Free (demo). */
    suspend fun simulateDowngrade(userId: UUID): QuotaDto = dbQuery {
        SupabaseFunctions.simulasiDowngrade(userId)
        toDto(SupabaseFunctions.sisaKuota(userId))
    }

    private fun toDto(q: SupabaseFunctions.DbQuota): QuotaDto {
        val isPro = q.tier.equals("paid", ignoreCase = true) || q.tier.equals("pro", ignoreCase = true)
        val genTotal = if (isPro) 15 else 3
        val promptTotal = if (isPro) 30 else 6
        val resetAt = LocalDate.now(zone).plusDays(1).atStartOfDay(zone).toInstant().toString()
        return QuotaDto(
            quotaRemaining = q.sisaGenerate.coerceAtLeast(0),
            quotaTotal = genTotal,
            resetAt = resetAt,
            promptRemaining = q.sisaPrompt.coerceAtLeast(0),
            promptTotal = promptTotal,
            tier = q.tier,
        )
    }
}
