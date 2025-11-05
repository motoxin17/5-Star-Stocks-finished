package com.fivestar.cryptostockanalyzer.presentation.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.fivestar.cryptostockanalyzer.data.model.FinancialAsset
import com.fivestar.cryptostockanalyzer.presentation.components.FinancialAssetCard
import com.fivestar.cryptostockanalyzer.presentation.viewmodel.FinancialViewModel
import com.fivestar.cryptostockanalyzer.presentation.viewmodel.FilterType
import com.fivestar.cryptostockanalyzer.presentation.viewmodel.RefreshInterval
import com.fivestar.cryptostockanalyzer.presentation.viewmodel.TimeRange
import com.fivestar.cryptostockanalyzer.utils.Resource
import kotlinx.coroutines.flow.collectLatest

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: FinancialViewModel = hiltViewModel()
) {
    val assetState by viewModel.assetState.collectAsState()
    val selectedFilter by viewModel.selectedFilter.collectAsState()
    val selectedRange by viewModel.selectedRange.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val isRefreshing by viewModel.isRefreshing.collectAsState()
    val isStreaming by viewModel.isStreaming.collectAsState()
    val cryptoInterval by viewModel.cryptoInterval.collectAsState()
    val stockInterval by viewModel.stockInterval.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.alerts.collectLatest { alerts ->
            alerts.forEach { alert ->
                val label = "${alert.asset.symbol} ${formatChange(alert.changeMagnitude)}"
                snackbarHostState.showSnackbar(
                    message = "Alert: $label triggered (>${alert.threshold}%)",
                    withDismissAction = true,
                    duration = SnackbarDuration.Short
                )
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.errorMessages.collectLatest { message ->
            snackbarHostState.showSnackbar(
                message = message,
                withDismissAction = true,
                duration = SnackbarDuration.Short
            )
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = "Market Pulse",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                actions = {
                    IconButton(
                        onClick = { viewModel.refreshData(forceStockRefresh = true) },
                        enabled = !isRefreshing
                    ) {
                        if (isRefreshing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Refresh data"
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        HomeScreenContent(
            modifier = Modifier.padding(innerPadding),
            assetState = assetState,
            selectedFilter = selectedFilter,
            selectedRange = selectedRange,
            searchQuery = searchQuery,
            onSearchQueryChange = viewModel::setSearchQuery,
            onFilterSelected = viewModel::setFilter,
            onRangeSelected = viewModel::setTimeRange,
            isStreaming = isStreaming,
            onStreamingToggle = viewModel::setStreamingEnabled,
            cryptoInterval = cryptoInterval,
            onCryptoIntervalSelected = viewModel::setCryptoInterval,
            stockInterval = stockInterval,
            onStockIntervalSelected = viewModel::setStockInterval,
            onRetry = { viewModel.refreshData(forceStockRefresh = true) },
            isRefreshing = isRefreshing,
            assetsProvider = { viewModel.getFilteredAssets() },
            viewModel = viewModel
        )
    }
}

@Composable
private fun HomeScreenContent(
    modifier: Modifier,
    assetState: Resource<List<FinancialAsset>>,
    selectedFilter: FilterType,
    selectedRange: TimeRange,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onFilterSelected: (FilterType) -> Unit,
    onRangeSelected: (TimeRange) -> Unit,
    isStreaming: Boolean,
    onStreamingToggle: (Boolean) -> Unit,
    cryptoInterval: RefreshInterval,
    onCryptoIntervalSelected: (RefreshInterval) -> Unit,
    stockInterval: RefreshInterval,
    onStockIntervalSelected: (RefreshInterval) -> Unit,
    onRetry: () -> Unit,
    isRefreshing: Boolean,
    assetsProvider: () -> List<FinancialAsset>,
    viewModel: FinancialViewModel
) {
    val comprehensiveRanking by viewModel.comprehensiveRanking.collectAsState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Text(
            text = "🚀 Comprehensive Market Analysis",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            placeholder = { Text("Search all cryptocurrencies and stocks...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp)
        )

        LiveControls(
            isStreaming = isStreaming,
            onStreamingToggle = onStreamingToggle,
            cryptoInterval = cryptoInterval,
            onCryptoIntervalSelected = onCryptoIntervalSelected,
            stockInterval = stockInterval,
            onStockIntervalSelected = onStockIntervalSelected
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterType.values().forEach { filter ->
                FilterChip(
                    selected = selectedFilter == filter,
                    onClick = { onFilterSelected(filter) },
                    label = {
                        Text(
                            text = when (filter) {
                                FilterType.ALL -> "All Assets"
                                FilterType.CRYPTOCURRENCY -> "Crypto"
                                FilterType.STOCK -> "Stocks"
                            }
                        )
                    }
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TimeRange.valuesList.forEach { range ->
                FilterChip(
                    selected = selectedRange == range,
                    onClick = { onRangeSelected(range) },
                    label = { Text(range.label) }
                )
            }
        }

        when (assetState) {
            Resource.Loading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator()
                        Text(
                            text = "Analyzing all cryptocurrencies and stocks...",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(top = 16.dp)
                        )
                    }
                }
            }

            is Resource.Error -> {
                val message = (assetState as Resource.Error).message
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Unable to load market data",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = message,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                        TextButton(
                            onClick = onRetry,
                            modifier = Modifier.padding(top = 16.dp)
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = "Retry")
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Retry")
                        }
                    }
                }
            }

            is Resource.Success -> {
                val assets = assetsProvider()
                if (assets.isEmpty()) {
                    EmptyState(isRefreshing = isRefreshing)
                } else {
                    comprehensiveRanking?.let { ranking ->
                        ComprehensiveRankingContent(
                            ranking = ranking,
                            selectedRange = selectedRange,
                            searchQuery = searchQuery,
                            selectedFilter = selectedFilter
                        )
                    } ?: run {
                        AssetList(
                            assets = assets,
                            selectedRange = selectedRange
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ComprehensiveRankingContent(
    ranking: com.fivestar.cryptostockanalyzer.data.repository.ComprehensiveRanking,
    selectedRange: TimeRange,
    searchQuery: String,
    selectedFilter: FilterType
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        // Overall Top Performers
        if (selectedFilter == FilterType.ALL && searchQuery.isEmpty()) {
            item {
                RankingSection(
                    title = "🏆 Overall Top Performers",
                    subtitle = "Best performing assets across all markets",
                    assets = ranking.overallTopPerformers.take(20),
                    selectedRange = selectedRange
                )
            }
        }

        // Crypto Top Performers
        if (selectedFilter == FilterType.ALL || selectedFilter == FilterType.CRYPTOCURRENCY) {
            item {
                RankingSection(
                    title = "₿ Top Cryptocurrencies",
                    subtitle = "Best performing cryptocurrencies",
                    assets = ranking.cryptoTopPerformers.take(15),
                    selectedRange = selectedRange
                )
            }
        }

        // Stock Top Performers
        if (selectedFilter == FilterType.ALL || selectedFilter == FilterType.STOCK) {
            item {
                RankingSection(
                    title = "📈 Top Stocks",
                    subtitle = "Best performing stocks",
                    assets = ranking.stockTopPerformers.take(15),
                    selectedRange = selectedRange
                )
            }
        }

        // Day Top Gainers
        if (selectedFilter == FilterType.ALL && searchQuery.isEmpty()) {
            item {
                RankingSection(
                    title = "🚀 Today's Top Gainers",
                    subtitle = "Biggest gains in the last 24 hours",
                    assets = ranking.dayTopGainers.take(10),
                    selectedRange = TimeRange.ONE_DAY
                )
            }
        }

        // Week Top Performers
        if (selectedFilter == FilterType.ALL && searchQuery.isEmpty()) {
            item {
                RankingSection(
                    title = "📅 Week's Best Performers",
                    subtitle = "Top performers over the last 7 days",
                    assets = ranking.weekTopPerformers.take(10),
                    selectedRange = TimeRange.ONE_WEEK
                )
            }
        }

        // Month Top Performers
        if (selectedFilter == FilterType.ALL && searchQuery.isEmpty()) {
            item {
                RankingSection(
                    title = "🌙 Month's Best Performers",
                    subtitle = "Top performers over the last 30 days",
                    assets = ranking.monthTopPerformers.take(10),
                    selectedRange = TimeRange.ONE_MONTH
                )
            }
        }
    }
}

@Composable
private fun RankingSection(
    title: String,
    subtitle: String,
    assets: List<FinancialAsset>,
    selectedRange: TimeRange
) {
    Column {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 4.dp)
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        assets.forEachIndexed { index, asset ->
            val change = when (selectedRange) {
                TimeRange.ONE_DAY -> asset.change24hPercent
                TimeRange.ONE_WEEK -> asset.metrics.change7dPercent
                TimeRange.TWO_WEEKS -> asset.metrics.change14dPercent
                TimeRange.ONE_MONTH -> asset.metrics.change30dPercent
            }
            FinancialAssetCard(
                asset = asset,
                rank = index + 1,
                changeLabel = selectedRange.label,
                changePercent = change
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LiveControls(
    isStreaming: Boolean,
    onStreamingToggle: (Boolean) -> Unit,
    cryptoInterval: RefreshInterval,
    onCryptoIntervalSelected: (RefreshInterval) -> Unit,
    stockInterval: RefreshInterval,
    onStockIntervalSelected: (RefreshInterval) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Live updates",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "Stream prices and alerts without leaving the screen.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = isStreaming,
                onCheckedChange = onStreamingToggle
            )
        }

        Text(
            text = "Crypto refresh interval",
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(top = 12.dp, bottom = 6.dp)
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            RefreshInterval.CryptoOptions.forEach { interval ->
                FilterChip(
                    selected = cryptoInterval == interval,
                    onClick = { onCryptoIntervalSelected(interval) },
                    label = { Text(interval.label) },
                    enabled = isStreaming || cryptoInterval == interval
                )
            }
        }

        Text(
            text = "Stock refresh interval",
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(top = 12.dp, bottom = 6.dp)
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            RefreshInterval.StockOptions.forEach { interval ->
                FilterChip(
                    selected = stockInterval == interval,
                    onClick = { onStockIntervalSelected(interval) },
                    label = { Text(interval.label) },
                    enabled = isStreaming || stockInterval == interval
                )
            }
        }
    }
}

@Composable
private fun EmptyState(isRefreshing: Boolean) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        if (isRefreshing) {
            CircularProgressIndicator()
        } else {
            Text(
                text = "No assets match your filters right now.",
                style = MaterialTheme.typography.titleMedium
            )
        }
    }
}

@Composable
private fun AssetList(
    assets: List<FinancialAsset>,
    selectedRange: TimeRange
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        itemsIndexed(assets) { index, asset ->
            val change = when (selectedRange) {
                TimeRange.ONE_DAY -> asset.change24hPercent
                TimeRange.ONE_WEEK -> asset.metrics.change7dPercent
                TimeRange.TWO_WEEKS -> asset.metrics.change14dPercent
                TimeRange.ONE_MONTH -> asset.metrics.change30dPercent
            }
            FinancialAssetCard(
                asset = asset,
                rank = index + 1,
                changeLabel = selectedRange.label,
                changePercent = change
            )
        }
    }
}

private fun formatChange(value: Double): String {
    val sign = if (value >= 0) "+" else ""
    return "$sign${String.format("%.2f", value)}%"
}
