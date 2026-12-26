package com.roaa.expensetracker.redesign.logic

import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate

/**
 * Where the spending stands against a budget or a category limit. Every place that shows such a number
 * uses this class, so they always agree.
 */
data class BudgetStatus(
    val period: Period,
    /** Null when no budget is set. */
    val budget: BigDecimal?,
    val spent: BigDecimal,
    val today: LocalDate,
) {
    val left: BigDecimal = ((budget ?: BigDecimal.ZERO) - spent).max(BigDecimal.ZERO)
    val over: BigDecimal = if (budget == null) BigDecimal.ZERO else (spent - budget).max(BigDecimal.ZERO)
    val isOver: Boolean = over.signum() > 0

    /** Days that can still be spent on, today included: 1 on the last day, 0 once the period is over. */
    val daysLeft: Int = when {
        today < period.start -> period.days
        today > period.end -> 0
        else -> period.daysAfter(today) + 1
    }

    /** What can be spent on each of the [daysLeft], or null when the period is over. */
    val perDay: BigDecimal? = if (daysLeft == 0) null else dailyAmount(left, daysLeft)

    /** Spent share of the budget, not capped at 1. */
    val spentShare: Float = budget.shareOf(spent)

    val goneShare: Float = period.daysGone(today).toFloat() / period.days
    val isOnTrack: Boolean = spentShare <= goneShare

    /** The budget spread evenly over the whole period. */
    val dailyBudget: BigDecimal? = budget?.let { dailyAmount(it, period.days) }

    val isCloseToLimit: Boolean = spentShare >= CLOSE_SHARE

    companion object {
        const val CLOSE_SHARE = 0.8f
    }
}

fun dailyAmount(budget: BigDecimal, days: Int): BigDecimal = budget.divide(days.toBigDecimal(), 0, RoundingMode.DOWN)

private fun BigDecimal?.shareOf(part: BigDecimal): Float = when {
    this == null -> 0f
    signum() == 0 -> if (part.signum() > 0) Float.MAX_VALUE else 0f
    else -> part.divide(this, 4, RoundingMode.HALF_UP).toFloat()
}
