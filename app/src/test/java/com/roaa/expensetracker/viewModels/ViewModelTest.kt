package com.roaa.expensetracker.viewModels

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import com.roaa.expensetracker.MainDispatcherRule
import com.roaa.expensetracker.assertAmount
import com.roaa.expensetracker.bank
import com.roaa.expensetracker.composable.utils.DistributionMethod
import com.roaa.expensetracker.database.BankAccountRepository
import com.roaa.expensetracker.database.BudgetDayRepository
import com.roaa.expensetracker.database.BudgetRepository
import com.roaa.expensetracker.database.CategoryRepository
import com.roaa.expensetracker.database.TransactionDao
import com.roaa.expensetracker.database.TransactionRepository
import com.roaa.expensetracker.database.relations.BudgetWithDayDetails
import com.roaa.expensetracker.database.relations.TransactionWithDetails
import com.roaa.expensetracker.model.BankAccountsClass
import com.roaa.expensetracker.model.BudgetModelClass
import com.roaa.expensetracker.model.CategoryClass
import com.roaa.expensetracker.model.TransactionClass
import com.roaa.expensetracker.model.uiDataModels.InfoStatClass
import com.roaa.expensetracker.model.uiDataModels.TotalAmountClass
import com.roaa.expensetracker.model.uiDataModels.TotalExpenseIncomeClass
import com.roaa.expensetracker.transaction
import com.roaa.expensetracker.utilities.Constants.EXPENSE
import com.roaa.expensetracker.utilities.Constants.INCOME
import com.roaa.expensetracker.utilities.Constants.PRIMARY
import com.roaa.expensetracker.utilities.ErrorManager
import com.roaa.expensetracker.utilities.UiState
import com.roaa.expensetracker.utilities.preferenceManger.*
import com.roaa.expensetracker.utilities.toLong
import com.roaa.expensetracker.utilities.utilityModalClass.defaultBank
import com.roaa.expensetracker.utilities.utilityModalClass.defaultCategoryClass
import com.roaa.expensetracker.utilities.utilityModalClass.defaultCurrency
import com.roaa.expensetracker.utilities.utilityModalClass.emptyBudgetClass
import com.roaa.expensetracker.utilities.utilityModalClass.emptyBudgetDayClass
import com.roaa.expensetracker.utilities.utilityModalClass.emptyTransactionWithDetailsClass
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate

private fun <T> failing() = flow<T> { throw IllegalStateException("db down") }
private fun assertError(state: UiState) = assertTrue((state as UiState.Error).message.contains("db down"))

class TransactionsViewModelTest {
    @get:Rule val main = MainDispatcherRule()
    @get:Rule val instant = InstantTaskExecutorRule()
    private val repo = mockk<TransactionRepository>(relaxed = true)
    private val vm by lazy { TransactionsViewModel(repo) }

    @Test
    fun `form data is cleaned before it is stored`() {
        vm.validateAndPrepareTransactionData(" Expense ", 3, " 1,250.50 ", " lunch ", 20250310, 99, 7)
        val saved = slot<TransactionClass>()
        coVerify { repo.insertAndPropagateChanges(capture(saved)) }
        assertEquals(
            TransactionClass(0, EXPENSE, BigDecimal("1250.50"), "lunch", 99, 20250310, true, 3, 7), saved.captured
        )
    }

    @Test
    fun `missing date falls back to today`() {
        vm.validateAndPrepareTransactionData(INCOME, 3, "5", "x", null, 99, 7)
        coVerify { repo.insertAndPropagateChanges(match { it.date == LocalDate.now().toLong() }) }
    }

    @Test
    fun `edits and deletes reach the repository`() {
        val t = transaction()
        vm.updateFormDataInDatabase(t)
        vm.updateForBudgetSwitchDataInDatabase(t)
        vm.deleteSingleTransaction(t)
        coVerify {
            repo.updateAndPropagateChanges(t)
            repo.updateForBudgetSwitchAndPropagateChanges(t)
            repo.deleteAndPropagateChanges(t)
        }
        assertSame(UiState.Success, vm.uiState.value)
    }

