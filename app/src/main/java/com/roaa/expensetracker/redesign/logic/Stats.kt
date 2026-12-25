package com.roaa.expensetracker.redesign.logic

import java.math.BigDecimal
import java.math.RoundingMode
import java.time.DayOfWeek
import java.time.LocalDate

/** One counted expense. [isFixed] is for rent, instalments and bills. */
data class Spending(val day: LocalDate, val amount: BigDecimal, val isFixed: Boolean)

/** The numbers of the Stats page. */
class MonthStats(val period: Period, spending: List<Spending>, val dailyBudget: BigDecimal?, today: LocalDate) {
    val spent: BigDecimal = spending.sumOf { it.amount }
    val fixed: BigDecimal = spending.filter { it.isFixed }.sumOf { it.amount }
    val everyday: BigDecimal = spent - fixed
    val byDay: Map<LocalDate, BigDecimal> = spending.groupBy { it.day }.mapValues { (_, list) -> list.sumOf { it.amount } }
    val everydayByWeekday: Map<DayOfWeek, BigDecimal> =
        spending.filter { !it.isFixed }.groupBy { it.day.dayOfWeek }.mapValues { (_, list) -> list.sumOf { it.amount } }

    val daysGone: Int = period.daysGone(today)
    val averagePerDay: BigDecimal? = if (daysGone == 0) null else dailyAmount(spent, daysGone)
    val daysOver: Int = if (dailyBudget == null) 0 else byDay.values.count { it > dailyBudget }
    val daysWithNothing: Int = (daysGone - byDay.size).coerceAtLeast(0)

    /**
     * Total at the end of the month if everyday spending goes on like this. Fixed costs are not multiplied.
     * Null when the month is over, or too young to tell.
     */
    val expected: BigDecimal? =
        if (!period.isMonth || today !in period || daysGone <= TOO_EARLY) null
        else fixed + (everyday * period.days.toBigDecimal()).divide(daysGone.toBigDecimal(), 0, RoundingMode.HALF_UP)

    private companion object {
        const val TOO_EARLY = 5
    }
}
