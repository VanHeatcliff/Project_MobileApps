package com.rindawn.backend.seeder

import com.rindawn.backend.common.Vocab
import com.rindawn.backend.db.Contractors
import com.rindawn.backend.db.Nurseries
import com.rindawn.backend.db.NurseryInventory
import com.rindawn.backend.db.Plants
import com.rindawn.backend.db.dbQuery
import org.apache.commons.csv.CSVFormat
import org.apache.commons.csv.CSVRecord
import org.jetbrains.exposed.sql.upsert
import org.slf4j.LoggerFactory
import java.io.File
import java.math.BigDecimal
import java.time.Instant

/**
 * Mengimpor 3 dataset CSV dari folder `backend/datasets/` ke PostgreSQL secara idempotent (upsert):
 *   1. `plants/plants.csv`
 *   2. `nurseries/nurseries.csv` + opsional `nurseries/nursery_inventory.csv`
 *   3. `contractors/contractors.csv`
 *
 * Aman dijalankan berulang kali: data dengan `id` sama akan diperbarui, data baru ditambahkan.
 * Jalankan manual lewat: `gradlew seed` atau otomatis saat server start (`SEED_ON_START=true`).
 */
class DatasetSeeder(private val datasetDir: String) {

    private val log = LoggerFactory.getLogger(DatasetSeeder::class.java)

    data class SeedReport(
        val plants: Int,
        val nurseries: Int,
        val inventory: Int,
        val contractors: Int,
    )

    suspend fun seedAll(): SeedReport {
        val root = File(datasetDir)
        log.info("Memulai import dataset dari: ${root.absolutePath}")
        val plantsCount = seedPlants(File(root, "plants/plants.csv"))
        val nurseriesCount = seedNurseries(File(root, "nurseries/nurseries.csv"))
        val inventoryCount = seedInventory(File(root, "nurseries/nursery_inventory.csv"))
        val contractorsCount = seedContractors(File(root, "contractors/contractors.csv"))
        val report = SeedReport(plantsCount, nurseriesCount, inventoryCount, contractorsCount)
        log.info("Import dataset selesai: $report")
        return report
    }

    private suspend fun seedPlants(file: File): Int {
        val records = parseCsv(file) ?: return 0
        val now = Instant.now()
        var count = 0
        dbQuery {
            for (r in records) {
                val id = r.str("id") ?: continue
                val name = r.str("name") ?: continue
                val category = r.str("category")?.lowercase()?.takeIf { it in Vocab.CATEGORIES }
                if (category == null) {
                    log.warn("plants.csv baris ${r.recordNumber}: category tidak valid untuk id=$id, dilewati.")
                    continue
                }
                val waterNeed = r.str("water_need")?.lowercase()?.takeIf { it in Vocab.WATER } ?: "moderate"
                val maintenance = r.str("maintenance")?.lowercase()?.takeIf { it in Vocab.MAINTENANCE } ?: "medium"
                val placement = r.str("placement")?.lowercase()?.takeIf { it in Vocab.PLACEMENTS } ?: "both"

                Plants.upsert {
                    it[Plants.id] = id
                    it[Plants.name] = name
                    it[localName] = r.str("local_name")
                    it[scientificName] = r.str("scientific_name")
                    it[Plants.category] = category
                    it[description] = r.str("description")
                    it[lightLevels] = r.list("light_levels").filter { v -> v in Vocab.SUNLIGHT }
                    it[Plants.waterNeed] = waterNeed
                    it[Plants.maintenance] = maintenance
                    it[Plants.placement] = placement
                    it[styles] = r.list("styles").filter { v -> v in Vocab.STYLES }
                    it[traits] = r.list("traits")
                    it[suitableSizes] = r.list("suitable_sizes").ifEmpty { listOf("small", "medium", "large") }
                    it[matureHeightCm] = r.int("mature_height_cm")
                    it[petSafe] = r.bool("pet_safe")
                    it[priceMinIdr] = r.int("price_min_idr")
                    it[priceMaxIdr] = r.int("price_max_idr")
                    it[lightLabel] = r.str("light_label")
                    it[waterLabel] = r.str("water_label")
                    it[careLabel] = r.str("care_label")
                    it[imageUrl] = r.str("image_url")
                    it[isActive] = r.bool("is_active") ?: true
                    it[updatedAt] = now
                }
                count++
            }
        }
        return count
    }

