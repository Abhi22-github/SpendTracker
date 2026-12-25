package com.roaa.expensetracker.redesign.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import com.roaa.expensetracker.database.relations.TransactionWithDetails
import kotlinx.coroutines.flow.Flow

@Dao
interface RedesignDao {
    @Query("SELECT * FROM monthly_budget ORDER BY effectiveMonth") fun budgets(): Flow<List<MonthlyBudget>>
    @Upsert suspend fun save(budget: MonthlyBudget)
    @Query("DELETE FROM monthly_budget WHERE effectiveMonth > :month") suspend fun deleteBudgetsAfter(month: Int)

    @Query("SELECT * FROM category_limit ORDER BY effectiveMonth") fun limits(): Flow<List<CategoryLimit>>
    @Upsert suspend fun save(limit: CategoryLimit)
    @Query("DELETE FROM category_limit WHERE effectiveMonth > :month") suspend fun deleteLimitsAfter(month: Int)
    @Query("DELETE FROM category_limit WHERE categoryId = :id") suspend fun deleteLimits(id: Long)

    @Query("SELECT * FROM category_order") fun categoryOrder(): Flow<List<CategoryOrder>>
    @Upsert suspend fun save(order: List<CategoryOrder>)

    @Query("SELECT * FROM account_extra") fun accountExtras(): Flow<List<AccountExtra>>
    @Upsert suspend fun save(extra: AccountExtra)
    @Query("DELETE FROM account_extra WHERE bankAccountId = :id") suspend fun deleteAccountExtra(id: Long)

    @Query("SELECT * FROM transaction_extra") fun transactionExtras(): Flow<List<TransactionExtra>>
    @Upsert suspend fun save(extra: TransactionExtra)
    @Query("DELETE FROM transaction_extra WHERE transactionId = :id") suspend fun deleteTransactionExtra(id: Long)

    @Query("SELECT * FROM bill ORDER BY nextDue") fun bills(): Flow<List<Bill>>
    @Query("SELECT * FROM bill WHERE id = :id") suspend fun bill(id: Long): Bill?
    @Upsert suspend fun save(bill: Bill): Long
    @Delete suspend fun delete(bill: Bill)
    @Query("UPDATE bill SET categoryId = :to WHERE categoryId = :from") suspend fun moveBillsToCategory(from: Long, to: Long)
    @Query("UPDATE bill SET bankAccountId = :to WHERE bankAccountId = :from") suspend fun moveBillsToAccount(from: Long, to: Long)

    @Query("SELECT * FROM goal ORDER BY id") fun goals(): Flow<List<Goal>>
    @Upsert suspend fun save(goal: Goal): Long
    @Delete suspend fun delete(goal: Goal)
    @Query("SELECT * FROM goal_contribution") fun contributions(): Flow<List<GoalContribution>>
    @Insert suspend fun insert(contribution: GoalContribution): Long
    @Query("DELETE FROM goal_contribution WHERE id = :id") suspend fun deleteContribution(id: Long)
    @Query("DELETE FROM goal_contribution WHERE goalId = :goalId") suspend fun deleteContributionsOf(goalId: Long)

    @Query("SELECT * FROM pending_expense WHERE status = 'NEW' ORDER BY minute DESC") fun pending(): Flow<List<PendingExpense>>
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insert(pending: PendingExpense): Long
    @Query("UPDATE pending_expense SET categoryId = :categoryId WHERE id = :id") suspend fun setPendingCategory(id: Long, categoryId: Long)
    /** Returns 0 when it was already added or skipped, so a double tap does nothing. */
    @Query("UPDATE pending_expense SET status = :status WHERE id = :id AND status = 'NEW'") suspend fun closePending(id: Long, status: String): Int
    @Query("UPDATE pending_expense SET status = 'NEW' WHERE id = :id") suspend fun reopenPending(id: Long)
    @Query("UPDATE pending_expense SET categoryId = :to WHERE categoryId = :from") suspend fun movePendingToCategory(from: Long, to: Long)

    @Query("SELECT categoryType FROM category_table WHERE categoryId = :id") suspend fun typeOfCategory(id: Long): String?
    @Upsert suspend fun save(shop: ShopCategory)
    @Query("SELECT categoryId FROM shop_category WHERE shop = :shop") suspend fun categoryOfShop(shop: String): Long?
    @Query("DELETE FROM shop_category WHERE categoryId = :id") suspend fun forgetShopsOf(id: Long)

    @Query("SELECT * FROM saved_search ORDER BY id DESC") fun savedSearches(): Flow<List<SavedSearch>>
    @Insert suspend fun insert(search: SavedSearch): Long
    @Query("DELETE FROM saved_search WHERE id = :id") suspend fun deleteSearch(id: Long)

    @Query("SELECT MAX(id) FROM transaction_table") suspend fun lastTransactionId(): Long
    @androidx.room.Transaction
    @Query("SELECT * FROM transaction_table WHERE id = :id") suspend fun transaction(id: Long): TransactionWithDetails?
}
