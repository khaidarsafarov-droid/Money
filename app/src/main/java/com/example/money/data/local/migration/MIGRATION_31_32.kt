package com.example.money.data.local.migration

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import java.util.UUID

/**
 * Adds per-row currency, soft-delete, staged-delete, and logical-clock columns,
 * plus append-only ledgers whose minor-unit sum matches the balance.
 * Migrations 1..31 and their exported schemas are unchanged.
 *
 * Boolean flags are stored as INTEGER 0/1. Ledger rows reject a zero delta.
 */
val MIGRATION_31_32 = object : Migration(31, 32) {
    override fun migrate(db: SupportSQLiteDatabase) {
        addColumns(db, "debtor")
        addColumns(db, "savings_goal")
        db.execSQL(
            """
            UPDATE `debtor`
            SET `currency_code` = CASE
                WHEN length(trim(`currency`)) = 3 THEN upper(trim(`currency`))
                ELSE 'USD'
            END
            """.trimIndent(),
        )
        db.execSQL(
            """
            UPDATE `savings_goal`
            SET `currency_code` = CASE
                WHEN length(trim(`currency`)) = 3 THEN upper(trim(`currency`))
                ELSE 'USD'
            END
            """.trimIndent(),
        )
        db.execSQL("UPDATE `debtor` SET `updated_at_utc` = `date_given` WHERE `updated_at_utc` = 0")
        db.execSQL("UPDATE `savings_goal` SET `updated_at_utc` = `updated_at` WHERE `updated_at_utc` = 0")
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `debt_ledger_entries` (
                `id` TEXT NOT NULL,
                `debt_id` INTEGER NOT NULL,
                `op` TEXT NOT NULL,
                `delta_minor` INTEGER NOT NULL CHECK (`delta_minor` != 0),
                `currency_code` TEXT NOT NULL,
                `created_at_utc` INTEGER NOT NULL,
                `client_seq` INTEGER NOT NULL,
                `logical_clock` INTEGER NOT NULL,
                PRIMARY KEY(`id`),
                FOREIGN KEY(`debt_id`) REFERENCES `debtor`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `goal_ledger_entries` (
                `id` TEXT NOT NULL,
                `goal_id` INTEGER NOT NULL,
                `op` TEXT NOT NULL,
                `delta_minor` INTEGER NOT NULL CHECK (`delta_minor` != 0),
                `currency_code` TEXT NOT NULL,
                `created_at_utc` INTEGER NOT NULL,
                `client_seq` INTEGER NOT NULL,
                `logical_clock` INTEGER NOT NULL,
                PRIMARY KEY(`id`),
                FOREIGN KEY(`goal_id`) REFERENCES `savings_goal`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE INDEX IF NOT EXISTS `index_debt_ledger_entries_debt_id_created_at_utc`
            ON `debt_ledger_entries` (`debt_id`, `created_at_utc`)
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE INDEX IF NOT EXISTS `index_goal_ledger_entries_goal_id_created_at_utc`
            ON `goal_ledger_entries` (`goal_id`, `created_at_utc`)
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `sync_tombstones` (
                `entity_type` TEXT NOT NULL,
                `entity_id` TEXT NOT NULL,
                `deleted_at_utc` INTEGER NOT NULL,
                `logical_clock` INTEGER NOT NULL,
                `origin_device_id` TEXT NOT NULL,
                PRIMARY KEY(`entity_type`, `entity_id`)
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE INDEX IF NOT EXISTS `index_sync_tombstones_logical_clock`
            ON `sync_tombstones` (`logical_clock`)
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE INDEX IF NOT EXISTS `index_debtor_is_deleted_is_staged_delete_currency_code`
            ON `debtor` (`is_deleted`, `is_staged_delete`, `currency_code`)
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE INDEX IF NOT EXISTS `index_debtor_is_deleted_deleted_at_utc`
            ON `debtor` (`is_deleted`, `deleted_at_utc`)
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE INDEX IF NOT EXISTS `index_savings_goal_is_deleted_is_staged_delete_currency_code`
            ON `savings_goal` (`is_deleted`, `is_staged_delete`, `currency_code`)
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE INDEX IF NOT EXISTS `index_savings_goal_is_deleted_deleted_at_utc`
            ON `savings_goal` (`is_deleted`, `deleted_at_utc`)
            """.trimIndent(),
        )
        backfillDebts(db)
        backfillGoals(db)
    }

    private fun addColumns(db: SupportSQLiteDatabase, table: String) {
        db.execSQL("ALTER TABLE `$table` ADD COLUMN `currency_code` TEXT NOT NULL DEFAULT 'USD'")
        db.execSQL(
            "ALTER TABLE `$table` ADD COLUMN `is_deleted` INTEGER NOT NULL DEFAULT 0 CHECK (`is_deleted` IN (0, 1))",
        )
        db.execSQL("ALTER TABLE `$table` ADD COLUMN `deleted_at_utc` INTEGER")
        db.execSQL(
            "ALTER TABLE `$table` ADD COLUMN `is_staged_delete` INTEGER NOT NULL DEFAULT 0 CHECK (`is_staged_delete` IN (0, 1))",
        )
        db.execSQL("ALTER TABLE `$table` ADD COLUMN `staged_until_utc` INTEGER")
        db.execSQL("ALTER TABLE `$table` ADD COLUMN `logical_clock` INTEGER NOT NULL DEFAULT 1")
        db.execSQL("ALTER TABLE `$table` ADD COLUMN `updated_at_utc` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE `$table` ADD COLUMN `origin_device_id` TEXT NOT NULL DEFAULT ''")
    }

    private fun backfillDebts(db: SupportSQLiteDatabase) {
        db.query("SELECT `id`, `target_amount_cents`, `current_amount_cents`, `currency_code`, `date_given` FROM `debtor`")
            .use { cursor ->
                while (cursor.moveToNext()) {
                    val id = cursor.getLong(0)
                    val target = cursor.getLong(1)
                    val current = cursor.getLong(2)
                    val currency = cursor.getString(3)
                    val createdAt = cursor.getLong(4)
                    var seq = 1L
                    var sum = 0L
                    if (target != 0L) {
                        insertDebtEntry(db, id, "INITIAL", target, currency, createdAt, seq)
                        sum += target
                        seq += 1
                    }
                    db.query(
                        "SELECT `amount_cents`, `paid_at` FROM `debt_payment` WHERE `debtor_id` = ? ORDER BY `paid_at`, `id`",
                        arrayOf(id),
                    ).use { payments ->
                        while (payments.moveToNext()) {
                            val amount = payments.getLong(0)
                            if (amount == 0L) continue
                            val paidAt = payments.getLong(1)
                            insertDebtEntry(db, id, "PAYMENT", -amount, currency, paidAt, seq)
                            sum -= amount
                            seq += 1
                        }
                    }
                    val remaining = maxOf(target - current, 0L)
                    val adjustment = remaining - sum
                    if (adjustment != 0L) {
                        insertDebtEntry(db, id, "ADJUSTMENT", adjustment, currency, createdAt, seq)
                    }
                }
            }
    }

    private fun backfillGoals(db: SupportSQLiteDatabase) {
        db.query("SELECT `id`, `current_amount_cents`, `currency_code`, `updated_at` FROM `savings_goal`")
            .use { cursor ->
                while (cursor.moveToNext()) {
                    val id = cursor.getLong(0)
                    val stored = cursor.getLong(1)
                    val currency = cursor.getString(2)
                    val updatedAt = cursor.getLong(3)
                    val deposits = singleLong(
                        db,
                        "SELECT COALESCE(SUM(`amount_cents`), 0) FROM `transfers` WHERE `isConfirmed` = 1 AND `goalId` = ?",
                        id,
                    )
                    val withdrawals = singleLong(
                        db,
                        "SELECT COALESCE(SUM(`amount_cents`), 0) FROM `expenses` WHERE `isConfirmed` = 1 AND `goalId` = ?",
                        id,
                    )
                    var seq = 1L
                    var sum = 0L
                    if (deposits != 0L) {
                        insertGoalEntry(db, id, "GOAL_DEPOSIT", deposits, currency, updatedAt, seq)
                        sum += deposits
                        seq += 1
                    }
                    if (withdrawals != 0L) {
                        insertGoalEntry(db, id, "GOAL_WITHDRAW", -withdrawals, currency, updatedAt, seq)
                        sum -= withdrawals
                        seq += 1
                    }
                    val balance = if (deposits == 0L && withdrawals == 0L) {
                        maxOf(stored, 0L)
                    } else {
                        maxOf(sum, 0L)
                    }
                    if (deposits == 0L && withdrawals == 0L && balance != 0L) {
                        insertGoalEntry(db, id, "INITIAL", balance, currency, updatedAt, seq)
                        sum = balance
                    }
                    val adjustment = balance - sum
                    if (adjustment != 0L) {
                        insertGoalEntry(db, id, "ADJUSTMENT", adjustment, currency, updatedAt, seq)
                    }
                }
            }
    }

    private fun insertDebtEntry(
        db: SupportSQLiteDatabase,
        debtId: Long,
        op: String,
        delta: Long,
        currency: String,
        createdAt: Long,
        seq: Long,
    ) {
        db.execSQL(
            """
            INSERT INTO `debt_ledger_entries`
            (`id`, `debt_id`, `op`, `delta_minor`, `currency_code`, `created_at_utc`, `client_seq`, `logical_clock`)
            VALUES (?, ?, ?, ?, ?, ?, ?, 1)
            """.trimIndent(),
            arrayOf<Any>(UUID.randomUUID().toString(), debtId, op, delta, currency, createdAt, seq),
        )
    }

    private fun insertGoalEntry(
        db: SupportSQLiteDatabase,
        goalId: Long,
        op: String,
        delta: Long,
        currency: String,
        createdAt: Long,
        seq: Long,
    ) {
        db.execSQL(
            """
            INSERT INTO `goal_ledger_entries`
            (`id`, `goal_id`, `op`, `delta_minor`, `currency_code`, `created_at_utc`, `client_seq`, `logical_clock`)
            VALUES (?, ?, ?, ?, ?, ?, ?, 1)
            """.trimIndent(),
            arrayOf<Any>(UUID.randomUUID().toString(), goalId, op, delta, currency, createdAt, seq),
        )
    }

    private fun singleLong(db: SupportSQLiteDatabase, sql: String, id: Long): Long =
        db.query(sql, arrayOf(id)).use { cursor ->
            if (!cursor.moveToFirst()) 0L else cursor.getLong(0)
        }
}
