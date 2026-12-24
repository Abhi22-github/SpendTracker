package com.roaa.expensetracker.redesign.screens

import android.animation.ValueAnimator
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.unit.dp
import com.roaa.expensetracker.R
import com.roaa.expensetracker.redesign.Add
import com.roaa.expensetracker.redesign.AppModel
import com.roaa.expensetracker.redesign.EditBudget
import com.roaa.expensetracker.redesign.Features
import com.roaa.expensetracker.redesign.LocalNav
import com.roaa.expensetracker.redesign.Review
import com.roaa.expensetracker.redesign.Search
import com.roaa.expensetracker.redesign.SettingsHome
import com.roaa.expensetracker.redesign.Tab
import com.roaa.expensetracker.redesign.data.AppData
import com.roaa.expensetracker.redesign.data.day
import com.roaa.expensetracker.redesign.data.isCounted
import com.roaa.expensetracker.redesign.data.spent
import com.roaa.expensetracker.redesign.logic.BudgetStatus
import com.roaa.expensetracker.redesign.ui.Amount
import com.roaa.expensetracker.redesign.ui.Bar
import com.roaa.expensetracker.redesign.ui.BigButton
import com.roaa.expensetracker.redesign.ui.ButtonKind
import com.roaa.expensetracker.redesign.ui.Flower
import com.roaa.expensetracker.redesign.ui.GroupHeader
import com.roaa.expensetracker.redesign.ui.Panel
import com.roaa.expensetracker.redesign.ui.RoundButton
import com.roaa.expensetracker.redesign.ui.SidePadding
import com.roaa.expensetracker.redesign.ui.TabHeader
import com.roaa.expensetracker.redesign.ui.TransactionRow
import com.roaa.expensetracker.redesign.ui.Txt
import com.roaa.expensetracker.redesign.ui.dayMonth
import com.roaa.expensetracker.redesign.ui.dayMonthLong
import com.roaa.expensetracker.redesign.ui.label
import com.roaa.expensetracker.redesign.ui.money
import com.roaa.expensetracker.redesign.ui.palette
import com.roaa.expensetracker.redesign.ui.relative
import com.roaa.expensetracker.redesign.ui.tabBottomPadding
import kotlinx.coroutines.delay
import java.math.BigDecimal
import java.time.LocalDate
import java.time.format.TextStyle
import java.time.temporal.WeekFields

@Composable
fun HomeTab(data: AppData, model: AppModel) {
    val nav = LocalNav.current
    val status = data.status()
    val days = remember(data) { data.inPeriod(data.period).groupBy { it.day }.toList() }
    val crossedAt = remember(data) { if (status.isOver) transactionThatCrossed(data, status) else null }
    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = SidePadding, end = SidePadding, top = 12.dp, bottom = tabBottomPadding),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            TabHeader(data.period.label(data.today)) {
                if (data.transactions.isNotEmpty()) RoundButton(Icons.Filled.Search, "Search") { nav.open(Search) }
                RoundButton(Icons.Outlined.Settings, "Settings") { nav.open(SettingsHome) }
            }
        }
        item { if (status.isOver) OverCard(status, data.today) else LeftCard(status, data) { model.tab.value = Tab.Budget } }
        if (status.isOver) item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BigButton("Edit budget", Modifier.weight(1f)) { nav.open(EditBudget) }
                BigButton("See why", Modifier.weight(1f), ButtonKind.Second) { model.tab.value = Tab.Budget }
            }
        }
        if (Features.bankMessages && data.pending.isNotEmpty()) item { PendingBanner(data) }
        if (data.transactions.isEmpty()) item { FirstDay() } else if (!status.isOver) item { WeekCard(data) }
        items(days, key = { (day, _) -> day.toEpochDay() }) { (day, list) ->
            Column {
                GroupHeader(day.relative(data.today), money.format(list.spent()), if (status.isOver) 16 else 14)
                list.forEach {
                    val sub = if (!status.isOver) null
                    else it.category.categoryName + if (it.transaction.id == crossedAt) ". Took you over" else ""
                    TransactionRow(it, sub)
                }
            }
        }
    }
}

