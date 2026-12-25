package com.roaa.expensetracker.utilities.preferenceManger

import android.content.Context
import androidx.datastore.dataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import com.roaa.expensetracker.composable.ThemeMode
import com.roaa.expensetracker.model.BankAccountsClass
import com.roaa.expensetracker.model.BankAccountsSerializer
import com.roaa.expensetracker.model.uiDataModels.CurrencyClass
import com.roaa.expensetracker.model.uiDataModels.CurrencyClassSerializer
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject


val Context.dataStore by preferencesDataStore(name = PREFERENCES_NAME)
val Context.dataStoreBank by dataStore("bank_file.json", serializer = BankAccountsSerializer)
val Context.dataStoreCurrency by dataStore(
    "currency_file.json",
    serializer = CurrencyClassSerializer
)

class PreferenceManager @Inject constructor(@ApplicationContext val context: Context) {
    private val dataStore = context.dataStore
    private val dataStoreBank = context.dataStoreBank
    private val dataStoreCurrency = context.dataStoreCurrency

    /** Saves a decimal value. */
    suspend fun saveFloatValue(value: Float, key: Preferences.Key<Float>) {
        dataStore.edit { preferences ->
            preferences[key] = value
        }
    }

    /** Observes the primary bank account. */
    fun getPrimaryBankAccount(): Flow<BankAccountsClass> =
        context.dataStoreBank.data

    /** Saves the primary bank account. */
    suspend fun setPrimaryBankAccount(bankAccountsClass: BankAccountsClass) {
        context.dataStoreBank.updateData {
            it.copy(
                bankAccountId = bankAccountsClass.bankAccountId,
                initialAmount = bankAccountsClass.initialAmount,
                currentAmount = bankAccountsClass.currentAmount,
                bankName = bankAccountsClass.bankName,
                cardColorNumber = bankAccountsClass.cardColorNumber,
                cardIconNumber = bankAccountsClass.cardIconNumber,
                accountType = bankAccountsClass.accountType
            )
        }
    }

    /** Observes a decimal value. The default is 1. */
    fun getFloatValue(key: Preferences.Key<Float>): Flow<Float> {
        return context.dataStore.data
            .map { preferences ->
                preferences[key] ?: 1f
            }
    }

    /** Saves a true/false value. */
    suspend fun saveBooleanValue(value: Boolean, key: Preferences.Key<Boolean>) {
        dataStore.edit { preferences ->
            preferences[key] = value
        }
    }

    /** Observes a true/false value. */
    fun getBooleanValue(key: Preferences.Key<Boolean>, default: Boolean = false): Flow<Boolean> {
        return context.dataStore.data
            .map { preferences ->
                preferences[key] ?: default
            }
    }

    /** Saves a text value. */
    suspend fun saveStringValue(value: String, key: Preferences.Key<String>) {
        dataStore.edit { preferences ->
            preferences[key] = value
        }
    }

    /** Observes a text value. The default is empty. */
    fun getStringValue(key: Preferences.Key<String>): Flow<String> {
        return context.dataStore.data
            .map { preferences ->
                preferences[key] ?: ""
            }
    }

    /** Saves a whole number. */
    suspend fun saveLongValue(value: Long, key: Preferences.Key<Long>) {
        dataStore.edit { preferences ->
            preferences[key] = value
        }
    }

    /** Observes a whole number. The default is 0. */
    fun getLongValue(key: Preferences.Key<Long>): Flow<Long> {
        return context.dataStore.data
            .map { preferences ->
                preferences[key] ?: 0L
            }
    }

    /** Saves the theme mode. */
    suspend fun saveThemeValue(value: String, key: Preferences.Key<String>) {
        dataStore.edit { preferences ->
            preferences[key] = value
        }
    }

    /** Observes the theme mode. The default follows the system. */
    fun getThemeValue(key: Preferences.Key<String>): Flow<String> {
        return context.dataStore.data
            .map { preferences ->
                preferences[key] ?: ThemeMode.SYSTEM.toString()
            }
    }

    /** Observes the chosen currency. */
    fun getCurrency(): Flow<CurrencyClass> =
        dataStoreCurrency.data

    /** Saves the chosen currency. */
    suspend fun setCurrency(currencyClass: CurrencyClass) {
        dataStoreCurrency.updateData {
            it.copy(
                countryName = currencyClass.countryName,
                currencyCode = currencyClass.currencyCode,
                currencyDisplayName = currencyClass.currencyDisplayName,
                currencySymbol = currencyClass.currencySymbol,
                flag = currencyClass.flag
            )
        }
    }
}