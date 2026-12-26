package com.roaa.expensetracker.redesign.screens

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import com.roaa.expensetracker.BuildConfig
import com.roaa.expensetracker.composable.ThemeMode
import com.roaa.expensetracker.model.uiDataModels.CurrencyClass
import com.roaa.expensetracker.redesign.Accounts
import com.roaa.expensetracker.redesign.AppModel
import com.roaa.expensetracker.redesign.Backup
import com.roaa.expensetracker.redesign.Bills
import com.roaa.expensetracker.redesign.Categories
import com.roaa.expensetracker.redesign.CreatePin
import com.roaa.expensetracker.redesign.Goals
import com.roaa.expensetracker.redesign.LocalNav
import com.roaa.expensetracker.redesign.PermMessages
import com.roaa.expensetracker.redesign.data.AppData
import com.roaa.expensetracker.redesign.data.READ_BANK_MESSAGES
import com.roaa.expensetracker.redesign.data.SUGGEST_CATEGORY
import com.roaa.expensetracker.redesign.data.day
import com.roaa.expensetracker.redesign.data.toDateTime
import com.roaa.expensetracker.redesign.system.REMIND_DAYS_BEFORE
import com.roaa.expensetracker.redesign.system.canReadMessages
import com.roaa.expensetracker.redesign.system.shareCsv
import com.roaa.expensetracker.redesign.ui.BigButton
import com.roaa.expensetracker.redesign.ui.ChoiceRow
import com.roaa.expensetracker.redesign.ui.Field
import com.roaa.expensetracker.redesign.ui.FieldLabel
import com.roaa.expensetracker.redesign.ui.Lucide
import com.roaa.expensetracker.redesign.ui.RadioRow
import com.roaa.expensetracker.redesign.ui.RowGroup
import com.roaa.expensetracker.redesign.ui.Section
import com.roaa.expensetracker.redesign.ui.Segments
import com.roaa.expensetracker.redesign.ui.SettingRow
import com.roaa.expensetracker.redesign.ui.Sheet
import com.roaa.expensetracker.redesign.ui.SubScreen
import com.roaa.expensetracker.redesign.ui.SwitchRow
import com.roaa.expensetracker.redesign.ui.Txt
import com.roaa.expensetracker.redesign.ui.card
import com.roaa.expensetracker.redesign.ui.closeSheet
import com.roaa.expensetracker.redesign.ui.dayMonth
import com.roaa.expensetracker.redesign.ui.label
import com.roaa.expensetracker.redesign.ui.palette
import com.roaa.expensetracker.redesign.ui.rememberReminderSwitch
import com.roaa.expensetracker.utilities.getCountryCurrencyList
import com.roaa.expensetracker.utilities.preferenceManger.THEME_MODE

private enum class SettingsSheet { Currency, Export, Share }

