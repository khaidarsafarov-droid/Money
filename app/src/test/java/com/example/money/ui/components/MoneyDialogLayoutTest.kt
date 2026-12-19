package com.example.money.ui.components

import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.money.domain.model.GoalAction
import com.example.money.domain.model.GoalKind
import com.example.money.domain.model.SavingsGoal
import com.example.money.settings.CurrencyRegion
import com.example.money.ui.goal.GoalActionsDialog
import com.example.money.ui.goal.GoalFormDialog
import com.example.money.ui.notes.NoteFormDialog
import com.example.money.ui.settings.CurrencyPickerDialog
import com.example.money.ui.theme.MoneyTheme
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper

@RunWith(RobolectricTestRunner::class)
@Config(
    sdk = [33],
    qualifiers = "ru-rRU-xhdpi",
    application = android.app.Application::class,
)
class MoneyDialogLayoutTest {

    @Test
    fun goalFormDialogMeasuresWithoutNestedScrollCrash() {
        renderDialog(widthPx = 1080, heightPx = 1920) {
            GoalFormDialog(onDismiss = {}, onConfirm = { _, _, _, _, _ -> })
        }
    }

    @Test
    fun debtorFormDialogMeasuresAsMoneyFormSheet() {
        renderDialog(widthPx = 1080, heightPx = 1920) {
            com.example.money.ui.debtors.DebtorFormDialog(
                debtType = com.example.money.domain.model.DebtType.CREDITOR,
                availableBalance = 0L,
                onDismiss = {},
                onConfirm = { _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
            )
        }
    }

    @Test
    fun debtHistorySheetShowsActionRow() {
        renderDialog(widthPx = 1080, heightPx = 1920) {
            com.example.money.ui.debtors.DebtHistorySheet(
                debtor = sampleDebtor(),
                hideAmounts = false,
                onDismiss = {},
                onAddAdvance = { _, _, _ -> },
                onAddPayment = { _, _ -> },
                onRemind = {},
                onEditDebtor = {},
            )
        }
    }

    @Test
    fun debtPaymentDialogMeasuresAsBottomSheet() {
        renderDialog(widthPx = 1080, heightPx = 1920) {
            com.example.money.ui.debtors.DebtPaymentDialog(
                debtor = sampleDebtor(),
                availableBalance = 0L,
                onDismiss = {},
                onConfirm = { _, _ -> },
            )
        }
    }

    @Test
    fun debtMessageChannelSheetMeasuresAsBottomSheet() {
        renderDialog(widthPx = 1080, heightPx = 1920) {
            com.example.money.ui.debtors.DebtMessageChannelSheet(
                debtor = sampleDebtor(),
                settings = com.example.money.settings.PersonalBranchSettings(),
                onDismiss = {},
            )
        }
    }

    @Test
    fun appearanceSettingsContentMeasures() {
        renderDialog(widthPx = 1080, heightPx = 1920) {
            com.example.money.ui.settings.AppearanceSettingsContent(
                settings = com.example.money.settings.AppearanceSettings(),
                writeError = false,
                dynamicColorSupported = true,
                onBack = {},
                onThemeMode = {},
                onDynamicColor = {},
            )
        }
    }

    @Test
    fun goalActionsDialogMeasuresWithoutNestedScrollCrash() {
        renderDialog(widthPx = 1080, heightPx = 1920) {
            GoalActionsDialog(
                goal = moneyGoal(),
                actions = listOf(
                    GoalAction(id = 1, goalId = 7, title = "Открыть вклад", occurredAt = 1L),
                    GoalAction(id = 2, goalId = 7, title = "Отложить сумму", occurredAt = 2L),
                ),
                hideAmounts = false,
                onDismiss = {},
                onAddAction = { _, _ -> },
                onToggleAction = { _, _ -> },
                onDeleteAction = {},
            )
        }
    }

    @Test
    fun noteFormDialogMeasuresInsideMoneyDialog() {
        renderDialog(widthPx = 1080, heightPx = 1920) {
            NoteFormDialog(onDismiss = {}, onConfirm = { _, _ -> })
        }
    }

    @Test
    fun currencyPickerDialogMeasuresLazyListInsideItsOwnScroll() {
        renderDialog(widthPx = 1080, heightPx = 1920) {
            CurrencyPickerDialog(
                selected = CurrencyRegion.US,
                onDismiss = {},
                onSelect = {},
            )
        }
    }

    @Test
    fun nestedVerticalScrollInsideMoneyDialogStillCrashes() {
        try {
            renderDialog(widthPx = 1080, heightPx = 1920) {
                MoneyDialog(
                    title = "nested",
                    onDismiss = {},
                ) {
                    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                        Text("inner")
                    }
                }
            }
            fail("Nested vertical scroll inside MoneyDialog should fail measure")
        } catch (error: Throwable) {
            assertTrue(
                "Expected infinity-height scroll crash, got: $error",
                generateSequence(error) { it.cause }.any { cause ->
                    cause is IllegalStateException &&
                        cause.message.orEmpty().contains("infinity maximum height")
                },
            )
        }
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(
    sdk = [33],
    qualifiers = "ru-rRU-w320dp-h480dp-xhdpi",
    application = android.app.Application::class,
)
class MoneyDialogSmallScreenLayoutTest {

    @Test
    fun goalFormDialogMeasuresOnASmallScreen() {
        renderDialog(widthPx = 640, heightPx = 960) {
            GoalFormDialog(
                existingGoal = moneyGoal(),
                onDismiss = {},
                onConfirm = { _, _, _, _, _ -> },
            )
        }
    }

    @Test
    fun debtPaymentDialogMeasuresOnASmallScreen() {
        renderDialog(widthPx = 640, heightPx = 960) {
            com.example.money.ui.debtors.DebtPaymentDialog(
                debtor = sampleDebtor(),
                availableBalance = 0L,
                onDismiss = {},
                onConfirm = { _, _ -> },
            )
        }
    }

    @Test
    fun goalActionsDialogMeasuresOnASmallScreen() {
        renderDialog(widthPx = 640, heightPx = 960) {
            GoalActionsDialog(
                goal = moneyGoal(),
                actions = (1..12).map { index ->
                    GoalAction(
                        id = index.toLong(),
                        goalId = 7,
                        title = "Шаг $index",
                        occurredAt = index.toLong(),
                    )
                },
                hideAmounts = false,
                onDismiss = {},
                onAddAction = { _, _ -> },
                onToggleAction = { _, _ -> },
                onDeleteAction = {},
            )
        }
    }
}

private fun renderDialog(
    widthPx: Int,
    heightPx: Int,
    content: @Composable () -> Unit,
) {
    val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
    activity.setContent {
        MoneyTheme {
            content()
        }
    }
    ShadowLooper.idleMainLooper()
    val decor = activity.window.decorView
    decor.measure(
        View.MeasureSpec.makeMeasureSpec(widthPx, View.MeasureSpec.EXACTLY),
        View.MeasureSpec.makeMeasureSpec(heightPx, View.MeasureSpec.EXACTLY),
    )
    decor.layout(0, 0, decor.measuredWidth, decor.measuredHeight)
    ShadowLooper.idleMainLooper()
    assertTrue(decor.width > 0 && decor.height > 0)
}

private fun sampleDebtor(): com.example.money.domain.model.Debtor =
    com.example.money.domain.model.Debtor(
        id = 3,
        name = "Анна",
        targetAmountCents = 50_000,
        currentAmountCents = 10_000,
        debtType = com.example.money.domain.model.DebtType.CREDITOR,
        dateGiven = 1L,
        dateDue = 2L,
    )

private fun moneyGoal(): SavingsGoal = SavingsGoal(
    id = 7,
    name = "Отпуск",
    targetAmountCents = 150_000,
    currentAmountCents = 20_000,
    updatedAt = 1L,
    deadlineMillis = 1_800_000_000_000L,
    kind = GoalKind.MONEY,
)
