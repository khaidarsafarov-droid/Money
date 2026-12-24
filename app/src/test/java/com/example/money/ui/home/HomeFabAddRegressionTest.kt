package com.example.money.ui.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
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
class HomeFabAddRegressionTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun homeTabShowsAddDebtFab() {
        var debtAdds = 0
        composeRule.setContent {
            MoneyTheme(dynamicColor = false) {
                HomeFab(
                    isTablet = false,
                    tabletSection = HomeSection.Home,
                    selectedTab = HomeTab.Home.ordinal,
                    listState = rememberLazyListState(),
                    importFromPhoto = false,
                    onAddDebtMenu = {},
                    onAddDebtManual = { debtAdds += 1 },
                    onAddGoal = {},
                    onAddNote = {},
                    onAddAnything = {},
                )
            }
        }

        composeRule.onNodeWithContentDescription("Добавить долг").performClick()
        assertEquals(1, debtAdds)
    }

    @Test
    fun debtsFabOpensManualDebtAdd() {
        var debtAdds = 0
        composeRule.setContent {
            MoneyTheme(dynamicColor = false) {
                HomeFab(
                    isTablet = false,
                    tabletSection = HomeSection.Debts,
                    selectedTab = HomeTab.Debts.ordinal,
                    listState = rememberLazyListState(),
                    importFromPhoto = false,
                    onAddDebtMenu = {},
                    onAddDebtManual = { debtAdds += 1 },
                    onAddGoal = {},
                    onAddNote = {},
                    onAddAnything = {},
                )
            }
        }
        composeRule.onNodeWithContentDescription("Добавить долг").performClick()
        assertEquals(1, debtAdds)
    }

    @Test
    fun goalsFabOpensGoalAdd() {
        var goalAdds = 0
        composeRule.setContent {
            MoneyTheme(dynamicColor = false) {
                HomeFab(
                    isTablet = false,
                    tabletSection = HomeSection.Goals,
                    selectedTab = HomeTab.Goals.ordinal,
                    listState = rememberLazyListState(),
                    importFromPhoto = false,
                    onAddDebtMenu = {},
                    onAddDebtManual = {},
                    onAddGoal = { goalAdds += 1 },
                    onAddNote = {},
                    onAddAnything = {},
                )
            }
        }
        composeRule.onNodeWithContentDescription("Создать цель").performClick()
        assertEquals(1, goalAdds)
    }

    @Test
    fun notesTabDoesNotShowAFab() {
        composeRule.setContent {
            MoneyTheme(dynamicColor = false) {
                HomeFab(
                    isTablet = false,
                    tabletSection = HomeSection.Notes,
                    selectedTab = HomeTab.Notes.ordinal,
                    listState = rememberLazyListState(),
                    importFromPhoto = false,
                    onAddDebtMenu = {},
                    onAddDebtManual = {},
                    onAddGoal = {},
                    onAddNote = {},
                    onAddAnything = {},
                )
            }
        }
        composeRule.onAllNodesWithContentDescription("Добавить долг").assertCountEquals(0)
        composeRule.onAllNodesWithContentDescription("Новая заметка").assertCountEquals(0)
    }
}
