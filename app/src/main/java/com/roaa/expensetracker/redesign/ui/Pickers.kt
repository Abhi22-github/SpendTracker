package com.roaa.expensetracker.redesign.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.roaa.expensetracker.model.CategoryClass
import com.roaa.expensetracker.redesign.data.AppData
import com.roaa.expensetracker.redesign.logic.parseTyped
import com.roaa.expensetracker.redesign.logic.pressKey
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/** All categories of [type] with a search box. [onNew] is null where a new one cannot be made. */
@Composable
fun CategorySheet(
    data: AppData, type: String, selected: Long?, onDismiss: () -> Unit, onNew: (() -> Unit)?, onPick: (CategoryClass) -> Unit
) = Sheet(
    "Choose category", onDismiss,
    bottom = onNew?.let { { BigButton("New category", Modifier.fillMaxWidth(), ButtonKind.Second) { onDismiss(); it() } } }
) {
    var search by remember { mutableStateOf("") }
    Field("Search", search, "Find a category", showLabel = false) { search = it }
    val list = data.categories.filter { it.categoryType == type && it.categoryName.contains(search.trim(), ignoreCase = true) }
    if (list.isEmpty()) Txt("No category called “${search.trim()}”", weight = 500, color = palette.muted)
    TileGrid(list, if (LocalDensity.current.fontScale > LARGE_FONT) 3 else 4) {
        ChoiceTile(it.categoryIconNumber, it.categoryId == selected, it.categoryName) { onPick(it); onDismiss() }
    }
}

private const val LARGE_FONT = 1.3f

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
fun AccountSheet(data: AppData, selected: Long?, onDismiss: () -> Unit, title: String = "Paid with", onPick: (Long) -> Unit) =
    PickSheet(title, data.accounts.map { it.bankAccountId to it.bankName }, selected, onDismiss, onPick)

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
        val label = if (amount == null && emptyButton != null) emptyButton else button
        BigButton(label, Modifier.fillMaxWidth(), enabled = amount != null || emptyButton != null) { onDone(amount); onDismiss() }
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
    val done = { onDone(text.trim()); onDismiss() }
    Sheet(title, onDismiss, bottom = { BigButton("Done", Modifier.fillMaxWidth(), onClick = done) }) {
        Field(
            label, text, placeholder, Modifier.focusRequester(focus),
            keyboard = KeyboardOptions(KeyboardCapitalization.Sentences, imeAction = ImeAction.Done), actions = KeyboardActions { done() }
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

private fun LocalDate.toUtcMillis() = atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
private fun Long.toUtcDate() = Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate()
