package com.example.money.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory
import com.example.money.data.local.dao.ClientDao
import com.example.money.data.local.dao.DebtAdvanceDao
import com.example.money.data.local.dao.FinanceNoteDao
import com.example.money.data.local.dao.GoalActionDao
import com.example.money.data.local.dao.DebtorDao
import com.example.money.data.local.dao.DebtPaymentDao
import com.example.money.data.local.dao.LedgerDao
import com.example.money.data.local.dao.LuckDiaryDao
import com.example.money.data.local.dao.ExpenseDao
import com.example.money.data.local.dao.SavingsGoalDao
import com.example.money.data.local.dao.SyncQueueDao
import com.example.money.data.local.dao.SyncTombstoneDao
import com.example.money.data.local.dao.TransferDao
import com.example.money.data.local.entity.ClientEntity
import com.example.money.data.local.entity.DebtAdvanceEntity
import com.example.money.data.local.entity.DebtLedgerEntryEntity
import com.example.money.data.local.entity.FinanceNoteEntity
import com.example.money.data.local.entity.FinanceNoteLineEntity
import com.example.money.data.local.entity.GoalActionEntity
import com.example.money.data.local.entity.GoalLedgerEntryEntity
import com.example.money.data.local.entity.DebtorEntity
import com.example.money.data.local.entity.DebtPaymentEntity
import com.example.money.data.local.entity.LuckDiaryEntryEntity
import com.example.money.data.local.entity.ExpenseEntity
import com.example.money.data.local.entity.SavingsGoalEntity
import com.example.money.data.local.entity.SyncQueueEntity
import com.example.money.data.local.entity.SyncTombstoneEntity
import com.example.money.data.local.entity.SyncTombstoneRecordEntity
import com.example.money.data.local.entity.TransferEntity
import com.example.money.data.local.migration.MIGRATION_1_2
import com.example.money.data.local.migration.MIGRATION_2_3
import com.example.money.data.local.migration.MIGRATION_3_4
import com.example.money.data.local.migration.MIGRATION_4_5
import com.example.money.data.local.migration.MIGRATION_5_6
import com.example.money.data.local.migration.MIGRATION_6_7
import com.example.money.data.local.migration.MIGRATION_7_8
import com.example.money.data.local.migration.MIGRATION_8_9
import com.example.money.data.local.migration.MIGRATION_9_10
import com.example.money.data.local.migration.MIGRATION_10_11
import com.example.money.data.local.migration.MIGRATION_11_12
import com.example.money.data.local.migration.MIGRATION_12_13
import com.example.money.data.local.migration.MIGRATION_13_14
import com.example.money.data.local.migration.MIGRATION_14_15
import com.example.money.data.local.migration.MIGRATION_15_16
import com.example.money.data.local.migration.MIGRATION_16_17
import com.example.money.data.local.migration.MIGRATION_17_18
import com.example.money.data.local.migration.MIGRATION_18_19
import com.example.money.data.local.migration.MIGRATION_19_20
import com.example.money.data.local.migration.MIGRATION_20_21
import com.example.money.data.local.migration.MIGRATION_21_22
import com.example.money.data.local.migration.MIGRATION_22_23
import com.example.money.data.local.migration.MIGRATION_23_24
import com.example.money.data.local.migration.MIGRATION_24_25
import com.example.money.data.local.migration.MIGRATION_25_26
import com.example.money.data.local.migration.MIGRATION_26_27
import com.example.money.data.local.migration.MIGRATION_27_28
import com.example.money.data.local.migration.MIGRATION_28_29
import com.example.money.data.local.migration.MIGRATION_29_30
import com.example.money.data.local.migration.MIGRATION_30_31
import com.example.money.data.local.migration.MIGRATION_31_32

