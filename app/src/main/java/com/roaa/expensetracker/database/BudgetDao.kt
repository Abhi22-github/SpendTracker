package com.roaa.expensetracker.database

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.roaa.expensetracker.composable.utils.DistributionMethod
import com.roaa.expensetracker.database.relations.BudgetWithDayDetails
import com.roaa.expensetracker.model.BudgetDayModelClass
import com.roaa.expensetracker.model.BudgetModelClass
import com.roaa.expensetracker.utilities.Constants.EXPENSE
import com.roaa.expensetracker.utilities.Constants.INCOME
import com.roaa.expensetracker.utilities.toLong
import kotlinx.coroutines.flow.Flow
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate

@Dao
interface BudgetDao {
    // Normal
    /** Inserts a budget, replacing one with the same id, and returns its id. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(budgetModelClass: BudgetModelClass): Long

    /** Deletes a budget. */
    @Delete
    suspend fun delete(budgetModelClass: BudgetModelClass)

    /** Updates a budget. */
    @Update
    suspend fun update(budgetModelClass: BudgetModelClass)

    /**
     * Returns the total for [date] (yyyyMMdd) and [type], counting only transactions included in the budget,
     * or null when there are none.
     */
    @Query("SELECT SUM(amount) FROM transaction_table where date = :date and type = :type and includeInRespectiveBudget = 1")
    suspend fun getTotalAmountForDate(date: Long, type: String): BigDecimal?

    /** Deletes every budget. */
    @Query("DELETE FROM budget_table")
    suspend fun deleteAllBudget()

    /** Returns the budget with the given [id], or null when it does not exist. */
    @Query("SELECT * FROM budget_table WHERE budgetId = :id")
    suspend fun getBudgetById(id: Long): BudgetModelClass?

    @get:Query("SELECT * FROM budget_table WHERE isActive = 1")
    val getCurrentBudget: Flow<BudgetModelClass>

    @get:Query("SELECT * FROM budget_table ORDER BY budgetId DESC")
    val allBudget: Flow<List<BudgetModelClass>>

    @Transaction
    @Query("SELECT * FROM budget_table WHERE isActive = 1")
    fun getCurrentBudgetWithoutFlow(): BudgetWithDayDetails?

    // Relations

    @Transaction
    @Query("SELECT * FROM budget_table WHERE isActive = 1")
    fun getCurrentBudgetWithDays(): Flow<BudgetWithDayDetails?>

    /** Observes a budget together with its days. */
    @Transaction
    @Query("SELECT * FROM budget_table WHERE budgetId == :budgetId ")
    fun getBudgetWithDays(budgetId: Long): Flow<BudgetWithDayDetails?>

    // Transaction Supporting

    /** Inserts a budget day, replacing one with the same id, and returns its row id. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDays(budgetDayModelClass: BudgetDayModelClass): Long

    /** Updates a budget day. */
    @Update(onConflict = OnConflictStrategy.REPLACE)
    suspend fun updateDays(budgetDayModelClass: BudgetDayModelClass)

    /** Deletes a budget day. */
    @Delete
    suspend fun removeDays(budgetDayModelClass: BudgetDayModelClass)

    /** Returns the day of a budget for [date] (yyyyMMdd), or null when the budget has no such day. */
    @Query("SELECT * FROM budget_day_table WHERE date == :date AND budgetId == :budgetId")
    fun getSingleBudgetDay(date: Long, budgetId: Long): BudgetDayModelClass?

    /** Sets the amount available on one budget day. */
    @Query("UPDATE budget_day_table SET budgetAmount = :newBudgetAmount WHERE date = :date AND budgetDayId = :budgetDayId AND  budgetId = :budgetId ")
    suspend fun updateBudgetAmount(
        date: Long,
        budgetDayId: Long,
        budgetId: Long,
        newBudgetAmount: BigDecimal
    )

