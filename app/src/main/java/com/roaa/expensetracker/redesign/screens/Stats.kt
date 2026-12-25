package com.roaa.expensetracker.redesign.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.unit.dp
import com.roaa.expensetracker.redesign.LocalNav
import com.roaa.expensetracker.redesign.Transaction
import com.roaa.expensetracker.redesign.data.AppData
import com.roaa.expensetracker.redesign.data.day
import com.roaa.expensetracker.redesign.data.isCounted
import com.roaa.expensetracker.redesign.data.title
import com.roaa.expensetracker.redesign.logic.MonthStats
import com.roaa.expensetracker.redesign.logic.Period
import com.roaa.expensetracker.redesign.ui.*
import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import kotlin.math.roundToInt

private const val MONTHS = 6
private const val WEEK = 7

/** The numbers side of Insights. A card is left out when there is not enough to fill it. */
@Composable
fun StatsPage(data: AppData, period: Period, modifier: Modifier, onMonth: (YearMonth) -> Unit, onCalendar: () -> Unit) {
    val stats = remember(data, period) { data.stats(period) }
    Column(modifier.verticalScroll(rememberScrollState()).padding(bottom = tabBottomPadding), Arrangement.spacedBy(12.dp)) {
        Total(data, stats)
        QuickNumbers(data, stats, onCalendar)
        if (period.isMonth) LastMonths(data, stats, onMonth)
        Saved(data, stats)
        if (stats.spent.signum() > 0) SplitCard(
            "Fixed and everyday", "${percent(stats.fixed, stats.spent)}% goes to rent, EMI and bills",
            "Rent, EMI and bills" to stats.fixed, "Everyday spending" to stats.everyday
        )
        if (stats.daysGone >= WEEK && stats.everyday.signum() > 0) Weekdays(stats)
    }
}

private fun Period.inWords(today: LocalDate) = if (isMonth) "in ${label(today)}" else "from ${start.dayMonth} to ${end.dayMonth}"

private fun percent(part: BigDecimal, whole: BigDecimal) = (part.toFloat() / whole.toFloat() * 100).roundToInt()

@Composable
private fun CardTitle(title: String, sub: String?) {
    SectionTitle(title, size = 15)
    if (sub != null) Txt(sub, size = 12, weight = 500, color = palette.muted)
}

/** What the month will come to, or what it came to when it is over. */
@Composable
private fun Total(data: AppData, stats: MonthStats) {
    val period = stats.period
    val isOpen = period.isMonth && data.today in period
    if (isOpen && stats.expected == null) return
    val amount = stats.expected ?: stats.spent
    val budget = data.budgetFor(period)?.amount
    Panel {
        Txt(if (isOpen) "Expected by ${period.end.dayMonthLong}" else "Spent ${period.inWords(data.today)}", size = 13, weight = 500, color = palette.muted)
        Amount(money.format(amount), size = 34)
        if (budget == null) return@Panel
        val over = amount - budget
        Txt(
            "${money.format(over.abs())} ${if (over.signum() > 0) "over" else "under"} budget" + if (isOpen) " if you keep going like this" else "",
            size = 13, weight = 500, color = if (over.signum() > 0) palette.close else palette.income
        )
        Box(Modifier.padding(top = 16.dp, bottom = 8.dp)) {
            val share = { part: BigDecimal -> if (budget.signum() > 0) part.toFloat() / budget.toFloat() else 1f }
            Bar(share(amount), color = palette.quietBar)
            Bar(share(stats.spent), color = if (stats.spent > budget) palette.close else palette.orange, track = Color.Transparent)
        }
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
            Txt("${money.format(stats.spent)} ${if (isOpen) "so far" else "spent"}", size = 12, weight = 500, color = palette.muted)
            Txt("Budget ${money.format(budget)}", size = 12, weight = 500, color = palette.muted)
        }
    }
}

@Composable
private fun QuickNumbers(data: AppData, stats: MonthStats, onCalendar: () -> Unit) {
    val nav = LocalNav.current
    val isOpen = data.today in stats.period
    val biggest = data.inPeriod(stats.period).filter { it.isCounted }.maxByOrNull { it.transaction.amount }
    val tiles = buildList<@Composable (Modifier) -> Unit> {
        stats.averagePerDay?.let { average ->
            add { NumberTile(Lucide.Chart, "Average a day", money.format(average), stats.dailyBudget?.let { b -> "Budget is ${money.format(b)}" }, it) }
        }
        if (stats.dailyBudget != null && stats.daysGone > 0) add {
            val over = stats.daysOver
            NumberTile(
                Lucide.Check, "Days within budget", "${stats.daysGone - over} of ${stats.daysGone}",
                if (over == 0) "No day went over" else "$over ${if (over == 1) "day" else "days"} went over", it, onCalendar
            )
        }
        if (biggest != null) add {
            NumberTile(Lucide.Home, "Biggest expense", money.format(biggest.transaction.amount), "${biggest.title}, ${biggest.day.dayMonth}", it) {
                nav.open(Transaction(biggest.transaction.id))
            }
        }
        if (stats.daysGone > 0) add {
            val days = stats.daysWithNothing
            NumberTile(
                Lucide.CalendarDays, "Nothing spent", "$days ${if (days == 1) "day" else "days"}",
                "Out of ${stats.daysGone}" + if (isOpen) " so far" else "", it
            )
        }
    }
    tiles.chunked(2).forEach { row ->
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), Arrangement.spacedBy(12.dp)) {
            row.forEach { it(Modifier.weight(1f).fillMaxHeight()) }
            if (row.size == 1) Spacer(Modifier.weight(1f))
        }
    }
}

