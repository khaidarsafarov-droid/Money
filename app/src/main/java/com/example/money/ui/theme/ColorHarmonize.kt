package com.example.money.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

/** Blend a semantic money color toward the active theme primary so it sits on Material You surfaces. */
fun Color.harmonizeWith(themePrimary: Color, amount: Float = 0.18f): Color =
    lerp(this, themePrimary, amount.coerceIn(0f, 1f))

val BrandIncomeLight = Color(0xFF0B6E5B)
val BrandIncomeDark = Color(0xFF5FD3B3)
val BrandExpenseLight = Color(0xFFB3261E)
val BrandExpenseDark = Color(0xFFF28B82)
val BrandWarningLight = Color(0xFF8A5A00)
val BrandWarningDark = Color(0xFFFFB95C)
