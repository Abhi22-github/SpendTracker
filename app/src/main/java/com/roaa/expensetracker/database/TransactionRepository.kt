package com.roaa.expensetracker.database

import com.roaa.expensetracker.database.relations.TransactionWithDetails
import com.roaa.expensetracker.model.TransactionClass
import com.roaa.expensetracker.model.uiDataModels.InfoStatClass
import com.roaa.expensetracker.model.uiDataModels.TotalAmountClass
import com.roaa.expensetracker.model.uiDataModels.TotalExpenseIncomeClass
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.math.BigDecimal
import javax.inject.Inject

class TransactionRepository @Inject constructor(private val transactionDao: TransactionDao) {


    val allTransactions: Flow<List<TransactionWithDetails>> = transactionDao.allTransactions

    /** Adds a transaction without updating balances or budgets. */
    suspend fun insert(transactionClass: TransactionClass) {
        transactionDao.insert(transactionClass)
    }

    /** Adds a transaction and updates the account balance and active budget. */
    suspend fun insertAndPropagateChanges(transactionClass: TransactionClass) {
        transactionDao.addTransactionAndPropagateChanges(transactionClass)
    }

    /** Updates a transaction and the balances and budget days it affects. */
    suspend fun updateAndPropagateChanges(transactionClass: TransactionClass) {
        transactionDao.updateTransactionAndPropagateChanges(transactionClass)
    }

    /** Saves whether a transaction counts towards the budget and updates the active budget. */
    suspend fun updateForBudgetSwitchAndPropagateChanges(transactionClass: TransactionClass) {
        transactionDao.updateTransactionOnlyForBudgetSwitchAndPropagateChanges(transactionClass)
    }

    /** Deletes a transaction and updates the account balance and active budget. */
    suspend fun deleteAndPropagateChanges(transactionClass: TransactionClass) {
        transactionDao.deleteTransactionAndPropagateChanges(transactionClass)
    }

    /** Updates a transaction without updating balances or budgets. */
    suspend fun update(transactionClass: TransactionClass) {
        transactionDao.update(transactionClass)
    }

    /** Deletes a transaction without updating balances or budgets. */
    suspend fun delete(transactionClass: TransactionClass) {
        transactionDao.delete(transactionClass)
    }

    /** Observes the transactions between two dates (yyyyMMdd), newest first. */
    fun getTotalTransactionForPeriod(
        startDate: Long,
        endDate: Long
    ): Flow<List<TransactionWithDetails>> {
        return transactionDao.getAllTransactionsForPeriod(startDate, endDate)
    }

    /** Observes the expense or income total between two dates (yyyyMMdd). */
    fun getTotalAmountByDateRangeAndCategoryType(
        startDate: Long,
        endDate: Long,
        categoryType: String
    ): Flow<TotalAmountClass> {
        return transactionDao.getTotalAmountByDateRangeAndCategoryType(
            startDate,
            endDate,
            categoryType
        )
    }

    /**
     * Observes the expense or income total between two dates (yyyyMMdd).
     *
     * @param budgetStatus true to count only transactions included in the budget, false for the excluded ones
     */
    fun getTotalAmountByDateRangeCategoryTypeAndBudgetStatus(
        startDate: Long,
        endDate: Long,
        categoryType: String,
        budgetStatus: Boolean
    ): Flow<TotalAmountClass> {
        return transactionDao.getTotalAmountByDateRangeCategoryTypeAndBudgetStatus(
            startDate,
            endDate,
            categoryType,
            budgetStatus
        )
    }

    /** Observes the total for [date] (yyyyMMdd) and [type], or 0 when there are no transactions. */
    fun getTotalAmountForDate(date: Long, type: String): Flow<BigDecimal> {
        return transactionDao.getTotalAmountForDate(date, type).map { it ?: BigDecimal.ZERO }
    }

    /** Observes the total for [date] (yyyyMMdd) and [type], leaving out the latest transaction. */
    fun getTotalAmountForDateExcludingLast(date: Long, type: String): Flow<BigDecimal> {
        return transactionDao.getTotalAmountForDateExcludingLast(date, type).map { it ?: BigDecimal.ZERO }
    }

    /** Observes the transactions of an account. */
    fun getTransactionListForBankAccountId(bankAccountId: Long): Flow<List<TransactionWithDetails>> {
        return transactionDao.getAllTransactionForBankAccountId(bankAccountId)
    }

    /** Observes expense and income per day between two dates (yyyyMMdd). */
    fun getListOfTotalAmountPerDayForRange(
        startDate: Long,
        endDate: Long
    ): Flow<List<TotalExpenseIncomeClass>> {
        return transactionDao.getListOfTotalAmountPerDayForRange(startDate, endDate)
    }

    /** Observes expense and income of one account per day between two dates (yyyyMMdd). */
    fun getListOfTotalAmountPerDayForRangeForBankAccountId(
        startDate: Long,
        endDate: Long,
        bankAccountId: Long
    ): Flow<List<TotalExpenseIncomeClass>> {
        return transactionDao.getListOfTotalAmountPerDayForRangeForBankAccountId(
            startDate,
            endDate,
            bankAccountId
        )
    }

    /** Observes the number of transactions and the totals of a category between two dates (yyyyMMdd). */
    fun getSpecificCategoryStatistics(
        categoryId: Long,
        startDate: Long,
        endDate: Long
    ): Flow<InfoStatClass> {
        return transactionDao.getSpecificCategoryStatistics(categoryId, startDate, endDate)
    }

    /** Observes the number of transactions and the totals of an account between two dates (yyyyMMdd). */
    fun getSpecificBankStatistics(
        bankId: Long,
        startDate: Long,
        endDate: Long
    ): Flow<InfoStatClass> {
        return transactionDao.getSpecificBankStatistics(bankId, startDate, endDate)
    }

    /** Observes the transactions on [date] (yyyyMMdd), newest first. */
    fun getAllTransactionsForDate(date: Long): Flow<List<TransactionWithDetails>> {
        return transactionDao.getAllTransactionsForDate(date)
    }

    /** Deletes every transaction. */
    suspend fun deleteAllTransaction() {
        transactionDao.deleteAllTransaction()
    }
}