@Composable
fun SettingsScreen(data: AppData, model: AppModel) {
    val nav = LocalNav.current
    val context = LocalContext.current
    val theme by model.themeMode.collectAsState()
    val isLockOn by model.lock.isOn.collectAsState()
    val setReminders = rememberReminderSwitch(model)
    var sheet by remember { mutableStateOf<SettingsSheet?>(null) }
    SubScreen("Settings", nav::back) {
        Section("Appearance") {
            val modes = listOf(ThemeMode.LIGHT to "Light", ThemeMode.NIGHT to "Dark", ThemeMode.SYSTEM to "System")
            val selected = modes.firstOrNull { it.first.toString() == theme }?.first ?: ThemeMode.SYSTEM
            Segments(modes, selected, Modifier.fillMaxWidth()) { model.set(THEME_MODE, it.toString()) }
        }
        Section("Money") {
            RowGroup(listOf(
                { SettingRow(Lucide.Bank, "Accounts", value = "${data.accounts.size}") { nav.open(Accounts) } },
                { SettingRow(Lucide.Shapes, "Categories", value = "${data.categories.size}") { nav.open(Categories) } },
                { SettingRow(Lucide.Repeat, "Bills", value = "${data.bills.size}") { nav.open(Bills) } },
                { SettingRow(Lucide.Flag, "Goals", value = "${data.goals.size}") { nav.open(Goals) } },
                {
                    SettingRow(Lucide.Wallet, "Currency", value = data.settings.currency.label) { sheet = SettingsSheet.Currency }
                },
            ))
        }
        Section("Helpers") {
            RowGroup(listOf(
                {
                    SwitchRow(Lucide.Message, "Read bank messages", "You approve each one", data.settings.readMessages && canReadMessages(context)) {
                        if (it) nav.open(PermMessages) else model.set(READ_BANK_MESSAGES, false)
                    }
                },
                {
                    SwitchRow(
                        Lucide.Bell, "Bill reminders", "$REMIND_DAYS_BEFORE days before", data.settings.billReminders, onChange = setReminders
                    )
                },
                {
                    SwitchRow(Lucide.Sparkles, "Suggest a category", "From your note, on this phone", data.settings.suggestCategory) {
                        model.set(SUGGEST_CATEGORY, it)
                    }
                },
            ))
        }
        Section("Safety") {
            RowGroup(listOfNotNull(
                { SwitchRow(Lucide.Lock, "Lock with fingerprint", null, isLockOn) { if (it) nav.open(CreatePin()) else model.lock.turnOff() } },
                if (!isLockOn) null else ({ SettingRow(Lucide.Backspace, "Change PIN") { nav.open(CreatePin(isChange = true)) } }),
                {
                    val last = data.settings.lastBackup
                    SettingRow(Lucide.CloudUpload, "Back up", value = if (last > 0) last.toDateTime().toLocalDate().dayMonth else "Never") { nav.open(Backup) }
                },
                { SettingRow(Lucide.Download, "Export to a spreadsheet", value = "CSV") { sheet = SettingsSheet.Export } },
            ))
        }
        Section("About") {
            RowGroup(listOf(
                { SettingRow(Lucide.Message, "Send feedback") { sendFeedback(context, model) } },
                { SettingRow(Lucide.Star, "Share or rate the app") { sheet = SettingsSheet.Share } },
            ))
        }
        Txt("Version ${BuildConfig.VERSION_NAME}", Modifier.fillMaxWidth(), 12, 500, palette.muted, TextAlign.Center)
    }
    val close = { sheet = null }
    when (sheet) {
        SettingsSheet.Currency -> CurrencySheet(data.settings.currency, close, model::setCurrency)
        SettingsSheet.Export -> ExportSheet(data, model, close)
        SettingsSheet.Share -> Sheet("Share or rate the app", close) {
            RowGroup(listOf(
                { SettingRow(null, "Share with a friend") { close(); shareApp(context) } },
                { SettingRow(null, "Rate on Google Play") { close(); rateApp(context, model) } },
            ))
        }
        null -> Unit
    }
}

private fun sendFeedback(context: Context, model: AppModel) = context.tryOpen(
    Intent(Intent.ACTION_SENDTO, "mailto:".toUri()).putExtra(Intent.EXTRA_EMAIL, arrayOf("roaatech22@gmail.com"))
        .putExtra(Intent.EXTRA_SUBJECT, "Feedback for Expense Tracker App")
) { model.show("No email app found") }

private fun shareApp(context: Context) = context.startActivity(
    Intent.createChooser(
        Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(
            Intent.EXTRA_TEXT, "Hey! Try this Expense Tracker app: https://play.google.com/store/apps/details?id=${context.packageName}"
        ), null
    )
)

private fun rateApp(context: Context, model: AppModel) =
    context.tryOpen(Intent(Intent.ACTION_VIEW, "market://details?id=${context.packageName}".toUri())) { model.show("Google Play is not on this phone") }

private fun Context.tryOpen(intent: Intent, onMissing: () -> Unit) = try {
    startActivity(intent)
} catch (_: ActivityNotFoundException) {
    onMissing()
}

/** Indian rupee (₹) */
val CurrencyClass.label: String
    get() = currencyDisplayName.lowercase().replaceFirstChar { it.uppercase() }.let { if (currencySymbol == currencyCode) it else "$it ($currencySymbol)" }