    // Transactions
    /**
     * Saves a budget with one day per date, counting what was already spent, and applies its distribution
     * method.
     *
     * @param validDatesListFromLong dates of the budget in yyyyMMdd form
     * @return the id of the saved budget
     */
    @Transaction
    suspend fun insertWithDayDetails(
        budgetModelClass: BudgetModelClass, validDatesListFromLong: List<Long>
    ): Long {
        val savedBudgetId = insert(budgetModelClass)
        for (date in validDatesListFromLong) {
            val budgetDayClass = BudgetDayModelClass(
                budgetDayId = 0L,
                date = date,
                budgetAmount = budgetModelClass.budgetAmountPerDay,
                totalExpense = getTotalAmountForDate(date, EXPENSE) ?: BigDecimal.ZERO,
                totalIncome = getTotalAmountForDate(date, INCOME) ?: BigDecimal.ZERO,
                totalExpenseTransactionCount = 0L,
                totalIncomeTransactionCount = 0L,
                budgetId = savedBudgetId
            )
            insertDays(budgetDayClass)
        }
        var currentBudget = getCurrentBudgetWithoutFlow()
        if (currentBudget != null) {
            when (DistributionMethod.fromNumberToObject(
                currentBudget?.budgetSummary?.restDistributionType ?: 0
            )) {
                DistributionMethod.DEFAULT -> {}
                DistributionMethod.DISTRIBUTION -> {
                    evenDistributionLogicForBudget(currentBudget)
                }

                DistributionMethod.SPILLOVER -> {
                    spillOverDistributionLogicForBudget(currentBudget)
                }
            }
        }
        return savedBudgetId
    }

    /**
     * Updates a budget and its days: adds new dates, removes dropped ones and reapplies the distribution
     * method.
     *
     * @param validDatesListFromLong the new dates of the budget in yyyyMMdd form
     * @param validDatesListFromPreviousBudget the days the budget had before
     */
    @Transaction
    suspend fun updateWithDayDetails(
        budgetModelClass: BudgetModelClass,
        validDatesListFromLong: List<Long>,
        validDatesListFromPreviousBudget: List<BudgetDayModelClass>
    ) {
        update(budgetModelClass)

        // Convert previous budget dates to a set for quick lookup
        val previousDatesSet = validDatesListFromPreviousBudget.map { it.date }.toSet()
        val newDatesSet = validDatesListFromLong.toSet()

        // Find dates that need to be removed (present in previous but not in new budget)
        val datesToRemove = validDatesListFromPreviousBudget.filter { it.date !in newDatesSet }

        // Find dates that need to be added (present in new budget but missing in previous)
        val datesToAdd = validDatesListFromLong.filter { it !in previousDatesSet }

        // Find dates to update (present in both lists, but we may need to update them)
        val datesToUpdate = validDatesListFromPreviousBudget.filter { it.date in newDatesSet }

        datesToRemove.forEach {
            removeDays(it)
        }

        datesToUpdate.forEach {
            val updatedObj = it.copy(
                budgetId = budgetModelClass.budgetId,
                budgetAmount = budgetModelClass.budgetAmountPerDay
            )
            updateDays(updatedObj)
        }

        // Insert new dates (convert from Long to BudgetDayModelClass)
        insertWithDayDetails(budgetModelClass, datesToAdd)

        var currentBudget = getCurrentBudgetWithoutFlow()
        if (currentBudget != null) {
            when (DistributionMethod.fromNumberToObject(
                currentBudget?.budgetSummary?.restDistributionType ?: 0
            )) {
                DistributionMethod.DEFAULT -> {}
                DistributionMethod.DISTRIBUTION -> {
                    evenDistributionLogicForBudget(currentBudget)
                }

                DistributionMethod.SPILLOVER -> {
                    spillOverDistributionLogicForBudget(currentBudget)
                }
            }
        }
    }

    /** Resets every day to the budget's daily amount. */
    suspend fun defaultDistributionLogicForBudget(currentBudget: BudgetWithDayDetails?) {
        currentBudget?.let {
            val budgetDays = it.budgetAllDays.toMutableList().sortedBy { it.date }.toMutableList()
            budgetDays.forEach { innerIt ->
                updateBudgetAmount(
                    date = innerIt.date,
                    budgetDayId = innerIt.budgetDayId,
                    budgetId = innerIt.budgetId,
                    newBudgetAmount = it.budgetSummary.budgetAmountPerDay
                )
            }
        }
    }

