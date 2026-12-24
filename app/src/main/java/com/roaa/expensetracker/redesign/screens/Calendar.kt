package com.roaa.expensetracker.redesign.screens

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Search
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.unit.dp
import com.roaa.expensetracker.redesign.Add
import com.roaa.expensetracker.redesign.AppModel
import com.roaa.expensetracker.redesign.LocalNav
import com.roaa.expensetracker.redesign.Search
import com.roaa.expensetracker.redesign.data.AppData
import com.roaa.expensetracker.redesign.data.spent
import com.roaa.expensetracker.redesign.logic.Period
import com.roaa.expensetracker.redesign.ui.BigButton
import com.roaa.expensetracker.redesign.ui.ButtonKind
import com.roaa.expensetracker.redesign.ui.EmptyState
import com.roaa.expensetracker.redesign.ui.Flower
import com.roaa.expensetracker.redesign.ui.GroupHeader
import com.roaa.expensetracker.redesign.ui.RoundButton
import com.roaa.expensetracker.redesign.ui.SectionTitle
import com.roaa.expensetracker.redesign.ui.Sheet
import com.roaa.expensetracker.redesign.ui.SidePadding
import com.roaa.expensetracker.redesign.ui.TabHeader
import com.roaa.expensetracker.redesign.ui.TransactionRow
import com.roaa.expensetracker.redesign.ui.Txt
import com.roaa.expensetracker.redesign.ui.dayMonthLong
import com.roaa.expensetracker.redesign.ui.label
import com.roaa.expensetracker.redesign.ui.money
import com.roaa.expensetracker.redesign.ui.palette
import com.roaa.expensetracker.redesign.ui.shortName
import com.roaa.expensetracker.redesign.ui.tabBottomPadding
import com.roaa.expensetracker.utilities.toLong
import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import kotlin.math.sqrt

@Composable
fun CalendarTab(data: AppData, model: AppModel) {
    val nav = LocalNav.current
    val month by model.month.collectAsState()
    val period = data.periodOf(month ?: data.period.month)
    var showPicker by remember { mutableStateOf(false) }
    val isEmpty = data.inPeriod(period).isEmpty()
    Column(
        Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = SidePadding).padding(top = 12.dp)
            .monthSwipe(period, data) { model.month.value = it },
        Arrangement.spacedBy(16.dp)
    ) {
        TabHeader(period.label(data.today)) {
            RoundButton(Icons.Filled.KeyboardArrowDown, "Choose month") { showPicker = true }
            RoundButton(Icons.Filled.Search, "Search") { nav.open(Search) }
        }
        if (isEmpty) EmptyState(
            Icons.Outlined.DateRange, "Nothing in ${period.label(data.today)} yet",
            "Days with spending show up here as shapes. A bigger shape means you spent more.", "Add an expense",
            Modifier.weight(1f).padding(bottom = tabBottomPadding)
        ) { nav.open(Add()) }
        else Month(data, period)
    }
    if (showPicker) MonthPicker(data, period.month, { showPicker = false }) { model.month.value = it }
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
    val status = data.status(period)
    val spending = remember(data, period) {
        generateSequence(period.start) { it.plusDays(1) }.takeWhile { it <= period.end }.associateWith { data.on(it).spent() }
    }
    var chosen by rememberSaveable(period.key) {
        val lastWithEntry = spending.keys.lastOrNull { data.on(it).isNotEmpty() }
        mutableLongStateOf((if (data.today in period) data.today else lastWithEntry ?: period.start).toEpochDay())
    }
    val day = LocalDate.ofEpochDay(chosen)
    val daily = status.dailyBudget
    Column(
        Modifier.verticalScroll(rememberScrollState()).padding(bottom = tabBottomPadding), Arrangement.spacedBy(16.dp)
    ) {
        val empty = spending.count { (date, spent) -> date <= data.today && spent.signum() == 0 }
        val over = if (daily == null) 0 else spending.count { it.value > daily }
        Txt(
            "$empty ${if (empty == 1) "day" else "days"} with nothing spent" +
                if (daily == null) "" else ", $over over your ${money.format(daily)} a day"
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            val locale = LocalLocale.current.platformLocale
            val firstDay = WeekFields.of(locale).firstDayOfWeek
            Row(Modifier.fillMaxWidth().padding(bottom = 2.dp), Arrangement.spacedBy(2.dp)) {
                (0L..6L).forEach {
                    val name = firstDay.plus(it).getDisplayName(TextStyle.SHORT, locale)
                    Txt(name, Modifier.weight(1f), 12, 700, palette.muted, TextAlign.Center, 1)
                }
            }
            // Without a budget the size compares with a usual day of the month
            val usual = daily ?: spending.values.filter { it.signum() > 0 }
                .let { if (it.isEmpty()) BigDecimal.ONE else it.fold(BigDecimal.ZERO, BigDecimal::add) / it.size.toBigDecimal() }
            val blanks = ((period.start.dayOfWeek.value - firstDay.value + 7) % 7)
            (List<LocalDate?>(blanks) { null } + spending.keys).chunked(7).forEach { week ->
                Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(2.dp)) {
                    week.forEach { date ->
                        if (date == null) Spacer(Modifier.weight(1f))
                        else DayCell(date, spending.getValue(date), daily, usual, date == day, Modifier.weight(1f)) { chosen = date.toEpochDay() }
                    }
                    repeat(7 - week.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (daily != null) {
                Legend(palette.soft, "Within budget")
                Legend(palette.overShape, "Over budget")
            }
            Txt("Bigger shape, more spent", size = 12, color = palette.muted)
        }
        Column {
            val list = data.on(day)
            val title = if (day == data.today) "Today, ${day.dayMonthLong}" else day.dayMonthLong
            GroupHeader(title, money.format(list.spent()), 16, Modifier.padding(bottom = 4.dp))
            if (list.isEmpty()) {
                val nav = LocalNav.current
                Txt("Nothing on this day.", Modifier.padding(vertical = 8.dp), 14, color = palette.muted)
                if (day <= data.today) BigButton("Add an expense", kind = ButtonKind.Second) { nav.open(Add(day = day.toLong())) }
            }
            list.forEach { TransactionRow(it, tile = 44.dp) }
        }
    }
}

@Composable
private fun Legend(color: Color, text: String) = Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
    Box(Modifier.size(10.dp).background(color, RoundedCornerShape(3.dp)))
    Txt(text, size = 12, color = palette.muted)
}

