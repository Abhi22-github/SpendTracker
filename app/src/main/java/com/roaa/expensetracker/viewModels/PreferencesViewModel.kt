package com.roaa.expensetracker.viewModels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.roaa.expensetracker.composable.changeThemeSystemWide
import com.roaa.expensetracker.model.BankAccountsClass
import com.roaa.expensetracker.model.uiDataModels.CurrencyClass
import com.roaa.expensetracker.utilities.preferenceManger.CURRENT_BUDGET_DURATION
import com.roaa.expensetracker.utilities.preferenceManger.CURRENT_BUDGET_END_DATE
import com.roaa.expensetracker.utilities.preferenceManger.CURRENT_BUDGET_MONTH_NAME
import com.roaa.expensetracker.utilities.preferenceManger.CURRENT_BUDGET_START_DATE
import com.roaa.expensetracker.utilities.preferenceManger.IS_APP_FIRST_STARTUP
import com.roaa.expensetracker.utilities.preferenceManger.IS_BUDGET_SET
import com.roaa.expensetracker.utilities.preferenceManger.IS_ONBOARDING_COMPLETED
import com.roaa.expensetracker.utilities.preferenceManger.IS_ONE_DEFAULT_CATEGORY_SET
import com.roaa.expensetracker.utilities.preferenceManger.LAST_USED_BANK_ID
import com.roaa.expensetracker.utilities.preferenceManger.LAST_USED_EXPENSE_CATEGORY_ID
import com.roaa.expensetracker.utilities.preferenceManger.LAST_USED_INCOME_CATEGORY_ID
import com.roaa.expensetracker.utilities.preferenceManger.PRIMARY_BANK_ACCOUNT
import com.roaa.expensetracker.utilities.preferenceManger.PreferenceManager
import com.roaa.expensetracker.utilities.preferenceManger.SHOW_EXPERIMENTAL_COMPONENTS
import com.roaa.expensetracker.utilities.preferenceManger.THEME_MODE
import com.roaa.expensetracker.utilities.preferenceManger.TOTAL_BUDGET_FOR_MONTH
import com.roaa.expensetracker.utilities.preferenceManger.TOTAL_BUDGET_PER_DAY
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PreferencesViewModel @Inject constructor(private val preferenceManager: PreferenceManager) :
    ViewModel() {
    /** Saves the theme mode. */
    fun saveTheme(state: String) {
        viewModelScope.launch {
            preferenceManager.saveThemeValue(state, THEME_MODE)
            changeThemeSystemWide(state)
        }
    }

    val getThemeMode = preferenceManager.getThemeValue(THEME_MODE)

    /** Saves whether the user has finished the introduction. */
    fun saveOnboardingState(state: Boolean) {
        viewModelScope.launch {
            preferenceManager.saveBooleanValue(state, IS_ONBOARDING_COMPLETED)
        }
    }

    val isUserOnboarded = preferenceManager.getBooleanValue(IS_ONBOARDING_COMPLETED)

    /** Saves whether experimental features are shown. */
    fun setExperimentalComponentsState(state: Boolean) {
        viewModelScope.launch {
            preferenceManager.saveBooleanValue(state, SHOW_EXPERIMENTAL_COMPONENTS)
        }
    }

    val showExperimentalComponent = preferenceManager.getBooleanValue(SHOW_EXPERIMENTAL_COMPONENTS)

    /** Saves the id of the primary account. */
    fun setPrimaryAccountNumber(position: Long) {
        viewModelScope.launch {
            preferenceManager.saveLongValue(position, PRIMARY_BANK_ACCOUNT)
        }
    }

    val getPrimaryAccountNumber = preferenceManager.getLongValue(PRIMARY_BANK_ACCOUNT)

    /** Saves the primary account. */
    fun setPrimaryAccount(bankAccountsClass: BankAccountsClass) {
        viewModelScope.launch {
            preferenceManager.setPrimaryBankAccount(bankAccountsClass)
        }
    }

    val getPrimaryAccount = preferenceManager.getPrimaryBankAccount()


    /** Saves the budget's amounts and dates in the preferences. */
    fun saveBudget(
        totalAmountForMonth: Float,
        totalAmountPerDay: Float,
        totalDaysRemaining: Long,
        currentMonthName: String,
        budgeMonthStartDate: Long,
        budgetMonthEndDate: Long
    ) {
        viewModelScope.launch {
            preferenceManager.saveFloatValue(totalAmountForMonth, TOTAL_BUDGET_FOR_MONTH)
            preferenceManager.saveFloatValue(totalAmountPerDay, TOTAL_BUDGET_PER_DAY)
            preferenceManager.saveStringValue(currentMonthName, CURRENT_BUDGET_MONTH_NAME)
            preferenceManager.saveLongValue(totalDaysRemaining, CURRENT_BUDGET_DURATION)
            preferenceManager.saveLongValue(budgeMonthStartDate, CURRENT_BUDGET_START_DATE)
            preferenceManager.saveLongValue(budgetMonthEndDate, CURRENT_BUDGET_END_DATE)
        }
    }

    val getTotalAmountPerDay = preferenceManager.getFloatValue(TOTAL_BUDGET_PER_DAY)

    /** Saves whether a budget is set. */
    fun setBudgetState(budgetState: Boolean) {
        viewModelScope.launch {
            preferenceManager.saveBooleanValue(budgetState, IS_BUDGET_SET)
        }
    }

    val isBudgetSet = preferenceManager.getBooleanValue(IS_BUDGET_SET)

    /** Remembers that the app has been started before. */
    fun setFirstStartupCompleted() {
        viewModelScope.launch {
            preferenceManager.saveBooleanValue(true, IS_APP_FIRST_STARTUP)
        }
    }

    val isNotFirstStartup = preferenceManager.getBooleanValue(IS_APP_FIRST_STARTUP)


    /** Saves the chosen currency. */
    fun setCurrency(currencyClass: CurrencyClass) {
        viewModelScope.launch {
            preferenceManager.setCurrency(currencyClass)
        }
    }

    val getCurrency = preferenceManager.getCurrency()

    /** Remembers the expense category used last. */
    fun setLastUsedExpenseCategoryId(id: Long) {
        viewModelScope.launch {
            preferenceManager.saveLongValue(id, LAST_USED_EXPENSE_CATEGORY_ID)
        }
    }

    val getLastExpenseCategory = preferenceManager.getLongValue(LAST_USED_EXPENSE_CATEGORY_ID)

    /** Remembers the income category used last. */
    fun setLastUsedIncomeCategoryId(id: Long) {
        viewModelScope.launch {
            preferenceManager.saveLongValue(id, LAST_USED_INCOME_CATEGORY_ID)
        }
    }

    val getLastIncomeCategory = preferenceManager.getLongValue(LAST_USED_INCOME_CATEGORY_ID)

    /** Saves whether a fixed default category is used instead of the last used one. */
    fun setPreDefaultCategoryStatus(state: Boolean) {
        viewModelScope.launch {
            preferenceManager.saveBooleanValue(state, IS_ONE_DEFAULT_CATEGORY_SET)
        }
    }

    val getPreDefaultCategoryStatus = preferenceManager.getBooleanValue(IS_ONE_DEFAULT_CATEGORY_SET)

    /** Remembers the account used last. */
    fun setLastUsedBankId(id: Long) {
        viewModelScope.launch {
            preferenceManager.saveLongValue(id, LAST_USED_BANK_ID)
        }
    }

    val getLastUsedBank = preferenceManager.getLongValue(LAST_USED_BANK_ID)

}