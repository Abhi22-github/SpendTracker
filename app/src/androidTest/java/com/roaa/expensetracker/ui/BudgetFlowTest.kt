package com.roaa.expensetracker.ui

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performSemanticsAction
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

@HiltAndroidTest
class BudgetFlowTest : AppTest() {
    private fun current() = runBlocking { com.roaa.expensetracker.database.BudgetRepository(db.budgetDao()).getCurrentBudgetWithDays.first() }

    @Test
    fun createBudgetWithOptions() {
        launch()
        open("Budget")
        see("No Budget Found")
        click("Add Budget")
        see("Setup Budget")
        click("Create Budget")
        see("Please enter amount")
        type(0, "0")
        click("Create Budget")
        see("Please enter amount")
        type(0, "3000")
        click("Rest")
        see("Choose a remaining amount distribution method")
        click("Distribution to Only Next Day")
        closeSheet()
        click("Notification")
        see("get notification when you exceed", substring = true)
        compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.SetProgress))
            .performSemanticsAction(SemanticsActions.SetProgress) { it(50f) }
        closeSheet()
        see("Above 50.0% ")
        click(hasText("From", substring = true))
        click("OK")
        click(hasText("To ->", substring = true))
        click("OK")
        click("Create Budget")
        see("Budget initial amount")
        with(current()!!.budgetSummary) {
            assertEquals("3000", totalBudgetAmount.toPlainString())
            assertEquals(3, restDistributionType)
        }
    }

    @Test
    fun editBudgetAsksForConfirmation() {
        seedBudget(1, 3)
        launch()
        open("Budget")
        see("Budget initial amount")
        clickIcon("settings_icon")
        see("Edit Budget")
        type(0, "900")
        click("Save Budget")
        see("Change Budget")
        click("Confirm")
        see("Budget initial amount")
        assertEquals("900", current()!!.budgetSummary.totalBudgetAmount.toPlainString())
    }

    @Test
    fun finishBudgetEarly() {
        seedBudget(1, 3)
        launch()
        open("Budget")
        click("Finish Early")
        click("Finish budget")
        see("No Budget Found")
        assertNull(current())
    }

    @Test
    fun overspentBudgetShowsWarningAndCalendarStates() {
        seedBudget(3, 1)
        seed(1, "900", "phone", day = today.minusDays(2))
        seed(2, "20", "tea", day = today.minusDays(1))
        launch()
        open("Budget")
        see("This budget is over. You have exceeded your budget limit")
    }

    @Test
    fun dayViewShowsTheBudgetOfThatDay() {
        seedBudget(1, 3)
        seed(1, "40", "lunch")
        launch()
        open("Day")
        see("Lunch")
        see("Budget")
        click(hasText(today.plusDays(1).dayOfMonth.toString().padStart(2, '0')))
        see("No Transactions found")
    }
}
