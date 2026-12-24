package com.example.money.ui.goal

import com.example.money.domain.model.LuckDiaryEntry

internal fun currentIsoWeekKey(
    now: Long = System.currentTimeMillis(),
    zone: java.time.ZoneId = java.time.ZoneId.systemDefault(),
): String {
    val date = java.time.Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
    val weekYear = date.get(java.time.temporal.IsoFields.WEEK_BASED_YEAR)
    val week = date.get(java.time.temporal.IsoFields.WEEK_OF_WEEK_BASED_YEAR)
    return "$weekYear-W$week"
}

internal fun sumLuckCentsForMonth(entries: List<LuckDiaryEntry>, now: Long): Long {
    val calendar = java.util.Calendar.getInstance().apply { timeInMillis = now }
    val month = calendar.get(java.util.Calendar.MONTH)
    val year = calendar.get(java.util.Calendar.YEAR)
    return entries
        .filter { entry ->
            val entryCalendar = java.util.Calendar.getInstance().apply { timeInMillis = entry.entryDate }
            entryCalendar.get(java.util.Calendar.MONTH) == month &&
                entryCalendar.get(java.util.Calendar.YEAR) == year
        }
        .sumOf { it.amountCents ?: 0L }
}

internal fun copyVisionPhoto(open: () -> java.io.InputStream?, destination: java.io.File): Boolean {
    return try {
        val input = open() ?: return false
        input.use { stream ->
            destination.outputStream().use { output -> stream.copyTo(output) }
        }
        if (!destination.exists() || destination.length() == 0L) {
            destination.delete()
            false
        } else {
            true
        }
    } catch (_: Exception) {
        destination.delete()
        false
    }
}
