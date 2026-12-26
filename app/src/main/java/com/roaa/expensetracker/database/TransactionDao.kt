package com.roaa.expensetracker.database

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.roaa.expensetracker.composable.utils.DistributionMethod
import com.roaa.expensetracker.database.relations.BudgetWithDayDetails
import com.roaa.expensetracker.database.relations.TransactionWithDetails
import com.roaa.expensetracker.model.BankAccountsClass
import com.roaa.expensetracker.model.BudgetDayModelClass
import com.roaa.expensetracker.model.CategoryClass
import com.roaa.expensetracker.model.TransactionClass
import com.roaa.expensetracker.model.uiDataModels.InfoStatClass
import com.roaa.expensetracker.model.uiDataModels.TotalAmountClass
import com.roaa.expensetracker.model.uiDataModels.TotalExpenseIncomeClass
import com.roaa.expensetracker.utilities.Constants.EXPENSE
import com.roaa.expensetracker.utilities.Constants.INCOME
import com.roaa.expensetracker.utilities.toLong
import kotlinx.coroutines.flow.Flow
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate

@Dao
interface TransactionDao {
    // Normal

    /** Inserts a transaction without updating balances or budgets. */
    @Insert
    suspend fun insert(transactionClass: TransactionClass)

    /** Deletes a transaction without updating balances or budgets. */
    @Delete
    suspend fun delete(transactionClass: TransactionClass)

    /** Updates a transaction without updating balances or budgets. */
    @Update
    suspend fun update(transactionClass: TransactionClass)

    /** Deletes every transaction. */
    @Query("DELETE FROM transaction_table")
    suspend fun deleteAllTransaction()

    /** Returns a transaction with its category and account. */
    @Transaction
    @Query("SELECT * FROM transaction_table WHERE id = :id")
    fun getSingleTransactionWithoutFlow(id: Long): TransactionWithDetails

    /** Observes the total for [date] (yyyyMMdd) and [type]. Emits null when there are no transactions. */
    @Query("SELECT SUM(amount) FROM transaction_table where date == :date and type == :type")
    fun getTotalAmountForDate(date: Long, type: String): Flow<BigDecimal?>

    /** Observes the total for [date] (yyyyMMdd) and [type], leaving out the latest transaction. */
    @Query("SELECT COALESCE(SUM(amount),0) FROM transaction_table WHERE date = :date AND type = :type AND id NOT IN (SELECT id FROM transaction_table WHERE date = :date AND type = :type ORDER BY dateWithTime DESC LIMIT 1)")
    fun getTotalAmountForDateExcludingLast(date: Long, type: String): Flow<BigDecimal?>

    /** Observes the total of [type] between two dates (yyyyMMdd), or 0 when there are no transactions. */
    @Query("SELECT COALESCE(date,0) AS date,COALESCE(SUM(amount),0) AS totalAmount FROM transaction_table where date >= :startDate and date <= :endDate and type == :type")
    fun getTotalAmountByDateRangeAndCategoryType(
        startDate: Long,
        endDate: Long,
        type: String
    ): Flow<TotalAmountClass>

    /**
     * Observes the total of [type] between two dates (yyyyMMdd), or 0 when there are no transactions.
     *
     * @param budgetStatus true to count only transactions included in the budget, false for the excluded ones
     */
    @Query("SELECT COALESCE(date,0) AS date,COALESCE(SUM(amount),0) AS totalAmount FROM transaction_table where date >= :startDate and date <= :endDate and type == :type and includeInRespectiveBudget ==:budgetStatus")
    fun getTotalAmountByDateRangeCategoryTypeAndBudgetStatus(
        startDate: Long,
        endDate: Long,
        type: String,
        budgetStatus: Boolean
    ): Flow<TotalAmountClass>

