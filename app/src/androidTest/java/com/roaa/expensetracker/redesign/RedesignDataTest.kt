package com.roaa.expensetracker.redesign

import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.roaa.expensetracker.database.AppDatabase
import com.roaa.expensetracker.inMemoryDatabase
import com.roaa.expensetracker.model.BankAccountsClass
import com.roaa.expensetracker.redesign.data.AppActions
import com.roaa.expensetracker.redesign.data.Bill
import com.roaa.expensetracker.redesign.data.CategoryLimit
import com.roaa.expensetracker.redesign.data.MonthlyBudget
import com.roaa.expensetracker.redesign.data.PendingExpense
import com.roaa.expensetracker.redesign.data.PendingStatus
import com.roaa.expensetracker.redesign.data.Repeat
import com.roaa.expensetracker.redesign.data.TransactionExtra
import com.roaa.expensetracker.redesign.logic.Money
import com.roaa.expensetracker.redesign.system.Backup
import com.roaa.expensetracker.redesign.system.RestoreResult
import com.roaa.expensetracker.utilities.Constants.EXPENSE
import com.roaa.expensetracker.utilities.preferenceManger.PreferenceManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.LocalDateTime

/** The new database comes with the default categories and the Cash account, so this uses an account of its own. */
private const val ACCOUNT = 50L

@RunWith(AndroidJUnit4::class)
class RedesignDataTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private lateinit var db: AppDatabase
    private lateinit var actions: AppActions
    private lateinit var backup: Backup
    private val file = File(context.cacheDir, "test.backup")

    @Before
    fun setUp() = runBlocking {
        db = inMemoryDatabase(context)
        val prefs = PreferenceManager(context)
        actions = AppActions(db, prefs)
        backup = Backup(db, prefs, context)
        db.bankAccountsDao().insertWithDailyBalance(
            BankAccountsClass(ACCOUNT, "1000".toBigDecimal(), "1000".toBigDecimal(), 20261201, 0, 20261201, 0, "Savings", 1, 24, "PRIMARY", true)
        )
    }

    @After
    fun tearDown() {
        db.close()
        file.delete()
    }

    private suspend fun balance() = db.bankAccountsDao().allBankAccountsClass.first().single { it.bankAccountId == ACCOUNT }.currentAmount.toInt()
    private suspend fun transactions() = db.transactionDao().allTransactions().first()
    private suspend fun add() = actions.add(EXPENSE, "100".toBigDecimal(), " Tea ", LocalDateTime.of(2026, 12, 24, 10, 0), 1, ACCOUNT)

    @Test
    fun readingWhileExpensesAreSavedNeverMissesACategory() = runBlocking {
        val reader = launch(Dispatchers.IO) { while (isActive) transactions() }
        val watcher = launch(Dispatchers.IO) { db.transactionDao().allTransactions().collect {} }
        repeat(200) { actions.add(EXPENSE, "1".toBigDecimal(), "Tea", LocalDateTime.now(), it % 11 + 1L, ACCOUNT) }
        reader.cancel()
        watcher.cancel()
        assertEquals(200, transactions().size)
    }

    @Test
    fun undoPutsTheBalanceBack() = runBlocking {
        val id = add()
        assertEquals(900, balance())
        val saved = transactions().single().transaction
        assertEquals("Tea", saved.note)
        actions.save(TransactionExtra(id, "photo", null))
        actions.delete(saved)
        assertEquals(1000, balance())
        actions.restore(saved, TransactionExtra(id, "photo", null))
        assertEquals(900, balance())
        assertEquals(id, transactions().single().transaction.id)
        assertEquals("photo", db.redesignDao().transactionExtras().first().single().receiptPath)
    }

    @Test
    fun aBillIsPaidOnce() = runBlocking {
        val id = actions.save(Bill(0, "Rent", "400".toBigDecimal(), EXPENSE, Repeat.MONTHLY.name, 20270131, 31, 1, ACCOUNT, true))
        assertNotNull(actions.markPaid(id, 20270131))
        assertNull(actions.markPaid(id, 20270131))
        assertEquals(600, balance())
        assertEquals(20270228L, db.redesignDao().bills().first().single().nextDue)
    }

    @Test
    fun aBankMessageIsAddedOnce() = runBlocking {
        val pending = PendingExpense(0, "349".toBigDecimal(), "City Cafe", "text", "21", 29_000_000, 1, PendingStatus.NEW.name)
        val id = db.redesignDao().insert(pending)
        assertEquals(-1L, db.redesignDao().insert(pending))
        assertNotNull(actions.addPending(pending.copy(id = id), ACCOUNT))
        assertNull(actions.addPending(pending.copy(id = id), ACCOUNT))
        assertEquals("City Cafe", transactions().single().transaction.note)
    }

    @Test
    fun aBudgetReplacesLaterOnes() = runBlocking {
        actions.saveBudget(MonthlyBudget(202612, "500".toBigDecimal(), 80), mapOf(1L to "50".toBigDecimal()))
        actions.saveBudget(MonthlyBudget(202611, "700".toBigDecimal(), 80), mapOf(1L to "70".toBigDecimal()))
        assertEquals(listOf(202611), db.redesignDao().budgets().first().map { it.effectiveMonth })
        assertEquals(listOf(CategoryLimit(1, 202611, "70".toBigDecimal())), db.redesignDao().limits().first())
    }

    @Test
    fun aBackupBringsEverythingBack() = runBlocking {
        val id = add()
        actions.save(TransactionExtra(id, "photo", null))
        actions.save(Bill(0, "Rent", "400.50".toBigDecimal(), EXPENSE, Repeat.MONTHLY.name, 20270105, 5, 1, ACCOUNT, true))
        val before = transactions()
        val bills = db.redesignDao().bills().first()
        val uri = Uri.fromFile(file)
        assertEquals(true, backup.write(uri, "secret1"))
        assertEquals(false, String(file.readBytes(), Charsets.ISO_8859_1).contains("Rent"))

        actions.delete(before.single().transaction)
        actions.delete(bills.single())
        assertEquals(RestoreResult.WRONG_PASSWORD, backup.restore(uri, "secret2"))
        assertEquals(0, transactions().size)
        assertEquals(RestoreResult.DONE, backup.restore(uri, "secret1"))
        assertEquals(before, transactions())
        assertEquals(bills, db.redesignDao().bills().first())
        assertEquals(900, balance())
        assertNull(db.redesignDao().transactionExtras().first().single().receiptPath)

        file.writeText("something else")
        assertEquals(RestoreResult.NOT_A_BACKUP, backup.restore(uri, "secret1"))
        assertEquals(before, transactions())
    }

    @Test
    fun rupeesAreGroupedInLakhs() {
        val money = Money("INR", "₹", "IN")
        assertEquals("₹1,40,300", money.format("140300".toBigDecimal()))
        assertEquals("₹12.50", money.format("12.5".toBigDecimal()))
        assertEquals("+₹500", money.format("500".toBigDecimal(), isIncome = true))
    }
}
