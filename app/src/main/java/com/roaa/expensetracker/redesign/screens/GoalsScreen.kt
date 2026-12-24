package com.roaa.expensetracker.redesign.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.Flag
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.roaa.expensetracker.redesign.AppModel
import com.roaa.expensetracker.redesign.EditGoal
import com.roaa.expensetracker.redesign.LocalNav
import com.roaa.expensetracker.redesign.data.AppData
import com.roaa.expensetracker.redesign.data.GOALS_EXPLAINED
import com.roaa.expensetracker.redesign.data.Goal
import com.roaa.expensetracker.redesign.data.spent
import com.roaa.expensetracker.redesign.logic.monthlyForGoal
import com.roaa.expensetracker.redesign.logic.shortcutAmounts
import com.roaa.expensetracker.redesign.ui.Amount
import com.roaa.expensetracker.redesign.ui.AmountSheet
import com.roaa.expensetracker.redesign.ui.Bar
import com.roaa.expensetracker.redesign.ui.BigAmount
import com.roaa.expensetracker.redesign.ui.BigButton
import com.roaa.expensetracker.redesign.ui.ButtonKind
import com.roaa.expensetracker.redesign.ui.ChoiceTile
import com.roaa.expensetracker.redesign.ui.ConfirmDialog
import com.roaa.expensetracker.redesign.ui.DateDialog
import com.roaa.expensetracker.redesign.ui.EmptyState
import com.roaa.expensetracker.redesign.ui.Field
import com.roaa.expensetracker.redesign.ui.FloatingButton
import com.roaa.expensetracker.redesign.ui.IconTile
import com.roaa.expensetracker.redesign.ui.MAX_TEXT
import com.roaa.expensetracker.redesign.ui.OutlineChoiceRow
import com.roaa.expensetracker.redesign.ui.Panel
import com.roaa.expensetracker.redesign.ui.RadioRow
import com.roaa.expensetracker.redesign.ui.RoundButton
import com.roaa.expensetracker.redesign.ui.RowGroup
import com.roaa.expensetracker.redesign.ui.SettingRow
import com.roaa.expensetracker.redesign.ui.Sheet
import com.roaa.expensetracker.redesign.ui.SmallButton
import com.roaa.expensetracker.redesign.ui.SubScreen
import com.roaa.expensetracker.redesign.ui.SwitchRow
import com.roaa.expensetracker.redesign.ui.Txt
import com.roaa.expensetracker.redesign.ui.full
import com.roaa.expensetracker.redesign.ui.label
import com.roaa.expensetracker.redesign.ui.money
import com.roaa.expensetracker.redesign.ui.palette
import com.roaa.expensetracker.redesign.ui.rememberLeave
import com.roaa.expensetracker.utilities.toLocalDate
import com.roaa.expensetracker.utilities.toLong
import java.math.BigDecimal
import java.time.YearMonth

@Composable
fun GoalsScreen(data: AppData, model: AppModel) {
    val nav = LocalNav.current
    var isMoving by remember { mutableStateOf(false) }
    val open = data.goals.filter { data.toGo(it).signum() > 0 }
    SubScreen("Goals", nav::back, spacing = 16.dp, floating = { FloatingButton("Add goal") { nav.open(EditGoal()) } }) {
        Panel(color = palette.soft, padding = 20.dp) {
            val color = palette.onSoft
            Txt("Not spent in ${data.period.label(data.today)}", size = 12, color = color)
            Amount(money.format(data.notSpent), size = 28, color = color)
            val spent = data.inPeriod(data.period).spent()
            Txt("Income ${money.format(data.income(data.period))}, expenses ${money.format(spent)}", size = 14, color = color)
            SmallButton("Move some to a goal", Modifier.fillMaxWidth().padding(top = 12.dp), enabled = data.notSpent.signum() > 0 && open.isNotEmpty()) {
                isMoving = true
            }
        }
        if (!data.settings.goalsExplained) Panel(spacing = 8.dp) {
            Txt("Goals only label your savings. No money moves in your bank.", size = 14)
            SmallButton("Got it", kind = ButtonKind.Second) { model.set(GOALS_EXPLAINED, true) }
        }
        if (data.goals.isEmpty()) EmptyState(
            Icons.Filled.Flag, "No goals yet", "Name something you are saving for and see how close you are.", modifier = Modifier.padding(vertical = 32.dp)
        ) else {
            val saved = data.goals.sumOf { data.savedFor(it.id) }
            val count = if (data.goals.size == 1) "1 goal" else "${data.goals.size} goals"
            Txt("$count, ${money.format(saved)} saved", Modifier.padding(start = 4.dp), 12, 700, palette.muted)
            data.goals.forEachIndexed { i, goal -> GoalCard(data, goal, goalColor(i)) { nav.open(EditGoal(goal.id)) } }
        }
    }
    if (isMoving) MoveSheet(data, model, open) { isMoving = false }
}

