package com.roaa.expensetracker.utilities

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class DateTimeUtilityTest {
    @Test
    fun `local date and long convert both ways`() {
        val date = LocalDate.of(2025, 3, 5)
        assertEquals(20250305L, date.toLong())
        assertEquals(date, 20250305L.toLocalDate())
        assertEquals(LocalDate.of(2024, 2, 29), 20240229L.toLocalDate())
    }
}
