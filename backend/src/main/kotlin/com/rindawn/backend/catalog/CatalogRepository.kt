package com.rindawn.backend.catalog

import com.rindawn.backend.db.Contractors
import com.rindawn.backend.db.Nurseries
import com.rindawn.backend.db.NurseryInventory
import com.rindawn.backend.db.Plants
import com.rindawn.backend.recommendation.ContractorRecord
import com.rindawn.backend.recommendation.NurseryRecord
import com.rindawn.backend.recommendation.PlantRecord
import com.rindawn.backend.storage.FileStorage
import org.jetbrains.exposed.sql.ResultRow
import org.jetbrains.exposed.sql.and
import org.jetbrains.exposed.sql.selectAll

/**
 * Akses data master hasil import dataset. Fungsi-fungsi ini harus dipanggil
 * di dalam `dbQuery {}`.
 */
class CatalogRepository(private val storage: FileStorage) {

    fun activePlants(): List<PlantRecord> =
        Plants.selectAll().where { Plants.isActive eq true }.map { it.toPlant() }

    fun plantsByIds(ids: Collection<String>): Map<String, PlantRecord> =
        if (ids.isEmpty()) emptyMap()
        else Plants.selectAll().where { Plants.id inList ids }.associate { it[Plants.id] to it.toPlant() }

    fun activeNurseries(): List<NurseryRecord> =
        Nurseries.selectAll().where { Nurseries.isActive eq true }.map { it.toNursery() }

    fun activeContractors(): List<ContractorRecord> =
        Contractors.selectAll().where { Contractors.isActive eq true }.map { it.toContractor() }

    /** nurseryId -> set plantId yang stoknya tersedia. */
    fun stockFor(plantIds: Collection<String>): Map<String, Set<String>> =
        if (plantIds.isEmpty()) emptyMap()
        else NurseryInventory.selectAll().where {
            (NurseryInventory.plantId inList plantIds) and (NurseryInventory.stockStatus neq "out_of_stock")
        }.groupBy({ it[NurseryInventory.nurseryId] }, { it[NurseryInventory.plantId] })
            .mapValues { it.value.toSet() }

    fun nurseryRow(id: String): ResultRow? = Nurseries.selectAll().where { Nurseries.id eq id }.singleOrNull()
    fun contractorRow(id: String): ResultRow? = Contractors.selectAll().where { Contractors.id eq id }.singleOrNull()

    fun resolveImage(folder: String, value: String?): String? = storage.resolveDatasetImage(folder, value)

    private fun ResultRow.toPlant() = PlantRecord(
        id = this[Plants.id],
        name = this[Plants.name],
        localName = this[Plants.localName],
        scientificName = this[Plants.scientificName],
        category = this[Plants.category],
        description = this[Plants.description],
        lightLevels = this[Plants.lightLevels],
        waterNeed = this[Plants.waterNeed],
        maintenance = this[Plants.maintenance],
        placement = this[Plants.placement],
        styles = this[Plants.styles],
        traits = this[Plants.traits],
        suitableSizes = this[Plants.suitableSizes],
        priceMinIdr = this[Plants.priceMinIdr],
        priceMaxIdr = this[Plants.priceMaxIdr],
        lightLabel = this[Plants.lightLabel],
        waterLabel = this[Plants.waterLabel],
        careLabel = this[Plants.careLabel],
        imageUrl = storage.resolveDatasetImage("plants", this[Plants.imageUrl]),
    )

    private fun ResultRow.toNursery() = NurseryRecord(
        id = this[Nurseries.id],
        name = this[Nurseries.name],
        city = this[Nurseries.city],
        province = this[Nurseries.province],
        latitude = this[Nurseries.latitude],
        longitude = this[Nurseries.longitude],
        specialties = this[Nurseries.specialties],
        styles = this[Nurseries.styles],
        speciesCount = this[Nurseries.speciesCount],
        rating = this[Nurseries.rating]?.toDouble(),
        reviewCount = this[Nurseries.reviewCount],
        imageUrl = storage.resolveDatasetImage("nurseries", this[Nurseries.imageUrl]),
        whatsapp = this[Nurseries.whatsapp],
        phone = this[Nurseries.phone],
        email = this[Nurseries.email],
    )

    private fun ResultRow.toContractor() = ContractorRecord(
        id = this[Contractors.id],
        name = this[Contractors.name],
        description = this[Contractors.description],
        city = this[Contractors.city],
        province = this[Contractors.province],
        latitude = this[Contractors.latitude],
        longitude = this[Contractors.longitude],
        services = this[Contractors.services],
        styles = this[Contractors.styles],
        minBudgetIdr = this[Contractors.minBudgetIdr],
        maxBudgetIdr = this[Contractors.maxBudgetIdr],
        rating = this[Contractors.rating]?.toDouble(),
        reviewCount = this[Contractors.reviewCount],
        imageUrl = storage.resolveDatasetImage("contractors", this[Contractors.imageUrl]),
        whatsapp = this[Contractors.whatsapp],
        phone = this[Contractors.phone],
        email = this[Contractors.email],
    )
}
