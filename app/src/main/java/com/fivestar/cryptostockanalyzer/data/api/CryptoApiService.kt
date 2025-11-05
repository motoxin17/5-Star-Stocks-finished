package com.fivestar.cryptostockanalyzer.data.api

import com.fivestar.cryptostockanalyzer.data.model.CryptoCurrency
import retrofit2.http.GET
import retrofit2.http.Query

interface CryptoApiService {

    @GET("api/v3/coins/markets")
    suspend fun getAllCryptocurrencies(
        @Query("vs_currency") currency: String = "usd",
        @Query("order") order: String = "market_cap_desc",
        @Query("per_page") perPage: Int = 250,
        @Query("page") page: Int = 1,
        @Query("sparkline") sparkline: Boolean = false,
        @Query("price_change_percentage") priceChangePercentage: String = "1h,24h,7d,14d,30d,60d,200d,1y"
    ): List<CryptoCurrency>

    @GET("api/v3/coins/markets")
    suspend fun getTopPerformingCryptocurrencies(
        @Query("vs_currency") currency: String = "usd",
        @Query("order") order: String = "price_change_percentage_24h_desc",
        @Query("per_page") perPage: Int = 250,
        @Query("page") page: Int = 1,
        @Query("sparkline") sparkline: Boolean = false,
        @Query("price_change_percentage") priceChangePercentage: String = "1h,24h,7d,14d,30d,60d,200d,1y"
    ): List<CryptoCurrency>

    @GET("api/v3/coins/markets")
    suspend fun getWorstPerformingCryptocurrencies(
        @Query("vs_currency") currency: String = "usd",
        @Query("order") order: String = "price_change_percentage_24h_asc",
        @Query("per_page") perPage: Int = 250,
        @Query("page") page: Int = 1,
        @Query("sparkline") sparkline: Boolean = false,
        @Query("price_change_percentage") priceChangePercentage: String = "1h,24h,7d,14d,30d,60d,200d,1y"
    ): List<CryptoCurrency>

    @GET("api/v3/coins/markets")
    suspend fun getCryptocurrenciesBy7DayPerformance(
        @Query("vs_currency") currency: String = "usd",
        @Query("order") order: String = "price_change_percentage_7d_desc",
        @Query("per_page") perPage: Int = 250,
        @Query("page") page: Int = 1,
        @Query("sparkline") sparkline: Boolean = false,
        @Query("price_change_percentage") priceChangePercentage: String = "1h,24h,7d,14d,30d,60d,200d,1y"
    ): List<CryptoCurrency>

    @GET("api/v3/coins/markets")
    suspend fun getCryptocurrenciesBy30DayPerformance(
        @Query("vs_currency") currency: String = "usd",
        @Query("order") order: String = "price_change_percentage_30d_desc",
        @Query("per_page") perPage: Int = 250,
        @Query("page") page: Int = 1,
        @Query("sparkline") sparkline: Boolean = false,
        @Query("price_change_percentage") priceChangePercentage: String = "1h,24h,7d,14d,30d,60d,200d,1y"
    ): List<CryptoCurrency>
}
