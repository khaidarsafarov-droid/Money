package com.example.money.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.money.domain.model.DebtType
import com.example.money.ui.debtors.DebtorFormDialog
import com.example.money.ui.theme.MoneyTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ru-rRU-w411dp-h891dp-xhdpi", application = android.app.Application::class)
class HomeAddSheetLayeringTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun addDebtFormReceivesClicksWhenComposedAboveFillMaxHomeContent() {
        var saved = 0
        var homeClicks = 0
        composeRule.setContent {
            MoneyTheme(dynamicColor = false) {
                Box(Modifier.fillMaxSize()) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(Color.White)
                            .clickable { homeClicks += 1 },
                    )
                    DebtorFormDialog(
                        debtType = DebtType.CREDITOR,
                        availableBalance = 0L,
                        onDismiss = {},
                        onConfirm = { _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> saved += 1 },
                    )
                }
            }
        }
        composeRule.onNodeWithText("1").performClick()
        composeRule.onNodeWithText("Имя").performClick()
        composeRule.onNodeWithText("Сохранить").performClick()
        assertEquals(0, saved)
        assertEquals(0, homeClicks)
    }
}
