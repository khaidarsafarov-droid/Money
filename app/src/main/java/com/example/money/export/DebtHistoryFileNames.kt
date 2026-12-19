package com.example.money.export

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object DebtHistoryFileNames {
    fun statementFileName(personName: String, generatedAt: Long): String {
        val slug = personName.trim()
            .replace(Regex("[^\\p{L}\\p{N}]+"), "-")
            .trim('-')
            .ifBlank { "contact" }
            .take(40)
            .trim('-')
            .ifBlank { "contact" }
        val day = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(generatedAt))
        return "debt-history-$slug-$day.pdf"
    }
}
