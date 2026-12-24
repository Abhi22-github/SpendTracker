package com.roaa.expensetracker.hilt


import com.roaa.expensetracker.database.BankAccountCorrectionsDao
import com.roaa.expensetracker.database.BankAccountCorrectionsRepository
import com.roaa.expensetracker.database.BankAccountDao
import com.roaa.expensetracker.database.BankAccountRepository
import com.roaa.expensetracker.database.BudgetDao
import com.roaa.expensetracker.database.BudgetDayDao
import com.roaa.expensetracker.database.BudgetDayRepository
import com.roaa.expensetracker.database.BudgetRepository
import com.roaa.expensetracker.database.CategoryDao
import com.roaa.expensetracker.database.CategoryRepository
import com.roaa.expensetracker.database.TransactionDao
import com.roaa.expensetracker.database.TransactionRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
class RepositoryModule() {
    /** Provides the transaction repository. */
    @Provides
    fun provideTransactionRepository(transactionDao: TransactionDao): TransactionRepository {
        return TransactionRepository(transactionDao)
    }

    /** Provides the category repository. */
    @Provides
    fun provideCategoryRepository(categoryDao: CategoryDao, transactionDao: TransactionDao): CategoryRepository {
        return CategoryRepository(categoryDao, transactionDao)
    }

    /** Provides the bank account repository. */
    @Provides
    fun provideBankAccountRepository(bankAccountDao: BankAccountDao, transactionDao: TransactionDao): BankAccountRepository {
        return BankAccountRepository(bankAccountDao, transactionDao)
    }

    /** Provides the bank balance corrections repository. */
    @Provides
    fun provideBankAccountDailyBalanceRepository(bankAccountCorrectionsDao: BankAccountCorrectionsDao): BankAccountCorrectionsRepository {
        return BankAccountCorrectionsRepository(bankAccountCorrectionsDao)
    }

    /** Provides the budget repository. */
    @Provides
    fun provideBudgetRepository(budgetDao: BudgetDao): BudgetRepository {
        return BudgetRepository(budgetDao)
    }

    /** Provides the budget day repository. */
    @Provides
    fun provideBudgetDayRepository(budgetDayDao: BudgetDayDao): BudgetDayRepository {
        return BudgetDayRepository(budgetDayDao)
    }
}