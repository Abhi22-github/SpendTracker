package com.roaa.expensetracker.redesign.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.roaa.expensetracker.database.relations.TransactionWithDetails
import com.roaa.expensetracker.model.TransactionClass
import com.roaa.expensetracker.redesign.AppModel
import com.roaa.expensetracker.redesign.EditCategory
import com.roaa.expensetracker.redesign.LocalNav
import com.roaa.expensetracker.redesign.data.AppData
import com.roaa.expensetracker.redesign.data.Bill
import com.roaa.expensetracker.redesign.data.Repeat
import com.roaa.expensetracker.redesign.data.TransactionExtra
import com.roaa.expensetracker.redesign.data.day
import com.roaa.expensetracker.redesign.data.isCounted
import com.roaa.expensetracker.redesign.data.isExpense
import com.roaa.expensetracker.redesign.data.title
import com.roaa.expensetracker.redesign.data.toDateTime
import com.roaa.expensetracker.redesign.data.toMillis
import com.roaa.expensetracker.redesign.logic.Period
import com.roaa.expensetracker.redesign.logic.nextDue
import com.roaa.expensetracker.redesign.system.saveReceipt
import com.roaa.expensetracker.redesign.ui.AccountSheet
import com.roaa.expensetracker.redesign.ui.Amount
import com.roaa.expensetracker.redesign.ui.AmountSheet
import com.roaa.expensetracker.redesign.ui.BigButton
import com.roaa.expensetracker.redesign.ui.ButtonKind
import com.roaa.expensetracker.redesign.ui.CategorySheet
import com.roaa.expensetracker.redesign.ui.ConfirmDialog
import com.roaa.expensetracker.redesign.ui.DateDialog
import com.roaa.expensetracker.redesign.ui.IconTile
import com.roaa.expensetracker.redesign.ui.PickSheet
import com.roaa.expensetracker.redesign.ui.RoundButton
import com.roaa.expensetracker.redesign.ui.RowGroup
import com.roaa.expensetracker.redesign.ui.SectionTitle
import com.roaa.expensetracker.redesign.ui.SettingRow
import com.roaa.expensetracker.redesign.ui.Sheet
import com.roaa.expensetracker.redesign.ui.SubScreen
import com.roaa.expensetracker.redesign.ui.SwitchRow
import com.roaa.expensetracker.redesign.ui.TextSheet
import com.roaa.expensetracker.redesign.ui.label
import com.roaa.expensetracker.redesign.ui.money
import com.roaa.expensetracker.redesign.ui.palette
import com.roaa.expensetracker.redesign.ui.withTime
import com.roaa.expensetracker.utilities.toLong
import java.time.LocalDate

private enum class Editing { Menu, Name, Amount, Category, Date, Account, Repeat, Receipt, Delete }

