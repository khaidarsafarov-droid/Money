package com.example.money.ui.home

import com.example.money.domain.model.DebtPayment
import com.example.money.domain.model.DebtType
import com.example.money.domain.model.Debtor
import com.example.money.domain.model.Expense
import com.example.money.domain.model.Transfer
import com.example.money.domain.util.Formatters
import com.example.money.settings.CurrencyRegion
import com.example.money.ui.components.HistoryTransactionKind
import java.util.Locale
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "ru-rRU")
class HistoryRowPresentationTest {

    private lateinit var previousLocale: Locale

    @Before
    fun pinLocale() {
        previousLocale = Locale.getDefault()
        Locale.setDefault(Locale.forLanguageTag("ru-RU"))
        Formatters.activeRegion = CurrencyRegion.US
    }

    @After
    fun restoreLocale() {
        Locale.setDefault(previousLocale)
    }

    @Test
    fun debtOpenedAlwaysExposesAmountOnTheRight() {
        val debtor = Debtor(
            id = 1,
            name = "Nurullo Toshpulotov",
            targetAmountCents = 547_290_0,
            currentAmountCents = 0,
            currency = "USD",
            dateGiven = 1L,
            dateDue = 2L,
        )
        val amount = historyEventAmount(AppHistoryEvent.DebtOpenedEvent(debtor), hideAmounts = false)
        assertEquals(HistoryTransactionKind.DEBT, amount.kind)
        assertEquals(Formatters.currencyFromCents(547_290_0, "USD"), amount.text)
        assertTrue(!amount.text.isNullOrBlank())

        val borrowed = debtor.copy(debtType = DebtType.DEBTOR)
        val borrowedAmount = historyEventAmount(AppHistoryEvent.DebtOpenedEvent(borrowed), hideAmounts = false)
        assertEquals(HistoryTransactionKind.DEBT_BORROWED, borrowedAmount.kind)
    }

    @Test
    fun paymentAndExpenseKeepSignedAmounts() {
        val debtor = Debtor(
            id = 2,
            name = "Ann",
            targetAmountCents = 10_000,
            currency = "USD",
            debtType = DebtType.CREDITOR,
            dateGiven = 1L,
            dateDue = 2L,
        )
        val payment = historyEventAmount(
            AppHistoryEvent.DebtPaymentEvent(
                debtor,
                DebtPayment(id = 3, debtorId = 2, amountCents = 100_000, currency = "USD", paidAt = 4L),
            ),
            hideAmounts = false,
        )
        assertEquals(HistoryTransactionKind.PAYMENT, payment.kind)
        assertEquals("+${Formatters.currencyFromCents(100_000, "USD")}", payment.text)

        val expense = historyEventAmount(
            AppHistoryEvent.ExpenseEvent(
                Expense(id = 4, amountCents = 92_000, category = "other", date = 5L),
            ),
            hideAmounts = false,
        )
        assertEquals(HistoryTransactionKind.EXPENSE, expense.kind)
        assertEquals("−${Formatters.currencyFromCents(92_000, "USD")}", expense.text)
    }

    @Test
    fun transferUsesPlusAndHiddenAmountsStayMasked() {
        val transfer = historyEventAmount(
            AppHistoryEvent.TransferEvent(Transfer(id = 1, amountCents = 100_000, date = 1L)),
            hideAmounts = false,
        )
        assertEquals("+${Formatters.currencyFromCents(100_000)}", transfer.text)

        val hidden = historyEventAmount(
            AppHistoryEvent.TransferEvent(Transfer(id = 1, amountCents = 100_000, date = 1L)),
            hideAmounts = true,
        )
        assertEquals(Formatters.MASKED_AMOUNT, hidden.text)
        assertEquals("920\u00A0$", Formatters.currencyFromCents(92_000, "USD"))
    }

    @Test
    fun debtAmountPrefersRemainingUntilPaid() {
        assertEquals(8_000L, historyDebtAmountCents(remainingCents = 8_000L, targetCents = 10_000L, paid = false))
        assertEquals(10_000L, historyDebtAmountCents(remainingCents = 0L, targetCents = 10_000L, paid = true))
        assertEquals('+', historyPaymentSign(DebtType.CREDITOR))
        assertEquals('−', historyPaymentSign(DebtType.DEBTOR))
    }
}
