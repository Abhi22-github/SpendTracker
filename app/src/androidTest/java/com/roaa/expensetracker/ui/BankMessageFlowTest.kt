package com.roaa.expensetracker.ui

import android.app.NotificationManager
import com.roaa.expensetracker.redesign.data.AccountExtra
import com.roaa.expensetracker.redesign.data.AppDataSource
import com.roaa.expensetracker.redesign.logic.findPayment
import com.roaa.expensetracker.redesign.system.Notifier
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.Instant
import javax.inject.Inject

@HiltAndroidTest
class BankMessageFlowTest : AppTest() {
    @Inject lateinit var source: AppDataSource
    @Inject lateinit var notifier: Notifier
    private val notifications = context.getSystemService(NotificationManager::class.java)

    @Before
    fun clearNotifications() = notifications.cancelAll()

    @After
    fun removeNotifications() = notifications.cancelAll()

    private fun stored() = runBlocking { db.transactionDao().allTransactions().first() }
    private fun shown() = notifications.activeNotifications.filter { it.id >= Notifier.pendingId(0) }

    /** What the receiver does with a message that has a payment in it. */
    private fun find(shop: String, amount: Int) = runBlocking {
        val message = "Rs $amount spent on card XX4521 at $shop on 24 Dec"
        val data = source.data.first()
        notifier.newExpense(actions.addFound(findPayment(message, "INR", "₹")!!, message, Instant.now(), data)!!, data)
        waitUntil { shown().any { it.notification.extras.getString("android.title")!!.startsWith("₹$amount at") } }
    }

    private fun waitUntil(condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + 8_000
        while (!condition()) {
            check(System.currentTimeMillis() < deadline) { "Timed out" }
            Thread.sleep(50)
        }
    }

    private fun press(button: String) = shown().single().notification.actions.single { it.title == button }.actionIntent.send()

    private fun seedCard() {
        seedBank(2, "Savings")
        runBlocking { db.redesignDao().save(AccountExtra(2, "4521", true)) }
    }

    @Test
    fun addOnTheNotificationSavesWithoutTheApp() {
        seedCard()
        find("PIZZA POINT", 120)
        assertEquals("₹120 at Pizza Point", shown().single().notification.extras.getString("android.title"))
        press("Add")
        waitUntil { stored().size == 1 && shown().isEmpty() }
        with(stored().single()) {
            assertEquals("Food & Drinks", category.categoryName)
            assertEquals("Savings", BankAccount.bankName)
        }
    }

    @Test
    fun skipOnTheNotificationSavesNothing() {
        seedCard()
        find("PIZZA POINT", 120)
        press("Skip")
        waitUntil { shown().isEmpty() && runBlocking { source.data.first() }.pending.isEmpty() }
        assertTrue(stored().isEmpty())
    }

    @Test
    fun changeOpensTheCategories() {
        seedCard()
        find("PIZZA POINT", 120)
        val id = runBlocking { source.data.first() }.pending.single().id
        launch { putExtra(Notifier.EXTRA_SCREEN, "${Notifier.SCREEN_REVIEW}:$id") }
        see("Choose category")
        click("Bills")
        see("Bills, suggested")
        click("Add")
        see("₹120 saved")
        assertEquals("Bills", stored().single().category.categoryName)
        waitUntil { shown().isEmpty() }
    }

    @Test
    fun reviewAddsAllAndSkips() {
        seedCard()
        find("PIZZA POINT", 120)
        find("CITY MART", 80)
        find("BOOK HOUSE", 50)
        launch()
        click("3 new expenses to check")
        click("Skip")
        click("Undo")
        see("Add all 3, ₹250")
        click("Add all 3, ₹250")
        see("3 expenses added")
        see("All checked")
        assertEquals(3, stored().size)
    }

    @Test
    fun moneyThatComesInIsAddedAsIncome() {
        seedCard()
        find("PIZZA POINT", 120)
        val message = "Credit Alert! Rs.500.00 credited to HDFC Bank A/c XX4521 on 25-12-26 from VPA rahul@okaxis (UPI 636012345678)"
        runBlocking {
            val data = source.data.first()
            notifier.newExpense(actions.addFound(findPayment(message, "INR", "₹")!!, message, Instant.now(), data)!!, data)
        }
        waitUntil { shown().any { it.notification.extras.getString("android.title") == "₹500.00 from Rahul" || it.notification.extras.getString("android.title") == "₹500 from Rahul" } }
        launch()
        click("2 new payments to check")
        see("+₹500")
        click("Add all 2")
        see("2 payments added")
        val income = stored().single { it.transaction.type == "Income" }
        assertEquals("Rahul", income.transaction.note)
        assertEquals("Other", income.category.categoryName)
        assertEquals("Savings", income.BankAccount.bankName)
    }

    @Test
    fun theAccountCanBeChanged() {
        seedCard()
        find("PIZZA POINT", 120)
        launch()
        click("1 new expense to check")
        clickIcon("Account")
        click("Cash")
        gone("Choose account")
        click("Add ₹120")
        see("1 expense added")
        assertEquals("Cash", stored().single().BankAccount.bankName)
    }
}
