package com.roaa.expensetracker.redesign.screens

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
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
import com.roaa.expensetracker.redesign.ui.Panel
import com.roaa.expensetracker.redesign.ui.SidePadding
import com.roaa.expensetracker.redesign.ui.SmallButton
import com.roaa.expensetracker.redesign.ui.SubHeader
import com.roaa.expensetracker.redesign.ui.SubScreen
import com.roaa.expensetracker.redesign.ui.Txt
import com.roaa.expensetracker.redesign.ui.money
import com.roaa.expensetracker.redesign.ui.palette
import com.roaa.expensetracker.utilities.Constants.EXPENSE

/** Payments found in bank messages. Nothing counts until it is added here. */
@Composable
fun ReviewScreen(data: AppData, model: AppModel) {
    val nav = LocalNav.current
    var changing by remember { mutableStateOf<PendingExpense?>(null) }
    var choosing by remember { mutableStateOf<PendingExpense?>(null) }
    val money = money
    val list = data.pending
    if (list.isEmpty()) return Column(
        Modifier.fillMaxSize().background(palette.background).statusBarsPadding().padding(horizontal = SidePadding)
    ) {
        SubHeader("Check new expenses", nav::back)
        EmptyState(
            Icons.Filled.Check, "All checked", "When your bank sends a message about a payment, it waits here for you.",
            "Back to Home", Modifier.weight(1f).padding(bottom = 96.dp), ButtonKind.Second
        ) { nav.home() }
    }
    val add = { pending: PendingExpense ->
        val accounts = data.accountsFor(pending)
        if (accounts.size == 1) model.launch { addPending(model, pending, accounts[0], money) } else choosing = pending
    }
    SubScreen("Check new expenses", nav::back, spacing = 12.dp, bottom = {
        // Only the ones whose account is certain can be added together
        val certain = list.filter { data.accountsFor(it).size == 1 }
        val label = if (certain.size == 1) "Add ${money.format(certain[0].amount)}"
        else "Add all ${certain.size}, ${money.format(certain.sumOf { it.amount })}"
        if (certain.isNotEmpty()) BigButton(label, Modifier.fillMaxWidth()) {
            model.launch {
                val ids = certain.mapNotNull { pending ->
                    model.actions.addPending(pending, data.accountsFor(pending)[0])?.let { pending.id to it }
                }
                model.show("${ids.size} ${if (ids.size == 1) "expense" else "expenses"} added") {
                    ids.forEach { (pending, transaction) -> model.actions.deleteById(transaction); model.actions.reopenPending(pending) }
                }
            }
        }
    }) {
        Txt("Found in your bank messages. Nothing is saved until you add it.", weight = 500, color = palette.muted)
        list.forEach { pending ->
            Panel(padding = 12.dp, spacing = 10.dp) {
                val category = data.category(pending.categoryId)
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(onClickLabel = "Change category") { changing = pending },
                    Arrangement.spacedBy(12.dp), Alignment.CenterVertically
                ) {
                    IconTile(category?.categoryIconNumber ?: 0, 44.dp, icon = 24.dp)
                    Column(Modifier.weight(1f)) {
                        Txt(pending.shop, maxLines = 1)
                        Txt("${category?.categoryName ?: "Other"}, suggested", size = 12, color = palette.muted, maxLines = 1)
                    }
                    Amount(money.format(pending.amount))
                }
                Box(Modifier.fillMaxWidth().background(palette.background, RoundedCornerShape(12.dp)).padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Txt(pending.message, size = 12, color = palette.muted)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SmallButton("Skip", Modifier.weight(1f), ButtonKind.Grey) {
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
        CategorySheet(data, EXPENSE, pending.categoryId, { changing = null }, { nav.open(EditCategory(type = EXPENSE)) }) {
            model.launch { model.actions.setPendingCategory(pending, it.categoryId) }
        }
    }
    choosing?.let { pending ->
        AccountSheet(data, null, { choosing = null }) { model.launch { addPending(model, pending, it, money) } }
    }
}

private suspend fun addPending(model: AppModel, pending: PendingExpense, accountId: Long, money: Money) {
    val id = model.actions.addPending(pending, accountId) ?: return
    model.show("${money.format(pending.amount)} saved") { model.actions.deleteById(id); model.actions.reopenPending(pending.id) }
}

/** Accounts whose last digits fit the message, compared over as many digits as the message has. */
private fun AppData.accountsFor(pending: PendingExpense): List<Long> = accountExtras.values.filter {
    it.matchMessages && it.lastDigits.isNotEmpty() && pending.accountDigits.isNotEmpty() &&
        (it.lastDigits.endsWith(pending.accountDigits) || pending.accountDigits.endsWith(it.lastDigits))
}.map { it.bankAccountId }.filter { account(it) != null }
