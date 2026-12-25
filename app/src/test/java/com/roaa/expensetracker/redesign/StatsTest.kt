package com.roaa.expensetracker.redesign

import com.roaa.expensetracker.assertAmount
import com.roaa.expensetracker.redesign.data.AppData
import com.roaa.expensetracker.redesign.data.CategoryLimit
import com.roaa.expensetracker.redesign.data.MonthlyBudget
import com.roaa.expensetracker.redesign.data.Settings
import com.roaa.expensetracker.redesign.logic.MonthStats
import com.roaa.expensetracker.redesign.logic.Period
import com.roaa.expensetracker.redesign.logic.Spending
import com.roaa.expensetracker.redesign.logic.categoryHint
import com.roaa.expensetracker.redesign.logic.categoryOfPastNotes
import com.roaa.expensetracker.redesign.logic.categoryOfWords
import com.roaa.expensetracker.utilities.utilityModalClass.defaultCurrency
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth

class StatsTest {
    private val december = Period(YearMonth.of(2026, 12), 1)
    private fun day(day: Int) = LocalDate.of(2026, 12, day)
    private fun stats(today: Int, vararg spending: Triple<Int, String, Boolean>, period: Period = december, daily: String? = "1300") =
        MonthStats(period, spending.map { Spending(day(it.first), BigDecimal(it.second), it.third) }, daily?.let(::BigDecimal), day(today))

    @Test fun `the numbers of the design`() {
        val s = stats(24, Triple(5, "12000", true), Triple(10, "5950", true), Triple(15, "4619", false), Triple(24, "3050", false))
        assertAmount("25619", s.spent)
        assertAmount("27856", s.expected)
        assertAmount("1067", s.averagePerDay)
        assertEquals(4, s.daysOver)
        assertEquals(20, s.daysWithNothing)
    }

    @Test fun `nothing is expected in the first days, after the month or for picked dates`() {
        assertNull(stats(5, Triple(1, "100", false)).expected)
        assertAmount("517", stats(6, Triple(1, "100", false)).expected)
        assertNull(MonthStats(Period(YearMonth.of(2026, 11), 1), emptyList(), null, day(24)).expected)
        val dates = Period(YearMonth.of(2026, 12), 1, day(10)..day(20))
        assertNull(stats(24, Triple(12, "100", false), period = dates).expected)
        assertEquals(11, dates.days)
        assertEquals(11, dates.daysGone(day(24)))
    }

    @Test fun `picked dates take their daily budget from the month`() {
        val settings = Settings(defaultCurrency, 1, false, false, true, 0, 0, false, 0)
        val data = AppData(
            emptyList(), emptyList(), emptyList(), listOf(MonthlyBudget(202612, BigDecimal("31000"), 80)), listOf(CategoryLimit(1, 202612, BigDecimal("500"))),
            emptyMap(), emptyMap(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), settings, day(24)
        )
        val dates = data.periodOf(day(10)..day(12))
        assertAmount("1000", data.dailyBudget(dates))
        assertNull(data.status(dates).budget)
        assertNull(data.limitOf(1, dates))
        assertAmount("500", data.limitOf(1, data.period))
    }

    @Test fun `no budget has no days over it`() = assertEquals(0, stats(24, Triple(5, "12000", true), daily = null).daysOver)

    @Test fun `past notes`() {
        val past = listOf("Tea at office" to "Personal", "Auto to station" to "Transport", "Milk" to "Groceries", "Tea" to "Food", "Tea" to "Personal")
        assertEquals("Transport", categoryOfPastNotes("auto to STATION ", past))
        // The newest of the same note
        assertEquals("Food", categoryOfPastNotes("tea", past))
        assertEquals("Transport", categoryOfPastNotes("Station auto", past))
        assertNull(categoryOfPastNotes("Birthday gift for the station master", past))
        assertNull(categoryOfPastNotes("to", past))
    }

    @Test fun `known words`() {
        assertEquals("Transportation", categoryOfWords("Auto to station", false))
        assertEquals("Food & Drinks", categoryOfWords("Snacks and coffee", false))
        assertEquals("Salary", categoryOfWords("December salary", true))
        assertEquals("Rent", categoryOfWords("Rent", true))
        assertEquals("Housing", categoryOfWords("Rent", false))
        assertNull(categoryOfWords("Gift for Riya", false))
        // Only whole words, and bank messages keep their own list
        assertNull(categoryOfWords("Autopay business", false))
        assertNull(categoryHint("Autopay"))
    }
}
