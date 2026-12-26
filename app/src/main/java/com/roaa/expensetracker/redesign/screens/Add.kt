package com.roaa.expensetracker.redesign.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.roaa.expensetracker.model.CategoryClass
import com.roaa.expensetracker.redesign.Add
import com.roaa.expensetracker.redesign.AppModel
import com.roaa.expensetracker.redesign.EditCategory
import com.roaa.expensetracker.redesign.LocalNav
import com.roaa.expensetracker.redesign.data.AppData
import com.roaa.expensetracker.redesign.data.toDateTime
import com.roaa.expensetracker.redesign.logic.MAX_WHOLE_DIGITS
import com.roaa.expensetracker.redesign.logic.parseTyped
import com.roaa.expensetracker.redesign.logic.pressKey
import com.roaa.expensetracker.redesign.ui.AccountSheet
import com.roaa.expensetracker.redesign.ui.Amount
import com.roaa.expensetracker.redesign.ui.BigButton
import com.roaa.expensetracker.redesign.ui.CategorySheet
import com.roaa.expensetracker.redesign.ui.DateSheet
import com.roaa.expensetracker.redesign.ui.IconTile
import com.roaa.expensetracker.redesign.ui.Keypad
import com.roaa.expensetracker.redesign.ui.LineTile
import com.roaa.expensetracker.redesign.ui.Lucide
import com.roaa.expensetracker.redesign.ui.MAX_TEXT
import com.roaa.expensetracker.redesign.ui.RoundButton
import com.roaa.expensetracker.redesign.ui.Segments
import com.roaa.expensetracker.redesign.ui.SidePadding
import com.roaa.expensetracker.redesign.ui.Txt
import com.roaa.expensetracker.redesign.ui.bottomGap
import com.roaa.expensetracker.redesign.ui.card
import com.roaa.expensetracker.redesign.ui.choice
import com.roaa.expensetracker.redesign.ui.fieldStyle
import com.roaa.expensetracker.redesign.ui.money
import com.roaa.expensetracker.redesign.ui.palette
import com.roaa.expensetracker.redesign.ui.rememberLeave
import com.roaa.expensetracker.redesign.ui.swap
import com.roaa.expensetracker.redesign.ui.vibrateDone
import com.roaa.expensetracker.redesign.ui.withWeekday
import com.roaa.expensetracker.utilities.Constants.CASH
import com.roaa.expensetracker.utilities.Constants.EXPENSE
import com.roaa.expensetracker.utilities.Constants.INCOME
import com.roaa.expensetracker.utilities.toLocalDate
import com.roaa.expensetracker.utilities.toLong
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.time.LocalDateTime
import java.time.LocalTime
import kotlin.math.abs

private enum class Picking { Category, Date, Account }

