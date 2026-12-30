package com.financeflow.app

import com.financeflow.app.util.AmountValidationResult
import com.financeflow.app.util.MoneyUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class MoneyUtilsTest {

    @Test
    fun parseAmount_acceptsDecimalHalfAndMaxExample() {
        assertEquals(AmountValidationResult.Valid(50L), MoneyUtils.parseAmountToMinor("0.5"))
        assertEquals(AmountValidationResult.Valid(50L), MoneyUtils.parseAmountToMinor("0.50"))
        assertEquals(AmountValidationResult.Valid(50L), MoneyUtils.parseAmountToMinor(".5"))
        assertEquals(
            AmountValidationResult.Valid(9_999_999_999L),
            MoneyUtils.parseAmountToMinor("99,999,999.99")
        )
        assertEquals(AmountValidationResult.Valid(12_500_00L), MoneyUtils.parseAmountToMinor(" 12500 "))
    }

    @Test
    fun parseAmount_rejectsEmptyZeroNegativeAndMalformed() {
        assertEquals(AmountValidationResult.EmptyOrInvalid, MoneyUtils.parseAmountToMinor(""))
        assertEquals(AmountValidationResult.EmptyOrInvalid, MoneyUtils.parseAmountToMinor("   "))
        assertEquals(AmountValidationResult.EmptyOrInvalid, MoneyUtils.parseAmountToMinor("0"))
        assertEquals(AmountValidationResult.EmptyOrInvalid, MoneyUtils.parseAmountToMinor("0.00"))
        assertEquals(AmountValidationResult.EmptyOrInvalid, MoneyUtils.parseAmountToMinor("-10"))
        assertEquals(AmountValidationResult.EmptyOrInvalid, MoneyUtils.parseAmountToMinor("abc"))
        assertEquals(AmountValidationResult.EmptyOrInvalid, MoneyUtils.parseAmountToMinor("1.2.3"))
        assertEquals(AmountValidationResult.EmptyOrInvalid, MoneyUtils.parseAmountToMinor("."))
    }

    @Test
    fun parseAmount_rejectsMoreThanTwoDecimals() {
        assertEquals(AmountValidationResult.TooManyDecimals, MoneyUtils.parseAmountToMinor("12.345"))
    }

    @Test
    fun parseAmount_rejectsOverflowAboveMax() {
        assertTrue(MoneyUtils.parseAmountToMinor("1000000000.00") is AmountValidationResult.TooLarge)
    }

    @Test
    fun formatMinor_preservesMinorUnitsWithoutFloatingPoint() {
        assertEquals("₹12,500", MoneyUtils.formatMinor(12_500_00L, "₹", locale = Locale.US))
        assertEquals("₹12,500.05", MoneyUtils.formatMinor(12_500_05L, "₹", locale = Locale.US))
        assertEquals("− $450.50", MoneyUtils.formatMinor(-450_50L, "$", locale = Locale.US))
        assertEquals("€0.50", MoneyUtils.formatMinor(50L, "€", locale = Locale.US))
    }

    @Test
    fun formatMinor_supportsGulfCurrenciesWithBidiIsolation() {
        assertEquals("\u2066﷼\u2069 1,250", MoneyUtils.formatMinor(1_250_00L, "﷼", locale = Locale.US))
        assertEquals("\u2066د.إ\u2069 450.50", MoneyUtils.formatMinor(450_50L, "د.إ", locale = Locale.US))
        assertEquals("− \u2066د.ك\u2069 80", MoneyUtils.formatMinor(-80_00L, "د.ك", locale = Locale.US))
        assertEquals("\u2066ر.ع.\u2069 12.25", MoneyUtils.formatMinor(12_25L, "ر.ع.", locale = Locale.US))
    }

    @Test
    fun formatMinorForInput_stripsRedundantZeroes() {
        assertEquals("12500", MoneyUtils.formatMinorForInput(12_500_00L))
        assertEquals("12500.5", MoneyUtils.formatMinorForInput(12_500_50L))
        assertEquals("12500.05", MoneyUtils.formatMinorForInput(12_500_05L))
    }
}
