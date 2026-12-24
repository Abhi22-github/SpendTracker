package com.roaa.expensetracker.utilities

import com.roaa.expensetracker.model.uiDataModels.CurrencyClass
import java.util.Currency
import java.util.Locale

/** Returns every country with its flag and currency. Missing currency details are shown as "N/A". */
fun getCountryCurrencyList(): List<CurrencyClass> {
    val countryList = mutableListOf<CurrencyClass>()

    Locale.getISOCountries().forEach { countryCode ->
        val locale = Locale("", countryCode)
        val countryName = locale.displayCountry
        val currency = try {
            Currency.getInstance(locale)
        } catch (e: Exception) {
            null
        }
        val currencyCode = currency?.currencyCode ?: "N/A"
        val currencySymbol = currency?.symbol ?: "N/A"
        val currencyDisplayName = currency?.displayName ?: "N/A"
        val flag = getCountryFlagEmoji(countryCode)

        countryList.add(
            CurrencyClass(
                countryName,
                currencyCode,
                currencyDisplayName,
                currencySymbol,
                flag
            )
        )

    }
    return countryList.sortedBy { it.countryName }
}

/** Returns the flag emoji for a two-letter country code. */
fun getCountryFlagEmoji(countryCode: String): String {
    return countryCode.uppercase().map { char ->
        Character.toChars(127397 + char.code).joinToString("")
    }.joinToString("")
}
