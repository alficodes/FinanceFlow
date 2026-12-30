package com.financeflow.app.util

import com.financeflow.app.data.model.CurrencyOption
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

sealed interface RateValidationResult {
    data class Valid(val rate: BigDecimal) : RateValidationResult
    data object Invalid : RateValidationResult
    data object TooManyDecimals : RateValidationResult
}

/**
 * Represents a conversion quote strictly limited to at most 3 decimal places.
 * Always quotes 1 unit of the stronger currency in terms of the weaker currency
 * so that [rate] >= 1.000, preserving international FX precision even for pairs
 * such as INR ↔ KD or INR ↔ OMR.
 *
 * Equation: `1 [quoteBase] = [rate] [quoteTarget]`.
 */
data class ExchangeRateQuote(
    val from: CurrencyOption,
    val to: CurrencyOption,
    val isInverted: Boolean,
    val rate: BigDecimal
) {
    val quoteBase: CurrencyOption get() = if (isInverted) to else from
    val quoteTarget: CurrencyOption get() = if (isInverted) from else to
}

/**
 * Offline currency conversion helper using exact BigDecimal arithmetic (never Float/Double).
 * Rates are approximate inbuilt international reference rates anchored to 1 USD and capped
 * strictly at 3 decimal places. The displayed rate is always the exact rate used in math.
 */
object CurrencyConverter {
    const val MAX_RATE_DECIMALS = 3

    // Approximate offline reference rates (Dec 2026): units of each currency per 1 USD.
    private val unitsPerUsd: Map<CurrencyOption, BigDecimal> = mapOf(
        CurrencyOption.USD to BigDecimal("1.0"),
        CurrencyOption.INR to BigDecimal("92.85"),
        CurrencyOption.EUR to BigDecimal("0.934"),
        CurrencyOption.GBP to BigDecimal("0.782"),
        CurrencyOption.SAR to BigDecimal("3.75"),
        CurrencyOption.AED to BigDecimal("3.6725"),
        CurrencyOption.KD to BigDecimal("0.309"),
        CurrencyOption.OMR to BigDecimal("0.3845")
    )

    private val maxRate = BigDecimal("1000000")

    /**
     * Returns true when converting [from] → [to] should be quoted as `1 [to] = rate [from]`
     * and calculated by dividing by `rate`, rather than multiplying.
     */
    fun shouldInvert(from: CurrencyOption, to: CurrencyOption): Boolean {
        if (from == to) return false
        return unitsPerUsd.getValue(from).compareTo(unitsPerUsd.getValue(to)) > 0
    }

    /**
     * Returns the default inbuilt quote for [from] → [to], rounded HALF_UP to 3 decimal places.
     */
    fun defaultQuote(from: CurrencyOption, to: CurrencyOption): ExchangeRateQuote {
        if (from == to) {
            return ExchangeRateQuote(
                from = from,
                to = to,
                isInverted = false,
                rate = BigDecimal.ONE
            )
        }
        val fromPerUsd = unitsPerUsd.getValue(from)
        val toPerUsd = unitsPerUsd.getValue(to)
        val inverted = fromPerUsd.compareTo(toPerUsd) > 0
        val rawRatio = if (inverted) {
            fromPerUsd.divide(toPerUsd, MathContext.DECIMAL128)
        } else {
            toPerUsd.divide(fromPerUsd, MathContext.DECIMAL128)
        }
        return ExchangeRateQuote(
            from = from,
            to = to,
            isInverted = inverted,
            rate = normalizeRate(rawRatio)
        )
    }

