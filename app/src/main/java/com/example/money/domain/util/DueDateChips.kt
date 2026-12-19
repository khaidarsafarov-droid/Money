package com.example.money.domain.util

import java.util.Calendar

enum class DueDateChip {
    Tomorrow,
    Week,
    Month,
}

object DueDateChips {

    fun millis(chip: DueDateChip, now: Long = System.currentTimeMillis()): Long {
        val calendar = Calendar.getInstance().apply {
            timeInMillis = now
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            when (chip) {
                DueDateChip.Tomorrow -> add(Calendar.DAY_OF_YEAR, 1)
                DueDateChip.Week -> add(Calendar.DAY_OF_YEAR, 7)
                DueDateChip.Month -> add(Calendar.MONTH, 1)
            }
        }
        return calendar.timeInMillis
    }
}