@Database(
    entities = [
        ClientEntity::class,
        DebtorEntity::class,
        DebtPaymentEntity::class,
        DebtAdvanceEntity::class,
        TransferEntity::class,
        ExpenseEntity::class,
        SavingsGoalEntity::class,
        GoalActionEntity::class,
        SyncQueueEntity::class,
        SyncTombstoneEntity::class,
        LuckDiaryEntryEntity::class,
        FinanceNoteEntity::class,
        FinanceNoteLineEntity::class,
        DebtLedgerEntryEntity::class,
        GoalLedgerEntryEntity::class,
        SyncTombstoneRecordEntity::class,
    ],
    version = 32,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun luckDiaryDao(): LuckDiaryDao
    abstract fun financeNoteDao(): FinanceNoteDao

    abstract fun clientDao(): ClientDao
    abstract fun debtorDao(): DebtorDao
    abstract fun debtPaymentDao(): DebtPaymentDao
    abstract fun debtAdvanceDao(): DebtAdvanceDao
    abstract fun transferDao(): TransferDao
    abstract fun expenseDao(): ExpenseDao
    abstract fun savingsGoalDao(): SavingsGoalDao
    abstract fun goalActionDao(): GoalActionDao
    abstract fun syncQueueDao(): SyncQueueDao
    abstract fun syncTombstoneDao(): SyncTombstoneDao
    abstract fun ledgerDao(): LedgerDao

    companion object {
        private const val DATABASE_NAME = "money.db"

        @Volatile
        private var instance: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            if (System.getProperty("money.robolectric") == "true") {
                return robolectricInstance(context)
            }
            return instance ?: synchronized(this) {
                SqlCipherLibrary.load()
                val appContext = context.applicationContext
                val passphrase = DatabasePassphrase(appContext).getOrCreate()
                checkpointPlaintextWal(appContext)
                val databaseFile = appContext.getDatabasePath(DATABASE_NAME)
                SqlCipherPlaintextMigrator.migrate(databaseFile) { plainCopy, encryptedFile ->
                    SqlCipherExporter.export(plainCopy, encryptedFile, passphrase)
                }
                instance ?: Room.databaseBuilder(
                    appContext,
                    AppDatabase::class.java,
                    DATABASE_NAME,
                ).openHelperFactory(SupportOpenHelperFactory(passphrase))
                    .addMigrations(
                    MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6,
                    MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10, MIGRATION_10_11,
                    MIGRATION_11_12, MIGRATION_12_13, MIGRATION_13_14, MIGRATION_14_15,
                    MIGRATION_15_16,
                    MIGRATION_16_17,
                    MIGRATION_17_18,
                    MIGRATION_18_19,
                    MIGRATION_19_20,
                    MIGRATION_20_21,
                    MIGRATION_21_22,
                    MIGRATION_22_23,
                    MIGRATION_23_24,
                    MIGRATION_24_25,
                    MIGRATION_25_26,
                    MIGRATION_26_27,
                    MIGRATION_27_28,
                    MIGRATION_28_29,
                    MIGRATION_29_30,
                    MIGRATION_30_31,
                    MIGRATION_31_32,
                ).build().also { instance = it }
            }
        }

        /**
         * JVM screenshot tests cannot load the Android SQLCipher .so.
         * Robolectric uses an in-memory database so the real screens can render.
         */
        fun clearRobolectricInstance() {
            check(System.getProperty("money.robolectric") == "true")
            instance?.close()
            instance = null
        }

        private fun robolectricInstance(context: Context): AppDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.inMemoryDatabaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                ).allowMainThreadQueries().build().also { instance = it }
            }
        }

        private fun checkpointPlaintextWal(context: Context) {
            val databaseFile = context.getDatabasePath(DATABASE_NAME)
            if (!SqlCipherPlaintextMigrator.isPlainSqlite(databaseFile)) return
            val version = SqlCipherPlaintextMigrator.userVersion(databaseFile).coerceAtLeast(1)
            val helper = FrameworkSQLiteOpenHelperFactory().create(
                SupportSQLiteOpenHelper.Configuration.builder(context)
                    .name(DATABASE_NAME)
                    .callback(
                        object : SupportSQLiteOpenHelper.Callback(version) {
                            override fun onCreate(db: SupportSQLiteDatabase) = Unit

                            override fun onUpgrade(
                                db: SupportSQLiteDatabase,
                                oldVersion: Int,
                                newVersion: Int,
                            ) = Unit

                            override fun onOpen(db: SupportSQLiteDatabase) {
                                db.query("PRAGMA wal_checkpoint(FULL)").close()
                            }
                        },
                    )
                    .build(),
            )
            try {
                helper.writableDatabase.close()
            } finally {
                helper.close()
            }
        }
    }
}
