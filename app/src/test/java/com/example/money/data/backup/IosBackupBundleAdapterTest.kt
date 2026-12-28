package com.example.money.data.backup

import android.content.Context
import androidx.room.Room
import com.example.money.data.backup.readable.ReadableBackupCodec
import com.example.money.data.datastore.MoneyPreferencesStore
import com.example.money.data.local.AppDatabase
import java.time.Instant
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE)
class IosBackupBundleAdapterTest {

    private lateinit var context: Context
    private lateinit var database: AppDatabase
    private lateinit var readableCodec: ReadableBackupCodec
    private lateinit var importer: BackupImporter

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        readableCodec = ReadableBackupCodec(context)
        val prefs = MoneyPreferencesStore(context)
        val vision = VisionImageStore(context, prefs)
        importer = BackupImporter(BackupRoomApplier(database), prefs, vision)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun decodesAndRestoresIosMoneyBackupBundleJson() = runBlocking {
        val iosJson = """
            {
              "schemaVersion": 1,
              "exportedAt": "2026-12-26T10:15:30Z",
              "appVersion": "1.2.1",
              "settings": {
                "appMode": "PROFESSIONAL",
                "language": "TG",
                "appearance": "DARK",
                "defaultCurrency": "TJS",
                "hideAmounts": true,
                "remindersEnabled": true,
                "reminderHour": 11
              },
              "clients": [
                {
                  "id": "client-1",
                  "name": "Магазин Самарканд",
                  "phone": "+992900001122",
                  "company": "ООО Восток",
                  "email": "shop@example.com",
                  "note": "Постоянный клиент",
                  "creditLimitCents": 500000,
                  "createdAt": "2026-12-01T08:00:00Z"
                },
                {
                  "id": "client-deleted",
                  "name": "Удалённый клиент",
                  "createdAt": "2026-12-01T08:00:00Z",
                  "deletedAt": "2026-12-20T08:00:00Z"
                }
              ],
              "debtors": [
                {
                  "id": "debt-1",
                  "name": "Алишер",
                  "targetAmountCents": 150000,
                  "currentAmountCents": 50000,
                  "currency": "TJS",
                  "status": "ACTIVE",
                  "debtType": "CREDITOR",
                  "note": "За товар",
                  "dateGiven": "2026-12-10T09:00:00Z",
                  "dateDue": "2026-12-31T09:00:00Z",
                  "loanCategory": "BUSINESS",
                  "phone": "+992900001122",
                  "email": "",
                  "mode": "PROFESSIONAL",
                  "clientId": "client-1",
                  "paymentHistory": [
                    {
                      "id": "pay-1",
                      "debtorId": "debt-1",
                      "amountCents": 50000,
                      "currency": "TJS",
                      "paidAt": "2026-12-15T14:30:00Z",
                      "note": "Частичная оплата"
                    }
                  ],
                  "advances": [
                    {
                      "id": "adv-1",
                      "debtorId": "debt-1",
                      "amountCents": 150000,
                      "currency": "TJS",
                      "givenAt": "2026-12-10T09:00:00Z",
                      "note": "Первая отгрузка"
                    }
                  ]
                },
                {
                  "id": "debt-deleted",
                  "name": "В корзине",
                  "targetAmountCents": 20000,
                  "currentAmountCents": 0,
                  "currency": "TJS",
                  "status": "ACTIVE",
                  "debtType": "DEBTOR",
                  "dateGiven": "2026-12-10T09:00:00Z",
                  "dateDue": "2026-12-20T09:00:00Z",
                  "deletedAt": "2026-12-21T10:00:00Z"
                }
              ],
              "goals": [
                {
                  "id": "goal-1",
                  "name": "Новая машина",
                  "targetAmountCents": 10000000,
                  "currentAmountCents": 2500000,
                  "currency": "USD",
                  "updatedAt": "2026-12-25T12:00:00Z",
                  "deadline": "2027-06-01T00:00:00Z",
                  "kind": "MONEY",
                  "mode": "PERSONAL",
                  "contributions": [
                    {
                      "id": "contrib-1",
                      "amountCents": 500000,
                      "date": "2026-12-22T12:00:00Z",
                      "note": "Бонус декабря"
                    }
                  ]
                },
                {
                  "id": "goal-deleted",
                  "name": "Удалённая цель",
                  "targetAmountCents": 10000,
                  "currentAmountCents": 0,
                  "currency": "TJS",
                  "updatedAt": "2026-12-25T12:00:00Z",
                  "deletedAt": "2026-12-25T13:00:00Z"
                }
              ],
              "notes": [
                {
                  "id": "note-1",
                  "title": "Список закупок",
                  "kind": "FINANCIAL",
                  "body": "На неделю",
                  "lines": [
                    {
                      "id": "line-1",
                      "label": "Мука",
                      "amountCents": 12000,
                      "sortOrder": 0
                    }
                  ],
                  "currency": "TJS",
                  "mark": "OWED",
                  "pinned": true,
                  "archived": false,
                  "mode": "PROFESSIONAL",
                  "createdAt": "2026-12-20T09:00:00Z",
                  "updatedAt": "2026-12-25T09:00:00Z"
                },
                {
                  "id": "note-deleted",
                  "title": "Старая заметка",
                  "kind": "TEXT",
                  "body": "",
                  "createdAt": "2026-12-01T09:00:00Z",
                  "updatedAt": "2026-12-02T09:00:00Z",
                  "deletedAt": "2026-12-03T09:00:00Z"
                }
              ]
            }
        """.trimIndent()

        val bytes = iosJson.toByteArray(Charsets.UTF_8)
        val bundle = readableCodec.decode(bytes, "daftar-ios-backup.json")

        assertEquals(Instant.parse("2026-12-26T10:15:30Z").toEpochMilli(), bundle.manifest.createdAtEpochMillis)
        assertEquals("TG", bundle.preferences.appLanguage)
        assertEquals("TJS", bundle.preferences.currencyRegion)
        assertEquals(1, bundle.clients.size)
        assertEquals(1, bundle.debtors.size)
        assertEquals(1, bundle.debtPayments.size)
        assertEquals(1, bundle.debtAdvances.size)
        assertEquals(1, bundle.goals.size)
        assertEquals(1, bundle.notes.size)
        assertEquals(1, bundle.noteLines.size)

        // Restore through Android atomic rollback importer into Room
        importer.importBundle(bundle)

        val restoredClient = database.clientDao().getAllOnce().single()
        assertEquals("Магазин Самарканд", restoredClient.name)
        assertEquals(500000L, restoredClient.creditLimitCents)

        val restoredDebtor = database.debtorDao().getAllDebtorsOnce().single()
        assertEquals("Алишер", restoredDebtor.name)
        assertEquals(150000L, restoredDebtor.targetAmountCents)
        assertEquals(50000L, restoredDebtor.currentAmountCents)
        assertEquals(restoredClient.id, restoredDebtor.clientId)
        assertEquals(Instant.parse("2026-12-10T09:00:00Z").toEpochMilli(), restoredDebtor.dateGiven)

        val restoredPayment = database.debtPaymentDao().getAllPaymentsOnce().single()
        assertEquals(restoredDebtor.id, restoredPayment.debtorId)
        assertEquals(50000L, restoredPayment.amountCents)

        val restoredAdvance = database.debtAdvanceDao().getAllOnce().single()
        assertEquals(restoredDebtor.id, restoredAdvance.debtorId)
        assertEquals(150000L, restoredAdvance.amountCents)

        val restoredGoal = database.savingsGoalDao().getAllGoalsOnce().single()
        assertEquals("Новая машина", restoredGoal.name)
        assertEquals("USD", restoredGoal.currency)
        assertNotNull(restoredGoal.deadlineMillis)

        val restoredNote = database.financeNoteDao().getAllNotesOnce().single()
        assertEquals("Список закупок", restoredNote.title)
        assertTrue(restoredNote.pinned)
        val restoredLine = database.financeNoteDao().getAllLinesOnce().single()
        assertEquals(restoredNote.id, restoredLine.noteId)
        assertEquals(12000L, restoredLine.amountCents)

        val restoredTransfers = database.transferDao().getAllOnce()
        assertEquals(2, restoredTransfers.size)
        val goalContrib = restoredTransfers.single { it.goalId == restoredGoal.id }
        assertEquals(500000L, goalContrib.amountCents)
        assertEquals("Бонус декабря", goalContrib.note)
        val payNote = restoredTransfers.single { it.debtPaymentId == restoredPayment.id }
        assertEquals("Частичная оплата", payNote.note)
    }