@Composable
private fun DayCell(
    date: LocalDate, spent: BigDecimal, daily: BigDecimal?, usual: BigDecimal, isChosen: Boolean, modifier: Modifier, onClick: () -> Unit
) {
    val isOver = daily != null && spent > daily
    val hasSpent = spent.signum() > 0
    val description = date.dayMonthLong + (if (hasSpent) ", ${money.format(spent)} spent" else ", nothing spent") +
        if (isOver) ", over budget" else ""
    Box(
        modifier.height(50.dp).clip(RoundedCornerShape(16.dp))
            .then(if (isChosen) Modifier.border(2.dp, palette.text, RoundedCornerShape(16.dp)) else Modifier)
            .clickable(onClick = onClick)
            .clearAndSetSemantics { contentDescription = description; selected = isChosen; onClick { onClick(); true } },
        Alignment.Center
    ) {
        if (hasSpent) Flower(shapeSize(spent, usual), if (isOver) palette.overShape else palette.soft)
        Txt(date.dayOfMonth.toString(), size = 14, weight = if (hasSpent) 700 else 500, color = if (hasSpent) palette.text else palette.muted)
    }
}

/** Grows with the square root of what was spent, so the area follows the amount. */
private fun shapeSize(spent: BigDecimal, usual: BigDecimal): Dp {
    val share = if (usual.signum() > 0) spent.toFloat() / usual.toFloat() else Float.MAX_VALUE
    return (16 + 16.6f * sqrt(share)).coerceAtMost(50f).dp
}

private val SWIPE_DISTANCE = 64.dp

/** A year of months, used by Calendar and Insights. */
@Composable
fun MonthPicker(data: AppData, selected: YearMonth, onDismiss: () -> Unit, onPick: (YearMonth?) -> Unit) {
    var year by remember { mutableIntStateOf(selected.year) }
    Sheet(null, onDismiss) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            RoundButton(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Previous year") { year-- }
            SectionTitle(year.toString(), Modifier.weight(1f).padding(horizontal = 8.dp), 20)
            val hasNext = year < data.today.year
            Box(Modifier.alpha(if (hasNext) 1f else 0.4f)) {
                RoundButton(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Next year") { if (hasNext) year++ }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            (1..12).chunked(3).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach {
                        val month = YearMonth.of(year, it)
                        val on = month == selected
                        Box(
                            Modifier.weight(1f).heightIn(min = 56.dp).clip(RoundedCornerShape(18.dp))
                                .background(if (on) palette.orange else palette.card)
                                .selectable(on) { onPick(month); onDismiss() },
                            Alignment.Center
                        ) { Txt(month.shortName, weight = 700, color = if (on) palette.onOrange else palette.text) }
                    }
                }
            }
        }
        BigButton("Go to today", Modifier.fillMaxWidth(), ButtonKind.Quiet) { onPick(null); onDismiss() }
    }
}
