package com.roaa.expensetracker

import com.roaa.expensetracker.model.BankAccountsClass
import com.roaa.expensetracker.model.TransactionClass
import com.roaa.expensetracker.utilities.Constants.CASH
import com.roaa.expensetracker.utilities.Constants.EXPENSE
import org.junit.Assert.assertEquals
import java.math.BigDecimal

fun bank(id: Long = 2L, name: String = "HDFC", amount: String = "100"): BankAccountsClass =
    BankAccountsClass(id, BigDecimal(amount), BigDecimal(amount), 20250101, 1735689600000, 20250101, 1735689600000, name, 1, 25, CASH, isActive = true)

fun transaction(id: Long = 1L, amount: String = "10", type: String = EXPENSE, date: Long = 20250310L) =
    TransactionClass(id, type, BigDecimal(amount), "note", 1_741_600_000_000, date, true, 1L, 1L)

fun assertAmount(expected: String, actual: BigDecimal?) =
    assertEquals("expected $expected but was $actual", 0, BigDecimal(expected).compareTo(actual))
