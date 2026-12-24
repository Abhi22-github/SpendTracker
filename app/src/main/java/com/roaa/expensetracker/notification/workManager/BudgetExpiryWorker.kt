package com.roaa.expensetracker.notification.workManager

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.roaa.expensetracker.database.AppDatabase
import com.roaa.expensetracker.utilities.toLong
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import java.time.LocalDate

class BudgetExpiryWorker(val context: Context, params: WorkerParameters) :
    CoroutineWorker(context, params) {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface DatabaseEntryPoint {
        /** Returns the app's shared database. */
        fun appDatabase(): AppDatabase
    }

    override suspend fun doWork(): Result {

        // Retrieve the budget ID passed as input
        val budgetId = inputData.getLong("budget_id", -1)

        // Ensure that the budget ID is valid
        if (budgetId == -1L) {
            return Result.failure() // Invalid budget ID
        }

        val budgetDao = EntryPointAccessors
            .fromApplication(context.applicationContext, DatabaseEntryPoint::class.java)
            .appDatabase().budgetDao()
        val budget = budgetDao.getBudgetById(budgetId) ?: return Result.failure()

        // The end date may have been extended after this work was scheduled
        if (budget.budgetEndDate >= LocalDate.now().toLong()) return Result.success()

        budgetDao.update(budget.copy(isActive = false))

        return Result.success()
    }


}