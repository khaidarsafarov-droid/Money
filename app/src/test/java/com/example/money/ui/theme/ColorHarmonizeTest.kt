package com.example.money.ui.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class ColorHarmonizeTest {

    @Test
    fun harmonizeMovesSemanticColorTowardPrimary() {
        val income = BrandIncomeLight
        val purplePrimary = Color(0xFF6750A4)
        val harmonized = income.harmonizeWith(purplePrimary)
        assertNotEquals(income, harmonized)
        assertEquals(income, income.harmonizeWith(purplePrimary, amount = 0f))
        assertEquals(purplePrimary, income.harmonizeWith(purplePrimary, amount = 1f))
    }

    @Test
    fun extraColorsKeepIncomeAndExpenseSemanticsOnFallbackPalette() {
        val light = LightColorScheme.toMoneyExtraColors(darkTheme = false)
        val dark = DarkColorScheme.toMoneyExtraColors(darkTheme = true)
        assertEquals(BrandIncomeLight.harmonizeWith(LightColorScheme.primary), light.positive)
        assertEquals(BrandExpenseLight.harmonizeWith(LightColorScheme.primary), light.negative)
        assertEquals(BrandIncomeDark.harmonizeWith(DarkColorScheme.primary), dark.positive)
        assertEquals(BrandExpenseDark.harmonizeWith(DarkColorScheme.primary), dark.negative)
    }
}
