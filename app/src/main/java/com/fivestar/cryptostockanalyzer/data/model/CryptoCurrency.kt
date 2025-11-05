package com.fivestar.cryptostockanalyzer.data.model

import com.google.gson.annotations.SerializedName

data class CryptoCurrency(
    @SerializedName("id")
    val id: String,
    @SerializedName("name")
    val name: String,
    @SerializedName("symbol")
    val symbol: String,
    @SerializedName("current_price")
    val currentPrice: Double,
    @SerializedName("market_cap")
    val marketCap: Long,
    @SerializedName("market_cap_rank")
    val marketCapRank: Int,
    @SerializedName("total_volume")
    val totalVolume: Double,
    @SerializedName("price_change_percentage_24h")
    val priceChangePercentage24h: Double?,
    @SerializedName("price_change_percentage_7d_in_currency")
    val priceChangePercentage7d: Double?,
    @SerializedName("price_change_percentage_14d_in_currency")
    val priceChangePercentage14d: Double?,
    @SerializedName("price_change_percentage_30d_in_currency")
    val priceChangePercentage30d: Double?,
    @SerializedName("price_change_percentage_1y_in_currency")
    val priceChangePercentage1y: Double?,
    @SerializedName("ath")
    val allTimeHigh: Double,
    @SerializedName("ath_change_percentage")
    val athChangePercentage: Double,
    @SerializedName("atl")
    val allTimeLow: Double,
    @SerializedName("atl_change_percentage")
    val atlChangePercentage: Double,
    @SerializedName("last_updated")
    val lastUpdated: String,
    @SerializedName("image")
    val imageUrl: String
) {
    val performanceScore: Double
        get() {
            // Calculate a weighted performance score
            val dayWeight = 0.3
            val weekWeight = 0.25
            val monthWeight = 0.25
            val yearWeight = 0.2

            val day = priceChangePercentage24h ?: 0.0
            val week = priceChangePercentage7d ?: 0.0
            val month = priceChangePercentage30d ?: 0.0
            val year = priceChangePercentage1y ?: 0.0

            return (day * dayWeight +
                    week * weekWeight +
                    month * monthWeight +
                    year * yearWeight)
        }
}
