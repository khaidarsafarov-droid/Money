package com.example.money.data.repository

import android.content.Context
import androidx.room.Room
import com.example.money.data.local.AppDatabase
import com.example.money.data.local.entity.SyncQueueEntity
import com.example.money.data.mapper.toDomain
import com.example.money.data.sync.SyncQueueRecorder
import com.example.money.domain.model.Debtor
import com.example.money.domain.model.OverpaymentResult
import com.example.money.settings.AppMode
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE)
class DataIntegrityTest {

    private lateinit var context: Context
    private lateinit var database: AppDatabase
    private lateinit var debts: DebtorRepositoryImpl

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val recorder = SyncQueueRecorder(
            syncQueueDao = database.syncQueueDao(),
            syncTombstoneDao = database.syncTombstoneDao(),
            debtorDao = database.debtorDao(),
            debtPaymentDao = database.debtPaymentDao(),
        )
        debts = DebtorRepositoryImpl(
            database = database,
            debtorDao = database.debtorDao(),
            debtPaymentDao = database.debtPaymentDao(),
            transferDao = database.transferDao(),
            expenseDao = database.expenseDao(),
            syncQueueRecorder = recorder,
            appMode = flowOf(AppMode.PERSONAL),
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun undoPaymentWritesCompensatingLedgerEntry() = runBlocking {
        val id = debts.addDebtor(
            Debtor(name = "Аня", targetAmountCents = 12_000, currency = "USD", dateGiven = 1, dateDue = 2),
        )
        val paymentId = debts.recordDebtPayment(id, 2_000, false, 10)
        assertNotNull(paymentId)
        debts.undoDebtPayment(id, paymentId!!)

        assertEquals(12_000L, database.ledgerDao().debtBalance(id))
        val ops = database.openHelper.writableDatabase.query(
            "SELECT op FROM debt_ledger_entries WHERE debt_id = ?",
            arrayOf(id),
        ).use { cursor ->
            buildList {
                while (cursor.moveToNext()) add(cursor.getString(0))
            }
        }
        assertTrue(ops.contains("PAYMENT"))
        assertTrue(ops.contains("PAYMENT_REVERSAL"))
        val restored = database.debtorDao().getDebtorById(id)!!
        assertEquals(0L, restored.currentAmountCents)
        assertTrue(restored.logicalClock > 1L)
    }

    @Test
    fun updatePaymentRecalculatesRemainingBalance() = runBlocking {
        val id = debts.addDebtor(
            Debtor(name = "Аня", targetAmountCents = 12_000, currency = "USD", dateGiven = 1, dateDue = 2),
        )
        val paymentId = debts.recordDebtPayment(id, 4_000, false, 10)!!
        assertTrue(debts.updateDebtPayment(id, paymentId, 3_000, 20))
        val updated = debts.getDebtorById(id)!!
        assertEquals(3_000L, updated.currentAmountCents)
        assertEquals(9_000L, updated.remainingAmountCents)
        assertEquals(3_000L, updated.paymentHistory.single().amountCents)
        assertEquals(20L, updated.paymentHistory.single().paidAt)
    }

    @Test
    fun resolveOverpayment_recomputesTheExtraFromTheCurrentRemainder() = runBlocking {
        val id = debts.addDebtor(
            Debtor(name = "Аня", targetAmountCents = 10_000, currency = "USD", dateGiven = 1, dateDue = 2),
        )
        debts.recordDebtPayment(id, 4_000, false, 10)
        val result = debts.resolveOverpayment(id, enteredCents = 9_000, openCounter = true)

        val opened = result as OverpaymentResult.CounterOpened
        assertEquals(3_000L, debts.getDebtorById(opened.debtId)!!.targetAmountCents)
        assertEquals(10_000L, debts.getDebtorById(id)!!.currentAmountCents)
        assertTrue(debts.resolveOverpayment(id, 9_000, false) is OverpaymentResult.Rejected)
    }

    @Test
    fun counterDebtIsEnqueuedForSync() = runBlocking {
        val id = debts.addDebtor(
            Debtor(name = "Марк", targetAmountCents = 4_500, currency = "EUR", dateGiven = 1, dateDue = 2),
        )
        database.syncQueueDao().clearAll()
        val created = debts.openCounterDebt(id, 500)
        assertNotNull(created)
        val pending = database.syncQueueDao().getAllPending()
        assertTrue(pending.any { it.entityId == created && it.entityType == "DEBT" })
        assertTrue(pending.any { it.entityId == id && it.entityType == "DEBT" })
    }

    @Test
    fun purgeKeepsLedgerAndBumpsTombstoneClock() = runBlocking {
        val id = debts.addDebtor(
            Debtor(name = "Старый", targetAmountCents = 3_000, currency = "USD", dateGiven = 1, dateDue = 2),
        )
        val before = database.debtorDao().getDebtorById(id)!!
        debts.deleteDebtor(before.toDomain())
        assertNull(database.debtorDao().getDebtorById(id))
        assertEquals(3_000L, database.ledgerDao().debtBalance(id))
        database.openHelper.writableDatabase.query(
            "SELECT logical_clock FROM sync_tombstones WHERE entity_type = 'DEBT' AND entity_id = ?",
            arrayOf(before.syncId),
        ).use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(before.logicalClock + 1, cursor.getLong(0))
        }
    }

    @Test
    fun restoreFromTrashBumpsClockAndClearsDeletedFlag() = runBlocking {
        val id = debts.addDebtor(
            Debtor(name = "Аня", targetAmountCents = 1_000, currency = "USD", dateGiven = 1, dateDue = 2),
        )
        database.debtorDao().softDelete(id, 50)
        val clock = database.debtorDao().getDebtorById(id)!!.logicalClock
        debts.restoreFromTrash(id)
        val restored = database.debtorDao().getDebtorById(id)!!
        assertFalse(restored.isDeleted)
        assertTrue(restored.logicalClock > clock)
    }

    @Test
    fun syncQueueDeletesOnlyAckedIds() = runBlocking {
        val dao = database.syncQueueDao()
        dao.insert(SyncQueueEntity("a", "DEBT", 1, "{}", 1))
        dao.insert(SyncQueueEntity("b", "DEBT", 2, "{}", 2))
        dao.deleteByIds(listOf("a"))
        assertEquals(listOf("b"), dao.getAllPending().map { it.id })
    }
}
