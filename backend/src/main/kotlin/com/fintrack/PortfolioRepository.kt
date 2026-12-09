package com.fintrack

import java.math.BigDecimal
import java.math.RoundingMode
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

object PortfolioRepository {
    private val assets = ConcurrentHashMap<String, AssetItem>()

    init {
        upsertAsset(null, AssetRequest("国内株式インデックス", "JPY", "1500000", "1"))
        upsertAsset(null, AssetRequest("米国S&P500 ETF", "USD", "10000", "150"))
    }

    fun upsertAsset(id: String?, req: AssetRequest): AssetItem {
        val targetId = id ?: UUID.randomUUID().toString()
        val amountBd = BigDecimal(req.amount.trim())
        val rateBd = BigDecimal(req.rateToJpy.trim())
        val jpyValueBd = amountBd.multiply(rateBd).setScale(0, RoundingMode.HALF_UP)

        val item = AssetItem(
            id = targetId,
            name = req.name.trim(),
            currency = req.currency.trim().uppercase(),
            amount = amountBd.toPlainString(),
            rateToJpy = rateBd.toPlainString(),
            jpyValue = jpyValueBd.toPlainString()
        )
        assets[targetId] = item
        return item
    }

    fun getSummary(): PortfolioSummaryResponse {
        val currentAssets = assets.values.toList()
        val totalJpyBd = currentAssets.fold(BigDecimal.ZERO) { acc, item ->
            acc.add(BigDecimal(item.jpyValue))
        }

        val allocations = if (totalJpyBd > BigDecimal.ZERO) {
            currentAssets
                .groupBy { it.currency }
                .map { (currency, items) ->
                    val currencyTotal = items.fold(BigDecimal.ZERO) { acc, i ->
                        acc.add(BigDecimal(i.jpyValue))
                    }
                    val pct = currencyTotal
                        .multiply(BigDecimal(100))
                        .divide(totalJpyBd, 2, RoundingMode.HALF_UP)
                        .toDouble()

                    CurrencyAllocation(
                        currency = currency,
                        jpyValue = currencyTotal.toPlainString(),
                        percentage = pct
                    )
                }
                .sortedByDescending { BigDecimal(it.jpyValue) }
        } else {
            emptyList()
        }

        return PortfolioSummaryResponse(
            totalJpy = totalJpyBd.toPlainString(),
            assets = currentAssets,
            allocations = allocations
        )
    }
}