package com.roaa.expensetracker.viewModels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.roaa.expensetracker.database.BudgetDayRepository
import com.roaa.expensetracker.model.BudgetDayModelClass
import com.roaa.expensetracker.model.BudgetModelClass
import com.roaa.expensetracker.utilities.UiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.math.BigDecimal
import javax.inject.Inject


@HiltViewModel
class BudgetDayViewModel @Inject constructor(private val budgetDayRepository: BudgetDayRepository) :
    ViewModel() {

    //flow for Ui states
    private val _uiState = MutableStateFlow<UiState>(UiState.Loading)
    val uiState: StateFlow<UiState> = _uiState


    /** Observes the days of all budgets. */
    fun getAllBudgets(): Flow<List<BudgetDayModelClass>> {
        return budgetDayRepository.allDaysForAllBudgets
    }

    /** Deletes a budget day. */
    fun deleteBudget(budgetDayModelClass: BudgetDayModelClass) {
        viewModelScope.launch {
            budgetDayRepository.delete(budgetDayModelClass)
        }
    }

    /** Builds a budget from the given values, but does not save it. */
    fun createObjectAndStoreIt(
        totalAMountForMonth: BigDecimal,
        totalAmountPerDay: BigDecimal,
        totalDaysRemaining: Long,
        currentMonthName: String,
        budgeMonthStartDate: Long,
        budgetMonthEndDate: Long
    ) {
        val budgeObject = BudgetModelClass(
            budgetId = 0L,
            totalBudgetAmount = totalAMountForMonth,
            budgetAmountPerDay = totalAmountPerDay,
            budgetTotalDays = totalDaysRemaining,
            budgetStartDate = budgeMonthStartDate,
            budgetEndDate = budgetMonthEndDate,
            restDistributionType = 1,
            notificationForBudgetUsage = BigDecimal(20),
            isActive = true
        )
        // saveBudget(budgeObject)
    }


    /** Adds a budget day. */
    fun insertBudgetDays(budgetDayModelClass: BudgetDayModelClass) {
        //updating existing account
        viewModelScope.launch {
            budgetDayRepository.insert(budgetDayModelClass)
        }
    }


    /** Updates a budget day. */
    fun updateBudgetDays(budgetDayModelClass: BudgetDayModelClass) {
        //updating existing account
        viewModelScope.launch {
            budgetDayRepository.update(budgetDayModelClass)
        }
    }


    /** Sets the UI state to loading. */
    fun loading() {
        _uiState.value = UiState.Loading
    }

    /** Sets the UI state to success. */
    fun completed() {
        _uiState.value = UiState.Success
    }

    /** Sets the UI state to an error. */
    fun error(error: Throwable) {
        _uiState.value = UiState.Error(error.toString())
    }


}