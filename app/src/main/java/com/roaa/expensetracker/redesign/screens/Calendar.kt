package com.roaa.expensetracker.redesign.screens

import com.roaa.expensetracker.redesign.ui.closeSheet
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.roaa.expensetracker.redesign.Add
import com.roaa.expensetracker.redesign.LocalNav
import com.roaa.expensetracker.redesign.data.AppData
import com.roaa.expensetracker.redesign.data.spent
import com.roaa.expensetracker.redesign.logic.Period
import com.roaa.expensetracker.redesign.ui.Amount
import com.roaa.expensetracker.redesign.ui.BigButton
import com.roaa.expensetracker.redesign.ui.ButtonKind
import com.roaa.expensetracker.redesign.ui.ChoiceRow
import com.roaa.expensetracker.redesign.ui.EmptyState
import com.roaa.expensetracker.redesign.ui.Line
import com.roaa.expensetracker.redesign.ui.Lucide
import com.roaa.expensetracker.redesign.ui.Panel
import com.roaa.expensetracker.redesign.ui.RoundButton
import com.roaa.expensetracker.redesign.ui.Sheet
import com.roaa.expensetracker.redesign.ui.TransactionGroup
import com.roaa.expensetracker.redesign.ui.Txt
import com.roaa.expensetracker.redesign.ui.WeekdayRow
import com.roaa.expensetracker.redesign.ui.dayMonthLong
import com.roaa.expensetracker.redesign.ui.label
import com.roaa.expensetracker.redesign.ui.money
import com.roaa.expensetracker.redesign.ui.palette
import com.roaa.expensetracker.redesign.ui.shortName
import com.roaa.expensetracker.redesign.ui.tabBottomPadding
import com.roaa.expensetracker.redesign.ui.weeksOf
import com.roaa.expensetracker.utilities.toLong
import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth

/** The calendar side of Insights. */
@Composable
fun MonthCalendar(data: AppData, period: Period, modifier: Modifier, onMonth: (YearMonth) -> Unit) {
    val nav = LocalNav.current
    Column(modifier.fillMaxWidth().monthSwipe(period, data, onMonth)) {
        if (data.inPeriod(period).isEmpty()) EmptyState(
            Lucide.CalendarDays, "Nothing in ${period.label(data.today)} yet",
            "Days with spending are marked here, and days over your daily budget turn red.", "Add an expense",
            Modifier.weight(1f).padding(bottom = tabBottomPadding)
        ) { nav.open(Add()) }
        else Month(data, period)
    }
}

/** Swiping sideways goes to the next or previous month, up to the end of this year. */
@Composable
private fun Modifier.monthSwipe(period: Period, data: AppData, onMonth: (YearMonth) -> Unit) = pointerInput(period, data.today.year) {
    var moved = 0f
    detectHorizontalDragGestures(
        onDragStart = { moved = 0f },
        onDragEnd = {
            val next = if (moved < 0) period.month.plusMonths(1) else period.month.minusMonths(1)
            if (kotlin.math.abs(moved) > SWIPE_DISTANCE.toPx() && next.year <= data.today.year) onMonth(next)
        }
    ) { _, amount -> moved += amount }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Month(data: AppData, period: Period) {
    val spending = remember(data, period) {
        generateSequence(maxOf(period.start, period.end.minusYears(1).plusDays(1))) { it.plusDays(1) }.takeWhile { it <= period.end }.associateWith { data.on(it).spent() }
    }
    var chosen by rememberSaveable(period.start.toEpochDay(), period.end.toEpochDay()) {
        val lastWithEntry = spending.keys.lastOrNull { data.on(it).isNotEmpty() }
        mutableLongStateOf((if (data.today in period) data.today else lastWithEntry ?: period.end).toEpochDay())
    }
    val day = LocalDate.ofEpochDay(chosen)
    val daily = data.dailyBudget(period)
    Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = tabBottomPadding), Arrangement.spacedBy(12.dp)) {
        Panel {
            WeekdayRow()
            // Several months under each other need their names
            val months = if (period.isMonth) listOf(spending.keys.toList()) else spending.keys.groupBy { YearMonth.from(it) }.values.toList()
            months.forEach { days ->
                if (months.size > 1) Txt(YearMonth.from(days.first()).label(data.today), Modifier.padding(top = 12.dp, start = 8.dp), 13)
                weeksOf(days).forEach { week ->
                    Row(Modifier.fillMaxWidth()) {
                        week.forEach { date ->
                            if (date == null) Spacer(Modifier.weight(1f))
                            else DayCell(date, spending.getValue(date), daily, date == day, Modifier.weight(1f)) { chosen = date.toEpochDay() }
                        }
                    }
                }
            }
            if (daily != null) {
                Line(Modifier.padding(vertical = 12.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Legend(palette.soft, "Within daily budget")
                    Legend(palette.overDay, "Over daily budget")
                }
            }
        }
        val list = data.on(day)
        val title = if (day == data.today) "Today, ${day.dayMonthLong}" else day.dayMonthLong
        TransactionGroup(title, money.format(list.spent()), list)
        if (list.isEmpty()) {
            val nav = LocalNav.current
            Txt("Nothing on this day.", Modifier.padding(horizontal = 4.dp), 13, 500, palette.muted)
            if (day <= data.today) BigButton("Add an expense", kind = ButtonKind.Second) { nav.open(Add(day = day.toLong())) }
        }
    }
}