/** What [goal] still needs. */
private fun AppData.toGo(goal: Goal): BigDecimal = (goal.target - savedFor(goal.id)).max(BigDecimal.ZERO)

@Composable
private fun goalColor(index: Int): Color = when (index % 3) {
    0 -> palette.orange
    1 -> if (palette.isDark) Color(0xFF6E9BE0) else Color(0xFF3F6FB5)
    else -> if (palette.isDark) Color(0xFF2FB08C) else Color(0xFF0E8A6B)
}

@Composable
private fun GoalCard(data: AppData, goal: Goal, color: Color, onClick: () -> Unit) = Column(
    Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(palette.card).clickable(onClick = onClick).padding(16.dp),
    Arrangement.spacedBy(10.dp)
) {
    val saved = data.savedFor(goal.id)
    val share = saved.toFloat() / goal.target.toFloat().coerceAtLeast(1f)
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        IconTile(goal.icon, 40.dp, icon = 24.dp, shape = CircleShape, color = palette.iconCircle)
        Column(Modifier.weight(1f)) {
            Txt(goal.name, maxLines = 1)
            Txt(goal.finishBy?.let { "By ${it.toLocalDate().full}" } ?: "No end date", size = 12, color = palette.muted)
        }
        Amount("${(share * 100).toInt()}%", size = 20)
    }
    Bar(share, 12.dp, color)
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
        Txt("${money.format(saved)} saved", size = 12, weight = 700)
        val toGo = data.toGo(goal)
        Txt(if (toGo.signum() == 0) "Goal reached" else "${money.format(toGo)} to go", size = 12, color = palette.muted)
    }
}

@Composable
private fun MoveSheet(data: AppData, model: AppModel, goals: List<Goal>, onClose: () -> Unit) {
    val free = data.notSpent
    val shortcuts = shortcutAmounts(data.settings.currency.currencyCode).filter { it < free }
    var chosen by remember { mutableStateOf(shortcuts.lastOrNull() ?: free) }
    var goalId by remember { mutableLongStateOf(goals.first().id) }
    var isTyping by remember { mutableStateOf(false) }
    val goal = goals.firstOrNull { it.id == goalId } ?: goals.first()
    val amount = chosen.min(free).min(data.toGo(goal))
    val money = money
    Sheet("Move money to a goal", onClose, 16.dp, bottom = {
        BigButton("Move ${money.format(amount)}", Modifier.fillMaxWidth(), enabled = amount.signum() > 0) {
            model.launch {
                val id = model.actions.moveToGoal(goal.id, amount)
                model.show("${money.format(amount)} moved to ${goal.name}") { model.actions.undoMove(id) }
            }
            onClose()
        }
    }) {
        Txt("${money.format(free)} not spent in ${data.period.label(data.today)}", size = 14, weight = 500, color = palette.muted)
        Amount(money.format(amount), Modifier.align(Alignment.CenterHorizontally).clip(RoundedCornerShape(16.dp)).clickable(onClickLabel = "Change amount") { isTyping = true }, 56)
        OutlineChoiceRow(shortcuts.map { it to money.format(it) } + (free to "All of it"), chosen) { chosen = it }
        RowGroup(goals.map {
            {
                val left = data.toGo(it)
                val sub = when {
                    it.id != goal.id -> "${money.format(left)} to go"
                    left.compareTo(amount) == 0 -> "Goal reached"
                    else -> "${money.format(left - amount)} to go after this"
                }
                RadioRow(it.name, sub, it.id == goal.id, { IconTile(it.icon, 40.dp, icon = 24.dp) }) { goalId = it.id }
            }
        })
        Txt(
            "This only labels your savings. No money moves in your bank.", Modifier.fillMaxWidth(), 14, 500, palette.muted, TextAlign.Center
        )
    }
    if (isTyping) AmountSheet("How much?", amount, { isTyping = false }) { if (it != null) chosen = it }
}

