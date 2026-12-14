package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.MarketRatesSnapshot
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.goldMateDataStore: DataStore<Preferences> by preferencesDataStore(name = "goldmate_prefs")

class GoldMatePreferences(private val context: Context) {

    private object Keys {
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val LANGUAGE = stringPreferencesKey("language")
        val GOLD_24K = doublePreferencesKey("cached_gold_24k")
        val GOLD_22K = doublePreferencesKey("cached_gold_22k")
        val GOLD_18K = doublePreferencesKey("cached_gold_18k")
        val GOLD_14K = doublePreferencesKey("cached_gold_14k")
        val SILVER = doublePreferencesKey("cached_silver")
        val USD_INR = doublePreferencesKey("cached_usd_inr")
        val XAU_USD = doublePreferencesKey("cached_xau_usd")
        val XAG_USD = doublePreferencesKey("cached_xag_usd")
        val CITY = stringPreferencesKey("cached_city")
        val SOURCE = stringPreferencesKey("cached_source")
        val UPDATED_MILLIS = longPreferencesKey("cached_updated_millis")
        val ADMIN_OVERRIDE = booleanPreferencesKey("cached_admin_override")
    }

    val darkThemeFlow: Flow<Boolean> = context.goldMateDataStore.data.map { it[Keys.DARK_THEME] ?: true }
    val languageFlow: Flow<String> = context.goldMateDataStore.data.map { it[Keys.LANGUAGE] ?: "en" }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.goldMateDataStore.edit { it[Keys.DARK_THEME] = enabled }
    }

    suspend fun setLanguage(langCode: String) {
        context.goldMateDataStore.edit { it[Keys.LANGUAGE] = langCode }
    }

    suspend fun saveCachedRates(snapshot: MarketRatesSnapshot) {
        context.goldMateDataStore.edit { prefs ->
            prefs[Keys.GOLD_24K] = snapshot.gold24kPerGram
            prefs[Keys.GOLD_22K] = snapshot.gold22kPerGram
            prefs[Keys.GOLD_18K] = snapshot.gold18kPerGram
            prefs[Keys.GOLD_14K] = snapshot.gold14kPerGram
            prefs[Keys.SILVER] = snapshot.silverPerGram
            prefs[Keys.USD_INR] = snapshot.usdToInr
            prefs[Keys.XAU_USD] = snapshot.xauUsdPerOz
            prefs[Keys.XAG_USD] = snapshot.xagUsdPerOz
            prefs[Keys.CITY] = snapshot.city
            prefs[Keys.SOURCE] = snapshot.sourceName
            prefs[Keys.UPDATED_MILLIS] = snapshot.updatedAtMillis
            prefs[Keys.ADMIN_OVERRIDE] = snapshot.isAdminOverride
        }
    }

    suspend fun loadCachedRates(): MarketRatesSnapshot? {
        val prefs = context.goldMateDataStore.data.first()
        val g24 = prefs[Keys.GOLD_24K] ?: return null
        if (g24 <= 0.0) return null
        val updated = prefs[Keys.UPDATED_MILLIS] ?: 0L
        return MarketRatesSnapshot(
            gold24kPerGram = g24,
            gold22kPerGram = prefs[Keys.GOLD_22K] ?: (g24 * 0.9167),
            gold18kPerGram = prefs[Keys.GOLD_18K] ?: (g24 * 0.75),
            gold14kPerGram = prefs[Keys.GOLD_14K] ?: (g24 * 0.5833),
            silverPerGram = prefs[Keys.SILVER] ?: 0.0,
            usdToInr = prefs[Keys.USD_INR] ?: 0.0,
            xauUsdPerOz = prefs[Keys.XAU_USD] ?: 0.0,
            xagUsdPerOz = prefs[Keys.XAG_USD] ?: 0.0,
            city = prefs[Keys.CITY] ?: "Chennai",
            sourceName = "${prefs[Keys.SOURCE] ?: "Cached Market"} (Cached)",
            updatedAtMillis = updated,
            isOutdated = true,
            isAdminOverride = prefs[Keys.ADMIN_OVERRIDE] ?: false
        )
    }
}
