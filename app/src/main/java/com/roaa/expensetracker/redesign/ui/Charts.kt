package com.roaa.expensetracker.redesign.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.roaa.expensetracker.redesign.logic.Period
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow

/** Lines between the lowest and the highest number of a scale. */
private const val LINES = 3

private val LabelGap = 8.dp
private val BelowChart = 24.dp
private val AboveChart = 12.dp

/** The colors and texts that all charts share. */
private class Ink(val measurer: TextMeasurer, val line: Color, val strong: Color, val small: TextStyle, val bold: TextStyle) {
    fun small(text: String) = measurer.measure(text, small)
    fun bold(text: String) = measurer.measure(text, bold)
}

@Composable
private fun ink(): Ink {
    val small = TextStyle(color = palette.muted, fontSize = 12.sp, fontWeight = FontWeight(500), fontFamily = GoogleSans)
    return Ink(rememberTextMeasurer(), palette.line, palette.text, small, small.copy(color = palette.text, fontWeight = FontWeight(600)))
}

/** Three round steps up to at least [highest]. */
private fun scaleStep(highest: Float) = niceStep(highest / LINES)

/** Draws the lines and numbers of the scale and returns where the bars or the line can start. */
private fun DrawScope.drawScale(ink: Ink, step: Float, top: Float, bottom: Float): Float {
    val labels = (0..LINES).map { ink.small(compact(step * it)) }
    val end = labels.maxOf { it.size.width }.toFloat()
    val left = end + LabelGap.toPx()
    labels.forEachIndexed { i, label ->
        val at = bottom - (bottom - top) * i / LINES
        drawLine(ink.line, Offset(left, at), Offset(size.width, at), 1.dp.toPx())
        drawText(label, topLeft = Offset(end - label.size.width, at - label.size.height / 2))
    }
    return left
}

private fun DrawScope.drawLimit(ink: Ink, left: Float, at: Float) = drawLine(
    ink.strong, Offset(left, at), Offset(size.width, at), 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx()))
)

/** [below] and [above] are the texts around the bar. [spoken] is what a screen reader offers to open. */
class ChartBar(
    val value: Float, val color: Color, val below: String? = null, val above: String? = null, val isStrong: Boolean = false, val spoken: String? = null
)

/** Bars that start at zero and share one scale. [limit] is a dashed line. Labels that would cover each other are left out. */
@Composable
fun BarChart(
    bars: List<ChartBar>, description: String, height: Dp = 164.dp, barWidth: Dp = 40.dp, hasScale: Boolean = true, limit: Float? = null,
    isAboveBeside: Boolean = false, onTap: ((Int) -> Unit)? = null,
) {
    val ink = ink()
    val grown = growth()
    // Set while drawing, because it depends on the width of the numbers
    val start = remember { floatArrayOf(0f) }
    val tap by rememberUpdatedState(onTap)
    val actions = if (onTap == null) emptyList() else bars.mapIndexedNotNull { i, bar ->
        bar.spoken?.let { CustomAccessibilityAction(it) { onTap(i); true } }
    }
    Canvas(
        Modifier.fillMaxWidth().height(height).semantics { contentDescription = description; customActions = actions }
            .then(if (onTap == null) Modifier else Modifier.pointerInput(bars.size) {
                detectTapGestures {
                    val slot = (size.width - start[0]) / bars.size
                    if (it.x >= start[0]) tap?.invoke(((it.x - start[0]) / slot).toInt().coerceAtMost(bars.lastIndex))
                }
            })
    ) {
        val highest = maxOf(bars.maxOf { it.value }, limit ?: 0f)
        val step = scaleStep(highest)
        val max = if (hasScale) step * LINES else highest.coerceAtLeast(1f)
        val chartTop = if (hasScale) AboveChart.toPx() else 20.dp.toPx()
        val bottom = size.height - BelowChart.toPx()
        val left = if (hasScale) drawScale(ink, step, chartTop, bottom) else 0f
        start[0] = left
        fun y(value: Float) = bottom - (bottom - chartTop) * value / max
        val slot = (size.width - left) / bars.size
        val width = minOf(barWidth.toPx(), slot * 0.7f)
        val corner = CornerRadius(minOf(if (barWidth > 10.dp) 6.dp.toPx() else 2.dp.toPx(), width / 2))
        fun x(i: Int) = left + slot * (i + 0.5f)
        bars.forEachIndexed { i, bar ->
            if (bar.value > 0 || !hasScale) {
                val tall = ((bottom - y(bar.value)) * grown()).coerceAtLeast(3.dp.toPx())
                drawRoundRect(bar.color, Offset(x(i) - width / 2, bottom - tall), Size(width, tall), corner)
            }
        }
        if (limit != null) drawLimit(ink, left, y(limit))
        val taken = mutableListOf<Rect>()
        fun place(text: String, isStrong: Boolean, alpha: Float = 1f, at: (Size) -> Offset) {
            val label = if (isStrong) ink.bold(text) else ink.small(text)
            val area = Size(label.size.width.toFloat(), label.size.height.toFloat())
            val spot = Rect(at(area), area)
            if (taken.any { it.overlaps(spot) }) return
            taken += spot
            drawText(label, topLeft = spot.topLeft, alpha = alpha)
        }
        // The last day and the highest bar are never the ones that are left out
        bars.indices.sortedByDescending { it == bars.lastIndex }.forEach { i ->
            bars[i].below?.let { text ->
                place(text, bars[i].isStrong) { Offset((x(i) - it.width / 2).coerceIn(0f, size.width - it.width), bottom + 6.dp.toPx()) }
            }
        }
        bars.indices.sortedByDescending { bars[it].value }.forEach { i ->
            bars[i].above?.let { text ->
                place(text, hasScale || bars[i].isStrong, grown()) {
                    if (isAboveBeside) {
                        val right = x(i) + width / 2 + 5.dp.toPx()
                        Offset(if (right + it.width <= size.width) right else x(i) - width / 2 - 5.dp.toPx() - it.width, y(bars[i].value))
                    } else Offset((x(i) - it.width / 2).coerceIn(left, size.width - it.width), minOf(y(bars[i].value), bottom - 3.dp.toPx()) - it.height - 2.dp.toPx())
                }
            }
        }
    }
}

