package com.financeflow.app

import com.financeflow.app.data.model.DateRangePreset
import com.financeflow.app.util.DateUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class DateUtilsTest {

    @Test
    fun yearMonthRange_handlesLeapYearFebruary() {
        val (start2024, end2024) = DateUtils.yearMonthRange(YearMonth.of(2024, 2))
        assertEquals(LocalDate.of(2024, 2, 1).toEpochDay(), start2024)
        assertEquals(LocalDate.of(2024, 2, 29).toEpochDay(), end2024)

        val (start2026, end2026) = DateUtils.yearMonthRange(YearMonth.of(2026, 2))
        assertEquals(LocalDate.of(2026, 2, 1).toEpochDay(), start2026)
        assertEquals(LocalDate.of(2026, 2, 28).toEpochDay(), end2026)
    }

    @Test
    fun resolveDateRange_handlesLastMonthAcrossYearBoundary() {
        val (start, end) = DateUtils.resolveDateRange(
            preset = DateRangePreset.LAST_MONTH,
            referenceMonth = YearMonth.of(2026, 1)
        )
        assertEquals(LocalDate.of(2025, 12, 1).toEpochDay(), start)
        assertEquals(LocalDate.of(2025, 12, 31).toEpochDay(), end)
    }

    @Test
    fun resolveDateRange_last3MonthsSpansCorrectly() {
        val (start, end) = DateUtils.resolveDateRange(
            preset = DateRangePreset.LAST_3_MONTHS,
            referenceMonth = YearMonth.of(2026, 1)
        )
        assertEquals(LocalDate.of(2025, 11, 1).toEpochDay(), start)
        assertEquals(LocalDate.of(2026, 1, 31).toEpochDay(), end)
    }

    @Test
    fun isFutureDate_blocksOnlyStrictlyAfterToday() {
        val today = LocalDate.of(2026, 12, 25)
        assertFalse(DateUtils.isFutureDate(today.toEpochDay(), today))
        assertFalse(DateUtils.isFutureDate(today.minusDays(1).toEpochDay(), today))
        assertTrue(DateUtils.isFutureDate(today.plusDays(1).toEpochDay(), today))
    }

    @Test
    fun formatPercentTenths_formatsOneDecimalPlace() {
        assertEquals("0.0", DateUtils.formatPercentTenths(0))
        assertEquals("85.5", DateUtils.formatPercentTenths(855))
        assertEquals("100.0", DateUtils.formatPercentTenths(1000))
    }
}
