package com.roaa.expensetracker.database


import com.roaa.expensetracker.database.relations.BudgetWithDayDetails
import com.roaa.expensetracker.model.BudgetDayModelClass
import com.roaa.expensetracker.model.BudgetModelClass
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class BudgetRepository @Inject constructor(private val budgetDao: BudgetDao) {

    // below method is to read all category from database.
    val getCurrentBudget: Flow<BudgetModelClass> = budgetDao.getCurrentBudget
    val getCurrentBudgetWithDays: Flow<BudgetWithDayDetails?> = budgetDao.getCurrentBudgetWithDays
    val allBudget: Flow<List<BudgetModelClass>> = budgetDao.allBudget

    /** Adds a budget without its days and returns its id. */
    suspend fun insert(budgetModelClass: BudgetModelClass): Long {
        return budgetDao.insert(budgetModelClass)
    }

    /** Adds a budget with one day per date and returns its id. */
    suspend fun insertWithDetails(
        budgetModelClass: BudgetModelClass,
        validDatesListFromLong: List<Long>
    ): Long {
        return budgetDao.insertWithDayDetails(budgetModelClass, validDatesListFromLong)
    }

    /** Updates a budget and brings its days in line with the new dates. */
    suspend fun updateWithDetails(
        budgetModelClass: BudgetModelClass,
        validDatesListFromLong: List<Long>,
        validDatesListFromPreviousBudget: List<BudgetDayModelClass>
    ) {
        budgetDao.updateWithDayDetails(budgetModelClass, validDatesListFromLong,validDatesListFromPreviousBudget)
    }

    /** Observes a budget together with its days. */
    fun getBudgetWithDays(budgetId: Long): Flow<BudgetWithDayDetails?> {
        return budgetDao.getBudgetWithDays(budgetId)
    }


    /** Updates a budget without changing its days. */
    suspend fun update(budgetModelClass: BudgetModelClass) {
        budgetDao.update(budgetModelClass)
    }

    /** Deletes a budget. */
    suspend fun delete(budgetModelClass: BudgetModelClass) {
        budgetDao.delete(budgetModelClass)
    }

    /** Deletes every budget. */
    suspend fun deleteAllBudgets() {
        budgetDao.deleteAllBudget()
    }
}