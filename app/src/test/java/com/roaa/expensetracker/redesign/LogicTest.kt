package com.roaa.expensetracker.redesign

import com.roaa.expensetracker.assertAmount
import com.roaa.expensetracker.redesign.data.Repeat
import com.roaa.expensetracker.redesign.logic.BudgetStatus
import com.roaa.expensetracker.redesign.logic.Money
import com.roaa.expensetracker.redesign.logic.Period
import com.roaa.expensetracker.redesign.logic.dueDatesIn
import com.roaa.expensetracker.redesign.logic.monthlyForGoal
import com.roaa.expensetracker.redesign.logic.nextDue
import com.roaa.expensetracker.redesign.logic.pressKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth

class LogicTest {
    private val december = Period(YearMonth.of(2026, 12), 1)
    private val the24th = LocalDate.of(2026, 12, 24)

    private fun status(budget: String?, spent: String, today: LocalDate = the24th) =
        BudgetStatus(december, budget?.let(::BigDecimal), BigDecimal(spent), today)

    @Test fun `the numbers of the design`() {
        val s = status("40300", "25619")
        assertAmount("14681", s.left)
        assertAmount("1835", s.perDay)
        assertAmount("1300", s.dailyBudget)
        assertEquals(8, s.daysLeft)
        assertTrue(s.isOnTrack)
        assertFalse(s.isOver)
    }

    @Test fun `over budget`() {
        val s = status("40300", "42440")
        assertAmount("2140", s.over)
        assertAmount("0", s.left)
        assertTrue(s.isOver)
    }

    @Test fun `last day, no budget and zero budget do not divide by zero`() {
        assertAmount("40200", status("40300", "100", LocalDate.of(2026, 12, 31)).perDay)
        assertAmount("1300", status("40300", "0", LocalDate.of(2026, 12, 1)).perDay)
        assertNull(status("40300", "100", LocalDate.of(2027, 1, 1)).perDay)
        assertFalse(status(null, "100").isOver)
        assertTrue(status("0", "1").isOver)
        assertEquals(0f, status("0", "0").spentShare)
    }

    @Test fun `period that starts on another day`() {
        val p = Period.containing(LocalDate.of(2027, 1, 10), 25)
        assertEquals(LocalDate.of(2026, 12, 25), p.start)
        assertEquals(LocalDate.of(2027, 1, 24), p.end)
        assertEquals(31, p.days)
        assertEquals(14, p.daysAfter(LocalDate.of(2027, 1, 10)))
        assertEquals(202612, p.key)
    }

    @Test fun `bill on the 31st uses the last day and comes back`() {
        val feb = nextDue(LocalDate.of(2027, 1, 31), Repeat.MONTHLY, 31)
        assertEquals(LocalDate.of(2027, 2, 28), feb)
        assertEquals(LocalDate.of(2027, 3, 31), nextDue(feb, Repeat.MONTHLY, 31))
        assertEquals(LocalDate.of(2029, 2, 28), nextDue(LocalDate.of(2028, 2, 29), Repeat.YEARLY, 29))
    }

    @Test fun `weekly bill falls several times in a month`() {
        val january = Period(YearMonth.of(2027, 1), 1)
        assertEquals(4, dueDatesIn(january.start..january.end, LocalDate.of(2026, 12, 28), Repeat.WEEKLY, 28).size)
    }

    @Test fun `goal is rounded up to ten`() {
        assertAmount("5000", monthlyForGoal(BigDecimal("30000"), LocalDate.of(2026, 12, 24), LocalDate.of(2027, 6, 30)))
        assertAmount("3340", monthlyForGoal(BigDecimal("10000"), LocalDate.of(2026, 12, 24), LocalDate.of(2027, 3, 31)))
        assertAmount("500", monthlyForGoal(BigDecimal("500"), the24th, the24th))
    }

    @Test fun `keypad limits`() {
        assertEquals("1234567", "12345678".fold("", ::pressKey))
        assertEquals("0.55", ".555".fold("", ::pressKey))
        assertEquals("5", "05".fold("", ::pressKey))
        assertEquals("1", "12<".fold("", ::pressKey))
        assertEquals("", pressKey("", '<'))
    }

    @Test fun `money follows the chosen currency and not the phone`() {
        val rupee = Money("INR", "₹", Money.countryOf("🇮🇳"))
        assertEquals("₹14,681", rupee.format(BigDecimal("14681.00")))
        assertEquals("₹0.50", rupee.format(BigDecimal("0.5")))
        assertEquals("+₹500", rupee.format(BigDecimal("500"), true))
        assertEquals("₹12.", rupee.typed("12."))
        assertEquals("₹0", rupee.typed(""))
        assertEquals("$1,234", Money("USD", "$", "US").format(BigDecimal("1234")))
        assertEquals("N/A", Money("N/A", "N/A", null).format(BigDecimal.ONE).take(3))
        assertNull(Money.countryOf("x"))
    }
}
