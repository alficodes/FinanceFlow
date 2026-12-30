package com.financeflow.app.util

import com.financeflow.app.data.model.DateRangePreset
import com.financeflow.app.data.model.MonthFormatOption
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

object DateUtils {
    private val fullMonthFormatter: DateTimeFormatter
        get() = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())

    private val shortMonthYearFormatter: DateTimeFormatter
        get() = DateTimeFormatter.ofPattern("MMM yyyy", Locale.getDefault())

    private val shortMonthOnlyFormatter: DateTimeFormatter
        get() = DateTimeFormatter.ofPattern("MMM", Locale.getDefault())

    private val shortDateFormatter: DateTimeFormatter
        get() = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.getDefault())

    private val groupDateFormatter: DateTimeFormatter
        get() = DateTimeFormatter.ofPattern("EEE, dd MMM yyyy", Locale.getDefault())

    fun yearMonthRange(yearMonth: YearMonth): Pair<Long, Long> {
        val start = yearMonth.atDay(1).toEpochDay()
        val end = yearMonth.atEndOfMonth().toEpochDay()
        return start to end
    }

    fun lastNMonths(endingAt: YearMonth, count: Int = 6): List<YearMonth> {
        require(count > 0) { "count must be positive" }
        return (count - 1 downTo 0).map { offset ->
            endingAt.minusMonths(offset.toLong())
        }
    }

    fun formatMonthHeader(yearMonth: YearMonth, format: MonthFormatOption): String {
        val formatter = when (format) {
            MonthFormatOption.FULL -> fullMonthFormatter
            MonthFormatOption.SHORT_YEAR -> shortMonthYearFormatter
        }
        return yearMonth.format(formatter)
    }

    fun formatShortMonth(yearMonth: YearMonth): String =
        yearMonth.format(shortMonthOnlyFormatter)

    fun formatTransactionDate(epochDay: Long): String =
        LocalDate.ofEpochDay(epochDay).format(shortDateFormatter)

    fun formatDateGroupHeader(
        epochDay: Long,
        today: LocalDate,
        todayLabel: String,
        yesterdayLabel: String
    ): String {
        val date = LocalDate.ofEpochDay(epochDay)
        return when (date) {
            today -> "$todayLabel · ${date.format(shortDateFormatter)}"
            today.minusDays(1) -> "$yesterdayLabel · ${date.format(shortDateFormatter)}"
            else -> date.format(groupDateFormatter)
        }
    }

    fun isFutureDate(epochDay: Long, today: LocalDate = LocalDate.now()): Boolean =
        epochDay > today.toEpochDay()

    fun resolveDateRange(
        preset: DateRangePreset,
        referenceMonth: YearMonth,
        customStartEpochDay: Long? = null,
        customEndEpochDay: Long? = null
    ): Pair<Long?, Long?> {
        return when (preset) {
            DateRangePreset.ALL_TIME -> null to null
            DateRangePreset.THIS_MONTH -> yearMonthRange(referenceMonth)
            DateRangePreset.LAST_MONTH -> yearMonthRange(referenceMonth.minusMonths(1))
            DateRangePreset.LAST_3_MONTHS -> {
                val start = referenceMonth.minusMonths(2).atDay(1).toEpochDay()
                val end = referenceMonth.atEndOfMonth().toEpochDay()
                start to end
            }
            DateRangePreset.THIS_YEAR -> {
                val start = LocalDate.of(referenceMonth.year, 1, 1).toEpochDay()
                val end = LocalDate.of(referenceMonth.year, 12, 31).toEpochDay()
                start to end
            }
            DateRangePreset.CUSTOM -> customStartEpochDay to customEndEpochDay
        }
    }

    fun epochDayToUtcMillis(epochDay: Long): Long =
        LocalDate.ofEpochDay(epochDay)
            .atStartOfDay(ZoneOffset.UTC)
            .toInstant()
            .toEpochMilli()

    fun utcMillisToEpochDay(utcMillis: Long): Long =
        Instant.ofEpochMilli(utcMillis)
            .atZone(ZoneOffset.UTC)
            .toLocalDate()
            .toEpochDay()

    fun formatPercentTenths(tenths: Int): String {
        val whole = tenths / 10
        val decimal = tenths % 10
        return "$whole.$decimal"
    }
}
