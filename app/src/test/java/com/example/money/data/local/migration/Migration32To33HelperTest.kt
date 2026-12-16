package com.example.money.data.local.migration

import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.platform.app.InstrumentationRegistry
import com.example.money.data.local.AppDatabase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE)
class Migration32To33HelperTest {

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        AppDatabase::class.java,
        emptyList(),
        FrameworkSQLiteOpenHelperFactory(),
    )

    @Test
    fun migration32To33_keepsLedgerRowsAfterParentCanBeRemoved() {
        val database = helper.createDatabase(TEST_DB, 32)
        database.execSQL("PRAGMA foreign_keys = OFF")
        database.execSQL(
            """
            INSERT INTO debt_ledger_entries (
                id, debt_id, op, delta_minor, currency_code, created_at_utc, client_seq, logical_clock
            ) VALUES ('entry-1', 7, 'INITIAL', 3000, 'USD', 1, 1, 1)
            """.trimIndent(),
        )
        database.execSQL(
            """
            INSERT INTO goal_ledger_entries (
                id, goal_id, op, delta_minor, currency_code, created_at_utc, client_seq, logical_clock
            ) VALUES ('goal-entry-1', 4, 'INITIAL', 8000, 'EUR', 1, 1, 1)
            """.trimIndent(),
        )
        database.close()

        val migrated = helper.runMigrationsAndValidate(TEST_DB, 33, true, MIGRATION_32_33)
        migrated.query("SELECT delta_minor FROM debt_ledger_entries WHERE id = 'entry-1'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(3_000L, cursor.getLong(0))
        }
        migrated.query("SELECT delta_minor FROM goal_ledger_entries WHERE id = 'goal-entry-1'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(8_000L, cursor.getLong(0))
        }
        migrated.execSQL("DELETE FROM debtor")
        migrated.query("SELECT COUNT(*) FROM debt_ledger_entries").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(1, cursor.getInt(0))
        }
    }

    private companion object {
        const val TEST_DB = "migration-32-33"
    }
}
