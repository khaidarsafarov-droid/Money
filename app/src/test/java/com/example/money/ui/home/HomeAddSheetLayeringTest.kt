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
    fun addSheetReceivesClicksWhenComposedAboveFillMaxHomeContent() {
        var debts = 0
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
                    AddActionSheet(
                        highlighted = AddAction.Debt,
                        actions = listOf(AddAction.Debt, AddAction.NewGoal),
                        onDismiss = {},
                        onExpense = {},
                        onDeposit = {},
                        onDebt = { debts += 1 },
                        onGoalContribution = {},
                        onNewGoal = {},
                    )
                }
            }
        }
        composeRule.onNodeWithText("Долг").performClick()
        assertEquals(1, debts)
        assertEquals(0, homeClicks)
    }
}
