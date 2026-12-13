package com.example.money.data.local.migration

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import java.util.UUID
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE)
class Migration31To32Test {

    @Test
    fun migration31To32_keepsEveryCentAndInterestRate() {
        val context: Context = RuntimeEnvironment.getApplication()
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name("migration-${UUID.randomUUID()}.db")
                .callback(
                    object : SupportSQLiteOpenHelper.Callback(31) {
                        override fun onCreate(db: SupportSQLiteDatabase) = Unit
                        override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                    },
                )
                .build(),
        )
        try {
            val database = helper.writableDatabase
            database.execSQL(
                """
                CREATE TABLE `debtor` (
                    `id` INTEGER PRIMARY KEY NOT NULL,
                    `target_amount_cents` INTEGER NOT NULL,
                    `current_amount_cents` INTEGER NOT NULL,
                    `currency` TEXT NOT NULL,
                    `date_given` INTEGER NOT NULL,
                    `interest_rate_bps` INTEGER NOT NULL
                )
                """.trimIndent(),
            )
            database.execSQL(
                """
                CREATE TABLE `debt_payment` (
                    `id` INTEGER PRIMARY KEY NOT NULL,
                    `debtor_id` INTEGER NOT NULL,
                    `amount_cents` INTEGER NOT NULL,
                    `paid_at` INTEGER NOT NULL
                )
                """.trimIndent(),
            )
            database.execSQL(
                """
                CREATE TABLE `savings_goal` (
                    `id` INTEGER PRIMARY KEY NOT NULL,
                    `current_amount_cents` INTEGER NOT NULL,
                    `currency` TEXT NOT NULL,
                    `updated_at` INTEGER NOT NULL
                )
                """.trimIndent(),
            )
            database.execSQL(
                """
                CREATE TABLE `transfers` (
                    `id` INTEGER PRIMARY KEY NOT NULL,
                    `amount_cents` INTEGER NOT NULL,
                    `isConfirmed` INTEGER NOT NULL,
                    `goalId` INTEGER
                )
                """.trimIndent(),
            )
            database.execSQL(
                """
                CREATE TABLE `expenses` (
                    `id` INTEGER PRIMARY KEY NOT NULL,
                    `amount_cents` INTEGER NOT NULL,
                    `isConfirmed` INTEGER NOT NULL,
                    `goalId` INTEGER
                )
                """.trimIndent(),
            )
            database.execSQL(
                "INSERT INTO `debtor` (id, target_amount_cents, current_amount_cents, currency, date_given, interest_rate_bps) VALUES (1, 10000, 2500, 'EUR', 10, 1250)",
            )
            database.execSQL(
                "INSERT INTO `debt_payment` (id, debtor_id, amount_cents, paid_at) VALUES (1, 1, 2500, 20)",
            )
            database.execSQL(
                "INSERT INTO `debtor` (id, target_amount_cents, current_amount_cents, currency, date_given, interest_rate_bps) VALUES (2, 5000, 5000, 'usd', 11, 0)",
            )
            database.execSQL(
                "INSERT INTO `savings_goal` (id, current_amount_cents, currency, updated_at) VALUES (3, 0, 'UZS', 30)",
            )
            database.execSQL(
                "INSERT INTO `transfers` (id, amount_cents, isConfirmed, goalId) VALUES (1, 8000, 1, 3)",
            )
            database.execSQL(
                "INSERT INTO `expenses` (id, amount_cents, isConfirmed, goalId) VALUES (1, 1500, 1, 3)",
            )

            MIGRATION_31_32.migrate(database)

            assertEquals(1250, singleLong(database, "SELECT interest_rate_bps FROM debtor WHERE id = 1"))
            assertEquals("EUR", singleString(database, "SELECT currency_code FROM debtor WHERE id = 1"))
            assertEquals("USD", singleString(database, "SELECT currency_code FROM debtor WHERE id = 2"))
            assertEquals(7_500L, sum(database, "SELECT COALESCE(SUM(delta_minor), 0) FROM debt_ledger_entries WHERE debt_id = 1"))
            assertEquals(0L, sum(database, "SELECT COALESCE(SUM(delta_minor), 0) FROM debt_ledger_entries WHERE debt_id = 2"))
            assertEquals(6_500L, sum(database, "SELECT COALESCE(SUM(delta_minor), 0) FROM goal_ledger_entries WHERE goal_id = 3"))
            assertEquals(0L, singleLong(database, "SELECT COUNT(*) FROM debt_ledger_entries WHERE delta_minor = 0"))
            assertEquals(0L, singleLong(database, "SELECT COUNT(*) FROM goal_ledger_entries WHERE delta_minor = 0"))
        } finally {
            helper.close()
        }
    }

    private fun singleLong(database: SupportSQLiteDatabase, sql: String): Long =
        database.query(sql).use { cursor ->
            cursor.moveToFirst()
            cursor.getLong(0)
        }

    private fun singleString(database: SupportSQLiteDatabase, sql: String): String =
        database.query(sql).use { cursor ->
            cursor.moveToFirst()
            cursor.getString(0)
        }

    private fun sum(database: SupportSQLiteDatabase, sql: String): Long = singleLong(database, sql)
}
