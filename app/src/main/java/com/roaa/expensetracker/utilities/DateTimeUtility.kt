package com.roaa.expensetracker.utilities

import com.roaa.expensetracker.model.uiDataModels.TotalExpenseIncomeClass
import okhttp3.internal.toLongOrDefault
import java.math.BigDecimal
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import java.util.Calendar
import java.util.Date
import java.util.Locale


val monthWithYearFormat = DateTimeFormatter.ofPattern("MMM uuuu", Locale.getDefault())
val monthWithYearCommaFormat = DateTimeFormatter.ofPattern("MMM,uuuu", Locale.getDefault())
val fullMonthNameWithYearFormat = DateTimeFormatter.ofPattern("MMMM uuuu", Locale.getDefault())
val fullMonthNameFormat = DateTimeFormatter.ofPattern("MMMM", Locale.getDefault())
val yearMonthDateLongFormat = DateTimeFormatter.ofPattern("yyyyMMdd", Locale.getDefault())
val showDateFormat = DateTimeFormatter.ofPattern("dd MMM,yyyy", Locale.getDefault())
val onlyDayName = DateTimeFormatter.ofPattern("EEE", Locale.getDefault())
val only2LetterDate = DateTimeFormatter.ofPattern("dd", Locale.getDefault())
val dayMonthFormat = DateTimeFormatter.ofPattern("dd MMM", Locale.getDefault())

/** Returns the first day of [prevMonth] and the last day of [nextMonth] in yyyyMMdd form. */
fun getFirstAndLastDateOfGivenPeriod(prevMonth: LocalDate, nextMonth: LocalDate): Pair<Long, Long> {

    val firstDate = prevMonth.withDayOfMonth(1)

    val lastDate = nextMonth.withDayOfMonth(nextMonth.lengthOfMonth())

    return Pair(
        firstDate.format(yearMonthDateLongFormat).toLong(),
        lastDate.format(yearMonthDateLongFormat).toLong()
    )
}

/*
* Extension Functions for Local Date
*/
/** Converts this date to a number in yyyyMMdd form, the way dates are stored in the database. */
fun LocalDate.toLong(): Long {
    return this.format(yearMonthDateLongFormat).toLong()
}

/** Converts a yyyyMMdd number to a date. */
fun Long.toLocalDate(): LocalDate {
    val dateString = this.toString()
    return LocalDate.parse(dateString, yearMonthDateLongFormat)
}


/** Formats this date as day and month, such as "05 Mar". */
fun LocalDate.toDisplayStringForMonth(): String {
    return this.format(DateTimeFormatter.ofPattern("dd MMM")).toString()
}

/** Formats this date with day, month and year. */
fun LocalDate.toDisplayStringForMonthWithYear(): String {
    return this.format(showDateFormat).toString()
}

/** Formats epoch milliseconds as a date, such as "Mar 05,2025". */
fun Long.toDisplayDate(): String {
    // Create a DateFormatter object for displaying date in specified format.
    val formatter: SimpleDateFormat = SimpleDateFormat("MMM dd,yyyy")

    // Create a calendar object that will convert the date and time value in milliseconds to date.
    val calendar: Calendar = Calendar.getInstance()
    calendar.setTimeInMillis(this)
    return formatter.format(calendar.getTime())
}

/** Returns the epoch milliseconds of midnight UTC on this date. */
fun LocalDate.toLongMillis(): Long {
    // Convert LocalDate to LocalDateTime at midnight (start of the day)
    val localDateTime = this.atStartOfDay()

    // Convert LocalDateTime to Instant (UTC time)
    val instant = localDateTime.toInstant(ZoneOffset.UTC)

    // Return the milliseconds from the epoch (1970-01-01T00:00:00Z)
    return instant.toEpochMilli()
}

/** Converts epoch milliseconds to the UTC date in yyyyMMdd form. */
fun Long.LongMillisToNormalLong(): Long {
    // Convert milliseconds to Instant
    val instant = Instant.ofEpochMilli(this)
    // Convert Instant to LocalDate (using UTC)
    return instant.atZone(ZoneOffset.UTC).toLocalDate().toLong()
}

