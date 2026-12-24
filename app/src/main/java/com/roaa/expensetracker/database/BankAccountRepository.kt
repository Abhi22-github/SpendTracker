package com.roaa.expensetracker.database

import com.roaa.expensetracker.model.BankAccountsClass
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class BankAccountRepository @Inject constructor(
    private val bankAccountsDao: BankAccountDao,
    private val transactionDao: TransactionDao
) {


    // below method is to read all category from database.
    val allBankAccountsExceptCash: Flow<List<BankAccountsClass>> =
        bankAccountsDao.allBankAccountsClassExceptCash
    val allBankAccounts: Flow<List<BankAccountsClass>> = bankAccountsDao.allBankAccountsClass

    /** Adds an account. */
    suspend fun insert(bankAccountsClass: BankAccountsClass) {
        bankAccountsDao.insert(bankAccountsClass)
    }

    /** Observes the account with the given [id]. */
    fun getSingleBankAccount(id: Long): Flow<BankAccountsClass> {
        return bankAccountsDao.getSingleBankAccount(id)
    }

    /** Moves all transactions of the first account to the second and deletes the first. */
    suspend fun migrateTransactions(firstBank: BankAccountsClass, secondBank: BankAccountsClass) {
        transactionDao.migrateTransactionToAnotherBankAccountAndDeleteIt(firstBank, secondBank)
    }

    /** Deletes an account together with its transactions. */
    suspend fun deleteBankAccountWithTransactions(bank: BankAccountsClass) {
        transactionDao.deleteBankAccountWithTransactions(bank)
    }

    /** Updates an account. */
    suspend fun update(bankAccountsClass: BankAccountsClass) {
        bankAccountsDao.update(bankAccountsClass)
    }

    /** Deletes an account. */
    suspend fun delete(bankAccountsClass: BankAccountsClass) {
        bankAccountsDao.delete(bankAccountsClass)
    }

    /** Deletes every account. */
    suspend fun deleteAllBankAccounts() {
        bankAccountsDao.deleteAllBankAccounts()
    }

    /** Adds an account and records its opening balance. */
    suspend fun insertWithDailyBalance(bankAccountsClass: BankAccountsClass) {
        bankAccountsDao.insertWithDailyBalance(bankAccountsClass)
    }
    /** Updates an account and records how its balance changed. */
    suspend fun updateWithDailyBalance(
        bankAccountsClass: BankAccountsClass,
        oldBankAccount: BankAccountsClass
    ) {
        bankAccountsDao.updateWithDailyBalance(bankAccountsClass,oldBankAccount)
    }
}