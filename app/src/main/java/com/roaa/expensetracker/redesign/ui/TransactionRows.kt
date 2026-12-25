package com.roaa.expensetracker.redesign.ui

import androidx.compose.foundation.clickable
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.roaa.expensetracker.database.relations.TransactionWithDetails
import com.roaa.expensetracker.redesign.LocalNav
import com.roaa.expensetracker.redesign.Transaction
import com.roaa.expensetracker.redesign.data.isExpense
import com.roaa.expensetracker.redesign.data.title

/** One transaction. A tap opens its details. */
@Composable
fun TransactionRow(item: TransactionWithDetails, sub: String = item.category.categoryName) {
    val nav = LocalNav.current
    BaseRow(
        item.title, sub, Modifier.clickable { nav.open(Transaction(item.transaction.id)) }, { IconTile(item.category.categoryIconNumber) }
    ) { Amount(money.format(item.transaction.amount, !item.isExpense), color = if (item.isExpense) palette.text else palette.income) }
}

/** A group of transactions in a card, with a title above it. */
@Composable
fun TransactionGroup(
    title: String, total: String?, list: List<TransactionWithDetails>, sub: (TransactionWithDetails) -> String = { it.category.categoryName }
) = Section(title, total) { if (list.isNotEmpty()) RowGroup(list.map { { TransactionRow(it, sub(it)) } }) }
