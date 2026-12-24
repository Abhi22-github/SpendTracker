package com.roaa.expensetracker.redesign.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.roaa.expensetracker.model.CategoryClass
import com.roaa.expensetracker.redesign.AppModel
import com.roaa.expensetracker.redesign.LocalNav
import com.roaa.expensetracker.redesign.data.AppActions
import com.roaa.expensetracker.redesign.data.AppData
import com.roaa.expensetracker.redesign.data.MonthlyBudget
import com.roaa.expensetracker.redesign.logic.Period
import com.roaa.expensetracker.redesign.logic.dailyAmount
import com.roaa.expensetracker.redesign.ui.AmountSheet
import com.roaa.expensetracker.redesign.ui.BigAmount
import com.roaa.expensetracker.redesign.ui.BigButton
import com.roaa.expensetracker.redesign.ui.IconTile
import com.roaa.expensetracker.redesign.ui.PickSheet
import com.roaa.expensetracker.redesign.ui.RowGroup
import com.roaa.expensetracker.redesign.ui.SectionTitle
import com.roaa.expensetracker.redesign.ui.SettingRow
import com.roaa.expensetracker.redesign.ui.SubScreen
import com.roaa.expensetracker.redesign.ui.Txt
import com.roaa.expensetracker.redesign.ui.dayMonth
import com.roaa.expensetracker.redesign.ui.money
import com.roaa.expensetracker.redesign.ui.palette
import com.roaa.expensetracker.redesign.ui.rememberLeave
import com.roaa.expensetracker.utilities.Constants.EXPENSE
import java.math.BigDecimal

private enum class BudgetPick { Start, Leftover, Alert }

private val alertOptions = listOf(0, 50, 70, 80, 90, 100).map { it to if (it == 0) "Never" else "At $it%" }

@Composable
fun EditBudgetScreen(data: AppData, model: AppModel) {
    val nav = LocalNav.current
    val old = data.budgetFor(data.period)
    val oldLimits = data.categories.associate { it.categoryId to data.limitOf(it.categoryId) }
    val oldGoal = data.goals.firstOrNull { it.addLeftover }?.id
    var amount by rememberSaveable { mutableStateOf(old?.amount) }
    var alert by rememberSaveable { mutableIntStateOf(old?.alertPercent ?: AppActions.DEFAULT_ALERT) }
    var startDay by rememberSaveable { mutableIntStateOf(data.settings.monthStartDay) }
    var goalId by rememberSaveable { mutableStateOf(oldGoal) }
    // Only the limits that were changed. 0 removes one.
    var changed by rememberSaveable { mutableStateOf(HashMap<Long, BigDecimal>()) }
    var picking by remember { mutableStateOf<BudgetPick?>(null) }
    var limitOf by remember { mutableStateOf<CategoryClass?>(null) }

    val limits = (oldLimits + changed).mapValues { (_, value) -> value?.takeIf { it.signum() > 0 } }
    val period = Period.containing(data.today, startDay)
    val isChanged = amount?.compareTo(old?.amount ?: BigDecimal.ZERO) ?: 0 != 0 || (old != null && alert != old.alertPercent) ||
        startDay != data.settings.monthStartDay || goalId != oldGoal || changed.isNotEmpty()
    val leave = rememberLeave(isChanged, "Your budget", nav::back)

    SubScreen(if (old == null) "Set a budget" else "Edit budget", leave, bottom = {
        BigButton("Save", Modifier.fillMaxWidth(), enabled = amount != null) {
            val total = amount ?: return@BigButton
            model.launch {
                val all = limits.mapNotNull { (id, value) -> value?.let { id to it } }.toMap()
                model.actions.saveBudget(MonthlyBudget(period.key, total, alert), all + changed)
                model.actions.setLeftoverGoal(goalId, data.goals)
                if (startDay != data.settings.monthStartDay) model.setMonthStart(startDay)
            }
            nav.back()
        }
    }) {
        BigAmount("Monthly budget", amount, amount?.let { "${money.format(dailyAmount(it, period.days))} a day" }) { amount = it }
        RowGroup(listOf(
            { SettingRow(Icons.Outlined.DateRange, "Period", value = period.range()) { picking = BudgetPick.Start } },
            {
                val goal = data.goals.firstOrNull { it.id == goalId }
                SettingRow(Icons.Filled.Directions, "Leftover money", value = if (goal == null) "Leave it" else "Move to ${goal.name}") {
                    picking = BudgetPick.Leftover
                }
            },
            { SettingRow(Icons.Filled.Notifications, "Alert me", value = alertOptions.firstOrNull { it.first == alert }?.second) { picking = BudgetPick.Alert } },
        ))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val expense = data.categories.filter { it.categoryType == EXPENSE }
            val sum = expense.sumOf { limits[it.categoryId] ?: BigDecimal.ZERO }
            val isTooMuch = amount?.let { sum > it } == true
            Row(verticalAlignment = Alignment.CenterVertically) {
                SectionTitle("Category limits", Modifier.weight(1f))
                if (sum.signum() > 0) Txt(
                    "Adds up to ${money.format(sum)}" + if (isTooMuch) ", over budget" else "", size = 12,
                    color = if (isTooMuch) palette.close else palette.muted
                )
            }
            // The order stays put while limits are typed
            val sorted = remember(data.categories) { expense.sortedByDescending { oldLimits[it.categoryId] ?: BigDecimal.ZERO } }
            RowGroup(sorted.map { category ->
                {
                    SettingRow(
                        null, category.categoryName, value = limits[category.categoryId]?.let { money.format(it) } ?: "No limit",
                        leading = { IconTile(category.categoryIconNumber, 36.dp) }
                    ) { limitOf = category }
                }
            })
        }
    }

    val close = { picking = null }
    when (picking) {
        BudgetPick.Start -> MonthStartSheet(startDay, close) { startDay = it }
        BudgetPick.Leftover -> PickSheet(
            "Leftover money", listOf<Pair<Long?, String>>(null to "Leave it") + data.goals.map { it.id to "Move to ${it.name}" }, goalId, close
        ) { goalId = it }
        BudgetPick.Alert -> PickSheet("Alert me", alertOptions, alert, close) { alert = it }
        null -> Unit
    }
    limitOf?.let { category ->
        AmountSheet("${category.categoryName} limit", limits[category.categoryId], { limitOf = null }, "No limit") {
            changed = HashMap(changed).apply { put(category.categoryId, it ?: BigDecimal.ZERO) }
        }
    }
}

/** 1 to 31 Dec, or 15 Dec to 14 Jan. */
private fun Period.range() = if (startDay == 1) "1 to ${end.dayMonth}" else "${start.dayMonth} to ${end.dayMonth}"

@Composable
fun MonthStartSheet(selected: Int, onDismiss: () -> Unit, onPick: (Int) -> Unit) =
    PickSheet("Month starts on", (1..Period.MAX_START_DAY).map { it to ordinal(it) }, selected, onDismiss, onPick)

fun ordinal(day: Int) = "$day" + when {
    day in 11..13 -> "th"
    day % 10 == 1 -> "st"
    day % 10 == 2 -> "nd"
    day % 10 == 3 -> "rd"
    else -> "th"
}
