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
class Migration33To34HelperTest {

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        AppDatabase::class.java,
        emptyList(),
        FrameworkSQLiteOpenHelperFactory(),
    )

    @Test
    fun migration33To34_addsNullableCreditLimitAndKeepsClients() {
        val database = helper.createDatabase(TEST_DB, 33)
        database.execSQL(
            """
            INSERT INTO client (
                sync_id, name, phone, company, email, last_meeting_at, note,
                created_at, sync_updated_at, deleted, mode
            ) VALUES ('c1', 'Karim', '', '', NULL, NULL, '', 1, 1, 0, 'PROFESSIONAL')
            """.trimIndent(),
        )
        database.close()

        val migrated = helper.runMigrationsAndValidate(TEST_DB, 34, true, MIGRATION_33_34)
        migrated.query("SELECT name, credit_limit_cents FROM client WHERE sync_id = 'c1'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("Karim", cursor.getString(0))
            assertTrue(cursor.isNull(1))
        }
        migrated.execSQL("UPDATE client SET credit_limit_cents = 150000 WHERE sync_id = 'c1'")
        migrated.query("SELECT credit_limit_cents FROM client WHERE sync_id = 'c1'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(150_000L, cursor.getLong(0))
        }
    }

    private companion object {
        const val TEST_DB = "migration-33-34"
    }
}
