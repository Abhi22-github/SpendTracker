package com.roaa.expensetracker.redesign.data

import com.roaa.expensetracker.utilities.Constants.INCOME
import com.roaa.expensetracker.database.relations.TransactionWithDetails
import com.roaa.expensetracker.model.BankAccountsClass
import com.roaa.expensetracker.model.CategoryClass
import com.roaa.expensetracker.model.uiDataModels.CurrencyClass
import com.roaa.expensetracker.redesign.logic.BudgetStatus
import com.roaa.expensetracker.redesign.logic.MonthStats
import com.roaa.expensetracker.redesign.logic.Spending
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
    val suggestCategory: Boolean,
    val lastAccountId: Long,
    val lastIncomeAccountId: Long,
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

    /** What was found in a message is income when its category is. */
    fun isIncome(pending: PendingExpense) = category(pending.categoryId)?.categoryType == INCOME

    /** Accounts whose last digits fit the message, compared over as many digits as both have. The only account always fits. */
    fun accountsFor(pending: PendingExpense): List<Long> = accounts.singleOrNull()?.let { listOf(it.bankAccountId) } ?: accountExtras.values.filter {
        it.matchMessages && it.lastDigits.isNotEmpty() && pending.accountDigits.isNotEmpty() &&
            (it.lastDigits.endsWith(pending.accountDigits) || pending.accountDigits.endsWith(it.lastDigits))
    }.map { it.bankAccountId }.filter { account(it) != null }

    fun periodOf(month: YearMonth) = Period(month, settings.monthStartDay)
    fun periodOf(dates: ClosedRange<LocalDate>) = Period(YearMonth.from(dates.start), settings.monthStartDay, dates)
    fun on(day: LocalDate): List<TransactionWithDetails> = byDay[day].orEmpty()
    fun inPeriod(period: Period) = transactions.filter { it.day in period }

    fun budgetFor(period: Period): MonthlyBudget? = if (period.isMonth) budgets.lastOrNull { it.effectiveMonth <= period.key } else null

    fun status(period: Period = this.period) =
        BudgetStatus(period, budgetFor(period)?.amount, inPeriod(period).spent(), today)

    /** What a day may cost. For picked dates it is that of the month they end in. */
    fun dailyBudget(period: Period): BigDecimal? =
        status(if (period.isMonth) period else Period.containing(period.end, settings.monthStartDay)).dailyBudget

    fun limitOf(categoryId: Long, period: Period = this.period): BigDecimal? = if (!period.isMonth) null else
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

    /** Rent, instalments and bills: what does not depend on how someone spends from day to day. */
    fun isFixed(item: TransactionWithDetails) =
        item.category.categoryName in FIXED_CATEGORIES || transactionExtras[item.transaction.id]?.billId != null

    fun stats(period: Period) = MonthStats(
        period, inPeriod(period).filter { it.isCounted }.map { Spending(it.day, it.transaction.amount, isFixed(it)) }, dailyBudget(period), today
    )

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

private val FIXED_CATEGORIES = setOf("Housing", "EMI", "Bills")

/** Cash starts at zero, which means that nobody has counted it yet. */
val BankAccountsClass.hasBalance: Boolean get() = accountType != CASH || initialAmount.signum() != 0 || currentAmount.signum() != 0

val TransactionWithDetails.day: LocalDate get() = transaction.date.toLocalDate()
val TransactionWithDetails.isExpense: Boolean get() = transaction.type == EXPENSE

/** Whether it counts as spending: income and expenses left out of the budget do not. */
val TransactionWithDetails.isCounted: Boolean get() = isExpense && transaction.includeInRespectiveBudget
val TransactionWithDetails.title: String get() = transaction.note.ifBlank { category.categoryName }

fun List<TransactionWithDetails>.spent(): BigDecimal = filter { it.isCounted }.sumOf { it.transaction.amount }

val Bill.due: LocalDate get() = nextDue.toLocalDate()
val Bill.repeat: Repeat get() = Repeat.valueOf(repeats)
