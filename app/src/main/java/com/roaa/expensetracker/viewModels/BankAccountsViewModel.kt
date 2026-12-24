package com.roaa.expensetracker.viewModels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.roaa.expensetracker.database.BankAccountRepository
import com.roaa.expensetracker.model.BankAccountsClass
import com.roaa.expensetracker.utilities.Constants.PRIMARY
import com.roaa.expensetracker.utilities.UiState
import com.roaa.expensetracker.utilities.toLong
import com.roaa.expensetracker.utilities.utilityModalClass.defaultBank
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

@HiltViewModel
class BankAccountsViewModel @Inject constructor(private val bankAccountRepository: BankAccountRepository) :
    ViewModel() {

    //flow for Ui states
    private val _uiState = MutableStateFlow<UiState>(UiState.Loading)
    val uiState: StateFlow<UiState> = _uiState

    //flow to get all bank accounts
    private var _allBankAccountList = MutableStateFlow<List<BankAccountsClass>>(
        mutableListOf()
    )
    val allBankAccountList: StateFlow<List<BankAccountsClass>> =
        _allBankAccountList

    //flow to get all bank accounts except cash
    private var _allBankAccountListExceptCash = MutableStateFlow<MutableList<BankAccountsClass>>(
        mutableListOf()
    )
    val allBankAccountListExceptCash: StateFlow<MutableList<BankAccountsClass>> =
        _allBankAccountListExceptCash

    //flow to get singleBankAccount
    private var _singleBankAccount = MutableStateFlow<BankAccountsClass>(
        defaultBank
    )
    val singleBankAccount: StateFlow<BankAccountsClass> =
        _singleBankAccount

    var selectedBankAccount = MutableStateFlow<BankAccountsClass>(
        defaultBank
    )

    init {
        getAllBankAccounts()
        getAllBankAccountsExceptCash()
        getSingleBankAccount(1)
    }

    /** Loads an account and keeps it as the selected one. */
    fun getSingleBankAccount(id: Long) {
        viewModelScope.launch {
            loading()
            bankAccountRepository.getSingleBankAccount(id).catch { error(it) }.collect {
                _singleBankAccount.value = it
                selectedBankAccount.value = it
                completed()
            }
        }
    }

    /** Observes the account with the given [id]. */
    fun getSingleBankAccountForCompose(id: Long): Flow<BankAccountsClass> {

        return bankAccountRepository.getSingleBankAccount(id)

    }

    /** Loads all active accounts into the account list state. */
    fun getAllBankAccounts() {
        viewModelScope.launch {
            loading()
            bankAccountRepository.allBankAccounts.catch { error(it) }.collect {
                _allBankAccountList.value = it.toMutableList()
                completed()
            }
        }
    }

    /** Loads all active accounts except cash into their list state. */
    fun getAllBankAccountsExceptCash() {
        viewModelScope.launch {
            loading()
            bankAccountRepository.allBankAccountsExceptCash.catch { error(it) }.collect {
                _allBankAccountListExceptCash.value = it.toMutableList()
                completed()
            }
        }
    }

    /** Observes all active accounts, cash included. */
    fun getAllBankAccountsExcept(): Flow<List<BankAccountsClass>> {
        return bankAccountRepository.allBankAccounts
    }

    /** Observes all active accounts except cash. */
    fun getAllBankAccountsExceptCashCompose(): Flow<List<BankAccountsClass>> {
        return bankAccountRepository.allBankAccountsExceptCash
    }

    /** Deletes an account. */
    fun deleteBankAccount(bankAccountsClass: BankAccountsClass) {
        viewModelScope.launch {
            bankAccountRepository.delete(bankAccountsClass)
        }
    }

    /**
     * Builds an account from the form and saves it. The balance counts from now on.
     *
     * @param id 0 to add an account, otherwise the account to update
     * @param bankAccountsClass the account before the change; its creation date is kept
     */
    fun createObjectAndStoreIt(
        id: Long,
        bankAmount: String,
        bankName: String,
        selectedColor: Int,
        bankAccountsClass: BankAccountsClass
    ) {
        val bankAccountObj = BankAccountsClass(
            bankAccountId = id,
            initialAmount = bankAmount.toBigDecimal(),
            currentAmount = bankAmount.toBigDecimal(),
            accountAddedDate = if (id == 0L) LocalDate.now()
                .toLong() else bankAccountsClass.accountAddedDate,
            accountAddedTimestamp = if (id == 0L) System.currentTimeMillis()
                .toLong() else bankAccountsClass.accountAddedTimestamp,
            balanceLastUpdatedDate = LocalDate.now().toLong(),
            balanceLastUpdatedTimeStamp = System.currentTimeMillis(),
            bankName = bankName,
            cardColorNumber = selectedColor,
            cardIconNumber = 24,
            accountType = PRIMARY,
            isActive = true,


        )
        storeBankAccount(bankAccountObj,bankAccountsClass)
    }

    /** Adds the account when its id is 0, otherwise updates it, and records the balance change. */
    fun storeBankAccount(
        bankAccountsClass: BankAccountsClass,
        oldBankAccount: BankAccountsClass
    ) {
        if (bankAccountsClass.bankAccountId == 0L) {
            //adding new bank Accounts
            viewModelScope.launch {
                bankAccountRepository.insertWithDailyBalance(bankAccountsClass)
            }
        } else {
            //updating existing account
            viewModelScope.launch {
                bankAccountRepository.updateWithDailyBalance(bankAccountsClass,oldBankAccount   )
            }
        }

    }

    /** Moves all transactions of [firstBank] to [secondBank] and deletes [firstBank]. */
    fun migrateTransactions(firstBank: BankAccountsClass, secondBank: BankAccountsClass) {
        viewModelScope.launch {
            bankAccountRepository.migrateTransactions(firstBank, secondBank)
        }
    }

    /** Deletes an account together with its transactions. */
    fun deleteBankAccountWithTransactions(bank: BankAccountsClass) {
        viewModelScope.launch {
            bankAccountRepository.deleteBankAccountWithTransactions(bank)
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