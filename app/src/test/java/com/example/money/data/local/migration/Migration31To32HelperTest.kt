package com.example.money.data.local.migration

import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.platform.app.InstrumentationRegistry
import com.example.money.data.local.AppDatabase
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE)
class Migration31To32HelperTest {

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        AppDatabase::class.java,
        emptyList(),
        FrameworkSQLiteOpenHelperFactory(),
    )

    @Test
    fun migration31To32_matchesExportedSchemaAndKeepsCents() {
        val database = helper.createDatabase(TEST_DB, 31)
        database.execSQL(
            """
            INSERT INTO debtor (
                sync_id, name, target_amount_cents, current_amount_cents, currency, status,
                debt_type, affects_balance, note, date_given, date_due, loan_category,
                interest_rate_bps, calendar_sync_failed, phone, email
            ) VALUES (
                'debt-active', 'Ann', 10000, 4000, 'EUR', 'PARTIAL',
                'CREDITOR', 0, '', 10, 20, 'OTHER',
                250, 0, '', ''
            )
            """.trimIndent(),
        )
        database.execSQL(
            """
            INSERT INTO debt_payment (
                sync_id, debtor_id, amount_cents, currency, paid_at, affects_balance
            ) VALUES ('pay-1', 1, 4000, 'EUR', 15, 0)
            """.trimIndent(),
        )
        database.execSQL(
            """
            INSERT INTO savings_goal (
                sync_id, name, target_amount_cents, current_amount_cents, currency, updated_at
            ) VALUES ('goal-1', 'Trip', 20000, 0, 'USD', 30)
            """.trimIndent(),
        )
        database.execSQL(
            """
            INSERT INTO transfers (
                sync_id, amount_cents, date, isConfirmed, goalId, note
            ) VALUES ('transfer-1', 9000, 31, 1, 1, '')
            """.trimIndent(),
        )
        database.close()

        val migrated = helper.runMigrationsAndValidate(TEST_DB, 32, true, MIGRATION_31_32)
        migrated.query("SELECT COALESCE(SUM(delta_minor), 0) FROM debt_ledger_entries").use { cursor ->
            cursor.moveToFirst()
            assertEquals(6_000L, cursor.getLong(0))
        }
        migrated.query("SELECT COALESCE(SUM(delta_minor), 0) FROM goal_ledger_entries").use { cursor ->
            cursor.moveToFirst()
            assertEquals(9_000L, cursor.getLong(0))
        }
        migrated.query("SELECT interest_rate_bps FROM debtor").use { cursor ->
            cursor.moveToFirst()
            assertEquals(250, cursor.getInt(0))
        }
    }

    private companion object {
        const val TEST_DB = "migration-31-32"
    }
}