    /** Observes expense and income per day between two dates (yyyyMMdd). Days without transactions are left out. */
    @Query("SELECT date,SUM(CASE WHEN type == \"Expense\" then amount else 0 END) AS totalExpense,SUM(CASE WHEN type == \"Income\" then amount else 0 END) AS totalIncome from transaction_table where date >= :startDate and date <= :endDate group by date")
    fun getListOfTotalAmountPerDayForRange(
        startDate: Long,
        endDate: Long
    ): Flow<List<TotalExpenseIncomeClass>>

    /** Observes expense and income of one account per day between two dates (yyyyMMdd). */
    @Query("SELECT date,SUM(CASE WHEN type == \"Expense\" then amount else 0 END) AS totalExpense,SUM(CASE WHEN type == \"Income\" then amount else 0 END) AS totalIncome from transaction_table where date >= :startDate and date <= :endDate and bankAccountId == :bankAccountId group by date")
    fun getListOfTotalAmountPerDayForRangeForBankAccountId(
        startDate: Long,
        endDate: Long,
        bankAccountId: Long
    ): Flow<List<TotalExpenseIncomeClass>>

    /** Observes the number of transactions and the totals of a category between two dates (yyyyMMdd). */
    @Query("SELECT COUNT(*) AS transactionCount,COALESCE(SUM(CASE WHEN type == \"Expense\" then amount else 0 END),0) AS totalExpense,COALESCE(SUM(CASE WHEN type == \"Income\" then amount else 0 END),0) AS totalIncome from transaction_table where date >= :startDate and date <= :endDate and categoryID == :categoryId ")
    fun getSpecificCategoryStatistics(
        categoryId: Long,
        startDate: Long,
        endDate: Long
    ): Flow<InfoStatClass>

    /** Observes the number of transactions and the totals of an account between two dates (yyyyMMdd). */
    @Query("SELECT COUNT(*) AS transactionCount,COALESCE(SUM(CASE WHEN type == \"Expense\" then amount else 0 END),0) AS totalExpense,COALESCE(SUM(CASE WHEN type == \"Income\" then amount else 0 END),0) AS totalIncome from transaction_table where date >= :startDate and date <= :endDate and bankAccountId == :bankId ")
    fun getSpecificBankStatistics(
        bankId: Long,
        startDate: Long,
        endDate: Long
    ): Flow<InfoStatClass>

    // Relations
    @Transaction
    @Query("SELECT * FROM transaction_table ORDER BY dateWithTime DESC")
    fun allTransactions(): Flow<List<TransactionWithDetails>>

    /** Observes the transactions on [date] (yyyyMMdd), newest first. */
    @Transaction
    @Query("SELECT * FROM transaction_table where date == :date ORDER BY dateWithTime DESC")
    fun getAllTransactionsForDate(date: Long): Flow<List<TransactionWithDetails>>

    /** Observes the transactions of an account. */
    @Transaction
    @Query("SELECT * FROM transaction_table where bankAccountId == :bankAccountId")
    fun getAllTransactionForBankAccountId(bankAccountId: Long): Flow<List<TransactionWithDetails>>

    /** Observes the transactions between two dates (yyyyMMdd), newest first. */
    @Transaction
    @Query("SELECT * FROM transaction_table where date >= :startDate AND date<= :endDate ORDER BY dateWithTime DESC")
    fun getAllTransactionsForPeriod(
        startDate: Long,
        endDate: Long
    ): Flow<List<TransactionWithDetails>>

    // Transaction Supporting
    /** Updates an account. */
    @Update
    suspend fun update(bankAccountsClass: BankAccountsClass)

    /** Returns an account's total of [type] since [startDate], in epoch milliseconds, or null when there is none. */
    @Query("SELECT SUM(amount) FROM transaction_table where dateWithTime >= :startDate and type == :type and bankAccountId == :bankAccountID")
    fun getTotalAmountForBankWithDateWithoutFlow(
        startDate: Long,
        type: String,
        bankAccountID: Long
    ): BigDecimal?

