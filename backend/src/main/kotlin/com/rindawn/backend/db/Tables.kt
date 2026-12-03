package com.rindawn.backend.db

import com.rindawn.backend.common.KeyPoints
import com.rindawn.backend.common.ProfileSnapshot
import kotlinx.serialization.json.Json
import org.jetbrains.exposed.sql.Table
import org.jetbrains.exposed.sql.javatime.date
import org.jetbrains.exposed.sql.javatime.timestamp
import org.jetbrains.exposed.sql.json.jsonb

/** Mapping Exposed untuk tabel di `db/migration/V1__init_schema.sql`. */

private val jsonConfig = Json { ignoreUnknownKeys = true; explicitNulls = false }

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

object GardenProfiles : Table("garden_profiles") {
    val userId = uuid("user_id").references(Users.id)
    val location = varchar("location", 10).nullable()
    val size = varchar("size", 10).nullable()
    val customSizeText = varchar("custom_size_text", 60).nullable()
    val sunlight = varchar("sunlight", 16).nullable()
    val atmosphere = varchar("atmosphere", 16).nullable()
    val maintenance = varchar("maintenance", 10).nullable()
    val city = varchar("city", 100).nullable()
    val latitude = double("latitude").nullable()
    val longitude = double("longitude").nullable()
    val updatedAt = timestamp("updated_at")
    override val primaryKey = PrimaryKey(userId)
}

object AiQuotas : Table("ai_quotas") {
    val userId = uuid("user_id").references(Users.id)
    val quotaTotal = integer("quota_total")
    val quotaUsed = integer("quota_used")
    val periodStart = date("period_start")
    override val primaryKey = PrimaryKey(userId)
}

object Plants : Table("plants") {
    val id = varchar("id", 64)
    val name = varchar("name", 120)
    val localName = varchar("local_name", 120).nullable()
    val scientificName = varchar("scientific_name", 160).nullable()
    val category = varchar("category", 16)
    val description = text("description").nullable()
    val lightLevels = array<String>("light_levels")
    val waterNeed = varchar("water_need", 10)
    val maintenance = varchar("maintenance", 10)
    val placement = varchar("placement", 10)
    val styles = array<String>("styles")
    val traits = array<String>("traits")
    val suitableSizes = array<String>("suitable_sizes")
    val matureHeightCm = integer("mature_height_cm").nullable()
    val petSafe = bool("pet_safe").nullable()
    val priceMinIdr = integer("price_min_idr").nullable()
    val priceMaxIdr = integer("price_max_idr").nullable()
    val lightLabel = varchar("light_label", 40).nullable()
    val waterLabel = varchar("water_label", 40).nullable()
    val careLabel = varchar("care_label", 40).nullable()
    val imageUrl = text("image_url").nullable()
    val isActive = bool("is_active")
    val updatedAt = timestamp("updated_at")
    override val primaryKey = PrimaryKey(id)
}

object Nurseries : Table("nurseries") {
    val id = varchar("id", 64)
    val name = varchar("name", 160)
    val description = text("description").nullable()
    val city = varchar("city", 100)
    val province = varchar("province", 100).nullable()
    val address = text("address").nullable()
    val latitude = double("latitude").nullable()
    val longitude = double("longitude").nullable()
    val phone = varchar("phone", 30).nullable()
    val whatsapp = varchar("whatsapp", 30).nullable()
    val email = varchar("email", 254).nullable()
    val instagram = varchar("instagram", 60).nullable()
    val website = text("website").nullable()
    val specialties = array<String>("specialties")
    val styles = array<String>("styles")
    val speciesCount = integer("species_count").nullable()
    val rating = decimal("rating", 2, 1).nullable()
    val reviewCount = integer("review_count")
    val openingHours = varchar("opening_hours", 120).nullable()
    val imageUrl = text("image_url").nullable()
    val isActive = bool("is_active")
    val updatedAt = timestamp("updated_at")
    override val primaryKey = PrimaryKey(id)
}

