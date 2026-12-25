package com.roaa.expensetracker.redesign.screens

import androidx.compose.animation.AnimatedContent
import com.roaa.expensetracker.redesign.ui.toPage
import com.roaa.expensetracker.redesign.ui.ChartBar
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.roaa.expensetracker.model.CategoryClass
import com.roaa.expensetracker.redesign.Add
import com.roaa.expensetracker.redesign.AppModel
import com.roaa.expensetracker.redesign.CategoryDetail
import com.roaa.expensetracker.redesign.InsightsSide
import com.roaa.expensetracker.redesign.LocalNav
import com.roaa.expensetracker.redesign.Shown
import com.roaa.expensetracker.redesign.data.AppData
import com.roaa.expensetracker.redesign.data.isCounted
import com.roaa.expensetracker.redesign.logic.Period
import com.roaa.expensetracker.redesign.ui.Amount
import com.roaa.expensetracker.redesign.ui.Bar
import com.roaa.expensetracker.redesign.ui.BarChart
import com.roaa.expensetracker.redesign.ui.BarRow
import com.roaa.expensetracker.redesign.ui.Chip
import com.roaa.expensetracker.redesign.ui.DatesDialog
import com.roaa.expensetracker.redesign.ui.DayChart
import com.roaa.expensetracker.redesign.ui.EmptyState
import com.roaa.expensetracker.redesign.ui.LegendRow
import com.roaa.expensetracker.redesign.ui.Lucide
import com.roaa.expensetracker.redesign.ui.Panel
import com.roaa.expensetracker.redesign.ui.Ring
import com.roaa.expensetracker.redesign.ui.RowGroup
import com.roaa.expensetracker.redesign.ui.Section
import com.roaa.expensetracker.redesign.ui.SectionTitle
import com.roaa.expensetracker.redesign.ui.Segments
import com.roaa.expensetracker.redesign.ui.SidePadding
import com.roaa.expensetracker.redesign.ui.TabHeader
import com.roaa.expensetracker.redesign.ui.Txt
import com.roaa.expensetracker.redesign.ui.dayMonth
import com.roaa.expensetracker.redesign.ui.label
import com.roaa.expensetracker.redesign.ui.money
import com.roaa.expensetracker.redesign.ui.palette
import com.roaa.expensetracker.redesign.ui.tabBottomPadding
import java.math.BigDecimal
import java.time.YearMonth
import kotlin.math.roundToInt

/** Below this many expenses the sentence would mislead. */
private const val ENOUGH = 5
private const val NAMED = 2
private const val WEEK = 7

/** Where the money went, by category, by day or in numbers. All sides share the month, and the last one used is remembered. */
@Composable
fun InsightsTab(data: AppData, model: AppModel) {
    val shown by model.shown.collectAsState()
    val side by model.insightsSide.collectAsState()
    val period = shown?.dates?.let(data::periodOf) ?: data.periodOf(shown?.month ?: data.period.month)
    val showMonth = { month: YearMonth -> model.shown.value = Shown(month) }
    var showPicker by remember { mutableStateOf(false) }
    var isPickingDates by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = SidePadding).padding(top = 16.dp), Arrangement.spacedBy(12.dp)) {
        TabHeader("Insights", isPill = true) {
            val name = period.label(data.today)
            Chip(name, Modifier.semantics { contentDescription = "Choose month"; stateDescription = name }, end = Lucide.ChevronDown) { showPicker = true }
        }
        Segments(InsightsSide.entries.map { it to it.name }, side, Modifier.fillMaxWidth(), onSelect = model::openInsights)
        val count = data.inPeriod(period).count { it.isCounted }
        AnimatedContent(side, Modifier.weight(1f), transitionSpec = { toPage(targetState > initialState) }, label = "side") { shownSide ->
            val rest = Modifier.fillMaxSize()
            when {
                shownSide == InsightsSide.Calendar -> MonthCalendar(data, period, rest, showMonth)
                count < ENOUGH -> {
                    val nav = LocalNav.current
                    EmptyState(
                        Lucide.Chart, "Not enough to compare", "Add $ENOUGH expenses and this page shows where your money goes. You have $count so far.",
                        "Add an expense", rest.padding(bottom = tabBottomPadding)
                    ) { nav.open(Add()) }
                }
                shownSide == InsightsSide.Stats -> StatsPage(data, period, rest, showMonth) { model.openInsights(InsightsSide.Calendar) }
                else -> TopCategories(data, period, rest)
            }
        }
    }
    if (showPicker) MonthPicker(data, period.month.takeIf { period.isMonth }, { showPicker = false }, { isPickingDates = true }) { month ->
        model.shown.value = month?.let { Shown(it) }
    }
    if (isPickingDates) DatesDialog(shown?.dates, data.today, { isPickingDates = false }) { model.shown.value = Shown(YearMonth.from(it.start), it) }
}

