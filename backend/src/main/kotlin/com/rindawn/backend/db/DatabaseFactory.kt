package com.rindawn.backend.db

import com.rindawn.backend.config.AppConfig
import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import kotlinx.coroutines.Dispatchers
import org.jetbrains.exposed.sql.Database
import org.jetbrains.exposed.sql.transactions.experimental.newSuspendedTransaction
import org.slf4j.LoggerFactory

object DatabaseFactory {

    private val log = LoggerFactory.getLogger(DatabaseFactory::class.java)

    fun init(config: AppConfig.DbConfig) {
        val dataSource = HikariDataSource(
            HikariConfig().apply {
                jdbcUrl = config.url
                username = config.user
                password = config.password
                maximumPoolSize = config.poolSize
                isAutoCommit = false
                transactionIsolation = "TRANSACTION_READ_COMMITTED"
                validate()
            },
        )

        // Pastikan hanya 2 tabel pendukung (JWT refresh token & pilihan tanaman '+') tersedia
        // tanpa menyentuh atau menimpa 13 tabel utama milik skema Rindawn di Supabase.
        ensureSupportTables(dataSource)
        Database.connect(dataSource)
    }

    private fun ensureSupportTables(dataSource: HikariDataSource) {
        val ddl = listOf(
            """
            CREATE TABLE IF NOT EXISTS refresh_tokens (
                id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                user_id     UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
                token_hash  CHAR(64) NOT NULL UNIQUE,
                expires_at  TIMESTAMPTZ NOT NULL,
                revoked_at  TIMESTAMPTZ,
                created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
            )
            """.trimIndent(),
            "CREATE INDEX IF NOT EXISTS ix_refresh_tokens_user ON refresh_tokens (user_id)",
            """
            CREATE TABLE IF NOT EXISTS user_selected_plants (
                user_id   UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
                plant_id  TEXT NOT NULL REFERENCES tanaman (plant_id) ON DELETE CASCADE,
                added_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
                PRIMARY KEY (user_id, plant_id)
            )
            """.trimIndent(),
            "ALTER TABLE IF EXISTS refresh_tokens ENABLE ROW LEVEL SECURITY",
            "ALTER TABLE IF EXISTS user_selected_plants ENABLE ROW LEVEL SECURITY",
        )
        dataSource.connection.use { conn ->
            conn.createStatement().use { st ->
                ddl.forEach { st.execute(it) }
            }
            conn.commit()
        }
        log.info("Database terhubung & tabel pendukung (refresh_tokens, user_selected_plants) siap.")
    }
}

/** Jalankan query Exposed di thread IO. */
suspend fun <T> dbQuery(block: suspend () -> T): T =
    newSuspendedTransaction(Dispatchers.IO) { block() }
