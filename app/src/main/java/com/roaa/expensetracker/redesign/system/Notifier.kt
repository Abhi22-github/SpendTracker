package com.roaa.expensetracker.redesign.system

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.roaa.expensetracker.R
import com.roaa.expensetracker.activity.ComposeMainActivity
import com.roaa.expensetracker.redesign.data.AppActions
import com.roaa.expensetracker.redesign.data.AppData
import com.roaa.expensetracker.redesign.data.Bill
import com.roaa.expensetracker.redesign.data.PendingExpense
import com.roaa.expensetracker.redesign.data.due
import com.roaa.expensetracker.redesign.logic.BudgetStatus
import com.roaa.expensetracker.redesign.logic.MONEY_RECEIVED
import com.roaa.expensetracker.redesign.logic.Period
import com.roaa.expensetracker.redesign.money
import com.roaa.expensetracker.redesign.ui.dayMonthLong
import com.roaa.expensetracker.redesign.ui.monthName
import dagger.hilt.android.AndroidEntryPoint
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.math.RoundingMode
import javax.inject.Inject

private enum class Channel(val id: String, val title: String, val importance: Int) {
    EXPENSES("bank_messages", "New expenses", NotificationManager.IMPORTANCE_DEFAULT),
    BILLS("bills", "Bills", NotificationManager.IMPORTANCE_DEFAULT),
    LIMITS("limits", "Limits", NotificationManager.IMPORTANCE_DEFAULT),
    SUMMARY("monthly_summary", "Monthly summary", NotificationManager.IMPORTANCE_LOW),
}

fun canNotify(context: Context) = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

class Notifier @Inject constructor(@ApplicationContext private val context: Context, private val lock: AppLock) {

    /** Add saves it right away when the account is certain. Otherwise it opens the app to choose one. */
    fun newExpense(pending: PendingExpense, data: AppData) {
        val id = pendingId(pending.id)
        val category = data.category(pending.categoryId)?.categoryName.orEmpty()
        val isIncome = data.isIncome(pending)
        val amount = data.money.format(pending.amount)
        val title = if (!isIncome) "$amount at ${pending.shop}" else if (pending.shop == MONEY_RECEIVED) "$amount received" else "$amount from ${pending.shop}"
        post(
            Channel.EXPENSES, id, title, if (isIncome) "Add it as income to $category?" else "Add it to $category?", SCREEN_REVIEW
        ) {
            val account = data.accountsFor(pending).singleOrNull()
            addAction(0, "Add", if (account != null) pendingAction(PendingActionReceiver.ADD, pending, account) else open(id, SCREEN_REVIEW))
            addAction(0, "Change", open(id + CHANGE_OFFSET, "$SCREEN_REVIEW:${pending.id}"))
            addAction(0, "Skip", pendingAction(PendingActionReceiver.SKIP, pending, 0))
        }
    }

    /** Takes the notification away once the expense was added or skipped inside the app. */
    fun closeExpense(id: Long) = NotificationManagerCompat.from(context).cancel(pendingId(id))

    fun billDue(bill: Bill, data: AppData) {
        val id = BILL_IDS + bill.id.toInt()
        val from = data.account(bill.bankAccountId)?.let { " from ${it.bankName}" }.orEmpty()
        post(Channel.BILLS, id, "${bill.name} is due on ${bill.due.dayMonthLong}", data.money.format(bill.amount) + from, SCREEN_BILLS) {
            addAction(0, "Mark as paid", action(BillActionReceiver.PAID, bill, id))
            addAction(0, "Remind me later", action(BillActionReceiver.LATER, bill, id))
        }
    }

    fun monthlySummary(period: Period) = post(
        Channel.SUMMARY, SUMMARY_ID, "Your ${period.month.monthName} summary is ready", "See where your money went", SCREEN_INSIGHTS
    )

    /** Warns about every limit that was not close in [before] and is in [after]. */
    fun warnAboutLimits(before: AppData, after: AppData) {
        val alertAt = after.budgetFor(after.period)?.alertPercent ?: return
        if (alertAt == 0) return
        val crossed = { old: BudgetStatus, new: BudgetStatus -> old.spentShare * PERCENT < alertAt && new.spentShare * PERCENT >= alertAt }
        val status = after.status()
        if (crossed(before.status(), status)) warn("Your budget", status, after, LIMIT_IDS)
        after.categories.forEach {
            val now = after.categoryStatus(it.categoryId)
            if (now.budget != null && crossed(before.categoryStatus(it.categoryId), now)) {
                warn(it.categoryName, now, after, LIMIT_IDS + it.categoryId.toInt())
            }
        }
    }

