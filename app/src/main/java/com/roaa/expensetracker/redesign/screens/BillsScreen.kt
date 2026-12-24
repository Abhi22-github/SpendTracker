package com.roaa.expensetracker.redesign.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material3.Icon
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.roaa.expensetracker.redesign.AppModel
import com.roaa.expensetracker.redesign.LocalNav
import com.roaa.expensetracker.redesign.data.AppData
import com.roaa.expensetracker.redesign.data.Bill
import com.roaa.expensetracker.redesign.data.Repeat
import com.roaa.expensetracker.redesign.data.due
import com.roaa.expensetracker.redesign.data.repeat
import com.roaa.expensetracker.redesign.logic.Money
import com.roaa.expensetracker.redesign.system.REMIND_DAYS_BEFORE
import com.roaa.expensetracker.redesign.ui.AccountSheet
import com.roaa.expensetracker.redesign.ui.Amount
import com.roaa.expensetracker.redesign.ui.AmountField
import com.roaa.expensetracker.redesign.ui.BigButton
import com.roaa.expensetracker.redesign.ui.ButtonKind
import com.roaa.expensetracker.redesign.ui.CategorySheet
import com.roaa.expensetracker.redesign.ui.ChoiceRow
import com.roaa.expensetracker.redesign.ui.DateDialog
import com.roaa.expensetracker.redesign.ui.DiscardDialog
import com.roaa.expensetracker.redesign.ui.EmptyState
import com.roaa.expensetracker.redesign.ui.Field
import com.roaa.expensetracker.redesign.ui.FloatingButton
import com.roaa.expensetracker.redesign.ui.IconTile
import com.roaa.expensetracker.redesign.ui.MAX_TEXT
import com.roaa.expensetracker.redesign.ui.Panel
import com.roaa.expensetracker.redesign.ui.RowGroup
import com.roaa.expensetracker.redesign.ui.SectionTitle
import com.roaa.expensetracker.redesign.ui.Segments
import com.roaa.expensetracker.redesign.ui.SettingRow
import com.roaa.expensetracker.redesign.ui.Sheet
import com.roaa.expensetracker.redesign.ui.SubScreen
import com.roaa.expensetracker.redesign.ui.SwitchRow
import com.roaa.expensetracker.redesign.ui.Txt
import com.roaa.expensetracker.redesign.ui.countdown
import com.roaa.expensetracker.redesign.ui.dayMonthLong
import com.roaa.expensetracker.redesign.ui.label
import com.roaa.expensetracker.redesign.ui.money
import com.roaa.expensetracker.redesign.ui.palette
import com.roaa.expensetracker.redesign.ui.rememberReminderSwitch
import com.roaa.expensetracker.utilities.Constants.EXPENSE
import com.roaa.expensetracker.utilities.Constants.INCOME
import com.roaa.expensetracker.utilities.toLong
import java.math.BigDecimal

@Composable
fun BillsScreen(data: AppData, model: AppModel) {
    val nav = LocalNav.current
    var editing by remember { mutableStateOf<Bill?>(null) }
    var isAdding by remember { mutableStateOf(false) }
    val setReminders = rememberReminderSwitch(model)
    val money = money
    SubScreen("Bills", nav::back, spacing = 16.dp, floating = { FloatingButton("Add bill") { isAdding = true } }) {
        if (data.bills.isEmpty()) EmptyState(
            Icons.Filled.Autorenew, "No bills yet", "Add rent, EMIs and subscriptions once. The app reminds you before each one is due.",
            modifier = Modifier.padding(vertical = 48.dp)
        ) else {
            Summary(data)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionTitle("Coming up", Modifier.padding(start = 4.dp), 12, palette.muted)
                RowGroup(data.bills.map { bill ->
                    {
                        // A paid bill comes back with a new date, which needs a fresh swipe state
                        key(bill.id, bill.nextDue) { BillRow(data, bill, { model.launch { markPaid(model, bill, money) } }) { editing = bill } }
                    }
                })
                Txt("Swipe a bill to mark it paid.", Modifier.padding(start = 4.dp), 12, color = palette.muted)
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionTitle("Reminders", Modifier.padding(start = 4.dp), 12, palette.muted)
            RowGroup(listOf {
                SwitchRow(
                    Icons.Filled.Notifications, "Remind me before a bill", "$REMIND_DAYS_BEFORE days before, at 9:00 AM",
                    data.settings.billReminders, onChange = setReminders
                )
            })
        }
    }
    if (isAdding) BillSheet(data, model, null) { isAdding = false }
    editing?.let { bill -> BillSheet(data, model, bill) { editing = null } }
}

