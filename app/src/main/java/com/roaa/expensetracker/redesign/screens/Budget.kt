package com.roaa.expensetracker.redesign.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.dp
import com.roaa.expensetracker.model.CategoryClass
import com.roaa.expensetracker.redesign.Bills
import com.roaa.expensetracker.redesign.CategoryDetail
import com.roaa.expensetracker.redesign.EditBudget
import com.roaa.expensetracker.redesign.Goals
import com.roaa.expensetracker.redesign.LocalNav
import com.roaa.expensetracker.redesign.data.AppData
import com.roaa.expensetracker.redesign.data.day
import com.roaa.expensetracker.redesign.data.isCounted
import com.roaa.expensetracker.redesign.data.spent
import com.roaa.expensetracker.redesign.logic.BudgetStatus
import com.roaa.expensetracker.redesign.ui.Bar
import com.roaa.expensetracker.redesign.ui.BarRow
import com.roaa.expensetracker.redesign.ui.DayChart
import com.roaa.expensetracker.redesign.ui.EmptyState
import com.roaa.expensetracker.redesign.ui.Lucide
import com.roaa.expensetracker.redesign.ui.Panel
import com.roaa.expensetracker.redesign.ui.RoundButton
import com.roaa.expensetracker.redesign.ui.RowGroup
import com.roaa.expensetracker.redesign.ui.Section
import com.roaa.expensetracker.redesign.ui.SectionTitle
import com.roaa.expensetracker.redesign.ui.SettingRow
import com.roaa.expensetracker.redesign.ui.Sheet
import com.roaa.expensetracker.redesign.ui.SidePadding
import com.roaa.expensetracker.redesign.ui.TabHeader
import com.roaa.expensetracker.redesign.ui.TotalChart
import com.roaa.expensetracker.redesign.ui.TransactionRow
import com.roaa.expensetracker.redesign.ui.Txt
import com.roaa.expensetracker.redesign.ui.label
import com.roaa.expensetracker.redesign.ui.money
import com.roaa.expensetracker.redesign.ui.palette
import com.roaa.expensetracker.redesign.ui.tabBottomPadding
import com.roaa.expensetracker.redesign.ui.withWeekday
import com.roaa.expensetracker.utilities.Constants.EXPENSE
import java.math.BigDecimal
import java.time.LocalDate
import kotlin.math.roundToInt

@Composable
fun BudgetTab(data: AppData) {
    val nav = LocalNav.current
    val status = data.status()
    if (status.budget == null) return Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = SidePadding).padding(top = 16.dp)) {
        TabHeader("Budget")
        EmptyState(
            Lucide.Wallet, "No budget yet", "Set one number for the month and Home shows what you can still spend.",
            "Set a budget", Modifier.weight(1f).padding(bottom = tabBottomPadding)
        ) { nav.open(EditBudget) }
    }
    Column(
        Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState())
            .padding(start = SidePadding, end = SidePadding, top = 16.dp, bottom = tabBottomPadding),
        Arrangement.spacedBy(12.dp)
    ) {
        TabHeader("Budget") { RoundButton(Lucide.Pencil, "Edit budget") { nav.open(EditBudget) } }
        Overview(status, status.budget)
        Charts(data, status.budget)
        val month = data.billsPeriod
        val bills = if (data.bills.isEmpty()) "None yet" else "${money.format(data.dueIn(month, EXPENSE))} in ${month.label(data.today)}"
        val goals = if (data.goals.isEmpty()) "None yet" else "${money.format(data.goals.sumOf { data.savedFor(it.id) })} saved"
        RowGroup(listOf(
            { SettingRow(Lucide.Repeat, "Bills", value = bills) { nav.open(Bills) } },
            { SettingRow(Lucide.Flag, "Goals", value = goals) { nav.open(Goals) } },
        ))
        Limits(data)
    }
}

