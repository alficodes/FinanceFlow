package com.financeflow.app.data.datastore

import android.app.UiModeManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.financeflow.app.data.model.AppSettings
import com.financeflow.app.data.model.CurrencyOption
import com.financeflow.app.data.model.FirstDayOfWeekOption
import com.financeflow.app.data.model.MonthFormatOption
import com.financeflow.app.data.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "financeflow_settings"
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val CURRENCY_SYMBOL = stringPreferencesKey("currency_symbol")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val FIRST_DAY_OF_WEEK = stringPreferencesKey("first_day_of_week")
        val MONTH_FORMAT = stringPreferencesKey("month_format")
    }

    private val syncCache = context.getSharedPreferences(CACHE_NAME, Context.MODE_PRIVATE)

    val settingsFlow: Flow<AppSettings> = context.settingsDataStore.data
        .map { prefs ->
            AppSettings(
                currencySymbol = prefs[Keys.CURRENCY_SYMBOL] ?: CurrencyOption.INR.symbol,
                firstDayOfWeek = prefs[Keys.FIRST_DAY_OF_WEEK]
                    ?.let { runCatching { FirstDayOfWeekOption.valueOf(it) }.getOrNull() }
                    ?: FirstDayOfWeekOption.MONDAY,
                monthFormat = prefs[Keys.MONTH_FORMAT]
                    ?.let { runCatching { MonthFormatOption.valueOf(it) }.getOrNull() }
                    ?: MonthFormatOption.FULL,
                themeMode = prefs[Keys.THEME_MODE]
                    ?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                    ?: ThemeMode.SYSTEM
            )
        }
        .onEach { settings ->
            // Keep the synchronous cold-start cache and OS splash night mode in sync
            // (also backfills users upgrading from older versions).
            cacheSettings(settings)
            syncApplicationNightModeIfNeeded(settings.themeMode)
        }

    /**
     * Reads cached settings synchronously so frame 1 renders with the exact saved
     * theme and currency with zero delay or flash while DataStore initializes.
     */
    fun readCachedSettings(): AppSettings {
        val currency = syncCache.getString(CACHE_CURRENCY, null) ?: CurrencyOption.INR.symbol
        val firstDay = syncCache.getString(CACHE_FIRST_DAY, null)
            ?.let { runCatching { FirstDayOfWeekOption.valueOf(it) }.getOrNull() }
            ?: FirstDayOfWeekOption.MONDAY
        val monthFormat = syncCache.getString(CACHE_MONTH_FORMAT, null)
            ?.let { runCatching { MonthFormatOption.valueOf(it) }.getOrNull() }
            ?: MonthFormatOption.FULL
        val themeMode = syncCache.getString(CACHE_THEME, null)
            ?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
            ?: ThemeMode.SYSTEM
        return AppSettings(
            currencySymbol = currency,
            firstDayOfWeek = firstDay,
            monthFormat = monthFormat,
            themeMode = themeMode
        )
    }

    /**
     * Persists the app's night mode with the OS on Android 12+ (API 31+) so the system
     * cold-start logo/splash screen matches the in-app theme immediately before process launch.
     */
    fun syncApplicationNightModeIfNeeded(mode: ThemeMode) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        val lastApplied = syncCache.getString(CACHE_APPLIED_NIGHT_MODE, null)
        if (lastApplied == mode.name) return
        val uiModeManager = context.getSystemService(UiModeManager::class.java) ?: return
        val nightMode = when (mode) {
            ThemeMode.SYSTEM -> UiModeManager.MODE_NIGHT_AUTO
            ThemeMode.LIGHT -> UiModeManager.MODE_NIGHT_NO
            ThemeMode.DARK -> UiModeManager.MODE_NIGHT_YES
        }
        runCatching {
            uiModeManager.setApplicationNightMode(nightMode)
            syncCache.edit().putString(CACHE_APPLIED_NIGHT_MODE, mode.name).apply()
        }
    }

    fun resolveUseDark(mode: ThemeMode): Boolean {
        return when (mode) {
            ThemeMode.LIGHT -> false
            ThemeMode.DARK -> true
            ThemeMode.SYSTEM -> {
                val mask = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
                mask == Configuration.UI_MODE_NIGHT_YES
            }
        }
    }

    private fun cacheSettings(settings: AppSettings) {
        syncCache.edit()
            .putString(CACHE_CURRENCY, settings.currencySymbol)
            .putString(CACHE_THEME, settings.themeMode.name)
            .putString(CACHE_FIRST_DAY, settings.firstDayOfWeek.name)
            .putString(CACHE_MONTH_FORMAT, settings.monthFormat.name)
            .apply()
    }

    suspend fun setCurrencySymbol(symbol: String) {
        syncCache.edit().putString(CACHE_CURRENCY, symbol).apply()
        context.settingsDataStore.edit { it[Keys.CURRENCY_SYMBOL] = symbol }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        syncCache.edit().putString(CACHE_THEME, mode.name).apply()
        syncApplicationNightModeIfNeeded(mode)
        context.settingsDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setFirstDayOfWeek(option: FirstDayOfWeekOption) {
        syncCache.edit().putString(CACHE_FIRST_DAY, option.name).apply()
        context.settingsDataStore.edit { it[Keys.FIRST_DAY_OF_WEEK] = option.name }
    }

    suspend fun setMonthFormat(option: MonthFormatOption) {
        syncCache.edit().putString(CACHE_MONTH_FORMAT, option.name).apply()
        context.settingsDataStore.edit { it[Keys.MONTH_FORMAT] = option.name }
    }

    companion object {
        private const val CACHE_NAME = "financeflow_prefs_cache"
        private const val CACHE_CURRENCY = "currency_symbol"
        private const val CACHE_THEME = "theme_mode"
        private const val CACHE_FIRST_DAY = "first_day_of_week"
        private const val CACHE_MONTH_FORMAT = "month_format"
        private const val CACHE_APPLIED_NIGHT_MODE = "applied_night_mode"
    }
}