/** Formats this date with day, month and year. Despite its name, the weekday is not included. */
fun LocalDate.toDateWithDayName(): String {
    return "${this.format(showDateFormat)}"
}

/** Formats this date as day and month. */
fun LocalDate.toDayMonthFormat(): String {
    return this.format(dayMonthFormat)
}


/** Formats an amount with grouping and without decimals. */
fun parseAmount(amount: BigDecimal): String {
    val formatter = DecimalFormat("##,##,##,###")
    return formatter.format(amount.toFloat())
}

/** Formats an amount with grouping and two decimals. */
fun parseAmountWithPrecision(amount: BigDecimal): String {
    val formatter = DecimalFormat("#,##,##0.00")
    return formatter.format(amount.toFloat())
}


/** Maps each date (yyyyMMdd) to its expense and income. */
fun convertTotalExpenseIncomeClassToMap(totalExpenseIncomeClassList: List<TotalExpenseIncomeClass>): HashMap<Long, Pair<BigDecimal, BigDecimal>> {
    val map = hashMapOf<Long, Pair<BigDecimal, BigDecimal>>()
    totalExpenseIncomeClassList.forEach { it ->
        map[it.date] = Pair(it.totalExpense, it.totalIncome)
    }
    return map
}

/** Returns where this value lies between [min] and [max], reversed: 1 at [min] or below, 0 at [max] or above. */
fun Float.clamp(min: Float, max: Float): Float =
    (1f - ((this.coerceIn(min, max) - min) / (max - min)))

/** Returns the ten days after [date] in ISO format. */
fun getNext10Dates(date: LocalDate): List<String> {
    val next10Dates = mutableListOf<String>()

    for (i in 1..10) {
        val nextDate = date.plusDays(i.toLong())
        val formattedDate = nextDate.toNormalString()
        next10Dates.add(formattedDate)
    }
    return next10Dates
}

/** Returns the ten days before [date] in ISO format, latest first. */
fun getPrev10Dates(date: LocalDate): List<String> {

    val prev10Dates = mutableListOf<String>()

    for (i in 1..10) {
        val prevDate = date.minusDays(i.toLong())
        val formattedDate = prevDate.toNormalString()
        prev10Dates.add(formattedDate)
    }
    return prev10Dates
}

/** Returns [date]'s month with the 50 months before and after it, such as "Mar,2025". */
fun getPreviousAndNext100Months(date: LocalDate): List<String> {
    val allMonths = mutableListOf<String>()
    for (i in 50 downTo 1) {
        val previousMonth = date.minusMonths(i.toLong())  // Subtract days for previous dates
        val formattedPrevMonth =
            previousMonth.format(monthWithYearCommaFormat)
        allMonths.add(formattedPrevMonth)
    }

    allMonths.add(date.format(monthWithYearCommaFormat))

    for (i in 1..50) {
        val nextMonth = date.plusMonths(i.toLong())  // Add days for next dates
        val formattedNextMonth = nextMonth.format(monthWithYearCommaFormat)
        allMonths.add(formattedNextMonth)
    }
    return allMonths
}

/** Returns [date]'s month with the 250 months before and after it, such as "Mar 2025". */
fun getPreviousAndNext500Months(date: LocalDate): List<String> {
    val allMonths = mutableListOf<String>()
    for (i in 250 downTo 1) {
        val previousMonth = date.minusMonths(i.toLong())  // Subtract days for previous dates
        val formattedPrevMonth =
            previousMonth.format(monthWithYearFormat)
        allMonths.add(formattedPrevMonth)
    }

    allMonths.add(date.format(monthWithYearFormat))

    for (i in 1..250) {
        val nextMonth = date.plusMonths(i.toLong())  // Add days for next dates
        val formattedNextMonth = nextMonth.format(monthWithYearFormat)
        allMonths.add(formattedNextMonth)
    }
    return allMonths
}

/** Returns the number of days from [startDate] to [endDate], counting both. */
fun getDayDifference(startDate: LocalDate, endDate: LocalDate): Long {
    return Math.abs(ChronoUnit.DAYS.between(startDate, endDate) + 1)
}