@Composable
private fun TopCategories(data: AppData, period: Period, modifier: Modifier) {
    val nav = LocalNav.current
    val name = period.label(data.today)
    val list = remember(data, period) { data.byCategory(period) }
    val total = list.sumOf { it.second }
    val top = list.take(NAMED)
    val topTotal = top.sumOf { it.second }
    Column(modifier.verticalScroll(rememberScrollState()).padding(bottom = tabBottomPadding), Arrangement.spacedBy(12.dp)) {
        Column(Modifier.padding(4.dp), Arrangement.spacedBy(4.dp)) {
            val share = (topTotal.toFloat() / total.toFloat() * 100).roundToInt()
            SectionTitle(
                if (top.size == 1) "Everything ${if (period.isMonth) "in $name" else "on these dates"} went to ${top[0].first.categoryName}"
                else "${top[0].first.categoryName} and ${top[1].first.categoryName} are $share% of ${if (period.isMonth) name else "these dates"}"
            )
            if (list.size > NAMED) Txt("Everything else came to ${money.format(total - topTotal)}.", size = 13, weight = 500, color = palette.muted)
        }
        Shares(list, total)
        OverTime(data, period)
        Section("By category") { RowGroup(list.mapIndexed { i, (category, amount) ->
            {
                val part = if (list[0].second.signum() == 0) 0f else amount.toFloat() / list[0].second.toFloat()
                BarRow(category.categoryIconNumber, category.categoryName, money.format(amount), palette.text, 15, {
                    Bar(part.coerceAtLeast(0.02f), 4.dp, palette.chart.getOrElse(i) { palette.quietBar }, Color.Transparent)
                }) { nav.open(CategoryDetail(category.categoryId, period)) }
            }
        }) }
    }
}

/** A ring with the biggest categories. The rest are taken together. */
@Composable
private fun Shares(list: List<Pair<CategoryClass, BigDecimal>>, total: BigDecimal) = Panel {
    if (total.signum() <= 0) return@Panel
    val colors = palette.chart
    // A single one that is left has space for its own name
    val named = list.take(colors.size)
    val rest = list.drop(colors.size)
    val rows = named.mapIndexed { i, (category, amount) -> Triple(category.categoryName, amount, colors[i]) } +
        if (rest.isEmpty()) emptyList() else listOf(Triple("Other ${rest.size}", rest.sumOf { it.second }, palette.quietBar))
    fun percent(amount: BigDecimal) = "${(amount.toFloat() / total.toFloat() * 100).roundToInt()}%"
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
        Ring(rows.map { it.second.toFloat() to it.third }, "Share of spending by category") {
            Txt("Spent", size = 12, weight = 500, color = palette.muted)
            Amount(money.format(total))
        }
        Column(Modifier.weight(1f), Arrangement.spacedBy(8.dp)) {
            rows.forEach { (name, amount, color) -> LegendRow(color, name, percent(amount), palette.muted, 500) }
        }
    }
}

/** Spending by week or by day. The current one is orange. */
@Composable
private fun OverTime(data: AppData, period: Period) = Panel {
    var isByDay by rememberSaveable { mutableStateOf(false) }
    val byDay = remember(data, period) { data.stats(period).byDay }
    Row(Modifier.padding(bottom = 12.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
        SectionTitle("Over time", Modifier.weight(1f), 15)
        Segments(listOf(false to "Week", true to "Day"), isByDay, Modifier.width(130.dp), 32.dp) { isByDay = it }
    }
    val label = period.label(data.today)
    if (isByDay) return@Panel DayChart(period, byDay, "Spending per day in $label", highestLabel = byDay.values.maxOrNull()?.let { money.format(it) }) {
        if (it == data.today) palette.orange else palette.quietBar
    }
    val last = minOf(period.end, data.today)
    val weeks = generateSequence(period.start) { it.plusDays(WEEK.toLong()) }.takeWhile { it <= last }.map { it..minOf(it.plusDays(WEEK - 1L), last) }.toList()
    if (weeks.isEmpty()) return@Panel
    val bars = weeks.map { week ->
        val spent = byDay.filterKeys { it in week }.values.sumOf { it }
        val (from, to) = week.start.dayOfMonth to week.endInclusive.dayOfMonth
        ChartBar(
            spent.toFloat(), if (data.today in week) palette.orange else palette.quietBar,
            if (!period.isMonth) week.start.dayMonth else if (from == to) "$from" else "$from–$to", money.format(spent)
        )
    }
    BarChart(bars, "Spending by week in $label: " + bars.joinToString { "${it.below} ${it.above}" })
}
