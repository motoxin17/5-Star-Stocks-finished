package com.fivestar.cryptostockanalyzer.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fivestar.cryptostockanalyzer.data.model.AssetType
import com.fivestar.cryptostockanalyzer.data.model.FinancialAsset
import com.fivestar.cryptostockanalyzer.data.repository.AssetAlert
import com.fivestar.cryptostockanalyzer.data.repository.FinancialDataRepository
import com.fivestar.cryptostockanalyzer.data.repository.RefreshResult
import com.fivestar.cryptostockanalyzer.utils.Resource
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class FinancialViewModel @Inject constructor(
    private val repository: FinancialDataRepository
) : ViewModel() {

    private val _assetState =
        MutableStateFlow<Resource<List<FinancialAsset>>>(Resource.Loading)
    val assetState: StateFlow<Resource<List<FinancialAsset>>> = _assetState.asStateFlow()

    private val _selectedFilter = MutableStateFlow(FilterType.ALL)
    val selectedFilter: StateFlow<FilterType> = _selectedFilter.asStateFlow()

    private val _selectedRange = MutableStateFlow(TimeRange.ONE_WEEK)
    val selectedRange: StateFlow<TimeRange> = _selectedRange.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _cryptoInterval = MutableStateFlow(RefreshInterval.FIFTEEN_MINUTES)
    val cryptoInterval: StateFlow<RefreshInterval> = _cryptoInterval.asStateFlow()

    private val _stockInterval = MutableStateFlow(RefreshInterval.THREE_HOURS)
    val stockInterval: StateFlow<RefreshInterval> = _stockInterval.asStateFlow()

    private val _isStreaming = MutableStateFlow(false)
    val isStreaming: StateFlow<Boolean> = _isStreaming.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _alerts = MutableSharedFlow<List<AssetAlert>>(extraBufferCapacity = 1)
    val alerts: SharedFlow<List<AssetAlert>> = _alerts.asSharedFlow()

    private val _errorMessages = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val errorMessages: SharedFlow<String> = _errorMessages.asSharedFlow()

    private val _comprehensiveRanking = MutableStateFlow<com.fivestar.cryptostockanalyzer.data.repository.ComprehensiveRanking?>(null)
    val comprehensiveRanking: StateFlow<com.fivestar.cryptostockanalyzer.data.repository.ComprehensiveRanking?> = _comprehensiveRanking.asStateFlow()

    private var streamingJob: Job? = null
    private var lastStockRefreshTimestamp: Long = 0L
    private var lastCryptoRefreshTimestamp: Long = 0L

    init {
        observeAssets()
        observeComprehensiveRanking()
        refreshData(forceStockRefresh = true)
    }

    private fun observeAssets() {
        viewModelScope.launch {
            repository.observeLatestAssets()
                .catch { throwable ->
                    _assetState.value = Resource.Error(throwable.message ?: "Unknown error")
                }
                .collect { assets ->
                    _assetState.value = Resource.Success(assets)
                }
        }
    }

    private fun observeComprehensiveRanking() {
        viewModelScope.launch {
            repository.observeComprehensiveRanking()
                .catch { throwable ->
                    _errorMessages.emit("Failed to load rankings: ${throwable.message}")
                }
                .collect { ranking ->
                    _comprehensiveRanking.value = ranking
                }
        }
    }

    fun refreshData(forceStockRefresh: Boolean = false) {
        viewModelScope.launch {
            performRefresh(forceStockRefresh)
        }
    }

    private suspend fun performRefresh(forceStockRefresh: Boolean) {
        if (_isRefreshing.value) return
        _isRefreshing.value = true

        when (val result = repository.refreshFinancialData(forceStockRefresh)) {
            is Resource.Success -> handleRefreshSuccess(result.data)
            is Resource.Error -> handleRefreshFailure(result.message)
            Resource.Loading -> Unit
        }

        _isRefreshing.value = false
    }

    private suspend fun handleRefreshSuccess(result: RefreshResult) {
        val now = System.currentTimeMillis()
        if (result.cryptoRefreshed) {
            lastCryptoRefreshTimestamp = now
        }
        if (result.stockRefreshed) {
            lastStockRefreshTimestamp = now
        }
        if (result.alerts.isNotEmpty()) {
            _alerts.emit(result.alerts)
        }
    }

    private suspend fun handleRefreshFailure(message: String) {
        if (_assetState.value is Resource.Success &&
            (_assetState.value as Resource.Success<List<FinancialAsset>>).data.isNotEmpty()
        ) {
            _errorMessages.emit(message)
        } else {
            _assetState.value = Resource.Error(message)
        }
    }

    fun setFilter(filterType: FilterType) {
        _selectedFilter.value = filterType
    }

    fun setTimeRange(range: TimeRange) {
        _selectedRange.value = range
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setCryptoInterval(interval: RefreshInterval) {
        if (_cryptoInterval.value == interval) return
        _cryptoInterval.value = interval
        restartStreamingIfNeeded()
    }

    fun setStockInterval(interval: RefreshInterval) {
        if (_stockInterval.value == interval) return
        _stockInterval.value = interval
        lastStockRefreshTimestamp = 0L
        restartStreamingIfNeeded()
    }

    fun setStreamingEnabled(enabled: Boolean) {
        if (_isStreaming.value == enabled) return
        _isStreaming.value = enabled
        if (enabled) {
            startStreaming()
        } else {
            stopStreaming()
        }
    }

    private fun startStreaming() {
        stopStreaming()
        streamingJob = viewModelScope.launch {
            performRefresh(forceStockRefresh = true)
            while (isActive) {
                delay(_cryptoInterval.value.durationMillis)
                val forceStock = shouldForceStockRefresh(System.currentTimeMillis())
                performRefresh(forceStockRefresh = forceStock)
            }
        }
    }

    private fun stopStreaming() {
        streamingJob?.cancel()
        streamingJob = null
    }

    private fun restartStreamingIfNeeded() {
        if (_isStreaming.value) {
            startStreaming()
        }
    }

    private fun shouldForceStockRefresh(currentTime: Long): Boolean {
        val last = lastStockRefreshTimestamp
        return last == 0L || currentTime - last >= _stockInterval.value.durationMillis
    }

    fun getFilteredAssets(): List<FinancialAsset> {
        val assets = when (val state = _assetState.value) {
            is Resource.Success -> state.data
            else -> emptyList()
        }

        val filteredByType = when (_selectedFilter.value) {
            FilterType.ALL -> assets
            FilterType.CRYPTOCURRENCY ->
                assets.filter { it.type == AssetType.CRYPTOCURRENCY }
            FilterType.STOCK ->
                assets.filter { it.type == AssetType.STOCK }
        }

        val filteredBySearch =
            if (_searchQuery.value.isBlank()) {
                filteredByType
            } else {
                val query = _searchQuery.value.trim().lowercase()
                filteredByType.filter { asset ->
                    asset.name.lowercase().contains(query) ||
                        asset.symbol.lowercase().contains(query)
                }
            }

        return filteredBySearch.sortedByDescending { asset ->
            asset.valueForRange(_selectedRange.value) ?: asset.change24hPercent
        }
    }

    private fun FinancialAsset.valueForRange(range: TimeRange): Double? =
        when (range) {
            TimeRange.ONE_DAY -> change24hPercent
            TimeRange.ONE_WEEK -> metrics.change7dPercent
            TimeRange.TWO_WEEKS -> metrics.change14dPercent
            TimeRange.ONE_MONTH -> metrics.change30dPercent
        }
}

enum class FilterType {
    ALL,
    CRYPTOCURRENCY,
    STOCK
}

enum class TimeRange(val label: String) {
    ONE_DAY("24h"),
    ONE_WEEK("7d"),
    TWO_WEEKS("14d"),
    ONE_MONTH("30d");

    companion object {
        val valuesList: List<TimeRange> = values().toList()
    }
}

enum class RefreshInterval(val label: String, val durationMillis: Long) {
    ONE_MINUTE("1m", 60_000L),
    FIVE_MINUTES("5m", 300_000L),
    FIFTEEN_MINUTES("15m", 900_000L),
    THIRTY_MINUTES("30m", 1_800_000L),
    ONE_HOUR("1h", 3_600_000L),
    THREE_HOURS("3h", 10_800_000L);

    companion object {
        val CryptoOptions = listOf(ONE_MINUTE, FIVE_MINUTES, FIFTEEN_MINUTES, THIRTY_MINUTES)
        val StockOptions = listOf(FIFTEEN_MINUTES, THIRTY_MINUTES, ONE_HOUR, THREE_HOURS)
    }
}
