package com.example.data.model

data class MarketRatesSnapshot(
    val gold24kPerGram: Double,
    val gold22kPerGram: Double,
    val gold18kPerGram: Double,
    val gold14kPerGram: Double,
    val silverPerGram: Double,
    val usdToInr: Double,
    val xauUsdPerOz: Double,
    val xagUsdPerOz: Double,
    val city: String,
    val sourceName: String,
    val updatedAtMillis: Long,
    val isOutdated: Boolean = false,
    val isAdminOverride: Boolean = false
) {
    fun rateForPurity(purity: String): Double = when (purity) {
        "24K" -> gold24kPerGram
        "22K" -> gold22kPerGram
        "18K" -> gold18kPerGram
        "14K" -> gold14kPerGram
        "999" -> silverPerGram
        "925" -> silverPerGram * 0.925
        else -> gold22kPerGram
    }
}

sealed interface LiveRatesState {
    data object Loading : LiveRatesState
    data class Available(val snapshot: MarketRatesSnapshot) : LiveRatesState
    data class Unavailable(
        val reason: String,
        val cachedSnapshot: MarketRatesSnapshot? = null
    ) : LiveRatesState
}

enum class ChartRange(val labelKey: String, val yahooRange: String, val yahooInterval: String) {
    DAILY("1D", "1d", "15m"),
    WEEKLY("1W", "5d", "1h"),
    MONTHLY("1M", "1mo", "1d"),
    YEARLY("1Y", "1y", "1wk")
}

data class RateHistoryPoint(
    val timestampMillis: Long,
    val label: String,
    val price24kPerGram: Double,
    val price22kPerGram: Double
)

sealed interface HistoryUiState {
    data object Loading : HistoryUiState
    data class Success(
        val points: List<RateHistoryPoint>,
        val source: String
    ) : HistoryUiState
    data class Unavailable(val message: String) : HistoryUiState
}