@Composable
fun CurrencySheet(current: CurrencyClass, onDismiss: () -> Unit, onPick: (CurrencyClass) -> Unit) {
    val all = remember {
        getCountryCurrencyList().filter { it.currencyCode != "N/A" }.sortedWith(compareBy({ it.countryName != current.countryName }, { it.countryName }))
    }
    var search by remember { mutableStateOf("") }
    var chosen by remember { mutableStateOf(current) }
    Sheet("Choose currency", onDismiss, scrolls = false, bottom = {
        val close = closeSheet
        BigButton("Use ${chosen.currencyDisplayName.lowercase().replaceFirstChar { it.uppercase() }}", Modifier.fillMaxWidth()) { onPick(chosen); close() }
    }) {
        Field("Search", search, "Country or code", showLabel = false) { search = it }
        val text = search.trim()
        val shown = all.filter {
            it.countryName.contains(text, true) || it.currencyCode.contains(text, true) || it.currencyDisplayName.contains(text, true)
        }
        if (shown.isEmpty()) Txt("No currency for “$text”", weight = 500, color = palette.muted)
        LazyColumn(Modifier.weight(1f, fill = false).heightIn(max = 340.dp).card()) {
            items(shown, key = { it.countryName }) {
                val sign = if (it.currencySymbol == it.currencyCode) it.currencyCode else "${it.currencySymbol} ${it.currencyCode}"
                RadioRow(it.countryName, null, it.countryName == chosen.countryName, { Text(it.flag, fontSize = 20.sp) }, sign) { chosen = it }
            }
        }
    }
}

private enum class ExportMonths { Month, Year, Everything }
private enum class ExportPick { Categories, Accounts }

@Composable
private fun ExportSheet(data: AppData, model: AppModel, onClose: () -> Unit) {
    val context = LocalContext.current
    var months by remember { mutableStateOf(ExportMonths.Month) }
    // Empty means all of them
    var categories by remember { mutableStateOf(emptySet<Long>()) }
    var accounts by remember { mutableStateOf(emptySet<Long>()) }
    var picking by remember { mutableStateOf<ExportPick?>(null) }
    val list = data.transactions.filter {
        val isInRange = when (months) {
            ExportMonths.Month -> it.day in data.period
            ExportMonths.Year -> it.day.year == data.today.year
            ExportMonths.Everything -> true
        }
        isInRange && (categories.isEmpty() || it.transaction.categoryId in categories) && (accounts.isEmpty() || it.transaction.bankAccountId in accounts)
    }
    Sheet("Export to a spreadsheet", onClose, "Makes a CSV file that opens in Excel or Google Sheets.", bottom = {
        val count = if (list.size == 1) "1 transaction" else "${list.size} transactions"
        BigButton(if (list.isEmpty()) "Nothing to export" else "Export $count", Modifier.fillMaxWidth(), enabled = list.isNotEmpty()) {
            model.launch { shareCsv(context, list) }
            onClose()
        }
    }) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            FieldLabel("Which months")
            ChoiceRow(
                listOf(ExportMonths.Month to data.period.label(data.today), ExportMonths.Year to "This year", ExportMonths.Everything to "Everything"), months
            ) { months = it }
        }
        RowGroup(listOf(
            {
                val value = if (categories.isEmpty()) "All ${data.categories.size}" else "${categories.size} chosen"
                SettingRow(Lucide.Shapes, "Categories", value = value) { picking = ExportPick.Categories }
            },
            {
                val value = if (accounts.isEmpty()) "All ${data.accounts.size}" else "${accounts.size} chosen"
                SettingRow(Lucide.Bank, "Accounts", value = value) { picking = ExportPick.Accounts }
            },
        ))
    }
    when (picking) {
        ExportPick.Categories -> MultiSheet("Categories", data.categories.map { it.categoryId to it.categoryName }, categories, { picking = null }) { categories = it }
        ExportPick.Accounts -> MultiSheet("Accounts", data.accounts.map { it.bankAccountId to it.bankName }, accounts, { picking = null }) { accounts = it }
        null -> Unit
    }
}

/** Sheet with switches. Choosing none or all is the same. */
@Composable
private fun MultiSheet(title: String, options: List<Pair<Long, String>>, chosen: Set<Long>, onClose: () -> Unit, onChange: (Set<Long>) -> Unit) {
    val now = chosen.ifEmpty { options.map { it.first }.toSet() }
    Sheet(title, onClose, bottom = { BigButton("Done", Modifier.fillMaxWidth(), onClick = onClose) }) {
        RowGroup(options.map { (id, name) ->
            {
                SwitchRow(null, name, null, id in now) { on ->
                    val next = if (on) now + id else now - id
                    if (next.isNotEmpty()) onChange(if (next.size == options.size) emptySet() else next)
                }
            }
        })
    }
}
