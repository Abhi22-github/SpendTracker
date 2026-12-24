package com.roaa.expensetracker.redesign.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.roaa.expensetracker.redesign.LocalNav
import com.roaa.expensetracker.redesign.Transaction
import com.roaa.expensetracker.redesign.data.isExpense
import com.roaa.expensetracker.redesign.data.title
import com.roaa.expensetracker.database.relations.TransactionWithDetails

/** One transaction. A tap opens its details. */
@Composable
fun TransactionRow(item: TransactionWithDetails, sub: String? = null, tile: Dp = 40.dp, modifier: Modifier = Modifier) {
    val nav = LocalNav.current
    Row(
        modifier.fillMaxWidth().clickable { nav.open(Transaction(item.transaction.id)) }.heightIn(min = 56.dp).padding(vertical = 6.dp),
        Arrangement.spacedBy(12.dp), Alignment.CenterVertically
    ) {
        IconTile(item.category.categoryIconNumber, tile, icon = 24.dp)
        Column(Modifier.weight(1f)) {
            Txt(item.title, maxLines = 1)
            if (sub != null) Txt(sub, size = 12, color = palette.muted, maxLines = 1)
        }
        Amount(money.format(item.transaction.amount, !item.isExpense), color = if (item.isExpense) palette.text else palette.income)
    }
}

/** Title of a group with its total on the right. */
@Composable
fun GroupHeader(title: String, total: String?, size: Int = 14, modifier: Modifier = Modifier) = Row(
    modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically
) {
    Txt(title, Modifier.weight(1f).semantics { heading() }, size, 700, maxLines = 1)
    if (total != null) Amount(total, size = size, color = palette.muted)
}
