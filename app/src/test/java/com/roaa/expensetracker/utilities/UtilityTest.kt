package com.roaa.expensetracker.utilities

import androidx.compose.ui.text.AnnotatedString
import com.roaa.expensetracker.assertAmount
import com.roaa.expensetracker.composable.navigation.Destinations
import com.roaa.expensetracker.model.uiDataModels.TotalExpenseIncomeClass
import com.roaa.expensetracker.notification.workManager.BudgetExpiryWorker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate

class UtilityTest {
    private val day = LocalDate.of(2025, 3, 5)

    @Test
    fun `bar graph list fills missing days with zero and finds the highest expense`() {
        val (bars, max) = createListForBarGraph(
            listOf("1 Sat" to 1L, "2 Sun" to 2L, "3 Mon" to 3L),
            mapOf(
                1L to TotalExpenseIncomeClass(1L, BigDecimal(40), BigDecimal(5)),
                3L to TotalExpenseIncomeClass(3L, BigDecimal(30), BigDecimal(900)),
            )
        )
        assertEquals(listOf("1 Sat", "2 Sun", "3 Mon"), bars.map { it.dayName })
        assertAmount("0", bars[1].expenseAmount)
        assertAmount("900", bars[2].incomeAmount)
        assertAmount("40", max)
    }

    @Test
    fun `chart series keep day order`() {
        val (expense, income) = convertDataToSeries(
            listOf(day, day.plusDays(1)),
            hashMapOf(day.toLong() to (BigDecimal("12.9") to BigDecimal(3)))
        )
        assertEquals(listOf(12, 0), expense.values.toList())
        assertEquals(listOf(3, 0), income.values.toList())
    }

    @Test
    fun `decimal filter limits digits`() {
        fun filter(s: String) = DecimalFilterTransformation().filter(AnnotatedString(s)).text.text
        assertEquals("1234567", filter("123456789"))
        assertEquals("12.34", filter("12.3456"))
        assertEquals("", filter("1.2.3"))
    }

    @Test
    fun `currency list is sorted and contains india`() {
        val list = getCountryCurrencyList()
        assertEquals(list.map { it.countryName }.sorted(), list.map { it.countryName })
        assertEquals("INR", list.first { it.countryName == "India" }.currencyCode)
        assertTrue(list.any { it.currencyCode == "N/A" })
        assertEquals("🇮🇳", getCountryFlagEmoji("in"))
    }

    @Test
    fun `navigation sections list every screen`() {
        assertEquals(listOf("List", "Month", "Day"), section1Items.map { it.title })
        assertEquals(Destinations.SettingScreen, section2Items.last().route)
        assertEquals(DeleteAction.entries, bankDeleteActionList.map { it.action })
        assertEquals(DeleteAction.entries, categoryDeleteActionList.map { it.action })
        assertEquals(4, onboardingPageContentList.size)
    }

    @Test
    fun `budget expiry worker can be created by the default worker factory`() {
        BudgetExpiryWorker::class.java.getDeclaredConstructor(
            android.content.Context::class.java, androidx.work.WorkerParameters::class.java
        )
    }
}