    @Test
    fun settledIosDebtMapsToCompletedAndFullRestoreOverwritesHigherLocalClock() = runBlocking {
        val iosJson = """
            {
              "schemaVersion": 1,
              "exportedAt": "2026-12-26T10:15:30Z",
              "appVersion": "1.2.2",
              "clients": [
                { "id": "client-b", "name": "Beta", "createdAt": "2026-12-01T08:00:00Z" },
                { "id": "client-a", "name": "Alpha", "createdAt": "2026-12-01T08:00:00Z" }
              ],
              "debtors": [
                {
                  "id": "debt-settled",
                  "name": "Старое имя из бэкапа",
                  "targetAmountCents": 100000,
                  "currentAmountCents": 100000,
                  "currency": "TJS",
                  "status": "SETTLED",
                  "debtType": "CREDITOR",
                  "dateGiven": "2026-12-10T09:00:00Z",
                  "dateDue": "2026-12-20T09:00:00Z",
                  "loanCategory": "BANK",
                  "mode": "PROFESSIONAL",
                  "clientId": "client-a"
                }
              ],
              "goals": [
                {
                  "id": "goal-restore",
                  "name": "Цель из бэкапа",
                  "targetAmountCents": 50000,
                  "currentAmountCents": 10000,
                  "currency": "TJS",
                  "updatedAt": "2026-12-20T09:00:00Z",
                  "mode": "PERSONAL"
                }
              ]
            }
        """.trimIndent()

        val codec = BackupBundleCodec()
        val bundle = IosBackupBundleAdapter.decode(iosJson.toByteArray(Charsets.UTF_8), codec)
        assertEquals("COMPLETED", bundle.debtors.single().status)
        assertEquals("CREDIT_CARD", bundle.debtors.single().loanCategory)
        // Canonicalization must sort clients deterministically by syncId
        assertEquals(listOf("client-a", "client-b"), bundle.clients.map { it.syncId })
        val reversedHash = codec.canonicalize(bundle.copy(clients = bundle.clients.reversed())).manifest.contentSha256
        assertEquals(bundle.manifest.contentSha256, reversedHash)

        // Seed local DB with newer logicalClock records (simulating corrupted local state)
        importer.importBundle(bundle)
        val localDebtor = database.debtorDao().getAllDebtorsOnce().single()
        database.debtorDao().update(
            localDebtor.copy(name = "Испорчено локально", logicalClock = 999L, status = "ACTIVE"),
        )
        val localGoal = database.savingsGoalDao().getAllGoalsOnce().single()
        database.savingsGoalDao().update(
            localGoal.copy(name = "Испорченная цель", logicalClock = 999L),
        )

        // Explicit full restore MUST overwrite local records even though local logicalClock is higher
        importer.importBundle(bundle)
        val afterDebtor = database.debtorDao().getAllDebtorsOnce().single()
        assertEquals("Старое имя из бэкапа", afterDebtor.name)
        assertEquals("COMPLETED", afterDebtor.status)
        val afterGoal = database.savingsGoalDao().getAllGoalsOnce().single()
        assertEquals("Цель из бэкапа", afterGoal.name)
    }
}
