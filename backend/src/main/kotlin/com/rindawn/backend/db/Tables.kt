package com.rindawn.backend.db

import com.rindawn.backend.common.GardenProfileDto
import com.rindawn.backend.common.KeyPoints
import com.rindawn.backend.common.ProfileSnapshot
import kotlinx.serialization.json.Json
import org.jetbrains.exposed.sql.Table
import org.jetbrains.exposed.sql.javatime.date
import org.jetbrains.exposed.sql.javatime.timestamp
import org.jetbrains.exposed.sql.json.jsonb

/**
 * Mapping Exposed ORM untuk skema Supabase Rindawn (13 tabel utama + 2 tabel pendukung).
 */

private val jsonConfig = Json { ignoreUnknownKeys = true; explicitNulls = false }

// ---------- Auth ----------
object Users : Table("users") {
    val id = uuid("id").autoGenerate()
    val fullName = varchar("full_name", 120)
    val email = varchar("email", 254)
    val passwordHash = varchar("password_hash", 100).nullable()
    val googleSub = varchar("google_sub", 64).nullable()
    val avatarUrl = text("avatar_url").nullable()
    val createdAt = timestamp("created_at")
    val updatedAt = timestamp("updated_at")
    override val primaryKey = PrimaryKey(id)
}

object RefreshTokens : Table("refresh_tokens") {
    val id = uuid("id").autoGenerate()
    val userId = uuid("user_id").references(Users.id)
    val tokenHash = char("token_hash", 64)
    val expiresAt = timestamp("expires_at")
    val revokedAt = timestamp("revoked_at").nullable()
    val createdAt = timestamp("created_at")
    override val primaryKey = PrimaryKey(id)
}

// ---------- Profil Pengguna + Kuota AI ----------
object ProfilPengguna : Table("profil_pengguna") {
    val userId = uuid("user_id").references(Users.id)
    val nama = text("nama").nullable()
    val bahasa = text("bahasa").nullable()
    val tier = text("tier")
    val batasGenerate = integer("batas_generate")
    val batasPrompt = integer("batas_prompt")
    val terpakaiGenerate = integer("terpakai_generate")
    val terpakaiPrompt = integer("terpakai_prompt")
    val tanggalReset = date("tanggal_reset")
    val profilTaman = jsonb<GardenProfileDto>("profil_taman", jsonConfig).nullable()
    val dibuat = timestamp("dibuat").nullable()
    override val primaryKey = PrimaryKey(userId)
}

// ---------- Master Data Dataset ----------
object Gaya : Table("gaya") {
    val id = text("id")
    val namaEn = text("nama_en")
    val namaId = text("nama_id")
    val atmosferUtama = text("atmosfer_utama")
    val atmosferPendukung = array<String>("atmosfer_pendukung")
    val kataKunci = array<String>("kata_kunci")
    val tampilChip = bool("tampil_chip")
    val urutanChip = integer("urutan_chip").nullable()
    override val primaryKey = PrimaryKey(id)
}

object Tanaman : Table("tanaman") {
    val plantId = text("plant_id")
    val namaLokal = text("nama_lokal")
    val namaEn = text("nama_en").nullable()
    val namaIlmiah = text("nama_ilmiah").nullable()
    val jenis = text("jenis").nullable()
    val peranTaman = text("peran_taman").nullable()
    val deskripsiSingkatEn = text("deskripsi_singkat_en").nullable()
    val deskripsiSingkatId = text("deskripsi_singkat_id").nullable()
    val lokasi = array<String>("lokasi")
    val ukuranTaman = array<String>("ukuran_taman")
    val cahaya = array<String>("cahaya")
    val atmosfer = array<String>("atmosfer")
    val tingkatPerawatan = text("tingkat_perawatan").nullable()
    val kebutuhanAir = text("kebutuhan_air").nullable()
    val iklim = text("iklim").nullable()
    val mediaTanam = array<String>("media_tanam").nullable()
    val ketahanan = array<String>("ketahanan").nullable()
    val warnaBunga = array<String>("warna_bunga").nullable()
    val warnaDaun = array<String>("warna_daun").nullable()
    val tinggiDewasaCm = integer("tinggi_dewasa_cm").nullable()
    val lebarTajukCm = integer("lebar_tajuk_cm").nullable()
    val jarakTanamCm = integer("jarak_tanam_cm").nullable()
    val kecepatanTumbuh = text("kecepatan_tumbuh").nullable()
    val musimBerbunga = text("musim_berbunga").nullable()
    val fotoTanaman = text("foto_tanaman").nullable()
    val caraRawatEn = text("cara_rawat_en").nullable()
    val caraRawatId = text("cara_rawat_id").nullable()
    val peringatanKeamanan = array<String>("peringatan_keamanan").nullable()
    val hargaMinimalRp = integer("harga_minimal_rp").nullable()
    val hargaMaksimalRp = integer("harga_maksimal_rp").nullable()
    override val primaryKey = PrimaryKey(plantId)
}