@Composable
private fun NumberTile(icon: ImageVector, name: String, value: String, sub: String?, modifier: Modifier, onClick: (() -> Unit)? = null) = Column(
    modifier.card().then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier).padding(16.dp)
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, Modifier.size(20.dp), palette.muted)
        Txt(name, size = 12, weight = 500, color = palette.muted, maxLines = 2)
    }
    Amount(value, size = 20)
    if (sub != null) Txt(sub, size = 12, weight = 500, color = palette.muted, maxLines = 2)
}

@Composable
private fun LastMonths(data: AppData, stats: MonthStats, onMonth: (YearMonth) -> Unit) {
    val period = stats.period
    val months = remember(data, period) {
        (MONTHS - 1 downTo 0).map { data.periodOf(period.month.minusMonths(it.toLong())) }.map { it to data.stats(it) }
            .dropWhile { it.second.spent.signum() == 0 }
    }
    if (months.size < 2) return
    val budget = data.budgetFor(period)?.amount
    val (before, last) = months[months.size - 2]
    // An open month is compared with the same day of the one before it
    val isOpen = data.today in period
    val until = if (isOpen) minOf(before.start.plusDays(stats.daysGone - 1L), before.end) else before.end
    val less = last.byDay.filterKeys { it <= until }.values.sumOf { it } - stats.spent
    val other = if (isOpen) "on ${until.dayMonthLong}" else "in ${before.label(data.today)}"
    Panel {
        CardTitle(
            "Last ${months.size} months",
            if (less.signum() == 0) "The same as $other" else "${money.format(less.abs())} ${if (less.signum() > 0) "less" else "more"} than $other"
        )
        Spacer(Modifier.height(12.dp))
        val bars = months.map { (month, its) ->
            val on = month == period
            ChartBar(
                its.spent.toFloat(), if (on) palette.orange else palette.quietBar, month.month.shortName, isStrong = on,
                spoken = "${month.label(data.today)}, ${money.format(its.spent)}"
            )
        }
        BarChart(bars, "Spending in the last ${months.size} months. " + bars.joinToString { it.spoken.orEmpty() }, 176.dp, 28.dp, limit = budget?.toFloat()) {
            onMonth(months[it].first.month)
        }
    }
}

@Composable
private fun Saved(data: AppData, stats: MonthStats) {
    val income = data.income(stats.period)
    if (income.signum() <= 0) return
    val saved = income - stats.spent
    val title = if (stats.period == data.period) "Saved this month" else "Saved ${stats.period.inWords(data.today)}"
    if (saved.signum() < 0) Panel { CardTitle(title, "Nothing. You spent ${money.format(-saved)} more than your income") }
    else SplitCard(title, "${money.format(saved)}, ${percent(saved, income)}% of your income", "Spent" to stats.spent, "Left from income" to saved)
}

/** One bar in two parts and what they stand for. */
@Composable
private fun SplitCard(title: String, sub: String, first: Pair<String, BigDecimal>, second: Pair<String, BigDecimal>) = Panel {
    CardTitle(title, sub)
    Row(Modifier.padding(vertical = 12.dp).fillMaxWidth().height(12.dp).clip(CircleShape), Arrangement.spacedBy(2.dp)) {
        listOf(first to palette.orange, second to palette.quietBar).filter { it.first.second.signum() > 0 }.forEach { (part, color) ->
            Box(Modifier.weight(part.second.toFloat()).fillMaxHeight().background(color))
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        LegendRow(palette.orange, first.first, money.format(first.second))
        LegendRow(palette.quietBar, second.first, money.format(second.second))
    }
}

@Composable
private fun Weekdays(stats: MonthStats) {
    val locale = LocalLocale.current.platformLocale
    val start = WeekFields.of(locale).firstDayOfWeek
    val most = stats.everydayByWeekday.maxBy { it.value }.key
    Panel {
        CardTitle("By weekday", "Everyday spending only. ${most.getDisplayName(TextStyle.FULL, locale)}s cost the most")
        Spacer(Modifier.height(12.dp))
        val bars = (0L..6L).map(start::plus).map { weekday ->
            val spent = stats.everydayByWeekday[weekday] ?: BigDecimal.ZERO
            val on = weekday == most
            ChartBar(
                spent.toFloat(), if (on) palette.orange else palette.quietBar, weekday.getDisplayName(TextStyle.SHORT, locale), money.format(spent), on
            )
        }
        BarChart(bars, "Everyday spending by weekday. " + bars.joinToString { "${it.below} ${it.above}" }, 136.dp, 28.dp, hasScale = false)
    }
}
