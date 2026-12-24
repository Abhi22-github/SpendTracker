package com.roaa.expensetracker.redesign.data

import com.roaa.expensetracker.database.relations.TransactionWithDetails
import com.roaa.expensetracker.model.BankAccountsClass
import com.roaa.expensetracker.model.CategoryClass
import com.roaa.expensetracker.model.uiDataModels.CurrencyClass
import com.roaa.expensetracker.redesign.logic.BudgetStatus
import com.roaa.expensetracker.redesign.logic.Period
import com.roaa.expensetracker.redesign.logic.dueDatesIn
import com.roaa.expensetracker.utilities.Constants.CASH
import com.roaa.expensetracker.utilities.Constants.EXPENSE
import com.roaa.expensetracker.utilities.toLocalDate
import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth

data class Settings(
    val currency: CurrencyClass,
    val monthStartDay: Int,
    val readMessages: Boolean,
    val billReminders: Boolean,
    val fillUsualCategory: Boolean,
    val lastAccountId: Long,
    val goalsExplained: Boolean,
    val lastBackup: Long,
)

/** Everything the screens show. All numbers are derived here, so no screen has its own formula. */
data class AppData(
    /** Newest first. */
    val transactions: List<TransactionWithDetails>,
    /** Active ones, in the order chosen on the Categories screen. */
    val categories: List<CategoryClass>,
    val accounts: List<BankAccountsClass>,
    val budgets: List<MonthlyBudget>,
    val limits: List<CategoryLimit>,
    val accountExtras: Map<Long, AccountExtra>,
    val transactionExtras: Map<Long, TransactionExtra>,
    val bills: List<Bill>,
    val goals: List<Goal>,
    val contributions: List<GoalContribution>,
    val pending: List<PendingExpense>,
    val savedSearches: List<SavedSearch>,
    val settings: Settings,
    val today: LocalDate,
) {
    val period: Period = Period.containing(today, settings.monthStartDay)
    private val byDay: Map<LocalDate, List<TransactionWithDetails>> = transactions.groupBy { it.day }

    /** Accounts whose last digits fit the message, compared over as many digits as both have. The only account always fits. */
    fun accountsFor(pending: PendingExpense): List<Long> = accounts.singleOrNull()?.let { listOf(it.bankAccountId) } ?: accountExtras.values.filter {
        it.matchMessages && it.lastDigits.isNotEmpty() && pending.accountDigits.isNotEmpty() &&
            (it.lastDigits.endsWith(pending.accountDigits) || pending.accountDigits.endsWith(it.lastDigits))
    }.map { it.bankAccountId }.filter { account(it) != null }

    fun periodOf(month: YearMonth) = Period(month, settings.monthStartDay)
    fun on(day: LocalDate): List<TransactionWithDetails> = byDay[day].orEmpty()
    fun inPeriod(period: Period) = transactions.filter { it.day in period }

    fun budgetFor(period: Period): MonthlyBudget? = budgets.lastOrNull { it.effectiveMonth <= period.key }

    fun status(period: Period = this.period) =
        BudgetStatus(period, budgetFor(period)?.amount, inPeriod(period).spent(), today)

    fun limitOf(categoryId: Long, period: Period = this.period): BigDecimal? =
        limits.lastOrNull { it.categoryId == categoryId && it.effectiveMonth <= period.key }
            ?.amount?.takeIf { it.signum() > 0 }

    fun categoryStatus(categoryId: Long, period: Period = this.period) = BudgetStatus(
        period, limitOf(categoryId, period),
        inPeriod(period).filter { it.category.categoryId == categoryId }.spent(), today
    )

    /** Spending per category, biggest first. */
    fun byCategory(period: Period): List<Pair<CategoryClass, BigDecimal>> =
        inPeriod(period).filter { it.isCounted }.groupBy { it.category }
            .map { (category, list) -> category to list.spent() }.sortedByDescending { it.second }

    fun category(id: Long) = categories.firstOrNull { it.categoryId == id }
    fun account(id: Long) = accounts.firstOrNull { it.bankAccountId == id }
    val cash: BankAccountsClass? get() = accounts.firstOrNull { it.accountType == CASH }

    fun savedFor(goalId: Long): BigDecimal = contributions.filter { it.goalId == goalId }.sumOf { it.amount }

    /** Month the Bills card talks about: this one while something is still due in it, otherwise the next. */
    val billsPeriod: Period
        get() = if (bills.any { it.type == EXPENSE && it.due <= period.end }) period else periodOf(period.month.plusMonths(1))

    /** Total of the bills of [type] due in [period]. Weekly ones count each time, and overdue ones count now. */
    fun dueIn(period: Period, type: String): BigDecimal {
        val from = if (period == this.period) LocalDate.MIN else period.start
        return bills.filter { it.type == type }.sumOf {
            it.amount * dueDatesIn(from..period.end, it.due, it.repeat, it.anchorDay).size.toBigDecimal()
        }
    }

    /** Income minus expenses of the current period that is not yet moved to a goal. */
    val notSpent: BigDecimal
        get() {
            val moved = contributions.filter { it.leftoverMonth == null && it.date.toLocalDate() in period }.sumOf { it.amount }
            return (income(period) - inPeriod(period).spent() - moved).max(BigDecimal.ZERO)
        }

    fun income(period: Period): BigDecimal =
        inPeriod(period).filter { !it.isExpense }.sumOf { it.transaction.amount }
}

val TransactionWithDetails.day: LocalDate get() = transaction.date.toLocalDate()
val TransactionWithDetails.isExpense: Boolean get() = transaction.type == EXPENSE

/** Whether it counts as spending: income and expenses left out of the budget do not. */
val TransactionWithDetails.isCounted: Boolean get() = isExpense && transaction.includeInRespectiveBudget
val TransactionWithDetails.title: String get() = transaction.note.ifBlank { category.categoryName }

fun List<TransactionWithDetails>.spent(): BigDecimal = filter { it.isCounted }.sumOf { it.transaction.amount }

val Bill.due: LocalDate get() = nextDue.toLocalDate()
val Bill.repeat: Repeat get() = Repeat.valueOf(repeats)