/** Returns 100 Monday to Sunday weeks as text, from 50 weeks ago to 49 weeks ahead. */
fun getPreviousAndNext100Weeks(): List<String> {
    val currentDate = LocalDate.now()

    val currentWeekStart =
        currentDate.with(TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY))

    val weekList = mutableListOf<String>()

    for (i in -50..49) {
        val startOfWeek = currentWeekStart.plus(i.toLong(), ChronoUnit.WEEKS)
        val endOfWeek = startOfWeek.plus(6, ChronoUnit.DAYS)

        weekList.add("${startOfWeek.format(dayMonthFormat)} - ${endOfWeek.format(showDateFormat)}")
    }

    return weekList
}

/** Returns [date] with the 250 days before and after it, formatted with day, month and year. */
fun getPreviousAndNext500DaysForFilter(date: LocalDate): List<String> {
    val allDates = mutableListOf<String>()
    for (i in 250 downTo 1) {
        val previousDate = date.minusDays(i.toLong())  // Subtract days for previous dates
        val formattedPrevDate =
            previousDate.format(showDateFormat)
        allDates.add(formattedPrevDate)
    }

    allDates.add(date.format(showDateFormat))

    for (i in 1..250) {
        val nextDate = date.plusDays(i.toLong())  // Add days for next dates
        val formattedNextDate = nextDate.format(showDateFormat)
        allDates.add(formattedNextDate)
    }
    return allDates
}

/** Returns [date] with the 250 days before and after it as "weekday,day of month". */
fun getPreviousAndNext500Days(date: LocalDate): List<String> {
    val allDates = mutableListOf<String>()
    for (i in 250 downTo 1) {
        val previousDate = date.minusDays(i.toLong())  // Subtract days for previous dates
        val formattedPrevDate =
            "${previousDate.format(onlyDayName)},${previousDate.format(only2LetterDate)}"
        allDates.add(formattedPrevDate)
    }

    allDates.add("${date.format(onlyDayName)},${date.format(only2LetterDate)}")

    for (i in 1..250) {
        val nextDate = date.plusDays(i.toLong())  // Add days for next dates
        val formattedNextDate =
            "${nextDate.format(onlyDayName)},${nextDate.format(only2LetterDate)}"
        allDates.add(formattedNextDate)
    }
    return allDates
}

/** Returns the first and last day of [localDate]'s month in yyyyMMdd form. */
fun getFirstAndLastDayOfGivenMonthDate(localDate: LocalDate): Pair<Long, Long> {
    val firstDayOfMonth = localDate.withDayOfMonth(1)
    // Get the last day of the month
    val lastDayOfMonth = firstDayOfMonth.withDayOfMonth(firstDayOfMonth.lengthOfMonth())

    return Pair(firstDayOfMonth.toLong(), lastDayOfMonth.toLong())
}

/** Returns a 42 day calendar grid for [localDate]'s month, filled up with days of the months around it. */
fun getCalendarForMonthFromDate(localDate: LocalDate): List<LocalDate> {
    // Get the first day of the month
    val firstDayOfMonth = localDate.withDayOfMonth(1)
    // Get the last day of the month
    val lastDayOfMonth = firstDayOfMonth.withDayOfMonth(firstDayOfMonth.lengthOfMonth())

    // Calculate the start day of the week for the first day of the month
    val startDayOfWeek = firstDayOfMonth.dayOfWeek

    // Prepare the list to hold the calendar grid
    val calendarGrid = mutableListOf<LocalDate>()

    // Step 1: Add dates from the previous month to fill the first row
    val prevMonthLastDay = firstDayOfMonth.minusDays(1)
    val prevMonthStartDate = firstDayOfMonth.minusDays(startDayOfWeek.value.toLong())
    var prevMonthDate = prevMonthStartDate
    while (prevMonthDate.isBefore(firstDayOfMonth)) {
        calendarGrid.add(prevMonthDate)
        prevMonthDate = prevMonthDate.plusDays(1)
    }

    // Step 2: Add all the dates of the current month
    var currentDate = firstDayOfMonth
    while (currentDate.isBefore(lastDayOfMonth.plusDays(1))) {
        calendarGrid.add(currentDate)
        currentDate = currentDate.plusDays(1)
    }

    // Step 3: Add dates from the next month to fill the grid to 42 dates
    val nextMonthDate = lastDayOfMonth.plusDays(1)
    var nextDate = nextMonthDate
    while (calendarGrid.size < 42) { // Ensure the grid has exactly 42 dates
        calendarGrid.add(nextDate)
        nextDate = nextDate.plusDays(1)
    }

    return calendarGrid
}


