package com.example.money.domain.util

import com.example.money.settings.CurrencyRegion
import java.text.DecimalFormatSymbols
import java.text.NumberFormat
import java.util.Currency
import java.util.Locale

/**
 * Единый форматтер денежных сумм.
 *
 * Нулевая дробная часть скрывается (`54 729 $`), ненулевые центы остаются (`3 561,79 $`).
 * Разделитель тысяч и пробел перед символом валюты — неразрывный `\u00A0`.
 */
object MoneyFormatters {

    const val NBSP: Char = '\u00A0'
    const val MASKED_AMOUNT: String = "•••"

    fun currency(
        amount: Double,
        region: CurrencyRegion = Formatters.activeRegion,
        hide: Boolean = false,
        locale: Locale = Locale.getDefault(),
    ): String = fromCents(MoneyMath.toCents(amount), region.currencyCode, hide, locale)

    fun fromCents(
        cents: Long,
        currencyCode: String = Formatters.activeRegion.currencyCode,
        hide: Boolean = false,
        locale: Locale = Locale.getDefault(),
    ): String {
        if (hide) return MASKED_AMOUNT
        val region = CurrencyRegion.fromCode(currencyCode)
        val currency = currencyOrUsd(region.currencyCode)
        val fractionDigits = currency.defaultFractionDigits.coerceAtLeast(0)
        val hideFraction = fractionDigits == 0 || isWholeStoredAmount(cents)
        val format = NumberFormat.getCurrencyInstance(locale).apply {
            this.currency = currency
            minimumFractionDigits = if (hideFraction) 0 else fractionDigits
            maximumFractionDigits = if (hideFraction) 0 else fractionDigits
        }
        return normalizeSpaces(format.format(MoneyMath.fromCents(cents)), locale)
    }

    fun fromCents(
        cents: Long,
        region: CurrencyRegion,
        hide: Boolean = false,
        locale: Locale = Locale.getDefault(),
    ): String = fromCents(cents, region.currencyCode, hide, locale)

    private fun isWholeStoredAmount(cents: Long): Boolean = cents % 100L == 0L

    private fun currencyOrUsd(code: String): Currency =
        runCatching { Currency.getInstance(code) }.getOrElse { Currency.getInstance("USD") }

    internal fun normalizeSpaces(formatted: String, locale: Locale): String {
        val grouping = DecimalFormatSymbols.getInstance(locale).groupingSeparator
        val withNbspGrouping = if (grouping.isWhitespace() || grouping == NBSP) {
            formatted.replace(grouping, NBSP)
        } else {
            formatted
        }
        return buildString(withNbspGrouping.length) {
            withNbspGrouping.forEach { ch ->
                append(
                    when (ch) {
                        ' ', '\u202F', '\u2009', '\u2007' -> NBSP
                        else -> ch
                    },
                )
            }
        }
    }
}
