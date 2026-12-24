package com.roaa.expensetracker.viewModels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.roaa.expensetracker.composable.utils.DistributionMethod
import com.roaa.expensetracker.database.BudgetRepository
import com.roaa.expensetracker.database.relations.BudgetWithDayDetails
import com.roaa.expensetracker.model.BudgetModelClass
import com.roaa.expensetracker.utilities.UiState
import com.roaa.expensetracker.utilities.utilityModalClass.emptyBudgetClass
import com.roaa.expensetracker.utilities.utilityModalClass.emptyBudgetDayClass
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import java.math.BigDecimal
import javax.inject.Inject


enum class DaileBudgetState {
    NORMAL,
    MIDDLE,
    END,
    OVERSPEND
}

@HiltViewModel
class BudgetViewModel @Inject constructor(private val budgetRepository: BudgetRepository) :
    ViewModel() {

    init {
        getCurrentBudgetWithDetails()
    }

    //flow for Ui states
    private val _uiState = MutableStateFlow<UiState>(UiState.Loading)
    val uiState: StateFlow<UiState> = _uiState

    //for  currentBudget with days and details
    private val _getCurrentBudget = MutableStateFlow(
        BudgetWithDayDetails(
            emptyBudgetClass, listOf(emptyBudgetDayClass)
        )
    )
    val getCurrentBudget: StateFlow<BudgetWithDayDetails> = _getCurrentBudget

    /** Observes the active budget. */
    fun getCurrentBudget(): Flow<BudgetModelClass> {
        return budgetRepository.getCurrentBudget
    }

    /** Observes the active budget with its days, or null when there is none. */
    fun getCurrentBudgetWithDetails(): Flow<BudgetWithDayDetails?> {
        return budgetRepository.getCurrentBudgetWithDays
    }

    /** Loads the active budget into the UI state, using an empty budget when there is none. */
    fun getCurrentBudgetWithDetailsForCompose() {
        viewModelScope.launch {
            loading()
            budgetRepository.getCurrentBudgetWithDays.catch { error(it) }.collect {
                _getCurrentBudget.value =
                    it ?: BudgetWithDayDetails(emptyBudgetClass, listOf(emptyBudgetDayClass))
                completed()
            }
        }
    }

    /** Observes a budget together with its days. */
    fun getBudgetWithDays(budgetId: Long): Flow<BudgetWithDayDetails?> {
        return budgetRepository.getBudgetWithDays(budgetId)
    }

    /** Observes all budgets, newest first. */
    fun getAllBudgets(): Flow<List<BudgetModelClass>> {
        return budgetRepository.allBudget
    }

    /** Deletes a budget. */
    fun deleteBudget(budgetModelClass: BudgetModelClass) {
        viewModelScope.launch {
            budgetRepository.delete(budgetModelClass)
        }
    }

    /** Updates a budget without changing its days. */
    fun updateBudget(budgetModelClass: BudgetModelClass) {
        viewModelScope.launch {
            budgetRepository.update(budgetModelClass)
        }
    }


    /**
     * Builds a budget from the form and saves it as the active one.
     *
     * @param budgetSummaryWithDay the budget before the change; its id is 0 for a new budget
     * @param validDatesListFromLong dates of the budget in yyyyMMdd form
     * @param onSaved called with the budget's id once it is saved
     */
    fun createObjectAndStoreIt(
        budgetSummaryWithDay: BudgetWithDayDetails,
        totalAMountForMonth: BigDecimal,
        totalAmountPerDay: BigDecimal,
        totalDaysRemaining: Long,
        budgeMonthStartDate: Long,
        budgetMonthEndDate: Long,
        restDistributionValue: DistributionMethod,
        notificationUsageValue: BigDecimal,
        validDatesListFromLong: List<Long>,
        onSaved: (Long) -> Unit = {}
    ) {
        val budgeObject = BudgetModelClass(
            budgetId = budgetSummaryWithDay.budgetSummary.budgetId,
            totalBudgetAmount = totalAMountForMonth,
            budgetAmountPerDay = totalAmountPerDay,
            budgetTotalDays = totalDaysRemaining,
            budgetStartDate = budgeMonthStartDate,
            budgetEndDate = budgetMonthEndDate,
            restDistributionType = when (restDistributionValue) {
                DistributionMethod.DEFAULT -> 1
                DistributionMethod.DISTRIBUTION -> 2
                DistributionMethod.SPILLOVER -> 3
            },
            notificationForBudgetUsage = notificationUsageValue,
            isActive = true
        )
        saveBudget(budgeObject, budgetSummaryWithDay, validDatesListFromLong, onSaved)
    }

    /** Adds the budget when its id is 0, otherwise updates it, then passes its id to [onSaved]. */
    private fun saveBudget(
        budgetModelClass: BudgetModelClass,
        budgetSummaryWithDay: BudgetWithDayDetails,
        validDatesListFromLong: List<Long>,
        onSaved: (Long) -> Unit
    ) {
        if (budgetModelClass.budgetId == 0L) {
            //adding new bank Accounts
            viewModelScope.launch {
                onSaved(budgetRepository.insertWithDetails(budgetModelClass, validDatesListFromLong))
            }
        } else {
            //updating existing account
            viewModelScope.launch {
                budgetRepository.updateWithDetails(
                    budgetModelClass,
                    validDatesListFromLong,
                    budgetSummaryWithDay.budgetAllDays
                )
                onSaved(budgetModelClass.budgetId)
            }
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