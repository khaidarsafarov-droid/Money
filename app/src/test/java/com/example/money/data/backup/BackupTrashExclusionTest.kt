package com.example.money.data.backup

import android.content.Context
import androidx.room.Room
import com.example.money.data.datastore.MoneyPreferencesStore
import com.example.money.data.local.AppDatabase
import com.example.money.data.local.entity.DebtPaymentEntity
import com.example.money.data.local.entity.DebtorEntity
import com.example.money.data.local.entity.FinanceNoteEntity
import com.example.money.data.local.entity.FinanceNoteLineEntity
import com.example.money.data.local.entity.SavingsGoalEntity
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE)
class BackupTrashExclusionTest {

    private lateinit var context: Context
    private lateinit var database: AppDatabase
    private lateinit var repository: BackupRepositoryImpl

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val prefs = MoneyPreferencesStore(context)
        val vision = VisionImageStore(context, prefs)
        repository = BackupRepositoryImpl(
            exporter = BackupExporter(database, prefs, vision, "1.2.1"),
            importer = BackupImporter(BackupRoomApplier(database), prefs, vision),
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun exportAndRestore_doesNotResurrectTrashedDebtsGoalsOrNotes() = runBlocking {
        val now = 1_760_000_000_000L
        val activeDebtorId = database.debtorDao().insert(
            DebtorEntity(
                syncId = "debt-active",
                name = "Active Debtor",
                targetAmountCents = 10_000L,
                currentAmountCents = 2_000L,
                currency = "TJS",
                dateGiven = now,
                dateDue = now + 86_400_000L,
            ),
        )
        val trashedDebtorId = database.debtorDao().insert(
            DebtorEntity(
                syncId = "debt-trashed",
                name = "Trashed Debtor",
                targetAmountCents = 50_000L,
                currentAmountCents = 0L,
                currency = "TJS",
                dateGiven = now,
                dateDue = now + 86_400_000L,
                isDeleted = true,
                deletedAtUtc = now,
            ),
        )
        database.debtPaymentDao().insert(
            DebtPaymentEntity(
                syncId = "pay-active",
                debtorId = activeDebtorId,
                amountCents = 2_000L,
                currency = "TJS",
                paidAt = now,
            ),
        )
        database.debtPaymentDao().insert(
            DebtPaymentEntity(
                syncId = "pay-trashed",
                debtorId = trashedDebtorId,
                amountCents = 1_000L,
                currency = "TJS",
                paidAt = now,
            ),
        )

        database.savingsGoalDao().insert(
            SavingsGoalEntity(
                syncId = "goal-active",
                name = "Active Goal",
                targetAmountCents = 100_000L,
                currency = "TJS",
            ),
        )
        database.savingsGoalDao().insert(
            SavingsGoalEntity(
                syncId = "goal-trashed",
                name = "Trashed Goal",
                targetAmountCents = 200_000L,
                currency = "TJS",
                isDeleted = true,
                deletedAtUtc = now,
            ),
        )

        val activeNoteId = database.financeNoteDao().insertNote(
            FinanceNoteEntity(
                syncId = "note-active",
                title = "Active Note",
                kind = "FINANCIAL",
                body = "keep",
                createdAt = now,
                updatedAt = now,
            ),
        )
        val trashedNoteId = database.financeNoteDao().insertNote(
            FinanceNoteEntity(
                syncId = "note-trashed",
                title = "Trashed Note",
                kind = "FINANCIAL",
                body = "deleted",
                createdAt = now,
                updatedAt = now,
                deletedAt = now,
            ),
        )
        database.financeNoteDao().insertLine(
            FinanceNoteLineEntity(
                syncId = "line-active",
                noteId = activeNoteId,
                label = "Item A",
                amountCents = 500L,
                sortOrder = 0,
                occurredAt = now,
                updatedAt = now,
            ),
        )
        database.financeNoteDao().insertLine(
            FinanceNoteLineEntity(
                syncId = "line-trashed",
                noteId = trashedNoteId,
                label = "Item B",
                amountCents = 900L,
                sortOrder = 0,
                occurredAt = now,
                updatedAt = now,
            ),
        )

        val bundle = repository.exportBundle()
        assertEquals(listOf("debt-active"), bundle.debtors.map { it.syncId })
        assertEquals(listOf("pay-active"), bundle.debtPayments.map { it.syncId })
        assertEquals(listOf("goal-active"), bundle.goals.map { it.syncId })
        assertEquals(listOf("note-active"), bundle.notes.map { it.syncId })
        assertEquals(listOf("line-active"), bundle.noteLines.map { it.syncId })

        database.clearAllTables()
        repository.importBundle(bundle)

        assertEquals(listOf("Active Debtor"), database.debtorDao().getAllDebtorsOnce().map { it.name })
        assertEquals(listOf("pay-active"), database.debtPaymentDao().getAllPaymentsOnce().map { it.syncId })
        assertEquals(listOf("Active Goal"), database.savingsGoalDao().getAllGoalsOnce().map { it.name })
        assertEquals(listOf("Active Note"), database.financeNoteDao().getAllNotesOnce().map { it.title })
        assertEquals(listOf("line-active"), database.financeNoteDao().getAllLinesOnce().map { it.syncId })
    }
}
