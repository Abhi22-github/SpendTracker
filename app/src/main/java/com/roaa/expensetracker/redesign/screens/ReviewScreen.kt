package com.roaa.expensetracker.redesign.screens

import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.stateDescription
import com.roaa.expensetracker.redesign.ui.Chip
import com.roaa.expensetracker.utilities.Constants.INCOME
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.roaa.expensetracker.redesign.AppModel
import com.roaa.expensetracker.redesign.EditCategory
import com.roaa.expensetracker.redesign.LocalNav
import com.roaa.expensetracker.redesign.data.AppData
import com.roaa.expensetracker.redesign.data.PendingExpense
import com.roaa.expensetracker.redesign.logic.Money
import com.roaa.expensetracker.redesign.ui.AccountSheet
import com.roaa.expensetracker.redesign.ui.Amount
import com.roaa.expensetracker.redesign.ui.BigButton
import com.roaa.expensetracker.redesign.ui.ButtonKind
import com.roaa.expensetracker.redesign.ui.CategorySheet
import com.roaa.expensetracker.redesign.ui.EmptyState
import com.roaa.expensetracker.redesign.ui.IconTile
import com.roaa.expensetracker.redesign.ui.Lucide
import com.roaa.expensetracker.redesign.ui.Panel
import com.roaa.expensetracker.redesign.ui.SmallButton
import com.roaa.expensetracker.redesign.ui.SubHeader
import com.roaa.expensetracker.redesign.ui.SubScreen
import com.roaa.expensetracker.redesign.ui.Txt
import com.roaa.expensetracker.redesign.ui.money
import com.roaa.expensetracker.redesign.ui.palette
import com.roaa.expensetracker.utilities.Constants.EXPENSE

/** Payments found in bank messages. Nothing counts until it is added here. */
@Composable
fun ReviewScreen(data: AppData, model: AppModel, change: Long) {
    val nav = LocalNav.current
    // Change on the notification opens the categories right away
    var changing by remember { mutableStateOf(data.pending.firstOrNull { it.id == change }) }
    var choosing by remember { mutableStateOf<PendingExpense?>(null) }
    var switching by remember { mutableStateOf<PendingExpense?>(null) }
    // Accounts picked here instead of the ones that fit the messages
    val picked = remember { mutableStateMapOf<Long, Long>() }
    val accountOf = { pending: PendingExpense -> picked[pending.id]?.takeIf { data.account(it) != null } ?: data.accountsFor(pending).singleOrNull() }
    val money = money
    val list = data.pending
    if (list.isEmpty()) return Column(
        Modifier.fillMaxSize().background(palette.background).statusBarsPadding().padding(top = 16.dp)
    ) {
        SubHeader("Check new expenses", nav::back)
        EmptyState(
            Lucide.Check, "All checked", "When your bank sends a message about a payment, it waits here for you.",
            "Back to Home", Modifier.weight(1f).padding(bottom = 96.dp), ButtonKind.Second
        ) { nav.home() }
    }
    val add = { pending: PendingExpense ->
        val account = accountOf(pending)
        if (account != null) model.launch { addPending(model, pending, account, money) } else choosing = pending
    }
    val hasIncome = list.any(data::isIncome)
    SubScreen(if (hasIncome) "Check new payments" else "Check new expenses", nav::back, spacing = 12.dp, bottom = {
        // Only the ones whose account is certain can be added together
        val certain = list.mapNotNull { pending -> accountOf(pending)?.let { pending to it } }
        val label = if (certain.size == 1) "Add ${money.format(certain[0].first.amount)}"
        else if (hasIncome) "Add all ${certain.size}"
        else "Add all ${certain.size}, ${money.format(certain.sumOf { it.first.amount })}"
        if (certain.isNotEmpty()) BigButton(label, Modifier.fillMaxWidth()) {
            model.launch {
                val ids = certain.mapNotNull { (pending, account) ->
                    model.actions.addPending(pending, account)?.let { pending.id to it }
                }
                val what = if (hasIncome) "payment" else "expense"
                model.show("${ids.size} ${if (ids.size == 1) what else "${what}s"} added") {
                    ids.forEach { (pending, transaction) -> model.actions.deleteById(transaction); model.actions.reopenPending(pending) }
                }
            }
        }
    }) {
        Txt("Found in your bank messages. Nothing is saved until you add it.", weight = 500, color = palette.muted)
        list.forEach { pending ->
            Panel(spacing = 12.dp) {
                val category = data.category(pending.categoryId)
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(onClickLabel = "Change category") { changing = pending },
                    Arrangement.spacedBy(12.dp), Alignment.CenterVertically
                ) {
                    IconTile(category?.categoryIconNumber ?: 0)
                    Column(Modifier.weight(1f)) {
                        Txt(pending.shop, maxLines = 1)
                        Txt("${category?.categoryName ?: "Other"}, suggested", size = 12, weight = 500, color = palette.muted, maxLines = 1)
                    }
                    val isIncome = data.isIncome(pending)
                    Amount((if (isIncome) "+" else "") + money.format(pending.amount), color = if (isIncome) palette.income else palette.text)
                }
                Box(Modifier.fillMaxWidth().background(palette.background, RoundedCornerShape(12.dp)).padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Txt(pending.message, size = 12, weight = 500, color = palette.muted)
                }
                if (data.accounts.size > 1) {
                    val name = accountOf(pending)?.let(data::account)?.bankName ?: "Choose account"
                    Chip(
                        name, Modifier.semantics { contentDescription = "Account"; stateDescription = name }, Lucide.Bank, Lucide.ChevronDown,
                        clickLabel = "Change account"
                    ) { switching = pending }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SmallButton("Skip", Modifier.weight(1f), ButtonKind.Quiet) {
                        model.launch {
                            model.actions.skipPending(pending.id)
                            model.show("${pending.shop} skipped") { model.actions.reopenPending(pending.id) }
                        }
                    }
                    SmallButton("Add", Modifier.weight(1f)) { add(pending) }
                }
            }
        }
    }
    changing?.let { pending ->
        val type = if (data.isIncome(pending)) INCOME else EXPENSE
        CategorySheet(data, type, pending.categoryId, { changing = null }, { nav.open(EditCategory(type = type)) }) {
            model.launch { model.actions.setPendingCategory(pending, it.categoryId) }
        }
    }
    switching?.let { pending -> AccountSheet(data, accountOf(pending), { switching = null }) { picked[pending.id] = it } }
    choosing?.let { pending ->
        AccountSheet(data, null, { choosing = null }) { model.launch { addPending(model, pending, it, money) } }
    }
}

private suspend fun addPending(model: AppModel, pending: PendingExpense, accountId: Long, money: Money) {
    val id = model.actions.addPending(pending, accountId) ?: return
    model.show("${money.format(pending.amount)} saved") { model.actions.deleteById(id); model.actions.reopenPending(pending.id) }
}
