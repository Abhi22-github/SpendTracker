package com.roaa.expensetracker.ui

import com.roaa.expensetracker.utilities.preferenceManger.SHOW_EXPERIMENTAL_COMPONENTS
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@HiltAndroidTest
class BankFlowTest : AppTest() {
    private fun banks() = runBlocking { db.bankAccountsDao().allBankAccountsClassExceptCash.first() }
    private fun transactions() = runBlocking { db.transactionDao().allTransactions.first() }

    private fun openBank(name: String) {
        launch()
        open("Bank Accounts")
        click(name)
        see("View Statistical analysis")
    }

    @Test
    fun addBankAfterFixingErrors() {
        launch()
        open("Bank Accounts")
        see("No Bank Account Found")
        clickIcon("Localized description")
        click("Save")
        see("Please enter bank amount")
        type(1, "2500")
        click("Save")
        see("Please enter bank name")
        type(0, "SBI")
        click("Save")
        gone("Save")
        see("SBI")
        assertEquals("2500", banks().single().currentAmount.toPlainString())
    }

    @Test
    fun editBank() {
        seedBank(2, "HDFC")
        seed(1, "10", "food", bankId = 2)
        openBank("HDFC")
        click("Edit")
        type(0, "ICICI")
        type(1, "42")
        click("Save")
        see("ICICI")
        assertEquals("42", banks().single().currentAmount.toPlainString())
    }

    @Test
    fun deleteOnlyBank() {
        seedBank(2, "HDFC")
        seed(1, "10", "food", bankId = 2)
        openBank("HDFC")
        click("Delete")
        click("Confirm")
        see("No Bank Account Found")
    }

    @Test
    fun deleteBankAndMigrate() {
        seedBank(2, "HDFC")
        seedBank(3, "SBI")
        seed(1, "10", "food", bankId = 2)
        openBank("HDFC")
        click("Delete")
        click(deleteAndMigrate)
        click("Confirm")
        gone("HDFC")
        assertEquals("SBI", transactions().single().BankAccount.bankName)
    }

    @Test
    fun migrationUsesTheChosenBank() {
        seedBank(2, "HDFC")
        seedBank(3, "SBI")
        seedBank(4, "Axis")
        seed(1, "10", "food", bankId = 2)
        openBank("HDFC")
        click("Delete")
        click(deleteAndMigrate)
        click("SBI")
        click("Axis")
        click("Confirm")
        gone("HDFC")
        assertEquals("Axis", transactions().single().BankAccount.bankName)
    }

    @Test
    fun deleteBankWithEverything() {
        seedBank(2, "HDFC")
        seed(1, "10", "food", bankId = 2)
        openBank("HDFC")
        click("Delete")
        click("Delete All")
        click("Confirm")
        see("No Bank Account Found")
        assertTrue(transactions().isEmpty())
    }

    @Test
    fun shortcutsFromBankDetails() {
        seedBank(2, "HDFC")
        seed(1, "10", "food", bankId = 2)
        openBank("HDFC")
        click("Add Transaction")
        see("Add a comment")
        see("HDFC")
        closeSheet()
        open("Bank Accounts")
        click("HDFC")
        click("View Statistical analysis")
        see("Statistics")
    }

    @Test
    fun experimentalCardLimitIsShownWhenAddingAndEditing() {
        runBlocking { prefs.saveBooleanValue(true, SHOW_EXPERIMENTAL_COMPONENTS) }
        seedBank(2, "HDFC")
        seed(1, "10", "food", bankId = 2)
        launch()
        open("Bank Accounts")
        clickIcon("Localized description")
        see("Card Limit")
        closeSheet()
        click("HDFC")
        click("Edit")
        see("Card Limit")
    }

    private val deleteAndMigrate = "Delete and Migrate Transactions"

    @Test
    fun openBankWithoutTransactions() {
        seedBank(2, "HDFC")
        openBank("HDFC")
    }
}
