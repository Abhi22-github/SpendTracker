package com.roaa.expensetracker.database

import com.roaa.expensetracker.model.BudgetDayModelClass
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class BudgetDayRepository @Inject constructor(private val budgetDayDao: BudgetDayDao) {


    // below method is to read all category from database.
    val allDaysForAllBudgets: Flow<List<BudgetDayModelClass>> = budgetDayDao.allDays

    /** Adds a budget day. */
    suspend fun insert(budgetDayModelClass: BudgetDayModelClass) {
        budgetDayDao.insert(budgetDayModelClass)
    }

    /** Creates the query for the days from [startDate] to [endDate], but does not return its result. */
    fun budgetSpecificDays(startDate: Long, endDate: Long) {
        budgetDayDao.budgetSpecificDays(startDate, endDate)
    }


    /** Updates a budget day. */
    suspend fun update(budgetDayModelClass: BudgetDayModelClass) {
        budgetDayDao.update(budgetDayModelClass)
    }

    /** Deletes a budget day. */
    suspend fun delete(budgetDayModelClass: BudgetDayModelClass) {
        budgetDayDao.delete(budgetDayModelClass)
    }

    /** Deletes the days of every budget. */
    suspend fun deleteAllBudgets() {
        budgetDayDao.deleteAllBudgetDays()
    }
}