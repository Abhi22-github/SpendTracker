package com.roaa.expensetracker.database

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.roaa.expensetracker.model.BankAccountsClass
import com.roaa.expensetracker.model.BankAmountCorrectionsClass
import com.roaa.expensetracker.utilities.toLong
import kotlinx.coroutines.flow.Flow
import java.math.BigDecimal
import java.time.LocalDate

@Dao
interface BankAccountDao {
    /** Inserts an account, replacing one with the same id, and returns its row id. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(bankAccountsClass: BankAccountsClass): Long

    /** Deletes an account. */
    @Delete
    suspend fun delete(bankAccountsClass: BankAccountsClass)

    /** Updates an account. */
    @Update
    suspend fun update(bankAccountsClass: BankAccountsClass)

    /** Observes the account with the given [id]. */
    @Query("SELECT * FROM bank_accounts WHERE bankAccountId = :id")
    fun getSingleBankAccount(id: Long): Flow<BankAccountsClass>

    /** Deletes every account. */
    @Query("DELETE FROM bank_accounts")
    suspend fun deleteAllBankAccounts()

    @get:Query("SELECT * FROM bank_accounts WHERE isActive == 1")
    val allBankAccountsClass: Flow<List<BankAccountsClass>>

    @get:Query("SELECT * FROM bank_accounts WHERE accountType != 'CASH' AND isActive == 1")
    val allBankAccountsClassExceptCash: Flow<List<BankAccountsClass>>


    //Transaction Supporting
    /** Returns the total for [date] (yyyyMMdd) and [type], or null when there are no transactions. */
    @Query("SELECT SUM(amount) FROM transaction_table where date = :date and type = :type")
    suspend fun getTotalAmountForDate(date: Long, type: String): BigDecimal?

    /** Inserts a balance correction and returns its row id. */
    @Insert
    suspend fun insert(bankAmountCorrectionsClass: BankAmountCorrectionsClass): Long


    //Transactions
    /** Inserts an account and records its opening balance as a correction. */
    @Transaction
    suspend fun insertWithDailyBalance(bankAccountsClass: BankAccountsClass) {
        val id = insert(bankAccountsClass)
        val dailyBalance = BankAmountCorrectionsClass(
            id = 0,
            bankAccountId = id,
            date = LocalDate.now().toLong(),
            finalAmount = bankAccountsClass.currentAmount,
            difference = bankAccountsClass.currentAmount.minus(bankAccountsClass.initialAmount),
            startingAmount = BigDecimal.ZERO,
            addedTimeStamp = System.currentTimeMillis(),
        )
        insert(dailyBalance)
    }

    /** Updates an account and records the balance change since [oldBankAccount] as a correction. */
    @Transaction
    suspend fun updateWithDailyBalance(
        bankAccountsClass: BankAccountsClass,
        oldBankAccount: BankAccountsClass
    ) {
        update(bankAccountsClass)
        val dailyBalance = BankAmountCorrectionsClass(
            id = 0,
            bankAccountId = bankAccountsClass.bankAccountId,
            date = LocalDate.now().toLong(),
            finalAmount = bankAccountsClass.currentAmount,
            difference = bankAccountsClass.currentAmount.minus(oldBankAccount.currentAmount),
            startingAmount = BigDecimal.ZERO,
            addedTimeStamp = System.currentTimeMillis(),
        )
        insert(dailyBalance)
    }



}
