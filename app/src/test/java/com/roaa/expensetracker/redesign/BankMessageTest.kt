package com.roaa.expensetracker.redesign

import com.roaa.expensetracker.redesign.logic.BankPayment
import com.roaa.expensetracker.redesign.logic.categoryHint
import com.roaa.expensetracker.redesign.logic.findPayment
import com.roaa.expensetracker.redesign.logic.isBankSender
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BankMessageTest {
    private fun find(message: String) = findPayment(message, "INR", "₹")

    private fun check(message: String, amount: String, shop: String, digits: String) =
        assertEquals(message, BankPayment(amount.toBigDecimal(), shop, digits), find(message))

    @Test
    fun paymentsAreFound() {
        check("₹349 debited from A/c XX21 at CITY CAFE on 24 Dec", "349", "City Cafe", "21")
        check("Rs.1,250.50 spent on HDFC Bank Card x4321 at AMAZON.IN on 2026-12-24. Avl Lmt: Rs.98,000", "1250.50", "Amazon.in", "4321")
        check("Sent Rs.500.00\nFrom HDFC Bank A/C *1234\nTo SWIGGY\nOn 24/12/26\nRef 634512345678\nNot You? Call 18002586161", "500.00", "Swiggy", "1234")
        check("ICICI Bank Acct XX789 debited for Rs 240.00 on 24-Dec-26; BIG BAZAAR credited. UPI:635512345678. Call 18002662 for dispute.", "240.00", "Big Bazaar", "789")
        check("Dear UPI user A/C X4567 debited by 85.0 on date 24Dec26 trf to RAMESH KUMAR Refno 635512345678. If not u? call 1800111109. -SBI", "85.0", "Ramesh Kumar", "4567")
        check("INR 2,000 withdrawn from A/c XX1111 at ATM MG ROAD on 24-12-26. Avl Bal INR 5,000", "2000", "Cash withdrawal", "1111")
        check("Rs 99 paid via UPI to VPA netflix@icici from account XX55. Never share your OTP with anyone.", "99", "Netflix", "55")
        check("Rs 4,500 debited from A/c XX21 towards EMI due on 25-12-26", "4500", "Emi", "21")
        check("Your EMI of Rs 4,500 due on 25-12-26 has been debited from A/c XX21", "4500", "Bank payment", "21")
        check("Your a/c no. XX1234 is debited for Rs.300.00 on 25-12-26 and a/c XX9876 credited (UPI Ref no 636012345678)", "300.00", "Bank payment", "1234")
        check("Your A/c XX77 is debited with INR 700.00 on 24-Dec. Bal INR 1,300.00", "700.00", "Bank payment", "77")
    }

    @Test
    fun incomeIsFound() {
        fun check(message: String, amount: String, from: String, digits: String) =
            assertEquals(message, BankPayment(amount.toBigDecimal(), from, digits, true), find(message))
        check("Credit Alert!\nRs.1.00 credited to HDFC Bank A/c XX1234 on 25-12-26 from VPA rahul.k@okaxis (UPI 636012345678)", "1.00", "Rahul.k", "1234")
        check("Rs 5,000 credited to A/c XX21 on 24 Dec by NEFT", "5000", "Money received", "21")
        check("Received Rs 500 in your A/c XX21 from RAHUL. Not you? Sent in error? Call us", "500", "Rahul", "21")
        check("Dear Customer, Acct XX789 is credited with Rs 240.00 on 24-Dec-26 from RAMESH KUMAR. UPI:635512345678-ICICI Bank", "240.00", "Ramesh Kumar", "789")
        check("Dear UPI user A/C X4567 credited by 85.0 on 24Dec26 trf from SITA DEVI Refno 635512345678. -SBI", "85.0", "Sita Devi", "4567")
        check("Refund of Rs 349 for your purchase has been credited to your credit card XX21", "349", "Refund", "21")
        check("You have received a UPI payment of Rs. 500 from RAHUL in A/c XX21", "500", "Rahul", "21")
        check("Payment of Rs 500 received in your A/c XX21 from RAHUL via UPI", "500", "Rahul", "21")
        check("Received Rs 500 from RAHUL in your HDFC Bank A/c XX21", "500", "Rahul", "21")
        check("INR 50,000 deposited in A/c XX21 on 24 Dec. Avl Bal INR 62,000", "50000", "Money received", "21")
    }

    @Test
    fun moneyCreditedToAShopIsAnExpense() =
        check("Rs 50 credited to CITY CAFE, debited from A/c XX21 on 24 Dec", "50", "City Cafe", "21")

    @Test
    fun theBalanceIsNotTheAmount() = check("Avl Bal Rs 9,000 in A/c XX21 after Rs 150 debited at METRO RAIL on 24 Dec", "150", "Metro Rail", "21")

    @Test
    fun everythingElseIsSkipped() = listOf(
        "Payment of Rs 5,000 received on your credit card XX21 on 24 Dec. Thank you",
        "Rs 5,000 credited to your credit card XX21 on 24 Dec",
        "Dear Customer, your payment of Rs 5,000 towards your credit card XX21 has been received",
        "Payment of Rs 9,000 received in your loan account XX21 on 24 Dec",
        "Payment of Rs 299 via UPI received for your order. Thank you",
        "You have received a payment request of Rs 500 from RAHUL in your A/c XX21",
        "Your EMI of Rs 4,500 is due on 5 Jan. Keep enough money in A/c XX21, it will be debited then",
        "EMI of Rs 4,500 for loan account XX21 is overdue. Already paid? Ignore",
        "Rs 500 will be credited to your A/c XX21 by 28 Dec",
        "Rahul requested Rs 500. It is credited to his A/c XX21 when you approve",
        "Rs 500 credited to your wallet! Shop now",
        "482913 is the OTP for your transaction of Rs 349 at CITY CAFE on card XX21. Do not share it.",
        "Your txn of Rs 349 on card XX21 at CITY CAFE was declined due to low balance",
        "Rs 799 will be debited from A/c XX21 on 28 Dec for NETFLIX",
        "Your credit card XX21 bill: total due Rs 12,000, minimum due Rs 600. Already paid? Ignore",
        "Refund of Rs 349 for your purchase on card XX21 has been processed",
        "Get Rs 500 off when you have spent Rs 2,000 at our store!",
        "USD 12.00 spent on card XX21 at OPENAI on 24 Dec",
        "Lunch at 1? I paid yesterday",
    ).forEach { assertNull(it, find(it)) }

    @Test
    fun onlyBanksAreRead() {
        assertTrue(isBankSender("VM-HDFCBK"))
        assertTrue(isBankSender("56767"))
        assertFalse(isBankSender("+919812345678"))
    }

    @Test
    fun shopsHintAtACategory() {
        assertEquals("Food & Drinks", categoryHint("City Cafe"))
        assertEquals("Transportation", categoryHint("Metro Rail"))
        assertNull(categoryHint("Ramesh Kumar"))
    }
}
