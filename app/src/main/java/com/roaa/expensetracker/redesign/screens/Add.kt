package com.roaa.expensetracker.redesign.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.roaa.expensetracker.model.CategoryClass
import com.roaa.expensetracker.redesign.Add
import com.roaa.expensetracker.redesign.AppModel
import com.roaa.expensetracker.redesign.EditCategory
import com.roaa.expensetracker.redesign.LocalNav
import com.roaa.expensetracker.redesign.data.AppData
import com.roaa.expensetracker.redesign.data.toDateTime
import com.roaa.expensetracker.redesign.logic.parseTyped
import com.roaa.expensetracker.redesign.logic.pressKey
import com.roaa.expensetracker.redesign.ui.AccountSheet
import com.roaa.expensetracker.redesign.ui.Amount
import com.roaa.expensetracker.redesign.ui.BigButton
import com.roaa.expensetracker.redesign.ui.CategorySheet
import com.roaa.expensetracker.redesign.ui.ChoiceTile
import com.roaa.expensetracker.redesign.ui.DateDialog
import com.roaa.expensetracker.redesign.ui.Keypad
import com.roaa.expensetracker.redesign.ui.RoundButton
import com.roaa.expensetracker.redesign.ui.Segments
import com.roaa.expensetracker.redesign.ui.SidePadding
import com.roaa.expensetracker.redesign.ui.TextSheet
import com.roaa.expensetracker.redesign.ui.Txt
import com.roaa.expensetracker.redesign.ui.bottomGap
import com.roaa.expensetracker.redesign.ui.money
import com.roaa.expensetracker.redesign.ui.palette
import com.roaa.expensetracker.redesign.ui.relative
import com.roaa.expensetracker.utilities.Constants.CASH
import com.roaa.expensetracker.utilities.Constants.EXPENSE
import com.roaa.expensetracker.utilities.Constants.INCOME
import com.roaa.expensetracker.utilities.toLocalDate
import com.roaa.expensetracker.utilities.toLong
import java.time.LocalDateTime
import java.time.LocalTime
import kotlin.math.abs

private enum class Picking { Category, Date, Account, Note }

