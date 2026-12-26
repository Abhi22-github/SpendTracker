package com.roaa.expensetracker.redesign.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberDateRangePickerState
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.roaa.expensetracker.model.CategoryClass
import com.roaa.expensetracker.redesign.data.AppData
import com.roaa.expensetracker.redesign.data.hasBalance
import com.roaa.expensetracker.redesign.logic.parseTyped
import com.roaa.expensetracker.redesign.logic.pressKey
import com.roaa.expensetracker.utilities.Constants.CASH
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset
import java.time.format.TextStyle
import java.time.temporal.WeekFields

/** All categories of [type], with a search box when there are many. [onNew] is null where a new one cannot be made. */
@Composable
fun CategorySheet(
    data: AppData, type: String, selected: Long?, onDismiss: () -> Unit, onNew: (() -> Unit)?, onPick: (CategoryClass) -> Unit
) = Sheet(
    "Choose category", onDismiss,
    bottom = onNew?.let { { BigButton("New category", Modifier.fillMaxWidth(), ButtonKind.Second) { onDismiss(); it() } } }
) {
    val close = closeSheet
    var search by remember { mutableStateOf("") }
    val all = data.categories.filter { it.categoryType == type }
    if (all.size > MANY) Field("Search", search, "Find a category", showLabel = false) { search = it }
    val list = all.filter { it.categoryName.contains(search.trim(), ignoreCase = true) }
    if (list.isEmpty()) Txt("No category called “${search.trim()}”", weight = 500, color = palette.muted)
    TileGrid(list, if (LocalDensity.current.fontScale > LARGE_FONT) 3 else 4) {
        ChoiceTile(it.categoryIconNumber, it.categoryId == selected, it.categoryName, isCard = true) { onPick(it); close() }
    }
}

private const val LARGE_FONT = 1.3f
private const val MANY = 12