@Composable
private fun Legend(color: Color, text: String) = Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
    Box(Modifier.size(10.dp).background(color, CircleShape))
    Txt(text, size = 12, weight = 500, color = palette.muted)
}

@Composable
private fun DayCell(date: LocalDate, spent: BigDecimal, daily: BigDecimal?, isChosen: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val isOver = daily != null && spent > daily
    val hasSpent = spent.signum() > 0
    val description = date.dayMonthLong + (if (hasSpent) ", ${money.format(spent)} spent" else ", nothing spent") +
        if (isOver) ", over your daily budget" else ""
    Box(
        modifier.height(44.dp).clickable(onClick = onClick)
            .clearAndSetSemantics { contentDescription = description; selected = isChosen; onClick { onClick(); true } },
        Alignment.Center
    ) {
        if (isChosen) Box(Modifier.size(44.dp).border(2.dp, palette.orange, CircleShape))
        val back = if (isOver) palette.overDay else if (hasSpent) palette.soft else Color.Transparent
        Box(Modifier.size(36.dp).background(back, CircleShape), Alignment.Center) {
            Amount(date.dayOfMonth.toString(), size = 13, color = if (hasSpent) palette.text else palette.muted, weight = if (hasSpent) 600 else 500)
        }
    }
}

private val SWIPE_DISTANCE = 64.dp

/** A year of months, for all sides of Insights. [onDates] is for any other first and last day. */
@Composable
fun MonthPicker(data: AppData, selected: YearMonth?, onDismiss: () -> Unit, onDates: () -> Unit, onPick: (YearMonth?) -> Unit) {
    var year by remember { mutableIntStateOf((selected ?: data.period.month).year) }
    Sheet("Choose a month", onDismiss, bottom = {
        val close = closeSheet
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            BigButton("Go to today", Modifier.weight(1f), ButtonKind.Quiet) { onPick(null); close() }
            BigButton("Pick dates", Modifier.weight(1f), ButtonKind.Quiet) { onDismiss(); onDates() }
        }
    }) {
        val close = closeSheet
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            RoundButton(Lucide.ChevronLeft, "Previous year") { year-- }
            Txt(year.toString(), Modifier.weight(1f).semantics { heading() }, weight = 700, align = TextAlign.Center)
            val hasNext = year < data.today.year
            Box(Modifier.alpha(if (hasNext) 1f else 0.35f)) {
                RoundButton(Lucide.ChevronRight, "Next year") { if (hasNext) year++ }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            (1..12).chunked(3).forEach { row ->
                ChoiceRow(row.map { YearMonth.of(year, it) }.map { it to it.shortName }, selected) { onPick(it); close() }
            }
        }
    }
}
