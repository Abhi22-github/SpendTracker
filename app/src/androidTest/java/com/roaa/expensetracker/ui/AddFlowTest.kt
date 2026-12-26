package com.roaa.expensetracker.ui

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.performSemanticsAction
import com.roaa.expensetracker.redesign.system.CategoryModel
import com.roaa.expensetracker.redesign.system.CategoryModelModule
import dagger.hilt.android.testing.BindValue
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.UninstallModules
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The Add screen with a model whose answers are given by the test. */
@HiltAndroidTest
@UninstallModules(CategoryModelModule::class)
class AddFlowTest : AppTest() {
    private var answer = CompletableDeferred<String?>()
    private val asked = mutableListOf<String>()

    @BindValue
    @JvmField
    val model: CategoryModel = object : CategoryModel {
        override suspend fun prepare() = Unit
        override suspend fun choose(note: String, names: List<String>): String? {
            asked += note
            return answer.await()
        }
    }

    private fun stored() = runBlocking { db.transactionDao().allTransactions().first() }

    private fun open(note: String, amount: String = "180") {
        launch()
        clickIcon("Add transaction")
        keys(amount)
        type(0, note)
    }

    @Test
    fun theModelIsAskedAndItsAnswerIsShown() {
        open("Gift for Riya")
        see("Finding a category")
        answer.complete("Personal")
        see("Personal")
        see("Suggested from your note")
        click("Save ₹180")
        until { stored().size == 1 }
        assertEquals("Personal", stored().single().category.categoryName)
        assertEquals("Gift for Riya", stored().single().transaction.note)
    }

    @Test
    fun wordsAreUsedWhenTheModelHasNoAnswer() {
        answer.complete(null)
        open("Auto to station")
        see("Transportation")
        see("Suggested from your note")
    }

    @Test
    fun anUnsureGuessAsksForACategory() {
        answer.complete("Something else")
        open("Gift for Riya")
        see("Not sure from this note")
        click("Choose a category")
        click("Personal")
        see("Your choice, remembered for next time")
        // The choice stays while the note goes on
        type(0, "Gift for Riya and tea")
        see("Personal")
        click("Save ₹180")
        until { stored().size == 1 }
        assertEquals("Personal", stored().single().category.categoryName)
    }

    @Test
    fun pastNotesWinAndTheModelIsNotAsked() {
        seed(1, "40", "Auto to station", categoryId = 1)
        answer.complete("Health")
        open("auto to station")
        see("Suggested from your note")
        see("Bills")
        assertTrue(asked.isEmpty())
    }

    @Test
    fun saveWaitsForTheGuessAndSavesOnce() {
        open("Gift for Riya")
        see("Finding a category")
        repeat(2) {
            compose.onAllNodes(hasText("Save ₹180") and hasClickAction()).onLast().performSemanticsAction(SemanticsActions.OnClick)
            settle()
        }
        assertTrue(stored().isEmpty())
        answer.complete("Personal")
        until { stored().isNotEmpty() }
        settle()
        assertEquals(listOf("Gift for Riya"), asked)
        assertEquals("Personal", stored().single().category.categoryName)
    }

    @Test
    fun anEighthDigitIsIgnored() {
        launch()
        clickIcon("Add transaction")
        keys("12345678")
        see("Up to 7 digits")
        see("₹12,34,567")
        clickIcon("Delete")
        gone("Up to 7 digits")
    }

    @Test
    fun leavingAsksOnlyWhenSomethingWasTyped() {
        launch()
        clickIcon("Add transaction")
        clickIcon("Close")
        see("Nothing spent yet")
        clickIcon("Add transaction")
        keys("180")
        clickIcon("Close")
        see("₹180 hasn’t been saved yet.")
        click("Keep editing")
        see("₹180")
        see("Choose a category")
        clickIcon("Close")
        click("Leave")
        see("Nothing spent yet")
        assertTrue(stored().isEmpty())
    }
}
