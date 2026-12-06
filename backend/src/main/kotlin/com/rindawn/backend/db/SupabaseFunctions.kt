package com.rindawn.backend.db

import com.rindawn.backend.common.ApiException
import com.rindawn.backend.common.PlantSellerDto
import io.ktor.http.HttpStatusCode
import org.jetbrains.exposed.sql.transactions.TransactionManager
import org.postgresql.util.PSQLException
import java.sql.Connection
import java.util.Locale
import java.util.UUID

/**
 * Wrapper JDBC untuk seluruh fungsi PostgreSQL yang disediakan di Supabase Rindawn:
 * - rekomendasi_dari_keywords(p_kw jsonb, p_min int, p_maks int)
 * - penjual_untuk_rekomendasi(p_plant_ids text[], p_maks int)
 * - kontraktor_untuk_rekomendasi(p_atmosfer text[], p_ukuran text, p_maks int)
 * - daftar_penjual(p_plant_id text, p_maks int)
 * - pakai_kuota / sisa_kuota / kembalikan_kuota / simulasi_upgrade / simulasi_downgrade
 *
 * Semua fungsi harus dipanggil di dalam `dbQuery {}`.
 */
object SupabaseFunctions {

    data class DbPlantRecommendation(
        val plantId: String,
        val namaLokal: String,
        val namaEn: String?,
        val jenis: String?,
        val peranTaman: String?,
        val deskripsiSingkatEn: String?,
        val deskripsiSingkatId: String?,
        val fotoTanaman: String?,
        val skor: Int,
        val persenCocok: Int,
        val cocokPenuh: Boolean,
    )

    data class DbSellerRecommendation(
        val penjualId: String,
        val namaPenjual: String,
        val kota: String?,
        val fotoSampulUrl: String?,
        val statusMitra: String?,
        val labelTampil: String?,
        val ratingGoogle: Double?,
        val kontakWa: String?,
        val kodeReferral: String?,
        val jumlahTanamanCocok: Int,
        val plantIdsTersedia: List<String>,
        val stokHabis: Boolean,
    )

    data class DbContractorRecommendation(
        val kontraktorId: String,
        val namaKontraktor: String,
        val kota: String?,
        val fotoSampulUrl: String?,
        val layanan: List<String>,
        val tarifMulaiRp: Int?,
        val satuanTarif: String?,
        val linkKontak: String?,
        val kodeReferral: String?,
        val statusMitra: String?,
        val labelTampil: String?,
        val ratingGoogle: Double?,
        val cocok: Boolean,
    )

    data class DbQuota(
        val sisaGenerate: Int,
        val sisaPrompt: Int,
        val tier: String,
    )

    /** Untuk thumbnail daftar tanaman, ganti `/foto/` menjadi `/thumb/` sesuai spesifikasi Storage Supabase. */
    fun toThumbUrl(url: String?): String? = url?.replace("/foto/", "/thumb/")

    private fun jdbc(): Connection =
        TransactionManager.current().connection.connection as Connection

    /**
     * Memanggil `SELECT * FROM rekomendasi_dari_keywords(?::jsonb, ?, ?)`.
     * Menangkap PSQLException dengan sqlState `P0001` (`INPUT_KOSONG` / `INPUT_TIDAK_DIKENALI`)
     * dan mengubahnya menjadi HTTP 400 dengan pesan dari `HINT`.
     */
    fun rekomendasiDariKeywords(keywordsJson: String, min: Int = 5, max: Int = 30): List<DbPlantRecommendation> {
        val sql = "SELECT plant_id, nama_lokal, nama_en, jenis, peran_taman, " +
            "deskripsi_singkat_en, deskripsi_singkat_id, foto_tanaman, skor, persen_cocok, cocok_penuh " +
            "FROM rekomendasi_dari_keywords(?::jsonb, ?, ?)"
        return try {
            jdbc().prepareStatement(sql).use { ps ->
                ps.setString(1, keywordsJson)
                ps.setInt(2, min)
                ps.setInt(3, max)
                ps.executeQuery().use { rs ->
                    buildList {
                        while (rs.next()) {
                            add(
                                DbPlantRecommendation(
                                    plantId = rs.getString("plant_id"),
                                    namaLokal = rs.getString("nama_lokal"),
                                    namaEn = rs.getString("nama_en"),
                                    jenis = rs.getString("jenis"),
                                    peranTaman = rs.getString("peran_taman"),
                                    deskripsiSingkatEn = rs.getString("deskripsi_singkat_en"),
                                    deskripsiSingkatId = rs.getString("deskripsi_singkat_id"),
                                    fotoTanaman = rs.getString("foto_tanaman"),
                                    skor = rs.getInt("skor"),
                                    persenCocok = rs.getInt("persen_cocok"),
                                    cocokPenuh = rs.getBoolean("cocok_penuh"),
                                ),
                            )
                        }
                    }
                }
            }
        } catch (e: PSQLException) {
            if (e.sqlState == "P0001") {
                val rawCode = e.serverErrorMessage?.message?.trim().orEmpty()
                val code = if (rawCode.contains("INPUT_TIDAK_DIKENALI")) "INPUT_TIDAK_DIKENALI" else "INPUT_KOSONG"
                val hint = e.serverErrorMessage?.hint?.takeIf { it.isNotBlank() }
                    ?: e.serverErrorMessage?.message
                    ?: "Input kebutuhan taman belum cukup spesifik."
                throw ApiException(HttpStatusCode.BadRequest, code, hint)
            }
            throw e
        }
    }

