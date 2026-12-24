package com.roaa.expensetracker.utilities

import com.roaa.expensetracker.assertAmount
import com.roaa.expensetracker.model.uiDataModels.TotalExpenseIncomeClass
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZoneOffset

class DateTimeUtilityTest {
    private val date = LocalDate.of(2025, 3, 5)
    private val leapDay = LocalDate.of(2024, 2, 29)

    @Test
    fun `local date and long convert both ways`() {
        assertEquals(20250305L, date.toLong())
        assertEquals(date, 20250305L.toLocalDate())
        assertEquals(leapDay, "20240229".toLocalDate())
    }

    @Test
    fun `date and utc millis convert both ways`() {
        assertEquals(date.atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli(), date.toLongMillis())
        assertEquals(20250305L, date.toLongMillis().LongMillisToNormalLong())
    }

    @Test
    fun `display formats`() {
        assertEquals("05 Mar", date.toDisplayStringForMonth())
        assertEquals("05 Mar,2025", date.toDisplayStringForMonthWithYear())
        assertEquals("05 Mar,2025", date.toDateWithDayName())
        assertEquals("05 Mar", date.toDayMonthFormat())
        assertEquals("2025-03-05", date.toNormalString())
        assertEquals("Mar 05,2025", date.toDisplayDate())
        assertEquals("Mar 2025", getMonthFromLocalDate(date))
        val noon = date.atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        assertEquals("Mar 05,2025", noon.toDisplayDate())
        assertEquals("05 Mar 2025", convertMillisToDateString(noon))
    }

    @Test
    fun `display date keeps calendar year at the end of december`() {
        assertEquals("Dec 30,2024", LocalDate.of(2024, 12, 30).toDisplayDate())
    }

    @Test
    fun `millis date string keeps calendar year at the end of december`() {
        val noon = LocalDate.of(2024, 12, 30).atTime(12, 0)
            .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        assertEquals("30 Dec 2024", convertMillisToDateString(noon))
    }

    @Test
    fun `month boundaries`() {
        assertEquals(20240201L to 20240229L, getFirstAndLastDayOfGivenMonthDate(leapDay))
        assertEquals(20240201L to 20250331L, getFirstAndLastDateOfGivenPeriod(leapDay, date))
        assertEquals(20240201L to 20240229L, getFirstAndLastMonth(" Feb 2024 "))
        val today = LocalDate.now()
        assertEquals(today.withDayOfMonth(1).toLong(), getMonthStartDate())
        assertEquals(today.withDayOfMonth(today.lengthOfMonth()).toLong(), getMonthEndDate())
        assertEquals(today.toLong(), getCurrentDate())
        assertEquals((today.lengthOfMonth() - today.dayOfMonth).toLong(), getRemainingDaysInCurrentMonth())
        assertTrue(getCurrentMonthName().isNotEmpty())
    }

    @Test
    fun `month name conversions`() {
        assertEquals("February", convertToWholeMonthName("Feb 2024"))
        assertEquals("February 2024", convertMonthShortToFullName("Feb 2024"))
        val inThreeMonths = getMonthFromLocalDate(LocalDate.now().plusMonths(3))
        assertEquals(3L, calculateEffectivePage(inThreeMonths))
    }

    @Test
    fun `day difference counts both ends`() {
        assertEquals(1L, getDayDifference(date, date))
        assertEquals(31L, getDayDifference(LocalDate.of(2025, 3, 1), LocalDate.of(2025, 3, 31)))
        assertEquals(4L, getDaysRemaining(LocalDate.now().plusDays(4)))
    }

    @Test
    fun `next ten dates`() {
        val dates = getNext10Dates(date)
        assertEquals(10, dates.size)
        assertEquals("2025-03-06", dates.first())
        assertEquals("2025-03-15", dates.last())
        assertEquals(10, getPrev10Dates(date).size)
    }

    @Test
    fun `previous ten dates are before the date`() {
        assertTrue(getPrev10Dates(date).all { LocalDate.parse(it) < date })
    }

