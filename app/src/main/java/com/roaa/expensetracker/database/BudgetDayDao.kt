package com.roaa.expensetracker.database

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.roaa.expensetracker.model.BudgetDayModelClass
import kotlinx.coroutines.flow.Flow

@Dao
interface BudgetDayDao {
    /** Inserts a budget day, replacing one with the same id. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(budgetDayModelClass: BudgetDayModelClass)

    /** Deletes a budget day. */
    @Delete
    suspend fun delete(budgetDayModelClass: BudgetDayModelClass)

    /** Updates a budget day. */
    @Update
    suspend fun update(budgetDayModelClass: BudgetDayModelClass)

    /** Deletes the days of every budget. */
    @Query("DELETE FROM budget_day_table")
    suspend fun deleteAllBudgetDays()

    /** Observes the budget days from [startDate] to [endDate] (yyyyMMdd), both included. */
    @Query("SELECT * FROM budget_day_table WHERE date BETWEEN :startDate AND :endDate ORDER BY budgetId DESC")
    fun budgetSpecificDays(startDate: Long, endDate: Long): Flow<List<BudgetDayModelClass>>

    @get:Query("SELECT * FROM budget_day_table ORDER BY budgetId DESC")
    val allDays: Flow<List<BudgetDayModelClass>>

    //Transaction Supporting
    
}