    @Test
    fun `range queries update their state`() {
        val expense = TotalAmountClass(1, BigDecimal(10))
        val income = TotalAmountClass(1, BigDecimal(20))
        val perDay = listOf(TotalExpenseIncomeClass(1, BigDecimal.ONE, BigDecimal.TEN))
        val rows = listOf(emptyTransactionWithDetailsClass)
        every { repo.getTotalAmountByDateRangeAndCategoryType(1, 2, EXPENSE) } returns flowOf(expense)
        every { repo.getTotalAmountByDateRangeAndCategoryType(1, 2, INCOME) } returns flowOf(income)
        every { repo.getListOfTotalAmountPerDayForRange(1, 2) } returns flowOf(perDay)
        every { repo.getAllTransactionsForDate(1) } returns flowOf(rows)
        every { repo.getTotalAmountForDate(1, EXPENSE) } returns flowOf(BigDecimal(33))
        vm.getTotalExpenseForRange(1, 2)
        vm.getTotalIncomeForRange(1, 2)
        vm.getListOfTotalAmountPerDayForRange(1, 2)
        vm.getAllTransactionsForDate(1)
        vm.getTotalExpenseAmountForDate(1)
        assertEquals(expense, vm.getTotalExpenseAmountForRangeFlow.value)
        assertEquals(income, vm.getTotalIncomeAmountForRangeFlow.value)
        assertEquals(perDay, vm.getListOfTotalAmountPerDayForRangeFlow.value)
        assertEquals(rows, vm.getAllTransactionsForDateFlow.value)
        assertAmount("33", vm.getTotalExpenseAmountForDateFlow.value)
        assertSame(UiState.Success, vm.uiState.value)
    }

    @Test
    fun `query failures surface as errors`() {
        every { repo.getTotalAmountByDateRangeAndCategoryType(any(), any(), any()) } returns failing()
        every { repo.getListOfTotalAmountPerDayForRange(any(), any()) } returns failing()
        every { repo.getAllTransactionsForDate(any()) } returns failing()
        every { repo.getTotalAmountForDate(any(), any()) } returns failing()
        listOf<() -> Unit>(
            { vm.getTotalExpenseForRange(1, 2) }, { vm.getTotalIncomeForRange(1, 2) },
            { vm.getListOfTotalAmountPerDayForRange(1, 2) }, { vm.getAllTransactionsForDate(1) },
            { vm.getTotalExpenseAmountForDate(1) },
        ).forEach { load -> vm.completed(); load(); assertError(vm.uiState.value) }
    }

    @Test
    fun `flow getters delegate to the repository`() = runTest {
        val rows = flowOf(listOf(emptyTransactionWithDetailsClass))
        val stat = flowOf(InfoStatClass(1, BigDecimal.ONE, BigDecimal.ONE))
        val perDay = flowOf(listOf<TotalExpenseIncomeClass>())
        val total = flowOf(TotalAmountClass(1, BigDecimal.ONE))
        every { repo.allTransactions } returns rows
        every { repo.getTotalTransactionForPeriod(1, 2) } returns rows
        every { repo.getAllTransactionsForDate(1) } returns rows
        every { repo.getTransactionListForBankAccountId(4) } returns rows
        every { repo.getSpecificCategoryStatistics(3, 1, 2) } returns stat
        every { repo.getSpecificBankStatistics(4, 1, 2) } returns stat
        every { repo.getListOfTotalAmountPerDayForRange(1, 2) } returns perDay
        every { repo.getListOfTotalAmountPerDayForRangeForBankAccountId(1, 2, 4) } returns perDay
        every { repo.getTotalAmountByDateRangeCategoryTypeAndBudgetStatus(1, 2, EXPENSE, true) } returns total
        every { repo.getTotalAmountForDate(1, EXPENSE) } returns flowOf(BigDecimal(5))
        every { repo.getTotalAmountForDate(1, INCOME) } returns flowOf(BigDecimal(6))
        every { repo.getTotalAmountForDateExcludingLast(1, EXPENSE) } returns flowOf(BigDecimal(4))
        assertSame(rows, vm.allTransactions)
        assertSame(rows, vm.getTotalTransactionForPeriod(1, 2))
        assertSame(rows, vm.getAllTransactionsForDateCompose(1))
        assertSame(rows, vm.getTransactionsListForBankAccountId(4))
        assertSame(stat, vm.getSpecificCategoryStatistics(3, 1, 2))
        assertSame(stat, vm.getSpecificBankStatistics(4, 1, 2))
        assertSame(perDay, vm.getListOfTotalAmountPerDayForRangeForCompose(1, 2))
        assertSame(perDay, vm.getListOfTotalAmountPerDayForRangeForComposeForBankAccountId(1, 2, 4))
        assertSame(total, vm.getTotalAmountByDateRangeCategoryTypeAndBudgetStatus(1, 2, EXPENSE, true))
        assertAmount("5", vm.getTotalExpenseAmountForDateCompose(1).first())
        assertAmount("6", vm.getTotalIncomeAmountForDateCompose(1).first())
        assertAmount("4", vm.getTotalExpenseAmountForDateExcludingLastCompose(1).first())
    }