@Composable
fun TransactionScreen(data: AppData, model: AppModel, id: Long) {
    val nav = LocalNav.current
    val context = LocalContext.current
    val item = data.transactions.firstOrNull { it.transaction.id == id } ?: return
    val transaction = item.transaction
    val extra = data.transactionExtras[id] ?: TransactionExtra(id, null, null)
    val bill = data.bills.firstOrNull { it.id == extra.billId }
    val kind = if (item.isExpense) "expense" else "income"
    var editing by remember { mutableStateOf<Editing?>(null) }
    val update = { changed: TransactionClass -> model.launch { model.actions.update(changed) } }
    val photo = rememberLauncherForActivityResult(PickVisualMedia()) { uri ->
        if (uri != null) model.launch {
            val path = saveReceipt(context, uri)
            if (path == null) model.show("That photo could not be opened") else model.actions.save(extra.copy(receiptPath = path))
        }
    }

    SubScreen(kind.replaceFirstChar { it.uppercase() }, nav::back, spacing = 16.dp, actions = {
        RoundButton(Icons.Filled.Delete, "Delete") { editing = Editing.Delete }
        RoundButton(Icons.Filled.Edit, "Edit") { editing = Editing.Menu }
    }) {
        Column(Modifier.fillMaxWidth().padding(vertical = 16.dp), Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally) {
            IconTile(item.category.categoryIconNumber, 72.dp)
            Amount(money.format(transaction.amount, !item.isExpense), size = 56, color = if (item.isExpense) palette.text else palette.income)
            SectionTitle(item.title, size = 20)
        }
        RowGroup(listOf(
            { SettingRow(Icons.Outlined.Category, "Category", value = item.category.categoryName) { editing = Editing.Category } },
            { SettingRow(Icons.Outlined.DateRange, "Date", value = transaction.dateWithTime.toDateTime().withTime()) { editing = Editing.Date } },
            {
                SettingRow(Icons.Filled.CreditCard, if (item.isExpense) "Paid with" else "Paid into", value = item.BankAccount.bankName) {
                    editing = Editing.Account
                }
            },
        ))
        RowGroup(listOfNotNull(
            {
                val sub = if (bill == null) "Add it again every week or month" else "${Repeat.valueOf(bill.repeats).label}, in Bills"
                SwitchRow(Icons.Filled.Autorenew, "Repeat this", sub, bill != null) { on ->
                    if (on) editing = Editing.Repeat else if (bill != null) model.launch {
                        model.actions.delete(bill)
                        model.show("${bill.name} no longer repeats") { model.actions.save(bill) }
                    }
                }
            },
            if (!item.isExpense) null else ({
                SwitchRow(
                    Icons.Outlined.AccountBalanceWallet, "Leave out of budget", "For money you will get back", !transaction.includeInRespectiveBudget
                ) { update(transaction.copy(includeInRespectiveBudget = !it)) }
            }),
            {
                SettingRow(Icons.Filled.PhotoCamera, if (extra.receiptPath == null) "Add a receipt photo" else "Receipt photo") {
                    if (extra.receiptPath == null) photo.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly)) else editing = Editing.Receipt
                }
            },
        ))
    }

    val close = { editing = null }
    when (editing) {
        Editing.Menu -> Sheet("Edit $kind", close) {
            RowGroup(listOf(
                { SettingRow(null, "Name", value = item.title) { editing = Editing.Name } },
                { SettingRow(null, "Amount", value = money.format(transaction.amount)) { editing = Editing.Amount } },
            ))
        }
        Editing.Name -> TextSheet("Name", "What was it for?", transaction.note, item.category.categoryName, close) { update(transaction.copy(note = it)) }
        Editing.Amount -> AmountSheet("Amount", transaction.amount, close, button = "Save") { if (it != null) update(transaction.copy(amount = it)) }
        Editing.Category -> CategorySheet(data, transaction.type, item.category.categoryId, close, { nav.open(EditCategory(type = transaction.type)) }) {
            update(transaction.copy(categoryId = it.categoryId))
        }
        Editing.Date -> DateDialog(item.day, close, to = data.today) {
            val at = it.atTime(transaction.dateWithTime.toDateTime().toLocalTime())
            update(transaction.copy(dateWithTime = at.toMillis(), date = it.toLong()))
        }
        Editing.Account -> AccountSheet(data, transaction.bankAccountId, close, if (item.isExpense) "Paid with" else "Paid into") {
            update(transaction.copy(bankAccountId = it))
        }
        Editing.Repeat -> PickSheet("Repeat this", Repeat.entries.map { it to it.label }, null, close) { repeat ->
            model.launch {
                val billId = model.actions.save(item.toBill(repeat, data.today))
                model.actions.save(extra.copy(billId = billId))
                model.show("Added to Bills")
            }
        }
        Editing.Receipt -> Sheet("Receipt photo", close, bottom = {
            BigButton("Remove photo", Modifier.fillMaxWidth(), ButtonKind.Delete) {
                model.launch {
                    model.actions.save(extra.copy(receiptPath = null))
                    model.show("Photo removed") { model.actions.save(extra) }
                }
                close()
            }
        }) { AsyncImage(extra.receiptPath, "Receipt", Modifier.fillMaxWidth().heightIn(max = 480.dp).clip(RoundedCornerShape(20.dp))) }
        Editing.Delete -> {
            val period = Period.containing(item.day, data.settings.monthStartDay)
            val effect = if (!item.isCounted || data.budgetFor(period) == null) ""
            else " Your ${period.label(data.today)} budget goes back up by the same amount."
            val amount = money.format(transaction.amount)
            ConfirmDialog(
                Icons.Filled.Delete, "Delete this $kind?", "${item.title}, $amount.$effect", "Delete", "Keep it", true, {
                    model.launch {
                        model.actions.delete(transaction)
                        model.show("${item.title} deleted") { model.actions.restore(transaction, data.transactionExtras[id]) }
                    }
                    nav.home()
                }, close
            )
        }
        null -> Unit
    }
}

/** A bill that repeats this transaction, first due on the next date that is not in the past. */
private fun TransactionWithDetails.toBill(repeat: Repeat, today: LocalDate): Bill {
    val due = generateSequence(nextDue(day, repeat, day.dayOfMonth)) { nextDue(it, repeat, day.dayOfMonth) }.first { it >= today }
    return Bill(
        0, title, transaction.amount, transaction.type, repeat.name, due.toLong(), day.dayOfMonth,
        transaction.categoryId, transaction.bankAccountId, true
    )
}
