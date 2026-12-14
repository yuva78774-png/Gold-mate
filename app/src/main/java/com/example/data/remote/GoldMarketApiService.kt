package com.example.data.remote

import com.example.data.model.ChartRange
import com.example.data.model.MarketConfig
import com.example.data.model.MarketRatesSnapshot
import com.example.data.model.RateHistoryPoint
import com.example.data.model.SupportedCity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.SimpleDateFormat
import java.time.Instant
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

data class SpotMetalQuote(
    val priceUsdPerOz: Double,
    val updatedAtMillis: Long
)

class GoldMarketApiService {
    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    suspend fun fetchLiveRates(
        city: SupportedCity,
        config: MarketConfig
    ): Result<MarketRatesSnapshot> = withContext(Dispatchers.IO) {
        if (config.adminOverrideActive && config.overrideGold24kPerGram > 0.0) {
            val g24 = round2(config.overrideGold24kPerGram + city.premiumPerGram24k)
            val g22 = round2(
                (if (config.overrideGold22kPerGram > 0.0) config.overrideGold22kPerGram else g24 * 0.9167) +
                    city.premiumPerGram24k * 0.9167
            )
            val g18 = round2(
                (if (config.overrideGold18kPerGram > 0.0) config.overrideGold18kPerGram else g24 * 0.75) +
                    city.premiumPerGram24k * 0.75
            )
            val g14 = round2(g24 * 0.5833)
            val ag = round2(config.overrideSilverPerGram + city.silverPremiumPerGram)
            val updatedMillis = config.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
            return@withContext Result.success(
                MarketRatesSnapshot(
                    gold24kPerGram = g24,
                    gold22kPerGram = g22,
                    gold18kPerGram = g18,
                    gold14kPerGram = g14,
                    silverPerGram = ag,
                    usdToInr = 0.0,
                    xauUsdPerOz = 0.0,
                    xagUsdPerOz = 0.0,
                    city = city.name,
                    sourceName = "Admin Verified Bullion Rate (${config.rateSourceNote.ifBlank { "Official Override" }})",
                    updatedAtMillis = updatedMillis,
                    isOutdated = (System.currentTimeMillis() - updatedMillis) > STALE_THRESHOLD_MS,
                    isAdminOverride = true
                )
            )
        }

        if (!config.spotApiEnabled) {
            return@withContext Result.failure(
                IllegalStateException("Live spot API feed is disabled by administrator configuration.")
            )
        }

        return@withContext try {
            val xauDeferred = async { fetchSpotMetal("XAU") }
            val xagDeferred = async { fetchSpotMetal("XAG") }
            val fxDeferred = async { fetchUsdToInr() }

            val xau = xauDeferred.await()
            val xag = xagDeferred.await()
            val usdToInr = fxDeferred.await()

            val base24kInr = ((xau.priceUsdPerOz * usdToInr) / TROY_OUNCE_TO_GRAMS) * config.importDutyFactor
            val gold24k = round2(base24kInr + city.premiumPerGram24k)
            val gold22k = round2(gold24k * (91.67 / 99.9))
            val gold18k = round2(gold24k * (75.0 / 99.9))
            val gold14k = round2(gold24k * (58.33 / 99.9))

            val baseSilverInr = ((xag.priceUsdPerOz * usdToInr) / TROY_OUNCE_TO_GRAMS) * config.importDutyFactor
            val silver = round2(baseSilverInr + city.silverPremiumPerGram)

            val now = System.currentTimeMillis()
            val updated = maxOf(xau.updatedAtMillis, xag.updatedAtMillis).takeIf { it > 0L } ?: now

            Result.success(
                MarketRatesSnapshot(
                    gold24kPerGram = gold24k,
                    gold22kPerGram = gold22k,
                    gold18kPerGram = gold18k,
                    gold14kPerGram = gold14k,
                    silverPerGram = silver,
                    usdToInr = round2(usdToInr),
                    xauUsdPerOz = round2(xau.priceUsdPerOz),
                    xagUsdPerOz = round2(xag.priceUsdPerOz),
                    city = city.name,
                    sourceName = "Gold-API (XAU/XAG) & Frankfurter (USD/INR)",
                    updatedAtMillis = updated,
                    isOutdated = (now - updated) > STALE_THRESHOLD_MS,
                    isAdminOverride = false
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchGoldHistory(
        range: ChartRange,
        usdToInr: Double,
        city: SupportedCity,
        config: MarketConfig
    ): Result<Pair<List<RateHistoryPoint>, String>> = withContext(Dispatchers.IO) {
        if (!config.spotApiEnabled) {
            return@withContext Result.failure(IllegalStateException("Live market feed is disabled by administrator."))
        }
        val effectiveFx = if (usdToInr > 10.0) usdToInr else runCatching { fetchUsdToInr() }.getOrElse {
            return@withContext Result.failure(IllegalStateException("Unable to fetch USD/INR exchange rate for chart."))
        }

        val endpoints = listOf(
            "https://query1.finance.yahoo.com/v8/finance/chart/GC=F?interval=${range.yahooInterval}&range=${range.yahooRange}",
            "https://query2.finance.yahoo.com/v8/finance/chart/GC=F?interval=${range.yahooInterval}&range=${range.yahooRange}"
        )

        var lastError: Exception? = null
        for (url in endpoints) {
            try {
                val request = Request.Builder()
                    .url(url)
                    .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) GoldMate/1.0")
                    .build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IllegalStateException("HTTP ${response.code} from market history provider")
                    }
                    val body = response.body?.string().orEmpty()
                    val json = JSONObject(body)
                    val chart = json.getJSONObject("chart")
                    val results = chart.getJSONArray("result")
                    if (results.length() == 0) throw IllegalStateException("Empty history result")

                    val first = results.getJSONObject(0)
                    val timestamps = first.getJSONArray("timestamp")
                    val closes = first.getJSONObject("indicators")
                        .getJSONArray("quote")
                        .getJSONObject(0)
                        .getJSONArray("close")

                    val dateFormat = when (range) {
                        ChartRange.DAILY -> SimpleDateFormat("HH:mm", Locale.getDefault())
                        ChartRange.WEEKLY -> SimpleDateFormat("EEE ha", Locale.getDefault())
                        ChartRange.MONTHLY -> SimpleDateFormat("dd MMM", Locale.getDefault())
                        ChartRange.YEARLY -> SimpleDateFormat("MMM yy", Locale.getDefault())
                    }

                    val points = mutableListOf<RateHistoryPoint>()
                    for (i in 0 until timestamps.length()) {
                        if (closes.isNull(i)) continue
                        val closeUsdOz = closes.optDouble(i, Double.NaN)
                        if (closeUsdOz.isNaN() || closeUsdOz <= 0.0) continue
                        val tsMillis = timestamps.getLong(i) * 1000L
                        val g24 = round2(((closeUsdOz * effectiveFx) / TROY_OUNCE_TO_GRAMS) * config.importDutyFactor + city.premiumPerGram24k)
                        val g22 = round2(g24 * (91.67 / 99.9))
                        points.add(
                            RateHistoryPoint(
                                timestampMillis = tsMillis,
                                label = dateFormat.format(Date(tsMillis)),
                                price24kPerGram = g24,
                                price22kPerGram = g22
                            )
                        )
                    }
                    if (points.size < 2) {
                        throw IllegalStateException("Insufficient historical data points returned.")
                    }
                    return@withContext Result.success(
                        points to "Yahoo Finance Gold Futures (GC=F) × INR FX"
                    )
                }
            } catch (e: Exception) {
                lastError = e
            }
        }
        Result.failure(lastError ?: IllegalStateException("Historical market feed unavailable"))
    }

    private fun fetchSpotMetal(symbol: String): SpotMetalQuote {
        val request = Request.Builder()
            .url("https://api.gold-api.com/price/$symbol")
            .header("Accept", "application/json")
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("Gold-API HTTP ${response.code} for $symbol")
            }
            val json = JSONObject(response.body?.string().orEmpty())
            val price = json.getDouble("price")
            val updatedIso = json.optString("updatedAt", "")
            val updatedMillis = runCatching { Instant.parse(updatedIso).toEpochMilli() }
                .getOrElse { System.currentTimeMillis() }
            return SpotMetalQuote(priceUsdPerOz = price, updatedAtMillis = updatedMillis)
        }
    }

    private fun fetchUsdToInr(): Double {
        // Primary: Frankfurter central bank rates
        val primary = runCatching {
            val req = Request.Builder()
                .url("https://api.frankfurter.dev/v1/latest?base=USD&symbols=INR")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("Frankfurter HTTP ${resp.code}")
                val json = JSONObject(resp.body?.string().orEmpty())
                json.getJSONObject("rates").getDouble("INR")
            }
        }
        if (primary.isSuccess) return primary.getOrThrow()

        // Fallback: Open ExchangeRate API
        val fallbackReq = Request.Builder()
            .url("https://open.er-api.com/v6/latest/USD")
            .build()
        client.newCall(fallbackReq).execute().use { resp ->
            if (!resp.isSuccessful) throw IllegalStateException("FX API unavailable (${resp.code})")
            val json = JSONObject(resp.body?.string().orEmpty())
            return json.getJSONObject("rates").getDouble("INR")
        }
    }

    private fun round2(value: Double): Double =
        BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).toDouble()

    companion object {
        private const val TROY_OUNCE_TO_GRAMS = 31.1034768
        private const val STALE_THRESHOLD_MS = 6 * 60 * 60 * 1000L
    }
}