/** Returns [date] with the 50 days before and after it in ISO format. */
fun getPreviousAndNextDays(date: LocalDate): MutableList<String> {
    val allDates = mutableListOf<String>()

    for (i in 50 downTo 1) {
        val previousDate = date.minusDays(i.toLong())  // Subtract days for previous dates
        val formattedPrevDate = previousDate.toNormalString()
        allDates.add(formattedPrevDate)
    }

    allDates.add(date.toNormalString())

    for (i in 1..50) {
        val nextDate = date.plusDays(i.toLong())  // Add days for next dates
        val formattedNextDate = nextDate.toNormalString()
        allDates.add(formattedNextDate)
    }
    return allDates
}

/** Parses text in yyyyMMdd form as a date. */
fun String.toLocalDate() = run { LocalDate.parse(this, yearMonthDateLongFormat) }

/** Formats this date in ISO format, such as "2025-03-05". */
fun LocalDate.toNormalString() = run { this.format(DateTimeFormatter.ISO_LOCAL_DATE) }

/** Formats this date for display, such as "Mar 05,2025". */
fun LocalDate.toDisplayDate() = run { this.format(DateTimeFormatter.ofPattern("MMM dd,yyyy")) }

/** Formats epoch milliseconds as a date, such as "05 Mar 2025". */
fun convertMillisToDateString(millis: Long): String {
    val format = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
    val date = Date(millis)
    return format.format(date)
}

/** Returns the digits in [input] as one number, or 0 when there are none. */
fun extractNumbers(input: String): Long {
    return input.filter { it.isDigit() }.toLongOrDefault(0L)
}

/** Returns the full name of the current month. */
fun getCurrentMonthName() =
    run { LocalDate.now().month.getDisplayName(TextStyle.FULL, Locale.getDefault()) }

/** Returns the number of days left in this month, not counting today. */
fun getRemainingDaysInCurrentMonth(): Long = run {
    val currentDate = LocalDate.now()
    val lastDayOfMonth = currentDate.withDayOfMonth(currentDate.lengthOfMonth())
    return java.time.temporal.ChronoUnit.DAYS.between(currentDate, lastDayOfMonth)
}

/** Returns today in yyyyMMdd form. */
fun getCurrentDate() = run { LocalDate.now().toLong() }

/** Returns the first day of this month in yyyyMMdd form. */
fun getMonthStartDate() =
    run { LocalDate.now().withDayOfMonth(1).toLong() }

/** Returns the last day of this month in yyyyMMdd form. */
fun getMonthEndDate() =
    run { LocalDate.now().withDayOfMonth(LocalDate.now().lengthOfMonth()).toLong() }

/** Returns the number of days between today and [endDate], also when it has passed. */
fun getDaysRemaining(endDate: LocalDate): Long = run {
    return Math.abs(java.time.temporal.ChronoUnit.DAYS.between(endDate, LocalDate.now()))
}

val dayNameList = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")

/**
 * Returns the days of [monthStartDate]'s month for the budget calendar, marking those within the budget.
 *
 * The list starts with placeholder days so that the first day falls under its weekday.
 */
fun datesListForMonth(
    monthStartDate: LocalDate,
    budgetMonthStartDate: Long,
    budgetMonthEndDate: Long,
): List<CalenderDayState> = run {
    val firstDayOfMonth = monthStartDate.withDayOfMonth(1)
    val lastDayOfMonth = firstDayOfMonth.withDayOfMonth(firstDayOfMonth.lengthOfMonth())
    val startDayOfWeek = firstDayOfMonth.dayOfWeek

    val budgetStartDate = budgetMonthStartDate
    val budgetEndDate = budgetMonthEndDate
    val calendarGrid = mutableListOf<CalenderDayState>()


    for (i in 1..startDayOfWeek.value) {
        calendarGrid.add(CalenderDayState("-1", 0L, false, DayState.OUT_OF_BUDGET))
    }

    for (i in firstDayOfMonth.toLong()..lastDayOfMonth.toLong()) {
        if (i in budgetStartDate..budgetEndDate) {
            calendarGrid.add(
                CalenderDayState(
                    i.toString().takeLast(2),
                    i,
                    true,
                    DayState.NOT_STARTED
                )
            )
        } else {
            calendarGrid.add(
                CalenderDayState(
                    i.toString().takeLast(2),
                    i,
                    false,
                    DayState.OUT_OF_BUDGET
                )
            )
        }
    }
    calendarGrid
}

