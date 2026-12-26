package com.roaa.expensetracker.redesign.data

import com.roaa.expensetracker.database.AppDatabase
import com.roaa.expensetracker.database.relations.TransactionWithDetails
import com.roaa.expensetracker.model.BankAccountsClass
import com.roaa.expensetracker.model.CategoryClass
import com.roaa.expensetracker.model.uiDataModels.CurrencyClass
import com.roaa.expensetracker.utilities.preferenceManger.LAST_USED_BANK_ID
import com.roaa.expensetracker.utilities.preferenceManger.PreferenceManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import java.time.LocalDate
import java.util.Locale
import javax.inject.Inject

/** Combines the database and the settings into one [AppData], used by the screens and the background work. */
class AppDataSource @Inject constructor(db: AppDatabase, private val prefs: PreferenceManager) {
    private val dao = db.redesignDao()

    /** Moves on at midnight while the app stays open. */
    private val today: Flow<LocalDate> = flow {
        while (true) {
            emit(LocalDate.now())
            delay(DAY_CHECK_MILLIS)
        }
    }.distinctUntilChanged()

    private val settings: Flow<Settings> = combine(
        listOf(
            prefs.getCurrency(), prefs.getLongValue(MONTH_START_DAY), prefs.getBooleanValue(READ_BANK_MESSAGES),
            prefs.getBooleanValue(BILL_REMINDERS), prefs.getBooleanValue(SUGGEST_CATEGORY, default = true),
            prefs.getLongValue(LAST_USED_BANK_ID), prefs.getBooleanValue(GOALS_EXPLAINED), prefs.getLongValue(LAST_BACKUP),
            prefs.getLongValue(LAST_INCOME_ACCOUNT),
        )
    ) {
        Settings(
            it[0] as CurrencyClass, (it[1] as Long).toInt().coerceAtLeast(1), it[2] as Boolean, it[3] as Boolean,
            it[4] as Boolean, it[5] as Long, it[8] as Long, it[6] as Boolean, it[7] as Long
        )
    }.distinctUntilChanged()

    @Suppress("UNCHECKED_CAST")
    val data: Flow<AppData> = combine(
        listOf(
            db.transactionDao().allTransactions(), db.categoryDao().allCategory, db.bankAccountsDao().allBankAccountsClass,
            dao.budgets(), dao.limits(), dao.categoryOrder(), dao.accountExtras(), dao.transactionExtras(), dao.bills(),
            dao.goals(), dao.contributions(), dao.pending(), dao.savedSearches(), settings, today,
        )
    ) {
        val order = (it[5] as List<CategoryOrder>).associate { o -> o.categoryId to o.position }
        AppData(
            transactions = it[0] as List<TransactionWithDetails>,
            categories = (it[1] as List<CategoryClass>).filter { c -> c.isActive }.sortedWith(
                compareBy({ c -> order[c.categoryId] ?: Int.MAX_VALUE }, { c -> c.categoryName.lowercase(Locale.getDefault()) })
            ),
            accounts = it[2] as List<BankAccountsClass>,
            budgets = it[3] as List<MonthlyBudget>,
            limits = it[4] as List<CategoryLimit>,
            accountExtras = (it[6] as List<AccountExtra>).associateBy { e -> e.bankAccountId },
            transactionExtras = (it[7] as List<TransactionExtra>).associateBy { e -> e.transactionId },
            bills = it[8] as List<Bill>,
            goals = it[9] as List<Goal>,
            contributions = it[10] as List<GoalContribution>,
            pending = it[11] as List<PendingExpense>,
            savedSearches = it[12] as List<SavedSearch>,
            settings = it[13] as Settings,
            today = it[14] as LocalDate,
        )
    }.conflate()

    private companion object {
        const val DAY_CHECK_MILLIS = 30_000L
    }
}
