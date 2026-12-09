package com.fintrack

import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import io.ktor.server.application.*
import io.ktor.server.engine.*
import io.ktor.server.netty.*
import io.ktor.server.plugins.contentnegotiation.*
import io.ktor.server.plugins.cors.routing.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import io.ktor.server.request.receive
import kotlinx.serialization.Serializable
import java.math.BigDecimal
import java.math.RoundingMode

@Serializable
data class Asset(
    val symbol: String,
    val currency: String,
    val amount: String,
    val rateToJpy: String
)

@Serializable
data class PortfolioSummary(
    val totalJpy: String,
    val usdRatioPercent: String,
    val assets: List<Asset>
)

fun main() {
    embeddedServer(Netty, port = 8080, host = "0.0.0.0") {
        install(ContentNegotiation) {
            json()
        }
        install(CORS) {
            anyHost()
        }
        routing {
            get("/api/health") {
                call.respond(mapOf("status" to "OK", "service" to "FinTrack Kotlin API"))
            }
            route("/api/portfolio") {
                get("/summary") {
                    call.respond(HttpStatusCode.OK, PortfolioRepository.getSummary())
                }

                post("/assets") {
                    try {
                        val req = call.receive<AssetRequest>()
                        val created = PortfolioRepository.upsertAsset(null, req)
                        call.respond(HttpStatusCode.Created, created)
                    } catch (e: NumberFormatException) {
                        call.respond(HttpStatusCode.BadRequest, mapOf("error" to "金額とレートには有効な数値を入力してください"))
                    } catch (e: Exception) {
                        call.respond(HttpStatusCode.BadRequest, mapOf("error" to "リクエスト形式が不正です"))
                    }
                }

                put("/assets/{id}") {
                    val id = call.parameters["id"]
                    if (id.isNullOrBlank()) {
                        return@put call.respond(HttpStatusCode.BadRequest, mapOf("error" to "IDが指定されていません"))
                    }
                    try {
                        val req = call.receive<AssetRequest>()
                        val updated = PortfolioRepository.upsertAsset(id, req)
                        call.respond(HttpStatusCode.OK, updated)
                    } catch (e: NumberFormatException) {
                        call.respond(HttpStatusCode.BadRequest, mapOf("error" to "金額とレートには有効な数値を入力してください"))
                    } catch (e: Exception) {
                        call.respond(HttpStatusCode.BadRequest, mapOf("error" to "リクエスト形式が不正です"))
                    }
                }
            }
        }
    }.start(wait = true)
}
