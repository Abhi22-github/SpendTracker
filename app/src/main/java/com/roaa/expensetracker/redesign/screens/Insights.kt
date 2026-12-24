package com.roaa.expensetracker.redesign.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.roaa.expensetracker.redesign.Add
import com.roaa.expensetracker.redesign.AppModel
import com.roaa.expensetracker.redesign.CategoryDetail
import com.roaa.expensetracker.redesign.LocalNav
import com.roaa.expensetracker.redesign.data.AppData
import com.roaa.expensetracker.redesign.data.isCounted
import com.roaa.expensetracker.redesign.ui.Amount
import com.roaa.expensetracker.redesign.ui.ButtonKind
import com.roaa.expensetracker.redesign.ui.EmptyState
import com.roaa.expensetracker.redesign.ui.IconTile
import com.roaa.expensetracker.redesign.ui.SectionTitle
import com.roaa.expensetracker.redesign.ui.SidePadding
import com.roaa.expensetracker.redesign.ui.SmallButton
import com.roaa.expensetracker.redesign.ui.TabHeader
import com.roaa.expensetracker.redesign.ui.Txt
import com.roaa.expensetracker.redesign.ui.label
import com.roaa.expensetracker.redesign.ui.money
import com.roaa.expensetracker.redesign.ui.palette
import com.roaa.expensetracker.redesign.ui.tabBottomPadding
import java.math.BigDecimal
import kotlin.math.roundToInt

/** Below this many expenses the sentence would mislead. */
private const val ENOUGH = 5
private const val NAMED = 2

@Composable
fun InsightsTab(data: AppData, model: AppModel) {
    val nav = LocalNav.current
    val month by model.month.collectAsState()
    val period = data.periodOf(month ?: data.period.month)
    val name = period.label(data.today)
    val count = data.inPeriod(period).count { it.isCounted }
    val list = remember(data, period) { data.byCategory(period) }
    var showPicker by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = SidePadding).padding(top = 12.dp), Arrangement.spacedBy(16.dp)) {
        TabHeader("Insights") { SmallButton(name, kind = ButtonKind.Second) { showPicker = true } }
        if (count < ENOUGH) EmptyState(
            Icons.Outlined.Assessment, "Not enough to compare",
            "Add $ENOUGH expenses and this page shows where your money goes. You have $count so far.", "Add an expense",
            Modifier.weight(1f).padding(bottom = tabBottomPadding)
        ) { nav.open(Add()) }
        else Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = tabBottomPadding), Arrangement.spacedBy(16.dp)) {
            val total = list.sumOf { it.second }
            val top = list.take(NAMED)
            val topTotal = top.sumOf { it.second }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val share = (topTotal.toFloat() / total.toFloat() * 100).roundToInt()
                SectionTitle(
                    if (top.size == 1) "Everything in $name went to ${top[0].first.categoryName}"
                    else "${top[0].first.categoryName} and ${top[1].first.categoryName} are $share% of $name", size = 28
                )
                if (list.size > NAMED) Txt("Everything else came to ${money.format(total - topTotal)}.", color = palette.muted)
            }
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                list.forEachIndexed { i, (category, amount) ->
                    Row(
                        Modifier.fillMaxWidth().clickable { nav.open(CategoryDetail(category.categoryId, period.key)) },
                        Arrangement.spacedBy(12.dp), Alignment.CenterVertically
                    ) {
                        IconTile(category.categoryIconNumber, 36.dp)
                        Column(Modifier.weight(1f)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Txt(category.categoryName, Modifier.weight(1f), 14, 700, maxLines = 1)
                                Amount(money.format(amount), size = 14)
                            }
                            val part = if (list[0].second.compareTo(BigDecimal.ZERO) == 0) 0f else amount.toFloat() / list[0].second.toFloat()
                            Box(
                                Modifier.padding(top = 4.dp).fillMaxWidth(part.coerceAtLeast(0.02f)).height(10.dp)
                                    .background(if (i < NAMED) palette.orange else palette.quietBar, RoundedCornerShape(4.dp))
                            )
                        }
                    }
                }
            }
        }
    }
    if (showPicker) MonthPicker(data, period.month, { showPicker = false }) { model.month.value = it }
}