object Penjual : Table("penjual") {
    val penjualId = text("penjual_id")
    val namaPenjual = text("nama_penjual")
    val jenisPenjual = text("jenis_penjual").nullable()
    val kota = text("kota").nullable()
    val alamatSingkat = text("alamat_singkat").nullable()
    val deskripsiSingkat = text("deskripsi_singkat").nullable()
    val logoUrl = text("logo_url").nullable()
    val fotoSampulUrl = text("foto_sampul_url").nullable()
    val kontakWa = text("kontak_wa").nullable()
    val linkMarketplace = text("link_marketplace").nullable()
    val linkHalamanToko = text("link_halaman_toko").nullable()
    val statusMitra = text("status_mitra").nullable()
    val urutanSponsor = integer("urutan_sponsor").nullable()
    val labelTampil = text("label_tampil").nullable()
    val kodeReferral = text("kode_referral").nullable()
    val aktif = bool("aktif").nullable()
    val telepon = text("telepon").nullable()
    val latitude = double("latitude").nullable()
    val longitude = double("longitude").nullable()
    val ratingGoogle = decimal("rating_google", 3, 1).nullable()
    val jumlahUlasan = integer("jumlah_ulasan").nullable()
    val kategoriGoogle = text("kategori_google").nullable()
    override val primaryKey = PrimaryKey(penjualId)
}

object PenjualRingkasan : Table("penjual_ringkasan") {
    val penjualId = text("penjual_id")
    val namaPenjual = text("nama_penjual")
    val kota = text("kota").nullable()
    val alamatSingkat = text("alamat_singkat").nullable()
    val deskripsiSingkat = text("deskripsi_singkat").nullable()
    val fotoSampulUrl = text("foto_sampul_url").nullable()
    val ratingGoogle = decimal("rating_google", 3, 1).nullable()
    val jumlahUlasan = integer("jumlah_ulasan").nullable()
    val statusMitra = text("status_mitra").nullable()
    val labelTampil = text("label_tampil").nullable()
    val kontakWa = text("kontak_wa").nullable()
    val jumlahSpesies = long("jumlah_spesies")
    override val primaryKey = PrimaryKey(penjualId)
}

object TanamanPenjual : Table("tanaman_penjual") {
    val plantId = text("plant_id").references(Tanaman.plantId)
    val penjualId = text("penjual_id").references(Penjual.penjualId)
    val hargaRp = integer("harga_rp")
    val stok = integer("stok")
    val satuan = text("satuan").nullable()
    val tersedia = bool("tersedia").nullable()
    val linkProduk = text("link_produk").nullable()
    override val primaryKey = PrimaryKey(plantId, penjualId)
}

object Kontraktor : Table("kontraktor") {
    val kontraktorId = text("kontraktor_id")
    val namaKontraktor = text("nama_kontraktor")
    val kota = text("kota").nullable()
    val areaLayanan = text("area_layanan").nullable()
    val layanan = array<String>("layanan").nullable()
    val atmosferKeahlian = array<String>("atmosfer_keahlian").nullable()
    val ukuranProyek = array<String>("ukuran_proyek").nullable()
    val tarifMulaiRp = integer("tarif_mulai_rp").nullable()
    val satuanTarif = text("satuan_tarif").nullable()
    val deskripsiSingkat = text("deskripsi_singkat").nullable()
    val portofolioUrl = text("portofolio_url").nullable()
    val logoUrl = text("logo_url").nullable()
    val fotoSampulUrl = text("foto_sampul_url").nullable()
    val kontakWa = text("kontak_wa").nullable()
    val statusMitra = text("status_mitra").nullable()
    val urutanSponsor = integer("urutan_sponsor").nullable()
    val labelTampil = text("label_tampil").nullable()
    val kodeReferral = text("kode_referral").nullable()
    val aktif = bool("aktif").nullable()
    val website = text("website").nullable()
    val telepon = text("telepon").nullable()
    val latitude = double("latitude").nullable()
    val longitude = double("longitude").nullable()
    val ratingGoogle = decimal("rating_google", 3, 1).nullable()
    val jumlahUlasan = integer("jumlah_ulasan").nullable()
    val linkKontak = text("link_kontak").nullable()
    override val primaryKey = PrimaryKey(kontraktorId)
}

// ---------- Desain Tersimpan & Pilihan Tanaman ----------
object DesainTersimpan : Table("desain_tersimpan") {
    val id = uuid("id").autoGenerate()
    val userId = uuid("user_id").references(Users.id).nullable()
    val lang = text("lang")
    val judul = text("judul").nullable()
    val deskripsi = text("deskripsi").nullable()
    val tags = array<String>("tags").nullable()
    val inputTeks = text("input_teks").nullable()
    val panel = jsonb<ProfileSnapshot>("panel", jsonConfig).nullable()
    val keywords = jsonb<KeyPoints>("keywords", jsonConfig).nullable()
    val plantIds = array<String>("plant_ids").nullable()
    val gambarUrl = text("gambar_url").nullable()
    val status = text("status")
    val disimpan = bool("disimpan")
    val dibuat = timestamp("dibuat").nullable()
    override val primaryKey = PrimaryKey(id)
}

object UserSelectedPlants : Table("user_selected_plants") {
    val userId = uuid("user_id").references(Users.id)
    val plantId = text("plant_id").references(Tanaman.plantId)
    val addedAt = timestamp("added_at")
    override val primaryKey = PrimaryKey(userId, plantId)
}

// ---------- Log Klik Kontak Mitra ----------
object KlikKontak : Table("klik_kontak") {
    val id = long("id").autoIncrement()
    val userId = uuid("user_id").references(Users.id).nullable()
    val jenisMitra = text("jenis_mitra")
    val mitraId = text("mitra_id")
    val plantId = text("plant_id").references(Tanaman.plantId).nullable()
    val jenisKontak = text("jenis_kontak")
    val asalKlik = text("asal_klik").nullable()
    val kodeReferral = text("kode_referral").nullable()
    val waktu = timestamp("waktu").nullable()
    override val primaryKey = PrimaryKey(id)
}
