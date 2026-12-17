package com.bearbones.kumalift.core.util

import com.bearbones.kumalift.domain.model.AppLanguage
import com.bearbones.kumalift.domain.model.WeightUnit
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.roundToLong

object NumberFormatUtils {

    /**
     * Formats a double with specified decimal places using locale-specific decimal separator:
     * - Indonesian: comma (',')
     * - English: dot ('.')
     */
    fun formatDecimal(
        value: Double,
        language: AppLanguage,
        decimals: Int = 1,
        trimTrailingZeros: Boolean = false
    ): String {
        if (value.isNaN() || value.isInfinite()) return "0"
        val safeDecimals = decimals.coerceIn(0, 6)
        val followsEnglish = resolveIsEnglish(language)
        val factor = 10.0.pow(safeDecimals.toDouble())
        val roundedLong = (value * factor).roundToLong()
        val absStrFull = if (roundedLong == Long.MIN_VALUE) {
            "9223372036854775808"
        } else {
            kotlin.math.abs(roundedLong).toString()
        }
        val sign = if (roundedLong < 0) "-" else ""

        val raw = if (safeDecimals == 0) {
            val wholeLong = value.roundToLong()
            val wholeStr = if (wholeLong == Long.MIN_VALUE) "9223372036854775808" else kotlin.math.abs(wholeLong).toString()
            "${if (wholeLong < 0) "-" else ""}$wholeStr"
        } else {
            val padded = absStrFull.padStart(safeDecimals + 1, '0')
            val splitIdx = padded.length - safeDecimals
            val whole = padded.substring(0, splitIdx)
            val frac = padded.substring(splitIdx)
            if (trimTrailingZeros && frac.all { it == '0' }) {
                "$sign$whole"
            } else {
                "$sign$whole.$frac"
            }
        }

        return if (followsEnglish) raw else raw.replace('.', ',')
    }

    fun formatWeight(
        weightKg: Double,
        unit: WeightUnit,
        language: AppLanguage = AppLanguage.EN,
        decimals: Int = 1
    ): String {
        val safeKg = if (weightKg.isFinite()) weightKg else 0.0
        val display = when (unit) {
            WeightUnit.KG -> safeKg
            WeightUnit.LB -> UnitConverters.kgToLb(safeKg)
        }
        val formatted = formatDecimal(display, language, decimals = decimals, trimTrailingZeros = false)
        return "$formatted ${if (unit == WeightUnit.KG) "kg" else "lb"}"
    }

    /**
     * Formats integer with thousand separators:
     * - English: comma (e.g. "2,064")
     * - Indonesian: period (e.g. "2.064")
     */
    fun formatIntegerWithSeparators(
        value: Long,
        language: AppLanguage = AppLanguage.EN
    ): String {
        val followsEnglish = resolveIsEnglish(language)
        val separator = if (followsEnglish) ',' else '.'
        val sign = if (value < 0) "-" else ""
        val absStr = if (value == Long.MIN_VALUE) {
            "9223372036854775808"
        } else {
            kotlin.math.abs(value).toString()
        }
        val sb = StringBuilder()
        val len = absStr.length
        for (i in 0 until len) {
            sb.append(absStr[i])
            val remaining = len - i - 1
            if (remaining > 0 && remaining % 3 == 0) {
                sb.append(separator)
            }
        }
        return "$sign$sb"
    }

    /**
     * Formats volume with locale separators below [compactThreshold] and compact "k" notation at or above it.
     */
    fun formatCompactVolume(
        displayVolume: Long,
        language: AppLanguage = AppLanguage.EN,
        compactThreshold: Long = 10_000L
    ): String {
        return if (displayVolume >= compactThreshold) {
            val thousands = (displayVolume / 100.0).roundToInt() / 10.0
            "${formatDecimal(thousands, language, decimals = 1, trimTrailingZeros = true)}k"
        } else {
            formatIntegerWithSeparators(displayVolume, language)
        }
    }

    /**
     * Cleanly parses decimal inputs accepting both comma (',') and period ('.').
     */
    fun parseDecimalInput(input: String): Double? {
        val cleaned = input.trim().replace(',', '.')
        return cleaned.toDoubleOrNull()
    }
}
