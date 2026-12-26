package com.roaa.expensetracker.hilt

import android.content.Context
import androidx.room.Room.databaseBuilder
import com.roaa.expensetracker.database.AppDatabase
import com.roaa.expensetracker.database.AppDatabase.Companion.prePopulateData
import com.roaa.expensetracker.database.BankAccountCorrectionsDao
import com.roaa.expensetracker.database.BankAccountDao
import com.roaa.expensetracker.database.BudgetDao
import com.roaa.expensetracker.database.BudgetDayDao
import com.roaa.expensetracker.database.CategoryDao
import com.roaa.expensetracker.database.TransactionDao
import com.roaa.expensetracker.database.databaseUtils.MIGRATION_1_2
import com.roaa.expensetracker.redesign.data.MIGRATION_2_5
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
class DatabaseModule() {

    /** Provides the app database, filled with the default data when it is first created. */
    @Provides
    @Singleton
    fun provideAppDatabase(@ApplicationContext context: Context): AppDatabase {
        return databaseBuilder(
            context.applicationContext, AppDatabase::class.java, "appdatabase"
        )
            .addCallback(prePopulateData)
            // .createFromAsset("database/database.db")
            .addMigrations(MIGRATION_1_2, MIGRATION_2_5)
            // Only development builds from before the first release used these versions
            .fallbackToDestructiveMigrationFrom(true, 3, 4)
            .build()
    }

    /** Provides access to transactions. */
    @Provides
    @Singleton
    fun provideTransactionDao(database: AppDatabase): TransactionDao {
        return database.transactionDao()
    }

    /** Provides access to categories. */
    @Provides
    @Singleton
    fun provideCategoryDao(database: AppDatabase): CategoryDao {
        return database.categoryDao()
    }

    /** Provides access to bank accounts. */
    @Provides
    @Singleton
    fun provideBankAccountDao(database: AppDatabase): BankAccountDao {
        return database.bankAccountsDao()
    }

    /** Provides access to the bank balance corrections. */
    @Provides
    @Singleton
    fun provideBankAccountsDailyBalance(database: AppDatabase): BankAccountCorrectionsDao {
        return database.dailyBalanceDao()
    }

    /** Provides access to budgets. */
    @Provides
    @Singleton
    fun provideBudgetDao(database: AppDatabase): BudgetDao {
        return database.budgetDao()
    }

    /** Provides access to budget days. */
    @Provides
    @Singleton
    fun provideBudgetDayDao(database: AppDatabase): BudgetDayDao {
        return database.budgetDayDao()
    }
}
