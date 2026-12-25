package com.roaa.expensetracker.redesign.screens

import androidx.compose.animation.animateContentSize
import com.roaa.expensetracker.redesign.ui.part
import android.animation.ValueAnimator
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.roaa.expensetracker.redesign.Add
import com.roaa.expensetracker.redesign.AppModel
import com.roaa.expensetracker.redesign.EditBudget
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
import com.roaa.expensetracker.redesign.ui.CardShape
import com.roaa.expensetracker.redesign.ui.EmptyState
import com.roaa.expensetracker.redesign.ui.LineTile
import com.roaa.expensetracker.redesign.ui.Lucide
import com.roaa.expensetracker.redesign.ui.Panel
import com.roaa.expensetracker.redesign.ui.RoundButton
import com.roaa.expensetracker.redesign.ui.RowGroup
import com.roaa.expensetracker.redesign.ui.SectionTitle
import com.roaa.expensetracker.redesign.ui.SettingRow
import com.roaa.expensetracker.redesign.ui.SidePadding
import com.roaa.expensetracker.redesign.ui.TabHeader
import com.roaa.expensetracker.redesign.ui.TransactionGroup
import com.roaa.expensetracker.redesign.ui.Txt
import com.roaa.expensetracker.redesign.ui.dayMonth
import com.roaa.expensetracker.redesign.ui.dayMonthLong
import com.roaa.expensetracker.redesign.ui.label
import com.roaa.expensetracker.redesign.ui.money
import com.roaa.expensetracker.redesign.ui.palette
import com.roaa.expensetracker.redesign.ui.relative
import com.roaa.expensetracker.redesign.ui.tabBottomPadding
import java.math.BigDecimal
import java.time.LocalDate
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import kotlinx.coroutines.delay

