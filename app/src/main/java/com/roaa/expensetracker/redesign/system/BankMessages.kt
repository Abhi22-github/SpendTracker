package com.roaa.expensetracker.redesign.system

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Telephony
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.roaa.expensetracker.redesign.data.AppActions
import com.roaa.expensetracker.redesign.data.AppDataSource
import com.roaa.expensetracker.redesign.logic.findPayment
import com.roaa.expensetracker.redesign.logic.isBankSender
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.Instant
import javax.inject.Inject

fun canReadMessages(context: Context) =
    ContextCompat.checkSelfPermission(context, Manifest.permission.RECEIVE_SMS) == PackageManager.PERMISSION_GRANTED

private fun BroadcastReceiver.inBackground(work: suspend () -> Unit) {
    val done = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
        try {
            work()
        } finally {
            done.finish()
        }
    }
}

/** Looks at new messages only, on this phone, and keeps nothing but the payments it finds. */
@AndroidEntryPoint
class BankMessageReceiver : BroadcastReceiver() {
    @Inject lateinit var source: AppDataSource
    @Inject lateinit var actions: AppActions
    @Inject lateinit var notifier: Notifier

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        // A long message arrives in several parts
        val parts = Telephony.Sms.Intents.getMessagesFromIntent(intent)?.filterNotNull().orEmpty()
        val sender = parts.firstOrNull()?.displayOriginatingAddress ?: return
        if (!isBankSender(sender)) return
        val text = parts.joinToString("") { it.displayMessageBody.orEmpty() }
        inBackground { read(text) }
    }

    private suspend fun read(text: String) {
        val data = source.data.first()
        if (!data.settings.readMessages) return
        val currency = data.settings.currency
        val payment = findPayment(text, currency.currencyCode, currency.currencySymbol) ?: return
        val pending = actions.addFound(payment, text, Instant.now(), data) ?: return
        notifier.newExpense(pending, data)
    }
}

/** Add and Skip on the notification of a found expense. They work without opening the app. */
@AndroidEntryPoint
class PendingActionReceiver : BroadcastReceiver() {
    @Inject lateinit var source: AppDataSource
    @Inject lateinit var actions: AppActions
    @Inject lateinit var notifier: Notifier

    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getLongExtra(PENDING, 0)
        NotificationManagerCompat.from(context).cancel(Notifier.pendingId(id))
        inBackground {
            if (intent.action == SKIP) actions.skipPending(id) else add(id, intent.getLongExtra(ACCOUNT, 0))
        }
    }

    private suspend fun add(id: Long, accountId: Long) {
        val before = source.data.first()
        val pending = before.pending.firstOrNull { it.id == id } ?: return
        if (before.account(accountId) == null) return
        val added = actions.addPending(pending, accountId) ?: return
        notifier.warnAboutLimits(before, source.data.first { data -> data.transactions.any { it.transaction.id == added } })
    }

    companion object {
        const val ADD = "com.roaa.expensetracker.PENDING_ADD"
        const val SKIP = "com.roaa.expensetracker.PENDING_SKIP"
        const val PENDING = "pending"
        const val ACCOUNT = "account"
    }
}
