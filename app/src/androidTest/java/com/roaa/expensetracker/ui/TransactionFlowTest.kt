package com.roaa.expensetracker.ui

import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import com.roaa.expensetracker.redesign.data.day
import com.roaa.expensetracker.redesign.ui.shortName
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.YearMonth

@HiltAndroidTest
class TransactionFlowTest : AppTest() {
    private fun stored() = runBlocking { db.transactionDao().allTransactions().first() }

    @Test
    fun addAsksForWhatIsMissing() {
        launch()
        see("Nothing spent yet")
        clickIcon("Add transaction")
        see("Enter an amount")
        keys("250.50")
        click(hasText("Choose a category"))
        click("Groceries")
        type(0, "Milk")
        see("Your choice, remembered for next time")
        click("Save ₹250.50")
        see("₹250.50 saved in Groceries")
        see("Milk")
        with(stored().single()) {
            assertEquals("250.50", transaction.amount.toPlainString())
            assertEquals("Groceries", category.categoryName)
        }
    }

    @Test
    fun addCanBeUndone() {
        seedBank(2, "HDFC")
        launch()
        clickIcon("Add transaction")
        keys("90")
        click("Choose a category")
        click("Bills")
        click("Cash")
        click("HDFC")
        click("Save ₹90")
        assertEquals("910", runBlocking { db.bankAccountsDao().getSingleBankAccount(2).first().currentAmount.toPlainString() })
        click("Undo")
        until { stored().isEmpty() }
        // Everything is still filled in
        see("Save ₹90")
        see("Bills")
        see("HDFC")
        assertEquals("1000", runBlocking { db.bankAccountsDao().getSingleBankAccount(2).first().currentAmount.toPlainString() })
    }

    @Test
    fun deleteFromDetailsCanBeUndone() {
        seed(1, "90", "Taxi")
        launch()
        click("Taxi")
        clickIcon("Delete")
        see("Delete this expense?")
        click("Delete")
        see("Taxi deleted")
        assertTrue(stored().isEmpty())
        click("Undo")
        until { stored().size == 1 }
        see("Taxi")
    }

    @Test
    fun editFromDetails() {
        seed(1, "90", "Taxi")
        launch()
        click("Taxi")
        clickIcon("Edit")
        click("Name")
        type(0, "Airport taxi")
        click("Done")
        see("Airport taxi")
        clickIcon("Edit")
        click("Amount")
        keys("120")
        click("Save")
        until { stored().single().transaction.amount.toPlainString() == "120" }
        assertEquals("Airport taxi", stored().single().transaction.note)
    }

    @Test
    fun leaveOutOfBudgetSwitch() {
        seedBudget("1000")
        seed(1, "90", "Taxi")
        launch()
        see("₹910")
        click("Taxi")
        click(isToggleable() and hasText("Leave out of budget"))
        until { !stored().single().transaction.includeInRespectiveBudget }
        clickIcon("Back")
        see("₹1,000")
    }

    @Test
    fun addIncomeWithDate() {
        seedBank(2, "HDFC")
        launch()
        clickIcon("Add transaction")
        click("Income")
        keys("5000")
        click("Choose a category")
        click("Salary")
        see("HDFC")
        click("Today")
        click("Yesterday")
        click("Save ₹5,000")
        see("+₹5,000")
        with(stored().single()) {
            assertEquals("Income", transaction.type)
            assertEquals("HDFC", BankAccount.bankName)
            assertEquals(today.minusDays(1), day)
        }
    }

    @Test
    fun widgetOpensAdd() {
        launch { putExtra("SHOW_ADD_TRANSACTION", true) }
        see("Enter an amount")
    }

    @Test
    fun earlierMonthIsOnTheCalendar() {
        val before = today.minusMonths(1).withDayOfMonth(1)
        seed(1, "90", "Taxi")
        seed(2, "700", "Bonus", type = "Income", categoryId = 13)
        seed(3, "15", "Old tea", day = before)
        launch()
        see("Taxi")
        see("+₹700")
        gone("Old tea")
        click("Insights")
        click("Calendar")
        clickIcon("Choose month")
        if (before.year < today.year) clickIcon("Previous year")
        click(YearMonth.from(before).shortName)
        see("Old tea")
        gone("Taxi")
    }
}
