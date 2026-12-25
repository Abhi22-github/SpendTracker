package com.roaa.expensetracker.redesign.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.roaa.expensetracker.composable.utils.ColorState
import com.roaa.expensetracker.model.BankAccountsClass
import com.roaa.expensetracker.redesign.AccountDetail
import com.roaa.expensetracker.redesign.Add
import com.roaa.expensetracker.redesign.AppModel
import com.roaa.expensetracker.redesign.EditAccount
import com.roaa.expensetracker.redesign.LocalNav
import com.roaa.expensetracker.redesign.data.AppData
import com.roaa.expensetracker.redesign.data.day
import com.roaa.expensetracker.redesign.data.spent
import com.roaa.expensetracker.redesign.logic.dailyAmount
import com.roaa.expensetracker.redesign.ui.Amount
import com.roaa.expensetracker.redesign.ui.AmountField
import com.roaa.expensetracker.redesign.ui.AmountSheet
import com.roaa.expensetracker.redesign.ui.BigButton
import com.roaa.expensetracker.redesign.ui.ButtonKind
import com.roaa.expensetracker.redesign.ui.ConfirmDialog
import com.roaa.expensetracker.redesign.ui.Field
import com.roaa.expensetracker.redesign.ui.FieldLabel
import com.roaa.expensetracker.redesign.ui.FieldShape
import com.roaa.expensetracker.redesign.ui.FloatingButton
import com.roaa.expensetracker.redesign.ui.IconTile
import com.roaa.expensetracker.redesign.ui.Lucide
import com.roaa.expensetracker.redesign.ui.MAX_TEXT
import com.roaa.expensetracker.redesign.ui.RadioRow
import com.roaa.expensetracker.redesign.ui.RoundButton
import com.roaa.expensetracker.redesign.ui.RowGroup
import com.roaa.expensetracker.redesign.ui.Sheet
import com.roaa.expensetracker.redesign.ui.SmallButton
import com.roaa.expensetracker.redesign.ui.SubScreen
import com.roaa.expensetracker.redesign.ui.SwitchRow
import com.roaa.expensetracker.redesign.ui.TransactionGroup
import com.roaa.expensetracker.redesign.ui.Txt
import com.roaa.expensetracker.redesign.ui.card
import com.roaa.expensetracker.redesign.ui.label
import com.roaa.expensetracker.redesign.ui.money
import com.roaa.expensetracker.redesign.ui.palette
import com.roaa.expensetracker.redesign.ui.relative
import com.roaa.expensetracker.redesign.ui.rememberLeave
import com.roaa.expensetracker.utilities.Constants.CASH
import java.math.BigDecimal

private const val COLORS = 8
private const val OLIVE = 6
private const val BANK_ICON = 24
private const val MAX_DIGITS = 4
private const val MIN_DIGITS = 2

/** The old olive is nearly black, which left its card grey. */
private fun accountColor(number: Int): Color =
    if (number == OLIVE) Color(0xFF6B7336) else ColorState.fromNumber(number) ?: ColorState.COLOR_1.color

@Composable
fun AccountsScreen(data: AppData, model: AppModel) {
    val nav = LocalNav.current
    var isSettingCash by remember { mutableStateOf(false) }
    val cash = data.cash
    SubScreen("Accounts", nav::back, floating = { FloatingButton("Add account") { nav.open(EditAccount()) } }) {
        data.accounts.filter { it != cash }.forEach {
            AccountCard(it.bankName, it.currentAmount, it.cardColorNumber, it.cardIconNumber) { nav.open(AccountDetail(it.bankAccountId)) }
        }
        if (cash != null) Row(
            Modifier.fillMaxWidth().card().clickable { nav.open(AccountDetail(cash.bankAccountId)) }.padding(16.dp),
            Arrangement.spacedBy(12.dp), Alignment.CenterVertically
        ) {
            IconTile(cash.cardIconNumber)
            Column(Modifier.weight(1f)) {
                Txt(cash.bankName, maxLines = 1)
                val isSet = cash.initialAmount.signum() != 0 || cash.currentAmount.signum() != 0
                Txt(if (isSet) money.format(cash.currentAmount) else "No balance set", size = 12, weight = 500, color = palette.muted)
            }
            SmallButton("Set balance") { isSettingCash = true }
        }
    }
    if (isSettingCash && cash != null) AmountSheet("Cash you have now", cash.currentAmount, { isSettingCash = false }, "Set to zero", "Save") {
        val extra = data.accountExtras[cash.bankAccountId]
        model.launch {
            model.actions.saveAccount(
                cash, cash.bankName, it ?: BigDecimal.ZERO, cash.cardColorNumber, extra?.lastDigits.orEmpty(), extra?.matchMessages ?: false
            )
        }
    }
}