private val goalIcons = listOf(5, 4, 25, 7, 9)

@Composable
fun EditGoalScreen(data: AppData, model: AppModel, id: Long) {
    val nav = LocalNav.current
    val old = data.goals.firstOrNull { it.id == id }
    var target by rememberSaveable { mutableStateOf(old?.target) }
    var name by rememberSaveable { mutableStateOf(old?.name.orEmpty()) }
    var icon by rememberSaveable { mutableIntStateOf(old?.icon ?: goalIcons[0]) }
    var finishBy by rememberSaveable { mutableStateOf(old?.finishBy) }
    var addLeftover by rememberSaveable { mutableStateOf(old?.addLeftover ?: false) }
    var isPickingDate by remember { mutableStateOf(false) }
    var isDeleting by remember { mutableStateOf(false) }
    val goal = Goal(id, name.trim(), icon, target ?: BigDecimal.ZERO, finishBy, addLeftover)
    val isChanged = if (old != null) goal != old else target != null || name.isNotBlank() || finishBy != null || addLeftover
    val leave = rememberLeave(isChanged, name.ifBlank { "This goal" }, nav::back)

    SubScreen(if (old == null) "New goal" else "Edit goal", leave, actions = {
        if (old != null) RoundButton(Icons.Filled.Delete, "Delete") { isDeleting = true }
    }, bottom = {
        BigButton("Save goal", Modifier.fillMaxWidth(), enabled = name.isNotBlank() && target != null) {
            model.launch { model.actions.save(goal, data.goals) }
            nav.back()
        }
    }) {
        val left = target?.minus(data.savedFor(id))
        val date = finishBy?.toLocalDate()
        BigAmount("How much do you need?", target, when {
            left == null || date == null -> null
            left.signum() <= 0 -> "You already have enough"
            else -> "${money.format(monthlyForGoal(left, data.today, date))} a month gets you there by ${YearMonth.from(date).label(data.today)}"
        }) { target = it }
        Field("Name", name, "For example, Holiday", keyboard = KeyboardOptions(KeyboardCapitalization.Sentences)) { name = it.take(MAX_TEXT) }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Txt("Icon", Modifier.padding(start = 4.dp), 14, color = palette.muted)
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                goalIcons.forEachIndexed { i, number -> ChoiceTile(number, 52.dp, number == icon, description = "Icon ${i + 1}") { icon = number } }
            }
        }
        RowGroup(listOf(
            { SettingRow(Icons.Outlined.DateRange, "Finish by", value = date?.full ?: "No end date") { isPickingDate = true } },
            {
                SwitchRow(Icons.Filled.Directions, "Add leftover budget", "Moves what you didn’t spend, each month", addLeftover) { addLeftover = it }
            },
        ))
        if (date != null) SmallButton("Remove end date", Modifier.align(Alignment.CenterHorizontally), ButtonKind.Quiet) { finishBy = null }
    }
    if (isPickingDate) DateDialog(finishBy?.toLocalDate() ?: data.today.plusMonths(6), { isPickingDate = false }, from = data.today.plusDays(1)) {
        finishBy = it.toLong()
    }
    if (isDeleting && old != null) ConfirmDialog(
        Icons.Filled.Delete, "Delete this goal?", "${old.name}, ${money.format(data.savedFor(id))} saved. The money goes back to not spent if you moved it this month.",
        "Delete", "Keep it", true, { model.launch { model.actions.deleteGoal(old) }; nav.back() }
    ) { isDeleting = false }
}
