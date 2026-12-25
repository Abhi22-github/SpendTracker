package com.roaa.expensetracker.redesign.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.roaa.expensetracker.redesign.Add
import com.roaa.expensetracker.redesign.AppModel
import com.roaa.expensetracker.redesign.CategoryDetail
import com.roaa.expensetracker.redesign.LocalNav
import com.roaa.expensetracker.redesign.data.AppData
import com.roaa.expensetracker.redesign.data.INSIGHTS_CALENDAR
import com.roaa.expensetracker.redesign.data.isCounted
import com.roaa.expensetracker.redesign.logic.Period
import com.roaa.expensetracker.redesign.ui.Bar
import com.roaa.expensetracker.redesign.ui.BarRow
import com.roaa.expensetracker.redesign.ui.Chip
import com.roaa.expensetracker.redesign.ui.EmptyState
import com.roaa.expensetracker.redesign.ui.Lucide
import com.roaa.expensetracker.redesign.ui.RowGroup
import com.roaa.expensetracker.redesign.ui.SectionTitle
import com.roaa.expensetracker.redesign.ui.Segments
import com.roaa.expensetracker.redesign.ui.SidePadding
import com.roaa.expensetracker.redesign.ui.TabHeader
import com.roaa.expensetracker.redesign.ui.Txt
import com.roaa.expensetracker.redesign.ui.label
import com.roaa.expensetracker.redesign.ui.money
import com.roaa.expensetracker.redesign.ui.palette
import com.roaa.expensetracker.redesign.ui.tabBottomPadding
import kotlin.math.roundToInt

/** Below this many expenses the sentence would mislead. */
private const val ENOUGH = 5
private const val NAMED = 2

/** Where the money went, by category or by day. Both sides share the month and the last one used is remembered. */
@Composable
fun InsightsTab(data: AppData, model: AppModel) {
    val month by model.month.collectAsState()
    val showCalendar by model.showCalendar.collectAsState()
    val period = data.periodOf(month ?: data.period.month)
    var showPicker by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = SidePadding).padding(top = 16.dp), Arrangement.spacedBy(12.dp)) {
        TabHeader("Insights", isPill = true) {
            val name = period.label(data.today)
            Chip(name, Modifier.semantics { contentDescription = "Choose month"; stateDescription = name }, end = Lucide.ChevronDown) { showPicker = true }
        }
        Segments(listOf(false to "Categories", true to "Calendar"), showCalendar, Modifier.fillMaxWidth()) { model.set(INSIGHTS_CALENDAR, it) }
        val rest = Modifier.weight(1f)
        if (showCalendar) MonthCalendar(data, period, rest) { model.month.value = it } else TopCategories(data, period, rest)
    }
    if (showPicker) MonthPicker(data, period.month, { showPicker = false }) { model.month.value = it }
}

@Composable
private fun TopCategories(data: AppData, period: Period, modifier: Modifier) {
    val nav = LocalNav.current
    val name = period.label(data.today)
    val count = data.inPeriod(period).count { it.isCounted }
    val list = remember(data, period) { data.byCategory(period) }
    if (count < ENOUGH) return EmptyState(
        Lucide.Chart, "Not enough to compare", "Add $ENOUGH expenses and this page shows where your money goes. You have $count so far.",
        "Add an expense", modifier.padding(bottom = tabBottomPadding)
    ) { nav.open(Add()) }
    val total = list.sumOf { it.second }
    val top = list.take(NAMED)
    val topTotal = top.sumOf { it.second }
    Column(modifier.verticalScroll(rememberScrollState()).padding(bottom = tabBottomPadding), Arrangement.spacedBy(12.dp)) {
        Column(Modifier.padding(4.dp), Arrangement.spacedBy(4.dp)) {
            val share = (topTotal.toFloat() / total.toFloat() * 100).roundToInt()
            SectionTitle(
                if (top.size == 1) "Everything in $name went to ${top[0].first.categoryName}"
                else "${top[0].first.categoryName} and ${top[1].first.categoryName} are $share% of $name"
            )
            if (list.size > NAMED) Txt("Everything else came to ${money.format(total - topTotal)}.", size = 13, weight = 500, color = palette.muted)
        }
        RowGroup(list.mapIndexed { i, (category, amount) ->
            {
                val part = if (list[0].second.signum() == 0) 0f else amount.toFloat() / list[0].second.toFloat()
                BarRow(category.categoryIconNumber, category.categoryName, money.format(amount), palette.text, 15, {
                    // Full orange for the ones that the sentence names
                    Bar(part.coerceAtLeast(0.02f), 4.dp, if (i < NAMED) palette.orange else palette.quietBar, Color.Transparent)
                }) { nav.open(CategoryDetail(category.categoryId, period.key)) }
            }
        })
    }
}
