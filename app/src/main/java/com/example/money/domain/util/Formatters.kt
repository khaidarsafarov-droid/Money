package com.example.money.domain.util

import android.text.format.DateFormat as AndroidDateFormat
import com.example.money.settings.CurrencyRegion
import java.text.DateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object Formatters {

    const val MASKED_AMOUNT = MoneyFormatters.MASKED_AMOUNT

    /** Currency chosen in app settings. Defaults are read on each call. */
    @Volatile
    var activeRegion: CurrencyRegion = CurrencyRegion.US

    private val locale: Locale
        get() = Locale.getDefault()

    fun currency(amount: Double, region: CurrencyRegion = activeRegion, hide: Boolean = false): String =
        MoneyFormatters.currency(amount, region, hide)

    fun currencyCompact(amount: Double, region: CurrencyRegion = activeRegion, hide: Boolean = false): String =
        MoneyFormatters.currency(amount, region, hide)

    fun currencyFromCents(
        cents: Long,
        currencyCode: String = activeRegion.currencyCode,
        hide: Boolean = false,
    ): String = MoneyFormatters.fromCents(cents, currencyCode, hide)

    fun currencyFromCents(cents: Long, region: CurrencyRegion, hide: Boolean = false): String =
        MoneyFormatters.fromCents(cents, region, hide)

    fun date(millis: Long): String =
        DateFormat.getDateInstance(DateFormat.SHORT, locale).format(Date(millis))

    fun shortDate(millis: Long): String =
        DateFormat.getDateInstance(DateFormat.MEDIUM, locale).format(Date(millis))

    fun shortDayMonth(millis: Long): String {
        val calendar = Calendar.getInstance(locale).apply { timeInMillis = millis }
        return AndroidDateFormat.format("d MMM", calendar).toString()
    }

    /** Compact due date: `d MMM`, with year only when not the current year. */
    fun dueDateCompact(millis: Long): String {
        val due = Calendar.getInstance(locale).apply { timeInMillis = millis }
        val now = Calendar.getInstance(locale)
        val pattern = if (due.get(Calendar.YEAR) == now.get(Calendar.YEAR)) "d MMM" else "d MMM yyyy"
        return AndroidDateFormat.format(pattern, due).toString()
    }

    fun monthYear(millis: Long = System.currentTimeMillis()): String {
        val calendar = Calendar.getInstance(locale).apply { timeInMillis = millis }
        val raw = AndroidDateFormat.format("MMMM yyyy", calendar).toString()
        return if (locale.language.equals("ru", ignoreCase = true)) {
            raw.replaceFirstChar { it.lowercase(locale) }
        } else {
            raw.replaceFirstChar { if (it.isLowerCase()) it.titlecase(locale) else it.toString() }
        }
    }
}
