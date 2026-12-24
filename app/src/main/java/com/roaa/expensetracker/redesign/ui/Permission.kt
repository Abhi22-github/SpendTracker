package com.roaa.expensetracker.redesign.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import com.roaa.expensetracker.redesign.AppModel
import com.roaa.expensetracker.redesign.data.BILL_REMINDERS
import com.roaa.expensetracker.redesign.system.canNotify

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
