package com.roaa.expensetracker.redesign.data

import com.roaa.expensetracker.redesign.logic.categoryOfWords
import com.roaa.expensetracker.utilities.toLocalDate
import androidx.room.withTransaction
import com.roaa.expensetracker.database.AppDatabase
import com.roaa.expensetracker.model.BankAccountsClass
import com.roaa.expensetracker.model.CategoryClass
import com.roaa.expensetracker.model.TransactionClass
import com.roaa.expensetracker.redesign.logic.BankPayment
import com.roaa.expensetracker.redesign.logic.Period
import com.roaa.expensetracker.redesign.logic.categoryHint
import com.roaa.expensetracker.redesign.logic.dailyAmount
import com.roaa.expensetracker.redesign.logic.nextDue
import com.roaa.expensetracker.utilities.Constants.EXPENSE
import com.roaa.expensetracker.utilities.Constants.INCOME
import com.roaa.expensetracker.utilities.Constants.PRIMARY
import com.roaa.expensetracker.utilities.preferenceManger.LAST_USED_BANK_ID
import com.roaa.expensetracker.utilities.preferenceManger.PreferenceManager
import com.roaa.expensetracker.utilities.toLong
import kotlinx.coroutines.flow.first
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import javax.inject.Inject

/** Changes to the data. Each one is a single database transaction and leaves balances up to date. */
class AppActions @Inject constructor(private val db: AppDatabase, private val prefs: PreferenceManager) {
    private val dao = db.redesignDao()
    private val transactions = db.transactionDao()

    /** Saves a new transaction and returns its id. */
    suspend fun add(
        type: String, amount: BigDecimal, name: String, at: LocalDateTime, categoryId: Long, accountId: Long,
        billId: Long? = null,
    ): Long = db.withTransaction {
        transactions.addTransactionAndPropagateChanges(
            TransactionClass(0, type, amount, name.trim(), at.toMillis(), at.toLocalDate().toLong(), true, categoryId, accountId)
        )
        dao.lastTransactionId().also { if (billId != null) dao.save(TransactionExtra(it, null, billId)) }
    }

    suspend fun rememberAccount(id: Long, type: String) = prefs.saveLongValue(id, if (type == INCOME) LAST_INCOME_ACCOUNT else LAST_USED_BANK_ID)

    suspend fun update(transaction: TransactionClass) = transactions.updateTransactionAndPropagateChanges(transaction)

    suspend fun delete(transaction: TransactionClass) = db.withTransaction {
        transactions.deleteTransactionAndPropagateChanges(transaction)
        dao.deleteTransactionExtra(transaction.id)
    }

    suspend fun deleteById(id: Long) = dao.transaction(id)?.let { delete(it.transaction) }

    /** Puts a deleted transaction back under its old id. */
    suspend fun restore(transaction: TransactionClass, extra: TransactionExtra?) = db.withTransaction {
        transactions.addTransactionAndPropagateChanges(transaction)
        extra?.let { dao.save(it) }
    }

    suspend fun save(extra: TransactionExtra) = dao.save(extra)

    // Budget

    /** Replaces what counts from the month of [budget] on. A limit of 0 removes it. */
    suspend fun saveBudget(budget: MonthlyBudget, limits: Map<Long, BigDecimal>) = db.withTransaction {
        // A later row can exist when the first day of the month was moved
        dao.deleteBudgetsAfter(budget.effectiveMonth)
        dao.deleteLimitsAfter(budget.effectiveMonth)
        dao.save(budget)
        limits.forEach { (id, amount) -> dao.save(CategoryLimit(id, budget.effectiveMonth, amount)) }
    }

    /**
     * Turns the budget of the earlier app into a monthly one, once. It covered any range of days, so
     * anything other than a full month is converted through its daily amount.
     */
    suspend fun convertOldBudget(today: LocalDate, startDay: Int) {
        if (prefs.getBooleanValue(OLD_BUDGET_CONVERTED).first()) return
        val old = db.budgetDao().allBudget.first().firstOrNull { it.isActive }
        if (old != null && old.totalBudgetAmount.signum() > 0 && dao.budgets().first().isEmpty()) {
            val period = Period.containing(today, startDay)
            val isFullMonth = old.budgetTotalDays in SHORTEST_MONTH..LONGEST_MONTH
            val daily = if (old.budgetTotalDays > 0) dailyAmount(old.totalBudgetAmount, old.budgetTotalDays.toInt()) else old.budgetAmountPerDay
            val amount = if (isFullMonth) old.totalBudgetAmount else daily * period.days.toBigDecimal()
            dao.save(MonthlyBudget(period.key, amount, DEFAULT_ALERT))
        }
        prefs.saveBooleanValue(true, OLD_BUDGET_CONVERTED)
    }