    /**
     * Shares what is left of the total equally over the remaining days, after each past day that was not
     * overspent.
     */
    suspend fun evenDistributionLogicForBudget(currentBudget: BudgetWithDayDetails?) {
        currentBudget?.let {
            val budgetDays = it.budgetAllDays.toMutableList().sortedBy { it.date }.toMutableList()
            var totalExpense = BigDecimal.ZERO
            for (i in 0 until budgetDays.size) {
                if (budgetDays[i].date < LocalDate.now().toLong()) {
                    val dayTotal = getSingleBudgetDay(
                        budgetDays[i].date,
                        budgetDays[i].budgetId
                    )?.totalExpense ?: BigDecimal.ZERO
                    totalExpense += dayTotal
                    val newValue =
                        if (budgetDays[i].budgetAmount < it.budgetSummary.budgetAmountPerDay) it.budgetSummary.budgetAmountPerDay else budgetDays[i].budgetAmount
                    if (dayTotal < newValue) {
                        val remAmount = it.budgetSummary.totalBudgetAmount.minus(totalExpense)
                        // val remAmount = newValue.minus(dayTotal)
                        val remainingDays = (budgetDays.size - (i + 1)).toBigDecimal()
                        if (remainingDays > BigDecimal.ZERO) {
                            val amountForEachDay =
                                remAmount.divide(remainingDays, RoundingMode.HALF_UP)

                            for (j in (i + 1) until budgetDays.size) {
                                budgetDays[j] = budgetDays[j].copy(
                                    budgetAmount = amountForEachDay
                                )
                                // updateSingleDay(budgetDays[j].copy(budgetAmount = amountForEachDay))
                            }
                        }
                    }
                }
            }

            budgetDays.forEach {
                updateBudgetAmount(
                    date = it.date,
                    budgetDayId = it.budgetDayId,
                    budgetId = it.budgetId,
                    newBudgetAmount = it.budgetAmount
                )
            }
        }
    }

    /**
     * Carries the unspent amount of a day over to the next one. After an overspent day the daily amount
     * applies again.
     */
    suspend fun spillOverDistributionLogicForBudget(currentBudget: BudgetWithDayDetails?) {
        currentBudget?.let {
            val budgetDays = it.budgetAllDays.toMutableList().sortedBy { it.date }.toMutableList()
//            var totalExpense = BigDecimal.ZERO
            for (i in 0 until budgetDays.size) {
                // if (budgetDays[i].date < LocalDate.now().toLong()) {
                val dayTotal = getSingleBudgetDay(
                    budgetDays[i].date,
                    budgetDays[i].budgetId
                )?.totalExpense ?: BigDecimal.ZERO
                // totalExpense += dayTotal
                val newValue =
                    if (budgetDays[i].budgetAmount < it.budgetSummary.budgetAmountPerDay) it.budgetSummary.budgetAmountPerDay else budgetDays[i].budgetAmount
                if (dayTotal < newValue) {
                    val remAmount = it.budgetSummary.budgetAmountPerDay.minus(dayTotal)
                    val remainingDays = (budgetDays.size - (i + 1)).toBigDecimal()
                    if (remainingDays > BigDecimal.ZERO) {
//                            val amountForEachDay =
//                                remAmount.divide(remainingDays, RoundingMode.HALF_UP)

                        // for (j in (i + 1) until budgetDays.size) {
                        budgetDays[i + 1] = budgetDays[i + 1].copy(
                            budgetAmount = budgetDays[i].budgetAmount + remAmount
                        )
                        // }
                    }
                } else {
                    for (j in (i + 1) until budgetDays.size) {
                        budgetDays[j] = budgetDays[j].copy(
                            budgetAmount = it.budgetSummary.budgetAmountPerDay
                        )
                    }
                }
            }

            budgetDays.forEach {
                updateBudgetAmount(
                    date = it.date,
                    budgetDayId = it.budgetDayId,
                    budgetId = it.budgetId,
                    newBudgetAmount = it.budgetAmount
                )
            }
        }
    }
}
