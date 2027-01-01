package com.jayanth.jmoney.wear.data.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        TransactionEntity::class,
        CategoryEntity::class,
        PayeeEntity::class,
        QuickTransactionEntity::class,
        BudgetEntity::class,
        GoalEntity::class,
        GoalContributionEntity::class,
        TransactionGroupEntity::class
    ],
    version = 2,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun transactionDao(): TransactionDao
    abstract fun categoryDao(): CategoryDao
    abstract fun payeeDao(): PayeeDao
    abstract fun quickTransactionDao(): QuickTransactionDao
    abstract fun budgetDao(): BudgetDao
    abstract fun goalDao(): GoalDao
    abstract fun goalContributionDao(): GoalContributionDao
    abstract fun groupDao(): TransactionGroupDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE goals ADD COLUMN target_date TEXT")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS goal_contributions (
                        id TEXT NOT NULL PRIMARY KEY,
                        goal_id TEXT NOT NULL,
                        user_id TEXT NOT NULL,
                        amount REAL NOT NULL,
                        note TEXT,
                        date TEXT NOT NULL,
                        created_at TEXT,
                        sync_status INTEGER NOT NULL DEFAULT 1,
                        deleted INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS idx_goal_contrib_goal_user ON goal_contributions(goal_id, user_id, deleted, date)"
                )
            }
        }
    }
}