    @Test
    fun `selected date`() {
        vm.saveSelectedDate(42)
        assertEquals(42, vm.selectedDate)
        assertEquals(EXPENSE, vm.transactionTypeFromViewModel)
        vm.setCurrentSelectedDate(vm.todaysDate.minusDays(5))
        assertEquals(5, vm.currentSelectedDate.value)
        assertEquals(0, vm.diffBetCurrentAndGivenDate(vm.todaysDate))
    }

    @Test
    fun `future dates have a day difference`() {
        assertEquals(5, vm.diffBetCurrentAndGivenDate(vm.todaysDate.plusDays(5)))
    }
}

class TransactionRepositoryTest {
    @Test
    fun `excluding last uses the excluding query`() = runTest {
        val dao = mockk<TransactionDao>(relaxed = true) {
            every { getTotalAmountForDate(1, EXPENSE) } returns flowOf(BigDecimal(30))
            every { getTotalAmountForDateExcludingLast(1, EXPENSE) } returns flowOf(BigDecimal(10))
        }
        assertAmount("10", TransactionRepository(dao).getTotalAmountForDateExcludingLast(1, EXPENSE).first())
    }
}

class BankAccountsViewModelTest {
    @get:Rule val main = MainDispatcherRule()
    private val cash = defaultBank
    private val hdfc = bank()
    private val repo = mockk<BankAccountRepository>(relaxed = true) {
        every { allBankAccounts } returns flowOf(listOf(cash, hdfc))
        every { allBankAccountsExceptCash } returns flowOf(listOf(hdfc))
        every { getSingleBankAccount(1) } returns flowOf(cash)
        every { getSingleBankAccount(2) } returns flowOf(hdfc)
    }

    @Test
    fun `accounts load on creation`() = runTest {
        val vm = BankAccountsViewModel(repo)
        assertEquals(listOf(cash, hdfc), vm.allBankAccountList.value)
        assertEquals(listOf(hdfc), vm.allBankAccountListExceptCash.value)
        assertEquals(cash, vm.singleBankAccount.value)
        assertSame(UiState.Success, vm.uiState.value)
        vm.getSingleBankAccount(2)
        assertEquals(hdfc, vm.selectedBankAccount.value)
        assertEquals(hdfc, vm.getSingleBankAccountForCompose(2).first())
        assertEquals(2, vm.getAllBankAccountsExcept().first().size)
        assertEquals(1, vm.getAllBankAccountsExceptCashCompose().first().size)
    }

    @Test
    fun `load failures surface as errors`() {
        every { repo.allBankAccounts } returns failing()
        every { repo.allBankAccountsExceptCash } returns failing()
        every { repo.getSingleBankAccount(any()) } returns failing()
        assertError(BankAccountsViewModel(repo).uiState.value)
    }

