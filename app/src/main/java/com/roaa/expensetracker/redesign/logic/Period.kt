package com.roaa.expensetracker.redesign.logic

import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

/** Budget month, named after the calendar month it starts in. */
data class Period(val month: YearMonth, val startDay: Int) {
    val start: LocalDate = month.atDay(startDay)
    val end: LocalDate = month.plusMonths(1).atDay(startDay).minusDays(1)
    val days: Int = ChronoUnit.DAYS.between(start, end).toInt() + 1
    /** Key used in the database, yyyyMM. */
    val key: Int = month.key

    operator fun contains(date: LocalDate) = date in start..end

    /** Days left after [today]: 0 on the last day, all days for a future period, 0 for a past one. */
    fun daysAfter(today: LocalDate): Int = when {
        today < start -> days
        today > end -> 0
        else -> ChronoUnit.DAYS.between(today, end).toInt()
    }

    /** Days of the period up to and including [today]. */
    fun daysGone(today: LocalDate): Int = when {
        today < start -> 0
        today > end -> days
        else -> days - daysAfter(today)
    }

    companion object {
        /** The highest start day, so that every month has it. */
        const val MAX_START_DAY = 28

        fun containing(date: LocalDate, startDay: Int): Period {
            val month = YearMonth.from(date)
            return Period(if (date.dayOfMonth >= startDay) month else month.minusMonths(1), startDay)
        }
    }
}

val YearMonth.key: Int get() = year * 100 + monthValue
