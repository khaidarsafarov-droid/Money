package com.example.money.data.local.migration

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Drops the RESTRICT foreign keys on the ledgers so a purged debt or goal
 * can be removed while its entries stay as an audit trail.
 * Migrations 1..32 are unchanged.
 */
val MIGRATION_32_33 = object : Migration(32, 33) {
    override fun migrate(db: SupportSQLiteDatabase) {
        rebuild(
            db,
            table = "debt_ledger_entries",
            columns = "id, debt_id, op, delta_minor, currency_code, created_at_utc, client_seq, logical_clock",
            createSql = """
                CREATE TABLE IF NOT EXISTS `debt_ledger_entries_new` (
                    `id` TEXT NOT NULL,
                    `debt_id` INTEGER NOT NULL,
                    `op` TEXT NOT NULL,
                    `delta_minor` INTEGER NOT NULL,
                    `currency_code` TEXT NOT NULL,
                    `created_at_utc` INTEGER NOT NULL,
                    `client_seq` INTEGER NOT NULL,
                    `logical_clock` INTEGER NOT NULL,
                    PRIMARY KEY(`id`)
                )
            """.trimIndent(),
            indexSql = """
                CREATE INDEX IF NOT EXISTS `index_debt_ledger_entries_debt_id_created_at_utc`
                ON `debt_ledger_entries` (`debt_id`, `created_at_utc`)
            """.trimIndent(),
        )
        rebuild(
            db,
            table = "goal_ledger_entries",
            columns = "id, goal_id, op, delta_minor, currency_code, created_at_utc, client_seq, logical_clock",
            createSql = """
                CREATE TABLE IF NOT EXISTS `goal_ledger_entries_new` (
                    `id` TEXT NOT NULL,
                    `goal_id` INTEGER NOT NULL,
                    `op` TEXT NOT NULL,
                    `delta_minor` INTEGER NOT NULL,
                    `currency_code` TEXT NOT NULL,
                    `created_at_utc` INTEGER NOT NULL,
                    `client_seq` INTEGER NOT NULL,
                    `logical_clock` INTEGER NOT NULL,
                    PRIMARY KEY(`id`)
                )
            """.trimIndent(),
            indexSql = """
                CREATE INDEX IF NOT EXISTS `index_goal_ledger_entries_goal_id_created_at_utc`
                ON `goal_ledger_entries` (`goal_id`, `created_at_utc`)
            """.trimIndent(),
        )
    }

    private fun rebuild(
        db: SupportSQLiteDatabase,
        table: String,
        columns: String,
        createSql: String,
        indexSql: String,
    ) {
        db.execSQL(createSql)
        db.execSQL("INSERT INTO `${table}_new` ($columns) SELECT $columns FROM `$table`")
        db.execSQL("DROP TABLE `$table`")
        db.execSQL("ALTER TABLE `${table}_new` RENAME TO `$table`")
        db.execSQL(indexSql)
    }
}