/** Id of the expense that brought the total above the budget. */
private fun transactionThatCrossed(data: AppData, status: BudgetStatus): Long? {
    var total = BigDecimal.ZERO
    return data.inPeriod(data.period).asReversed().filter { it.isCounted }
        .firstOrNull { total += it.transaction.amount; total > status.budget }?.transaction?.id
}

@Composable
private fun HeroCard(color: Color, shape: Color, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) = Box(
    Modifier.fillMaxWidth().clip(RoundedCornerShape(32.dp)).background(color)
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
) {
    Flower(180.dp, shape, Modifier.align(Alignment.TopEnd).offset(52.dp, (-56).dp))
    Column(Modifier.fillMaxWidth().padding(20.dp), content = content)
}

@Composable
private fun LeftCard(status: BudgetStatus, data: AppData, onClick: () -> Unit) = HeroCard(palette.orange, palette.orangeTrack, onClick) {
    val hasBudget = status.budget != null
    Txt(if (hasBudget) "Left to spend" else "Spent this month", size = 14, color = palette.onOrangeMuted)
    Amount(money.format(if (hasBudget) status.left else status.spent), size = 52, color = palette.onOrange)
    if (status.budget == null) return@HeroCard
    val perDay = money.format(status.perDay ?: BigDecimal.ZERO)
    Txt(
        when {
            data.transactions.isEmpty() -> "$perDay a day until ${status.period.end.dayMonthLong}"
            status.daysLeft == 1 -> "$perDay for today, the last day"
            else -> "About $perDay a day, today included"
        }, size = 14, color = palette.onOrange
    )
    Bar(status.spentShare, 8.dp, palette.onOrange, palette.orangeTrack, Modifier.padding(top = 14.dp, bottom = 8.dp))
    val spent = if (data.transactions.isEmpty()) "Nothing spent" else "${money.format(status.spent)} spent"
    Txt("$spent of ${money.format(status.budget)}", size = 12, color = palette.onOrangeMuted)
}

@Composable
private fun OverCard(status: BudgetStatus, today: LocalDate) = HeroCard(palette.overCard, palette.overShape.copy(alpha = 0.35f)) {
    val color = palette.onOverCard
    Txt("Over budget by", size = 14, color = color)
    Amount(money.format(status.over), size = 52, color = color)
    val days = status.period.daysAfter(today)
    val name = status.period.label(today)
    Txt(
        when (days) {
            0 -> "Today is the last day of $name"
            1 -> "1 day of $name still to go"
            else -> "$days days of $name still to go"
        }, size = 14, color = color
    )
    // The bar is everything spent, and the line on it is where the budget ended
    Box(Modifier.padding(top = 14.dp, bottom = 8.dp).fillMaxWidth().height(16.dp), Alignment.CenterStart) {
        Bar(1f, 8.dp, color, color)
        Box(Modifier.fillMaxWidth(1f / status.spentShare.coerceAtLeast(1f)).height(16.dp), Alignment.CenterEnd) {
            Box(Modifier.width(3.dp).fillMaxHeight().background(palette.overShape))
        }
    }
    Txt("${money.format(status.spent)} spent of ${money.format(status.budget ?: BigDecimal.ZERO)}", size = 12, color = color)
}

@Composable
private fun PendingBanner(data: AppData) {
    val nav = LocalNav.current
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(palette.soft).clickable { nav.open(Review) }
            .heightIn(min = 60.dp).padding(horizontal = 14.dp, vertical = 8.dp),
        Arrangement.spacedBy(12.dp), Alignment.CenterVertically
    ) {
        Icon(Icons.AutoMirrored.Filled.Message, null, Modifier.size(24.dp), palette.onSoft)
        val count = data.pending.size
        Txt("$count new ${if (count == 1) "expense" else "expenses"} to check", Modifier.weight(1f), weight = 700, color = palette.onSoft)
        Amount(money.format(data.pending.sumOf { it.amount }), color = palette.onSoft)
    }
}