    /** Urutan sudah diatur di database (mitra paid/Recommended by us di atas). JANGAN diurutkan ulang. */
    fun penjualUntukRekomendasi(plantIds: List<String>, max: Int = 5): List<DbSellerRecommendation> {
        val sql = "SELECT penjual_id, nama_penjual, kota, foto_sampul_url, status_mitra, label_tampil, " +
            "rating_google, kontak_wa, kode_referral, jumlah_tanaman_cocok, plant_ids_tersedia, stok_habis " +
            "FROM penjual_untuk_rekomendasi(?, ?)"
        val conn = jdbc()
        val pgArray = conn.createArrayOf("text", plantIds.toTypedArray())
        return try {
            conn.prepareStatement(sql).use { ps ->
                ps.setArray(1, pgArray)
                ps.setInt(2, max)
                ps.executeQuery().use { rs ->
                    buildList {
                        while (rs.next()) {
                            val idsArr = (rs.getArray("plant_ids_tersedia")?.array as? Array<*>)
                                ?.mapNotNull { it?.toString() }.orEmpty()
                            add(
                                DbSellerRecommendation(
                                    penjualId = rs.getString("penjual_id"),
                                    namaPenjual = rs.getString("nama_penjual"),
                                    kota = rs.getString("kota"),
                                    fotoSampulUrl = rs.getString("foto_sampul_url"),
                                    statusMitra = rs.getString("status_mitra"),
                                    labelTampil = rs.getString("label_tampil"),
                                    ratingGoogle = rs.getBigDecimal("rating_google")?.toDouble(),
                                    kontakWa = rs.getString("kontak_wa"),
                                    kodeReferral = rs.getString("kode_referral"),
                                    jumlahTanamanCocok = rs.getInt("jumlah_tanaman_cocok"),
                                    plantIdsTersedia = idsArr,
                                    stokHabis = rs.getBoolean("stok_habis"),
                                ),
                            )
                        }
                    }
                }
            }
        } finally {
            pgArray.free()
        }
    }

    /** Urutan sudah diatur di database (mitra paid/Recommended by us di atas). JANGAN diurutkan ulang. */
    fun kontraktorUntukRekomendasi(atmosfer: List<String>, ukuran: String?, max: Int = 5): List<DbContractorRecommendation> {
        val sql = "SELECT kontraktor_id, nama_kontraktor, kota, foto_sampul_url, layanan, tarif_mulai_rp, " +
            "satuan_tarif, link_kontak, kode_referral, status_mitra, label_tampil, rating_google, cocok " +
            "FROM kontraktor_untuk_rekomendasi(?, ?, ?)"
        val conn = jdbc()
        val pgArray = if (atmosfer.isNotEmpty()) conn.createArrayOf("text", atmosfer.toTypedArray()) else null
        return try {
            conn.prepareStatement(sql).use { ps ->
                if (pgArray != null) ps.setArray(1, pgArray) else ps.setNull(1, java.sql.Types.ARRAY)
                if (ukuran != null) ps.setString(2, ukuran) else ps.setNull(2, java.sql.Types.VARCHAR)
                ps.setInt(3, max)
                ps.executeQuery().use { rs ->
                    buildList {
                        while (rs.next()) {
                            val services = (rs.getArray("layanan")?.array as? Array<*>)
                                ?.mapNotNull { it?.toString() }.orEmpty()
                            add(
                                DbContractorRecommendation(
                                    kontraktorId = rs.getString("kontraktor_id"),
                                    namaKontraktor = rs.getString("nama_kontraktor"),
                                    kota = rs.getString("kota"),
                                    fotoSampulUrl = rs.getString("foto_sampul_url"),
                                    layanan = services,
                                    tarifMulaiRp = rs.getObject("tarif_mulai_rp")?.let { (it as Number).toInt() },
                                    satuanTarif = rs.getString("satuan_tarif"),
                                    linkKontak = rs.getString("link_kontak"),
                                    kodeReferral = rs.getString("kode_referral"),
                                    statusMitra = rs.getString("status_mitra"),
                                    labelTampil = rs.getString("label_tampil"),
                                    ratingGoogle = rs.getBigDecimal("rating_google")?.toDouble(),
                                    cocok = rs.getBoolean("cocok"),
                                ),
                            )
                        }
                    }
                }
            }
        } finally {
            pgArray?.free()
        }
    }

