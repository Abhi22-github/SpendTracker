package com.roaa.expensetracker.redesign.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.roaa.expensetracker.database.relations.TransactionWithDetails
import com.roaa.expensetracker.redesign.AppModel
import com.roaa.expensetracker.redesign.LocalNav
import com.roaa.expensetracker.redesign.Transaction
import com.roaa.expensetracker.redesign.data.AppData
import com.roaa.expensetracker.redesign.data.SavedSearch
import com.roaa.expensetracker.redesign.data.day
import com.roaa.expensetracker.redesign.data.isExpense
import com.roaa.expensetracker.redesign.data.title
import com.roaa.expensetracker.redesign.logic.Money
import com.roaa.expensetracker.redesign.logic.parseTyped
import com.roaa.expensetracker.redesign.ui.AccountSheet
import com.roaa.expensetracker.redesign.ui.Amount
import com.roaa.expensetracker.redesign.ui.AmountSheet
import com.roaa.expensetracker.redesign.ui.ButtonKind
import com.roaa.expensetracker.redesign.ui.CategorySheet
import com.roaa.expensetracker.redesign.ui.EmptyState
import com.roaa.expensetracker.redesign.ui.IconTile
import com.roaa.expensetracker.redesign.ui.PickSheet
import com.roaa.expensetracker.redesign.ui.RoundButton
import com.roaa.expensetracker.redesign.ui.RowGroup
import com.roaa.expensetracker.redesign.ui.SectionTitle
import com.roaa.expensetracker.redesign.ui.SettingRow
import com.roaa.expensetracker.redesign.ui.SidePadding
import com.roaa.expensetracker.redesign.ui.SmallButton
import com.roaa.expensetracker.redesign.ui.Txt
import com.roaa.expensetracker.redesign.ui.bottomGap
import com.roaa.expensetracker.redesign.ui.fieldStyle
import com.roaa.expensetracker.redesign.ui.full
import com.roaa.expensetracker.redesign.ui.money
import com.roaa.expensetracker.redesign.ui.palette
import com.roaa.expensetracker.utilities.Constants.EXPENSE
import com.roaa.expensetracker.utilities.Constants.INCOME
import kotlinx.coroutines.delay
import java.math.BigDecimal
import java.math.RoundingMode

private enum class Filter { Months, Type, Amount, Account, Category }

private val monthOptions = listOf(1 to "This month", 3 to "Last 3 months", 12 to "Last 12 months")
private val typeOptions = listOf(EXPENSE to "Expense", INCOME to "Income")
private const val TYPING_MILLIS = 150L

