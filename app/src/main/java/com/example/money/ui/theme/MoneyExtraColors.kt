package com.example.money.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

data class MoneyExtraColors(
    val negative: Color,
    val negativeContainer: Color,
    val onNegativeContainer: Color,
    val positive: Color,
    val positiveContainer: Color,
    val warning: Color,
    val warningContainer: Color,
)

fun ColorScheme.toMoneyExtraColors(darkTheme: Boolean): MoneyExtraColors {
    val income = if (darkTheme) BrandIncomeDark else BrandIncomeLight
    val expense = if (darkTheme) BrandExpenseDark else BrandExpenseLight
    val warningTone = if (darkTheme) BrandWarningDark else BrandWarningLight
    return MoneyExtraColors(
        negative = expense.harmonizeWith(primary),
        negativeContainer = errorContainer,
        onNegativeContainer = onErrorContainer,
        positive = income.harmonizeWith(primary),
        positiveContainer = primaryContainer,
        warning = warningTone.harmonizeWith(primary),
        warningContainer = if (darkTheme) Color(0xFF3D2E12) else Color(0xFFFFF1D6),
    )
}

val LocalMoneyExtraColors = staticCompositionLocalOf {
    LightColorScheme.toMoneyExtraColors(darkTheme = false)
}
