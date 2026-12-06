package com.rindawn.backend.catalog

import com.rindawn.backend.db.Gaya
import com.rindawn.backend.db.Kontraktor
import com.rindawn.backend.db.Penjual
import com.rindawn.backend.db.Tanaman
import com.rindawn.backend.db.TanamanPenjual
import com.rindawn.backend.recommendation.ContractorRecord
import com.rindawn.backend.recommendation.NurseryRecord
import com.rindawn.backend.recommendation.PlantRecord
import org.jetbrains.exposed.sql.ResultRow
import org.jetbrains.exposed.sql.and
import org.jetbrains.exposed.sql.or
import org.jetbrains.exposed.sql.selectAll

/**
 * Akses data master dari skema Supabase Rindawn (`tanaman`, `penjual`, `tanaman_penjual`, `kontraktor`, `gaya`).
 * Semua fungsi dipanggil di dalam `dbQuery {}`.
 */
class CatalogRepository {

    fun activePlants(): List<PlantRecord> =
        Tanaman.selectAll().map { it.toPlant() }

    fun plantsByIds(ids: Collection<String>): Map<String, PlantRecord> =
        if (ids.isEmpty()) emptyMap()
        else Tanaman.selectAll().where { Tanaman.plantId inList ids }.associate { it[Tanaman.plantId] to it.toPlant() }

    /** Mapping gaya (mis. `japanese` -> `[minimalist, natural]`) dari tabel `gaya`. */
    fun styleToAtmospheres(): Map<String, List<String>> =
        Gaya.selectAll().associate { row ->
            row[Gaya.id].lowercase() to (listOf(row[Gaya.atmosferUtama]) + row[Gaya.atmosferPendukung]).distinct()
        }

    fun activeNurseries(): List<NurseryRecord> {
        val countsByPenjual = TanamanPenjual.selectAll()
            .where { (TanamanPenjual.tersedia eq true) or (TanamanPenjual.stok greater 0) }
            .groupingBy { it[TanamanPenjual.penjualId] }
            .eachCount()

        return Penjual.selectAll()
            .where { (Penjual.aktif eq true) or Penjual.aktif.isNull() }
            .map { it.toNursery(countsByPenjual[it[Penjual.penjualId]]) }
    }

    fun activeContractors(): List<ContractorRecord> =
        Kontraktor.selectAll()
            .where { (Kontraktor.aktif eq true) or Kontraktor.aktif.isNull() }
            .map { it.toContractor() }

    /** penjualId -> set plantId yang stoknya tersedia. */
    fun stockFor(plantIds: Collection<String>): Map<String, Set<String>> =
        if (plantIds.isEmpty()) emptyMap()
        else TanamanPenjual.selectAll().where {
            (TanamanPenjual.plantId inList plantIds) and
                ((TanamanPenjual.tersedia eq true) or (TanamanPenjual.stok greater 0))
        }.groupBy({ it[TanamanPenjual.penjualId] }, { it[TanamanPenjual.plantId] })
            .mapValues { it.value.toSet() }

    fun nurseryRow(id: String): ResultRow? =
        Penjual.selectAll().where { Penjual.penjualId eq id }.singleOrNull()

    fun contractorRow(id: String): ResultRow? =
        Kontraktor.selectAll().where { Kontraktor.kontraktorId eq id }.singleOrNull()

    // ---------- Mappers ----------

