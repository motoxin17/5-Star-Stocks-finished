package com.fivestar.cryptostockanalyzer.data.model

enum class AssetType {
    CRYPTOCURRENCY,
    STOCK
}

data class FinancialAssetMetrics(
    val change7dPercent: Double?,
    val change14dPercent: Double?,
    val change30dPercent: Double?
)

data class FinancialAsset(
    val id: String,
    val name: String,
    val symbol: String,
    val type: AssetType,
    val price: Double,
    val change24hPercent: Double,
    val metrics: FinancialAssetMetrics,
    val performanceScore: Double,
    val imageUrl: String?,
    val lastUpdated: Long
)