    /** Returns the account with the given [id], or null when it does not exist. */
    @Query("SELECT * FROM bank_accounts WHERE bankAccountId = :id")
    fun getSingleBankAccountWithoutFlow(id: Long): BankAccountsClass?

    /**
     * Returns the total for [date] (yyyyMMdd) and [type], or null when there are no transactions.
     *
     * @param includeInBudget true to count only transactions included in the budget, false for the excluded
     * ones
     */
    @Query("SELECT SUM(amount) FROM transaction_table where date == :date and type == :type and includeInRespectiveBudget ==:includeInBudget")
    fun getTotalAmountForDateForBudgetOptTransactionWithoutFlow(
        date: Long,
        type: String,
        includeInBudget: Boolean
    ): BigDecimal?

    @Transaction
    @Query("SELECT * FROM budget_table WHERE isActive = 1")
    fun getCurrentBudget(): BudgetWithDayDetails?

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

    /** Updates a budget day. */
    @Update
    suspend fun updateSingleDay(budgetDayModelClass: BudgetDayModelClass)

    // Transactions
    /**
     * Adds a transaction, then updates the account balance and the active budget.
     *
     * @return whether spending has passed the budget's notification percentage
     */
    @Transaction
    suspend fun addTransactionAndPropagateChanges(transactionClass: TransactionClass): Boolean {
        insert(transactionClass)
        var isBudgetPercentageReached = false
        val expense = getTotalAmountForDateForBudgetOptTransactionWithoutFlow(transactionClass.date, EXPENSE, true)
        val income = getTotalAmountForDateForBudgetOptTransactionWithoutFlow(transactionClass.date, INCOME, true)

        recalculateBankBalance(transactionClass.bankAccountId, transactionClass.dateWithTime)

        var currentBudget = getCurrentBudget()
        if (currentBudget != null) {
            if (transactionClass.date >= currentBudget.budgetSummary.budgetStartDate && transactionClass.date <= currentBudget.budgetSummary.budgetEndDate) {
                // adding expenses to respective days
                isBudgetPercentageReached =
                    addExpenseToBudgetDays(currentBudget, transactionClass, expense, income)

                currentBudget = getCurrentBudget()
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

        return isBudgetPercentageReached
    }

    /**
     * Recalculates an account's balance from its starting amount and every transaction since then.
     *
     * Does nothing when [changedAt], the time of the changed transaction in epoch milliseconds, is before the
     * account's balance was last set, because that balance already accounts for it.
     */
    suspend fun recalculateBankBalance(bankAccountId: Long, changedAt: Long) {
        val bankAccount = getSingleBankAccountWithoutFlow(bankAccountId) ?: return
        val baseline = bankAccount.balanceLastUpdatedTimeStamp
        if (changedAt < baseline) return
        val expense =
            getTotalAmountForBankWithDateWithoutFlow(baseline, EXPENSE, bankAccountId)
                ?: BigDecimal.ZERO
        val income =
            getTotalAmountForBankWithDateWithoutFlow(baseline, INCOME, bankAccountId)
                ?: BigDecimal.ZERO
        update(bankAccount.copy(currentAmount = bankAccount.initialAmount - expense + income))
    }

    /**
     * Stores the new totals for the day of [transactionClass] in the budget.
     *
     * @return whether spending has passed the budget's notification percentage
     */
    suspend fun addExpenseToBudgetDays(
        currentBudget: BudgetWithDayDetails?,
        transactionClass: TransactionClass,
        expense: BigDecimal?,
        income: BigDecimal?
    ): Boolean {
        var isBudgetPercentageReached = false
        currentBudget?.let {
            val singleDay = getSingleBudgetDay(transactionClass.date, it.budgetSummary.budgetId)
            singleDay?.let {
                it.totalExpense = expense ?: BigDecimal.ZERO
                it.totalIncome = income ?: BigDecimal.ZERO
            }
            singleDay?.let { updateSingleDay(it) }

            // This code is only for Notification usage database read only
            val currentExpenseLocal =
                (getCurrentBudget() ?: it).budgetAllDays.fold(BigDecimal.ZERO) { acc, i ->
                    acc + i.totalExpense
                }
            val effectivePercentageAmount = it.budgetSummary.totalBudgetAmount.divide(
                BigDecimal(100), 2,
                RoundingMode.HALF_UP
            ).multiply(it.budgetSummary.notificationForBudgetUsage.toDouble().toBigDecimal())
            if (effectivePercentageAmount < currentExpenseLocal) {
                // you have only left 20% of your budget
                isBudgetPercentageReached = true
            }
        }
        return isBudgetPercentageReached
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

    /** Updates a transaction, then the balances and budget days it belonged to before and after the change. */
    @Transaction
    suspend fun updateTransactionAndPropagateChanges(transactionClass: TransactionClass) {
        val oldTransactionData = getSingleTransactionWithoutFlow(transactionClass.id)
        update(transactionClass)
        val oldDateExpense =
            getTotalAmountForDateForBudgetOptTransactionWithoutFlow(oldTransactionData.transaction.date, EXPENSE, true)
        val oldDateIncome =
            getTotalAmountForDateForBudgetOptTransactionWithoutFlow(oldTransactionData.transaction.date, INCOME, true)
        val expense = getTotalAmountForDateForBudgetOptTransactionWithoutFlow(transactionClass.date, EXPENSE, true)
        val income = getTotalAmountForDateForBudgetOptTransactionWithoutFlow(transactionClass.date, INCOME, true)

        val oldTransaction = oldTransactionData.transaction
        val latestTime = maxOf(oldTransaction.dateWithTime, transactionClass.dateWithTime)
        setOf(oldTransaction.bankAccountId, transactionClass.bankAccountId).forEach {
            recalculateBankBalance(it, latestTime)
        }

        var currentBudget = getCurrentBudget()

        if (currentBudget != null) {
            val budgetDates =
                currentBudget.budgetSummary.budgetStartDate..currentBudget.budgetSummary.budgetEndDate
            if (oldTransaction.date in budgetDates || transactionClass.date in budgetDates) {
                // adding expenses to respective days
                addExpenseToBudgetDays(
                    currentBudget,
                    oldTransactionData.transaction,
                    oldDateExpense,
                    oldDateIncome
                )
                addExpenseToBudgetDays(currentBudget, transactionClass, expense, income)
                currentBudget = getCurrentBudget()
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
    }

    /**
     * Updates a transaction that was included in or excluded from the budget, then the active budget.
     *
     * Bank balances are left alone, because the amount does not change.
     */
    @Transaction
    suspend fun updateTransactionOnlyForBudgetSwitchAndPropagateChanges(transactionClass: TransactionClass) {
        update(transactionClass)
        val expense = getTotalAmountForDateForBudgetOptTransactionWithoutFlow(
            transactionClass.date,
            EXPENSE,
            true
        )
        val income =
            getTotalAmountForDateForBudgetOptTransactionWithoutFlow(
                transactionClass.date,
                INCOME,
                true
            )

        var currentBudget = getCurrentBudget()
        if (currentBudget != null) {
            if (transactionClass.date >= currentBudget.budgetSummary.budgetStartDate && transactionClass.date <= currentBudget.budgetSummary.budgetEndDate) {
                // adding expenses to respective days

                addExpenseToBudgetDays(currentBudget, transactionClass, expense, income)
                currentBudget = getCurrentBudget()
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
    }

    /** Deletes a transaction, then updates the account balance and the active budget. */
    @Transaction
    suspend fun deleteTransactionAndPropagateChanges(transactionClass: TransactionClass) {
        delete(transactionClass)
        val expense = getTotalAmountForDateForBudgetOptTransactionWithoutFlow(transactionClass.date, EXPENSE, true)
        val income = getTotalAmountForDateForBudgetOptTransactionWithoutFlow(transactionClass.date, INCOME, true)

        recalculateBankBalance(transactionClass.bankAccountId, transactionClass.dateWithTime)

        var currentBudget = getCurrentBudget()
        if (currentBudget != null) {
            if (transactionClass.date >= currentBudget.budgetSummary.budgetStartDate && transactionClass.date <= currentBudget.budgetSummary.budgetEndDate) {
                // adding expenses to respective days

                addExpenseToBudgetDays(currentBudget, transactionClass, expense, income)
                currentBudget = getCurrentBudget()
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
    }

    /** Returns the transactions of an account. */
    @Query("SELECT * FROM transaction_table where bankAccountId == :bankAccountId")
    fun getTransactionListForBankAccountId(bankAccountId: Long): List<TransactionClass>

    /** Returns the transactions of a category. */
    @Query("SELECT * FROM transaction_table where categoryId == :categoryId")
    fun getTransactionListForCategoryId(categoryId: Long): List<TransactionClass>

    /** Deletes an account. */
    @Delete
    suspend fun delete(bankAccountsClass: BankAccountsClass)

    /** Deletes a category. */
    @Delete
    suspend fun delete(categoryClass: CategoryClass)

    /**
     * Moves the transactions of [firstBankAccount] to [secondBankAccount], deletes the first account and
     * recalculates the balance of the second.
     */
    @Transaction
    suspend fun migrateTransactionToAnotherBankAccountAndDeleteIt(
        firstBankAccount: BankAccountsClass,
        secondBankAccount: BankAccountsClass
    ) {
        val transactions = getTransactionListForBankAccountId(firstBankAccount.bankAccountId)
        transactions.forEach { update(it.copy(bankAccountId = secondBankAccount.bankAccountId)) }
        delete(firstBankAccount)
        transactions.maxOfOrNull { it.dateWithTime }?.let {
            recalculateBankBalance(secondBankAccount.bankAccountId, it)
        }
    }

    /** Deletes an account together with its transactions, then updates the active budget. */
    @Transaction
    suspend fun deleteBankAccountWithTransactions(bankAccount: BankAccountsClass) {
        val transactions = getTransactionListForBankAccountId(bankAccount.bankAccountId)
        delete(bankAccount)
        deleteTransactionsAndPropagateChanges(transactions)
    }

    /** Deletes a category together with its transactions, then updates account balances and the active budget. */
    @Transaction
    suspend fun deleteCategoryWithTransactions(categoryClass: CategoryClass) {
        val transactions = getTransactionListForCategoryId(categoryClass.categoryId)
        delete(categoryClass)
        deleteTransactionsAndPropagateChanges(transactions)
    }

    /** Deletes several transactions, then updates each affected account and budget day once. */
    @Transaction
    suspend fun deleteTransactionsAndPropagateChanges(transactions: List<TransactionClass>) {
        transactions.forEach { delete(it) }
        transactions.groupBy { it.bankAccountId }.forEach { (bankAccountId, entries) ->
            recalculateBankBalance(bankAccountId, entries.maxOf { it.dateWithTime })
        }

        val budget = getCurrentBudget() ?: return
        val budgetDates = budget.budgetSummary.budgetStartDate..budget.budgetSummary.budgetEndDate
        val affected = transactions.filter { it.date in budgetDates }.distinctBy { it.date }
        if (affected.isEmpty()) return
        affected.forEach {
            addExpenseToBudgetDays(
                budget,
                it,
                getTotalAmountForDateForBudgetOptTransactionWithoutFlow(it.date, EXPENSE, true),
                getTotalAmountForDateForBudgetOptTransactionWithoutFlow(it.date, INCOME, true)
            )
        }
        when (DistributionMethod.fromNumberToObject(budget.budgetSummary.restDistributionType)) {
            DistributionMethod.DEFAULT -> {}
            DistributionMethod.DISTRIBUTION -> evenDistributionLogicForBudget(getCurrentBudget())
            DistributionMethod.SPILLOVER -> spillOverDistributionLogicForBudget(getCurrentBudget())
        }
    }
}
