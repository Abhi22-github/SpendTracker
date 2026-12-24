package com.roaa.expensetracker.redesign.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.math.BigDecimal

/** Budget that counts from [effectiveMonth] (yyyyMM) until a later row replaces it, so old months keep theirs. */
@Entity(tableName = "monthly_budget")
data class MonthlyBudget(
    @PrimaryKey val effectiveMonth: Int,
    val amount: BigDecimal,
    /** 0 turns the alert off. */
    val alertPercent: Int,
)

/** Limit that counts from [effectiveMonth] (yyyyMM). An amount of 0 means the limit was removed. */
@Entity(tableName = "category_limit", primaryKeys = ["categoryId", "effectiveMonth"])
data class CategoryLimit(val categoryId: Long, val effectiveMonth: Int, val amount: BigDecimal)

@Entity(tableName = "category_order")
data class CategoryOrder(@PrimaryKey val categoryId: Long, val position: Int)

/** Only the last digits of the account number are ever stored. */
@Entity(tableName = "account_extra")
data class AccountExtra(@PrimaryKey val bankAccountId: Long, val lastDigits: String, val matchMessages: Boolean)

@Entity(tableName = "transaction_extra")
data class TransactionExtra(@PrimaryKey val transactionId: Long, val receiptPath: String?, val billId: Long?)

@Entity(tableName = "bill")
data class Bill(
    @PrimaryKey(autoGenerate = true) val id: Long,
    val name: String,
    val amount: BigDecimal,
    /** Constants.EXPENSE or Constants.INCOME. */
    val type: String,
    /** A [Repeat] name. */
    val repeats: String,
    /** yyyyMMdd. */
    val nextDue: Long,
    /** Day of the month it was first due on, so the 31st comes back after a shorter month. */
    val anchorDay: Int,
    val categoryId: Long,
    val bankAccountId: Long,
    val remind: Boolean,
)

enum class Repeat(val label: String) { WEEKLY("Weekly"), MONTHLY("Monthly"), YEARLY("Yearly") }

@Entity(tableName = "goal")
data class Goal(
    @PrimaryKey(autoGenerate = true) val id: Long,
    val name: String,
    val icon: Int,
    val target: BigDecimal,
    /** yyyyMMdd, or null when there is no end date. */
    val finishBy: Long?,
    val addLeftover: Boolean,
)

/** Money labelled for a goal. [leftoverMonth] (yyyyMM) is set when the app moved it at the end of a month. */
@Entity(tableName = "goal_contribution", indices = [Index("goalId")])
data class GoalContribution(
    @PrimaryKey(autoGenerate = true) val id: Long,
    val goalId: Long,
    val amount: BigDecimal,
    val date: Long,
    val leftoverMonth: Int?,
)

enum class PendingStatus { NEW, ADDED, SKIPPED }

/** Payment found in a bank message. It counts in no total until its status is ADDED. */
@Entity(
    tableName = "pending_expense",
    indices = [Index(value = ["amount", "accountDigits", "minute"], unique = true)]
)
data class PendingExpense(
    @PrimaryKey(autoGenerate = true) val id: Long,
    val amount: BigDecimal,
    val shop: String,
    val message: String,
    val accountDigits: String,
    /** Epoch minutes, so the same payment reported twice is kept once. */
    val minute: Long,
    val categoryId: Long,
    val status: String,
)

/** Category picked for a shop before. */
@Entity(tableName = "shop_category")
data class ShopCategory(@PrimaryKey val shop: String, val categoryId: Long)

@Entity(tableName = "saved_search")
data class SavedSearch(
    @PrimaryKey(autoGenerate = true) val id: Long,
    val text: String,
    val months: Int?,
    val type: String?,
    val minAmount: BigDecimal?,
    val accountId: Long?,
    val categoryId: Long?,
)