    private suspend fun seedNurseries(file: File): Int {
        val records = parseCsv(file) ?: return 0
        val now = Instant.now()
        var count = 0
        dbQuery {
            for (r in records) {
                val id = r.str("id") ?: continue
                val name = r.str("name") ?: continue
                val city = r.str("city") ?: continue

                Nurseries.upsert {
                    it[Nurseries.id] = id
                    it[Nurseries.name] = name
                    it[description] = r.str("description")
                    it[Nurseries.city] = city
                    it[province] = r.str("province")
                    it[address] = r.str("address")
                    it[latitude] = r.double("latitude")
                    it[longitude] = r.double("longitude")
                    it[phone] = r.str("phone")
                    it[whatsapp] = r.str("whatsapp")
                    it[email] = r.str("email")
                    it[instagram] = r.str("instagram")
                    it[website] = r.str("website")
                    it[specialties] = r.list("specialties")
                    it[styles] = r.list("styles").filter { v -> v in Vocab.STYLES }
                    it[speciesCount] = r.int("species_count")
                    it[rating] = r.decimal("rating")
                    it[reviewCount] = r.int("review_count") ?: 0
                    it[openingHours] = r.str("opening_hours")
                    it[imageUrl] = r.str("image_url")
                    it[isActive] = r.bool("is_active") ?: true
                    it[updatedAt] = now
                }
                count++
            }
        }
        return count
    }

    private suspend fun seedInventory(file: File): Int {
        val records = parseCsv(file) ?: return 0
        val now = Instant.now()
        var count = 0
        dbQuery {
            for (r in records) {
                val nurseryId = r.str("nursery_id") ?: continue
                val plantId = r.str("plant_id") ?: continue
                val status = r.str("stock_status")?.lowercase()?.takeIf { it in Vocab.STOCK } ?: "in_stock"
                runCatching {
                    NurseryInventory.upsert {
                        it[NurseryInventory.nurseryId] = nurseryId
                        it[NurseryInventory.plantId] = plantId
                        it[priceIdr] = r.int("price_idr")
                        it[stockStatus] = status
                        it[updatedAt] = now
                    }
                    count++
                }.onFailure {
                    log.warn("nursery_inventory.csv baris ${r.recordNumber} dilewati (nursery=$nurseryId, plant=$plantId): ${it.message}")
                }
            }
        }
        return count
    }

    private suspend fun seedContractors(file: File): Int {
        val records = parseCsv(file) ?: return 0
        val now = Instant.now()
        var count = 0
        dbQuery {
            for (r in records) {
                val id = r.str("id") ?: continue
                val name = r.str("name") ?: continue
                val city = r.str("city") ?: continue

                Contractors.upsert {
                    it[Contractors.id] = id
                    it[Contractors.name] = name
                    it[description] = r.str("description")
                    it[Contractors.city] = city
                    it[province] = r.str("province")
                    it[address] = r.str("address")
                    it[latitude] = r.double("latitude")
                    it[longitude] = r.double("longitude")
                    it[phone] = r.str("phone")
                    it[whatsapp] = r.str("whatsapp")
                    it[email] = r.str("email")
                    it[instagram] = r.str("instagram")
                    it[website] = r.str("website")
                    it[services] = r.list("services")
                    it[styles] = r.list("styles").filter { v -> v in Vocab.STYLES }
                    it[minBudgetIdr] = r.long("min_budget_idr")
                    it[maxBudgetIdr] = r.long("max_budget_idr")
                    it[yearsExperience] = r.int("years_experience")
                    it[projectCount] = r.int("project_count")
                    it[rating] = r.decimal("rating")
                    it[reviewCount] = r.int("review_count") ?: 0
                    it[imageUrl] = r.str("image_url")
                    it[portfolioUrls] = r.list("portfolio_urls")
                    it[isActive] = r.bool("is_active") ?: true
                    it[updatedAt] = now
                }
                count++
            }
        }
        return count
    }

    // ---------- Helper CSV ----------

    private fun parseCsv(file: File): List<CSVRecord>? {
        if (!file.exists()) {
            log.info("File dataset tidak ditemukan (dilewati): ${file.path}")
            return null
        }
        val format = CSVFormat.DEFAULT.builder()
            .setHeader()
            .setSkipHeaderRecord(true)
            .setIgnoreEmptyLines(true)
            .setTrim(true)
            .build()
        return file.bufferedReader(Charsets.UTF_8).use { format.parse(it).records }
    }

    private fun CSVRecord.str(col: String): String? =
        if (isMapped(col)) get(col)?.trim()?.takeIf { it.isNotEmpty() } else null

    /** Kolom multi-nilai dipisahkan dengan `|` (pipe), mis. `tropical|minimalist`. */
    private fun CSVRecord.list(col: String): List<String> =
        str(col)?.split('|', ';')?.map { it.trim().lowercase() }?.filter { it.isNotEmpty() }?.distinct().orEmpty()

    private fun CSVRecord.int(col: String): Int? = str(col)?.toIntOrNull()
    private fun CSVRecord.long(col: String): Long? = str(col)?.toLongOrNull()
    private fun CSVRecord.double(col: String): Double? = str(col)?.toDoubleOrNull()
    private fun CSVRecord.decimal(col: String): BigDecimal? = str(col)?.toBigDecimalOrNull()
    private fun CSVRecord.bool(col: String): Boolean? = str(col)?.lowercase()?.let {
        when (it) {
            "true", "1", "yes", "ya" -> true
            "false", "0", "no", "tidak" -> false
            else -> null
        }
    }
}