    // Categories

    suspend fun saveCategory(category: CategoryClass, limit: BigDecimal?, period: Period, hadLimit: Boolean) = db.withTransaction {
        val categories = db.categoryDao()
        if (category.categoryId == 0L) categories.insert(category) else categories.update(category)
        val id = if (category.categoryId != 0L) category.categoryId else {
            categories.allCategory.first().filter { it.categoryName == category.categoryName && it.categoryType == category.categoryType }
                .maxOf { it.categoryId }
        }
        if (limit != null || hadLimit) dao.save(CategoryLimit(id, period.key, limit ?: BigDecimal.ZERO))
        id
    }

    /** Deletes [category] and moves what was filed under it to [other]. */
    suspend fun deleteCategory(category: CategoryClass, other: CategoryClass) = db.withTransaction {
        db.categoryDao().migrateTransactionToAnotherCategoryAndDeleteIt(category, other)
        dao.moveBillsToCategory(category.categoryId, other.categoryId)
        dao.movePendingToCategory(category.categoryId, other.categoryId)
        dao.forgetShopsOf(category.categoryId)
        dao.deleteLimits(category.categoryId)
    }

    suspend fun saveOrder(ids: List<Long>) = dao.save(ids.mapIndexed { i, id -> CategoryOrder(id, i) })

    // Accounts

    /** [balance] is null when it was not changed, so the running balance is kept. */
    suspend fun saveAccount(
        old: BankAccountsClass?, name: String, balance: BigDecimal?, color: Int, digits: String, match: Boolean
    ) = db.withTransaction {
        val now = System.currentTimeMillis()
        val today = LocalDate.now().toLong()
        val accounts = db.bankAccountsDao()
        val id = if (old == null) {
            val start = balance ?: BigDecimal.ZERO
            accounts.insertWithDailyBalance(
                BankAccountsClass(0, start, start, today, now, today, now, name, color, ACCOUNT_ICON, PRIMARY, true)
            )
            accounts.allBankAccountsClass.first().maxOf { it.bankAccountId }
        } else {
            val renamed = old.copy(bankName = name, cardColorNumber = color)
            if (balance == null) accounts.update(renamed) else accounts.updateWithDailyBalance(
                renamed.copy(
                    initialAmount = balance, currentAmount = balance,
                    balanceLastUpdatedDate = today, balanceLastUpdatedTimeStamp = now
                ), old
            )
            old.bankAccountId
        }
        dao.save(AccountExtra(id, digits, match))
    }

    suspend fun deleteAccount(account: BankAccountsClass, moveTo: BankAccountsClass) = db.withTransaction {
        transactions.migrateTransactionToAnotherBankAccountAndDeleteIt(account, moveTo)
        dao.moveBillsToAccount(account.bankAccountId, moveTo.bankAccountId)
        dao.deleteAccountExtra(account.bankAccountId)
    }

    // Bills

    /** Returns the id. */
    suspend fun save(bill: Bill): Long = dao.save(bill).let { if (it > 0) it else bill.id }
    suspend fun delete(bill: Bill) = dao.delete(bill)

    /**
     * Saves [billId] as a transaction and moves it to its next date. Does nothing when it is no longer due
     * on [due], so an old notification cannot pay it twice. Returns the transaction id.
     */
    suspend fun markPaid(billId: Long, due: Long, at: LocalDateTime = LocalDateTime.now()): Long? = db.withTransaction {
        val bill = dao.bill(billId)?.takeIf { it.nextDue == due } ?: return@withTransaction null
        dao.save(bill.copy(nextDue = nextDue(bill.due, bill.repeat, bill.anchorDay).toLong()))
        add(bill.type, bill.amount, bill.name, at, bill.categoryId, bill.bankAccountId, bill.id)
    }

    // Goals

    /** Only one goal can get the leftover budget, so choosing [goal] for it takes it from the others. */
    suspend fun save(goal: Goal, others: List<Goal>) = db.withTransaction {
        dao.save(goal)
        if (goal.addLeftover) others.filter { it.id != goal.id && it.addLeftover }.forEach { dao.save(it.copy(addLeftover = false)) }
    }