@Composable
fun HomeTab(data: AppData, model: AppModel) {
    val nav = LocalNav.current
    val status = data.status()
    val days = remember(data) { data.inPeriod(data.period).groupBy { it.day }.toList() }
    val crossedAt = remember(data) { if (status.isOver) transactionThatCrossed(data, status) else null }
    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = SidePadding, end = SidePadding, top = 16.dp, bottom = tabBottomPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            TabHeader(data.period.label(data.today)) {
                if (data.transactions.isNotEmpty()) RoundButton(Lucide.Search, "Search") { nav.open(Search) }
                RoundButton(Lucide.Settings, "Settings") { nav.open(SettingsHome) }
            }
        }
        val openBudget = { model.tab.value = Tab.Budget }
        item { if (status.isOver) OverCard(status, data.today, openBudget) else LeftCard(status, data, openBudget) }
        if (status.isOver) item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BigButton("Edit budget", Modifier.weight(1f)) { nav.open(EditBudget) }
                BigButton("See why", Modifier.weight(1f), ButtonKind.Second, onClick = openBudget)
            }
        }
        if (data.pending.isNotEmpty()) item { PendingBanner(data) }
        if (data.transactions.isEmpty()) item { FirstDay(data.settings.readMessages) } else if (!status.isOver) item { WeekCard(data) }
        items(days, key = { (day, _) -> day.toEpochDay() }) { (day, list) ->
            // A new expense makes room for itself, and a deleted one closes its gap
            Box(Modifier.animateItem().animateContentSize(part())) {
                TransactionGroup(day.relative(data.today), money.format(list.spent()), list) {
                    if (it.transaction.id == crossedAt) "Took you over" else it.category.categoryName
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

/** The only dark card in the app. */
@Composable
private fun HeroCard(title: String, amount: String, amountColor: Color, text: String?, onClick: () -> Unit, content: @Composable ColumnScope.() -> Unit) = Column(
    Modifier.fillMaxWidth().clip(CardShape).background(palette.hero).clickable(onClick = onClick).padding(16.dp)
) {
    Txt(title, size = 13, weight = 500, color = palette.heroMuted)
    Amount(amount, size = 34, color = amountColor)
    if (text != null) Txt(text, size = 13, weight = 500, color = palette.heroMuted)
    content()
}

@Composable
private fun HeroBar(share: Float, color: Color, spent: String, budget: BigDecimal) {
    Bar(share, color = color, track = palette.heroTrack, modifier = Modifier.padding(top = 16.dp, bottom = 8.dp))
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
        Txt(spent, size = 12, weight = 500, color = palette.heroMuted)
        Txt("of ${money.format(budget)}", size = 12, weight = 500, color = palette.heroMuted)
    }
}

@Composable
private fun LeftCard(status: BudgetStatus, data: AppData, onClick: () -> Unit) {
    val budget = status.budget ?: return HeroCard("Spent this month", money.format(status.spent), Color.White, null, onClick) {}
    val perDay = money.format(status.perDay ?: BigDecimal.ZERO)
    val text = when {
        data.transactions.isEmpty() -> "$perDay a day until ${status.period.end.dayMonthLong}"
        status.daysLeft == 1 -> "$perDay for today, the last day"
        else -> "About $perDay a day, today included"
    }
    HeroCard("Left to spend", money.format(status.left), Color.White, text, onClick) {
        HeroBar(status.spentShare, palette.orange, if (data.transactions.isEmpty()) "Nothing spent" else "${money.format(status.spent)} spent", budget)
    }
}

@Composable
private fun OverCard(status: BudgetStatus, today: LocalDate, onClick: () -> Unit) {
    val name = status.period.label(today)
    val text = when (val days = status.period.daysAfter(today)) {
        0 -> "Today is the last day of $name"
        1 -> "1 day of $name still to go"
        else -> "$days days of $name still to go"
    }
    HeroCard("Over budget by", money.format(status.over), palette.heroOver, text, onClick) {
        HeroBar(1f, palette.heroOverBar, "${money.format(status.spent)} spent", status.budget ?: BigDecimal.ZERO)
    }
}

@Composable
private fun PendingBanner(data: AppData) {
    val nav = LocalNav.current
    val count = data.pending.size
    val incomes = data.pending.count(data::isIncome)
    val what = if (incomes == 0) (if (count == 1) "expense" else "expenses") else if (incomes == count) "income" else "payments"
    RowGroup(listOf {
        SettingRow(
            null, "$count new $what to check",
            // Money in and out do not add up to one amount
            value = if (incomes in 1..<count) null else (if (incomes > 0) "+" else "") + money.format(data.pending.sumOf { it.amount }),
            leading = { LineTile(Lucide.Message, palette.soft, palette.onSoft) }
        ) { nav.open(Review()) }
    })
}

@Composable
private fun WeekCard(data: AppData) = Panel {
    val first = data.today.with(WeekFields.of(LocalLocale.current.platformLocale).dayOfWeek(), 1)
    val week = (0L..6L).map { first.plusDays(it) }.map { it to data.on(it).spent() }
    val most = week.maxOf { it.second }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        SectionTitle("This week", Modifier.weight(1f), 15)
        Amount(money.format(week.sumOf { it.second }), size = 13, color = palette.muted, weight = 500)
    }
    Row(Modifier.fillMaxWidth().padding(top = 12.dp), Arrangement.SpaceBetween) {
        week.forEach { (day, spent) ->
            val isToday = day == data.today
            val description = "${day.dayMonth}, ${if (spent.signum() == 0) "nothing" else money.format(spent)} spent"
            Column(
                Modifier.clearAndSetSemantics { contentDescription = description },
                Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally
            ) {
                Box(Modifier.height(48.dp), Alignment.BottomCenter) {
                    val height = if (spent.signum() == 0) 4.dp else (48 * spent.toFloat() / most.toFloat()).dp.coerceAtLeast(8.dp)
                    val color = if (spent.signum() == 0) palette.track else if (isToday) palette.orange else palette.quietBar
                    Box(Modifier.size(32.dp, height).background(color, RoundedCornerShape(height.coerceAtMost(16.dp) / 2)))
                }
                Txt(
                    day.dayOfWeek.getDisplayName(TextStyle.NARROW, LocalLocale.current.platformLocale), size = 12,
                    weight = if (isToday) 600 else 500, color = if (isToday) palette.text else palette.muted
                )
            }
        }
    }
}

@Composable
private fun FirstDay(readsMessages: Boolean) {
    val nav = LocalNav.current
    val fromBank = if (readsMessages) ", or wait for one from your bank" else ""
    EmptyState(Lucide.Wallet, "Nothing spent yet", "Add your first expense$fromBank.", "Add an expense", Modifier.padding(top = 72.dp)) { nav.open(Add()) }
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
        Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = SidePadding).padding(top = 76.dp).alpha(pulse)
            .semantics { contentDescription = "Loading" },
        Arrangement.spacedBy(12.dp)
    ) {
        Panel {
            Block(Modifier.fillMaxWidth(0.3f).height(11.dp))
            Block(Modifier.padding(vertical = 10.dp).fillMaxWidth(0.55f).height(30.dp), 12)
            Block(Modifier.fillMaxWidth(0.6f).height(11.dp))
            Block(Modifier.padding(top = 16.dp).fillMaxWidth().height(6.dp))
        }
        Panel { Block(Modifier.fillMaxWidth(0.6f).height(14.dp)) }
        Panel(spacing = 12.dp) {
            Block(Modifier.fillMaxWidth(0.25f).height(12.dp))
            Block(Modifier.fillMaxWidth().height(52.dp), 12)
        }
        repeat(2) {
            RowGroup(List(2) {
                {
                    Row(Modifier.height(56.dp).padding(horizontal = 16.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                        Block(Modifier.size(40.dp), 12)
                        Column(Modifier.weight(1f), Arrangement.spacedBy(8.dp)) {
                            Block(Modifier.fillMaxWidth(0.55f).height(12.dp))
                            Block(Modifier.fillMaxWidth(0.35f).height(9.dp))
                        }
                        Block(Modifier.size(48.dp, 12.dp))
                    }
                }
            })
        }
    }
}

@Composable
private fun Block(modifier: Modifier, radius: Int = 8) = Box(modifier.background(palette.track, RoundedCornerShape(radius.dp)))

private const val SLOW_MILLIS = 200L