/** White card. Only the tile has the colour of the account. */
@Composable
private fun AccountCard(name: String, amount: BigDecimal, color: Int, icon: Int, kind: String = "Bank account", onClick: (() -> Unit)? = null) = Column(
    Modifier.fillMaxWidth().card().then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier).padding(16.dp),
    Arrangement.spacedBy(16.dp)
) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        IconTile(icon, color = accountColor(color).copy(alpha = if (palette.isDark) 0.2f else 0.18f).compositeOver(palette.card))
        Column(Modifier.weight(1f)) {
            Txt(name, maxLines = 1)
            Txt(kind, size = 12, weight = 500, color = palette.muted)
        }
    }
    Column {
        Txt("Balance", size = 13, weight = 500, color = palette.muted)
        Amount(money.format(amount), size = 34)
    }
}

@Composable
fun AccountDetailScreen(data: AppData, model: AppModel, id: Long) {
    val nav = LocalNav.current
    val account = data.account(id) ?: return
    var isDeleting by remember { mutableStateOf(false) }
    val list = data.inPeriod(data.period).filter { it.transaction.bankAccountId == id }
    SubScreen(account.bankName, nav::back, spacing = 12.dp, actions = {
        if (account.accountType != CASH) RoundButton(Lucide.Trash, "Delete") { isDeleting = true }
        RoundButton(Lucide.Pencil, "Edit account") { nav.open(EditAccount(id)) }
    }, bottom = { BigButton("Add a transaction", Modifier.fillMaxWidth()) { nav.open(Add(accountId = id)) } }) {
        AccountCard(
            account.bankName, account.currentAmount, account.cardColorNumber, account.cardIconNumber,
            if (account.accountType == CASH) "Cash in hand" else "Bank account"
        )
        val spent = list.spent()
        Row(Modifier.fillMaxWidth().card().padding(16.dp), Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f), Arrangement.spacedBy(4.dp)) {
                Txt("Spent in ${data.period.label(data.today)}", size = 12, weight = 500, color = palette.muted)
                Amount(money.format(spent), size = 20)
            }
            Column(Modifier.weight(1f), Arrangement.spacedBy(4.dp)) {
                Txt("A day", size = 12, weight = 500, color = palette.muted)
                Amount(money.format(dailyAmount(spent, data.period.daysGone(data.today).coerceAtLeast(1))), size = 20)
            }
        }
        TransactionGroup("This month", if (list.size == 1) "1 transaction" else "${list.size} transactions", list) { it.day.relative(data.today) }
    }
    if (isDeleting) DeleteAccount(data, account, { isDeleting = false }) { moveTo ->
        model.launch { model.actions.deleteAccount(account, moveTo) }
        nav.back()
    }
}

