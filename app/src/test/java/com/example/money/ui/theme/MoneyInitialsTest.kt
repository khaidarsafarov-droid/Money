package com.example.money.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Test

class MoneyInitialsTest {
    @Test
    fun peopleUseOneLetterAndShopsUseTwo() {
        assertEquals("Ю", moneyInitials("Юсуф"))
        assertEquals("А", moneyInitials("Амина"))
        assertEquals("Ул", moneyInitials("Магазин «Улыбка»"))
        assertEquals("Са", moneyInitials("Кафе «Самовар»"))
        assertEquals("Га", moneyInitials("ИП Гасанов"))
        assertEquals("Ст", moneyInitials("Строймаркет"))
    }
}
