package com.example.money.ui.home

import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.ui.Modifier
import com.example.money.domain.model.DebtStatus
import com.example.money.domain.model.DebtType
import com.example.money.domain.model.Debtor
import com.example.money.ui.components.DebtorListItem
import com.example.money.ui.components.DebtorSwipeRow
import com.example.money.ui.theme.MoneyTheme
import org.junit.Assert.assertTrue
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
class Phase2HomeRenderTest {

    @Test
    fun homeBalanceEyeAndQuickActionsMeasure() {
        render(widthPx = 1080, heightPx = 1920) {
            LazyColumn {
                homeOverviewSections(
                    goals = emptyList(),
                    debtors = listOf(sampleDebtor()),
                    owedToMeCents = 10_000,
                    iOweCents = 0,
                    owedToMeCount = 1,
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
                    onAddDebt = {},
                    onAddGoal = {},
                    onExpense = {},
                    onPhotoCamera = null,
                    onPhotoGallery = null,
                    personalMode = true,
                    onToggleHideAmounts = {},
                    onOpenAllOperations = {},
                )
            }
        }
    }

    @Test
    fun debtSwipeRowMeasuresWithoutCrash() {
        render(widthPx = 1080, heightPx = 400) {
            Column {
                DebtorSwipeRow(
                    debtor = sampleDebtor(),
                    onPayment = {},
                    onRemind = {},
                    onSettle = {},
                ) {
                    DebtorListItem(
                        debtor = sampleDebtor(),
                        onRemind = {},
                        onAddPayment = {},
                        onEdit = {},
                        onDelete = {},
                    )
                }
            }
        }
    }

    private fun render(
        widthPx: Int,
        heightPx: Int,
        content: @androidx.compose.runtime.Composable () -> Unit,
    ) {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        activity.setContent {
            MoneyTheme(dynamicColor = false) {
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

    private fun sampleDebtor(): Debtor = Debtor(
        id = 3,
        name = "Анна",
        targetAmountCents = 50_000,
        currentAmountCents = 10_000,
        status = DebtStatus.ACTIVE,
        debtType = DebtType.CREDITOR,
        dateGiven = 1L,
        dateDue = 2L,
    )
}
