package com.example.money.ui.util

import android.content.Context
import com.example.money.R
import org.robolectric.RuntimeEnvironment
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "ru-rRU")
class CategoryLocalizationTest {

    private val context: Context = RuntimeEnvironment.getApplication()

    @Test
    fun otherMapsToRussianOther() {
        assertEquals("Другое", CategoryLocalization.display(context, "other"))
        assertEquals("Другое", CategoryLocalization.display(context, "OTHER"))
        assertEquals("Другое", CategoryLocalization.display(context, "Other"))
        assertEquals("Другое", CategoryLocalization.display(context, "  "))
        assertEquals(R.string.category_other, CategoryLocalization.labelRes("other"))
    }

    @Test
    fun knownSystemKeysAreLocalized() {
        assertEquals("Еда", CategoryLocalization.display(context, "food"))
        assertEquals("Еда", CategoryLocalization.display(context, "Food"))
        assertEquals("Аренда", CategoryLocalization.display(context, "Rent"))
        assertEquals("Долг", CategoryLocalization.display(context, "Debt"))
        assertEquals("Долг", CategoryLocalization.display(context, "Долг"))
        assertEquals("Неожиданный доход", CategoryLocalization.display(context, "UNEXPECTED_INCOME"))
        assertEquals("Экономия", CategoryLocalization.display(context, "SAVINGS"))
        assertEquals("Удача", CategoryLocalization.display(context, "LUCK"))
        assertEquals("Подарок", CategoryLocalization.display(context, "GIFT"))
        assertEquals("Кредитная карта", CategoryLocalization.display(context, "CREDIT_CARD"))
        assertEquals("Потребительский", CategoryLocalization.display(context, "CONSUMER"))
        assertEquals("Авто", CategoryLocalization.display(context, "AUTO"))
        assertEquals("Ипотека", CategoryLocalization.display(context, "MORTGAGE"))
        assertEquals("Обучение", CategoryLocalization.display(context, "EDUCATION"))
        assertTrue(CategoryLocalization.isKnownKey("other"))
    }

    @Test
    fun unknownCustomCategoryKeepsOriginalText() {
        assertNull(CategoryLocalization.labelRes("Продукты"))
        assertEquals("Продукты", CategoryLocalization.display(context, "Продукты"))
        assertEquals("Taxi", CategoryLocalization.display(context, "Taxi"))
        assertFalse(CategoryLocalization.isKnownKey("Taxi"))
    }
}