@Composable
private fun Overview(status: BudgetStatus, budget: BigDecimal) = Panel {
    SectionTitle(
        when {
            status.isOver -> "You are over budget"
            status.isOnTrack -> "You are on track"
            else -> "You are spending faster than planned"
        }
    )
    val spent = (status.spentShare.coerceAtMost(MAX_SHARE) * 100).roundToInt()
    val gone = (status.goneShare * 100).roundToInt()
    Txt("$spent% spent with $gone% of ${status.period.label(status.today)} gone", Modifier.padding(bottom = 12.dp), 13, 500, palette.muted)
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val today = maxWidth * status.goneShare
        Column {
            Box(Modifier.height(16.dp), Alignment.CenterStart) {
                Bar(status.spentShare, color = if (status.isOver) palette.close else palette.orange)
                Box(Modifier.offset(x = (today - 1.dp).coerceIn(0.dp, this@BoxWithConstraints.maxWidth - 2.dp)).width(2.dp).fillMaxHeight().background(palette.text, CircleShape))
            }
            Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                var start by remember { mutableIntStateOf(0) }
                Txt("${money.format(status.spent)} spent", Modifier.onSizeChanged { start = it.width }, 12, 500, palette.muted)
                Box(Modifier.weight(1f)) {
                    // Under its mark, but always between the two amounts, and left out where there is no space for it
                    if (status.goneShare in 0.4f..0.95f) Txt("Today", Modifier.layout { measurable, limits ->
                        val gap = 8.dp.roundToPx()
                        val label = measurable.measure(limits.copy(minWidth = 0))
                        val last = limits.maxWidth - label.width - gap
                        layout(limits.maxWidth, label.height) {
                            if (last >= gap) label.place((today.roundToPx() - start - label.width / 2).coerceIn(gap, last), 0)
                        }
                    }, 12, 500, maxLines = 1)
                }
                Txt(money.format(budget), size = 12, weight = 500, color = palette.muted)
            }
        }
    }
}

/** The month day by day: the total so far and what each day came to. */
@Composable
private fun Charts(data: AppData, budget: BigDecimal) {
    val stats = remember(data) { data.stats(data.period) }
    val daily = stats.dailyBudget ?: return
    var opened by remember { mutableStateOf<LocalDate?>(null) }
    if (stats.byDay.isEmpty()) return
    Panel {
        SectionTitle("Total spending", size = 15)
        Txt("Adds up day by day against your budget", Modifier.padding(bottom = 12.dp), 12, 500, palette.muted)
        TotalChart(data.period, data.today, stats.byDay, budget)
    }
    Panel {
        val limit = money.format(daily)
        SectionTitle("Spending per day", size = 15)
        Txt(
            if (stats.daysOver > 0) "Red days went over $limit, the dashed line" else "No day went over $limit, the dashed line",
            Modifier.padding(bottom = 12.dp), 12, 500, palette.muted
        )
        val (day, most) = stats.byDay.maxBy { it.value }
        val what = data.on(day).filter { it.isCounted }.maxBy { it.transaction.amount }.category.categoryName
        val description = "Spending per day in ${data.period.label(data.today)}. ${stats.daysOver} days went over the daily budget of $limit"
        DayChart(data.period, stats.byDay, description, daily, highestLabel = "${money.format(most)} $what", onTap = { opened = it }) {
            if (stats.byDay.getValue(it) > daily) palette.overBar else palette.orange
        }
    }
    opened?.let { day ->
        val list = data.on(day).filter { it.isCounted }
        Sheet(day.withWeekday(data.today), { opened = null }, sub = "${money.format(list.spent())} spent") { RowGroup(list.map { { TransactionRow(it) } }) }
    }
}

private const val MAX_SHARE = 9.99f

/** Categories with a limit, the one closest to it first. */
@Composable
private fun Limits(data: AppData) {
    val nav = LocalNav.current
    val all = data.categories.filter { it.categoryType == EXPENSE }.map { it to data.categoryStatus(it.categoryId) }.filter { it.second.budget != null }
    // A bill paid in full once a month has nothing left to watch
    val paid = all.filter { (category, status) -> isPaidOnce(data, category, status) }
    val open = (all - paid.toSet()).sortedByDescending { it.second.spentShare }
    if (all.isEmpty()) return
    Section("By category") {
        if (open.isNotEmpty()) RowGroup(open.map { (category, status) ->
            {
                val left = if (status.isOver) "${money.format(status.over)} over" else "${money.format(status.left)} left"
                BarRow(category.categoryIconNumber, category.categoryName, left, if (status.isCloseToLimit) palette.close else palette.muted, 13, {
                    Bar(status.spentShare, 4.dp, if (status.isCloseToLimit) palette.close else palette.orange)
                }) { nav.open(CategoryDetail(category.categoryId, data.period)) }
            }
        })
        if (paid.isNotEmpty()) Row(Modifier.padding(horizontal = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Lucide.Check, null, Modifier.size(20.dp), palette.muted)
            val names = paid.joinToString(" and ") { it.first.categoryName }
            Txt("$names ${if (paid.size == 1) "is" else "are"} paid for ${data.period.label(data.today)}", size = 13, weight = 500, color = palette.muted)
        }
    }
}

private fun isPaidOnce(data: AppData, category: CategoryClass, status: BudgetStatus) =
    status.spent.compareTo(status.budget) == 0 && data.transactions.count { it.category.categoryId == category.categoryId && it.day in data.period } == 1
