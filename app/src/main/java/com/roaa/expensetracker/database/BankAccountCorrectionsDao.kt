package com.roaa.expensetracker.database

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Update
import com.roaa.expensetracker.model.BankAmountCorrectionsClass

@Dao
interface BankAccountCorrectionsDao {
    // Normal
    /** Inserts a balance correction, replacing one with the same id, and returns its row id. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(bankAmountCorrectionsClass: BankAmountCorrectionsClass): Long

    /** Deletes a balance correction. */
    @Delete
    suspend fun delete(bankAmountCorrectionsClass: BankAmountCorrectionsClass)

    /** Updates a balance correction. */
    @Update
    suspend fun update(bankAmountCorrectionsClass: BankAmountCorrectionsClass)
}