/** One thin bar for each day of [period]. [color] is asked for the days with spending. */
@Composable
fun DayChart(
    period: Period, byDay: Map<LocalDate, BigDecimal>, description: String, limit: BigDecimal? = null, height: Dp = 164.dp,
    highestLabel: String? = null, onTap: ((LocalDate) -> Unit)? = null, color: @Composable (LocalDate) -> Color
) {
    val days = remember(period) { generateSequence(period.start) { it.plusDays(1) }.takeWhile { it <= period.end }.toList() }
    val highest = byDay.maxByOrNull { it.value }
    val money = money
    val bars = days.mapIndexed { i, day ->
        val spent = byDay[day]
        val every = maxOf(7, days.size / 5)
        ChartBar(
            spent?.toFloat() ?: 0f, if (spent == null) Color.Transparent else color(day),
            if (i % every == 0 || i == days.lastIndex) (if (period.isMonth) day.dayOfMonth.toString() else day.dayMonth) else null,
            if (day == highest?.key) highestLabel ?: money.format(highest.value) else null,
            spoken = if (spent == null) null else "${day.dayMonthLong}, ${money.format(spent)}"
        )
    }
    BarChart(bars, description, height, 6.dp, limit = limit?.toFloat(), isAboveBeside = highestLabel != null, onTap = onTap?.let { { i -> if (days[i] in byDay) it(days[i]) } })
}

