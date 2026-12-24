package com.roaa.expensetracker.notification.workManager

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import java.time.LocalDate
import java.time.ZoneId
import java.util.Calendar
import java.util.concurrent.TimeUnit

// Create constraints (optional)
val constraints = Constraints.Builder().setRequiredNetworkType(NetworkType.NOT_REQUIRED)
    .setRequiresDeviceIdle(false).setRequiresBatteryNotLow(false).setRequiresCharging(false).build()

/** Schedules the daily reminder for 8 PM, replacing an earlier schedule. */
fun scheduleDailyNotification(context: Context) {
    val workManager = WorkManager.getInstance(context)

    // Calculate initial delay to 8 PM
    val calendar = Calendar.getInstance().apply {
        timeInMillis = System.currentTimeMillis()
        set(Calendar.HOUR_OF_DAY, 20) // 8 PM
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
    }

    if (Calendar.getInstance().after(calendar)) {
        calendar.add(Calendar.DAY_OF_MONTH, 1)
    }

    val initialDelay = calendar.timeInMillis - System.currentTimeMillis()

    // Create periodic work request
    val dailyWorkRequest = PeriodicWorkRequestBuilder<DailyNotificationWorker>(
        24, // Repeat interval
        TimeUnit.HOURS
    ).setInitialDelay(initialDelay, TimeUnit.MILLISECONDS).setConstraints(constraints).build()

    // Enqueue unique work
    workManager.enqueueUniquePeriodicWork(
        "daily_8pm_notification", ExistingPeriodicWorkPolicy.REPLACE, dailyWorkRequest
    )
}

/** Schedules "budget ending" reminders for 5 PM and 9 PM on [budgetEndDate]. */
fun scheduleBudgetReminder(context: Context, budgetEndDate: LocalDate) {
    BUDGET_REMINDER_HOURS.forEach { hour ->
        scheduleNotificationAtTime(context, budgetEndDate, hour, 0)
    }
}

/** Schedules one "budget ending" reminder. Does nothing when the time has already passed. */
private fun scheduleNotificationAtTime(context: Context, date: LocalDate, hour: Int, minute: Int) {
    val notificationTimeMillis =
        date.atTime(hour, minute).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    val delay = notificationTimeMillis - System.currentTimeMillis()
    if (delay <= 0) return // Skip scheduling if the time has passed

    val workRequest =
        OneTimeWorkRequestBuilder<BudgetRemainderNotificationWorker>().setInitialDelay(
            delay,
            TimeUnit.MILLISECONDS
        ).setInputData(workDataOf("budgetNotificationType" to 1)).build()

    WorkManager.getInstance(context)
        .enqueueUniqueWork(
            budgetReminderWorkName(notificationTimeMillis),
            ExistingWorkPolicy.REPLACE,
            workRequest
        )
}