    private fun ResultRow.toPlant(): PlantRecord {
        val jenis = this[Tanaman.jenis]?.lowercase()
        val category = when (jenis) {
            "tree" -> "trees"
            "ground_cover", "grass", "succulent" -> "groundcover"
            else -> "shrubs" // shrub, flower, climber
        }
        val lokasiList = this[Tanaman.lokasi].map { it.lowercase() }
        val placement = when {
            "indoor" in lokasiList && "outdoor" in lokasiList -> "both"
            "indoor" in lokasiList -> "indoor"
            "outdoor" in lokasiList -> "outdoor"
            else -> "both"
        }
        val waterRaw = this[Tanaman.kebutuhanAir]?.lowercase()
        val waterNeed = when (waterRaw) {
            "low" -> "low"
            "high" -> "high"
            else -> "moderate"
        }
        val traits = buildList {
            this@toPlant[Tanaman.ketahanan]?.forEach { add(it.lowercase()) }
            this@toPlant[Tanaman.peranTaman]?.lowercase()?.let { add(it) }
            if (jenis == "flower" || !this@toPlant[Tanaman.warnaBunga].isNullOrEmpty()) add("flowering")
            if (this@toPlant[Tanaman.peringatanKeamanan]?.contains("safe") == true) add("pet_safe")
        }.distinct()

        return PlantRecord(
            id = this[Tanaman.plantId],
            name = this[Tanaman.namaEn]?.takeIf { it.isNotBlank() } ?: this[Tanaman.namaLokal],
            localName = this[Tanaman.namaLokal],
            scientificName = this[Tanaman.namaIlmiah],
            category = category,
            description = this[Tanaman.deskripsiSingkatEn]?.takeIf { it.isNotBlank() }
                ?: this[Tanaman.deskripsiSingkatId],
            lightLevels = this[Tanaman.cahaya].map { it.lowercase() },
            waterNeed = waterNeed,
            maintenance = this[Tanaman.tingkatPerawatan]?.lowercase() ?: "medium",
            placement = placement,
            styles = this[Tanaman.atmosfer].map { it.lowercase() },
            traits = traits,
            suitableSizes = this[Tanaman.ukuranTaman].map { it.lowercase() }.ifEmpty { listOf("small", "medium", "large") },
            priceMinIdr = this[Tanaman.hargaMinimalRp],
            priceMaxIdr = this[Tanaman.hargaMaksimalRp],
            lightLabel = null,
            waterLabel = null,
            careLabel = null,
            imageUrl = this[Tanaman.fotoTanaman]?.takeIf { it.isNotBlank() },
        )
    }

    private fun ResultRow.toNursery(speciesCount: Int?): NurseryRecord {
        val specialties = listOfNotNull(
            this[Penjual.kategoriGoogle],
            this[Penjual.labelTampil],
            this[Penjual.jenisPenjual]?.replace('_', ' '),
        ).distinct()
        return NurseryRecord(
            id = this[Penjual.penjualId],
            name = this[Penjual.namaPenjual],
            city = this[Penjual.kota] ?: "Indonesia",
            province = null,
            latitude = this[Penjual.latitude],
            longitude = this[Penjual.longitude],
            specialties = specialties,
            styles = emptyList(),
            speciesCount = speciesCount,
            rating = this[Penjual.ratingGoogle]?.toDouble(),
            reviewCount = this[Penjual.jumlahUlasan] ?: 0,
            imageUrl = this[Penjual.fotoSampulUrl]?.takeIf { it.isNotBlank() } ?: this[Penjual.logoUrl],
            whatsapp = this[Penjual.kontakWa],
            phone = this[Penjual.telepon],
            email = null,
        )
    }

    private fun ResultRow.toContractor(): ContractorRecord {
        return ContractorRecord(
            id = this[Kontraktor.kontraktorId],
            name = this[Kontraktor.namaKontraktor],
            description = this[Kontraktor.deskripsiSingkat],
            city = this[Kontraktor.kota] ?: this[Kontraktor.areaLayanan] ?: "Indonesia",
            province = null,
            latitude = this[Kontraktor.latitude],
            longitude = this[Kontraktor.longitude],
            services = this[Kontraktor.layanan].orEmpty().map { it.lowercase() },
            styles = this[Kontraktor.atmosferKeahlian].orEmpty().map { it.lowercase() },
            minBudgetIdr = this[Kontraktor.tarifMulaiRp]?.toLong(),
            maxBudgetIdr = null,
            rating = this[Kontraktor.ratingGoogle]?.toDouble(),
            reviewCount = this[Kontraktor.jumlahUlasan] ?: 0,
            imageUrl = this[Kontraktor.fotoSampulUrl]?.takeIf { it.isNotBlank() } ?: this[Kontraktor.logoUrl],
            whatsapp = this[Kontraktor.kontakWa],
            phone = this[Kontraktor.telepon],
            email = null,
        )
    }
}
