package com.roaa.expensetracker.ui

import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import com.roaa.expensetracker.utilities.convertToWholeMonthName
import com.roaa.expensetracker.utilities.getMonthFromLocalDate
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@HiltAndroidTest
class TransactionFlowTest : AppTest() {
    private fun stored() = runBlocking { db.transactionDao().allTransactions.first() }

    @Test
    fun addTransactionAfterFixingEachError() {
        launch()
        see("No Transactions found")
        click("Add")
        click("Save")
        see("Please select a category")
        click("Select Category")
        click("Groceries")
        click("Save")
        see("Please enter amount")
        type(0, "250.50")
        click("Save")
        see("Please provide some comment")
        type(1, "milk")
        click("Save")
        see("Milk")
        with(stored().single()) {
            assertEquals("250.50", transaction.amount.toPlainString())
            assertEquals("Groceries", category.categoryName)
        }
    }

    @Test
    fun deleteTransactionFromDetails() {
        seed(1, "90", "taxi")
        launch()
        click("Taxi")
        see("Payment Method")
        click("Delete")
        see("Delete Transaction")
        click("Confirm")
        see("No Transactions found")
        assertTrue(stored().isEmpty())
    }

    @Test
    fun editTransactionFromDetails() {
        seed(1, "90", "taxi")
        launch()
        click("Taxi")
        click("Edit")
        see("taxi")
        type(0, "120")
        type(1, "airport taxi")
        click("Save")
        see("Airport taxi")
        assertEquals("120", stored().single().transaction.amount.toPlainString())
    }

    @Test
    fun excludeFromBudgetSwitch() {
        seedBudget(0, 5)
        seed(1, "90", "taxi")
        launch()
        click("Taxi")
        see("Exclude from budget")
        click(isToggleable())
        until { !stored().single().transaction.includeInRespectiveBudget }
    }

    @Test
    fun addIncomeWithBankDateAndTime() {
        seedBank(2, "HDFC")
        launch()
        click("Add")
        click("Expense")
        click("Select Category")
        click("Salary")
        type(0, "5000")
        type(1, "march pay")
        click("Cash")
        click("HDFC")
        click(hasText("Today(", substring = true))
        click("Time")
        see("Select Time")
        clickIcon("Time picker type toggle")
        click("OK")
        click("Done")
        click("Save")
        see("March pay")
        with(stored().single()) {
            assertEquals("Income", transaction.type)
            assertEquals("HDFC", BankAccount.bankName)
        }
    }

    @Test
    fun widgetIntentOpensTheAddSheet() {
        launch { putExtra("SHOW_ADD_TRANSACTION", true) }
        see("Add Transaction")
        see("Select Category")
    }

    @Test
    fun homeShowsTotalsAndMonthFilter() {
        seed(1, "90", "taxi")
        seed(2, "700", "bonus", type = "Income", categoryId = 13)
        seed(3, "15", "old tea", day = today.minusMonths(1).withDayOfMonth(1))
        launch()
        see("₹700", substring = true)
        clickIcon("Drop Down")
        click(convertToWholeMonthName(getMonthFromLocalDate(today)))
        val previous = getMonthFromLocalDate(today.minusMonths(1))
        click(if (previous.endsWith(today.year.toString())) previous.substringBefore(" ") else previous)
        see("Old tea")
    }
}
