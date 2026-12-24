package com.example.money.data.trash

import android.content.Context
import androidx.room.Room
import com.example.money.data.local.AppDatabase
import com.example.money.data.local.entity.DebtorEntity
import com.example.money.data.repository.DebtorRepositoryImpl
import com.example.money.data.repository.GoalRepositoryImpl
import com.example.money.data.sync.SyncQueueRecorder
import com.example.money.settings.AppMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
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
class TrashModeFilterTest {

    private lateinit var context: Context
    private lateinit var database: AppDatabase
    private lateinit var mode: MutableStateFlow<AppMode>
    private lateinit var trash: TrashStore

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        mode = MutableStateFlow(AppMode.PERSONAL)
        val recorder = SyncQueueRecorder(
            syncQueueDao = database.syncQueueDao(),
            syncTombstoneDao = database.syncTombstoneDao(),
            debtorDao = database.debtorDao(),
            debtPaymentDao = database.debtPaymentDao(),
        )
        val debts = DebtorRepositoryImpl(
            database = database,
            debtorDao = database.debtorDao(),
            debtPaymentDao = database.debtPaymentDao(),
            transferDao = database.transferDao(),
            expenseDao = database.expenseDao(),
            syncQueueRecorder = recorder,
            appMode = mode,
        )
        val goals = GoalRepositoryImpl(
            database = database,
            savingsGoalDao = database.savingsGoalDao(),
            transferDao = database.transferDao(),
            expenseDao = database.expenseDao(),
            goalActionDao = database.goalActionDao(),
            syncQueueRecorder = recorder,
            appMode = mode,
        )
        trash = TrashStore(
            debtorDao = database.debtorDao(),
            goalDao = database.savingsGoalDao(),
            debtorRepository = debts,
            goalRepository = goals,
            appMode = mode,
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun trashShowsOnlyDebtsFromTheActiveMode() = runBlocking {
        val personalId = database.debtorDao().insert(
            DebtorEntity(
                name = "Личный",
                targetAmountCents = 1_000L,
                dateGiven = 1L,
                dateDue = 2L,
                mode = AppMode.PERSONAL.name,
            ),
        )
        val businessId = database.debtorDao().insert(
            DebtorEntity(
                name = "Клиент",
                targetAmountCents = 2_000L,
                dateGiven = 1L,
                dateDue = 2L,
                mode = AppMode.PROFESSIONAL.name,
            ),
        )
        database.debtorDao().softDelete(personalId, 10L)
        database.debtorDao().softDelete(businessId, 11L)

        assertEquals(listOf("Личный"), trash.observe().first().map { it.title })

        mode.value = AppMode.PROFESSIONAL
        assertEquals(listOf("Клиент"), trash.observe().first().map { it.title })
        assertEquals(listOf("Клиент"), trash.items().map { it.title })
    }
}
