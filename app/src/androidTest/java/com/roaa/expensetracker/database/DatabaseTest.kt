package com.roaa.expensetracker.database

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.roaa.expensetracker.database.relations.BudgetWithDayDetails
import com.roaa.expensetracker.inMemoryDatabase
import com.roaa.expensetracker.model.BankAccountsClass
import com.roaa.expensetracker.model.BankAmountCorrectionsClass
import com.roaa.expensetracker.model.BudgetDayModelClass
import com.roaa.expensetracker.model.BudgetModelClass
import com.roaa.expensetracker.model.CategoryClass
import com.roaa.expensetracker.model.TransactionClass
import com.roaa.expensetracker.utilities.Constants.CASH
import com.roaa.expensetracker.utilities.Constants.EXPENSE
import com.roaa.expensetracker.utilities.Constants.INCOME
import com.roaa.expensetracker.utilities.Constants.PRIMARY
import com.roaa.expensetracker.utilities.toLong
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.math.BigDecimal
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class DatabaseTest {
    private lateinit var db: AppDatabase
    private lateinit var transactions: TransactionDao
    private lateinit var banks: BankAccountDao
    private lateinit var categories: CategoryDao
    private lateinit var budgets: BudgetDao
    private lateinit var budgetDays: BudgetDayDao

    private val defaultBank = BankAccountsClass(
        1, BigDecimal.ZERO, BigDecimal.ZERO, 20250101, 1735689600000, 20250101, 1735689600000, "Cash", 1, 25, CASH, isActive = true
    )
    private val today: LocalDate = LocalDate.now()
    private val opened = 1_000_000L
    private val hour = 3_600_000L

    @Before
    fun setUp() {
        db = inMemoryDatabase(InstrumentationRegistry.getInstrumentation().targetContext)
        transactions = db.transactionDao()
        banks = db.bankAccountsDao()
        categories = db.categoryDao()
        budgets = db.budgetDao()
        budgetDays = db.budgetDayDao()
        runBlocking {
            banks.insert(account(10, "1000"))
            banks.insert(account(11, "500"))
        }
    }

    @After
    fun tearDown() = db.close()

    private fun account(id: Long, amount: String) = defaultBank.copy(
        bankAccountId = id, bankName = "Bank $id", accountType = PRIMARY,
        initialAmount = BigDecimal(amount), currentAmount = BigDecimal(amount),
        balanceLastUpdatedTimeStamp = opened
    )

    private fun entry(
        id: Long, amount: String, day: LocalDate = today, atHour: Int = 1,
        type: String = EXPENSE, bankId: Long = 10, categoryId: Long = 1
    ) = TransactionClass(id, type, BigDecimal(amount), "n$id", opened + atHour * hour, day.toLong(), true, categoryId, bankId)

    private fun assertAmount(expected: String, actual: BigDecimal?) =
        assertEquals("expected $expected but was $actual", 0, BigDecimal(expected).compareTo(actual))

    private suspend fun balance(id: Long = 10) = banks.getSingleBankAccount(id).first().currentAmount

    private suspend fun budget(method: Int, start: LocalDate, days: Int, perDay: Int = 100): BudgetWithDayDetails {
        budgets.insertWithDayDetails(budgetRow(method, start, days, perDay), dates(start, days))
        return current()
    }

    private fun dates(start: LocalDate, days: Int) = (0 until days).map { start.plusDays(it.toLong()).toLong() }

    private fun budgetRow(method: Int, start: LocalDate, days: Int, perDay: Int = 100) = BudgetModelClass(
        0, BigDecimal(perDay * days), BigDecimal(perDay), days.toLong(), start.toLong(),
        start.plusDays(days - 1L).toLong(), method, BigDecimal(80), true
    )

    private suspend fun current() = budgets.getCurrentBudgetWithDays().first()!!
    private suspend fun dayAmounts() =
        current().budgetAllDays.sortedBy { it.date }.map { it.budgetAmount.toDouble() }
    private suspend fun day(date: LocalDate) = current().budgetAllDays.first { it.date == date.toLong() }

    // ---- defaults ----

    @Test
    fun newDatabaseHasDefaultCategoriesAndCash() = runBlocking {
        val fresh = inMemoryDatabase(InstrumentationRegistry.getInstrumentation().targetContext)
        assertEquals(11, fresh.categoryDao().getOnlyExpenseCategories(EXPENSE).first().size)
        assertEquals(6, fresh.categoryDao().getOnlyIncomeCategories(INCOME).first().size)
        assertEquals(listOf("Cash"), fresh.bankAccountsDao().allBankAccountsClass.first().map { it.bankName })
        assertTrue(fresh.bankAccountsDao().allBankAccountsClassExceptCash.first().isEmpty())
        fresh.close()
    }

    // ---- balances ----

    @Test
    fun addEditAndDeleteKeepTheBankBalance() = runBlocking {
        transactions.addTransactionAndPropagateChanges(entry(1, "200"))
        assertAmount("800", balance())
        transactions.addTransactionAndPropagateChanges(entry(2, "50", atHour = 2, type = INCOME))
        assertAmount("850", balance())
        transactions.updateTransactionAndPropagateChanges(entry(2, "70", atHour = 2, type = INCOME))
        assertAmount("870", balance())
        transactions.deleteTransactionAndPropagateChanges(entry(2, "70", atHour = 2, type = INCOME))
        assertAmount("800", balance())
    }

    @Test
    fun movingATransactionUpdatesBothBanks() = runBlocking {
        transactions.addTransactionAndPropagateChanges(entry(1, "200"))
        transactions.updateTransactionAndPropagateChanges(entry(1, "200", bankId = 11))
        assertAmount("1000", balance(10))
        assertAmount("300", balance(11))
    }

    @Test
    fun entriesOlderThanTheAccountDoNotChangeItsBalance() = runBlocking {
        val old = entry(1, "200", atHour = -5)
        transactions.addTransactionAndPropagateChanges(old)
        transactions.updateTransactionAndPropagateChanges(old.copy(amount = BigDecimal(300)))
        transactions.deleteTransactionAndPropagateChanges(old)
        assertAmount("1000", balance())
    }

    @Test
    fun backDatedEntryKeepsLaterEntriesInTheBalance() = runBlocking {
        transactions.addTransactionAndPropagateChanges(entry(1, "200", atHour = 10))
        transactions.addTransactionAndPropagateChanges(entry(2, "100", atHour = 5))
        assertAmount("700", balance())
    }

    @Test
    fun movingBetweenBanksUsesEachBanksOwnStartingPoint() = runBlocking {
        banks.update(account(11, "500").copy(balanceLastUpdatedTimeStamp = opened + 4 * hour))
        transactions.addTransactionAndPropagateChanges(entry(1, "200", atHour = 1))
        transactions.addTransactionAndPropagateChanges(entry(2, "100", atHour = 5))
        transactions.updateTransactionAndPropagateChanges(entry(2, "100", atHour = 5, bankId = 11))
        assertAmount("800", balance(10))
        assertAmount("400", balance(11))
    }

    @Test
    fun movingAnEntryBeforeTheAccountStartedRestoresTheBalance() = runBlocking {
        transactions.addTransactionAndPropagateChanges(entry(1, "200"))
        transactions.updateTransactionAndPropagateChanges(entry(1, "200", atHour = -5))
        assertAmount("1000", balance())
    }

    // ---- queries ----

    @Test
    fun totalsAndStatistics() = runBlocking {
        val yesterday = today.minusDays(1)
        transactions.insert(entry(1, "10.5", atHour = 1))
        transactions.insert(entry(2, "20", atHour = 2, categoryId = 2))
        transactions.insert(entry(3, "100", atHour = 3, type = INCOME, categoryId = 16))
        transactions.insert(entry(4, "7", yesterday, atHour = 0, bankId = 11))
        val from = yesterday.toLong()
        val to = today.toLong()

        assertAmount("30.5", transactions.getTotalAmountForDate(to, EXPENSE).first())
        assertAmount("0", transactions.getTotalAmountForDate(20000101, EXPENSE).first())
        assertAmount("10.5", db.transactionDao().getTotalAmountForDateExcludingLast(to, EXPENSE).first())
        assertAmount("37.5", transactions.getTotalAmountByDateRangeAndCategoryType(from, to, EXPENSE).first().totalAmount)
        assertAmount("37.5", transactions.getTotalAmountByDateRangeCategoryTypeAndBudgetStatus(from, to, EXPENSE, true).first().totalAmount)
        val perDay = transactions.getListOfTotalAmountPerDayForRange(from, to).first().associateBy { it.date }
        assertAmount("7", perDay[from]!!.totalExpense)
        assertAmount("100", perDay[to]!!.totalIncome)
        assertEquals(1, transactions.getListOfTotalAmountPerDayForRangeForBankAccountId(from, to, 11).first().size)
        assertEquals(1, transactions.getSpecificCategoryStatistics(2, from, to).first().transactionCount)
        assertEquals(3, transactions.getSpecificBankStatistics(10, from, to).first().transactionCount)
        assertEquals(listOf(3L, 2L, 1L, 4L), transactions.allTransactions().first().map { it.transaction.id })
        assertEquals(3, transactions.getAllTransactionsForDate(to).first().size)
        assertEquals(4, transactions.getAllTransactionsForPeriod(from, to).first().size)
        assertEquals("Bank 11", transactions.getAllTransactionForBankAccountId(11).first().single().BankAccount.bankName)

        transactions.update(entry(1, "11"))
        transactions.delete(entry(2, "20"))
        assertAmount("11", transactions.getTotalAmountForDate(to, EXPENSE).first())
        transactions.deleteAllTransaction()
        assertTrue(transactions.allTransactions().first().isEmpty())
    }

    @Test
    fun rangeTotalWithoutEntriesIsZero() = runBlocking {
        assertAmount("0", transactions.getTotalAmountByDateRangeAndCategoryType(1, 2, EXPENSE).first().totalAmount)
        assertAmount("0", transactions.getTotalAmountByDateRangeCategoryTypeAndBudgetStatus(1, 2, EXPENSE, false).first().totalAmount)
    }

    @Test
    fun statisticsWithoutEntriesAreZero() = runBlocking {
        assertAmount("0", transactions.getSpecificCategoryStatistics(1, 1, 2).first().totalExpense)
        assertAmount("0", transactions.getSpecificBankStatistics(1, 1, 2).first().totalExpense)
    }

    // ---- banks and categories ----

    @Test
    fun bankCanBeDeletedWithOrWithoutItsTransactions() = runBlocking {
        transactions.insert(entry(1, "5", bankId = 10))
        transactions.migrateTransactionToAnotherBankAccountAndDeleteIt(account(10, "1000"), account(11, "500"))
        assertEquals(11L, transactions.allTransactions().first().single().transaction.bankAccountId)
        assertEquals(listOf(11L), banks.allBankAccountsClassExceptCash.first().map { it.bankAccountId })
        transactions.deleteBankAccountWithTransactions(account(11, "500"))
        assertTrue(transactions.allTransactions().first().isEmpty())
        banks.update(defaultBank.copy(isActive = false))
        assertTrue(banks.allBankAccountsClass.first().isEmpty())
        banks.delete(defaultBank)
        banks.insert(account(12, "1"))
        banks.deleteAllBankAccounts()
        assertTrue(banks.allBankAccountsClass.first().isEmpty())
    }

    @Test
    fun migratingAnAccountUpdatesTheTargetBalance() = runBlocking {
        transactions.addTransactionAndPropagateChanges(entry(1, "200", bankId = 10))
        transactions.addTransactionAndPropagateChanges(entry(2, "50", atHour = 2, type = INCOME, bankId = 10))
        transactions.addTransactionAndPropagateChanges(entry(3, "30", bankId = 11))
        transactions.migrateTransactionToAnotherBankAccountAndDeleteIt(account(10, "1000"), account(11, "500"))
        assertAmount("320", balance(11))
    }

    @Test
    fun migratingAnEmptyAccountKeepsTheTargetBalance() = runBlocking {
        transactions.addTransactionAndPropagateChanges(entry(1, "30", bankId = 11))
        transactions.migrateTransactionToAnotherBankAccountAndDeleteIt(account(10, "1000"), account(11, "500"))
        assertAmount("470", balance(11))
    }

    @Test
    fun deletingACategoryWithItsTransactionsUpdatesBalancesAndBudget() = runBlocking {
        for (method in 1..3) {
            db.budgetDao().deleteAllBudget()
            val pets = CategoryClass(50, "Pets", 1, 1, EXPENSE, true)
            categories.insert(pets)
            val tomorrow = today.plusDays(1)
            budget(method, today, 3)
            val before = dayAmounts()
            transactions.addTransactionAndPropagateChanges(entry(1, "40", categoryId = 50))
            transactions.addTransactionAndPropagateChanges(entry(2, "60", tomorrow, atHour = 2, categoryId = 50, bankId = 11))
            transactions.addTransactionAndPropagateChanges(entry(3, "10", tomorrow, atHour = 3))
            transactions.deleteCategoryWithTransactions(pets)
            assertEquals(listOf(3L), transactions.allTransactions().first().map { it.transaction.id })
            assertAmount("990", balance(10))
            assertAmount("500", balance(11))
            assertAmount("0", day(today).totalExpense)
            assertAmount("10", day(tomorrow).totalExpense)
            assertEquals(before.first(), dayAmounts().first(), 0.0)
            transactions.deleteTransactionAndPropagateChanges(entry(3, "10", tomorrow, atHour = 3))
            assertEquals(before, dayAmounts())
        }
    }

    @Test
    fun deletingAnAccountWithItsTransactionsUpdatesTheBudget() = runBlocking {
        budget(3, today, 3)
        transactions.addTransactionAndPropagateChanges(entry(1, "40"))
        transactions.deleteBankAccountWithTransactions(account(10, "1000"))
        assertAmount("0", day(today).totalExpense)
        assertEquals(listOf(100.0, 200.0, 300.0), dayAmounts())
    }

    @Test
    fun balanceEditsAreRecordedAsCorrections() = runBlocking {
        banks.insertWithDailyBalance(account(20, "100"))
        banks.updateWithDailyBalance(account(20, "160"), account(20, "100"))
        db.query("SELECT difference, finalAmount FROM bank_balance_corrections ORDER BY id", null).use {
            assertEquals(2, it.count)
            it.moveToFirst(); assertAmount("0", BigDecimal(it.getString(0)))
            it.moveToNext(); assertAmount("60", BigDecimal(it.getString(0)))
            assertAmount("160", BigDecimal(it.getString(1)))
        }
        val corrections = db.dailyBalanceDao()
        val row = BankAmountCorrectionsClass(50, 20, 1, 1, BigDecimal.ONE, BigDecimal.ONE, BigDecimal.ONE)
        fun count() = db.query("SELECT 1 FROM bank_balance_corrections WHERE date = 2", null).use { it.count }
        corrections.insert(row)
        corrections.update(row.copy(date = 2))
        assertEquals(1, count())
        corrections.delete(row)
        assertEquals(0, count())
    }

    @Test
    fun categoryCanBeDeletedWithOrWithoutItsTransactions() = runBlocking {
        val pets = CategoryClass(50, "Pets", 1, 1, EXPENSE, true)
        val toys = pets.copy(categoryId = 51, categoryName = "Toys")
        categories.insert(pets)
        categories.insert(toys)
        transactions.insert(entry(1, "5", categoryId = 50))
        categories.migrateTransactionToAnotherCategoryAndDeleteIt(pets, toys)
        assertEquals("Toys", transactions.allTransactions().first().single().category.categoryName)
        assertFalse(categories.allCategory.first().contains(pets))
        transactions.deleteCategoryWithTransactions(toys)
        assertTrue(transactions.allTransactions().first().isEmpty())

        val bills = categories.getOnlyExpenseCategories(EXPENSE).first().first { it.categoryName == "Bills" }
        categories.update(bills.apply { isActive = false })
        assertEquals(10, categories.getOnlyExpenseCategories(EXPENSE).first().size)
        categories.delete(bills)
        assertEquals(6, categories.getOnlyExpenseCategories(INCOME).first().size)
        categories.deleteAllCategory()
        assertTrue(categories.allCategory.first().isEmpty())
    }

    // ---- budgets ----

    @Test
    fun newBudgetPicksUpExistingSpending() = runBlocking {
        transactions.insert(entry(1, "30"))
        transactions.insert(entry(2, "9", type = INCOME))
        budget(1, today, 3)
        assertEquals(listOf(100.0, 100.0, 100.0), dayAmounts())
        assertAmount("30", day(today).totalExpense)
        assertAmount("9", day(today).totalIncome)
    }

    @Test
    fun defaultBudgetTracksAddsEditsAndDeletes() = runBlocking {
        budget(1, today, 3)
        transactions.addTransactionAndPropagateChanges(entry(1, "40"))
        assertAmount("40", day(today).totalExpense)
        transactions.updateTransactionAndPropagateChanges(entry(1, "60", today.plusDays(1)))
        assertAmount("0", day(today).totalExpense)
        assertAmount("60", day(today.plusDays(1)).totalExpense)
        transactions.deleteTransactionAndPropagateChanges(entry(1, "60", today.plusDays(1)))
        assertAmount("0", day(today.plusDays(1)).totalExpense)
        transactions.addTransactionAndPropagateChanges(entry(2, "40", today.plusDays(30)))
        assertAmount("0", current().budgetAllDays.fold(BigDecimal.ZERO) { a, d -> a + d.totalExpense })
        assertEquals(listOf(100.0, 100.0, 100.0), dayAmounts())
    }

    @Test
    fun evenDistributionSharesWhatIsLeftOverTheRemainingDays() = runBlocking {
        val start = today.minusDays(2)
        budget(2, start, 4)
        transactions.addTransactionAndPropagateChanges(entry(1, "40", start))
        assertEquals(listOf(100.0, 120.0, 180.0, 180.0), dayAmounts())
        transactions.updateTransactionAndPropagateChanges(entry(1, "70", start))
        assertEquals(listOf(100.0, 110.0, 165.0, 165.0), dayAmounts())
        transactions.updateTransactionOnlyForBudgetSwitchAndPropagateChanges(entry(1, "70", start).copy(includeInRespectiveBudget = false))
        assertAmount("0", day(start).totalExpense)
        transactions.deleteTransactionAndPropagateChanges(entry(1, "70", start))
        assertEquals(200.0, dayAmounts().last(), 0.0)
    }

    @Test
    fun spilloverCarriesTheRestToTheNextDayAndResetsAfterOverspending() = runBlocking {
        budget(3, today, 4)
        assertEquals(listOf(100.0, 200.0, 300.0, 400.0), dayAmounts())
        transactions.addTransactionAndPropagateChanges(entry(1, "40"))
        assertEquals(listOf(100.0, 160.0, 260.0, 360.0), dayAmounts())
        transactions.updateTransactionAndPropagateChanges(entry(1, "150"))
        assertEquals(listOf(100.0, 100.0, 200.0, 300.0), dayAmounts())
        transactions.updateTransactionOnlyForBudgetSwitchAndPropagateChanges(entry(1, "150").copy(includeInRespectiveBudget = false))
        assertEquals(listOf(100.0, 200.0, 300.0, 400.0), dayAmounts())
        transactions.deleteTransactionAndPropagateChanges(entry(1, "150"))
        assertEquals(listOf(100.0, 200.0, 300.0, 400.0), dayAmounts())
    }

    @Test
    fun editingABudgetAddsAndRemovesDays() = runBlocking {
        for (method in 1..3) {
            db.budgetDao().deleteAllBudget()
            budgetDays.deleteAllBudgetDays()
            val old = budget(method, today, 3)
            val changed = budgetRow(method, today.plusDays(1), 4, 50).copy(budgetId = old.budgetSummary.budgetId)
            budgets.updateWithDayDetails(changed, dates(today.plusDays(1), 4), old.budgetAllDays)
            assertEquals(dates(today.plusDays(1), 4), current().budgetAllDays.map { it.date }.sorted())
            assertEquals(50.0, dayAmounts().first(), 0.0)
        }
    }

    @Test
    fun distributionCanBeResetToDefault() = runBlocking {
        val spill = budget(3, today, 3)
        db.budgetDao().defaultDistributionLogicForBudget(spill)
        assertEquals(listOf(100.0, 100.0, 100.0), dayAmounts())
        db.budgetDao().spillOverDistributionLogicForBudget(current())
        db.transactionDao().defaultDistributionLogicForBudget(current())
        assertEquals(listOf(100.0, 100.0, 100.0), dayAmounts())
    }

    @Test
    fun budgetCrud() = runBlocking {
        val id = budgets.insert(budgetRow(1, today, 2))
        val saved = budgets.getCurrentBudget.first()
        assertEquals(id, saved.budgetId)
        assertEquals(saved, db.budgetDao().getBudgetById(id))
        budgets.update(saved.copy(isActive = false))
        assertNull(budgets.getCurrentBudgetWithDays().first())
        assertEquals(1, budgets.allBudget.first().size)
        budgets.delete(saved)
        assertNull(budgets.getBudgetWithDays(id).first())
        budgets.insert(saved)
        budgets.deleteAllBudget()
        assertTrue(budgets.allBudget.first().isEmpty())

        val row = BudgetDayModelClass(5, 7, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, 0, 0, 0)
        budgetDays.insert(row)
        budgetDays.budgetSpecificDays(1, 10)
        assertEquals(1, db.budgetDayDao().budgetSpecificDays(1, 10).first().size)
        budgetDays.update(row.copy(date = 8))
        assertEquals(8L, budgetDays.allDays.first().single().date)
        budgetDays.delete(row)
        assertTrue(budgetDays.allDays.first().isEmpty())
    }

    @Test
    fun usageAlertStaysQuietBelowTheThreshold() = runBlocking {
        budget(1, today, 3)
        assertFalse(db.transactionDao().addTransactionAndPropagateChanges(entry(1, "20")))
    }

    @Test
    fun usageAlertFiresOnceTheThresholdIsPassed() = runBlocking {
        budget(1, today, 3)
        db.transactionDao().addTransactionAndPropagateChanges(entry(1, "290"))
        assertTrue(db.transactionDao().addTransactionAndPropagateChanges(entry(2, "1", atHour = 2)))
    }

    @Test
    fun usageAlertFiresForTheEntryThatPassesTheThreshold() = runBlocking {
        budget(1, today, 3)
        assertTrue(db.transactionDao().addTransactionAndPropagateChanges(entry(1, "290")))
    }

    @Test
    fun deletingAnExpenseKeepsTheIncomeOfThatDay() = runBlocking {
        budget(1, today, 3)
        transactions.addTransactionAndPropagateChanges(entry(1, "40"))
        transactions.addTransactionAndPropagateChanges(entry(2, "500", type = INCOME))
        transactions.deleteTransactionAndPropagateChanges(entry(1, "40"))
        assertAmount("500", day(today).totalIncome)
    }

    @Test
    fun excludedEntriesStayExcludedAfterAnotherAdd() = runBlocking {
        budget(1, today, 3)
        transactions.addTransactionAndPropagateChanges(entry(1, "40"))
        transactions.updateTransactionOnlyForBudgetSwitchAndPropagateChanges(entry(1, "40").copy(includeInRespectiveBudget = false))
        transactions.addTransactionAndPropagateChanges(entry(2, "10", atHour = 2))
        assertAmount("10", day(today).totalExpense)
    }

    @Test
    fun newBudgetIgnoresExcludedEntriesAndReturnsItsId() = runBlocking {
        transactions.insert(entry(1, "30").copy(includeInRespectiveBudget = false))
        val id = budgets.insertWithDayDetails(budgetRow(1, today, 3), dates(today, 3))
        assertEquals(current().budgetSummary.budgetId, id)
        assertAmount("0", day(today).totalExpense)
    }

    @Test
    fun movingAnEntryOutOfTheBudgetClearsItsOldDay() = runBlocking {
        budget(1, today, 3)
        transactions.addTransactionAndPropagateChanges(entry(1, "40"))
        transactions.updateTransactionAndPropagateChanges(entry(1, "40", today.plusDays(30)))
        assertAmount("0", day(today).totalExpense)
    }
}
