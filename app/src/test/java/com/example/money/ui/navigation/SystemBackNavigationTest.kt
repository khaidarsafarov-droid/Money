package com.example.money.ui.navigation

import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.material3.Text
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.money.domain.model.DebtTab
import com.example.money.domain.model.DebtorFilter
import com.example.money.ui.debtors.DebtFilterAndSearch
import com.example.money.ui.home.AddAction
import com.example.money.ui.home.AddActionSheet
import com.example.money.ui.motion.MoneyInWindowSheet
import com.example.money.ui.motion.moneyPredictiveBack
import com.example.money.ui.theme.MoneyTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ru-rRU-xhdpi", application = android.app.Application::class)
class SystemBackNavigationTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun inWindowAddSheetDismissesOnSystemBack() {
        var dismissed = 0
        composeRule.setContent {
            MoneyTheme(dynamicColor = false) {
                var visible by remember { mutableStateOf(true) }
                if (visible) {
                    AddActionSheet(
                        highlighted = AddAction.Debt,
                        actions = listOf(AddAction.Debt),
                        onDismiss = {
                            dismissed += 1
                            visible = false
                        },
                        onExpense = {},
                        onDeposit = {},
                        onDebt = {},
                        onGoalContribution = {},
                        onNewGoal = {},
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Долг").assertIsDisplayed()
        pressSystemBack()
        assertEquals(1, dismissed)
        composeRule.onAllNodesWithText("Долг").assertCountEquals(0)
    }

    @Test
    fun overlayBackWinsOverHomeTabBackWhenTheOverlayIsComposedLast() {
        var tabBacks = 0
        var overlayDismisses = 0
        composeRule.setContent {
            MoneyTheme(dynamicColor = false) {
                var overlayOpen by remember { mutableStateOf(true) }
                BackHandler(enabled = !overlayOpen) { tabBacks += 1 }
                Box(Modifier.fillMaxSize())
                BackHandler(enabled = overlayOpen) {
                    overlayDismisses += 1
                    overlayOpen = false
                }
            }
        }
        composeRule.waitForIdle()
        pressSystemBack()
        assertEquals(1, overlayDismisses)
        assertEquals(0, tabBacks)
        pressSystemBack()
        assertEquals(1, overlayDismisses)
        assertEquals(1, tabBacks)
    }

    @Test
    fun rootScreenDoesNotSwallowSystemBack() {
        var swallowed = 0
        composeRule.setContent {
            MoneyTheme(dynamicColor = false) {
                BackHandler(enabled = false) { swallowed += 1 }
                Box(Modifier.fillMaxSize())
            }
        }
        composeRule.waitForIdle()
        assertFalse(composeRule.activity.onBackPressedDispatcher.hasEnabledCallbacks())
        pressSystemBack()
        assertEquals(0, swallowed)
    }

    @Test
    fun nestedDestinationPredictiveBackStillPops() {
        var backs = 0
        composeRule.setContent {
            MoneyTheme(dynamicColor = false) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .moneyPredictiveBack { backs += 1 },
                )
            }
        }
        composeRule.waitForIdle()
        pressSystemBack()
        assertEquals(1, backs)
    }

    @Test
    fun debtSearchClosesOnSystemBack() {
        var query = "анна"
        composeRule.setContent {
            MoneyTheme(dynamicColor = false) {
                var searchQuery by remember { mutableStateOf(query) }
                DebtFilterAndSearch(
                    debtTab = DebtTab.OwesMe,
                    allDebtors = emptyList(),
                    debtorFilter = DebtorFilter.ACTIVE,
                    onDebtorFilterChange = {},
                    debtSearchQuery = searchQuery,
                    onDebtSearchQueryChange = {
                        searchQuery = it
                        query = it
                    },
                    openSearch = true,
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("анна").assertIsDisplayed()
        pressSystemBack()
        composeRule.waitForIdle()
        assertEquals("", query)
        composeRule.onAllNodesWithText("анна").assertCountEquals(0)
    }

    @Test
    fun inWindowSheetDismissesOnSystemBack() {
        var dismissed = 0
        composeRule.setContent {
            MoneyTheme(dynamicColor = false) {
                var visible by remember { mutableIntStateOf(1) }
                if (visible == 1) {
                    MoneyInWindowSheet(onDismiss = {
                        dismissed += 1
                        visible = 0
                    }) {
                        Text("История")
                    }
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("История").performClick()
        pressSystemBack()
        assertEquals(1, dismissed)
    }

    private fun pressSystemBack() {
        composeRule.activity.onBackPressedDispatcher.onBackPressed()
        ShadowLooper.idleMainLooper()
        composeRule.waitForIdle()
    }
}
