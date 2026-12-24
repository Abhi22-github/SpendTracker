package com.roaa.expensetracker

import com.roaa.expensetracker.model.BankAccountsClass
import com.roaa.expensetracker.model.TransactionClass
import com.roaa.expensetracker.utilities.Constants.EXPENSE
import com.roaa.expensetracker.utilities.utilityModalClass.defaultBank
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import java.math.BigDecimal

@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule : TestWatcher() {
    override fun starting(description: Description) = Dispatchers.setMain(UnconfinedTestDispatcher())
    override fun finished(description: Description) = Dispatchers.resetMain()
}

fun bank(id: Long = 2L, name: String = "HDFC", amount: String = "100"): BankAccountsClass =
    defaultBank.copy(
        bankAccountId = id, bankName = name,
        initialAmount = BigDecimal(amount), currentAmount = BigDecimal(amount)
    )

fun transaction(id: Long = 1L, amount: String = "10", type: String = EXPENSE, date: Long = 20250310L) =
    TransactionClass(id, type, BigDecimal(amount), "note", 1_741_600_000_000, date, true, 1L, 1L)

fun assertAmount(expected: String, actual: BigDecimal?) =
    assertEquals("expected $expected but was $actual", 0, BigDecimal(expected).compareTo(actual))