@Composable
fun SearchScreen(data: AppData, model: AppModel) {
    val nav = LocalNav.current
    val focus = remember { FocusRequester() }
    var text by rememberSaveable { mutableStateOf("") }
    var months by rememberSaveable { mutableStateOf<Int?>(null) }
    var type by rememberSaveable { mutableStateOf<String?>(null) }
    var minAmount by rememberSaveable { mutableStateOf<BigDecimal?>(null) }
    var accountId by rememberSaveable { mutableStateOf<Long?>(null) }
    var categoryId by rememberSaveable { mutableStateOf<Long?>(null) }
    var picking by remember { mutableStateOf<Filter?>(null) }
    val now = SavedSearch(0, text.trim(), months, type, minAmount, accountId, categoryId)
    var search by remember { mutableStateOf(now) }
    LaunchedEffect(now) {
        if (now.text != search.text) delay(TYPING_MILLIS)
        search = now
    }
    val hasFilters = now != SavedSearch(0, now.text, null, null, null, null, null)
    val isIdle = search == SavedSearch(0, "", null, null, null, null, null)
    val results = remember(data, search) { if (isIdle) emptyList() else data.find(search) }
    val clearFilters = { months = null; type = null; minAmount = null; accountId = null; categoryId = null }

    Column(
        Modifier.fillMaxSize().background(palette.background).statusBarsPadding().imePadding().padding(horizontal = SidePadding).padding(top = 12.dp),
        Arrangement.spacedBy(16.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            RoundButton(Icons.AutoMirrored.Filled.ArrowBack, "Back", onClick = nav::back)
            SearchBox(text, Modifier.weight(1f).focusRequester(focus)) { text = it }
        }
        LazyColumn(
            Modifier.weight(1f), contentPadding = PaddingValues(bottom = bottomGap), verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Filters(
                    listOf(
                        Triple("Month", monthOptions.firstOrNull { it.first == months }?.second) { months = null } to Filter.Months,
                        Triple("Type", typeOptions.firstOrNull { it.first == type }?.second) { type = null } to Filter.Type,
                        Triple("Amount", minAmount?.let { "Over ${money.format(it)}" }) { minAmount = null } to Filter.Amount,
                        Triple("Account", accountId?.let { data.account(it)?.bankName }) { accountId = null } to Filter.Account,
                        Triple("Category", categoryId?.let { data.category(it)?.categoryName }) { categoryId = null } to Filter.Category,
                    )
                ) { picking = it }
            }
            when {
                isIdle -> if (data.savedSearches.isNotEmpty()) item {
                    SavedSearches(data, model) {
                        text = it.text; months = it.months; type = it.type; minAmount = it.minAmount
                        accountId = it.accountId; categoryId = it.categoryId
                    }
                }
                results.isEmpty() -> item {
                    val title = if (search.text.isEmpty()) "No match for these filters" else "No match for “${search.text}”"
                    EmptyState(
                        Icons.Filled.Search, title, "Try a shop name, a category or an amount. Search covers every month.",
                        if (hasFilters) "Clear filters" else "Clear search", Modifier.fillParentMaxHeight(0.7f), ButtonKind.Second
                    ) {
                        if (hasFilters) clearFilters() else { text = ""; focus.requestFocus() }
                    }
                }
                else -> {
                    item { Summary(results) }
                    items(results.groupBy { it.day }.toList(), key = { it.first.toEpochDay() }) { (day, list) ->
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Txt(day.full, Modifier.padding(start = 4.dp), 12, 700, palette.muted)
                            RowGroup(list.map { { ResultRow(it) } })
                        }
                    }
                    if (data.savedSearches.none { it.copy(id = 0) == search }) item {
                        SmallButton("Save this search", Modifier.fillMaxWidth(), ButtonKind.Second) {
                            model.launch {
                                val id = model.actions.save(search)
                                model.show("Search saved") { model.actions.deleteSearch(id) }
                            }
                        }
                    }
                }
            }
        }
    }
    LaunchedEffect(Unit) { if (isIdle) focus.requestFocus() }

    val close = { picking = null }
    when (picking) {
        Filter.Months -> PickSheet("Month", monthOptions, months, close) { months = it }
        Filter.Type -> PickSheet("Type", typeOptions, type, close) { type = it }
        Filter.Amount -> AmountSheet("Amounts over", minAmount, close) { minAmount = it }
        Filter.Account -> AccountSheet(data, accountId, close, "Account") { accountId = it }
        Filter.Category -> CategorySheet(data, type ?: EXPENSE, categoryId, close, null) { categoryId = it.categoryId }
        null -> Unit
    }
}

/** Finds by note, category or amount. */
private fun AppData.find(search: SavedSearch): List<TransactionWithDetails> {
    val from = search.months?.let { periodOf(period.month.minusMonths(it - 1L)).start }
    val number = search.text.takeIf { it.any(Char::isDigit) && it.none(Char::isLetter) }?.let(::parseTyped)
    return transactions.filter {
        val t = it.transaction
        (from == null || it.day >= from) && (search.type == null || t.type == search.type) &&
            (search.minAmount == null || t.amount >= search.minAmount) &&
            (search.accountId == null || t.bankAccountId == search.accountId) &&
            (search.categoryId == null || t.categoryId == search.categoryId) &&
            (search.text.isEmpty() || t.note.contains(search.text, true) || it.category.categoryName.contains(search.text, true) ||
                number != null && t.amount.compareTo(number) == 0)
    }
}

@Composable
private fun SearchBox(text: String, modifier: Modifier, onChange: (String) -> Unit) = BasicTextField(
    text, onChange, modifier.semantics { contentDescription = "Search" }, singleLine = true, textStyle = fieldStyle(),
    cursorBrush = SolidColor(palette.orange), keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search)
) { inner ->
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).background(palette.card, CircleShape).border(2.dp, palette.orange, CircleShape).padding(horizontal = 16.dp),
        Arrangement.spacedBy(10.dp), Alignment.CenterVertically
    ) {
        Icon(Icons.Filled.Search, null, Modifier.size(24.dp), palette.muted)
        Box(Modifier.weight(1f)) {
            if (text.isEmpty()) Txt("Shop, category or amount", color = palette.muted, maxLines = 1)
            inner()
        }
    }
}

