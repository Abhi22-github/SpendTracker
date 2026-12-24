package com.roaa.expensetracker.redesign.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.roaa.expensetracker.model.CategoryClass
import com.roaa.expensetracker.redesign.Bills
import com.roaa.expensetracker.redesign.CategoryDetail
import com.roaa.expensetracker.redesign.EditBudget
import com.roaa.expensetracker.redesign.Goals
import com.roaa.expensetracker.redesign.LocalNav
import com.roaa.expensetracker.redesign.data.AppData
import com.roaa.expensetracker.redesign.data.day
import com.roaa.expensetracker.redesign.logic.BudgetStatus
import com.roaa.expensetracker.redesign.ui.Bar
import com.roaa.expensetracker.redesign.ui.EmptyState
import com.roaa.expensetracker.redesign.ui.IconTile
import com.roaa.expensetracker.redesign.ui.RoundButton
import com.roaa.expensetracker.redesign.ui.SectionTitle
import com.roaa.expensetracker.redesign.ui.SidePadding
import com.roaa.expensetracker.redesign.ui.TabHeader
import com.roaa.expensetracker.redesign.ui.Txt
import com.roaa.expensetracker.redesign.ui.label
import com.roaa.expensetracker.redesign.ui.money
import com.roaa.expensetracker.redesign.ui.palette
import com.roaa.expensetracker.redesign.ui.tabBottomPadding
import com.roaa.expensetracker.utilities.Constants.EXPENSE
import java.math.BigDecimal
import kotlin.math.roundToInt

@Composable
fun BudgetTab(data: AppData) {
    val nav = LocalNav.current
    val status = data.status()
    if (status.budget == null) return Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = SidePadding).padding(top = 12.dp)) {
        TabHeader("Budget")
        EmptyState(
            Icons.Outlined.AccountBalanceWallet, "No budget yet", "Set one number for the month and Home shows what you can still spend.",
            "Set a budget", Modifier.weight(1f).padding(bottom = tabBottomPadding)
        ) { nav.open(EditBudget) }
    }
    Column(
        Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState())
            .padding(start = SidePadding, end = SidePadding, top = 12.dp, bottom = tabBottomPadding),
        Arrangement.spacedBy(20.dp)
    ) {
        TabHeader("Budget") { RoundButton(Icons.Filled.Edit, "Edit budget") { nav.open(EditBudget) } }
        Overview(status, status.budget)
        Row(Modifier.height(IntrinsicSize.Min), Arrangement.spacedBy(12.dp)) {
            val month = data.billsPeriod
            val due = data.dueIn(month, EXPENSE)
            LinkCard(
                Icons.Filled.Autorenew, "Bills",
                if (data.bills.isEmpty()) "None added yet" else "${money.format(due)} due in ${month.label(data.today)}", Modifier.weight(1f)
            ) { nav.open(Bills) }
            LinkCard(
                Icons.Filled.Flag, "Goals",
                if (data.goals.isEmpty()) "None added yet"
                else "${money.format(data.goals.sumOf { data.savedFor(it.id) })} saved in ${data.goals.size}", Modifier.weight(1f)
            ) { nav.open(Goals) }
        }
        Limits(data)
    }
}