    @Test
    fun `pager lists are centred on the given date`() {
        getPreviousAndNext100Months(date).let {
            assertEquals(101, it.size); assertEquals("Mar,2025", it[50])
            assertEquals("Feb,2025", it[49]); assertEquals("Apr,2025", it[51])
        }
        getPreviousAndNext500Months(date).let {
            assertEquals(501, it.size); assertEquals("Mar 2025", it[250])
            assertEquals("Feb 2025", it[249]); assertEquals("Apr 2025", it[251])
        }
        getPreviousAndNext500DaysForFilter(date).let {
            assertEquals(501, it.size); assertEquals("05 Mar,2025", it[250])
            assertEquals("04 Mar,2025", it[249]); assertEquals("06 Mar,2025", it[251])
        }
        getPreviousAndNext500Days(date).let {
            assertEquals(501, it.size); assertEquals("Wed,05", it[250])
            assertEquals("Tue,04", it[249]); assertEquals("Thu,06", it[251])
        }
        getPreviousAndNextDays(date).let {
            assertEquals(101, it.size); assertEquals("2025-03-05", it[50])
            assertEquals("2025-03-04", it[49]); assertEquals("2025-03-06", it[51])
        }
        assertEquals(100, getPreviousAndNext100Weeks().size)
    }

    @Test
    fun `calendar grid has 42 consecutive days covering the month`() {
        for (grid in listOf(getCalendarForMonthFromDate(date), getCalendarForMonthFromDateIncludingPrevMont(date))) {
            assertEquals(42, grid.size)
            grid.zipWithNext { a, b -> assertEquals(a.plusDays(1), b) }
            assertEquals(31, grid.count { it.month == date.month })
        }
    }

    @Test
    fun `budget calendar marks days inside the budget`() {
        val days = datesListForMonth(date, 20250310L, 20250312L)
        val month = days.filter { it.dayDate != 0L }
        assertEquals(31, month.size)
        assertEquals(LocalDate.of(2025, 3, 1).dayOfWeek.value, days.size - month.size)
        assertEquals(listOf(20250310L, 20250311L, 20250312L), month.filter { it.isInBudget }.map { it.dayDate })
        assertTrue(month.filter { it.isInBudget }.all { it.dayState == DayState.NOT_STARTED })
        assertEquals("01", month.first().day)
        assertFalse(days.first().isInBudget)
    }

    @Test
    fun `date ranges`() {
        val end = LocalDate.of(2024, 3, 1)
        assertEquals(listOf(20240228L, 20240229L, 20240301L), getValidDatesListFromLong(LocalDate.of(2024, 2, 28), end))
        assertEquals(listOf("29 Thu" to 20240229L, "1 Fri" to 20240301L), getDatesBetween(leapDay, end))
        assertEquals(
            listOf(YearMonth.of(2024, 12), YearMonth.of(2025, 1), YearMonth.of(2025, 2)),
            getMonthsBetween(LocalDate.of(2024, 12, 31), LocalDate.of(2025, 2, 1))
        )
        assertTrue(getMonthsBetween(date, date.minusMonths(1)).isEmpty())
        assertEquals(29, getAllDatesInMonth(YearMonth.of(2024, 2)).size)
        getAllDatesWithDayNameForMonth("Feb 2024").let {
            assertEquals(29, it.size); assertEquals("1 Thu" to 20240201L, it.first())
        }
    }

    @Test
    fun `twelve hour clock`() {
        assertEquals(12 to "AM", convertTo12HourFormat(0, 0))
        assertEquals(11 to "AM", convertTo12HourFormat(11, 0))
        assertEquals(12 to "PM", convertTo12HourFormat(12, 0))
        assertEquals(11 to "PM", convertTo12HourFormat(23, 0))
        assertEquals("9:05 AM", formatTimeForDisplay(9, 5, "AM"))
    }

    @Test
    fun `time survives the trip through epoch millis`() {
        assertEquals(17 to 45, extractTimeFromMillis(convertToEpochMillis(date, 17, 45)))
        assertEquals(date.toLongMillis(), convertToEpochMillis(date, 0, 0, ZoneOffset.UTC))
    }

    @Test
    fun `number helpers`() {
        assertEquals("999", parseAmount(BigDecimal("999")))
        assertEquals("12.50", parseAmountWithPrecision(BigDecimal("12.5")))
        assertEquals(1200L, extractNumbers("₹1,200"))
        assertEquals(0L, extractNumbers("none"))
        assertEquals(1f, 0f.clamp(0f, 10f), 0f)
        assertEquals(0.5f, 5f.clamp(0f, 10f), 0f)
        assertEquals(0f, 50f.clamp(0f, 10f), 0f)
    }

    @Test
    fun `totals become a map keyed by date`() {
        val map = convertTotalExpenseIncomeClassToMap(
            listOf(TotalExpenseIncomeClass(20250305L, BigDecimal(5), BigDecimal(7)))
        )
        assertAmount("5", map[20250305L]!!.first)
        assertAmount("7", map[20250305L]!!.second)
    }
}