/** What a note was taken for. A null [category] means that nobody is sure. */
private class Guess(val note: String, val type: String, val category: CategoryClass?)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddScreen(data: AppData, model: AppModel, route: Add) {
    val nav = LocalNav.current
    val view = LocalView.current
    val focus = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    var type by rememberSaveable { mutableStateOf(route.type.ifEmpty { data.category(route.categoryId)?.categoryType ?: EXPENSE }) }
    var typed by rememberSaveable { mutableStateOf(route.amount) }
    var note by rememberSaveable { mutableStateOf(route.note) }
    // 0 means not chosen by the person yet
    var categoryId by rememberSaveable { mutableLongStateOf(route.categoryId) }
    var accountId by rememberSaveable { mutableLongStateOf(route.accountId) }
    var day by rememberSaveable { mutableLongStateOf(if (route.day > 0) route.day else data.today.toLong()) }
    var picking by remember { mutableStateOf<Picking?>(null) }
    // Highest category id before "New category" was opened, so the new one can be chosen on return
    var newAfter by rememberSaveable { mutableLongStateOf(0) }
    var guess by remember { mutableStateOf<Guess?>(null) }
    var isFinding by remember { mutableStateOf(false) }
    var isTooLong by remember { mutableStateOf(false) }
    var hasFailed by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }

    val about = note.trim()
    val picked = data.category(categoryId)?.takeIf { it.categoryType == type }
    val usual = remember(data.transactions, data.categories, type) { usualCategory(data, type) }
    val canSuggest = data.settings.suggestCategory
    val isGuessing = canSuggest && about.isNotEmpty() && picked == null
    val isGuessed = guess?.note == about && guess?.type == type
    // Until the new guess is there, the last one stays
    val shownGuess = guess?.takeIf { isGuessing && it.type == type }
    val category = picked ?: if (!isGuessing) usual else if (isFinding) null else if (shownGuess != null) shownGuess.category else usual
    val account = data.account(accountId)
        ?: data.account(if (type == INCOME) data.settings.lastIncomeAccountId else data.settings.lastAccountId)
        ?: data.accounts.firstOrNull { type == INCOME && it.accountType != CASH } ?: data.accounts.firstOrNull()
    val amount = parseTyped(typed)
    val needsCategory = category == null && (!isGuessing || isGuessed)

    if (canSuggest) LaunchedEffect(Unit) { model.prepareSuggestions() }
    LaunchedEffect(data.categories) {
        if (newAfter > 0) data.categories.filter { it.categoryId > newAfter && it.categoryType == type }.maxByOrNull { it.categoryId }?.let {
            categoryId = it.categoryId
            newAfter = 0
        }
    }
    LaunchedEffect(about, type, isGuessing) {
        isFinding = false
        if (!isGuessing || isGuessed) return@LaunchedEffect
        delay(TYPING_MILLIS)
        val slow = launch { delay(SLOW_MILLIS); isFinding = true }
        guess = Guess(about, type, model.suggestCategory(about, type))
        slow.cancel()
        isFinding = false
    }
    val isKeyboardOpen = WindowInsets.isImeVisible
    var wasOpen by remember { mutableStateOf(false) }
    LaunchedEffect(isKeyboardOpen) {
        if (wasOpen && !isKeyboardOpen) focus.clearFocus()
        wasOpen = isKeyboardOpen
    }

    val shownAmount = (if (type == INCOME) "+" else "") + money.typed(typed)
    val leave = rememberLeave(amount != null || about.isNotEmpty(), listOf(shownAmount, about).filter { it.isNotEmpty() }.joinToString(), nav::back)

    fun open(what: Picking) {
        focus.clearFocus()
        picking = what
    }

    fun save(amount: BigDecimal) {
        if (isSaving || account == null) return
        isSaving = true
        scope.launch {
            val answer = when {
                picked != null -> picked
                !isGuessing -> usual
                isGuessed -> guess?.category
                else -> model.suggestCategory(about, type).also { guess = Guess(about, type, it) }
            }
            if (answer == null) {
                isSaving = false
                return@launch open(Picking.Category)
            }
            val entry = Add(answer.categoryId, account.bankAccountId, day, type, typed, about)
            if (model.add(entry, amount, LocalDateTime.of(day.toLocalDate(), LocalTime.now()))) {
                view.vibrateDone()
                nav.back()
            } else {
                hasFailed = true
                isSaving = false
            }
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize().background(palette.background)) {
        val keyHeight = if (maxHeight < 660.dp) 40.dp else if (maxHeight < 740.dp) 48.dp else 56.dp
        Column(
            Modifier.fillMaxSize().statusBarsPadding().imePadding().padding(horizontal = SidePadding)
                .padding(top = 16.dp, bottom = if (isKeyboardOpen) 16.dp else bottomGap),
            Arrangement.spacedBy(16.dp)
        ) {
            Box(Modifier.fillMaxWidth()) {
                RoundButton(Lucide.Close, "Close", Modifier.align(Alignment.CenterStart).offset(x = (-12).dp), leave)
                Segments(
                    listOf(EXPENSE to "Expense", INCOME to "Income"), type, Modifier.align(Alignment.Center).widthIn(max = 220.dp)
                ) {
                    if (it != type) categoryId = 0
                    type = it
                }
            }
            Column(
                Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                Arrangement.spacedBy(4.dp, Alignment.CenterVertically), Alignment.CenterHorizontally
            ) {
                Amount(shownAmount, Modifier.semantics { heading() }, 34, if (amount == null) palette.muted else palette.text)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Choice("Date", day.toLocalDate().withWeekday(data.today)) { open(Picking.Date) }
                    if (data.accounts.size > 1) {
                        Box(Modifier.size(1.dp, 16.dp).background(palette.fieldLine))
                        Choice("Account", account?.bankName ?: "Account") { open(Picking.Account) }
                    }
                }
                Txt(
                    if (hasFailed) "Could not save. Your entry is still here." else if (isTooLong) "Up to $MAX_WHOLE_DIGITS digits" else "",
                    Modifier.heightIn(min = 20.dp).semantics { liveRegion = LiveRegionMode.Polite }, 13, 500, palette.error, TextAlign.Center
                )
            }
            Column(Modifier.fillMaxWidth().card()) {
                NoteField(note) { note = it.take(MAX_TEXT); hasFailed = false }
                val reason = when {
                    picked != null -> if (canSuggest && about.isNotEmpty()) "Your choice, remembered for next time" else "Your choice"
                    isFinding -> "Reading your note"
                    shownGuess != null -> if (shownGuess.category != null) "Suggested from your note" else "Not sure from this note"
                    category != null -> "Your usual"
                    else -> "Nothing chosen yet"
                }
                CategoryRow(category, if (isFinding) "Finding a category" else "Choose a category", reason, isFinding || (shownGuess?.category != null)) {
                    open(Picking.Category)
                }
            }
            if (!isKeyboardOpen) Keypad(hasDot = true, keyHeight, isPlain = true) { key ->
                val next = pressKey(typed, key)
                isTooLong = next == typed && key.isDigit() && '.' !in typed
                typed = next
                hasFailed = false
            }
            val label = when {
                amount == null -> "Enter an amount"
                needsCategory -> "Choose a category"
                hasFailed -> "Try again"
                else -> "Save ${money.format(amount)}"
            }
            BigButton(label, Modifier.fillMaxWidth(), enabled = amount != null) {
                if (amount != null) if (needsCategory) open(Picking.Category) else save(amount)
            }
        }
    }
    val close = { picking = null }
    when (picking) {
        Picking.Category -> CategorySheet(data, type, category?.categoryId, close, {
            newAfter = data.categories.maxOfOrNull { it.categoryId } ?: 0
            nav.open(EditCategory(type = type))
        }) { categoryId = it.categoryId }
        Picking.Date -> DateSheet(day.toLocalDate(), data.today, close) { day = it.toLong() }
        Picking.Account -> AccountSheet(data, account?.bankAccountId, close) { accountId = it }
        null -> Unit
    }
}