/** Its transactions are never lost: they move to an account chosen here. */
@Composable
private fun DeleteAccount(data: AppData, account: BankAccountsClass, onDismiss: () -> Unit, onDelete: (BankAccountsClass) -> Unit) {
    val others = data.accounts.filter { it != account }
    val count = data.transactions.count { it.transaction.bankAccountId == account.bankAccountId }
    var moveTo by remember { mutableStateOf(data.cash ?: others.first()) }
    if (count == 0) return ConfirmDialog(
        Lucide.Trash, "Delete this account?", "${account.bankName} has no transactions.", "Delete", "Keep it", true, { onDelete(moveTo) }, onDismiss
    )
    Sheet("Delete ${account.bankName}?", onDismiss, bottom = {
        BigButton("Move and delete", Modifier.fillMaxWidth(), ButtonKind.Delete) { onDelete(moveTo) }
        BigButton("Keep it", Modifier.fillMaxWidth(), ButtonKind.Quiet, onClick = onDismiss)
    }) {
        val what = if (count == 1) "Its transaction moves" else "Its $count transactions move"
        Txt("$what to the account you choose. Its balance goes away.", weight = 500, color = palette.muted)
        RowGroup(others.map { { RadioRow(it.bankName, null, it == moveTo) { moveTo = it } } })
    }
}

@Composable
fun EditAccountScreen(data: AppData, model: AppModel, id: Long) {
    val nav = LocalNav.current
    val old = data.account(id)
    val extra = data.accountExtras[id]
    var name by rememberSaveable { mutableStateOf(old?.bankName.orEmpty()) }
    // Null keeps the balance that follows from the transactions
    var balance by rememberSaveable { mutableStateOf<BigDecimal?>(null) }
    var digits by rememberSaveable { mutableStateOf(extra?.lastDigits.orEmpty()) }
    var color by rememberSaveable { mutableIntStateOf(old?.cardColorNumber ?: 1) }
    var match by rememberSaveable { mutableStateOf(extra?.matchMessages ?: true) }
    val shown = balance ?: old?.currentAmount
    val isTaken = data.accounts.any { it.bankAccountId != id && it.bankName.equals(name.trim(), ignoreCase = true) }
    val canMatch = digits.length >= MIN_DIGITS
    val isChanged = name != old?.bankName.orEmpty() || balance != null || digits != extra?.lastDigits.orEmpty() || color != (old?.cardColorNumber ?: 1)
    val leave = rememberLeave(isChanged, name.ifBlank { "This account" }, nav::back)

    SubScreen(if (old == null) "Add account" else "Edit account", leave, bottom = {
        BigButton("Save", Modifier.fillMaxWidth(), enabled = name.isNotBlank() && !isTaken && digits.length != 1) {
            model.launch { model.actions.saveAccount(old, name.trim(), balance, color, digits, match && canMatch) }
            nav.back()
        }
    }) {
        AccountCard(name.ifBlank { "Account name" }, shown ?: BigDecimal.ZERO, color, old?.cardIconNumber ?: BANK_ICON)
        Field(
            "Name", name, "For example, Salary account", error = if (isTaken) "You already have an account with this name" else null,
            keyboard = KeyboardOptions(KeyboardCapitalization.Sentences)
        ) { name = it.take(MAX_TEXT) }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            AmountField("Balance today", shown, Modifier.weight(1f), "Set to zero") { balance = it ?: BigDecimal.ZERO }
            Field(
                "Account ends in", digits, "Last 2 to 4 digits", Modifier.weight(1f), keyboard = KeyboardOptions(keyboardType = KeyboardType.Number)
            ) { digits = it.filter(Char::isDigit).take(MAX_DIGITS) }
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            FieldLabel("Colour")
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                (1..COLORS).forEach { number ->
                    val on = number == color
                    Box(
                        Modifier.weight(1f).heightIn(min = 44.dp).selectable(on, role = Role.RadioButton) { color = number }
                            .semantics { contentDescription = "Colour $number" }, Alignment.Center
                    ) {
                        Box(
                            Modifier.widthIn(max = 44.dp).aspectRatio(1f).border(2.dp, if (on) palette.text else Color.Transparent, FieldShape).padding(6.dp)
                                .background(accountColor(number), RoundedCornerShape(12.dp))
                        )
                    }
                }
            }
        }
        RowGroup(listOf {
            SwitchRow(Lucide.Message, "Match bank messages", "Needs the last digits above", match && canMatch, canMatch) { match = it }
        })
    }
}
