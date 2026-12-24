package com.roaa.expensetracker.composable

import com.roaa.expensetracker.MainDispatcherRule
import com.roaa.expensetracker.assertAmount
import com.roaa.expensetracker.bank
import com.roaa.expensetracker.composable.components.validateTransactionData
import com.roaa.expensetracker.hilt.AllViewModel
import com.roaa.expensetracker.model.CategoryClass
import com.roaa.expensetracker.utilities.Constants.EXPENSE
import com.roaa.expensetracker.utilities.Constants.INCOME
import com.roaa.expensetracker.utilities.Constants.INSERT
import com.roaa.expensetracker.utilities.Constants.UPDATE
import com.roaa.expensetracker.utilities.ErrorManager
import com.roaa.expensetracker.utilities.utilityModalClass.defaultCategoryClass
import com.roaa.expensetracker.utilities.utilityModalClass.emptyTransactionClass
import com.roaa.expensetracker.utilities.utilityModalClass.emptyTransactionWithDetailsClass
import com.roaa.expensetracker.utilities.utilityModalClass.firstSampleClass
import com.roaa.expensetracker.viewModels.PreferencesViewModel
import com.roaa.expensetracker.viewModels.TransactionsViewModel
import com.roaa.expensetracker.viewModels.UiViewModel
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ValidateTransactionDataTest {
    @get:Rule val main = MainDispatcherRule()
    private val transactions = mockk<TransactionsViewModel>(relaxed = true)
    private val prefs = mockk<PreferencesViewModel>(relaxed = true)
    private val ui = UiViewModel()
    private val all = AllViewModel(
        transactions, mockk(relaxed = true), prefs, ui, mockk(relaxed = true),
        mockk(relaxed = true), mockk(relaxed = true), mockk(relaxed = true)
    )
    private var closed = false
    private val food = defaultCategoryClass.copy(categoryId = 5, categoryName = "Food")
    private val existing = emptyTransactionWithDetailsClass.copy(transaction = emptyTransactionClass.copy(id = 8))

    private fun submit(
        category: CategoryClass = food, amount: String = "20", comment: String = "tea",
        action: String = INSERT, type: String = EXPENSE, preset: Boolean = false
    ) = validateTransactionData(
        existing, action, { closed = true }, type, category, amount, comment,
        20250310, 77, bank(2), CoroutineScope(Dispatchers.Main), preset, all
    )

    private fun assertRejected(message: String) {
        assertTrue(ui.errorStatusInAddBottomSheet.value)
        assertEquals(message, ErrorManager.errorMessage.value)
        assertFalse(closed)
        verify(exactly = 0) { transactions.validateAndPrepareTransactionData(any(), any(), any(), any(), any(), any(), any()) }
    }

    @Test fun `category is required`() { submit(category = firstSampleClass); assertRejected("Please select a category") }
    @Test fun `amount is required`() { submit(amount = ""); assertRejected("Please enter amount") }
    @Test fun `zero amount is rejected`() { submit(amount = "0"); assertRejected("Please enter amount") }
    @Test fun `comment is required`() { submit(comment = ""); assertRejected("Please provide some comment") }

    @Test
    fun `valid expense is stored and remembered`() {
        submit()
        verify { transactions.validateAndPrepareTransactionData(EXPENSE, 5, "20", "tea", 20250310, 77, 2) }
        verify { prefs.setLastUsedExpenseCategoryId(5); prefs.setLastUsedBankId(2) }
        assertTrue(closed)
    }

    @Test
    fun `income remembers the income category`() {
        submit(type = INCOME)
        verify { prefs.setLastUsedIncomeCategoryId(5) }
    }

    @Test
    fun `preset category is not overwritten`() {
        submit(preset = true)
        verify(exactly = 0) { prefs.setLastUsedExpenseCategoryId(any()) }
    }

    @Test
    fun `update edits the existing transaction`() {
        submit(action = UPDATE, amount = "45.5")
        verify { transactions.updateFormDataInDatabase(match { it.id == 8L && it.note == "tea" && it.categoryId == 5L }) }
        assertAmount("45.5", existing.transaction.amount)
    }
}
