package com.roaa.expensetracker.composable

import android.content.Context
import androidx.compose.ui.graphics.Color
import com.roaa.expensetracker.R
import com.roaa.expensetracker.composable.utils.ColorState
import com.roaa.expensetracker.composable.utils.DistributionMethod
import com.roaa.expensetracker.composable.utils.IconState
import com.roaa.expensetracker.composable.utils.IconStateForType
import com.roaa.expensetracker.composable.utils.combineColors
import com.roaa.expensetracker.composable.utils.combineColorsBasedOnPercentage
import com.roaa.expensetracker.composable.utils.darken
import com.roaa.expensetracker.composable.utils.harmonizeWithColor
import com.roaa.expensetracker.composable.utils.titleCase
import com.roaa.expensetracker.composable.utils.toPaletteWithTheme
import io.mockk.every
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal

class ComposableUtilsTest {
    private fun assertColor(expected: Color, actual: Color) {
        assertEquals(expected.red, actual.red, 0.01f)
        assertEquals(expected.green, actual.green, 0.01f)
        assertEquals(expected.blue, actual.blue, 0.01f)
    }

    @Test
    fun `combine colors interpolates`() {
        assertColor(Color.Black, combineColors(Color.Black, Color.White, 0f))
        assertColor(Color.White, combineColors(Color.Black, Color.White, 1f))
        assertColor(Color(0.5f, 0.5f, 0.5f), combineColors(Color.Black, Color.White))
        assertColor(Color.Red, combineColors(listOf(Color.Black, Color.Red, Color.White), 0.5f))
        assertColor(Color(0.1f, 0.1f, 0.1f), combineColorsBasedOnPercentage(Color.Black, Color.White))
        assertColor(Color.White, combineColorsBasedOnPercentage(listOf(Color.Black, Color.White), 1f))
    }

    @Test
    fun `darken keeps alpha`() {
        val result = Color(1f, 0.5f, 0f, 0.5f).darken(0.5f)
        assertColor(Color(0.5f, 0.25f, 0f), result)
        assertEquals(0.5f, result.alpha, 0.01f)
    }

    @Test
    fun `palettes differ by theme`() {
        val light = toPaletteWithTheme(Color.Blue, false)
        val dark = toPaletteWithTheme(Color.Blue, true)
        assertColor(Color.Blue, light.main)
        assertNotEquals(light.surface, dark.surface)
        assertColor(Color.Red, harmonizeWithColor(Color.Red, Color.Red))
    }

    @Test
    fun `enum lookups fall back for unknown numbers`() {
        assertEquals(R.drawable.ic_category_5, IconState.fromNumber(5))
        assertEquals(R.drawable.ic_category_1, IconState.fromNumber(-1))
        assertEquals(R.drawable.icon_income, IconStateForType.fromNumber(2))
        assertNull(IconStateForType.fromNumber(3))
        ColorState.entries.forEach {
            assertEquals(it.color, ColorState.fromNumber(it.number))
        }
        assertNull(ColorState.fromNumber(0))
        assertEquals(1, ColorState.fromColor(Color.Unspecified))
        assertEquals("Spillover", DistributionMethod.fromNumber(3))
        assertEquals("Default", DistributionMethod.fromNumber(9))
        assertEquals(DistributionMethod.DISTRIBUTION, DistributionMethod.fromNumberToObject(2))
        assertEquals(DistributionMethod.DEFAULT, DistributionMethod.fromNumberToObject(0))
        assertEquals(2, DistributionMethod.fromType("Even Distribution"))
        assertEquals(1, DistributionMethod.fromType("?"))
    }

    @Test
    fun `title case`() {
        assertEquals("Food", "food".titleCase())
        assertEquals("Food", "Food".titleCase())
    }

    @Test
    fun `large numbers are shortened`() {
        val context = mockk<Context> {
            every { getString(R.string.thousand_numerical_shorthand) } returns "K"
            every { getString(R.string.million_numerical_shorthand) } returns "M"
            every { getString(R.string.billion_numerical_shorthand) } returns "B"
            every { getString(R.string.trillion_numerical_shorthand) } returns "T"
        }
        fun short(s: String) = numberFormat(context, BigDecimal(s), trimDecimalPlaces = true)
        assertEquals("$999 ", short("999"))
        assertEquals("$200 K", short("200000"))
        assertEquals("$2 M", short("2000000"))
        assertEquals("$3 B", short("3000000000"))
        assertEquals("$4 T", short("4000000000000"))
        assertEquals("> $100 T", short("900000000000000"))
        assertEquals("$5.0 ", numberFormat(context, BigDecimal(5), forceShowAfterDot = true))
        assertEquals(".", getFloatDivider())
    }
}
