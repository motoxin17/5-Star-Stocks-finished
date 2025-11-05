package com.fivestar.cryptostockanalyzer.data.model

import com.google.gson.annotations.SerializedName

data class Stock(
    @SerializedName("symbol")
    val symbol: String,
    @SerializedName("name")
    val name: String,
    @SerializedName("price")
    val price: Double,
    @SerializedName("change")
    val change: Double,
    @SerializedName("change_percent")
    val changePercent: Double,
    @SerializedName("volume")
    val volume: Long,
    @SerializedName("market_cap")
    val marketCap: Long,
    @SerializedName("day_high")
    val dayHigh: Double,
    @SerializedName("day_low")
    val dayLow: Double,
    @SerializedName("week_52_high")
    val week52High: Double,
    @SerializedName("week_52_low")
    val week52Low: Double,
    @SerializedName("previous_close")
    val previousClose: Double,
    @SerializedName("last_updated")
    val lastUpdated: String
) {
    val performanceScore: Double
        get() {
            // Calculate performance based on various metrics
            val dailyChangeWeight = 0.4
            val weeklyRangeWeight = 0.3
            val yearlyRangeWeight = 0.3

            val weeklyPerformance = ((price - week52Low) / (week52High - week52Low)) * 100
            val yearlyPerformance = weeklyPerformance // Using same calculation for demo

            return (changePercent * dailyChangeWeight +
                    weeklyPerformance * weeklyRangeWeight +
                    yearlyPerformance * yearlyRangeWeight)
        }
}