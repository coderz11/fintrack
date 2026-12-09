package com.fintrack

import kotlinx.serialization.Serializable

@Serializable
data class AssetRequest(
    val name: String,
    val currency: String,
    val amount: String,
    val rateToJpy: String
)

@Serializable
data class AssetItem(
    val id: String,
    val name: String,
    val currency: String,
    val amount: String,
    val rateToJpy: String,
    val jpyValue: String
)

@Serializable
data class CurrencyAllocation(
    val currency: String,
    val jpyValue: String,
    val percentage: Double
)

@Serializable
data class PortfolioSummaryResponse(
    val totalJpy: String,
    val assets: List<AssetItem>,
    val allocations: List<CurrencyAllocation>
)