/** Returns the same calendar grid as [getCalendarForMonthFromDate]. */
fun getCalendarForMonthFromDateIncludingPrevMont(localDate: LocalDate): List<LocalDate> {
    // Get the first day of the month
    val firstDayOfMonth = localDate.withDayOfMonth(1)
    // Get the last day of the month
    val lastDayOfMonth = firstDayOfMonth.withDayOfMonth(firstDayOfMonth.lengthOfMonth())

    // Calculate the start day of the week for the first day of the month
    val startDayOfWeek = firstDayOfMonth.dayOfWeek

    // Prepare the list to hold the calendar grid
    val calendarGrid = mutableListOf<LocalDate>()

    // Step 1: Add dates from the previous month to fill the first row
    val prevMonthLastDay = firstDayOfMonth.minusDays(1)
    val prevMonthStartDate = firstDayOfMonth.minusDays(startDayOfWeek.value.toLong())
    var prevMonthDate = prevMonthStartDate
    while (prevMonthDate.isBefore(firstDayOfMonth)) {
        calendarGrid.add(prevMonthDate)
        prevMonthDate = prevMonthDate.plusDays(1)
    }

    // Step 2: Add all the dates of the current month
    var currentDate = firstDayOfMonth
    while (currentDate.isBefore(lastDayOfMonth.plusDays(1))) {
        calendarGrid.add(currentDate)
        currentDate = currentDate.plusDays(1)
    }

    // Step 3: Add dates from the next month to fill the grid to 42 dates
    val nextMonthDate = lastDayOfMonth.plusDays(1)
    var nextDate = nextMonthDate
    while (calendarGrid.size < 42) { // Ensure the grid has exactly 42 dates
        calendarGrid.add(nextDate)
        nextDate = nextDate.plusDays(1)
    }
    return calendarGrid
}

/** Returns every date from [startDate] to [endDate] in yyyyMMdd form. */
fun getValidDatesListFromLong(startDate: LocalDate, endDate: LocalDate): List<Long> {
    return generateSequence(startDate) { date ->
        date.plusDays(1).takeIf { it <= endDate }
    }.map {
        it.toLong()
    }.toList()
}

val currentMonth = LocalDate.now().format(DateTimeFormatter.ofPattern("MMM uuuu"))
val currentDay = LocalDate.now().format(DateTimeFormatter.ofPattern("dd"))
val currentYear = LocalDate.now().format(DateTimeFormatter.ofPattern("uuuu"))

/** Returns the first and last day (yyyyMMdd) of a month such as "Mar 2025". */
fun getFirstAndLastMonth(month: String) = run {
    val yearMonth = YearMonth.parse(month.trim(), monthWithYearFormat)
    Pair(yearMonth.atDay(1).toLong(), yearMonth.atEndOfMonth().toLong())
}

/** Formats the month of [date], such as "Mar 2025". */
fun getMonthFromLocalDate(date: LocalDate) = run {
    date.format(monthWithYearFormat)
}

/** Converts a month such as "Mar 2025" to its full name without the year. */
fun convertToWholeMonthName(monthWithYear: String): String = run {
    val yearMonth = YearMonth.parse(monthWithYear.trim(), monthWithYearFormat)
    yearMonth.format(fullMonthNameFormat)
}

/** Converts a month such as "Mar 2025" to its full name with the year. */
fun convertMonthShortToFullName(monthWithYear: String) = run {
    val yearMonth = YearMonth.parse(monthWithYear.trim(), monthWithYearFormat)
    yearMonth.format(fullMonthNameWithYearFormat)
}

