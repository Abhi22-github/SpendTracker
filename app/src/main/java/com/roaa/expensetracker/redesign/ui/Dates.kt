package com.roaa.expensetracker.redesign.ui

import com.roaa.expensetracker.redesign.logic.Period
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

private fun format(pattern: String) = DateTimeFormatter.ofPattern(pattern, Locale.getDefault())

/** 24 December */
val LocalDate.dayMonthLong: String get() = format(format("d MMMM"))
/** 24 Dec */
val LocalDate.dayMonth: String get() = format(format("d MMM"))
/** 24 Dec 2026 */
val LocalDate.full: String get() = format(format("d MMM uuuu"))
/** December */
val YearMonth.monthName: String get() = format(format("LLLL"))
/** Dec */
val YearMonth.shortName: String get() = format(format("LLL"))

/** December, or December 2025 when it is not this year. */
fun YearMonth.label(today: LocalDate): String = if (year == today.year) monthName else "$monthName $year"

/** The month's name, or its dates when it does not start on the 1st or was picked. */
fun Period.label(today: LocalDate): String = when {
    isMonth && startDay == 1 -> month.label(today)
    start == end -> start.relative(today)
    !isMonth && (start.year != today.year || end.year != today.year) -> "${start.full} to ${end.full}"
    else -> "${start.dayMonth} to ${end.dayMonth}"
}

/** Today, Yesterday, 22 Dec or 22 Dec 2025. */
fun LocalDate.relative(today: LocalDate): String = when {
    this == today -> "Today"
    this == today.minusDays(1) -> "Yesterday"
    year == today.year -> dayMonth
    else -> full
}

/** Today, Yesterday, Tue, 22 Dec or Mon, 22 Dec 2025. */
fun LocalDate.withWeekday(today: LocalDate): String =
    if (this == today || this == today.minusDays(1)) relative(today) else format(format("EEE")) + ", " + relative(today)

/** 24 Dec, 5:10 PM */
fun LocalDateTime.withTime(): String = toLocalDate().dayMonth + ", " + format(format("h:mm a")).uppercase(Locale.getDefault())

/** 1 Jan, in 8 days */
fun LocalDate.countdown(today: LocalDate): String = dayMonth + when (val days = ChronoUnit.DAYS.between(today, this)) {
    0L -> ", today"
    1L -> ", tomorrow"
    in 2..Long.MAX_VALUE -> ", in $days days"
    -1L -> ", 1 day late"
    else -> ", ${-days} days late"
}