@Composable
private fun Overview(status: BudgetStatus, budget: BigDecimal) = Column {
    SectionTitle(
        when {
            status.isOver -> "You are over budget"
            status.isOnTrack -> "You are on track"
            else -> "You are spending faster than planned"
        }, size = 28
    )
    val spent = (status.spentShare.coerceAtMost(MAX_SHARE) * 100).roundToInt()
    val gone = (status.goneShare * 100).roundToInt()
    Txt("$spent% spent with $gone% of ${status.period.label(status.today)} gone", Modifier.padding(top = 4.dp, bottom = 16.dp), color = palette.muted)
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val today = maxWidth * status.goneShare
        Column {
            Box(Modifier.height(30.dp), Alignment.CenterStart) {
                Bar(status.spentShare, 20.dp, if (status.isOver) palette.close else palette.orange)
                Box(Modifier.offset(x = (today - 1.5.dp).coerceIn(0.dp, this@BoxWithConstraints.maxWidth - 3.dp)).width(3.dp).fillMaxHeight().background(palette.text, RoundedCornerShape(2.dp)))
            }
            Row(Modifier.fillMaxWidth().padding(top = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                var start by remember { mutableIntStateOf(0) }
                Txt("${money.format(status.spent)} spent", Modifier.onSizeChanged { start = it.width }, 14, 700)
                Box(Modifier.weight(1f)) {
                    // Under its mark, but always between the two amounts, and left out where there is no space for it
                    if (status.goneShare in 0.4f..0.95f) Txt("Today", Modifier.layout { measurable, limits ->
                        val gap = 8.dp.roundToPx()
                        val label = measurable.measure(limits.copy(minWidth = 0))
                        val last = limits.maxWidth - label.width - gap
                        layout(limits.maxWidth, label.height) {
                            if (last >= gap) label.place((today.roundToPx() - start - label.width / 2).coerceIn(gap, last), 0)
                        }
                    }, 12, 700, maxLines = 1)
                }
                Txt(money.format(budget), size = 14, color = palette.muted)
            }
        }
    }
}

private const val MAX_SHARE = 9.99f

@Composable
private fun LinkCard(icon: ImageVector, title: String, sub: String, modifier: Modifier, onClick: () -> Unit) = Column(
    modifier.fillMaxHeight().clip(RoundedCornerShape(20.dp)).background(palette.card).clickable(onClick = onClick).padding(14.dp),
    Arrangement.spacedBy(8.dp)
) {
    Icon(icon, null, Modifier.size(24.dp), palette.orange)
    Column {
        Txt(title, weight = 700)
        Txt(sub, size = 12, color = palette.muted)
    }
}

/** Categories with a limit, the one closest to it first. */
@Composable
private fun Limits(data: AppData) {
    val nav = LocalNav.current
    val all = data.categories.filter { it.categoryType == EXPENSE }.map { it to data.categoryStatus(it.categoryId) }.filter { it.second.budget != null }
    // A bill paid in full once a month has nothing left to watch
    val paid = all.filter { (category, status) -> isPaidOnce(data, category, status) }
    val open = (all - paid.toSet()).sortedByDescending { it.second.spentShare }
    if (all.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        SectionTitle("By category")
        open.forEach { (category, status) ->
            val color = if (status.isCloseToLimit) palette.close else palette.orange
            Row(
                Modifier.fillMaxWidth().clickable { nav.open(CategoryDetail(category.categoryId, data.period.key)) },
                Arrangement.spacedBy(12.dp), Alignment.CenterVertically
            ) {
                IconTile(category.categoryIconNumber, 40.dp)
                Column(Modifier.weight(1f)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Txt(category.categoryName, Modifier.weight(1f), 14, 700, maxLines = 1)
                        val text = if (status.isOver) "${money.format(status.over)} over" else "${money.format(status.left)} left"
                        Txt(text, size = 14, weight = 700, color = if (status.isCloseToLimit) palette.close else palette.muted)
                    }
                    Bar(status.spentShare, 8.dp, color, modifier = Modifier.padding(top = 6.dp))
                }
            }
        }
        if (paid.isNotEmpty()) Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Check, null, Modifier.size(20.dp), palette.muted)
            val names = paid.joinToString(" and ") { it.first.categoryName }
            Txt("$names ${if (paid.size == 1) "is" else "are"} paid for ${data.period.label(data.today)}", size = 14, color = palette.muted)
        }
    }
}

private fun isPaidOnce(data: AppData, category: CategoryClass, status: BudgetStatus) =
    status.spent.compareTo(status.budget) == 0 && data.transactions.count { it.category.categoryId == category.categoryId && it.day in data.period } == 1
