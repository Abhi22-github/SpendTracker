package com.roaa.expensetracker.ui

import androidx.compose.ui.test.click
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import com.roaa.expensetracker.utilities.Constants.EXPENSE
import com.roaa.expensetracker.model.CategoryClass
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@HiltAndroidTest
class CategoryFlowTest : AppTest() {
    private fun names() = runBlocking {
        db.categoryDao().getOnlyExpenseCategories(EXPENSE).first().map { it.categoryName }
    }

    private fun seedPets() = runBlocking { db.categoryDao().insert(CategoryClass(50, "Pets", 1, 5, EXPENSE, true)) }

    private fun openPets() {
        launch()
        open("Category")
        see("Income Category")
        click("Pets")
        see("View Statistical analysis")
    }

    @Test
    fun addCategoryAfterFixingErrors() {
        launch()
        open("Category")
        clickIcon("Add Category")
        see("Choose Icon")
        clickIcon("Test Image")
        closeSheet()
        gone("Choose Icon")
        compose.onNodeWithText("Income").performTouchInput { click() }
        compose.onNodeWithText("Expense").performTouchInput { click() }
        click("Save")
        see("Please provide the category name")
        type(0, "Hobby")
        click("Save")
        see("Income Category")
        assertTrue("Hobby" in names())
    }

    @Test
    fun renameCategory() {
        seedPets()
        seed(1, "10", "food", categoryId = 50)
        openPets()
        click("Edit")
        see("Edit Category")
        type(0, "Animals")
        click("Save")
        see("Save Changes")
        click("Confirm")
        see("Income Category")
        assertTrue("Animals" in names() && "Pets" !in names())
    }

    @Test
    fun deleteCategoryKeepsItsTransactions() {
        seedPets()
        seed(1, "10", "food", categoryId = 50)
        openPets()
        click("Delete")
        see("Delete and Migrate Transactions")
        click("Confirm")
        gone("Pets")
        assertEquals(1, runBlocking { db.transactionDao().allTransactions.first().size })
    }

    @Test
    fun deleteCategoryAndMigrate() {
        seedPets()
        seed(1, "10", "food", categoryId = 50)
        openPets()
        click("Delete")
        click("Delete and Migrate Transactions")
        click("Confirm")
        gone("Pets")
        val moved = runBlocking { db.transactionDao().allTransactions.first().single() }
        assertTrue(moved.category.categoryName != "Pets")
    }

    @Test
    fun deleteCategoryWithEverything() {
        seedPets()
        seed(1, "10", "food", categoryId = 50)
        openPets()
        click("Delete")
        click("Delete All")
        click("Confirm")
        gone("Pets")
        assertTrue(runBlocking { db.transactionDao().allTransactions.first().isEmpty() })
    }

    @Test
    fun shortcutsFromCategoryDetails() {
        seedPets()
        seed(1, "10", "food", categoryId = 50)
        openPets()
        click("Add Transaction")
        see("Add a comment")
        see("Pets")
        closeSheet()
        open("Category")
        click("Pets")
        click("View Statistical analysis")
        see("Statistics")
    }
}
