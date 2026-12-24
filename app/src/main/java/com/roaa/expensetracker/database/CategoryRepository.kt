package com.roaa.expensetracker.database

import com.roaa.expensetracker.model.CategoryClass
import com.roaa.expensetracker.utilities.Constants
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class CategoryRepository @Inject constructor(
    private val categoryDao: CategoryDao,
    private val transactionDao: TransactionDao
) {

    // below method is to read all category from database.
    val allCategories: Flow<List<CategoryClass>> = categoryDao.allCategory

    /** Observes the active expense categories, sorted by name. */
    fun getOnlyExpenseCategories(): Flow<List<CategoryClass>> {
        return categoryDao.getOnlyExpenseCategories(Constants.EXPENSE)
    }

     /** Observes the active income categories, sorted by name. */
     fun getOnlyIncomeCategories(): Flow<List<CategoryClass>> {
        return categoryDao.getOnlyExpenseCategories(Constants.INCOME)
    }

    /** Adds a category. */
    suspend fun insert(categoryClass: CategoryClass) {
        categoryDao.insert(categoryClass)
    }

    /** Updates a category. */
    suspend fun update(categoryClass: CategoryClass) {
        categoryDao.update(categoryClass)
    }

    /** Deletes a category. */
    suspend fun delete(categoryClass: CategoryClass) {
        categoryDao.delete(categoryClass = categoryClass)
    }

    /** Deletes every category. Despite its name, it does not delete transactions. */
    suspend fun deleteAllTransaction() {
        categoryDao.deleteAllCategory()
    }

    /** Moves all transactions of the first category to the second and deletes the first. */
    suspend fun migrateCategoryTransactions(firstCategory: CategoryClass, secondCategory: CategoryClass){
        categoryDao.migrateTransactionToAnotherCategoryAndDeleteIt(firstCategory,secondCategory)
    }

    /** Deletes a category together with its transactions. */
    suspend fun deleteCategoryWithTransactions(categoryClass: CategoryClass){
        transactionDao.deleteCategoryWithTransactions(categoryClass)
    }


}
