package com.roaa.expensetracker

import android.content.Context
import androidx.room.Room
import com.roaa.expensetracker.database.AppDatabase
import com.roaa.expensetracker.hilt.DatabaseModule
import dagger.Module
import dagger.Provides
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn
import javax.inject.Singleton

fun inMemoryDatabase(context: Context): AppDatabase =
    Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
        .addCallback(AppDatabase.prePopulateData)
        .build()

/** Same graph as [DatabaseModule], backed by a fresh in-memory database for every test. */
@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [DatabaseModule::class])
class TestDatabaseModule {
    @Provides @Singleton
    fun database(@ApplicationContext context: Context): AppDatabase = inMemoryDatabase(context)

    @Provides fun transactionDao(db: AppDatabase) = db.transactionDao()
    @Provides fun categoryDao(db: AppDatabase) = db.categoryDao()
    @Provides fun bankAccountDao(db: AppDatabase) = db.bankAccountsDao()
    @Provides fun correctionsDao(db: AppDatabase) = db.dailyBalanceDao()
    @Provides fun budgetDao(db: AppDatabase) = db.budgetDao()
    @Provides fun budgetDayDao(db: AppDatabase) = db.budgetDayDao()
}
