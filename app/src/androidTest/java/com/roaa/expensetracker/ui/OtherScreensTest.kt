package com.roaa.expensetracker.ui

import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.hasAnySibling
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.performClick
import com.roaa.expensetracker.utilities.preferenceManger.IS_ONBOARDING_COMPLETED
import com.roaa.expensetracker.utilities.preferenceManger.THEME_MODE
import com.roaa.expensetracker.utilities.toLong
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Test

@HiltAndroidTest
class OtherScreensTest : AppTest() {
    @Test
    fun onboardingLeadsToTheHomeScreen() {
        runBlocking { prefs.saveBooleanValue(false, IS_ONBOARDING_COMPLETED) }
        launch()
        see("Take Control of Your Finances!")
        repeat(3) { click("Next") }
        see("Understand Your Spending Habits")
        click("Get Started")
        see("No Transactions found")
        until { runBlocking { prefs.getBooleanValue(IS_ONBOARDING_COMPLETED).first() } }
    }

    @Test
    fun themeSelectionIsSaved() {
        launch()
        open("Settings")
        for ((index, value) in listOf(1 to "NIGHT", 0 to "LIGHT", 2 to "SYSTEM")) {
            compose.onAllNodes(isSelectable() and hasAnySibling(hasText("System")))[index].performClick()
            until { runBlocking { prefs.getThemeValue(THEME_MODE).first() == value } }
        }
    }

    @Test
    fun currencyCanBeSearchedAndSelected() {
        launch()
        open("Settings")
        click("Currency")
        see("Select Currency")
        type(0, "Japan")
        click(hasText("Japan(", substring = true))
        click("Accept")
        until { runBlocking { prefs.getCurrency().first().currencyCode == "JPY" } }
    }

    @Test
    fun presetCategoryIsUsedForNewTransactions() {
        launch()
        open("Settings")
        see("Preset Default Category")
        click(isToggleable())
        until {
            compose.onAllNodes(hasText("Select Category")).fetchSemanticsNodes().size == 2
        }
        click("Select Category")
        click("Salary")
        click("Select Category")
        click("Bills")
        clickIcon("backIcon")
        click("Add")
        see("Bills")
    }

    @Test
    fun monthViewOpensTheTappedDay() {
        seed(1, "40", "lunch")
        launch()
        open("Month")
        see("-₹40")
        see("Total Expense")
        click(hasText("-₹40"))
        see("Lunch")
        pressBack()
        see("Total Income")
    }

    @Test
    fun statisticsCanBeFiltered() {
        seedBank(2, "HDFC")
        seed(1, "40", "lunch")
        seed(2, "60", "rent", categoryId = 2, bankId = 2)
        seed(3, "500", "pay", type = "Income", categoryId = 13)
        launch()
        open("Statistics")
        click(hasText(",${today.year}", substring = true))
        see("Apply")
        click("HDFC")
        click("Income")
        click("Expense")
        click("Bills")
        click("Apply")
        gone("Apply")
        click(hasText(",${today.year}", substring = true))
        click("Income")
        click("Apply")
        gone("Apply")
    }

    @Test
    fun budgetReminderIntentStartsTheApp() {
        launch { putExtra("SHOW_BUDGET", true) }
        waitFor(hasContentDescription("Menu"))
        assertTrue(runBlocking { db.transactionDao().allTransactions.first() }.none { it.transaction.date > today.toLong() })
    }
}