/** Returns each day of a month such as "Mar 2025" as a "5 Wed" label with its yyyyMMdd date. */
fun getAllDatesWithDayNameForMonth(monthYear: String): List<Pair<String, Long>> {
    // Parse the input string (e.g., "Feb 2024") into a YearMonth object
    val formatter = DateTimeFormatter.ofPattern("MMM yyyy")
    val yearMonth = YearMonth.parse(monthYear, formatter)

    // Generate all dates in the month with day names
    return (1..yearMonth.lengthOfMonth()).map { day ->
        val date = yearMonth.atDay(day)
        val dayOfMonth = date.dayOfMonth // Get the day of the month (e.g., 1, 2, 3)
        val dayName = date.dayOfWeek.getDisplayName(
            TextStyle.SHORT,
            Locale.getDefault()
        ) // Full day name (e.g., "Thursday")
        Pair("$dayOfMonth $dayName", date.toLong()) // Format: "01 Thursday"
    }
}

/** Returns how many months [month], such as "Mar 2025", is from the current one. Past months are negative. */
fun calculateEffectivePage(month: String) = run {
    val yearMonth: YearMonth = YearMonth.parse(month.trim(), monthWithYearFormat)
    val currentMonth: YearMonth = YearMonth.now()
    currentMonth.until(yearMonth, ChronoUnit.MONTHS)
}

/** Returns each day from [startDate] to [endDate] as a "5 Wed" label with its yyyyMMdd date. */
fun getDatesBetween(startDate: LocalDate, endDate: LocalDate): List<Pair<String, Long>> {
    return generateSequence(startDate) { date ->
        date.plusDays(1).takeIf { it <= endDate }
    }.map {
        val dayOfMonth = it.dayOfMonth // Get the day of the month (e.g., 1, 2, 3)
        val dayName = it.dayOfWeek.getDisplayName(
            TextStyle.SHORT,
            Locale.getDefault()
        ) // Full day name (e.g., "Thursday")
        "$dayOfMonth $dayName" to it.toLong() // Pair<String, Long>
    }.toList()
}

/** Returns every month from [startDate] to [endDate], both included. */
fun getMonthsBetween(startDate: LocalDate, endDate: LocalDate): List<YearMonth> {
    val months = mutableListOf<YearMonth>()
    var current = YearMonth.from(startDate)

    while (current <= YearMonth.from(endDate)) {
        months.add(current)
        current = current.plusMonths(1) // Move to the next month
    }

    return months
}

/** Returns every date of [monthYear]. */
fun getAllDatesInMonth(monthYear: YearMonth): List<LocalDate> {
    val daysInMonth = monthYear.lengthOfMonth() // Get total days in the month
    return (1..daysInMonth).map { day -> LocalDate.of(monthYear.year, monthYear.monthValue, day) }
}

/** Converts a 24-hour value to its 12-hour value and AM or PM. [minute] is not used. */
fun convertTo12HourFormat(hour24: Int, minute: Int): Pair<Int, String> {
    return when {
        hour24 == 0 -> Pair(12, "AM")  // 00:00 becomes 12 AM
        hour24 < 12 -> Pair(hour24, "AM")
        hour24 == 12 -> Pair(12, "PM")
        else -> Pair(hour24 - 12, "PM")
    }
}

/** Formats a 12-hour time, such as "9:05 PM". */
fun formatTimeForDisplay(hour: Int, minute: Int, amPm: String): String {
    return String.format("%d:%02d %s", hour, minute, amPm)
}

/** Returns the epoch milliseconds of a date and time in [zoneId]. */
fun convertToEpochMillis(
    date: LocalDate,
    hour: Int,
    minute: Int,
    zoneId: ZoneId = ZoneId.systemDefault()
): Long {
    val localDateTime = LocalDateTime.of(date, LocalTime.of(hour, minute))
    return localDateTime.atZone(zoneId).toInstant().toEpochMilli()
}

/** Returns the hour and minute of [millis] in the device's time zone. */
fun extractTimeFromMillis(millis: Long): Pair<Int, Int> {
    val instant = Instant.ofEpochMilli(millis)
    val zonedDateTime = instant.atZone(ZoneId.systemDefault())
    return zonedDateTime.hour to zonedDateTime.minute
}
