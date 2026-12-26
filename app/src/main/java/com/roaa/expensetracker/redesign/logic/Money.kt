package com.roaa.expensetracker.redesign.logic

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.NumberFormat
import java.util.Currency
import java.util.Locale

/** Formats amounts in the currency chosen in Settings, grouped the way its country does. */
class Money(currencyCode: String, private val symbol: String, countryCode: String?) {
    private val currency: Currency? = runCatching { Currency.getInstance(currencyCode) }.getOrNull()
    private val locale =
        if (countryCode == null) Locale.getDefault() else Locale(Locale.getDefault().language, countryCode)
    private val whole = formatter(0)
    private val exact = formatter(2)

    private fun formatter(decimals: Int) = (NumberFormat.getCurrencyInstance(locale) as DecimalFormat).apply {
        currency = this@Money.currency ?: currency
        decimalFormatSymbols = decimalFormatSymbols.apply { currencySymbol = symbol }
        minimumFractionDigits = decimals
        maximumFractionDigits = decimals
        roundingMode = RoundingMode.HALF_UP
    }

    /** Shows decimals only when the amount has them. */
    fun format(amount: BigDecimal): String {
        val rounded = amount.setScale(2, RoundingMode.HALF_UP)
        return (if (rounded.stripTrailingZeros().scale() <= 0) whole else exact).format(rounded).trim()
    }

    /** Income gets a plus. Expenses have no sign. */
    fun format(amount: BigDecimal, isIncome: Boolean): String = if (isIncome) "+" + format(amount) else format(amount)

    /** Shows a half-typed amount as it is being entered, such as "₹12." */
    fun typed(text: String): String {
        val decimals = if ('.' in text) "." + text.substringAfter('.') else ""
        return whole.format(text.substringBefore('.').toBigDecimalOrNull() ?: BigDecimal.ZERO).trim() + decimals
    }

    companion object {
        private const val REGIONAL_INDICATOR_A = 0x1F1E6

        /** Country code of a flag emoji, or null when [flag] is not one. */
        fun countryOf(flag: String): String? {
            val points = flag.codePoints().toArray()
            if (points.size != 2 || points.any { it !in REGIONAL_INDICATOR_A..REGIONAL_INDICATOR_A + 25 }) return null
            return points.joinToString("") { ('A' + (it - REGIONAL_INDICATOR_A)).toString() }
        }
    }
}