    @Test
    fun `new account is inserted and existing account keeps its creation date`() {
        val vm = BankAccountsViewModel(repo)
        vm.createObjectAndStoreIt(0, "500.25", "SBI", 3, hdfc)
        val added = slot<BankAccountsClass>()
        coVerify { repo.insertWithDailyBalance(capture(added)) }
        assertAmount("500.25", added.captured.initialAmount)
        assertEquals(PRIMARY, added.captured.accountType)
        assertEquals(LocalDate.now().toLong(), added.captured.accountAddedDate)

        vm.createObjectAndStoreIt(2, "10", "Renamed", 3, hdfc)
        coVerify {
            repo.updateWithDailyBalance(
                match { it.bankName == "Renamed" && it.accountAddedDate == hdfc.accountAddedDate &&
                    it.accountAddedTimestamp == hdfc.accountAddedTimestamp }, hdfc
            )
        }
    }

    @Test
    fun `delete and migrate reach the repository`() {
        val vm = BankAccountsViewModel(repo)
        vm.deleteBankAccount(hdfc)
        vm.migrateTransactions(hdfc, cash)
        vm.deleteBankAccountWithTransactions(hdfc)
        coVerify { repo.delete(hdfc); repo.migrateTransactions(hdfc, cash); repo.deleteBankAccountWithTransactions(hdfc) }
    }
}

class CategoryViewModelTest {
    @get:Rule val main = MainDispatcherRule()
    private val food = defaultCategoryClass.copy(categoryId = 5, categoryName = "Food")
    private val salary = food.copy(categoryId = 6, categoryName = "Salary", categoryType = INCOME)
    private val repo = mockk<CategoryRepository>(relaxed = true) {
        every { allCategories } returns flowOf(listOf(food, salary))
        every { getOnlyExpenseCategories() } returns flowOf(listOf(food))
        every { getOnlyIncomeCategories() } returns flowOf(listOf(salary))
    }

    @Test
    fun `lists load and follow the selected type`() {
        val vm = CategoryViewModel(repo)
        assertEquals(listOf(food, salary), vm.allCategoryList.value)
        assertEquals(listOf(food), vm.onlyExpenseCategoryNames.value)
        assertEquals(listOf(salary), vm.onlyIncomeCategoryNames.value)
        vm.getCorrespondingList(EXPENSE)
        assertEquals(listOf(food), vm.categoryList.value)
        vm.getCorrespondingList(INCOME)
        assertEquals(listOf(salary), vm.categoryList.value)
        assertSame(UiState.Success, vm.uiState.value)
    }

    @Test
    fun `load failures surface as errors`() {
        every { repo.allCategories } returns failing()
        every { repo.getOnlyExpenseCategories() } returns failing()
        every { repo.getOnlyIncomeCategories() } returns failing()
        assertError(CategoryViewModel(repo).uiState.value)
    }

    @Test
    fun `id decides between insert and update`() {
        val vm = CategoryViewModel(repo)
        vm.validateCategoryData(0, "Pets", 4, EXPENSE)
        vm.validateCategoryData(5, "Meals", 4, EXPENSE)
        coVerify(exactly = 1) { repo.insert(CategoryClass(0, "Pets", 1, 4, EXPENSE, true)) }
        coVerify(exactly = 1) { repo.update(CategoryClass(5, "Meals", 1, 4, EXPENSE, true)) }
    }

    @Test
    fun `delete and migrate reach the repository`() {
        val vm = CategoryViewModel(repo)
        vm.deleteCategoryFromDatabase(food)
        vm.migrateCategoryTransactions(food, salary)
        vm.deleteCategoryWithTransactions(food)
        coVerify { repo.delete(food); repo.migrateCategoryTransactions(food, salary); repo.deleteCategoryWithTransactions(food) }
    }
}

class BudgetViewModelTest {
    @get:Rule val main = MainDispatcherRule()
    private val budget = emptyBudgetClass.copy(budgetId = 9, isActive = true)
    private val details = BudgetWithDayDetails(budget, listOf(emptyBudgetDayClass))
    private val repo = mockk<BudgetRepository>(relaxed = true) {
        every { getCurrentBudgetWithDays } returns flowOf(details)
        every { getCurrentBudget } returns flowOf(budget)
        every { allBudget } returns flowOf(listOf(budget))
        every { getBudgetWithDays(9) } returns flowOf(details)
    }