    suspend fun setLeftoverGoal(goalId: Long?, goals: List<Goal>) = db.withTransaction {
        goals.filter { it.addLeftover != (it.id == goalId) }.forEach { dao.save(it.copy(addLeftover = it.id == goalId)) }
    }

    suspend fun deleteGoal(goal: Goal) = db.withTransaction { dao.deleteContributionsOf(goal.id); dao.delete(goal) }
    suspend fun moveToGoal(goalId: Long, amount: BigDecimal) =
        dao.insert(GoalContribution(0, goalId, amount, LocalDate.now().toLong(), null))
    suspend fun undoMove(contributionId: Long) = dao.deleteContribution(contributionId)

    /** Moves what was left of last month's budget to a goal, once per month. */
    suspend fun moveLeftover(data: AppData) {
        val last = data.periodOf(data.period.month.minusMonths(1))
        if (data.budgetFor(last) == null) return
        // Finishing a budget early can give two budgets in a row the same key, so the date counts as well
        if (data.contributions.any { it.leftoverMonth == last.key && it.date.toLocalDate() > last.end }) return
        val goal = data.goals.firstOrNull { it.addLeftover } ?: return
        val left = data.status(last).left
        if (left.signum() > 0) dao.insert(GoalContribution(0, goal.id, left, data.today.toLong(), last.key))
    }

    // Bank messages

    /** Keeps [payment] until it is added or skipped. Null when the same one was found before. */
    suspend fun addFound(payment: BankPayment, message: String, at: Instant, data: AppData): PendingExpense? {
        val type = if (payment.isIncome) INCOME else EXPENSE
        val options = data.categories.filter { it.categoryType == type }
        val used = data.transactions.firstOrNull { it.transaction.type == type && it.transaction.note.equals(payment.shop, ignoreCase = true) }
        val hint = if (payment.isIncome) categoryOfWords(message, isIncome = true) else categoryHint(payment.shop)
        val category = options.firstOrNull { it.categoryId == dao.categoryOfShop(shopKey(payment.shop, type)) }
            ?: options.firstOrNull { it.categoryId == used?.category?.categoryId }
            ?: options.firstOrNull { it.categoryName == hint }
            ?: options.firstOrNull { it.categoryName == "Other" }
            ?: options.firstOrNull() ?: return null
        val pending = PendingExpense(
            0, payment.amount, payment.shop, message.trim(), payment.digits, at.epochSecond / SECONDS_PER_MINUTE, category.categoryId, PendingStatus.NEW.name
        )
        val id = dao.insert(pending)
        return if (id == -1L) null else pending.copy(id = id)
    }

    suspend fun addPending(pending: PendingExpense, accountId: Long): Long? = db.withTransaction {
        if (dao.closePending(pending.id, PendingStatus.ADDED.name) == 0) return@withTransaction null
        val at = Instant.ofEpochSecond(pending.minute * SECONDS_PER_MINUTE).atZone(ZoneId.systemDefault()).toLocalDateTime()
        add(dao.typeOfCategory(pending.categoryId) ?: EXPENSE, pending.amount, pending.shop, at, pending.categoryId, accountId)
    }

    suspend fun skipPending(id: Long) = dao.closePending(id, PendingStatus.SKIPPED.name)
    suspend fun reopenPending(id: Long) = dao.reopenPending(id)
    suspend fun setPendingCategory(pending: PendingExpense, categoryId: Long) = db.withTransaction {
        dao.setPendingCategory(pending.id, categoryId)
        dao.save(ShopCategory(shopKey(pending.shop, dao.typeOfCategory(categoryId) ?: EXPENSE), categoryId))
    }

    /** The same person can be paid and can send money, so income is remembered on its own. */
    private fun shopKey(shop: String, type: String) = if (type == INCOME) "+$shop" else shop

    suspend fun save(search: SavedSearch) = dao.insert(search)
    suspend fun deleteSearch(id: Long) = dao.deleteSearch(id)

    companion object {
        const val DEFAULT_ALERT = 80
        private const val ACCOUNT_ICON = 24
        private const val SHORTEST_MONTH = 28L
        private const val LONGEST_MONTH = 31L
        private const val SECONDS_PER_MINUTE = 60
    }
}

fun LocalDateTime.toMillis(): Long = atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
fun Long.toDateTime(): LocalDateTime = Instant.ofEpochMilli(this).atZone(ZoneId.systemDefault()).toLocalDateTime()
