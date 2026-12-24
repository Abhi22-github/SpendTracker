package com.roaa.expensetracker.viewModels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.roaa.expensetracker.database.CategoryRepository
import com.roaa.expensetracker.model.CategoryClass
import com.roaa.expensetracker.utilities.Constants.EXPENSE
import com.roaa.expensetracker.utilities.Constants.INCOME
import com.roaa.expensetracker.utilities.UiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class CategoryViewModel @Inject constructor(private val categoryRepository: CategoryRepository) :
    ViewModel() {
    //flow for Ui states
    private val _uiState = MutableStateFlow<UiState>(UiState.Loading)
    val uiState: StateFlow<UiState> = _uiState

    //flow for only Income Category names
    private val _onlyIncomeCategoryNames = MutableStateFlow<List<CategoryClass>>(listOf())
    val onlyIncomeCategoryNames: StateFlow<List<CategoryClass>> = _onlyIncomeCategoryNames

    //flow for only Expense Category names
    private val _onlyExpenseCategoryNames = MutableStateFlow<List<CategoryClass>>(listOf())
    val onlyExpenseCategoryNames: StateFlow<List<CategoryClass>> = _onlyExpenseCategoryNames

    //flow for only Expense Category names
    private var _categoryList = MutableStateFlow<List<CategoryClass>>(listOf())
    val categoryList: StateFlow<List<CategoryClass>> = _categoryList

    private var _allCategoryList = MutableStateFlow<List<CategoryClass>>(listOf())
    val allCategoryList: StateFlow<List<CategoryClass>> = _allCategoryList

//    val allCategoryNames: Flow<List<CategoryClass>>
//        get() = categoryRepository.allCategories


    init {
        getAllCategoriesFromDatabase()
        getOnlyExpenseCategoryNames()
        getOnlyIncomeCategoryNames()
    }

    /** Loads all categories into the UI state. */
    fun getAllCategoriesFromDatabase() {
        viewModelScope.launch {
            loading()
            categoryRepository.allCategories.catch {
                error(it)
            }.collect {
                _allCategoryList.value = it
                completed()
            }
        }
    }


    /** Loads the active expense categories into the UI state. */
    fun getOnlyExpenseCategoryNames() {
        viewModelScope.launch {
            loading()
            categoryRepository.getOnlyExpenseCategories().catch { error(it) }
                .collect { categoryClassesList ->
                    _onlyExpenseCategoryNames.value = categoryClassesList
                    completed()
                }
        }
    }

    /** Shows the expense or income categories in the category list, depending on [type]. */
    fun getCorrespondingList(type: String) {
        viewModelScope.launch {
            if (type == EXPENSE) {
                _onlyExpenseCategoryNames.collect { categoryList ->
                    _categoryList.value = categoryList
                }
            } else if (type == INCOME) {
                _onlyIncomeCategoryNames.collect { categoryList ->
                    _categoryList.value = categoryList
                }
            }
        }
    }


    /** Loads the active income categories into the UI state. */
    fun getOnlyIncomeCategoryNames() {
        viewModelScope.launch {
            loading()
            categoryRepository.getOnlyIncomeCategories().catch { error(it) }
                .collect { categoryClassesList ->
                    _onlyIncomeCategoryNames.value = categoryClassesList
                    completed()
                }
        }
    }




    /** Deletes a category. */
    fun deleteCategoryFromDatabase(categoryClass: CategoryClass) {
        viewModelScope.launch {
            categoryRepository.delete(categoryClass)
        }
    }

     /** Adds the category when its id is 0, otherwise updates it. */
     fun storeCategoryInDatabase(categoryClass: CategoryClass) {
        if (categoryClass.categoryId == 0L) {
            //new category insert
            viewModelScope.launch {
                categoryRepository.insert(categoryClass)
            }
        } else {
            //existing category update
            viewModelScope.launch {
                categoryRepository.update(categoryClass)
            }
        }
    }

    /** Moves all transactions of [firstCategory] to [secondCategory] and deletes [firstCategory]. */
    fun migrateCategoryTransactions(firstCategory: CategoryClass, secondCategory: CategoryClass) {
        viewModelScope.launch {
            categoryRepository.migrateCategoryTransactions(firstCategory, secondCategory)
        }
    }
    /** Deletes a category together with its transactions. */
    fun deleteCategoryWithTransactions(categoryClass: CategoryClass) {
        viewModelScope.launch {
            categoryRepository.deleteCategoryWithTransactions(categoryClass)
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

    /**
     * Builds a category from the form and saves it. The values are not checked here.
     *
     * @param categoryId 0 to add a category, otherwise the category to update
     */
    fun validateCategoryData(
        categoryId: Long,
        categoryName: String,
        categoryIcon: Int,
        categoryType: String
    ) {
        val categoryClass = CategoryClass(
            categoryId = categoryId,
            categoryName = categoryName,
            categoryColorNumber = 1,
            categoryIconNumber = categoryIcon,
            categoryType = categoryType,
            isActive = true
        )
        storeCategoryInDatabase(categoryClass)
    }
}