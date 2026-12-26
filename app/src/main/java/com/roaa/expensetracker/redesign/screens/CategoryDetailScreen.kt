package com.roaa.expensetracker.redesign.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.roaa.expensetracker.redesign.CategoryDetail
import com.roaa.expensetracker.redesign.EditCategory
import com.roaa.expensetracker.redesign.LocalNav
import com.roaa.expensetracker.redesign.data.AppData
import com.roaa.expensetracker.redesign.data.day
import com.roaa.expensetracker.redesign.data.isCounted
import com.roaa.expensetracker.redesign.data.spent
import com.roaa.expensetracker.redesign.ui.Amount
import com.roaa.expensetracker.redesign.ui.Bar
import com.roaa.expensetracker.redesign.ui.DayChart
import com.roaa.expensetracker.redesign.ui.Lucide
import com.roaa.expensetracker.redesign.ui.Panel
import com.roaa.expensetracker.redesign.ui.RoundButton
import com.roaa.expensetracker.redesign.ui.SectionTitle
import com.roaa.expensetracker.redesign.ui.SubScreen
import com.roaa.expensetracker.redesign.ui.TransactionGroup
import com.roaa.expensetracker.redesign.ui.Txt
import com.roaa.expensetracker.redesign.ui.dayMonth
import com.roaa.expensetracker.redesign.ui.dayMonthLong
import com.roaa.expensetracker.redesign.ui.label
import com.roaa.expensetracker.redesign.ui.money
import com.roaa.expensetracker.redesign.ui.palette
import com.roaa.expensetracker.redesign.ui.relative
import com.roaa.expensetracker.utilities.Constants.EXPENSE
import com.roaa.expensetracker.utilities.toLocalDate
import java.time.YearMonth

@Composable
fun CategoryDetailScreen(data: AppData, route: CategoryDetail) {
    val nav = LocalNav.current
    val category = data.category(route.id) ?: return
    val period = if (route.from > 0) data.periodOf(route.from.toLocalDate()..route.to.toLocalDate()) else data.periodOf(YearMonth.of(route.month / 100, route.month % 100))
    val status = data.categoryStatus(route.id, period)
    val list = data.inPeriod(period).filter { it.category.categoryId == route.id }
    val name = period.label(data.today)
    val isExpense = category.categoryType == EXPENSE
    SubScreen(category.categoryName, nav::back, spacing = 12.dp, actions = {
        RoundButton(Lucide.Pencil, "Edit category") { nav.open(EditCategory(category.categoryId, category.categoryType)) }
    }) {
        Panel {
            val isPast = status.daysLeft == 0
            val (title, amount) = when {
                !isExpense -> "Received in $name" to list.sumOf { it.transaction.amount }
                status.budget == null -> when {
                    period == data.period -> "Spent this month"
                    period.isMonth -> "Spent in $name"
                    else -> "Spent from ${period.start.dayMonth} to ${period.end.dayMonth}"
                } to status.spent
                status.isOver -> "Over the limit by" to status.over
                else -> (if (isPast) "Left at the end of $name" else "You can still spend") to status.left
            }
            Txt(title, size = 13, weight = 500, color = palette.muted)
            Amount(money.format(amount), size = 34, color = if (status.isOver) palette.close else palette.text)
            if (status.budget != null && !status.isOver && status.perDay != null) Txt(
                if (status.daysLeft == 1) "${money.format(status.perDay)} for today, the last day"
                else "About ${money.format(status.perDay)} a day, today included", size = 13, weight = 500, color = palette.muted
            )
            if (status.budget != null) {
                Bar(
                    status.spentShare, color = if (status.isCloseToLimit) palette.close else palette.orange,
                    modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)
                )
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                    Txt("${money.format(status.spent)} spent", size = 12, weight = 500, color = palette.muted)
                    Txt("of ${money.format(status.budget)}", size = 12, weight = 500, color = palette.muted)
                }
            }
        }
        val byDay = list.filter { it.isCounted }.groupBy { it.day }.mapValues { it.value.spent() }
        if (byDay.isNotEmpty()) Panel {
            SectionTitle("When you spent it", size = 15)
            Spacer(Modifier.height(12.dp))
            val highest = byDay.maxBy { it.value }
            val description = "${category.categoryName} by day in $name. Highest is ${money.format(highest.value)} on ${highest.key.dayMonthLong}"
            DayChart(period, byDay, description, height = 170.dp) { palette.orange }
        }
        val kind = if (isExpense) "expense" else "entry"
        val many = if (isExpense) "expenses" else "entries"
        TransactionGroup(
            if (list.isEmpty()) "Nothing in $name yet" else "${list.size} ${if (list.size == 1) kind else many}",
            if (list.isEmpty()) null else money.format(list.sumOf { it.transaction.amount }), list
        ) { it.day.relative(data.today) }
    }
}