    private fun save(vm: BudgetViewModel, from: BudgetWithDayDetails, method: DistributionMethod) =
        vm.createObjectAndStoreIt(from, BigDecimal(300), BigDecimal(100), 3, 1, 3, method, BigDecimal(80), listOf(1, 2, 3))

    @Test
    fun `current budget loads or falls back to empty`() = runTest {
        val vm = BudgetViewModel(repo)
        vm.getCurrentBudgetWithDetailsForCompose()
        assertEquals(details, vm.getCurrentBudget.value)
        assertEquals(budget, vm.getCurrentBudget().first())
        assertEquals(details, vm.getCurrentBudgetWithDetails().first())
        assertEquals(details, vm.getBudgetWithDays(9).first())
        assertEquals(listOf(budget), vm.getAllBudgets().first())
        every { repo.getCurrentBudgetWithDays } returns flowOf(null)
        vm.getCurrentBudgetWithDetailsForCompose()
        assertEquals(emptyBudgetClass, vm.getCurrentBudget.value.budgetSummary)
        every { repo.getCurrentBudgetWithDays } returns failing()
        vm.getCurrentBudgetWithDetailsForCompose()
        assertError(vm.uiState.value)
    }

    @Test
    fun `new budget is inserted with its distribution number`() {
        val vm = BudgetViewModel(repo)
        val new = BudgetWithDayDetails(emptyBudgetClass, emptyList())
        DistributionMethod.entries.forEach { save(vm, new, it) }
        val saved = mutableListOf<BudgetModelClass>()
        coVerify(exactly = 3) { repo.insertWithDetails(capture(saved), listOf(1, 2, 3)) }
        assertEquals(listOf(1, 2, 3), saved.map { it.restDistributionType })
        assertTrue(saved.all { it.isActive })
    }

    @Test
    fun `saved budget id is reported for expiry scheduling`() {
        val vm = BudgetViewModel(repo)
        coEvery { repo.insertWithDetails(any(), any()) } returns 42
        val ids = mutableListOf<Long>()
        listOf(BudgetWithDayDetails(emptyBudgetClass, emptyList()), details).forEach {
            vm.createObjectAndStoreIt(it, BigDecimal(300), BigDecimal(100), 3, 1, 3, DistributionMethod.DEFAULT, BigDecimal(80), listOf(1)) { id -> ids += id }
        }
        assertEquals(listOf(42L, 9L), ids)
    }

    @Test
    fun `existing budget is updated`() {
        val vm = BudgetViewModel(repo)
        save(vm, details, DistributionMethod.DEFAULT)
        coVerify { repo.updateWithDetails(match { it.budgetId == 9L }, listOf(1, 2, 3), details.budgetAllDays) }
        vm.updateBudget(budget)
        vm.deleteBudget(budget)
        coVerify { repo.update(budget); repo.delete(budget) }
    }
}

class SmallViewModelsTest {
    @get:Rule val main = MainDispatcherRule()

    @Test
    fun `budget day view model delegates`() = runTest {
        val repo = mockk<BudgetDayRepository>(relaxed = true) {
            every { allDaysForAllBudgets } returns flowOf(listOf(emptyBudgetDayClass))
        }
        val vm = BudgetDayViewModel(repo)
        vm.insertBudgetDays(emptyBudgetDayClass)
        vm.updateBudgetDays(emptyBudgetDayClass)
        vm.deleteBudget(emptyBudgetDayClass)
        vm.createObjectAndStoreIt(BigDecimal.ONE, BigDecimal.ONE, 1, "May", 1, 2)
        coVerify { repo.insert(emptyBudgetDayClass); repo.update(emptyBudgetDayClass); repo.delete(emptyBudgetDayClass) }
        assertEquals(1, vm.getAllBudgets().first().size)
        vm.completed()
        assertSame(UiState.Success, vm.uiState.value)
        vm.error(IllegalStateException("db down"))
        assertError(vm.uiState.value)
        vm.loading()
        assertSame(UiState.Loading, vm.uiState.value)
    }