    private fun warn(name: String, status: BudgetStatus, data: AppData, id: Int) = post(
        Channel.LIMITS, id,
        if (status.isOver) "$name is over its limit"
        else "$name is at ${(status.spentShare * PERCENT).toBigDecimal().setScale(0, RoundingMode.DOWN)}% of its limit",
        if (status.isOver) "${data.money.format(status.over)} over"
        else "${data.money.format(status.left)} left until ${status.period.end.dayMonthLong}",
        SCREEN_BUDGET
    )

    // canNotify checks the permission
    @SuppressLint("MissingPermission")
    private fun post(
        channel: Channel, id: Int, title: String, text: String, screen: String, more: NotificationCompat.Builder.() -> Unit = {}
    ) {
        if (!canNotify(context)) return
        val manager = NotificationManagerCompat.from(context)
        manager.createNotificationChannel(NotificationChannel(channel.id, channel.title, channel.importance))
        val hidden = NotificationCompat.Builder(context, channel.id).setSmallIcon(R.drawable.notification_icon)
            .setContentTitle("Expense Tracker").setContentText(channel.title).build()
        val builder = NotificationCompat.Builder(context, channel.id).setSmallIcon(R.drawable.notification_icon)
            .setContentTitle(title).setContentText(text).setAutoCancel(true)
            .setContentIntent(open(id, screen))
            // Amounts stay off the lock screen while the app is locked too
            .setVisibility(if (lock.isOn.value) NotificationCompat.VISIBILITY_PRIVATE else NotificationCompat.VISIBILITY_PUBLIC)
            .setPublicVersion(hidden)
        manager.notify(id, builder.apply(more).build())
    }

    private fun open(requestCode: Int, screen: String) = PendingIntent.getActivity(
        context, requestCode, Intent(context, ComposeMainActivity::class.java).putExtra(EXTRA_SCREEN, screen)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP), FLAGS
    )

    private fun pendingAction(name: String, pending: PendingExpense, accountId: Long) = PendingIntent.getBroadcast(
        context, pendingId(pending.id), Intent(context, PendingActionReceiver::class.java).setAction(name)
            .putExtra(PendingActionReceiver.PENDING, pending.id).putExtra(PendingActionReceiver.ACCOUNT, accountId), FLAGS
    )

    private fun action(name: String, bill: Bill, notificationId: Int) = PendingIntent.getBroadcast(
        context, notificationId, Intent(context, BillActionReceiver::class.java).setAction(name)
            .putExtra(BillActionReceiver.BILL, bill.id).putExtra(BillActionReceiver.DUE, bill.nextDue)
            .putExtra(BillActionReceiver.NOTIFICATION, notificationId), FLAGS
    )

    companion object {
        const val EXTRA_SCREEN = "screen"
        const val SCREEN_BILLS = "bills"
        const val SCREEN_BUDGET = "budget"
        const val SCREEN_INSIGHTS = "insights"
        /** Followed by ":id" to change the category of that expense. */
        const val SCREEN_REVIEW = "review"
        private const val EXPENSE_IDS = 1_000_000
        private const val CHANGE_OFFSET = 1_000_000_000
        fun pendingId(id: Long) = EXPENSE_IDS + id.toInt()
        private const val SUMMARY_ID = 100
        private const val BILL_IDS = 10_000
        private const val LIMIT_IDS = 20_000
        private const val PERCENT = 100
        private const val FLAGS = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    }
}

/** Buttons on a bill reminder. They work without opening the app. */
@AndroidEntryPoint
class BillActionReceiver : BroadcastReceiver() {
    @Inject lateinit var actions: AppActions

    override fun onReceive(context: Context, intent: Intent) {
        NotificationManagerCompat.from(context).cancel(intent.getIntExtra(NOTIFICATION, 0))
        // The daily check reminds again tomorrow, so there is nothing to do for LATER
        if (intent.action != PAID) return
        val done = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                actions.markPaid(intent.getLongExtra(BILL, 0), intent.getLongExtra(DUE, 0))
            } finally {
                done.finish()
            }
        }
    }

    companion object {
        const val PAID = "com.roaa.expensetracker.BILL_PAID"
        const val LATER = "com.roaa.expensetracker.BILL_LATER"
        const val BILL = "bill"
        const val DUE = "due"
        const val NOTIFICATION = "notification"
    }
}
