package com.roaa.expensetracker.ui

import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import com.roaa.expensetracker.redesign.data.SUGGEST_CATEGORY
import com.roaa.expensetracker.redesign.system.Notifier
import com.roaa.expensetracker.utilities.preferenceManger.IS_ONBOARDING_COMPLETED
import com.roaa.expensetracker.utilities.preferenceManger.THEME_MODE
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@HiltAndroidTest
class OtherScreensTest : AppTest() {
    @Test
    fun startLeadsToTheHomeScreen() {
        runBlocking { prefs.saveBooleanValue(false, IS_ONBOARDING_COMPLETED) }
        launch()
        see("Know what you can spend today")
        click("Get started")
        see("How much can you spend in a month?")
        click("Next")
        see("Let the app do some of the typing")
        click("Done")
        see("Left to spend")
        see("Nothing spent yet")
        until { runBlocking { prefs.getBooleanValue(IS_ONBOARDING_COMPLETED).first() } }
        assertEquals(1, runBlocking { db.redesignDao().budgets().first() }.size)
    }

    @Test
    fun chosenBudgetStaysWhenTheCurrencyIsPicked() {
        runBlocking { prefs.saveBooleanValue(false, IS_ONBOARDING_COMPLETED) }
        launch()
        click("Get started")
        listOf("₹15,000", "₹20,000", "₹30,000").forEach { see(it) }
        click("₹30,000")
        click(hasText("Currency"))
        click("Use Indian rupees")
        click("Next")
        see("Let the app do some of the typing")
        until { runBlocking { db.redesignDao().budgets().first() }.singleOrNull()?.amount?.toPlainString() == "30000" }
    }

    @Test
    fun themeSelectionIsSaved() {
        launch()
        clickIcon("Settings")
        for ((label, value) in listOf("Dark" to "NIGHT", "Light" to "LIGHT", "System" to "SYSTEM")) {
            click(label)
            until { runBlocking { prefs.getThemeValue(THEME_MODE).first() == value } }
        }
    }

    @Test
    fun currencyCanBeSearchedAndSelected() {
        launch()
        openSettings("Currency")
        type(0, "Japan")
        click(hasText("Japan"))
        click("Use Japanese yen")
        until { runBlocking { prefs.getCurrency().first().currencyCode == "JPY" } }
    }

    @Test
    fun usualCategoryIsFilledIn() {
        seed(1, "40", "Lunch", categoryId = 5)
        launch()
        clickIcon("Settings")
        click(isToggleable() and hasText("Suggest a category"))
        until { runBlocking { !prefs.getBooleanValue(SUGGEST_CATEGORY, default = true).first() } }
        clickIcon("Back")
        clickIcon("Add transaction")
        keys("30")
        // Without suggestions the note changes nothing
        type(0, "Taxi")
        see("Your usual")
        click("Save ₹30")
        see("₹30 saved in Food & Drinks")
    }

    @Test
    fun searchFindsByName() {
        seed(1, "40", "Lunch")
        seed(2, "60", "Rent")
        launch()
        clickIcon("Search")
        type(0, "lun")
        gone("Rent")
        click("Lunch")
        see("Leave out of budget")
    }

    @Test
    fun insightsNameTheTopCategories() {
        repeat(4) { seed(it + 1L, "100", "Bill $it", categoryId = 1) }
        launch()
        click("Insights")
        see("Not enough to compare")
        seed(5, "400", "Food", categoryId = 5)
        seed(6, "200", "Doctor", categoryId = 7)
        see("are 80% of", substring = true)
        see("Everything else came to ₹200.")
        click(hasText("Health"))
        see("Doctor")
    }

    @Test
    fun statsAreInInsights() {
        seedBudget("31000")
        repeat(4) { seed(it + 1L, "100", "Tea $it", categoryId = 5) }
        seed(5, "400", "Flat", categoryId = 8)
        seed(6, "1000", "Pay", type = "Income", categoryId = 16)
        launch()
        click("Insights")
        click("Stats")
        see("50% goes to rent, EMI and bills")
        see("₹200, 20% of your income")
        click("Biggest expense")
        see("Leave out of budget")
        clickIcon("Back")
        click("Days within budget")
        see("Within daily budget")
    }

    @Test
    fun insightsRemembersItsSideUntilTheSummaryOpens() {
        seed(1, "40", "Lunch")
        launch()
        click("Insights")
        click("Calendar")
        see("Lunch")
        click("Home")
        click("Insights")
        see("Lunch")
        launch { putExtra(Notifier.EXTRA_SCREEN, Notifier.SCREEN_INSIGHTS) }
        see("Not enough to compare")
    }

    @Test
    fun budgetAlertOpensTheBudget() {
        seedBudget("1000")
        launch { putExtra(Notifier.EXTRA_SCREEN, Notifier.SCREEN_BUDGET) }
        see("You are on track")
        assertTrue(runBlocking { db.transactionDao().allTransactions().first() }.isEmpty())
    }
}
