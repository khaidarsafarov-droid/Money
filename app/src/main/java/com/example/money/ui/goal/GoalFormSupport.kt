package com.example.money.ui.goal

import com.example.money.domain.util.MoneyMath
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.Calendar
import kotlin.math.ceil

internal const val GOAL_AMOUNT_MAX_CENTS = 1_000_000_000L

/** Digits and at most one decimal separator, with up to two fraction digits. */
internal fun sanitizeGoalAmountInput(raw: String): String {
    val builder = StringBuilder()
    var seenSeparator = false
    var decimals = 0
    raw.forEach { character ->
        when {
            character.isDigit() -> {
                if (seenSeparator) {
                    if (decimals < 2) {
                        builder.append(character)
                        decimals += 1
                    }
                } else if (builder.length < 12) {
                    builder.append(character)
                }
            }
            (character == '.' || character == ',') && !seenSeparator -> {
                if (builder.isEmpty()) builder.append('0')
                builder.append(',')
                seenSeparator = true
            }
        }
    }
    return trimLeadingAmountZeros(builder.toString())
}

internal fun formatGoalAmountDisplay(sanitized: String): String {
    if (sanitized.isEmpty()) return ""
    val separatorIndex = sanitized.indexOf(',')
    val whole = if (separatorIndex >= 0) sanitized.substring(0, separatorIndex) else sanitized
    val fraction = if (separatorIndex >= 0) sanitized.substring(separatorIndex) else ""
    val grouped = whole.reversed().chunked(3).joinToString("\u00A0").reversed()
    return grouped + fraction
}

internal fun parseGoalAmountCents(text: String, allowZero: Boolean = false): Long? {
    val sanitized = sanitizeGoalAmountInput(text)
    if (sanitized.isEmpty() || sanitized == ",") return if (allowZero) 0L else null
    val normalized = sanitized.replace(',', '.')
    val decimal = try {
        BigDecimal(normalized)
    } catch (_: NumberFormatException) {
        return null
    }
    if (decimal.signum() < 0) return null
    if (!allowZero && decimal.signum() == 0) return null
    val cents = try {
        decimal.setScale(2, RoundingMode.HALF_UP).movePointRight(2).longValueExact()
    } catch (_: ArithmeticException) {
        return null
    }
    if (cents < 0L || cents > GOAL_AMOUNT_MAX_CENTS) return null
    if (!allowZero && cents <= 0L) return null
    return cents
}

internal fun formatCentsForGoalInput(cents: Long): String {
    if (cents <= 0L) return ""
    val amount = MoneyMath.fromCents(cents)
    val raw = if (amount % 1.0 == 0.0) {
        amount.toLong().toString()
    } else {
        String.format(java.util.Locale.US, "%.2f", amount).trimEnd('0').trimEnd('.')
    }
    return sanitizeGoalAmountInput(raw)
}

internal fun deadlineAfterMonths(
    months: Int,
    now: Long = System.currentTimeMillis(),
): Long {
    val calendar = Calendar.getInstance().apply {
        timeInMillis = now
        add(Calendar.MONTH, months)
        set(Calendar.HOUR_OF_DAY, 12)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    return calendar.timeInMillis
}

internal fun monthsUntilDeadline(
    deadlineMillis: Long,
    now: Long = System.currentTimeMillis(),
    zone: ZoneId = ZoneId.systemDefault(),
): Int {
    val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
    val deadline = Instant.ofEpochMilli(deadlineMillis).atZone(zone).toLocalDate()
    val months = ChronoUnit.MONTHS.between(today, deadline).toInt()
    return months.coerceAtLeast(1)
}

internal fun monthlyContributionCents(
    targetCents: Long,
    initialCents: Long,
    deadlineMillis: Long,
    now: Long = System.currentTimeMillis(),
): Long {
    val remaining = (targetCents - initialCents).coerceAtLeast(0L)
    if (remaining <= 0L) return 0L
    val months = monthsUntilDeadline(deadlineMillis, now)
    return ceil(remaining.toDouble() / months.toDouble()).toLong()
}

internal fun matchingDeadlinePresetMonths(
    deadlineMillis: Long,
    now: Long = System.currentTimeMillis(),
): Int? {
    val presets = listOf(3, 6, 12, 24)
    return presets.firstOrNull { months ->
        sameCalendarDay(deadlineAfterMonths(months, now), deadlineMillis)
    }
}

private fun sameCalendarDay(first: Long, second: Long): Boolean {
    val zone = ZoneId.systemDefault()
    val left = Instant.ofEpochMilli(first).atZone(zone).toLocalDate()
    val right = Instant.ofEpochMilli(second).atZone(zone).toLocalDate()
    return left == right
}

private fun trimLeadingAmountZeros(value: String): String {
    if (value.isEmpty()) return value
    val separatorIndex = value.indexOf(',')
    val whole = if (separatorIndex >= 0) value.substring(0, separatorIndex) else value
    val fraction = if (separatorIndex >= 0) value.substring(separatorIndex) else ""
    val trimmedWhole = whole.trimStart('0').ifEmpty { if (whole.isNotEmpty() || fraction.isNotEmpty()) "0" else "" }
    return trimmedWhole + fraction
}
