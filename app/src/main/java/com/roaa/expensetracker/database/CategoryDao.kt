package com.roaa.expensetracker.database

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.roaa.expensetracker.model.CategoryClass
import com.roaa.expensetracker.model.TransactionClass
import kotlinx.coroutines.flow.Flow

@Dao
interface CategoryDao {
    /** Inserts a category, replacing one with the same id. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(categoryClass: CategoryClass)

    /** Deletes a category. */
    @Delete
    suspend fun delete(categoryClass: CategoryClass)

    /** Updates a category. */
    @Update
    suspend fun update(categoryClass: CategoryClass)

    /** Observes the active categories of the given type, sorted by name. */
    @Query("SELECT * FROM category_table WHERE categoryType = :expense AND isActive = 1 ORDER BY categoryName")
    fun getOnlyExpenseCategories(expense: String): Flow<List<CategoryClass>>

    /** Observes the active categories of the given type, sorted by name. */
    @Query("SELECT * FROM category_table WHERE categoryType = :income AND isActive = 1 ORDER BY categoryName")
    fun getOnlyIncomeCategories(income: String): Flow<List<CategoryClass>>

    /** Deletes every category. */
    @Query("DELETE FROM category_table")
    suspend fun deleteAllCategory()

    @get:Query("SELECT * FROM category_table ORDER BY categoryName DESC")
    val allCategory: Flow<List<CategoryClass>>

    // Transaction Supporting
    /** Returns the transactions of a category. */
    @Query("SELECT * FROM transaction_table where categoryId == :categoryId")
    fun getTransactionListForCategoryId(categoryId: Long): List<TransactionClass>

    /** Updates a transaction. */
    @Update
    suspend fun update(transactionClass: TransactionClass)

    // Transactions
    /** Moves the transactions of [firstCategory] to [secondCategory], then deletes the first category. */
    @Transaction
    suspend fun migrateTransactionToAnotherCategoryAndDeleteIt(
        firstCategory: CategoryClass,
        secondCategory: CategoryClass
    ) {
        val transactionsList = getTransactionListForCategoryId(firstCategory.categoryId)
        transactionsList.forEach { transaction ->
            val updatedTransaction =
                transaction.copy(categoryId = secondCategory.categoryId)
            update(updatedTransaction)
        }
        delete(firstCategory)
    }
}