object NurseryInventory : Table("nursery_inventory") {
    val nurseryId = varchar("nursery_id", 64).references(Nurseries.id)
    val plantId = varchar("plant_id", 64).references(Plants.id)
    val priceIdr = integer("price_idr").nullable()
    val stockStatus = varchar("stock_status", 12)
    val updatedAt = timestamp("updated_at")
    override val primaryKey = PrimaryKey(nurseryId, plantId)
}

object Contractors : Table("contractors") {
    val id = varchar("id", 64)
    val name = varchar("name", 160)
    val description = text("description").nullable()
    val city = varchar("city", 100)
    val province = varchar("province", 100).nullable()
    val address = text("address").nullable()
    val latitude = double("latitude").nullable()
    val longitude = double("longitude").nullable()
    val phone = varchar("phone", 30).nullable()
    val whatsapp = varchar("whatsapp", 30).nullable()
    val email = varchar("email", 254).nullable()
    val instagram = varchar("instagram", 60).nullable()
    val website = text("website").nullable()
    val services = array<String>("services")
    val styles = array<String>("styles")
    val minBudgetIdr = long("min_budget_idr").nullable()
    val maxBudgetIdr = long("max_budget_idr").nullable()
    val yearsExperience = integer("years_experience").nullable()
    val projectCount = integer("project_count").nullable()
    val rating = decimal("rating", 2, 1).nullable()
    val reviewCount = integer("review_count")
    val imageUrl = text("image_url").nullable()
    val portfolioUrls = array<String>("portfolio_urls")
    val isActive = bool("is_active")
    val updatedAt = timestamp("updated_at")
    override val primaryKey = PrimaryKey(id)
}

object GardenDesigns : Table("garden_designs") {
    val id = uuid("id").autoGenerate()
    val userId = uuid("user_id").references(Users.id)
    val description = text("description")
    val mood = varchar("mood", 16).nullable()
    val keyPoints = jsonb<KeyPoints>("key_points", jsonConfig).nullable()
    val profileSnapshot = jsonb<ProfileSnapshot>("profile_snapshot", jsonConfig).nullable()
    val title = varchar("title", 160)
    val subtitle = text("subtitle")
    val styleTag = varchar("style_tag", 40).nullable()
    val lightTag = varchar("light_tag", 40).nullable()
    val maintenanceTag = varchar("maintenance_tag", 40).nullable()
    val heroImageUrl = text("hero_image_url").nullable()
    val imagePrompt = text("image_prompt").nullable()
    val imageStatus = varchar("image_status", 12)
    val sourcePhotoUrl = text("source_photo_url").nullable()
    val isSaved = bool("is_saved")
    val savedAt = timestamp("saved_at").nullable()
    val createdAt = timestamp("created_at")
    override val primaryKey = PrimaryKey(id)
}

object GardenDesignPlants : Table("garden_design_plants") {
    val designId = uuid("design_id").references(GardenDesigns.id)
    val plantId = varchar("plant_id", 64).references(Plants.id)
    val position = short("position")
    val matchPercent = short("match_percent")
    override val primaryKey = PrimaryKey(designId, plantId)
}

object UserSelectedPlants : Table("user_selected_plants") {
    val userId = uuid("user_id").references(Users.id)
    val plantId = varchar("plant_id", 64).references(Plants.id)
    val addedAt = timestamp("added_at")
    override val primaryKey = PrimaryKey(userId, plantId)
}

object PartnerLeads : Table("partner_leads") {
    val id = uuid("id").autoGenerate()
    val userId = uuid("user_id").references(Users.id)
    val partnerType = varchar("partner_type", 12)
    val partnerId = varchar("partner_id", 64)
    val designId = uuid("design_id").nullable()
    val message = text("message").nullable()
    val channel = varchar("channel", 16)
    val createdAt = timestamp("created_at")
    override val primaryKey = PrimaryKey(id)
}
