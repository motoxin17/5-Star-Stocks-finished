package com.fivestar.cryptostockanalyzer.data.model

import com.fivestar.cryptostockanalyzer.data.api.StockQuote

fun StockQuote.toStock(): Stock {
    return Stock(
        symbol = this.ticker,
        name = this.ticker,
        price = this.price.toDoubleOrNull() ?: 0.0,
        change = this.changeAmount.toDoubleOrNull() ?: 0.0,
        changePercent = this.changePercentage.replace("%", "").toDoubleOrNull() ?: 0.0,
        volume = this.volume.toLongOrNull() ?: 0L,
        marketCap = 0L, // Not available in StockQuote
        dayHigh = 0.0, // Not available in StockQuote
        dayLow = 0.0, // Not available in StockQuote
        week52High = 0.0, // Not available in StockQuote
        week52Low = 0.0, // Not available in StockQuote
        previousClose = 0.0, // Not available in StockQuote
        lastUpdated = ""
    )
}
