package com.financeflow.app.data.model

enum class TransactionType {
    INCOME,
    EXPENSE
}

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

enum class CurrencyOption(val symbol: String, val label: String) {
    INR("₹", "Indian Rupee"),
    USD("$", "US Dollar"),
    EUR("€", "Euro"),
    GBP("£", "British Pound"),
    SAR("﷼", "Saudi Riyal"),
    AED("د.إ", "UAE Dirham"),
    KD("د.ك", "Kuwaiti Dinar"),
    OMR("ر.ع.", "Omani Rial");

    companion object {
        fun fromSymbol(symbol: String): CurrencyOption =
            entries.firstOrNull { it.symbol == symbol } ?: INR

        fun fromCode(code: String?): CurrencyOption? =
            code?.let { c -> entries.firstOrNull { it.name.equals(c, ignoreCase = true) } }
    }
}

enum class FirstDayOfWeekOption {
    MONDAY,
    SUNDAY
}

enum class MonthFormatOption {
    FULL,
    SHORT_YEAR
}

enum class DateRangePreset {
    ALL_TIME,
    THIS_MONTH,
    LAST_MONTH,
    LAST_3_MONTHS,
    THIS_YEAR,
    CUSTOM
}

enum class SortOrder {
    NEWEST_FIRST,
    OLDEST_FIRST,
    HIGHEST_AMOUNT,
    LOWEST_AMOUNT
}

enum class TransactionTab {
    ALL,
    INCOME,
    EXPENSES
}

data class AppSettings(
    val currencySymbol: String = CurrencyOption.INR.symbol,
    val firstDayOfWeek: FirstDayOfWeekOption = FirstDayOfWeekOption.MONDAY,
    val monthFormat: MonthFormatOption = MonthFormatOption.FULL,
    val themeMode: ThemeMode = ThemeMode.SYSTEM
)