/** Lays [items] out in equal columns. */
@Composable
fun <T> TileGrid(items: List<T>, columns: Int, gap: Dp = 16.dp, item: @Composable (T) -> Unit) = Column(verticalArrangement = Arrangement.spacedBy(gap)) {
    items.chunked(columns).forEach { row ->
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(4.dp)) {
            row.forEach { Box(Modifier.weight(1f), Alignment.TopCenter) { item(it) } }
            repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

@Composable
fun AccountSheet(
    data: AppData, selected: Long?, onDismiss: () -> Unit, title: String = "Choose account", onPick: (Long) -> Unit
) = Sheet(title, onDismiss) {
    val close = closeSheet
    RowGroup(data.accounts.map { account ->
        {
            val isChosen = account.bankAccountId == selected
            val balance = if (account.hasBalance) money.format(account.currentAmount) else "No balance set"
            BaseRow(
                account.bankName, balance,
                Modifier.selectable(isChosen, role = Role.RadioButton) { onPick(account.bankAccountId); close() }.heightIn(min = 64.dp),
                { LineTile(if (account.accountType == CASH) Lucide.Wallet else Lucide.Bank) }
            ) { if (isChosen) Icon(Lucide.Check, null, Modifier.size(20.dp), palette.orange) }
        }
    })
}

/** First letters of the weekdays above the days of a month, starting as the region does. */
@Composable
fun WeekdayRow() {
    val locale = LocalLocale.current.platformLocale
    val first = WeekFields.of(locale).firstDayOfWeek
    Row(Modifier.fillMaxWidth()) {
        (0L..6L).forEach {
            val weekday = first.plus(it)
            Txt(
                weekday.getDisplayName(TextStyle.NARROW, locale),
                Modifier.weight(1f).semantics { contentDescription = weekday.getDisplayName(TextStyle.FULL, locale) },
                12, 500, palette.muted, TextAlign.Center, 1
            )
        }
    }
}

/** Splits [days] into weeks. Null is an empty place before the first or after the last one. */
@Composable
fun weeksOf(days: List<LocalDate>): List<List<LocalDate?>> {
    val first = WeekFields.of(LocalLocale.current.platformLocale).firstDayOfWeek
    val blanks = (days.first().dayOfWeek.value - first.value + 7) % 7
    return (List<LocalDate?>(blanks) { null } + days).chunked(7).map { it + List(7 - it.size) { null } }
}

/** Day of an entry: today, yesterday or a month to pick from. Days after [today] are off. */
@Composable
fun DateSheet(selected: LocalDate, today: LocalDate, onDismiss: () -> Unit, onPick: (LocalDate) -> Unit) = Sheet("Choose date", onDismiss) {
    var month by remember { mutableStateOf(YearMonth.from(selected)) }
    val close = closeSheet
    val pick = { day: LocalDate -> onPick(day); close() }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(today to "Today", today.minusDays(1) to "Yesterday").forEach { (day, name) ->
            Box(
                Modifier.weight(1f).heightIn(min = 40.dp).clip(CircleShape).border(1.dp, if (day == selected) palette.orange else palette.fieldLine, CircleShape)
                    .selectable(day == selected, role = Role.RadioButton) { pick(day) },
                Alignment.Center
            ) { Txt(name, size = 13, maxLines = 1) }
        }
    }
    Column(Modifier.fillMaxWidth().card().padding(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RoundButton(Lucide.ChevronLeft, "Previous month") { month = month.minusMonths(1) }
            Txt("${month.monthName} ${month.year}", Modifier.weight(1f).semantics { heading() }, align = TextAlign.Center, maxLines = 1)
            val hasNext = month < YearMonth.from(today)
            RoundButton(Lucide.ChevronRight, "Next month", Modifier.alpha(if (hasNext) 1f else 0.35f)) { if (hasNext) month = month.plusMonths(1) }
        }
        WeekdayRow()
        val weeks = weeksOf((1..month.lengthOfMonth()).map(month::atDay))
        // Always as tall as the longest month, so that the arrows stay where they are
        (weeks + List(MAX_WEEKS - weeks.size) { emptyList() }).forEach { week ->
            Row(Modifier.fillMaxWidth().height(44.dp)) {
                week.forEach { day ->
                    if (day == null) Spacer(Modifier.weight(1f)) else {
                        val on = day == selected
                        Box(
                            Modifier.weight(1f).fillMaxHeight().selectable(on, day <= today, Role.RadioButton) { pick(day) }
                                .semantics { contentDescription = day.dayMonthLong },
                            Alignment.Center
                        ) {
                            Box(Modifier.size(40.dp).background(if (on) palette.orange else Color.Transparent, CircleShape), Alignment.Center) {
                                Amount(
                                    day.dayOfMonth.toString(), Modifier.clearAndSetSemantics {}, 15,
                                    if (on) palette.onOrange else if (day > today) palette.muted.copy(alpha = 0.5f) else palette.text, weight = 500
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private const val MAX_WEEKS = 6

/** Number pad in a sheet. An empty amount is only accepted when [emptyButton] says what that means. */
@Composable
fun AmountSheet(
    title: String, initial: BigDecimal?, onDismiss: () -> Unit, emptyButton: String? = null, button: String = "Done",
    onDone: (BigDecimal?) -> Unit
) {
    var text by remember { mutableStateOf(initial?.takeIf { it.signum() > 0 }?.stripTrailingZeros()?.toPlainString().orEmpty()) }
    // The first key replaces the old amount instead of adding to it
    var isFirst by remember { mutableStateOf(true) }
    val amount = parseTyped(text)
    Sheet(title, onDismiss, bottom = {
        val close = closeSheet
        val label = if (amount == null && emptyButton != null) emptyButton else button
        BigButton(label, Modifier.fillMaxWidth(), enabled = amount != null || emptyButton != null) { onDone(amount); close() }
    }) {
        Amount(money.typed(text), Modifier.align(Alignment.CenterHorizontally), 34)
        Keypad(hasDot = true) {
            text = pressKey(if (isFirst && it.isDigit()) "" else text, it)
            isFirst = false
        }
    }
}

/** One line of text in a sheet with the keyboard already open. */
@Composable
fun TextSheet(title: String, label: String, initial: String, placeholder: String, onDismiss: () -> Unit, onDone: (String) -> Unit) {
    var text by remember { mutableStateOf(initial) }
    val focus = remember { FocusRequester() }
    Sheet(title, onDismiss, bottom = {
        val close = closeSheet
        BigButton("Done", Modifier.fillMaxWidth()) { onDone(text.trim()); close() }
    }) {
        val close = closeSheet
        Field(
            label, text, placeholder, Modifier.focusRequester(focus),
            keyboard = KeyboardOptions(KeyboardCapitalization.Sentences, imeAction = ImeAction.Done), actions = KeyboardActions { onDone(text.trim()); close() }
        ) { text = it.take(MAX_TEXT) }
    }
    LaunchedEffect(Unit) { focus.requestFocus() }
}

const val MAX_TEXT = 60

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateDialog(initial: LocalDate, onDismiss: () -> Unit, from: LocalDate? = null, to: LocalDate? = null, onPick: (LocalDate) -> Unit) {
    val state = rememberDatePickerState(initial.toUtcMillis(), selectableDates = object : SelectableDates {
        override fun isSelectableDate(utcTimeMillis: Long): Boolean {
            val date = utcTimeMillis.toUtcDate()
            return (from == null || date >= from) && (to == null || date <= to)
        }

        override fun isSelectableYear(year: Int) = (from == null || year >= from.year) && (to == null || year <= to.year)
    })
    DatePickerDialog(
        onDismiss,
        confirmButton = {
            SmallButton("Choose", Modifier.padding(end = 12.dp, bottom = 8.dp), ButtonKind.Main, enabled = state.selectedDateMillis != null) {
                state.selectedDateMillis?.let { onPick(it.toUtcDate()) }
                onDismiss()
            }
        },
        dismissButton = { SmallButton("Cancel", kind = ButtonKind.Quiet, onClick = onDismiss) },
        colors = DatePickerDefaults.colors(containerColor = palette.background)
    ) { DatePicker(state, colors = DatePickerDefaults.colors(containerColor = palette.background)) }
}

/** Android's picker for a first and a last day, up to [to]. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatesDialog(initial: ClosedRange<LocalDate>?, to: LocalDate, onDismiss: () -> Unit, onPick: (ClosedRange<LocalDate>) -> Unit) {
    val state = rememberDateRangePickerState(
        initial?.start?.toUtcMillis(), initial?.endInclusive?.toUtcMillis(), initialDisplayedMonthMillis = (initial?.start ?: to).toUtcMillis(),
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis.toUtcDate() <= to
            override fun isSelectableYear(year: Int) = year <= to.year
        }
    )
    DatePickerDialog(
        onDismiss,
        confirmButton = {
            SmallButton("Choose", Modifier.padding(end = 12.dp, bottom = 8.dp), ButtonKind.Main, enabled = state.selectedStartDateMillis != null) {
                val start = state.selectedStartDateMillis?.toUtcDate() ?: return@SmallButton
                onPick(start..(state.selectedEndDateMillis?.toUtcDate() ?: start))
                onDismiss()
            }
        },
        dismissButton = { SmallButton("Cancel", kind = ButtonKind.Quiet, onClick = onDismiss) },
        colors = DatePickerDefaults.colors(containerColor = palette.background)
    ) {
        DateRangePicker(
            state, Modifier.weight(1f), title = { Txt("Pick dates", Modifier.padding(start = 24.dp, top = 24.dp), 13, 500, palette.muted) },
            colors = DatePickerDefaults.colors(containerColor = palette.background, dayInSelectionRangeContainerColor = palette.soft)
        )
    }
}

private fun LocalDate.toUtcMillis() = atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
private fun Long.toUtcDate() = Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate()