private suspend fun markPaid(model: AppModel, bill: Bill, money: Money) {
    val id = model.actions.markPaid(bill.id, bill.nextDue) ?: return
    model.show("${bill.name}, ${money.format(bill.amount)} saved") {
        model.actions.deleteById(id)
        model.actions.save(bill)
    }
}

@Composable
private fun Summary(data: AppData) = Panel(color = palette.soft, padding = 20.dp) {
    val period = data.billsPeriod
    val due = data.dueIn(period, EXPENSE)
    val income = data.dueIn(period, INCOME)
    val color = palette.onSoft
    Txt("Bills due in ${period.label(data.today)}", size = 12, color = color)
    Amount(money.format(due), size = 28, color = color)
    if (income.signum() > 0) {
        val name = data.bills.filter { it.type == INCOME }.singleOrNull()?.name?.lowercase() ?: "regular income"
        val left = income - due
        Txt(
            if (left.signum() >= 0) "Your $name covers these with ${money.format(left)} left over"
            else "${money.format(left.negate())} more than your $name", size = 14, color = color
        )
    }
}

@Composable
private fun BillRow(data: AppData, bill: Bill, onPaid: () -> Unit, onClick: () -> Unit) {
    val state = rememberSwipeToDismissBoxState()
    LaunchedEffect(state.settledValue) { if (state.settledValue != SwipeToDismissBoxValue.Settled) onPaid() }
    SwipeToDismissBox(state, backgroundContent = {
        val fromStart = state.dismissDirection == SwipeToDismissBoxValue.StartToEnd
        Row(
            Modifier.fillMaxSize().background(palette.soft).padding(horizontal = 16.dp),
            Arrangement.spacedBy(8.dp, if (fromStart) Alignment.Start else Alignment.End), Alignment.CenterVertically
        ) {
            Icon(Icons.Filled.Check, null, Modifier.size(24.dp), palette.onSoft)
            Txt("Paid", weight = 700, color = palette.onSoft)
        }
    }) {
        Row(
            Modifier.fillMaxWidth().background(palette.card).clickable(onClick = onClick)
                .semantics { customActions = listOf(CustomAccessibilityAction("Mark as paid") { onPaid(); true }) }
                .heightIn(min = 68.dp).padding(horizontal = 16.dp, vertical = 8.dp),
            Arrangement.spacedBy(12.dp), Alignment.CenterVertically
        ) {
            IconTile(data.category(bill.categoryId)?.categoryIconNumber ?: 0, 40.dp, icon = 24.dp, shape = CircleShape, color = palette.iconCircle)
            Column(Modifier.weight(1f)) {
                Txt(bill.name, maxLines = 1)
                Txt(bill.due.countdown(data.today), size = 12, color = if (bill.due < data.today) palette.close else palette.muted)
            }
            val isIncome = bill.type == INCOME
            Amount(money.format(bill.amount, isIncome), color = if (isIncome) palette.income else palette.text)
        }
    }
}

private enum class BillPick { Due, Category, Account }

