package com.example.money.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.unit.dp
import com.example.money.domain.model.DebtType
import com.example.money.domain.model.GoalKind
import com.example.money.domain.model.SavingsGoal
import com.example.money.ui.components.MoneyExtendedFab
import com.example.money.ui.debtors.DebtorFormDialog
import com.example.money.ui.goal.GoalTopUpSheet
import com.example.money.ui.home.AddAction
import com.example.money.ui.home.AddActionSheet
import com.example.money.ui.home.HomeEmptyOnboardingCard
import com.example.money.ui.home.homeOverviewSections
import com.example.money.ui.motion.LocalMoneySharedTransition
import com.example.money.ui.motion.LocalMoneyVisibility
import com.example.money.ui.motion.pressScale
import com.example.money.ui.theme.MoneyTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ru-rRU-w320dp-h480dp-xhdpi", application = android.app.Application::class)
class AndroidUiInteractionRegressionTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun addDebtSaveButtonIsVisibleAndSavesOnAShortScreen() {
        var savedName: String? = null
        var savedAmount: Long? = null
        composeRule.setContent {
            MoneyTheme(dynamicColor = false) {
                DebtorFormDialog(
                    debtType = DebtType.CREDITOR,
                    availableBalance = 0L,
                    onDismiss = {},
                    onConfirm = { name, amount, _, _, _, _, _, _, _, _, _, _, _, _ ->
                        savedName = name
                        savedAmount = amount
                    },
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Сохранить").assertIsDisplayed()
        composeRule.onNodeWithText("1").performClick()
        composeRule.onNodeWithText("Имя").performClick()
        composeRule.onNodeWithText("Имя").performTextInput("Анна")
        composeRule.onNodeWithText("Сохранить").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertEquals("Анна", savedName)
        assertEquals(100L, savedAmount)
    }

    @Test
    fun addDebtSaveStaysVisibleWhenDetailsAreExpanded() {
        composeRule.setContent {
            MoneyTheme(dynamicColor = false) {
                DebtorFormDialog(
                    debtType = DebtType.CREDITOR,
                    availableBalance = 0L,
                    onDismiss = {},
                    onConfirm = { _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("+ Срок и детали").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Сохранить").assertIsDisplayed()
    }

    @Test
    fun addDebtCanSwitchFromNameBackToAmount() {
        composeRule.setContent {
            MoneyTheme(dynamicColor = false) {
                DebtorFormDialog(
                    debtType = DebtType.CREDITOR,
                    availableBalance = 0L,
                    onDismiss = {},
                    onConfirm = { _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Имя").performClick()
        composeRule.onNodeWithText("Имя").performTextInput("Анна")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("debt-amount-field").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("2").assertIsDisplayed().performClick()
        composeRule.onNodeWithText("5").performClick()
        composeRule.onNodeWithText("Имя").performClick()
        composeRule.onNodeWithText("Имя").performTextReplacement("Анна К")
        composeRule.onNodeWithTag("debt-amount-field").performClick()
        composeRule.onNodeWithText("25").assertIsDisplayed()
        composeRule.onNodeWithText("Сохранить").assertIsDisplayed()
    }

    @Test
    fun homeEmptyAddButtonOpensAddFlow() {
        var adds = 0
        composeRule.setContent {
            MoneyTheme(dynamicColor = false) {
                HomeEmptyOnboardingCard(onAdd = { adds += 1 })
            }
        }
        composeRule.onNodeWithText("+ Добавить").assertIsDisplayed().performClick()
        assertEquals(1, adds)
    }

    @Test
    fun homeQuickAddAndFabReceiveClicks() {
        var debtAdds = 0
        var fabAdds = 0
        composeRule.setContent {
            MoneyTheme(dynamicColor = false) {
                Column(Modifier.fillMaxSize()) {
                    LazyColumn(Modifier.weight(1f)) {
                        homeOverviewSections(
                            goals = emptyList(),
                            debtors = emptyList(),
                            owedToMeCents = 0L,
                            iOweCents = 0L,
                            owedToMeCount = 0,
                            iOweCount = 0,
                            hideAmounts = false,
                            onOwesMe = {},
                            onIOwe = {},
                            onOpenGoals = {},
                            onOpenGoal = {},
                            onOpenDebts = {},
                            onOpenOverdue = {},
                            onOpenDueSoon = {},
                            onOpenDebtor = {},
                            onReturned = {},
                            onAddDebt = { debtAdds += 1 },
                            onPhotoCamera = null,
                            onPhotoGallery = null,
                        )
                    }
                    MoneyExtendedFab(
                        text = "Добавить",
                        icon = Icons.Default.Add,
                        onClick = { fabAdds += 1 },
                    )
                }
            }
        }
        composeRule.onNodeWithText("+ Добавить").performClick()
        composeRule.onNodeWithText("+ Долг").performClick()
        composeRule.onNodeWithContentDescription("Добавить").performClick()
        assertEquals(2, debtAdds)
        assertEquals(1, fabAdds)
    }

    @Test
    fun homeFabClickWorksInsideSharedTransitionHost() {
        var clicks = 0
        composeRule.setContent {
            MoneyTheme(dynamicColor = false) {
                SharedTransitionLayout(Modifier.fillMaxSize()) {
                    CompositionLocalProvider(LocalMoneySharedTransition provides this) {
                        AnimatedVisibility(visible = true) {
                            CompositionLocalProvider(LocalMoneyVisibility provides this) {
                                Box(Modifier.fillMaxSize()) {
                                    MoneyExtendedFab(
                                        text = "Добавить",
                                        icon = Icons.Default.Add,
                                        onClick = { clicks += 1 },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription("Добавить").assertIsDisplayed().performClick()
        assertEquals(1, clicks)
    }

    @Test
    fun addActionSheetActionsAreVisibleAndClickableWithSharedFabBounds() {
        var debts = 0
        composeRule.setContent {
            MoneyTheme(dynamicColor = false) {
                SharedTransitionLayout(Modifier.fillMaxSize()) {
                    CompositionLocalProvider(LocalMoneySharedTransition provides this) {
                        AnimatedVisibility(visible = true) {
                            CompositionLocalProvider(LocalMoneyVisibility provides this) {
                                Box(Modifier.fillMaxSize()) {
                                    MoneyExtendedFab(
                                        text = "Добавить",
                                        icon = Icons.Default.Add,
                                        onClick = {},
                                    )
                                    AddActionSheet(
                                        highlighted = AddAction.Debt,
                                        actions = listOf(
                                            AddAction.Debt,
                                            AddAction.Payment,
                                            AddAction.NewGoal,
                                            AddAction.Note,
                                            AddAction.Photo,
                                        ),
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
                    }
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Долг").assertIsDisplayed().performClick()
        assertEquals(1, debts)
        composeRule.onNodeWithText("Отмена").assertIsDisplayed()
    }

    @Test
    fun pressScaleDoesNotSwallowClicks() {
        var clicks = 0
        composeRule.setContent {
            MoneyTheme(dynamicColor = false) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .pressScale()
                        .clickable { clicks += 1 }
                        .testTag("press-target"),
                )
            }
        }
        composeRule.onNodeWithTag("press-target").performClick()
        assertEquals(1, clicks)
    }

    @Test
    fun goalTopUpConfirmIsVisibleOnAShortScreen() {
        var topped = 0L
        composeRule.setContent {
            MoneyTheme(dynamicColor = false) {
                GoalTopUpSheet(
                    goal = SavingsGoal(
                        id = 7,
                        name = "Отпуск",
                        targetAmountCents = 150_000,
                        currentAmountCents = 20_000,
                        updatedAt = 1L,
                        deadlineMillis = 1_800_000_000_000L,
                        kind = GoalKind.MONEY,
                    ),
                    hideAmounts = false,
                    onDismiss = {},
                    onConfirm = { topped = it },
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Пополнить").assertIsDisplayed()
        composeRule.onNodeWithText("3").performClick()
        composeRule.onNodeWithText("Пополнить").performClick()
        assertTrue(topped > 0L)
    }

    @Test
    fun addDebtNameFieldStaysReachableAfterAmountTap() {
        composeRule.setContent {
            MoneyTheme(dynamicColor = false) {
                DebtorFormDialog(
                    debtType = DebtType.CREDITOR,
                    availableBalance = 0L,
                    onDismiss = {},
                    onConfirm = { _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("debt-amount-field").performClick()
        composeRule.onNodeWithText("9").performClick()
        composeRule.onNodeWithText("Имя").performClick().performTextInput("Борис")
        composeRule.onNodeWithText("Борис").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Закрыть").assertIsDisplayed()
    }
}
