package com.roaa.expensetracker.redesign.logic

import com.roaa.expensetracker.redesign.data.Repeat
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

/** Next due date after [due]. Monthly and yearly bills use the last day when a month is too short for [anchorDay]. */
fun nextDue(due: LocalDate, repeats: Repeat, anchorDay: Int): LocalDate = when (repeats) {
    Repeat.WEEKLY -> due.plusWeeks(1)
    Repeat.MONTHLY -> YearMonth.from(due).plusMonths(1).atDayOrEnd(anchorDay)
    Repeat.YEARLY -> YearMonth.from(due).plusYears(1).atDayOrEnd(anchorDay)
}

private fun YearMonth.atDayOrEnd(day: Int) = atDay(day.coerceAtMost(lengthOfMonth()))

/** Every date in [range] on which a bill that is next due on [due] falls. */
fun dueDatesIn(range: ClosedRange<LocalDate>, due: LocalDate, repeats: Repeat, anchorDay: Int): List<LocalDate> =
    generateSequence(due) { nextDue(it, repeats, anchorDay) }
        .takeWhile { it <= range.endInclusive }.filter { it >= range.start }.toList()

/** What to put aside each full month to have [amount] by [finishBy], rounded up to 10. */
fun monthlyForGoal(amount: BigDecimal, today: LocalDate, finishBy: LocalDate): BigDecimal {
    val months = ChronoUnit.MONTHS.between(today, finishBy.plusDays(1)).coerceAtLeast(1)
    val ten = BigDecimal.TEN
    return amount.divide(months.toBigDecimal() * ten, 0, RoundingMode.UP) * ten
}

/** Largest first digits a keypad amount may have. */
const val MAX_WHOLE_DIGITS = 7
private const val MAX_DECIMALS = 2
const val KEY_DELETE = '<'

/** Text of the amount after [key] is pressed. */
fun pressKey(current: String, key: Char): String = when {
    key == KEY_DELETE -> current.dropLast(1)
    key == '.' -> if ('.' in current) current else current.ifEmpty { "0" } + "."
    '.' in current -> if (current.substringAfter('.').length < MAX_DECIMALS) current + key else current
    current == "0" -> key.toString()
    current.length < MAX_WHOLE_DIGITS -> current + key
    else -> current
}

/** Amount typed as [text], or null when it is not a number above zero. */
fun parseTyped(text: String): BigDecimal? =
    text.filter { it.isDigit() || it == '.' }.toBigDecimalOrNull()?.takeIf { it.signum() > 0 }

/** Monthly budgets to start from, in amounts that fit the currency. */
fun budgetPresets(currencyCode: String): List<BigDecimal> = when (currencyCode) {
    "INR" -> listOf(15_000, 20_000, 30_000)
    "PKR", "LKR", "NPR", "BDT", "PHP", "THB", "RUB", "EGP", "NGN", "KES" -> listOf(20_000, 40_000, 60_000)
    "JPY", "HUF" -> listOf(100_000, 200_000, 300_000)
    "KRW" -> listOf(1_000_000, 2_000_000, 3_000_000)
    "IDR", "VND" -> listOf(3_000_000, 5_000_000, 8_000_000)
    else -> listOf(1_000, 2_000, 3_000)
}.map { it.toBigDecimal() }

/** Two small amounts to pick from when money is moved to a goal. */
fun shortcutAmounts(currencyCode: String): List<BigDecimal> =
    if (currencyCode == "INR") listOf(1_000.toBigDecimal(), 5_000.toBigDecimal()) else
        budgetPresets(currencyCode).first().let { listOf(it / 20.toBigDecimal(), it / 4.toBigDecimal()) }
