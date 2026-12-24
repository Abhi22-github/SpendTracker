package com.roaa.expensetracker.redesign.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import com.roaa.expensetracker.redesign.AppModel
import com.roaa.expensetracker.redesign.data.BILL_REMINDERS
import com.roaa.expensetracker.redesign.data.READ_BANK_MESSAGES
import com.roaa.expensetracker.redesign.system.canNotify
import com.roaa.expensetracker.redesign.system.canReadMessages

/** Turns bill reminders on or off. The first time it asks for permission, and stays off when that is refused. */
@Composable
fun rememberReminderSwitch(model: AppModel): (Boolean) -> Unit {
    val context = LocalContext.current
    val ask = rememberLauncherForActivityResult(RequestPermission()) {
        model.set(BILL_REMINDERS, it)
        if (!it) model.show("Allow notifications in the phone settings to get reminders")
    }
    return { on ->
        if (on && !canNotify(context) && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) ask.launch(Manifest.permission.POST_NOTIFICATIONS)
        else model.set(BILL_REMINDERS, on)
    }
}

/** Asks for the message permission and, for the Add and Skip buttons, for notifications. */
@Composable
fun rememberMessagePermission(model: AppModel, onDone: () -> Unit): () -> Unit {
    val context = LocalContext.current
    val finish = {
        val isAllowed = canReadMessages(context)
        model.set(READ_BANK_MESSAGES, isAllowed)
        if (!isAllowed) model.show("Allow SMS in the phone settings to find expenses")
        onDone()
    }
    val ask = rememberLauncherForActivityResult(RequestMultiplePermissions()) { finish() }
    return {
        val missing = listOfNotNull(
            Manifest.permission.RECEIVE_SMS.takeIf { !canReadMessages(context) },
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !canNotify(context)) Manifest.permission.POST_NOTIFICATIONS else null
        )
        if (missing.isEmpty()) finish() else ask.launch(missing.toTypedArray())
    }
}
