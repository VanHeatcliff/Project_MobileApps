package com.rindawn.backend.routes

import com.rindawn.backend.auth.AuthService
import com.rindawn.backend.common.ApiException
import com.rindawn.backend.common.ContactPartnerRequest
import com.rindawn.backend.common.GardenProfileDto
import com.rindawn.backend.common.GenerateGardenRequest
import com.rindawn.backend.common.GoogleLoginRequest
import com.rindawn.backend.common.LoginRequest
import com.rindawn.backend.common.RefreshRequest
import com.rindawn.backend.common.RegisterRequest
import com.rindawn.backend.config.AppConfig
import com.rindawn.backend.garden.GardenService
import com.rindawn.backend.partners.PartnerService
import com.rindawn.backend.plants.PlantService
import com.rindawn.backend.profile.ProfileService
import com.rindawn.backend.quota.QuotaService
import com.rindawn.backend.storage.FileStorage
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.Application
import io.ktor.server.application.ApplicationCall
import io.ktor.server.application.call
import io.ktor.server.auth.authenticate
import io.ktor.server.auth.jwt.JWTPrincipal
import io.ktor.server.auth.principal
import io.ktor.server.http.content.staticFiles
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.put
import io.ktor.server.routing.route
import io.ktor.server.routing.routing
import kotlinx.serialization.Serializable
import java.io.File
import java.util.UUID

@Serializable
private data class HealthResponse(
    val status: String,
    val imageProvider: String,
    val imageEnabled: Boolean,
)

