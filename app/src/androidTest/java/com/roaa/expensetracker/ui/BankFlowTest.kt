package com.roaa.expensetracker.ui

import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@HiltAndroidTest
class BankFlowTest : AppTest() {
    private fun banks() = runBlocking { db.bankAccountsDao().allBankAccountsClassExceptCash.first() }
    private fun transactions() = runBlocking { db.transactionDao().allTransactions().first() }

    private fun openBank(name: String) {
        launch()
        openSettings("Accounts")
        click(name)
        see("This month")
    }

    @Test
    fun addAccount() {
        launch()
        openSettings("Accounts")
        click("Add account")
        type(0, "cash")
        see("You already have an account with this name")
        type(0, "SBI")
        type(1, "45a21")
        clickIcon("Colour 3")
        click("₹0")
        keys("2500")
        click("Done")
        click("Save")
        see("Set balance")
        see("SBI")
        with(banks().single()) {
            assertEquals("2500", currentAmount.toPlainString())
            assertEquals(3, cardColorNumber)
        }
        with(runBlocking { db.redesignDao().accountExtras().first() }.single()) {
            assertEquals("4521", lastDigits)
            assertTrue(matchMessages)
        }
    }

    @Test
    fun editAccount() {
        seedBank(2, "HDFC")
        seed(1, "10", "Food", bankId = 2)
        openBank("HDFC")
        clickIcon("Edit account")
        type(0, "ICICI")
        click("₹990")
        keys("42")
        click("Done")
        click("Save")
        see("ICICI")
        until { banks().single().currentAmount.toPlainString() == "42" }
    }

    @Test
    fun deleteAccountWithoutTransactions() {
        seedBank(2, "HDFC")
        openBank("HDFC")
        clickIcon("Delete")
        see("HDFC has no transactions.")
        click("Delete")
        see("Add account")
        until { banks().isEmpty() }
    }

    @Test
    fun deletedAccountMovesItsTransactionsToCash() {
        seedBank(2, "HDFC")
        seed(1, "10", "Food", bankId = 2)
        openBank("HDFC")
        clickIcon("Delete")
        see("Its transaction moves to the account you choose. Its balance goes away.")
        click("Move and delete")
        gone("HDFC")
        assertEquals("Cash", transactions().single().BankAccount.bankName)
    }

    @Test
    fun deletedAccountMovesItsTransactionsToTheChosenOne() {
        seedBank(2, "HDFC")
        seedBank(3, "SBI")
        seedBank(4, "Axis")
        seed(1, "10", "Food", bankId = 2)
        openBank("HDFC")
        clickIcon("Delete")
        click("Axis")
        click("Move and delete")
        gone("HDFC")
        assertEquals("Axis", transactions().single().BankAccount.bankName)
    }

    @Test
    fun setTheCashBalance() {
        launch()
        openSettings("Accounts")
        see("No balance set")
        click("Set balance")
        keys("700")
        click("Save")
        see("₹700")
    }

    @Test
    fun addFromAccountDetails() {
        seedBank(2, "HDFC")
        openBank("HDFC")
        click("Add a transaction")
        see("Enter an amount")
        see("HDFC")
        keys("25")
        click("Choose a category")
        click("Bills")
        click("Save ₹25")
        see("1 transaction")
        assertEquals("HDFC", transactions().single().BankAccount.bankName)
    }

    @Test
    fun matchingNeedsTheLastDigits() {
        seedBank(2, "HDFC")
        openBank("HDFC")
        clickIcon("Edit account")
        click(isToggleable() and hasText("Match bank messages"))
        type(1, "4521")
        click("Save")
        see("This month")
        until { runBlocking { db.redesignDao().accountExtras().first() }.singleOrNull()?.lastDigits == "4521" }
    }
}