    /**
     * Computes the implied 3-decimal rate when restoring a previously converted entry.
     */
    fun impliedRate(
        entryCurrency: CurrencyOption,
        baseCurrency: CurrencyOption,
        entryAmountMinor: Long,
        baseAmountMinor: Long
    ): BigDecimal {
        if (entryCurrency == baseCurrency || entryAmountMinor <= 0L || baseAmountMinor <= 0L) {
            return defaultQuote(entryCurrency, baseCurrency).rate
        }
        val inverted = shouldInvert(entryCurrency, baseCurrency)
        val rawRatio = if (inverted) {
            BigDecimal.valueOf(entryAmountMinor)
                .divide(BigDecimal.valueOf(baseAmountMinor), MathContext.DECIMAL128)
        } else {
            BigDecimal.valueOf(baseAmountMinor)
                .divide(BigDecimal.valueOf(entryAmountMinor), MathContext.DECIMAL128)
        }
        return normalizeRate(rawRatio)
    }

    /**
     * Parses and validates a user-entered positive exchange rate with at most 3 decimal places.
     */
    fun parseRate(rawInput: String): RateValidationResult {
        val cleaned = rawInput
            .trim()
            .replace(",", "")
            .replace(" ", "")
        if (cleaned.isEmpty()) return RateValidationResult.Invalid
        if (cleaned.startsWith("-") || cleaned.startsWith("+")) {
            return RateValidationResult.Invalid
        }
        val dotIndex = cleaned.indexOf('.')
        if (dotIndex != -1 && cleaned.indexOf('.', dotIndex + 1) != -1) {
            return RateValidationResult.Invalid
        }
        val wholeRaw = if (dotIndex == -1) cleaned else cleaned.substring(0, dotIndex)
        val fractionRaw = if (dotIndex == -1) "" else cleaned.substring(dotIndex + 1)
        if (wholeRaw.isEmpty() && fractionRaw.isEmpty()) return RateValidationResult.Invalid
        if (wholeRaw.any { !it.isDigit() } || fractionRaw.any { !it.isDigit() }) {
            return RateValidationResult.Invalid
        }
        if (fractionRaw.length > MAX_RATE_DECIMALS) {
            return RateValidationResult.TooManyDecimals
        }
        val parsed = cleaned.toBigDecimalOrNull() ?: return RateValidationResult.Invalid
        if (parsed.compareTo(BigDecimal.ZERO) <= 0) return RateValidationResult.Invalid
        if (parsed.compareTo(maxRate) > 0) return RateValidationResult.Invalid
        return RateValidationResult.Valid(parsed)
    }

    fun formatRate(rate: BigDecimal): String {
        return normalizeRate(rate).toPlainString()
    }

    private fun normalizeRate(rate: BigDecimal): BigDecimal {
        val scaled = rate
            .setScale(MAX_RATE_DECIMALS, RoundingMode.HALF_UP)
            .stripTrailingZeros()
        return if (scaled.scale() < 0) scaled.setScale(0) else scaled
    }

    /**
     * Converts [amountMinor] using the exact displayed [rate] in a single HALF_UP rounding step.
     * - If [isInverted] is false (`1 FROM = rate TO`), multiplies by [rate].
     * - If [isInverted] is true (`1 TO = rate FROM`), divides directly by [rate] at scale 0
     *   with RoundingMode.HALF_UP to avoid intermediate/double rounding errors.
     */
    fun convertMinor(
        amountMinor: Long,
        rate: BigDecimal,
        isInverted: Boolean = false,
        minMinor: Long = 0L
    ): Long {
        if (amountMinor == 0L) return 0L
        val amount = BigDecimal.valueOf(amountMinor)
        val raw = if (isInverted) {
            amount.divide(rate, 0, RoundingMode.HALF_UP)
        } else {
            amount.multiply(rate).setScale(0, RoundingMode.HALF_UP)
        }
        val clampedMax = BigDecimal.valueOf(MoneyUtils.MAX_AMOUNT_MINOR)
        val clampedMin = BigDecimal.valueOf(minMinor)
        val bounded = when {
            raw.compareTo(clampedMax) > 0 -> clampedMax
            raw.compareTo(clampedMin) < 0 -> clampedMin
            else -> raw
        }
        return bounded.longValueExact()
    }
}