/** Text with a small arrow, below the amount. */
@Composable
private fun Choice(name: String, value: String, onClick: () -> Unit) = Row(
    Modifier.heightIn(min = 44.dp).clip(CircleShape).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 12.dp)
        .semantics { contentDescription = name; stateDescription = value },
    Arrangement.spacedBy(4.dp), Alignment.CenterVertically
) {
    Txt(value, Modifier.widthIn(max = 140.dp), 13, maxLines = 1)
    Icon(Lucide.ChevronDown, null, Modifier.size(16.dp), palette.muted)
}

@Composable
private fun NoteField(note: String, onChange: (String) -> Unit) {
    val focus = LocalFocusManager.current
    var isFocused by remember { mutableStateOf(false) }
    BasicTextField(
        note, onChange, Modifier.padding(horizontal = 16.dp).fillMaxWidth().onFocusChanged { isFocused = it.isFocused }
            .semantics { contentDescription = NOTE_QUESTION },
        singleLine = true, textStyle = fieldStyle(), cursorBrush = SolidColor(palette.orange),
        keyboardOptions = KeyboardOptions(KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions { focus.clearFocus() },
    ) { inner ->
        Column {
            Box(Modifier.fillMaxWidth().heightIn(min = 55.dp), Alignment.CenterStart) {
                if (note.isEmpty()) Txt(NOTE_QUESTION, weight = 500, color = palette.muted, maxLines = 1)
                inner()
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(if (isFocused) palette.orange else palette.line))
        }
    }
}

private const val NOTE_QUESTION = "What was it for?"

/** The category and why it is this one. [other] is shown when there is none. */
@Composable
private fun CategoryRow(category: CategoryClass?, other: String, reason: String, isSuggested: Boolean, onClick: () -> Unit) = AnimatedContent(
    CategoryState(category, other, reason, isSuggested), Modifier.fillMaxWidth(), transitionSpec = { swap() }, label = "category"
) { state -> Row(
    Modifier.fillMaxWidth().clickable(onClickLabel = "Change category", role = Role.Button, onClick = onClick).heightIn(min = 64.dp)
        .padding(horizontal = 16.dp, vertical = 8.dp),
    Arrangement.spacedBy(12.dp), Alignment.CenterVertically
) {
    if (state.category != null) IconTile(state.category.categoryIconNumber) else LineTile(Lucide.Shapes)
    Column(Modifier.weight(1f)) {
        Txt(state.category?.categoryName ?: state.other, maxLines = 1)
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            if (state.isSuggested) Icon(Lucide.Sparkles, null, Modifier.size(20.dp), palette.orange)
            Txt(state.reason, size = 12, weight = 500, color = palette.muted, maxLines = 2)
        }
    }
    Icon(Lucide.ChevronDown, null, Modifier.size(20.dp), palette.muted)
} }

private data class CategoryState(val category: CategoryClass?, val other: String, val reason: String, val isSuggested: Boolean)

/** The category used most around this time of day, or null when nothing was entered yet. */
private fun usualCategory(data: AppData, type: String): CategoryClass? {
    val now = LocalTime.now().hour
    val uses = data.transactions.asSequence().filter { it.transaction.type == type }.take(RECENT).groupBy { it.category.categoryId }
        .mapValues { (_, list) ->
            list.sumOf {
                val apart = abs(it.transaction.dateWithTime.toDateTime().hour - now)
                (if (minOf(apart, 24 - apart) <= HOURS_AROUND) SAME_TIME_WEIGHT else 1).toInt()
            }
        }
    return data.categories.filter { it.categoryType == type && it.categoryId in uses }.maxByOrNull { uses.getValue(it.categoryId) }
}

private const val RECENT = 300
private const val HOURS_AROUND = 2
private const val SAME_TIME_WEIGHT = 5

/** How long nothing is typed before a guess is made, and how long that takes before it is mentioned. */
private const val TYPING_MILLIS = 400L
private const val SLOW_MILLIS = 300L
