package com.roaa.expensetracker.redesign.system

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.roaa.expensetracker.notification.workManager.BudgetExpiryWorker
import com.roaa.expensetracker.notification.workManager.BudgetRemainderNotificationWorker
import com.roaa.expensetracker.redesign.data.AppActions
import com.roaa.expensetracker.redesign.data.AppDataSource
import com.roaa.expensetracker.redesign.data.due
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.first
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit

const val REMIND_DAYS_BEFORE = 2L
private val CHECK_TIME = LocalTime.of(9, 0)

/** Runs once a day at 9:00: bill reminders, the summary of a finished month and its leftover money. */
class DailyCheck(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface Tools {
        fun source(): AppDataSource
        fun actions(): AppActions
        fun notifier(): Notifier
    }

    override suspend fun doWork(): Result {
        val tools = EntryPointAccessors.fromApplication(applicationContext, Tools::class.java)
        val data = tools.source().data.first()
        if (data.settings.billReminders) {
            data.bills.filter { it.remind && it.due <= data.today.plusDays(REMIND_DAYS_BEFORE) }
                .forEach { tools.notifier().billDue(it, data) }
        }
        if (data.today == data.period.start) {
            val last = data.periodOf(data.period.month.minusMonths(1))
            if (data.inPeriod(last).isNotEmpty()) tools.notifier().monthlySummary(last)
        }
        tools.actions().moveLeftover(data)
        return Result.success()
    }
}

/** Starts the daily check and stops the work that belonged to the earlier budgets. */
fun scheduleBackgroundWork(context: Context) {
    val work = WorkManager.getInstance(context)
    work.cancelUniqueWork("daily_8pm_notification")
    // WorkManager tags every request with the name of its worker class
    listOf(BudgetExpiryWorker::class, BudgetRemainderNotificationWorker::class).forEach { work.cancelAllWorkByTag(it.java.name) }
    val now = LocalDateTime.now()
    val next = now.with(CHECK_TIME).let { if (it <= now) it.plusDays(1) else it }
    val request = PeriodicWorkRequestBuilder<DailyCheck>(1, TimeUnit.DAYS)
        .setInitialDelay(Duration.between(now, next).toMillis(), TimeUnit.MILLISECONDS).build()
    work.enqueueUniquePeriodicWork("daily_check", ExistingPeriodicWorkPolicy.KEEP, request)
}