fun Application.configureRouting(
    config: AppConfig,
    authService: AuthService,
    profileService: ProfileService,
    quotaService: QuotaService,
    gardenService: GardenService,
    plantService: PlantService,
    partnerService: PartnerService,
    storage: FileStorage,
) {
    routing {
        // Healthcheck (publik)
        get("/health") {
            call.respond(HealthResponse("ok", config.imageProvider, config.isImageGenerationEnabled))
        }

        // Static files: gambar hasil Gemini, upload user, dan gambar dataset
        staticFiles("/static/generated", storage.generatedDir)
        staticFiles("/static/uploads", storage.uploadsDir)
        staticFiles("/static/dataset/plants", File(config.datasetDir, "plants/images"))
        staticFiles("/static/dataset/nurseries", File(config.datasetDir, "nurseries/images"))
        staticFiles("/static/dataset/contractors", File(config.datasetDir, "contractors/images"))

        route("/api/v1") {
            // ---------- AUTH (Publik) ----------
            route("/auth") {
                post("/register") {
                    val req = call.receive<RegisterRequest>()
                    call.respond(HttpStatusCode.Created, authService.register(req))
                }
                post("/login") {
                    val req = call.receive<LoginRequest>()
                    call.respond(authService.login(req))
                }
                post("/google") {
                    val req = call.receive<GoogleLoginRequest>()
                    call.respond(authService.loginWithGoogle(req.idToken))
                }
                post("/refresh") {
                    val req = call.receive<RefreshRequest>()
                    call.respond(authService.refresh(req.refreshToken))
                }
                post("/logout") {
                    val req = call.receive<RefreshRequest>()
                    authService.logout(req.refreshToken)
                    call.respond(HttpStatusCode.NoContent)
                }
            }

            // ---------- PROTECTED (JWT Bearer) ----------
            authenticate("auth-jwt") {
                // Profil user & garden preferences
                route("/users/me") {
                    get {
                        call.respond(authService.me(call.userId()))
                    }
                    get("/garden-profile") {
                        call.respond(profileService.get(call.userId()) ?: GardenProfileDto())
                    }
                    put("/garden-profile") {
                        val dto = call.receive<GardenProfileDto>()
                        call.respond(profileService.upsert(call.userId(), dto))
                    }
                }

                // Kuota AI harian & simulasi langganan Pro (demo)
                get("/ai/quota") {
                    call.respond(quotaService.get(call.userId()))
                }
                route("/subscription") {
                    post("/simulate-upgrade") {
                        call.respond(quotaService.simulateUpgrade(call.userId()))
                    }
                    post("/simulate-downgrade") {
                        call.respond(quotaService.simulateDowngrade(call.userId()))
                    }
                }

                // Desain taman
                route("/gardens") {
                    post("/generate") {
                        val req = call.receive<GenerateGardenRequest>()
                        call.respond(gardenService.generate(call.userId(), req))
                    }
                    get("/latest") {
                        val latest = gardenService.latest(call.userId())
                            ?: throw ApiException.notFound("Belum ada desain taman.", "NO_DESIGN_YET")
                        call.respond(latest)
                    }
                    get("/saved") {
                        call.respond(gardenService.saved(call.userId()))
                    }
                    get("/{designId}") {
                        call.respond(gardenService.get(call.userId(), call.uuidParam("designId")))
                    }
                    post("/{designId}/save") {
                        call.respond(gardenService.setSaved(call.userId(), call.uuidParam("designId"), true))
                    }
                    delete("/{designId}/save") {
                        call.respond(gardenService.setSaved(call.userId(), call.uuidParam("designId"), false))
                    }

                    // Daftar tanaman yang dipilih user ('+' di PlantRecommendationsScreen)
                    get("/current/plants") {
                        call.respond(plantService.selected(call.userId()))
                    }
                    post("/current/plants/{plantId}") {
                        val plantId = call.parameters["plantId"] ?: throw ApiException.badRequest("plantId kosong.")
                        call.respond(plantService.add(call.userId(), plantId))
                    }
                    delete("/current/plants/{plantId}") {
                        val plantId = call.parameters["plantId"] ?: throw ApiException.badRequest("plantId kosong.")
                        call.respond(plantService.remove(call.userId(), plantId))
                    }
                }

                // Rekomendasi & detail tanaman
                route("/plants") {
                    get("/recommendations") {
                        val category = call.request.queryParameters["category"]
                        val designId = call.request.queryParameters["designId"]?.let { runCatching { UUID.fromString(it) }.getOrNull() }
                        val limit = call.request.queryParameters["limit"]?.toIntOrNull()?.coerceIn(1, 100) ?: 30
                        call.respond(plantService.recommendations(call.userId(), category, designId, limit))
                    }
                    get("/{plantId}") {
                        val plantId = call.parameters["plantId"] ?: throw ApiException.badRequest("plantId kosong.")
                        call.respond(plantService.detail(call.userId(), plantId))
                    }
                    get("/{plantId}/detail") {
                        val plantId = call.parameters["plantId"] ?: throw ApiException.badRequest("plantId kosong.")
                        call.respond(plantService.fullDetail(call.userId(), plantId))
                    }
                    get("/{plantId}/sellers") {
                        val plantId = call.parameters["plantId"] ?: throw ApiException.badRequest("plantId kosong.")
                        val limit = call.request.queryParameters["limit"]?.toIntOrNull()?.coerceIn(1, 30) ?: 10
                        call.respond(plantService.sellers(plantId, limit))
                    }
                }

                // Rekomendasi & kontak partner (kontraktor + toko tanaman hias)
                route("/partners") {
                    get("/recommendations") {
                        val designId = call.request.queryParameters["designId"]?.let { runCatching { UUID.fromString(it) }.getOrNull() }
                        val lat = call.request.queryParameters["lat"]?.toDoubleOrNull()
                        val lng = call.request.queryParameters["lng"]?.toDoubleOrNull()
                        val city = call.request.queryParameters["city"]
                        val limit = call.request.queryParameters["limit"]?.toIntOrNull()?.coerceIn(1, 500) ?: 500
                        call.respond(partnerService.recommendations(call.userId(), designId, lat, lng, city, limit))
                    }
                    get("/nursery/{partnerId}/summary") {
                        val id = call.parameters["partnerId"].orEmpty()
                        call.respond(partnerService.supplierSummary(id))
                    }
                    get("/{type}/{partnerId}") {
                        val type = call.parameters["type"].orEmpty()
                        val id = call.parameters["partnerId"].orEmpty()
                        call.respond(partnerService.detail(type, id))
                    }
                    post("/{type}/{partnerId}/contact") {
                        val type = call.parameters["type"].orEmpty()
                        val id = call.parameters["partnerId"].orEmpty()
                        val req = runCatching { call.receive<ContactPartnerRequest>() }.getOrDefault(ContactPartnerRequest())
                        call.respond(HttpStatusCode.Created, partnerService.contact(call.userId(), type, id, req))
                    }
                }
            }
        }
    }
}

private fun ApplicationCall.userId(): UUID {
    val sub = principal<JWTPrincipal>()?.subject ?: throw ApiException.unauthorized()
    return runCatching { UUID.fromString(sub) }.getOrElse { throw ApiException.unauthorized() }
}

private fun ApplicationCall.uuidParam(name: String): UUID {
    val raw = parameters[name] ?: throw ApiException.badRequest("Parameter '$name' wajib diisi.")
    return runCatching { UUID.fromString(raw) }.getOrElse { throw ApiException.badRequest("Format '$name' tidak valid.") }
}
