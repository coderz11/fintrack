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
            get("/api/portfolio/summary") {
                val rawAssets = listOf(
                    Triple("USD_CASH", "USD", BigDecimal("5000.00") to BigDecimal("152.50")),
                    Triple("GLOBAL_ETF", "USD", BigDecimal("12000.50") to BigDecimal("152.50")),
                    Triple("JPY_CASH", "JPY", BigDecimal("850000") to BigDecimal("1.00"))
                )

                val totalJpy = rawAssets.fold(BigDecimal.ZERO) { acc, (_, _, pair) ->
                    acc + (pair.first * pair.second)
                }.setScale(0, RoundingMode.HALF_UP)

                val usdJpy = rawAssets.filter { it.second == "USD" }
                    .fold(BigDecimal.ZERO) { acc, (_, _, pair) ->
                        acc + (pair.first * pair.second)
                    }

                val usdRatio = (usdJpy.divide(totalJpy, 4, RoundingMode.HALF_UP) * BigDecimal("100"))
                    .setScale(2, RoundingMode.HALF_UP)

                val assetsDto = rawAssets.map { (symbol, currency, pair) ->
                    Asset(symbol, currency, pair.first.toPlainString(), pair.second.toPlainString())
                }

                call.respond(
                    PortfolioSummary(
                        totalJpy = totalJpy.toPlainString(),
                        usdRatioPercent = usdRatio.toPlainString(),
                        assets = assetsDto
                    )
                )
            }
        }
    }.start(wait = true)
}
