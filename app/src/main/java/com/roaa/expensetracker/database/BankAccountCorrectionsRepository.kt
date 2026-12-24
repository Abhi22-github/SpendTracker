package com.roaa.expensetracker.database

import com.roaa.expensetracker.model.BankAmountCorrectionsClass
import javax.inject.Inject

class BankAccountCorrectionsRepository @Inject constructor(private val bankAccountCorrectionsDao: BankAccountCorrectionsDao) {


    /** Adds a balance correction. */
    suspend fun insert(bankAmountCorrectionsClass: BankAmountCorrectionsClass) {
        bankAccountCorrectionsDao.insert(bankAmountCorrectionsClass)
    }

    /** Updates a balance correction. */
    suspend fun update(bankAmountCorrectionsClass: BankAmountCorrectionsClass) {
        bankAccountCorrectionsDao.update(bankAmountCorrectionsClass)
    }

    /** Deletes a balance correction. */
    suspend fun delete(bankAmountCorrectionsClass: BankAmountCorrectionsClass) {
        bankAccountCorrectionsDao.delete(bankAmountCorrectionsClass)
    }


}
