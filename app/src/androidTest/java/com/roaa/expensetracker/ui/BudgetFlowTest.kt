package com.roaa.expensetracker.ui

import org.junit.Assume.assumeTrue
import com.roaa.expensetracker.redesign.logic.Period
import com.roaa.expensetracker.redesign.data.MONTH_START_DAY
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import com.roaa.expensetracker.redesign.ui.dayMonthLong
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

@HiltAndroidTest
class BudgetFlowTest : AppTest() {
    private fun budget() = runBlocking { db.redesignDao().budgets().first() }.single()

    @Test
    fun setTheFirstBudget() {
        launch()
        click("Budget")
        see("No budget yet")
        click("Set a budget")
        click(hasText("Monthly budget"))
        keys("3000")
        click("Done")
        click("Alert me")
        click("At 50%")
        click(hasText("Groceries"))
        keys("400")
        click("Done")
        see("Adds up to ₹400")
        click("Save")
        see("You are on track")
        see("₹400 left")
        assertEquals("3000", budget().amount.toPlainString())
        assertEquals(50, budget().alertPercent)
    }

    @Test
    fun leavingWithoutSavingAsksFirst() {
        seedBudget("5000")
        launch()
        click("Budget")
        clickIcon("Edit budget")
        click(hasText("Monthly budget"))
        keys("900")
        click("Done")
        clickIcon("Back")
        see("Leave without saving?")
        click("Keep editing")
        click("Save")
        see("₹900")
        assertEquals("900", budget().amount.toPlainString())
    }

    @Test
    fun limitsAboveTheBudgetAreShown() {
        seedBudget("300")
        launch()
        click("Budget")
        clickIcon("Edit budget")
        click(hasText("Bills"))
        keys("400")
        click("Done")
        see("Adds up to ₹400, over budget")
    }

    @Test
    fun overspentBudgetShowsOnHomeAndBudget() {
        seedBudget("500")
        seed(1, "900", "Phone")
        launch()
        see("Over budget by")
        see("₹400")
        click("See why")
        see("You are over budget")
    }

    @Test
    fun finishingEarlyStartsANewBudgetTomorrow() {
        val tomorrow = today.plusDays(1)
        assumeTrue(tomorrow.dayOfMonth in 2..28)
        seedBudget("1000")
        launch()
        click("Budget")
        clickIcon("Edit budget")
        click("Finish early")
        click("Finish today")
        see("This budget ends today")
        until { runBlocking { prefs.getLongValue(MONTH_START_DAY).first() } == tomorrow.dayOfMonth.toLong() }
        val budget = runBlocking { db.redesignDao().budgets().first().single() }
        val period = Period.containing(today, tomorrow.dayOfMonth)
        assertEquals(today, period.end)
        assertEquals(period.key, budget.effectiveMonth)
    }

    @Test
    fun calendarShowsTheDaysOfTheBudget() {
        seedBudget((today.lengthOfMonth() * 100).toString())
        seed(1, "140", "Lunch")
        launch()
        click("Insights")
        click("Calendar")
        see("Over daily budget")
        waitFor(hasContentDescription("${today.dayMonthLong}, ₹140 spent, over your daily budget"))
        see("Lunch")
        val other = if (today.dayOfMonth > 1) today.minusDays(1) else today.plusDays(1)
        clickIcon("${other.dayMonthLong}, nothing spent")
        see("Nothing on this day.")
        gone("Lunch")
    }
}
