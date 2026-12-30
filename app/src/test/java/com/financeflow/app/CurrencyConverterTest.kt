package com.financeflow.app

import com.financeflow.app.data.model.CurrencyOption
import com.financeflow.app.util.CurrencyConverter
import com.financeflow.app.util.MoneyUtils
import com.financeflow.app.util.RateValidationResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class CurrencyConverterTest {

    @Test
    fun defaultQuote_sameCurrencyIsOneAndNotInverted() {
        CurrencyOption.entries.forEach { option ->
            val quote = CurrencyConverter.defaultQuote(option, option)
            assertEquals(0, quote.rate.compareTo(BigDecimal.ONE))
            assertFalse(quote.isInverted)
            assertEquals(option, quote.quoteBase)
            assertEquals(option, quote.quoteTarget)
        }
    }

    @Test
    fun defaultQuote_allPairsStrictlyMaxThreeDecimalsAndGreaterOrEqualOne() {
        CurrencyOption.entries.forEach { from ->
            CurrencyOption.entries.forEach { to ->
                if (from != to) {
                    val quote = CurrencyConverter.defaultQuote(from, to)
                    assertTrue(
                        "$from -> $to rate ${quote.rate} must have scale <= 3",
                        quote.rate.scale() <= CurrencyConverter.MAX_RATE_DECIMALS
                    )
                    assertTrue(
                        "$from -> $to rate ${quote.rate} must be >= 1",
                        quote.rate.compareTo(BigDecimal.ONE) >= 0
                    )
                }
            }
        }
    }

    @Test
    fun defaultQuote_matchesInternationalRatesAndDirections() {
        val usdInr = CurrencyConverter.defaultQuote(CurrencyOption.USD, CurrencyOption.INR)
        assertFalse(usdInr.isInverted)
        assertEquals("92.85", CurrencyConverter.formatRate(usdInr.rate))

        val inrUsd = CurrencyConverter.defaultQuote(CurrencyOption.INR, CurrencyOption.USD)
        assertTrue(inrUsd.isInverted)
        assertEquals(CurrencyOption.USD, inrUsd.quoteBase)
        assertEquals(CurrencyOption.INR, inrUsd.quoteTarget)
        assertEquals("92.85", CurrencyConverter.formatRate(inrUsd.rate))

        val inrKd = CurrencyConverter.defaultQuote(CurrencyOption.INR, CurrencyOption.KD)
        assertTrue(inrKd.isInverted)
        assertEquals("300.485", CurrencyConverter.formatRate(inrKd.rate))

        val usdSar = CurrencyConverter.defaultQuote(CurrencyOption.USD, CurrencyOption.SAR)
        assertFalse(usdSar.isInverted)
        assertEquals("3.75", CurrencyConverter.formatRate(usdSar.rate))

        val usdAed = CurrencyConverter.defaultQuote(CurrencyOption.USD, CurrencyOption.AED)
        assertFalse(usdAed.isInverted)
        assertEquals("3.673", CurrencyConverter.formatRate(usdAed.rate))

        val usdOmr = CurrencyConverter.defaultQuote(CurrencyOption.USD, CurrencyOption.OMR)
        assertTrue(usdOmr.isInverted)
        assertEquals("2.601", CurrencyConverter.formatRate(usdOmr.rate))

        val sarInr = CurrencyConverter.defaultQuote(CurrencyOption.SAR, CurrencyOption.INR)
        assertFalse(sarInr.isInverted)
        assertEquals("24.76", CurrencyConverter.formatRate(sarInr.rate))
    }

    @Test
    fun parseRate_enforcesPositiveAndMaxThreeDecimals() {
        val r1 = CurrencyConverter.parseRate("92.850") as RateValidationResult.Valid
        assertEquals(0, r1.rate.compareTo(BigDecimal("92.85")))

        val r2 = CurrencyConverter.parseRate(" 300.485 ") as RateValidationResult.Valid
        assertEquals(0, r2.rate.compareTo(BigDecimal("300.485")))

        val r3 = CurrencyConverter.parseRate("1,000.25") as RateValidationResult.Valid
        assertEquals(0, r3.rate.compareTo(BigDecimal("1000.25")))

        assertEquals(RateValidationResult.TooManyDecimals, CurrencyConverter.parseRate("92.8501"))
        assertEquals(RateValidationResult.TooManyDecimals, CurrencyConverter.parseRate("0.0119"))
        assertEquals(RateValidationResult.Invalid, CurrencyConverter.parseRate(""))
        assertEquals(RateValidationResult.Invalid, CurrencyConverter.parseRate("0"))
        assertEquals(RateValidationResult.Invalid, CurrencyConverter.parseRate("0.000"))
        assertEquals(RateValidationResult.Invalid, CurrencyConverter.parseRate("-2.5"))
        assertEquals(RateValidationResult.Invalid, CurrencyConverter.parseRate("1.2.3"))
        assertEquals(RateValidationResult.Invalid, CurrencyConverter.parseRate("abc"))
        assertEquals(RateValidationResult.Invalid, CurrencyConverter.parseRate("1000001"))
    }

    @Test
    fun convertMinor_exactSingleStepMultiplyAndDivide() {
        // $100.10 -> INR at 1 USD = 92.85 INR -> 9294.285 -> ₹9,294.29 (HALF_UP)
        assertEquals(
            929_429L,
            CurrencyConverter.convertMinor(10_010L, BigDecimal("92.85"), isInverted = false, minMinor = 1L)
        )
        // ₹1,000.00 -> KD at 1 KD = 300.485 INR -> 100000 / 300.485 = 332.7953... -> د.ك 3.33
        assertEquals(
            333L,
            CurrencyConverter.convertMinor(100_000L, BigDecimal("300.485"), isInverted = true, minMinor = 1L)
        )
        // ₹1,000.00 -> USD at 1 USD = 92.85 INR -> 100000 / 92.85 = 1077.0059... -> $10.77
        assertEquals(
            1_077L,
            CurrencyConverter.convertMinor(100_000L, BigDecimal("92.85"), isInverted = true, minMinor = 1L)
        )
        // ₹10,000.00 -> KD at 1 KD = 300.485 INR -> 1000000 / 300.485 = 3327.9531... -> د.ك 33.28
        assertEquals(
            3_328L,
            CurrencyConverter.convertMinor(1_000_000L, BigDecimal("300.485"), isInverted = true, minMinor = 1L)
        )
        // Round-trip sanity: 33.28 KD * 300.485 = 10000.1408 -> ₹10,000.14
        assertEquals(
            1_000_014L,
            CurrencyConverter.convertMinor(3_328L, BigDecimal("300.485"), isInverted = false, minMinor = 1L)
        )
        // Tiny positive amount stays at minMinor = 1L instead of 0
        assertEquals(
            1L,
            CurrencyConverter.convertMinor(1L, BigDecimal("300.485"), isInverted = true, minMinor = 1L)
        )
        // Zero stays zero
        assertEquals(0L, CurrencyConverter.convertMinor(0L, BigDecimal("92.85"), isInverted = true, minMinor = 1L))
        // Overflow clamps to MAX_AMOUNT_MINOR
        assertEquals(
            MoneyUtils.MAX_AMOUNT_MINOR,
            CurrencyConverter.convertMinor(MoneyUtils.MAX_AMOUNT_MINOR, BigDecimal("10"), isInverted = false, minMinor = 1L)
        )
    }

    @Test
    fun impliedRate_preservesDirectionAndThreeDecimalCap() {
        // Entry ₹10,000.00 saved as د.ك 33.28 (inverted: 1 KD = X INR)
        val restored = CurrencyConverter.impliedRate(
            entryCurrency = CurrencyOption.INR,
            baseCurrency = CurrencyOption.KD,
            entryAmountMinor = 1_000_000L,
            baseAmountMinor = 3_328L
        )
        assertEquals("300.481", CurrencyConverter.formatRate(restored))
        assertEquals(3_328L, CurrencyConverter.convertMinor(1_000_000L, restored, isInverted = true, minMinor = 1L))

        // Entry $100.00 saved as ₹9,285.00 (direct: 1 USD = 92.85 INR)
        val direct = CurrencyConverter.impliedRate(
            entryCurrency = CurrencyOption.USD,
            baseCurrency = CurrencyOption.INR,
            entryAmountMinor = 10_000L,
            baseAmountMinor = 928_500L
        )
        assertEquals("92.85", CurrencyConverter.formatRate(direct))
    }

    @Test
    fun currencyOption_fromCode_matchesCaseInsensitively() {
        assertEquals(CurrencyOption.SAR, CurrencyOption.fromCode("SAR"))
        assertEquals(CurrencyOption.OMR, CurrencyOption.fromCode("omr"))
        assertEquals(CurrencyOption.KD, CurrencyOption.fromCode("KD"))
        assertNull(CurrencyOption.fromCode("XYZ"))
        assertNull(CurrencyOption.fromCode(null))
    }
}
