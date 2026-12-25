package com.roaa.expensetracker.ui

import androidx.compose.ui.test.hasText
import com.roaa.expensetracker.model.CategoryClass
import com.roaa.expensetracker.utilities.Constants.EXPENSE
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
        openSettings("Categories")
        click("Pets")
        see("Spent this month")
    }

    @Test
    fun addCategoryWithLimit() {
        launch()
        openSettings("Categories")
        click("New category")
        type(0, "Bills")
        see("This name is already used")
        type(0, "Hobby")
        clickIcon("Icon 3")
        click("₹0")
        keys("500")
        click("Done")
        click("Save")
        see("₹500 limit")
        assertTrue("Hobby" in names())
    }

    @Test
    fun newCategoryIsChosenInAdd() {
        launch()
        clickIcon("Add transaction")
        keys("40")
        click("Choose a category")
        click("New category")
        type(0, "Hobby")
        click("Save")
        click("Save ₹40")
        see("₹40 saved in Hobby")
    }

    @Test
    fun renameCategory() {
        seedPets()
        seed(1, "10", "Food", categoryId = 50)
        openPets()
        clickIcon("Edit category")
        type(0, "Animals")
        click("Save")
        see("Animals")
        until { "Animals" in names() && "Pets" !in names() }
    }

    @Test
    fun deleteCategoryMovesItsTransactions() {
        seedPets()
        seed(1, "10", "Food", categoryId = 50)
        openPets()
        clickIcon("Edit category")
        clickIcon("Delete")
        see("Its transaction moves to Other.")
        click("Delete")
        gone("Pets")
        see("Categories")
        assertEquals("Other", runBlocking { db.transactionDao().allTransactions().first().single().category.categoryName })
    }

    @Test
    fun keepingACategoryChangesNothing() {
        seedPets()
        openPets()
        clickIcon("Edit category")
        clickIcon("Delete")
        see("Nothing is filed under it.")
        click("Keep it")
        assertTrue("Pets" in names())
    }

    @Test
    fun detailsListTheTransactions() {
        seedPets()
        seed(1, "10", "Food", categoryId = 50)
        openPets()
        see("1 expense")
        click("Food")
        see("Leave out of budget")
    }
}
