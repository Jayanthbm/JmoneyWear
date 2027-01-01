package com.jayanth.jmoney.wear.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): TransactionEntity?

    @Query("SELECT * FROM transactions WHERE user_id = :userId AND deleted = 0 ORDER BY transaction_timestamp DESC")
    fun getTransactionsFlow(userId: String): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE user_id = :userId AND deleted = 0 AND date >= :startDate AND date <= :endDate ORDER BY transaction_timestamp DESC")
    fun getTransactionsForDateRangeFlow(userId: String, startDate: String, endDate: String): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE user_id = :userId AND deleted = 0 ORDER BY transaction_timestamp DESC")
    suspend fun getTransactions(userId: String): List<TransactionEntity>

    @Query("SELECT * FROM transactions WHERE user_id = :userId AND sync_status = 1")
    suspend fun getUnsyncedTransactions(userId: String): List<TransactionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrReplace(transactions: List<TransactionEntity>)

    @Query("UPDATE transactions SET sync_status = :status WHERE id = :id")
    suspend fun updateSyncStatus(id: String, status: Int)

    @Query("UPDATE transactions SET tid = :tid, sync_status = 0 WHERE id = :id")
    suspend fun updateTidAndSyncStatus(id: String, tid: Int)

    @Transaction
    suspend fun updateTidAndSyncStatusIfUnchanged(snapshot: TransactionEntity, tid: Int) {
        if (getById(snapshot.id) == snapshot) updateTidAndSyncStatus(snapshot.id, tid)
    }

    @Transaction
    suspend fun deleteIfUnchanged(snapshot: TransactionEntity) {
        if (getById(snapshot.id) == snapshot) delete(snapshot.id)
    }

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun delete(id: String)

    @Query("UPDATE transactions SET deleted = 1, sync_status = 1 WHERE id = :id AND user_id = :userId")
    suspend fun softDelete(id: String, userId: String)

    @Query("DELETE FROM transactions WHERE user_id = :userId")
    suspend fun deleteAllForUser(userId: String)

    @Query("SELECT MAX(tid) FROM transactions WHERE user_id = :userId")
    suspend fun getMaxTid(userId: String): Int?

    @Query("SELECT SUM(CASE WHEN type = 'Income' THEN amount ELSE -amount END) FROM transactions WHERE user_id = :userId AND deleted = 0")
    fun getNetWorthFlow(userId: String): Flow<Double?>

    @Query("SELECT SUM(CASE WHEN type = 'Income' THEN amount ELSE -amount END) FROM transactions WHERE user_id = :userId AND deleted = 0")
    suspend fun getNetWorth(userId: String): Double?

    @Query("SELECT SUM(amount) FROM transactions WHERE user_id = :userId AND type = 'Expense' AND date = :todayDate AND deleted = 0")
    fun getSpentTodayFlow(userId: String, todayDate: String): Flow<Double?>

    @Query("SELECT SUM(amount) FROM transactions WHERE user_id = :userId AND type = 'Expense' AND date >= :startDate AND date <= :endDate AND deleted = 0")
    fun getMonthlyExpenseFlow(userId: String, startDate: String, endDate: String): Flow<Double?>

    @Query("SELECT SUM(amount) FROM transactions WHERE user_id = :userId AND type = 'Income' AND date >= :startDate AND date <= :endDate AND deleted = 0")
    fun getMonthlyIncomeFlow(userId: String, startDate: String, endDate: String): Flow<Double?>

    @Query("SELECT SUM(amount) FROM transactions WHERE user_id = :userId AND type = 'Expense' AND date >= :startDate AND date <= :endDate AND deleted = 0")
    suspend fun getExpenseSummary(userId: String, startDate: String, endDate: String): Double?

    @Query("SELECT SUM(amount) FROM transactions WHERE user_id = :userId AND type = 'Income' AND date >= :startDate AND date <= :endDate AND deleted = 0")
    suspend fun getIncomeSummary(userId: String, startDate: String, endDate: String): Double?

    @Query("SELECT SUM(amount) FROM transactions WHERE user_id = :userId AND type = 'Expense' AND date >= :startDate AND date <= :endDate AND category_id IN (:categoryIds) AND deleted = 0")
    suspend fun getBudgetSpending(userId: String, categoryIds: List<String>, startDate: String, endDate: String): Double?
}

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): CategoryEntity?

    @Query("SELECT * FROM categories WHERE user_id = :userId ORDER BY priority, name")
    fun getCategoriesFlow(userId: String): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories WHERE user_id = :userId ORDER BY priority, name")
    suspend fun getCategories(userId: String): List<CategoryEntity>

    @Query("SELECT * FROM categories WHERE user_id = :userId AND sync_status = 1")
    suspend fun getUnsyncedCategories(userId: String): List<CategoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrReplace(categories: List<CategoryEntity>)

    @Query("UPDATE categories SET sync_status = :status WHERE id = :id")
    suspend fun updateSyncStatus(id: String, status: Int)

    @Transaction
    suspend fun acknowledgeIfUnchanged(snapshot: CategoryEntity) {
        if (getById(snapshot.id) == snapshot) updateSyncStatus(snapshot.id, 0)
    }

    @Query("DELETE FROM categories WHERE user_id = :userId")
    suspend fun deleteAllForUser(userId: String)
}

