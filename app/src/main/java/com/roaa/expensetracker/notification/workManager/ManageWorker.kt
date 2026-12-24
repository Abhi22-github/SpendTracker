package com.roaa.expensetracker.notification.workManager

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.TimeUnit

/**
 * Schedules the budget to be deactivated, and the user to be told, at midnight after its last day.
 *
 * Does nothing when that time has already passed.
 *
 * @param date last day of the budget
 */
fun scheduleBudgetExpiryStatus(
    context: Context,
    date: LocalDate,
    budgetId: Long
) {

    // for setting up budget status to false
    val budgetStatusTimeMillis =
        date.plusDays(1L).atTime(0, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    val statusDelay = budgetStatusTimeMillis - System.currentTimeMillis()
    if (statusDelay <= 0) return // Skip scheduling if the time has passed

    val budgetStatusWorkRequest =
        OneTimeWorkRequestBuilder<BudgetExpiryWorker>().setInitialDelay(
            statusDelay,
            TimeUnit.MILLISECONDS
        ).setInputData(workDataOf("budget_id" to budgetId))
            .build()

    WorkManager.getInstance(context)
        .enqueueUniqueWork(
            budgetExpiryWorkName(budgetStatusTimeMillis),
            ExistingWorkPolicy.REPLACE,
            budgetStatusWorkRequest
        )

    // for setting up budget expiry Notification
    val budgetExpiryNotificationTimeMillis =
        date.plusDays(1L).atTime(0, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    val notificationDelay = budgetExpiryNotificationTimeMillis - System.currentTimeMillis()
    if (notificationDelay <= 0) return // Skip scheduling if the time has passed

    val budgetNotificationWorkRequest =
        OneTimeWorkRequestBuilder<BudgetRemainderNotificationWorker>().setInitialDelay(
            notificationDelay,
            TimeUnit.MILLISECONDS
        ).setInputData(workDataOf("budgetNotificationType" to 2))
            .build()

    WorkManager.getInstance(context)
        .enqueueUniqueWork(
            budgetExpiredNotificationWorkName(budgetExpiryNotificationTimeMillis),
            ExistingWorkPolicy.REPLACE,
            budgetNotificationWorkRequest
        )


}

/** Cancels everything scheduled for a budget ending on [date]: its reminders, expiry and expiry notification. */
fun cancelBudgetSchedule(context: Context, date: LocalDate) {
    val workManager = WorkManager.getInstance(context)
    val expiryTimeMillis =
        date.plusDays(1L).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
    workManager.cancelUniqueWork(budgetExpiryWorkName(expiryTimeMillis))
    workManager.cancelUniqueWork(budgetExpiredNotificationWorkName(expiryTimeMillis))
    BUDGET_REMINDER_HOURS.forEach { hour ->
        val reminderTimeMillis =
            date.atTime(hour, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        workManager.cancelUniqueWork(budgetReminderWorkName(reminderTimeMillis))
    }
}

/** Hours at which the user is reminded on the last day of a budget. */
internal val BUDGET_REMINDER_HOURS = listOf(17, 21)

/** Name of the work that deactivates a budget at [timeMillis]. */
internal fun budgetExpiryWorkName(timeMillis: Long) = "Budget expiry $timeMillis"

/** Name of the work that tells the user at [timeMillis] that a budget has expired. */
internal fun budgetExpiredNotificationWorkName(timeMillis: Long) = "Budget expiry (expired) $timeMillis"

/** Name of the work that reminds the user at [timeMillis] that a budget is ending. */
internal fun budgetReminderWorkName(timeMillis: Long) = "Budget (will expired) $timeMillis"