/** Chips that show their choice and a cross once they are set. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Filters(filters: List<Pair<Triple<String, String?, () -> Unit>, Filter>>, onOpen: (Filter) -> Unit) = FlowRow(
    horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)
) {
    filters.forEach { (chip, filter) ->
        val (name, value, clear) = chip
        val on = value != null
        val shape = RoundedCornerShape(22.dp)
        Row(
            Modifier.heightIn(min = 44.dp).clip(shape).background(if (on) palette.soft else palette.card)
                .border(1.dp, if (on) palette.soft else palette.line, shape)
                .clickable(onClickLabel = if (on) "Remove" else "Choose") { if (on) clear() else onOpen(filter) }.padding(start = 16.dp, end = 12.dp),
            Arrangement.spacedBy(4.dp), Alignment.CenterVertically
        ) {
            Txt(value ?: name, size = 14, color = if (on) palette.onSoft else palette.text, maxLines = 1)
            Icon(if (on) Icons.Filled.Close else Icons.Filled.KeyboardArrowDown, null, Modifier.size(18.dp), if (on) palette.onSoft else palette.text)
        }
    }
}

/** Expenses are added up. When only income was found, that is. */
@Composable
private fun Summary(results: List<TransactionWithDetails>) {
    val expenses = results.filter { it.isExpense }
    val counted = expenses.ifEmpty { results }
    val total = counted.sumOf { it.transaction.amount }
    Row(
        Modifier.fillMaxWidth().background(palette.card, RoundedCornerShape(20.dp)).padding(16.dp),
        Arrangement.spacedBy(12.dp), Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Txt("${results.size} ${if (results.size == 1) "result" else "results"}", size = 12, color = palette.muted)
            Amount(money.format(total, expenses.isEmpty()), size = 24)
        }
        Column(horizontalAlignment = Alignment.End) {
            Txt("Average", size = 12, color = palette.muted)
            Amount(money.format(total.divide(counted.size.toBigDecimal(), 0, RoundingMode.HALF_UP)), size = 20)
        }
    }
}

@Composable
private fun ResultRow(item: TransactionWithDetails) {
    val nav = LocalNav.current
    Row(
        Modifier.fillMaxWidth().clickable { nav.open(Transaction(item.transaction.id)) }.heightIn(min = 62.dp).padding(horizontal = 16.dp, vertical = 8.dp),
        Arrangement.spacedBy(12.dp), Alignment.CenterVertically
    ) {
        IconTile(item.category.categoryIconNumber, 40.dp, icon = 24.dp, shape = CircleShape, color = palette.iconCircle)
        Column(Modifier.weight(1f)) {
            Txt(item.title, maxLines = 1)
            Txt(item.category.categoryName, size = 12, color = palette.muted, maxLines = 1)
        }
        Amount(money.format(item.transaction.amount, !item.isExpense), color = if (item.isExpense) palette.text else palette.income)
    }
}

@Composable
private fun SavedSearches(data: AppData, model: AppModel, onOpen: (SavedSearch) -> Unit) = Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    SectionTitle("Saved searches", size = 14, color = palette.muted)
    val money = money
    RowGroup(data.savedSearches.map { saved ->
        {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) { SettingRow(Icons.Filled.Search, saved.describe(data, money), showArrow = false) { onOpen(saved) } }
                Icon(
                    Icons.Filled.Close, "Remove",
                    Modifier.size(44.dp).clip(CircleShape).clickable {
                        model.launch {
                            model.actions.deleteSearch(saved.id)
                            model.show("Search removed") { model.actions.save(saved) }
                        }
                    }.padding(12.dp), palette.muted
                )
            }
        }
    })
}

private fun SavedSearch.describe(data: AppData, money: Money): String = listOfNotNull(
    text.takeIf { it.isNotEmpty() }, categoryId?.let { data.category(it)?.categoryName }, accountId?.let { data.account(it)?.bankName },
    minAmount?.let { "over ${money.format(it)}" }, typeOptions.firstOrNull { it.first == type }?.second,
    monthOptions.firstOrNull { it.first == months }?.second
).joinToString(", ")
