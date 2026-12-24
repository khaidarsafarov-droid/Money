package com.example.money.data.repository

import android.content.Context
import androidx.room.Room
import com.example.money.data.local.AppDatabase
import com.example.money.data.sync.SyncQueueRecorder
import com.example.money.domain.model.DebtTab
import com.example.money.domain.model.DebtType
import com.example.money.domain.model.Debtor
import com.example.money.domain.model.DebtorFilter
import com.example.money.domain.util.DebtMetricsEngine
import com.example.money.settings.AppMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE)
class AppModeDebtsTest {

    private lateinit var context: Context
    private lateinit var database: AppDatabase
    private lateinit var mode: MutableStateFlow<AppMode>
    private lateinit var debts: DebtorRepositoryImpl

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
        debts = DebtorRepositoryImpl(
            database = database,
            debtorDao = database.debtorDao(),
            debtPaymentDao = database.debtPaymentDao(),
            transferDao = database.transferDao(),
            expenseDao = database.expenseDao(),
            syncQueueRecorder = recorder,
            appMode = mode,
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun defaultModeIsPersonalAndExistingDebtsStayPersonal() = runBlocking {
        assertEquals(AppMode.PERSONAL, mode.value)
        debts.addDebtor(debt("Анна", 10_000, DebtType.CREDITOR))
        debts.addDebtor(debt("Борис", 4_000, DebtType.DEBTOR))

        val personal = debts.getAllDebtors().first()
        assertEquals(listOf("Анна", "Борис"), personal.map { it.name }.sorted())
        assertTrue(personal.all { it.mode == AppMode.PERSONAL })

        mode.value = AppMode.PROFESSIONAL
        assertTrue(debts.getAllDebtors().first().isEmpty())
        val businessMetrics = DebtMetricsEngine.computeMetrics(debts.getAllDebtors().first())
        assertEquals(0L, businessMetrics.owedToMeCents)
        assertEquals(0L, businessMetrics.iOweCents)
    }

    @Test
    fun businessDebtsStayIsolatedFromPersonalListsAndTotals() = runBlocking {
        debts.addDebtor(debt("Личный", 8_000, DebtType.CREDITOR))

        mode.value = AppMode.PROFESSIONAL
        debts.addDebtor(debt("Клиент", 15_000, DebtType.CREDITOR))
        debts.addDebtor(debt("Поставщик", 3_000, DebtType.DEBTOR))

        val business = debts.getAllDebtors().first()
        assertEquals(listOf("Клиент", "Поставщик"), business.map { it.name }.sorted())
        assertTrue(business.all { it.mode == AppMode.PROFESSIONAL })
        val businessMetrics = DebtMetricsEngine.computeMetrics(business)
        assertEquals(15_000L, businessMetrics.owedToMeCents)
        assertEquals(3_000L, businessMetrics.iOweCents)

        val searched = debts.observeFilteredDebtors(
            tab = DebtTab.OwesMe,
            filter = DebtorFilter.ALL,
            searchQuery = "Клиент",
        ).first()
        assertEquals(listOf("Клиент"), searched.map { it.name })
        assertTrue(
            debts.observeFilteredDebtors(
                tab = DebtTab.OwesMe,
                filter = DebtorFilter.ALL,
                searchQuery = "Личный",
            ).first().isEmpty(),
        )

        mode.value = AppMode.PERSONAL
        val personal = debts.getAllDebtors().first()
        assertEquals(listOf("Личный"), personal.map { it.name })
        val personalMetrics = DebtMetricsEngine.computeMetrics(personal)
        assertEquals(8_000L, personalMetrics.owedToMeCents)
        assertEquals(0L, personalMetrics.iOweCents)
    }

    @Test
    fun switchingModesUpdatesFilteredDebtsAndTotals() = runBlocking {
        debts.addDebtor(debt("Семья", 5_000, DebtType.CREDITOR))
        mode.value = AppMode.PROFESSIONAL
        debts.addDebtor(debt("Магазин", 20_000, DebtType.CREDITOR))

        mode.value = AppMode.PERSONAL
        assertEquals(listOf("Семья"), debts.getActiveDebtors().first().map { it.name })
        assertEquals(5_000L, DebtMetricsEngine.computeMetrics(debts.getAllDebtors().first()).owedToMeCents)

        mode.value = AppMode.PROFESSIONAL
        assertEquals(listOf("Магазин"), debts.getActiveDebtors().first().map { it.name })
        assertEquals(20_000L, DebtMetricsEngine.computeMetrics(debts.getAllDebtors().first()).owedToMeCents)
    }

    private fun debt(name: String, amountCents: Long, type: DebtType) = Debtor(
        name = name,
        targetAmountCents = amountCents,
        dateGiven = 1L,
        dateDue = 2L,
        debtType = type,
    )
}
