package com.roaa.expensetracker.utilities

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UtilityTest {
    @Test
    fun `currency list is sorted and contains india`() {
        val list = getCountryCurrencyList()
        assertEquals(list.map { it.countryName }.sorted(), list.map { it.countryName })
        assertEquals("INR", list.first { it.countryName == "India" }.currencyCode)
        assertTrue(list.any { it.currencyCode == "N/A" })
        assertEquals("🇮🇳", getCountryFlagEmoji("in"))
    }
}
