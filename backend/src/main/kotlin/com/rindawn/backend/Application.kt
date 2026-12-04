package com.rindawn.backend

import com.rindawn.backend.auth.AuthService
import com.rindawn.backend.auth.GoogleTokenVerifier
import com.rindawn.backend.auth.JwtService
import com.rindawn.backend.catalog.CatalogRepository
import com.rindawn.backend.common.ApiException
import com.rindawn.backend.common.ErrorResponse
import com.rindawn.backend.config.AppConfig
import com.rindawn.backend.db.DatabaseFactory
import com.rindawn.backend.garden.GardenService
import com.rindawn.backend.image.CloudflareImageClient
import com.rindawn.backend.image.HuggingFaceImageClient
import com.rindawn.backend.image.ImageGenerator
import com.rindawn.backend.partners.PartnerService
import com.rindawn.backend.plants.PlantService
import com.rindawn.backend.profile.ProfileService
import com.rindawn.backend.quota.QuotaService
import com.rindawn.backend.routes.configureRouting
import com.rindawn.backend.seeder.DatasetSeeder
import com.rindawn.backend.storage.FileStorage
import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation as ClientContentNegotiation
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.auth.Authentication
import io.ktor.server.auth.jwt.JWTPrincipal
import io.ktor.server.auth.jwt.jwt
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.plugins.callloging.CallLogging
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.plugins.cors.routing.CORS
import io.ktor.server.plugins.statuspages.StatusPages
import io.ktor.server.response.respond
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.slf4j.LoggerFactory

private val log = LoggerFactory.getLogger("RindawnBackend")

fun main(args: Array<String>) {
    val config = AppConfig.load()
    DatabaseFactory.init(config.db)

    // Mode CLI: `gradlew seed` -> import dataset lalu keluar.
    if (args.contains("seed")) {
        runBlocking {
            val report = DatasetSeeder(config.datasetDir).seedAll()
            log.info("Selesai seed: $report")
        }
        return
    }

    if (config.seedOnStart) {
        runBlocking { DatasetSeeder(config.datasetDir).seedAll() }
    }

    log.info(
        "Menjalankan Rindawn Backend di http://0.0.0.0:${config.port} " +
            "(imageProvider=${config.imageProvider}, enabled=${config.isImageGenerationEnabled})",
    )
    embeddedServer(Netty, port = config.port, host = "0.0.0.0") {
        module(config)
    }.start(wait = true)
}

fun Application.module(config: AppConfig) {
    val jsonFormat = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        explicitNulls = false
    }

    install(CallLogging)
    install(ContentNegotiation) { json(jsonFormat) }
    install(CORS) {
        anyHost()
        allowHeader(HttpHeaders.ContentType)
        allowHeader(HttpHeaders.Authorization)
        allowMethod(HttpMethod.Put)
        allowMethod(HttpMethod.Delete)
        allowMethod(HttpMethod.Patch)
    }

    val jwtService = JwtService(config.jwt)
    install(Authentication) {
        jwt("auth-jwt") {
            realm = "Rindawn API"
            verifier(jwtService.verifier)
            validate { cred ->
                if (!cred.payload.subject.isNullOrBlank()) JWTPrincipal(cred.payload) else null
            }
            challenge { _, _ ->
                call.respond(
                    HttpStatusCode.Unauthorized,
                    ErrorResponse("UNAUTHORIZED", "Token tidak valid atau sudah kedaluwarsa."),
                )
            }
        }
    }

    install(StatusPages) {
        exception<ApiException> { call, cause ->
            call.respond(cause.status, ErrorResponse(cause.code, cause.message))
        }
        exception<IllegalArgumentException> { call, cause ->
            call.respond(
                HttpStatusCode.UnprocessableEntity,
                ErrorResponse("VALIDATION_ERROR", cause.message ?: "Input tidak valid."),
            )
        }
        exception<Throwable> { call, cause ->
            log.error("Unhandled error", cause)
            call.respond(
                HttpStatusCode.InternalServerError,
                ErrorResponse("INTERNAL_ERROR", "Terjadi kesalahan di server."),
            )
        }
    }

    val httpClient = HttpClient(CIO) {
        install(ClientContentNegotiation) { json(jsonFormat) }
        install(HttpTimeout) {
            requestTimeoutMillis = 90_000
            connectTimeoutMillis = 15_000
            socketTimeoutMillis = 90_000
        }
    }

    val storage = FileStorage(config.storageDir, config.datasetDir, config.publicBaseUrl)
    val catalog = CatalogRepository(storage)
    val authService = AuthService(jwtService, GoogleTokenVerifier(httpClient, config.googleClientId))
    val profileService = ProfileService()
    val quotaService = QuotaService(config.aiDailyQuota, config.timezone)
    val imageGenerator: ImageGenerator = when (config.imageProvider) {
        "huggingface" -> HuggingFaceImageClient(httpClient, config.huggingFace)
        else -> CloudflareImageClient(httpClient, config.cloudflare)
    }
    val gardenService = GardenService(catalog, profileService, quotaService, imageGenerator, storage)
    val plantService = PlantService(catalog, profileService, gardenService)
    val partnerService = PartnerService(catalog, profileService, gardenService)

    configureRouting(
        config = config,
        authService = authService,
        profileService = profileService,
        quotaService = quotaService,
        gardenService = gardenService,
        plantService = plantService,
        partnerService = partnerService,
        storage = storage,
    )
}