    @Test
    fun `animation state follows the used percentage`() {
        val vm = AnimationViewModel(mockk(relaxed = true), mockk(relaxed = true))
        mapOf(
            0.1f to DaileBudgetState.NORMAL, 0.3f to DaileBudgetState.MIDDLE, 0.8f to DaileBudgetState.MIDDLE,
            1f to DaileBudgetState.END, 1.2f to DaileBudgetState.OVERSPEND
        ).forEach { (percent, state) ->
            vm.method("₹5", percent)
            assertEquals(state, vm.state.value)
            assertEquals(1 - percent, vm.newSpentPercentage.value, 0f)
        }
        assertEquals("₹5", vm.newTotalString.value)
    }

    @Test
    fun `ui view model starts clean and publishes error text`() {
        val vm = UiViewModel()
        assertEquals(99, vm.selectedIconFromBottomSheet.value)
        assertTrue(!vm.addCategorySpecificOrBankSpecificTransaction.value)
        vm.setErrorMessage("oops")
        assertEquals("oops", ErrorManager.errorMessage.value)
        assertTrue(AppViewModel().statusBarStack.isEmpty())
    }

    @Test
    fun `preferences are written under their own keys`() = runTest {
        val prefs = mockk<PreferenceManager>(relaxed = true) {
            every { getThemeValue(THEME_MODE) } returns flowOf("NIGHT")
            every { getCurrency() } returns flowOf(defaultCurrency)
        }
        val vm = PreferencesViewModel(prefs)
        assertEquals("NIGHT", vm.getThemeMode.first())
        assertEquals(defaultCurrency, vm.getCurrency.first())
        vm.saveTheme("LIGHT")
        vm.saveOnboardingState(true)
        vm.setExperimentalComponentsState(true)
        vm.setPrimaryAccountNumber(2)
        vm.setPrimaryAccount(defaultBank)
        vm.saveBudget(10f, 2f, 5, "May", 1, 5)
        vm.setBudgetState(true)
        vm.setFirstStartupCompleted()
        vm.setCurrency(defaultCurrency)
        vm.setLastUsedExpenseCategoryId(3)
        vm.setLastUsedIncomeCategoryId(4)
        vm.setPreDefaultCategoryStatus(true)
        vm.setLastUsedBankId(6)
        coVerify {
            prefs.saveThemeValue("LIGHT", THEME_MODE)
            prefs.saveBooleanValue(true, IS_ONBOARDING_COMPLETED)
            prefs.saveBooleanValue(true, SHOW_EXPERIMENTAL_COMPONENTS)
            prefs.saveLongValue(2, PRIMARY_BANK_ACCOUNT)
            prefs.setPrimaryBankAccount(defaultBank)
            prefs.saveFloatValue(10f, TOTAL_BUDGET_FOR_MONTH)
            prefs.saveFloatValue(2f, TOTAL_BUDGET_PER_DAY)
            prefs.saveStringValue("May", CURRENT_BUDGET_MONTH_NAME)
            prefs.saveLongValue(5, CURRENT_BUDGET_DURATION)
            prefs.saveLongValue(1, CURRENT_BUDGET_START_DATE)
            prefs.saveLongValue(5, CURRENT_BUDGET_END_DATE)
            prefs.saveBooleanValue(true, IS_BUDGET_SET)
            prefs.saveBooleanValue(true, IS_APP_FIRST_STARTUP)
            prefs.setCurrency(defaultCurrency)
            prefs.saveLongValue(3, LAST_USED_EXPENSE_CATEGORY_ID)
            prefs.saveLongValue(4, LAST_USED_INCOME_CATEGORY_ID)
            prefs.saveBooleanValue(true, IS_ONE_DEFAULT_CATEGORY_SET)
            prefs.saveLongValue(6, LAST_USED_BANK_ID)
        }
    }
}