/** Total so far for each day up to today, against the [budget]. What is over it is drawn in red. */
@Composable
fun TotalChart(period: Period, today: LocalDate, byDay: Map<LocalDate, BigDecimal>, budget: BigDecimal) {
    val ink = ink()
    val grown = growth()
    val money = money
    val totals = remember(period, today, byDay) {
        generateSequence(period.start) { it.plusDays(1) }.takeWhile { it <= minOf(today, period.end) }
            .runningFold(BigDecimal.ZERO) { sum, day -> sum + (byDay[day] ?: BigDecimal.ZERO) }.drop(1).map { it.toFloat() }.toList()
    }
    val spent = byDay.values.sumOf { it }
    val isOver = spent > budget
    val (orange, red, card) = Triple(palette.orange, palette.overBar, palette.card)
    val description = "Running total in ${period.label(today)}: ${money.format(spent)}, ${if (isOver) "over" else "under"} the ${money.format(budget)} budget"
    Canvas(Modifier.fillMaxWidth().height(180.dp).semantics { contentDescription = description }) {
        val step = scaleStep(maxOf(totals.lastOrNull() ?: 0f, budget.toFloat()))
        val top = AboveChart.toPx()
        val bottom = size.height - BelowChart.toPx()
        val left = drawScale(ink, step, top, bottom)
        fun y(value: Float) = bottom - (bottom - top) * value / (step * LINES)
        val slot = (size.width - left) / period.days
        fun x(day: Int) = left + slot * (day + 0.5f)
        val limit = y(budget.toFloat())
        if (totals.isNotEmpty()) {
            val line = Path().apply { totals.forEachIndexed { i, total -> if (i == 0) moveTo(x(i), y(total)) else lineTo(x(i), y(total)) } }
            val area = Path().apply { addPath(line); lineTo(x(totals.lastIndex), bottom); lineTo(x(0), bottom); close() }
            fun draw(color: Color, from: Float, to: Float) = clipRect(right = left + (size.width - left) * grown(), top = from, bottom = to) {
                drawPath(area, color.copy(alpha = 0.12f))
                drawPath(line, color, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
            draw(orange, limit, size.height)
            if (isOver) draw(red, 0f, limit)
        }
        drawLimit(ink, left, limit)
        val name = ink.bold("Budget ${money.format(budget)}")
        val end = totals.lastOrNull()?.let { Offset(x(totals.lastIndex), y(it)) }
        val label = ink.bold(money.format(spent))
        val gap = 10.dp.toPx()
        val labelX = end?.let { if (it.x + gap + label.size.width <= size.width) it.x + gap else it.x - gap - label.size.width }
        val labelY = end?.let { (it.y - label.size.height / 2).coerceAtLeast(0f) }
        val labelSpot = if (labelX == null || labelY == null) null else Rect(Offset(labelX, labelY), Size(label.size.width.toFloat(), label.size.height.toFloat()))
        // Below its line, or at the left end when the total is in the way
        val nameSize = Size(name.size.width.toFloat(), name.size.height.toFloat())
        val nameY = limit + 4.dp.toPx()
        val nameSpot = Rect(Offset(size.width - nameSize.width, nameY), nameSize)
        val isBlocked = labelSpot?.overlaps(nameSpot) == true || (end != null && end.x > nameSpot.left && end.y < nameSpot.bottom)
        drawText(name, topLeft = Offset(if (isBlocked) left + 4.dp.toPx() else nameSpot.left, nameY))
        // Once the line has arrived
        if (end != null && labelSpot != null && left + (size.width - left) * grown() >= end.x) {
            drawCircle(card, 6.dp.toPx(), end)
            drawCircle(if (isOver) red else orange, 4.dp.toPx(), end)
            drawText(label, topLeft = labelSpot.topLeft)
        }
        var free = size.width
        ((0 until period.days step 7).filter { it < period.days - 3 } + (period.days - 1)).reversed().forEach { day ->
            val text = ink.small(period.start.plusDays(day.toLong()).dayOfMonth.toString())
            val at = (x(day) - text.size.width / 2).coerceAtMost(size.width - text.size.width)
            if (at + text.size.width <= free) {
                drawText(text, topLeft = Offset(at, bottom + 6.dp.toPx()))
                free = at - 4.dp.toPx()
            }
        }
    }
}

/** Ring of [shares], with small gaps in between and [content] in the middle. */
@Composable
fun Ring(shares: List<Pair<Float, Color>>, description: String, content: @Composable ColumnScope.() -> Unit) = Box(Modifier.size(144.dp), Alignment.Center) {
    val grown = growth()
    Canvas(Modifier.fillMaxSize().semantics { contentDescription = description }) {
        val width = 21.6.dp.toPx()
        val total = shares.sumOf { it.first.toDouble() }.toFloat()
        val gap = if (shares.size > 1) 2f else 0f
        var from = -90f
        shares.forEach { (share, color) ->
            val part = 360f * grown() * share / total
            drawArc(
                color, from, (part - gap).coerceAtLeast(0.5f), false, Offset(width / 2 + 7.dp.toPx(), width / 2 + 7.dp.toPx()),
                Size(size.width - width - 14.dp.toPx(), size.height - width - 14.dp.toPx()), style = Stroke(width)
            )
            from += part
        }
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally, content = content)
}

/** What a color stands for, with its value on the right. */
@Composable
fun LegendRow(color: Color, name: String, value: String, valueColor: Color = palette.text, weight: Int = 600) = Row(
    Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically
) {
    Box(Modifier.size(8.dp).background(color, CircleShape))
    Txt(name, Modifier.weight(1f), 13, 500, maxLines = 1)
    Amount(value, size = 13, color = valueColor, weight = weight)
}

/** Rounds up to 1, 1.5, 2, 3, 4 or 5 times a power of ten. */
private fun niceStep(value: Float): Float {
    val power = 10f.pow(floor(log10(value.coerceAtLeast(0.01f))))
    return listOf(1f, 1.5f, 2f, 3f, 4f, 5f, 10f).first { it * power >= value * 0.999f } * power
}

private fun compact(value: Float): String {
    fun short(by: Float, letter: String) = (value / by).toBigDecimal().setScale(1, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString() + letter
    return when {
        value >= 1_000_000 -> short(1_000_000f, "m")
        value >= 1_000 -> short(1_000f, "k")
        value == ceil(value) -> value.toLong().toString()
        else -> value.toString()
    }
}
