package com.roaa.expensetracker.redesign.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.roaa.expensetracker.redesign.CategoryDetail
import com.roaa.expensetracker.redesign.EditCategory
import com.roaa.expensetracker.redesign.LocalNav
import com.roaa.expensetracker.redesign.data.AppData
import com.roaa.expensetracker.redesign.data.day
import com.roaa.expensetracker.redesign.data.isCounted
import com.roaa.expensetracker.redesign.data.spent
import com.roaa.expensetracker.redesign.logic.Period
import com.roaa.expensetracker.redesign.ui.Amount
import com.roaa.expensetracker.redesign.ui.Bar
import com.roaa.expensetracker.redesign.ui.GoogleSans
import com.roaa.expensetracker.redesign.ui.Lucide
import com.roaa.expensetracker.redesign.ui.Panel
import com.roaa.expensetracker.redesign.ui.RoundButton
import com.roaa.expensetracker.redesign.ui.SectionTitle
import com.roaa.expensetracker.redesign.ui.SubScreen
import com.roaa.expensetracker.redesign.ui.TransactionGroup
import com.roaa.expensetracker.redesign.ui.Txt
import com.roaa.expensetracker.redesign.ui.dayMonthLong
import com.roaa.expensetracker.redesign.ui.label
import com.roaa.expensetracker.redesign.ui.money
import com.roaa.expensetracker.redesign.ui.palette
import com.roaa.expensetracker.redesign.ui.relative
import com.roaa.expensetracker.utilities.Constants.EXPENSE
import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import kotlin.math.ceil
import kotlin.math.log10
import kotlin.math.pow

@Composable
fun CategoryDetailScreen(data: AppData, route: CategoryDetail) {
    val nav = LocalNav.current
    val category = data.category(route.id) ?: return
    val period = data.periodOf(YearMonth.of(route.month / 100, route.month % 100))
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
                status.budget == null -> (if (period == data.period) "Spent this month" else "Spent in $name") to status.spent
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
            DayChart(category.categoryName, period, byDay)
        }
        val kind = if (isExpense) "expense" else "entry"
        val many = if (isExpense) "expenses" else "entries"
        TransactionGroup(
            if (list.isEmpty()) "Nothing in $name yet" else "${list.size} ${if (list.size == 1) kind else many}",
            if (list.isEmpty()) null else money.format(list.sumOf { it.transaction.amount }), list
        ) { it.day.relative(data.today) }
    }
}

/** Bars per day of [period] with round numbers on the scale. The highest bar has its amount above it. */
@Composable
private fun DayChart(name: String, period: Period, byDay: Map<LocalDate, BigDecimal>) {
    val measurer = rememberTextMeasurer()
    val money = money
    val highest = byDay.maxBy { it.value }
    val step = niceStep(highest.value.toFloat() / LINES)
    val top = step * LINES
    val small = TextStyle(color = palette.muted, fontSize = 12.sp, fontWeight = FontWeight(500), fontFamily = GoogleSans)
    val (bar, line, strong) = Triple(palette.orange, palette.line, small.copy(color = palette.text, fontWeight = FontWeight(600)))
    val description = "$name by day in ${period.label(highest.key)}. Highest is ${money.format(highest.value)} on ${highest.key.dayMonthLong}"
    Canvas(Modifier.fillMaxWidth().padding(top = 12.dp).height(170.dp).semantics { contentDescription = description }) {
        val labels = (0..LINES).map { measurer.measure(compact(step * it), small) }
        val left = labels.maxOf { it.size.width } + 10.dp.toPx()
        val chartTop = 20.dp.toPx()
        val bottom = size.height - 24.dp.toPx()
        fun y(value: Float) = bottom - (bottom - chartTop) * value / top
        labels.forEachIndexed { i, label ->
            val at = y(step * i)
            drawLine(line, Offset(left, at), Offset(size.width, at), 1.dp.toPx())
            drawText(label, topLeft = Offset(left - 10.dp.toPx() - label.size.width, at - label.size.height / 2))
        }
        val slot = (size.width - left) / period.days
        val width = (slot * 0.7f).coerceAtMost(8.dp.toPx())
        fun x(day: LocalDate) = left + slot * (ChronoUnit.DAYS.between(period.start, day) + 0.5f)
        byDay.forEach { (day, amount) ->
            val at = y(amount.toFloat())
            drawRoundRect(bar, Offset(x(day) - width / 2, at), Size(width, bottom - at), CornerRadius(3.dp.toPx()))
        }
        val most = measurer.measure(money.format(highest.value), strong)
        drawText(most, topLeft = Offset(
            (x(highest.key) - most.size.width / 2).coerceIn(left, size.width - most.size.width), y(highest.value.toFloat()) - most.size.height - 2.dp.toPx()
        ))
        (listOf(0L, 7L, 14L, 21L).map { period.start.plusDays(it) } + period.end).forEach { day ->
            val label = measurer.measure(day.dayOfMonth.toString(), small)
            drawText(label, topLeft = Offset((x(day) - label.size.width / 2).coerceAtMost(size.width - label.size.width), bottom + 6.dp.toPx()))
        }
    }
}

private const val LINES = 3

/** Rounds up to 1, 1.5, 2, 3 or 5 times a power of ten. */
private fun niceStep(value: Float): Float {
    val power = 10f.pow(kotlin.math.floor(log10(value.coerceAtLeast(0.01f))))
    return listOf(1f, 1.5f, 2f, 3f, 5f, 10f).first { it * power >= value * 0.999f } * power
}

private fun compact(value: Float): String = when {
    value >= 1000 && value % 100 == 0f -> "${(value / 1000).toBigDecimal().stripTrailingZeros().toPlainString()}K"
    value == ceil(value) -> value.toLong().toString()
    else -> value.toString()
}
