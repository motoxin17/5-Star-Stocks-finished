package com.fivestar.cryptostockanalyzer.data.api

import com.google.gson.annotations.SerializedName
import retrofit2.http.GET
import retrofit2.http.Query

interface StockApiService {

    @GET("query")
    suspend fun getStockQuote(
        @Query("function") function: String = "GLOBAL_QUOTE",
        @Query("symbol") symbol: String,
        @Query("apikey") apiKey: String
    ): StockQuoteResponse

    @GET("query")
    suspend fun getTopGainers(
        @Query("function") function: String = "TOP_GAINERS_LOSERS",
        @Query("apikey") apiKey: String
    ): TopGainersLosersResponse

    @GET("query")
    suspend fun getDailyAdjustedSeries(
        @Query("function") function: String = "TIME_SERIES_DAILY_ADJUSTED",
        @Query("symbol") symbol: String,
        @Query("outputsize") outputSize: String = "compact",
        @Query("apikey") apiKey: String
    ): DailyTimeSeriesResponse

    @GET("query")
    suspend fun getWeeklyTimeSeries(
        @Query("function") function: String = "TIME_SERIES_WEEKLY",
        @Query("symbol") symbol: String,
        @Query("apikey") apiKey: String
    ): WeeklyTimeSeriesResponse

    @GET("query")
    suspend fun getMonthlyTimeSeries(
        @Query("function") function: String = "TIME_SERIES_MONTHLY",
        @Query("symbol") symbol: String,
        @Query("apikey") apiKey: String
    ): MonthlyTimeSeriesResponse

    @GET("query")
    suspend fun searchSymbols(
        @Query("function") function: String = "SYMBOL_SEARCH",
        @Query("keywords") keywords: String,
        @Query("apikey") apiKey: String
    ): SymbolSearchResponse
}

data class StockQuoteResponse(
    val GlobalQuote: GlobalQuote
)

data class GlobalQuote(
    @SerializedName("01. symbol")
    val symbol: String,
    @SerializedName("02. open")
    val open: String,
    @SerializedName("03. high")
    val high: String,
    @SerializedName("04. low")
    val low: String,
    @SerializedName("05. price")
    val price: String,
    @SerializedName("06. volume")
    val volume: String,
    @SerializedName("07. latest trading day")
    val latestTradingDay: String,
    @SerializedName("08. previous close")
    val previousClose: String,
    @SerializedName("09. change")
    val change: String,
    @SerializedName("10. change percent")
    val changePercent: String
)

data class TopGainersLosersResponse(
    val top_gainers: List<StockQuote>,
    val top_losers: List<StockQuote>,
    val most_actively_traded: List<StockQuote>
)

data class StockQuote(
    @SerializedName("ticker")
    val ticker: String,
    @SerializedName("price")
    val price: String,
    @SerializedName("change_amount")
    val changeAmount: String,
    @SerializedName("change_percentage")
    val changePercentage: String,
    @SerializedName("volume")
    val volume: String
)

data class DailyTimeSeriesResponse(
    @SerializedName("Time Series (Daily)")
    val timeSeries: Map<String, DailyTimeSeriesPoint> = emptyMap()
)

data class DailyTimeSeriesPoint(
    @SerializedName("4. close")
    val close: String
)

data class WeeklyTimeSeriesResponse(
    @SerializedName("Weekly Time Series")
    val timeSeries: Map<String, WeeklyTimeSeriesPoint> = emptyMap()
)

data class WeeklyTimeSeriesPoint(
    @SerializedName("4. close")
    val close: String
)

data class MonthlyTimeSeriesResponse(
    @SerializedName("Monthly Time Series")
    val timeSeries: Map<String, MonthlyTimeSeriesPoint> = emptyMap()
)

data class MonthlyTimeSeriesPoint(
    @SerializedName("4. close")
    val close: String
)

data class SymbolSearchResponse(
    @SerializedName("bestMatches")
    val bestMatches: List<SymbolMatch> = emptyList()
)

data class SymbolMatch(
    @SerializedName("1. symbol")
    val symbol: String,
    @SerializedName("2. name")
    val name: String,
    @SerializedName("3. type")
    val type: String,
    @SerializedName("4. region")
    val region: String,
    @SerializedName("8. currency")
    val currency: String
)
