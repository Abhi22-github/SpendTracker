package com.roaa.expensetracker.utilities

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val yearMonthDateLongFormat = DateTimeFormatter.ofPattern("yyyyMMdd", Locale.getDefault())

/** Converts this date to a number in yyyyMMdd form, the way dates are stored in the database. */
fun LocalDate.toLong(): Long {
    return this.format(yearMonthDateLongFormat).toLong()
}

/** Converts a yyyyMMdd number to a date. */
fun Long.toLocalDate(): LocalDate {
    val dateString = this.toString()
    return LocalDate.parse(dateString, yearMonthDateLongFormat)
}