@Composable
private fun WeekCard(data: AppData) = Panel {
    val first = data.today.with(WeekFields.of(LocalLocale.current.platformLocale).dayOfWeek(), 1)
    val week = (0L..6L).map { first.plusDays(it) }.map { it to data.on(it).spent() }
    val most = week.maxOf { it.second }
    GroupHeader("This week", money.format(week.sumOf { it.second }))
    Row(Modifier.fillMaxWidth().padding(top = 14.dp), Arrangement.SpaceBetween) {
        week.forEach { (day, spent) ->
            val isToday = day == data.today
            val description = "${day.dayMonth}, ${if (spent.signum() == 0) "nothing" else money.format(spent)} spent"
            Column(
                Modifier.clearAndSetSemantics { contentDescription = description },
                Arrangement.spacedBy(6.dp), Alignment.CenterHorizontally
            ) {
                Box(Modifier.height(52.dp), Alignment.BottomCenter) {
                    val height = if (spent.signum() == 0) 4.dp else (52 * spent.toFloat() / most.toFloat()).dp.coerceAtLeast(6.dp)
                    val color = if (spent.signum() == 0) palette.field else if (isToday) palette.orange else palette.quietBar
                    Box(Modifier.size(28.dp, height).background(color, RoundedCornerShape(6.dp)))
                }
                Txt(
                    day.dayOfWeek.getDisplayName(TextStyle.NARROW, LocalLocale.current.platformLocale), size = 12,
                    weight = if (isToday) 800 else 600, color = if (isToday) palette.text else palette.muted
                )
            }
        }
    }
}

@Composable
private fun FirstDay() {
    val nav = LocalNav.current
    Column(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Image(painterResource(if (palette.isDark) R.drawable.redesign_whale_dark else R.drawable.redesign_whale), null, Modifier.size(248.dp, 187.dp))
        Txt("Nothing spent yet", Modifier.padding(top = 16.dp), 20, 700)
        val fromBank = if (Features.bankMessages) ", or wait for one from your bank" else ""
        Txt("Add your first expense$fromBank.", Modifier.padding(top = 4.dp, bottom = 20.dp), 14, color = palette.muted, align = TextAlign.Center)
        BigButton("Add an expense", Modifier.fillMaxWidth()) { nav.open(Add()) }
    }
}

/** Grey blocks in the layout of Home. They only show when loading takes longer than a moment. */
@Composable
fun HomeLoading() {
    var isSlow by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { delay(SLOW_MILLIS); isSlow = true }
    if (!isSlow) return
    val pulse = if (!ValueAnimator.areAnimatorsEnabled()) 1f else rememberInfiniteTransition(label = "loading")
        .animateFloat(1f, 0.5f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "pulse").value
    Column(
        Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = SidePadding).padding(top = 72.dp).alpha(pulse)
            .semantics { contentDescription = "Loading" },
        Arrangement.spacedBy(16.dp)
    ) {
        Block(Modifier.fillMaxWidth().height(196.dp), 32)
        Block(Modifier.fillMaxWidth().height(60.dp), 20)
        Block(Modifier.padding(top = 8.dp).fillMaxWidth(0.4f).height(16.dp))
        repeat(5) {
            Row(Modifier.height(44.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                Block(Modifier.size(44.dp), 15)
                Column(Modifier.weight(1f), Arrangement.spacedBy(8.dp)) {
                    Block(Modifier.fillMaxWidth(0.55f).height(14.dp))
                    Block(Modifier.fillMaxWidth(0.35f).height(10.dp))
                }
                Block(Modifier.size(56.dp, 14.dp))
            }
        }
    }
}

@Composable
private fun Block(modifier: Modifier, radius: Int = 8) = Box(modifier.background(palette.field, RoundedCornerShape(radius.dp)))

private const val SLOW_MILLIS = 200L