@Composable
private fun BillSheet(data: AppData, model: AppModel, old: Bill?, onClose: () -> Unit) {
    val start = remember {
        old ?: Bill(
            0, "", BigDecimal.ZERO, EXPENSE, Repeat.MONTHLY.name, data.today.plusDays(1).toLong(), data.today.plusDays(1).dayOfMonth,
            0, (data.account(data.settings.lastAccountId) ?: data.accounts.first()).bankAccountId, true
        )
    }
    var bill by remember { mutableStateOf(start) }
    var picking by remember { mutableStateOf<BillPick?>(null) }
    var isAsking by remember { mutableStateOf(false) }
    // The sheet slides away before it reports that, so staying needs a new one
    var round by remember { mutableIntStateOf(0) }
    val category = data.category(bill.categoryId)?.takeIf { it.categoryType == bill.type }
        ?: data.categories.firstOrNull { it.categoryType == bill.type && it.categoryName == "Bills" }
        ?: data.categories.first { it.categoryType == bill.type }
    val money = money

    key(round) {
        Sheet(if (old == null) "Add a bill" else "Edit bill", { if (bill == start) onClose() else isAsking = true }, 16.dp, bottom = {
            BigButton("Save bill", Modifier.fillMaxWidth(), enabled = bill.name.isNotBlank() && bill.amount.signum() > 0) {
                model.launch { model.actions.save(bill.copy(name = bill.name.trim(), categoryId = category.categoryId)) }
                onClose()
            }
        }) {
            Segments(listOf(EXPENSE to "Expense", INCOME to "Income"), bill.type, Modifier.fillMaxWidth()) { bill = bill.copy(type = it) }
            Field("Name", bill.name, "For example, Internet", keyboard = KeyboardOptions(KeyboardCapitalization.Sentences)) {
                bill = bill.copy(name = it.take(MAX_TEXT))
            }
            AmountField("Amount", bill.amount.takeIf { it.signum() > 0 }) { if (it != null) bill = bill.copy(amount = it) }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Txt("How often", Modifier.padding(start = 4.dp), 14, color = palette.muted)
                ChoiceRow(Repeat.entries.map { it to it.label }, bill.repeat) { bill = bill.copy(repeats = it.name) }
            }
            RowGroup(listOf(
                { SettingRow(Icons.Outlined.DateRange, "Next due", value = bill.due.dayMonthLong) { picking = BillPick.Due } },
                { SettingRow(Icons.Outlined.Category, "Category", value = category.categoryName) { picking = BillPick.Category } },
                { SettingRow(Icons.Filled.CreditCard, "Account", value = data.account(bill.bankAccountId)?.bankName) { picking = BillPick.Account } },
                {
                    SwitchRow(Icons.Filled.Notifications, "Remind me", "$REMIND_DAYS_BEFORE days before", bill.remind) { bill = bill.copy(remind = it) }
                },
            ))
            if (old != null) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BigButton("Mark as paid", Modifier.weight(1f), ButtonKind.Second) { model.launch { markPaid(model, old, money) }; onClose() }
                BigButton("Delete", Modifier.weight(1f), ButtonKind.Delete) {
                    model.launch {
                        model.actions.delete(old)
                        model.show("${old.name} deleted") { model.actions.save(old) }
                    }
                    onClose()
                }
            }
        }
    }
    if (isAsking) DiscardDialog(bill.name.ifBlank { "This bill" }, onClose) { isAsking = false; round++ }
    val close = { picking = null }
    when (picking) {
        BillPick.Due -> DateDialog(bill.due, close, from = data.today) { bill = bill.copy(nextDue = it.toLong(), anchorDay = it.dayOfMonth) }
        BillPick.Category -> CategorySheet(data, bill.type, category.categoryId, close, null) { bill = bill.copy(categoryId = it.categoryId) }
        BillPick.Account -> AccountSheet(data, bill.bankAccountId, close, "Account") { bill = bill.copy(bankAccountId = it) }
        null -> Unit
    }
}