@Dao
interface PayeeDao {
    @Query("SELECT * FROM payees WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): PayeeEntity?

    @Query("SELECT * FROM payees WHERE user_id = :userId ORDER BY priority, name")
    fun getPayeesFlow(userId: String): Flow<List<PayeeEntity>>

    @Query("SELECT * FROM payees WHERE user_id = :userId ORDER BY priority, name")
    suspend fun getPayees(userId: String): List<PayeeEntity>

    @Query("SELECT * FROM payees WHERE user_id = :userId AND sync_status = 1")
    suspend fun getUnsyncedPayees(userId: String): List<PayeeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrReplace(payees: List<PayeeEntity>)

    @Query("UPDATE payees SET sync_status = :status WHERE id = :id")
    suspend fun updateSyncStatus(id: String, status: Int)

    @Transaction
    suspend fun acknowledgeIfUnchanged(snapshot: PayeeEntity) {
        if (getById(snapshot.id) == snapshot) updateSyncStatus(snapshot.id, 0)
    }

    @Query("DELETE FROM payees WHERE user_id = :userId")
    suspend fun deleteAllForUser(userId: String)
}

@Dao
interface QuickTransactionDao {
    @Query("SELECT * FROM quick_transactions WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): QuickTransactionEntity?

    @Query("SELECT * FROM quick_transactions WHERE user_id = :userId AND deleted = 0 ORDER BY priority ASC, name")
    fun getQuickTransactionsFlow(userId: String): Flow<List<QuickTransactionEntity>>

    @Query("SELECT * FROM quick_transactions WHERE user_id = :userId AND deleted = 0 ORDER BY priority ASC, name")
    suspend fun getQuickTransactions(userId: String): List<QuickTransactionEntity>

    @Query("SELECT * FROM quick_transactions WHERE user_id = :userId AND sync_status = 1")
    suspend fun getUnsynced(userId: String): List<QuickTransactionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrReplace(quickTransactions: List<QuickTransactionEntity>)

    @Query("UPDATE quick_transactions SET sync_status = :status WHERE id = :id")
    suspend fun updateSyncStatus(id: String, status: Int)

    @Transaction
    suspend fun acknowledgeIfUnchanged(snapshot: QuickTransactionEntity) {
        if (getById(snapshot.id) == snapshot) updateSyncStatus(snapshot.id, 0)
    }

    @Query("DELETE FROM quick_transactions WHERE id = :id")
    suspend fun delete(id: String)

    @Transaction
    suspend fun deleteIfUnchanged(snapshot: QuickTransactionEntity) {
        if (getById(snapshot.id) == snapshot) delete(snapshot.id)
    }

    @Query("UPDATE quick_transactions SET deleted = 1, sync_status = 1 WHERE id = :id AND user_id = :userId")
    suspend fun softDelete(id: String, userId: String)

    @Query("DELETE FROM quick_transactions WHERE user_id = :userId")
    suspend fun deleteAllForUser(userId: String)
}

@Dao
interface BudgetDao {
    @Query("SELECT * FROM budgets WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): BudgetEntity?

    @Query("SELECT * FROM budgets WHERE user_id = :userId AND deleted = 0 ORDER BY name")
    fun getBudgetsFlow(userId: String): Flow<List<BudgetEntity>>

    @Query("SELECT * FROM budgets WHERE user_id = :userId AND deleted = 0 ORDER BY name")
    suspend fun getBudgets(userId: String): List<BudgetEntity>

    @Query("SELECT * FROM budgets WHERE user_id = :userId AND sync_status = 1")
    suspend fun getUnsyncedBudgets(userId: String): List<BudgetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrReplace(budgets: List<BudgetEntity>)

    @Query("UPDATE budgets SET sync_status = :status WHERE id = :id")
    suspend fun updateSyncStatus(id: String, status: Int)

    @Transaction
    suspend fun acknowledgeIfUnchanged(snapshot: BudgetEntity) {
        if (getById(snapshot.id) == snapshot) updateSyncStatus(snapshot.id, 0)
    }

    @Query("DELETE FROM budgets WHERE id = :id")
    suspend fun delete(id: String)

    @Transaction
    suspend fun deleteIfUnchanged(snapshot: BudgetEntity) {
        if (getById(snapshot.id) == snapshot) delete(snapshot.id)
    }

    @Query("UPDATE budgets SET deleted = 1, sync_status = 1 WHERE id = :id AND user_id = :userId")
    suspend fun softDelete(id: String, userId: String)

    @Query("DELETE FROM budgets WHERE user_id = :userId")
    suspend fun deleteAllForUser(userId: String)
}

@Dao
interface GoalDao {
    @Query("SELECT * FROM goals WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): GoalEntity?

    @Query("SELECT * FROM goals WHERE user_id = :userId AND deleted = 0 ORDER BY name")
    fun getGoalsFlow(userId: String): Flow<List<GoalEntity>>

    @Query("SELECT * FROM goals WHERE user_id = :userId AND deleted = 0 ORDER BY name")
    suspend fun getGoals(userId: String): List<GoalEntity>

    @Query("SELECT * FROM goals WHERE user_id = :userId AND sync_status = 1")
    suspend fun getUnsyncedGoals(userId: String): List<GoalEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrReplace(goals: List<GoalEntity>)

    @Query("UPDATE goals SET sync_status = :status WHERE id = :id")
    suspend fun updateSyncStatus(id: String, status: Int)

    @Transaction
    suspend fun acknowledgeIfUnchanged(snapshot: GoalEntity) {
        if (getById(snapshot.id) == snapshot) updateSyncStatus(snapshot.id, 0)
    }

    @Query("DELETE FROM goals WHERE id = :id")
    suspend fun delete(id: String)

    @Transaction
    suspend fun deleteIfUnchanged(snapshot: GoalEntity) {
        if (getById(snapshot.id) == snapshot) delete(snapshot.id)
    }

    @Query("UPDATE goals SET deleted = 1, sync_status = 1 WHERE id = :id AND user_id = :userId")
    suspend fun softDelete(id: String, userId: String)

    @Query("DELETE FROM goals WHERE user_id = :userId")
    suspend fun deleteAllForUser(userId: String)
}

@Dao
interface GoalContributionDao {
    @Query("SELECT * FROM goal_contributions WHERE goal_id = :goalId AND user_id = :userId AND deleted = 0 ORDER BY date DESC, created_at DESC")
    fun getContributionsForGoalFlow(goalId: String, userId: String): Flow<List<GoalContributionEntity>>