@Composable
fun AddScreen(data: AppData, model: AppModel, route: Add) {
    val nav = LocalNav.current
    var type by rememberSaveable { mutableStateOf(data.category(route.categoryId)?.categoryType ?: EXPENSE) }
    var typed by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }
    // 0 means not chosen by the person yet
    var categoryId by rememberSaveable { mutableLongStateOf(route.categoryId) }
    var accountId by rememberSaveable { mutableLongStateOf(route.accountId) }
    var day by rememberSaveable { mutableLongStateOf(if (route.day > 0) route.day else data.today.toLong()) }
    var picking by remember { mutableStateOf<Picking?>(null) }
    // Highest category id before "New category" was opened, so the new one can be chosen on return
    var newAfter by rememberSaveable { mutableLongStateOf(0) }

    val usual = remember(data.transactions, data.categories, type) { usualCategories(data, type) }
    val category = data.category(categoryId)?.takeIf { it.categoryType == type }
        ?: if (data.settings.fillUsualCategory) usual.firstOrNull() else null
    val account = data.account(accountId)
        ?: data.accounts.firstOrNull { type == INCOME && it.accountType != CASH }
        ?: data.account(data.settings.lastAccountId) ?: data.accounts.firstOrNull()
    val amount = parseTyped(typed)

    LaunchedEffect(data.categories) {
        if (newAfter > 0) data.categories.filter { it.categoryId > newAfter && it.categoryType == type }.maxByOrNull { it.categoryId }?.let {
            categoryId = it.categoryId
            newAfter = 0
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize().background(palette.background)) {
        val keyHeight = if (maxHeight < 740.dp) 48.dp else 64.dp
        Column(
            Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = SidePadding).padding(top = 12.dp, bottom = bottomGap),
            Arrangement.spacedBy(16.dp)
        ) {
            Box(Modifier.fillMaxWidth()) {
                RoundButton(Icons.Filled.Close, "Close", Modifier.align(Alignment.CenterStart)) { nav.back() }
                Segments(
                    listOf(EXPENSE to "Expense", INCOME to "Income"), type, Modifier.align(Alignment.Center).widthIn(max = 220.dp)
                ) { type = it }
            }
            Column(Modifier.weight(1f).fillMaxWidth(), Arrangement.Center, Alignment.CenterHorizontally) {
                Amount(money.typed(typed), Modifier.semantics { heading() }, 72)
                Txt(note.ifBlank { category?.categoryName ?: "Choose a category" }, color = palette.muted, maxLines = 1)
            }
            // The chosen category stays visible even when it is not one of the usual ones
            val shown = if (category == null || category in usual) usual else listOf(category) + usual.dropLast(1)
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                shown.forEach {
                    Box(Modifier.weight(1f), Alignment.TopCenter) {
                        ChoiceTile(it.categoryIconNumber, 56.dp, it == category, it.categoryName) { categoryId = it.categoryId }
                    }
                }
                Box(Modifier.weight(1f), Alignment.TopCenter) { MoreTile { picking = Picking.Category } }
            }
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
                Chip(Icons.Outlined.DateRange, day.toLocalDate().relative(data.today)) { picking = Picking.Date }
                Chip(Icons.Filled.CreditCard, account?.bankName ?: "Account", Modifier.weight(1f, fill = false)) { picking = Picking.Account }
                Chip(Icons.Filled.Edit, "Note") { picking = Picking.Note }
            }
            Keypad(keyHeight, hasDot = true) { typed = pressKey(typed, it) }
            val label = if (amount == null) "Enter an amount" else if (category == null) "Choose a category" else "Save ${money.format(amount)}"
            BigButton(label, Modifier.fillMaxWidth(), enabled = amount != null) {
                if (amount == null) return@BigButton
                if (category == null) picking = Picking.Category
                else if (account != null) {
                    val at = LocalDateTime.of(day.toLocalDate(), LocalTime.now())
                    model.add(type, amount, note, at, category.categoryId, account.bankAccountId, category.categoryName)
                    nav.back()
                }
            }
        }
    }
    val close = { picking = null }
    when (picking) {
        Picking.Category -> CategorySheet(data, type, category?.categoryId, close, {
            newAfter = data.categories.maxOfOrNull { it.categoryId } ?: 0
            nav.open(EditCategory(type = type))
        }) { categoryId = it.categoryId }
        Picking.Date -> DateDialog(day.toLocalDate(), close, to = data.today) { day = it.toLong() }
        Picking.Account -> AccountSheet(data, account?.bankAccountId, close) { accountId = it }
        Picking.Note -> TextSheet("Note", "What was it for?", note, "For example, Tea and snacks", close) { note = it }
        null -> Unit
    }
}

/** The four categories used most around this time of day, filled up with the first ones of the list. */
private fun usualCategories(data: AppData, type: String): List<CategoryClass> {
    val now = LocalTime.now().hour
    val uses = data.transactions.asSequence().filter { it.transaction.type == type }.take(RECENT).groupBy { it.category.categoryId }
        .mapValues { (_, list) ->
            list.sumOf {
                val apart = abs(it.transaction.dateWithTime.toDateTime().hour - now)
                (if (minOf(apart, 24 - apart) <= HOURS_AROUND) SAME_TIME_WEIGHT else 1).toInt()
            }
        }
    return data.categories.filter { it.categoryType == type }.sortedByDescending { uses[it.categoryId] ?: 0 }.take(USUAL_COUNT)
}

private const val RECENT = 300
private const val HOURS_AROUND = 2
private const val SAME_TIME_WEIGHT = 5
private const val USUAL_COUNT = 4

@Composable
private fun MoreTile(onClick: () -> Unit) = Column(
    Modifier.clip(RoundedCornerShape(16.dp)).clickable(role = Role.Button, onClick = onClick).padding(4.dp),
    Arrangement.spacedBy(4.dp), Alignment.CenterHorizontally
) {
    Box(Modifier.padding(4.dp).size(56.dp).background(palette.card, RoundedCornerShape(34)), Alignment.Center) {
        Icon(Icons.Outlined.Category, null, Modifier.size(24.dp), palette.muted)
    }
    Txt("More", size = 12)
}

@Composable
private fun Chip(icon: ImageVector, text: String, modifier: Modifier = Modifier, onClick: () -> Unit) = Row(
    modifier.heightIn(min = 44.dp).clip(RoundedCornerShape(22.dp)).border(1.dp, palette.line, RoundedCornerShape(22.dp))
        .clickable(role = Role.Button, onClick = onClick).padding(start = 12.dp, end = 16.dp),
    Arrangement.spacedBy(8.dp), Alignment.CenterVertically
) {
    Icon(icon, null, Modifier.size(20.dp), palette.muted)
    Txt(text, size = 14, maxLines = 1)
}
