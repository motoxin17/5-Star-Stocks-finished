package com.fivestar.cryptostockanalyzer.data.repository

import com.fivestar.cryptostockanalyzer.BuildConfig
import com.fivestar.cryptostockanalyzer.data.api.CryptoApiService
import com.fivestar.cryptostockanalyzer.data.api.DailyTimeSeriesResponse
import com.fivestar.cryptostockanalyzer.data.api.StockApiService
import com.fivestar.cryptostockanalyzer.data.local.AssetSnapshotDao
import com.fivestar.cryptostockanalyzer.data.local.AssetSnapshotEntity
import com.fivestar.cryptostockanalyzer.data.mapper.toDomain
import com.fivestar.cryptostockanalyzer.data.mapper.toEntity
import com.fivestar.cryptostockanalyzer.data.model.AssetType
import com.fivestar.cryptostockanalyzer.data.model.CryptoCurrency
import com.fivestar.cryptostockanalyzer.data.model.FinancialAsset
import com.fivestar.cryptostockanalyzer.data.model.FinancialAssetMetrics
import com.fivestar.cryptostockanalyzer.data.api.StockQuote
import com.fivestar.cryptostockanalyzer.utils.Resource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FinancialDataRepository @Inject constructor(
    private val cryptoApiService: CryptoApiService,
    private val stockApiService: StockApiService,
    private val assetSnapshotDao: AssetSnapshotDao
) {

    fun observeLatestAssets(): Flow<List<FinancialAsset>> =
        assetSnapshotDao.observeLatestSnapshots()
            .map { entities -> entities.map { it.toDomain() } }

    fun observeTopPerformers(timeframe: PerformanceTimeframe = PerformanceTimeframe.DAY_1): Flow<List<FinancialAsset>> =
        assetSnapshotDao.observeLatestSnapshots()
            .map { entities ->
                entities.map { it.toDomain() }
                    .sortedByDescending { getPerformanceByTimeframe(it, timeframe) }
                    .take(50)
            }

    fun observeWorstPerformers(timeframe: PerformanceTimeframe = PerformanceTimeframe.DAY_1): Flow<List<FinancialAsset>> =
        assetSnapshotDao.observeLatestSnapshots()
            .map { entities ->
                entities.map { it.toDomain() }
                    .sortedBy { getPerformanceByTimeframe(it, timeframe) }
                    .take(50)
            }

    fun observeAssetsByType(assetType: AssetType): Flow<List<FinancialAsset>> =
        assetSnapshotDao.observeLatestSnapshots()
            .map { entities ->
                entities.map { it.toDomain() }
                    .filter { it.type == assetType }
                    .sortedByDescending { it.performanceScore }
            }

    fun observeComprehensiveRanking(): Flow<ComprehensiveRanking> =
        assetSnapshotDao.observeLatestSnapshots()
            .map { entities ->
                val assets = entities.map { it.toDomain() }

                val cryptoAssets = assets.filter { it.type == AssetType.CRYPTOCURRENCY }
                val stockAssets = assets.filter { it.type == AssetType.STOCK }

                ComprehensiveRanking(
                    overallTopPerformers = assets.sortedByDescending { it.performanceScore }.take(100),
                    cryptoTopPerformers = cryptoAssets.sortedByDescending { it.performanceScore }.take(50),
                    stockTopPerformers = stockAssets.sortedByDescending { it.performanceScore }.take(50),
                    dayTopGainers = assets.sortedByDescending { it.change24hPercent }.take(30),
                    dayTopLosers = assets.sortedBy { it.change24hPercent }.take(30),
                    weekTopPerformers = assets.sortedByDescending { it.metrics.change7dPercent ?: 0.0 }.take(30),
                    monthTopPerformers = assets.sortedByDescending { it.metrics.change30dPercent ?: 0.0 }.take(30)
                )
            }

    private fun getPerformanceByTimeframe(asset: FinancialAsset, timeframe: PerformanceTimeframe): Double {
        return when (timeframe) {
            PerformanceTimeframe.DAY_1 -> asset.change24hPercent
            PerformanceTimeframe.DAY_7 -> asset.metrics.change7dPercent ?: 0.0
            PerformanceTimeframe.DAY_14 -> asset.metrics.change14dPercent ?: 0.0
            PerformanceTimeframe.DAY_30 -> asset.metrics.change30dPercent ?: 0.0
        }
    }

    suspend fun refreshFinancialData(
        forceStockRefresh: Boolean = false
    ): Resource<RefreshResult> = withContext(Dispatchers.IO) {
        try {
            val timestamp = System.currentTimeMillis()
            val apiKey = BuildConfig.ALPHA_VANTAGE_API_KEY

            val previousSnapshots = assetSnapshotDao.getLatestSnapshots()
                .associateBy { it.assetId }

            val cryptoAssets = fetchCryptoAssets(timestamp)
            val shouldRefreshStocks = forceStockRefresh || isStockRefreshDue(timestamp)

            val stockAssets = if (shouldRefreshStocks) {
                fetchStockAssets(apiKey, timestamp)
            } else {
                previousSnapshots.values
                    .filter { it.assetType == AssetType.STOCK }
                    .map { it.toDomain() }
            }

            val allAssets = (cryptoAssets + stockAssets)

            val refreshedAssets = mutableListOf<FinancialAsset>().apply {
                addAll(cryptoAssets)
                if (shouldRefreshStocks) {
                    addAll(stockAssets)
                }
            }

            if (refreshedAssets.isNotEmpty()) {
                assetSnapshotDao.insertSnapshots(refreshedAssets.map { it.toEntity() })
            }

            assetSnapshotDao.deleteOlderThan(timestamp - DATA_RETENTION_WINDOW_MS)

            val alerts = buildAlerts(refreshedAssets, previousSnapshots)

            Resource.Success(
                RefreshResult(
                    totalAssets = allAssets.size,
                    alerts = alerts,
                    cryptoRefreshed = cryptoAssets.isNotEmpty(),
                    stockRefreshed = shouldRefreshStocks
                )
            )
        } catch (ex: Exception) {
            Resource.Error("Failed to refresh data: ${ex.message ?: "unknown error"}")
        }
    }

    private suspend fun fetchCryptoAssets(timestamp: Long): List<FinancialAsset> {
        val allCrypto = mutableListOf<FinancialAsset>()

        // Fetch top performing cryptos
        val topPerforming = cryptoApiService.getTopPerformingCryptocurrencies()
        allCrypto.addAll(topPerforming.map { crypto ->
            crypto.toFinancialAsset(timestamp)
        })

        // Fetch worst performing cryptos for comprehensive analysis
        val worstPerforming = cryptoApiService.getWorstPerformingCryptocurrencies()
        allCrypto.addAll(worstPerforming.map { crypto ->
            crypto.toFinancialAsset(timestamp)
        })

        // Fetch 7-day performers
        val weekPerformers = cryptoApiService.getCryptocurrenciesBy7DayPerformance()
        allCrypto.addAll(weekPerformers.map { crypto ->
            crypto.toFinancialAsset(timestamp)
        })

        // Fetch 30-day performers
        val monthPerformers = cryptoApiService.getCryptocurrenciesBy30DayPerformance()
        allCrypto.addAll(monthPerformers.map { crypto ->
            crypto.toFinancialAsset(timestamp)
        })

        // Remove duplicates and return unique assets
        return allCrypto.distinctBy { it.id }
    }

    private suspend fun fetchStockAssets(
        apiKey: String,
        timestamp: Long
    ): List<FinancialAsset> {
        val stockResponse = stockApiService.getTopGainers(apiKey = apiKey)
        return stockResponse.top_gainers
            .take(MAX_STOCK_SYMBOLS)
            .mapNotNull { quote ->
                val timeSeries = runCatching {
                    stockApiService.getDailyAdjustedSeries(
                        symbol = quote.ticker,
                        apiKey = apiKey
                    )
                }.getOrNull()

                mapStockQuoteToAsset(quote, timeSeries, timestamp)
            }
    }

    private fun CryptoCurrency.toFinancialAsset(timestamp: Long): FinancialAsset {
        val change24h = priceChangePercentage24h ?: 0.0
        val metrics = FinancialAssetMetrics(
            change7dPercent = priceChangePercentage7d,
            change14dPercent = priceChangePercentage14d,
            change30dPercent = priceChangePercentage30d
        )

        return FinancialAsset(
            id = id,
            name = name,
            symbol = symbol,
            type = AssetType.CRYPTOCURRENCY,
            price = currentPrice,
            change24hPercent = change24h,
            metrics = metrics,
            performanceScore = computePerformanceScore(
                dayChange = change24h,
                longTermChanges = listOfNotNull(
                    metrics.change7dPercent,
                    metrics.change14dPercent,
                    metrics.change30dPercent,
                    priceChangePercentage1y
                )
            ),
            imageUrl = imageUrl,
            lastUpdated = timestamp
        )
    }

    private fun mapStockQuoteToAsset(
        quote: StockQuote,
        timeSeries: DailyTimeSeriesResponse?,
        timestamp: Long
    ): FinancialAsset? {
        val latestPrice = quote.price.toDoubleOrNull() ?: return null
        val dailyChangePercent = quote.changePercentage
            .replace("%", "")
            .toDoubleOrNull() ?: 0.0

        val metrics = deriveStockMetrics(latestPrice, timeSeries)

        return FinancialAsset(
            id = quote.ticker,
            name = quote.ticker,
            symbol = quote.ticker,
            type = AssetType.STOCK,
            price = latestPrice,
            change24hPercent = dailyChangePercent,
            metrics = metrics,
            performanceScore = computePerformanceScore(
                dayChange = dailyChangePercent,
                longTermChanges = listOfNotNull(
                    metrics.change7dPercent,
                    metrics.change14dPercent,
                    metrics.change30dPercent
                )
            ),
            imageUrl = null,
            lastUpdated = timestamp
        )
    }

    private fun deriveStockMetrics(
        latestPrice: Double,
        timeSeries: DailyTimeSeriesResponse?
    ): FinancialAssetMetrics {
        if (timeSeries == null || timeSeries.timeSeries.isEmpty()) {
            return FinancialAssetMetrics(null, null, null)
        }

        val orderedSeries = timeSeries.timeSeries.entries
            .mapNotNull { (dateString, point) ->
                val close = point.close.toDoubleOrNull() ?: return@mapNotNull null
                runCatching { LocalDate.parse(dateString, DATE_FORMATTER) to close }.getOrNull()
            }
            .sortedByDescending { it.first }

        if (orderedSeries.isEmpty()) {
            return FinancialAssetMetrics(null, null, null)
        }

        val latestDate = orderedSeries.first().first
        val seriesByDate = orderedSeries.associate { it.first to it.second }

        val change7d = computeChangeForWindow(latestPrice, latestDate, seriesByDate, 7)
        val change14d = computeChangeForWindow(latestPrice, latestDate, seriesByDate, 14)
        val change30d = computeChangeForWindow(latestPrice, latestDate, seriesByDate, 30)

        return FinancialAssetMetrics(
            change7dPercent = change7d,
            change14dPercent = change14d,
            change30dPercent = change30d
        )
    }

    private fun computeChangeForWindow(
        latestPrice: Double,
        latestDate: LocalDate,
        seriesByDate: Map<LocalDate, Double>,
        windowDays: Long
    ): Double? {
        val targetDate = seriesByDate.keys
            .sortedDescending()
            .firstOrNull { date ->
                ChronoUnit.DAYS.between(date, latestDate) >= windowDays
            } ?: return null

        val targetPrice = seriesByDate[targetDate] ?: return null
        return if (targetPrice > 0) {
            ((latestPrice - targetPrice) / targetPrice) * 100.0
        } else {
            null
        }
    }

    private fun computePerformanceScore(
        dayChange: Double,
        longTermChanges: List<Double>
    ): Double {
        if (longTermChanges.isEmpty()) {
            return dayChange
        }

        val weights = generateWeights(longTermChanges.size)
        val weightedLongTerm = longTermChanges.zip(weights) { change, weight ->
            change * weight
        }.sum()

        return (dayChange * DAY_CHANGE_WEIGHT) + weightedLongTerm
    }

    private fun generateWeights(size: Int): List<Double> {
        if (size == 0) return emptyList()
        val weightSum = (1..size).sum()
        val normalizedWeights = (1..size).map { it / weightSum.toDouble() }
        val longTermWeight = 1.0 - DAY_CHANGE_WEIGHT
        return normalizedWeights.map { it * longTermWeight }
    }

    private suspend fun isStockRefreshDue(currentTimestamp: Long): Boolean {
        val lastRefresh = assetSnapshotDao.getLatestTimestampForType(AssetType.STOCK)
        return lastRefresh?.let { currentTimestamp - it >= STOCK_REFRESH_INTERVAL_MS } ?: true
    }

    private fun buildAlerts(
        latestAssets: List<FinancialAsset>,
        previousSnapshots: Map<String, AssetSnapshotEntity>
    ): List<AssetAlert> {
        return latestAssets.mapNotNull { asset ->
            val threshold = if (asset.type == AssetType.CRYPTOCURRENCY) {
                CRYPTO_ALERT_THRESHOLD
            } else {
                STOCK_ALERT_THRESHOLD
            }

            val previous = previousSnapshots[asset.id]
            val previousChange = previous?.change24h ?: 0.0

            val exceedsThreshold = abs(asset.change24hPercent) >= threshold
            val wasPreviouslyBelow = abs(previousChange) < threshold

            if (exceedsThreshold && wasPreviouslyBelow) {
                AssetAlert(
                    asset = asset,
                    changeMagnitude = asset.change24hPercent,
                    threshold = threshold
                )
            } else {
                null
            }
        }
    }

    companion object {
        private const val MAX_STOCK_SYMBOLS = 40
        private const val DAY_CHANGE_WEIGHT = 0.35
        private const val DATA_RETENTION_WINDOW_MS = 1000L * 60L * 60L * 24L * 35L // 35 days

        private const val STOCK_REFRESH_INTERVAL_MS = 1000L * 60L * 60L * 3L
        private const val CRYPTO_ALERT_THRESHOLD = 12.0
        private const val STOCK_ALERT_THRESHOLD = 6.0

        private val DATE_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")
    }
}

data class RefreshResult(
    val totalAssets: Int,
    val alerts: List<AssetAlert>,
    val cryptoRefreshed: Boolean,
    val stockRefreshed: Boolean
)

data class AssetAlert(
    val asset: FinancialAsset,
    val changeMagnitude: Double,
    val threshold: Double
)

data class ComprehensiveRanking(
        val overallTopPerformers: List<FinancialAsset>,
    val cryptoTopPerformers: List<FinancialAsset>,
    val stockTopPerformers: List<FinancialAsset>,
    val dayTopGainers: List<FinancialAsset>,
    val dayTopLosers: List<FinancialAsset>,
    val weekTopPerformers: List<FinancialAsset>,
    val monthTopPerformers: List<FinancialAsset>
)

enum class PerformanceTimeframe {
    DAY_1, DAY_7, DAY_14, DAY_30
}