    @Query("SELECT * FROM goal_contributions WHERE user_id = :userId AND sync_status = 1")
    suspend fun getUnsynced(userId: String): List<GoalContributionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrReplace(contributions: List<GoalContributionEntity>)

    @Query("UPDATE goal_contributions SET sync_status = :status WHERE id = :id AND user_id = :userId")
    suspend fun updateSyncStatus(id: String, userId: String, status: Int)

    @Query("DELETE FROM goal_contributions WHERE id = :id AND user_id = :userId")
    suspend fun delete(id: String, userId: String)

    @Query("DELETE FROM goal_contributions WHERE user_id = :userId AND sync_status = 0")
    suspend fun deleteSyncedForUser(userId: String)

    @Query("DELETE FROM goal_contributions WHERE user_id = :userId")
    suspend fun deleteAllForUser(userId: String)
}

@Dao
interface TransactionGroupDao {
    @Query("SELECT * FROM transaction_groups WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): TransactionGroupEntity?

    @Query("SELECT * FROM transaction_groups WHERE user_id = :userId ORDER BY priority")
    fun getGroupsFlow(userId: String): Flow<List<TransactionGroupEntity>>

    @Query("SELECT * FROM transaction_groups WHERE user_id = :userId ORDER BY priority")
    suspend fun getGroups(userId: String): List<TransactionGroupEntity>

    @Query("SELECT * FROM transaction_groups WHERE user_id = :userId AND sync_status = 1")
    suspend fun getUnsyncedGroups(userId: String): List<TransactionGroupEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrReplace(groups: List<TransactionGroupEntity>)

    @Query("UPDATE transaction_groups SET sync_status = :status WHERE id = :id")
    suspend fun updateSyncStatus(id: String, status: Int)

    @Transaction
    suspend fun acknowledgeIfUnchanged(snapshot: TransactionGroupEntity) {
        if (getById(snapshot.id) == snapshot) updateSyncStatus(snapshot.id, 0)
    }

    @Query("DELETE FROM transaction_groups WHERE user_id = :userId")
    suspend fun deleteAllForUser(userId: String)
}
