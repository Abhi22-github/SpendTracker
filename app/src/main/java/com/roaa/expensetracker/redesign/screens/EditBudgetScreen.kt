package com.roaa.expensetracker.redesign.screens

import com.roaa.expensetracker.redesign.ui.ConfirmDialog
import com.roaa.expensetracker.redesign.ui.dayMonthLong
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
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
import com.roaa.expensetracker.redesign.ui.Lucide
import com.roaa.expensetracker.redesign.ui.PickSheet
import com.roaa.expensetracker.redesign.ui.RowGroup
import com.roaa.expensetracker.redesign.ui.Section
import com.roaa.expensetracker.redesign.ui.SettingRow
import com.roaa.expensetracker.redesign.ui.SubScreen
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

    /** Saves what is on the screen for the month that starts on [first]. */
    fun save(total: BigDecimal, first: Int) = model.launch {
        val all = limits.mapNotNull { (id, value) -> value?.let { id to it } }.toMap()
        model.actions.saveBudget(MonthlyBudget(Period.containing(data.today, first).key, total, alert), all + changed)
        model.actions.setLeftoverGoal(goalId, data.goals)
        if (first != data.settings.monthStartDay) model.setMonthStart(first)
    }
    // Ending today means that months start tomorrow, which has to be a day that every month has
    val tomorrow = data.today.plusDays(1)
    val canFinish = old != null && tomorrow.dayOfMonth <= Period.MAX_START_DAY && data.today != data.period.end
    var isFinishing by remember { mutableStateOf(false) }

    SubScreen(if (old == null) "Set a budget" else "Edit budget", leave, bottom = {
        BigButton("Save", Modifier.fillMaxWidth(), enabled = amount != null) {
            amount?.let { save(it, startDay) }
            nav.back()
        }
    }) {
        BigAmount("Monthly budget", amount, amount?.let { "${money.format(dailyAmount(it, period.days))} a day" }) { amount = it }
        RowGroup(listOfNotNull(
            { SettingRow(Lucide.CalendarDays, "Period", value = period.range()) { picking = BudgetPick.Start } },
            {
                val goal = data.goals.firstOrNull { it.id == goalId }
                SettingRow(Lucide.PiggyBank, "Leftover money", value = if (goal == null) "Leave it" else "Move to ${goal.name}") {
                    picking = BudgetPick.Leftover
                }
            },
            { SettingRow(Lucide.Bell, "Alert me", value = alertOptions.firstOrNull { it.first == alert }?.second) { picking = BudgetPick.Alert } },
            if (canFinish) ({ SettingRow(Lucide.Flag, "Finish early", "Ends this budget today") { isFinishing = true } }) else null,
        ))
        val expense = data.categories.filter { it.categoryType == EXPENSE }
        val sum = expense.sumOf { limits[it.categoryId] ?: BigDecimal.ZERO }
        val isTooMuch = amount?.let { sum > it } == true
        val total = if (sum.signum() > 0) "Adds up to ${money.format(sum)}" + if (isTooMuch) ", over budget" else "" else null
        Section("Category limits", total, if (isTooMuch) palette.close else palette.muted) {
            // The order stays put while limits are typed
            val sorted = remember(data.categories) { expense.sortedByDescending { oldLimits[it.categoryId] ?: BigDecimal.ZERO } }
            RowGroup(sorted.map { category ->
                {
                    SettingRow(
                        null, category.categoryName, value = limits[category.categoryId]?.let { money.format(it) } ?: "No limit",
                        leading = { IconTile(category.categoryIconNumber) }
                    ) { limitOf = category }
                }
            })
        }
    }

    if (isFinishing) {
        val next = Period.containing(tomorrow, tomorrow.dayOfMonth)
        val total = amount ?: data.status().budget
        ConfirmDialog(
            Lucide.Flag, "Finish this budget today?",
            "A new one starts tomorrow and runs to ${next.end.dayMonthLong}. All your months, also the earlier ones, will then start on the " +
                "${ordinal(tomorrow.dayOfMonth)}, so their totals change.",
            "Finish today", "Keep it", false, {
                isFinishing = false
                if (total != null) save(total, tomorrow.dayOfMonth)
                model.show("This budget ends today")
                nav.back()
            }
        ) { isFinishing = false }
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
