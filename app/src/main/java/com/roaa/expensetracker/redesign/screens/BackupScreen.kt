package com.roaa.expensetracker.redesign.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.CreateDocument
import androidx.activity.result.contract.ActivityResultContracts.OpenDocument
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Lock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.roaa.expensetracker.redesign.AppModel
import com.roaa.expensetracker.redesign.LocalNav
import com.roaa.expensetracker.redesign.data.AppData
import com.roaa.expensetracker.redesign.data.toDateTime
import com.roaa.expensetracker.redesign.system.Backup.Companion.MIN_PASSWORD
import com.roaa.expensetracker.redesign.system.RestoreResult
import com.roaa.expensetracker.redesign.ui.BigButton
import com.roaa.expensetracker.redesign.ui.Field
import com.roaa.expensetracker.redesign.ui.FlowerIcon
import com.roaa.expensetracker.redesign.ui.Panel
import com.roaa.expensetracker.redesign.ui.RowGroup
import com.roaa.expensetracker.redesign.ui.SettingRow
import com.roaa.expensetracker.redesign.ui.Sheet
import com.roaa.expensetracker.redesign.ui.SubScreen
import com.roaa.expensetracker.redesign.ui.Txt
import com.roaa.expensetracker.redesign.ui.palette
import com.roaa.expensetracker.redesign.ui.relative
import java.time.LocalDate

@Composable
fun BackupScreen(data: AppData, model: AppModel) {
    val nav = LocalNav.current
    val password by model.backupPassword.collectAsState()
    var isAskingPassword by remember { mutableStateOf(false) }
    var startsAfterPassword by remember { mutableStateOf(false) }
    var isBusy by remember { mutableStateOf(false) }
    // Android may close the app behind the file picker, and the password is only kept in memory
    var target by rememberSaveable { mutableStateOf<Uri?>(null) }
    val write = { uri: Uri ->
        target = null
        isBusy = true
        model.launch {
            val isDone = model.backup.write(uri, model.backupPassword.value)
            isBusy = false
            model.show(if (isDone) "Backup saved" else "The backup could not be saved there")
        }
    }
    val create = rememberLauncherForActivityResult(CreateDocument("application/octet-stream")) { uri ->
        if (uri != null && model.backupPassword.value.isNotEmpty()) write(uri)
        else if (uri != null) {
            target = uri
            startsAfterPassword = true
            isAskingPassword = true
        }
    }
    val save = { create.launch("expense-tracker-${LocalDate.now()}.backup") }
    val restore = rememberRestore(model) { nav.home() }

    SubScreen("Back up", nav::back, bottom = {
        BigButton(if (isBusy) "Backing up…" else "Back up now", Modifier.fillMaxWidth(), enabled = !isBusy) {
            if (password.isEmpty()) { startsAfterPassword = true; isAskingPassword = true } else save()
        }
    }) {
        Panel(radius = 32.dp, padding = 24.dp) {
            Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(4.dp), Alignment.CenterHorizontally) {
                FlowerIcon(Icons.Filled.Backup, 88.dp, 38.dp)
                val last = data.settings.lastBackup
                val title = if (last == 0L) "Your expenses are only on this phone" else "Last backed up ${last.toDateTime().toLocalDate().relative(data.today).lowercase()}"
                Txt(title, Modifier.padding(top = 12.dp).semantics { heading() }, 20, 700, align = TextAlign.Center)
                Txt(
                    "Save a backup file to Google Drive or another safe place, so you can get them back on a new phone.",
                    weight = 500, color = palette.muted, align = TextAlign.Center
                )
            }
        }
        RowGroup(listOf(
            {
                SettingRow(Icons.Filled.Lock, "Backup password", value = if (password.isEmpty()) "Not set" else "Set") {
                    startsAfterPassword = false; isAskingPassword = true
                }
            },
            { SettingRow(Icons.Filled.Download, "Restore a backup", onClick = restore) },
        ))
        Txt("Bank messages and receipt photos are never part of the backup.", Modifier.padding(horizontal = 4.dp), 14, 500, palette.muted)
    }
    if (isAskingPassword) NewPasswordSheet({ isAskingPassword = false }) {
        model.backupPassword.value = it
        val uri = target
        if (startsAfterPassword && uri != null) write(uri) else if (startsAfterPassword) save()
    }
}

@Composable
private fun NewPasswordSheet(onDismiss: () -> Unit, onDone: (String) -> Unit) {
    var first by remember { mutableStateOf("") }
    var second by remember { mutableStateOf("") }
    Sheet("Backup password", onDismiss, 16.dp, bottom = {
        BigButton("Use this password", Modifier.fillMaxWidth(), enabled = first.length >= MIN_PASSWORD && first == second) { onDone(first); onDismiss() }
    }) {
        Txt("The backup only opens with this password. Nobody can recover it, so write it down.", size = 14, weight = 500, color = palette.muted)
        PasswordField("Password", first, "At least $MIN_PASSWORD characters") { first = it }
        PasswordField("Type it again", second, "Same password", if (second.length >= first.length && second != first) "They do not match" else null) { second = it }
    }
}

@Composable
private fun PasswordField(label: String, value: String, placeholder: String, error: String? = null, onChange: (String) -> Unit) = Field(
    label, value, placeholder, error = error, keyboard = KeyboardOptions(keyboardType = KeyboardType.Password),
    transform = PasswordVisualTransformation(), onChange = onChange
)

/** Returns what opens the file picker, then asks for the password and replaces everything in the app. */
@Composable
fun rememberRestore(model: AppModel, onDone: () -> Unit): () -> Unit {
    var file by remember { mutableStateOf<Uri?>(null) }
    val open = rememberLauncherForActivityResult(OpenDocument()) { file = it }
    file?.let { uri ->
        var password by remember(uri) { mutableStateOf("") }
        var problem by remember(uri) { mutableStateOf<String?>(null) }
        var isBusy by remember(uri) { mutableStateOf(false) }
        Sheet("Restore a backup", { if (!isBusy) file = null }, 16.dp, bottom = {
            BigButton(if (isBusy) "Restoring…" else "Replace and restore", Modifier.fillMaxWidth(), enabled = !isBusy && password.isNotEmpty()) {
                isBusy = true
                model.launch {
                    val result = model.backup.restore(uri, password)
                    isBusy = false
                    problem = when (result) {
                        RestoreResult.DONE -> null
                        RestoreResult.WRONG_PASSWORD -> "That password does not open this backup"
                        RestoreResult.NEWER_VERSION -> "This backup needs a newer version of the app"
                        RestoreResult.NOT_A_BACKUP -> "This file is not a backup, or it is damaged"
                    }
                    if (result == RestoreResult.DONE) {
                        file = null
                        model.show("Backup restored")
                        onDone()
                    }
                }
            }
        }) {
            Txt("This replaces everything that is in the app now.", size = 14, weight = 500, color = palette.muted)
            PasswordField("Backup password", password, "The one you chose", problem) { password = it; problem = null }
        }
    }
    return { open.launch(arrayOf("*/*")) }
}
