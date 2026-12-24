package com.roaa.expensetracker.database

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.roaa.expensetracker.database.databaseUtils.MIGRATION_1_2
import com.roaa.expensetracker.inMemoryDatabase
import com.roaa.expensetracker.redesign.data.MIGRATION_2_5
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MigrationTest {
    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
    private val name = "migration-test"

    private val firstTables = "'transaction_table','category_table','bank_accounts','budget_table','budget_day_table','bank_balance_corrections'"

    /** The tables of version 2, which are still the same today. Version 1 is those minus the columns the migration adds. */
    private fun createOld(version: Int) {
        context.deleteDatabase(name)
        val current = inMemoryDatabase(context)
        val statements = current.query(
            "SELECT sql FROM sqlite_master WHERE sql IS NOT NULL AND tbl_name IN ($firstTables) ORDER BY type DESC", null
        ).use { c -> generateSequence { if (c.moveToNext()) c.getString(0) else null }.toList() }
        current.close()
        val added = Regex("`(accountAddedTimestamp|balanceLastUpdatedTimeStamp|addedTimeStamp)` INTEGER NOT NULL, ")
        SQLiteDatabase.openOrCreateDatabase(context.getDatabasePath(name).also { it.parentFile!!.mkdirs() }, null).use { db ->
            statements.forEach { db.execSQL(if (version == 1) it.replace(added, "") else it) }
            val columns = if (version == 1) "" else "accountAddedTimestamp,balanceLastUpdatedTimeStamp,"
            val values = if (version == 1) "" else "5,6,"
            db.execSQL("INSERT INTO bank_accounts(${columns}bankAccountId,initialAmount,currentAmount,accountAddedDate,balanceLastUpdatedDate,bankName,cardColorNumber,cardIconNumber,accountType,isActive) VALUES(${values}7,'10','12.5',20250101,20250101,'Old bank',1,25,'PRIMARY',1)")
            db.version = version
        }
    }

    @Test
    fun version1DataSurvivesAndGetsTimestamps() = runBlocking {
        createOld(1)
        val before = System.currentTimeMillis()
        val db = Room.databaseBuilder(context, AppDatabase::class.java, name).addMigrations(MIGRATION_1_2, MIGRATION_2_5).build()
        val bank = db.bankAccountsDao().allBankAccountsClass.first().single()
        assertEquals("Old bank", bank.bankName)
        assertEquals("12.5", bank.currentAmount.toPlainString())
        assertTrue(bank.accountAddedTimestamp >= before)
        assertTrue(bank.balanceLastUpdatedTimeStamp >= before)
        db.close()
        context.deleteDatabase(name)
        Unit
    }

    /** Room compares every table with the entities when it opens, so this also checks the statements of the migration. */
    @Test
    fun version2DataSurvivesTheRedesign() = runBlocking {
        createOld(2)
        val db = Room.databaseBuilder(context, AppDatabase::class.java, name).addMigrations(MIGRATION_1_2, MIGRATION_2_5).build()
        val bank = db.bankAccountsDao().allBankAccountsClass.first().single()
        assertEquals("Old bank", bank.bankName)
        assertEquals(5L, bank.accountAddedTimestamp)
        assertTrue(db.redesignDao().bills().first().isEmpty())
        db.close()
        context.deleteDatabase(name)
        Unit
    }
}