    /** Daftar penjual untuk satu tanaman (`daftar_penjual(plant_id, p_maks)`). */
    fun daftarPenjual(plantId: String, max: Int = 10): List<PlantSellerDto> {
        val sql = "SELECT penjual_id, nama_penjual, alamat_singkat, harga_rp, stok, satuan, " +
            "link_produk, kode_referral, status_mitra, label_tampil, rating_google " +
            "FROM daftar_penjual(?, ?)"
        return jdbc().prepareStatement(sql).use { ps ->
            ps.setString(1, plantId)
            ps.setInt(2, max)
            ps.executeQuery().use { rs ->
                buildList {
                    while (rs.next()) {
                        add(
                            PlantSellerDto(
                                id = rs.getString("penjual_id"),
                                name = rs.getString("nama_penjual"),
                                address = rs.getString("alamat_singkat"),
                                priceIdr = rs.getInt("harga_rp"),
                                stock = rs.getInt("stok"),
                                unit = rs.getString("satuan") ?: "pcs",
                                productUrl = rs.getString("link_produk"),
                                referralCode = rs.getString("kode_referral"),
                                statusMitra = rs.getString("status_mitra") ?: "free",
                                badge = rs.getString("label_tampil"),
                                rating = rs.getBigDecimal("rating_google")?.toDouble()
                                    ?.let { "%.1f".format(Locale.US, it) } ?: "-",
                            ),
                        )
                    }
                }
            }
        }
    }

    fun sisaKuota(userId: UUID): DbQuota {
        val sql = "SELECT sisa_generate, sisa_prompt, tier FROM sisa_kuota(?::uuid)"
        return jdbc().prepareStatement(sql).use { ps ->
            ps.setString(1, userId.toString())
            ps.executeQuery().use { rs ->
                if (rs.next()) {
                    DbQuota(
                        sisaGenerate = rs.getInt("sisa_generate"),
                        sisaPrompt = rs.getInt("sisa_prompt"),
                        tier = rs.getString("tier") ?: "free",
                    )
                } else {
                    DbQuota(3, 6, "free")
                }
            }
        }
    }

    fun pakaiKuota(userId: UUID, jenis: String): Boolean {
        val sql = "SELECT pakai_kuota(?::uuid, ?)"
        return jdbc().prepareStatement(sql).use { ps ->
            ps.setString(1, userId.toString())
            ps.setString(2, jenis)
            ps.executeQuery().use { rs -> rs.next() && rs.getBoolean(1) }
        }
    }

    fun kembalikanKuota(userId: UUID, jenis: String) {
        val sql = "SELECT kembalikan_kuota(?::uuid, ?)"
        jdbc().prepareStatement(sql).use { ps ->
            ps.setString(1, userId.toString())
            ps.setString(2, jenis)
            ps.executeQuery().close()
        }
    }

    fun simulasiUpgrade(userId: UUID) {
        jdbc().prepareStatement("SELECT simulasi_upgrade(?::uuid)").use { ps ->
            ps.setString(1, userId.toString())
            ps.executeQuery().close()
        }
    }

    fun simulasiDowngrade(userId: UUID) {
        jdbc().prepareStatement("SELECT simulasi_downgrade(?::uuid)").use { ps ->
            ps.setString(1, userId.toString())
            ps.executeQuery().close()
        }
    }
}
