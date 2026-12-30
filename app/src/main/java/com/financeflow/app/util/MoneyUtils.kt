package com.financeflow.app.util

import java.text.DecimalFormatSymbols
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

sealed interface AmountValidationResult {
    data class Valid(val amountMinor: Long) : AmountValidationResult
    data object EmptyOrInvalid : AmountValidationResult
    data object TooManyDecimals : AmountValidationResult
    data object TooLarge : AmountValidationResult
}

object MoneyUtils {
    // Supports up to 999,999,999.99 without floating point or sum overflow risk.
    const val MAX_AMOUNT_MINOR: Long = 99_999_999_999L
    private const val MAX_WHOLE_UNITS: Long = MAX_AMOUNT_MINOR / 100L

    fun parseAmountToMinor(rawInput: String): AmountValidationResult {
        val cleaned = rawInput
            .trim()
            .replace(",", "")
            .replace(" ", "")
            .replace("_", "")

        if (cleaned.isEmpty()) return AmountValidationResult.EmptyOrInvalid
        if (cleaned.startsWith("-") || cleaned.startsWith("+")) {
            return AmountValidationResult.EmptyOrInvalid
        }

        val dotIndex = cleaned.indexOf('.')
        if (dotIndex != -1 && cleaned.indexOf('.', dotIndex + 1) != -1) {
            return AmountValidationResult.EmptyOrInvalid
        }

        val wholePartRaw: String
        val fractionPartRaw: String
        if (dotIndex == -1) {
            wholePartRaw = cleaned
            fractionPartRaw = ""
        } else {
            wholePartRaw = cleaned.substring(0, dotIndex)
            fractionPartRaw = cleaned.substring(dotIndex + 1)
        }

        if (wholePartRaw.isEmpty() && fractionPartRaw.isEmpty()) {
            return AmountValidationResult.EmptyOrInvalid
        }
        if (wholePartRaw.any { !it.isDigit() } || fractionPartRaw.any { !it.isDigit() }) {
            return AmountValidationResult.EmptyOrInvalid
        }
        if (fractionPartRaw.length > 2) {
            return AmountValidationResult.TooManyDecimals
        }

        val trimmedWhole = wholePartRaw.trimStart('0').ifEmpty { "0" }
        if (trimmedWhole.length > MAX_WHOLE_UNITS.toString().length) {
            return AmountValidationResult.TooLarge
        }

        val wholeUnits = trimmedWhole.toLongOrNull() ?: return AmountValidationResult.TooLarge
        if (wholeUnits > MAX_WHOLE_UNITS) {
            return AmountValidationResult.TooLarge
        }

        val fractionMinor = when (fractionPartRaw.length) {
            0 -> 0L
            1 -> (fractionPartRaw.toLongOrNull() ?: return AmountValidationResult.EmptyOrInvalid) * 10L
            2 -> fractionPartRaw.toLongOrNull() ?: return AmountValidationResult.EmptyOrInvalid
            else -> return AmountValidationResult.TooManyDecimals
        }

        val totalMinor = wholeUnits * 100L + fractionMinor
        if (totalMinor <= 0L) {
            return AmountValidationResult.EmptyOrInvalid
        }
        if (totalMinor > MAX_AMOUNT_MINOR) {
            return AmountValidationResult.TooLarge
        }
        return AmountValidationResult.Valid(totalMinor)
    }

    private const val LRI = "\u2066"
    private const val PDI = "\u2069"

    private fun formatCurrencyPrefix(currencySymbol: String): String {
        val needsIsolationOrSpace = currencySymbol.length > 1 ||
            currencySymbol.any { ch ->
                val dir = Character.getDirectionality(ch)
                dir == Character.DIRECTIONALITY_RIGHT_TO_LEFT ||
                    dir == Character.DIRECTIONALITY_RIGHT_TO_LEFT_ARABIC ||
                    ch == '\uFDFC' // Arabic Riyal sign ﷼
            }
        return if (needsIsolationOrSpace) "$LRI$currencySymbol$PDI " else currencySymbol
    }

    fun formatMinor(
        amountMinor: Long,
        currencySymbol: String,
        alwaysShowDecimals: Boolean = false,
        locale: Locale = Locale.getDefault()
    ): String {
        val isNegative = amountMinor < 0L
        val safeAbs = if (amountMinor == Long.MIN_VALUE) Long.MAX_VALUE else abs(amountMinor)
        val whole = safeAbs / 100L
        val fraction = safeAbs % 100L

        val wholeFormatter = NumberFormat.getIntegerInstance(locale).apply {
            isGroupingUsed = true
        }
        val formattedWhole = wholeFormatter.format(whole)
        val decimalSeparator = DecimalFormatSymbols.getInstance(locale).decimalSeparator

        val numberText = if (alwaysShowDecimals || fraction != 0L) {
            val paddedFraction = fraction.toString().padStart(2, '0')
            "$formattedWhole$decimalSeparator$paddedFraction"
        } else {
            formattedWhole
        }

        val prefix = formatCurrencyPrefix(currencySymbol)
        return if (isNegative) {
            "− $prefix$numberText"
        } else {
            "$prefix$numberText"
        }
    }

    fun formatSignedMinor(
        amountMinor: Long,
        currencySymbol: String,
        forceSignForPositive: Boolean = false,
        locale: Locale = Locale.getDefault()
    ): String {
        val absFormatted = formatMinor(abs(amountMinor), currencySymbol, locale = locale)
        return when {
            amountMinor < 0L -> "− $absFormatted"
            amountMinor > 0L && forceSignForPositive -> "+ $absFormatted"
            else -> absFormatted
        }
    }

    fun formatMinorForInput(amountMinor: Long): String {
        val safeAbs = if (amountMinor == Long.MIN_VALUE) Long.MAX_VALUE else abs(amountMinor)
        val whole = safeAbs / 100L
        val fraction = safeAbs % 100L
        return if (fraction == 0L) {
            whole.toString()
        } else {
            val padded = fraction.toString().padStart(2, '0').trimEnd('0')
            "$whole.$padded"
        }
    }

    fun formatCompactMinor(
        amountMinor: Long,
        currencySymbol: String
    ): String {
        val safeAbs = if (amountMinor == Long.MIN_VALUE) Long.MAX_VALUE else abs(amountMinor)
        val whole = safeAbs / 100L
        val prefix = formatCurrencyPrefix(currencySymbol)
        return when {
            whole >= 1_000_000L -> {
                val tenths = (whole / 100_000L)
                val major = tenths / 10L
                val rem = tenths % 10L
                if (rem == 0L) "$prefix${major}M" else "$prefix${major}.${rem}M"
            }
            whole >= 1_000L -> {
                val tenths = (whole / 100L)
                val major = tenths / 10L
                val rem = tenths % 10L
                if (rem == 0L) "$prefix${major}k" else "$prefix${major}.${rem}k"
            }
            else -> "$prefix$whole"
        }
    }
}
