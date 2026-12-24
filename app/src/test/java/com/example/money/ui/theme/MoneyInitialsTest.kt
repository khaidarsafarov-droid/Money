package com.example.money.ui.theme

import com.example.money.ui.debtors.initials
import org.junit.Assert.assertEquals
import org.junit.Test

class MoneyInitialsTest {
    @Test
    fun oneWordUsesASingleUppercaseLetter() {
        assertEquals("S", moneyInitials("Saidmaruf"))
        assertEquals("Y", moneyInitials("Yusuf"))
        assertEquals("Ю", moneyInitials("Юсуф"))
        assertEquals("А", moneyInitials("Амина"))
        assertEquals("С", moneyInitials("Строймаркет"))
        assertEquals("S", "Saidmaruf".initials())
    }

    @Test
    fun twoOrMoreWordsUseTwoFirstLetters() {
        assertEquals("NT", moneyInitials("Nurullo Toshpulotov"))
        assertEquals("NT", moneyInitials("Nurullo Toshpulotov Extra"))
        assertEquals("МУ", moneyInitials("Магазин «Улыбка»"))
        assertEquals("КС", moneyInitials("Кафе «Самовар»"))
        assertEquals("ИГ", moneyInitials("ИП Гасанов"))
        assertEquals("NT", "Nurullo Toshpulotov".initials())
    }

    @Test
    fun blankNameFallsBackToQuestionMark() {
        assertEquals("?", moneyInitials("   "))
        assertEquals("?", moneyInitials(""))
    }
}
