package com.roaa.expensetracker.redesign.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.roaa.expensetracker.composable.utils.IconState
import com.roaa.expensetracker.model.CategoryClass
import com.roaa.expensetracker.redesign.AppModel
import com.roaa.expensetracker.redesign.Categories
import com.roaa.expensetracker.redesign.CategoryDetail
import com.roaa.expensetracker.redesign.EditCategory
import com.roaa.expensetracker.redesign.LocalNav
import com.roaa.expensetracker.redesign.data.AppData
import com.roaa.expensetracker.redesign.ui.AmountField
import com.roaa.expensetracker.redesign.ui.BigButton
import com.roaa.expensetracker.redesign.ui.ButtonKind
import com.roaa.expensetracker.redesign.ui.ChoiceTile
import com.roaa.expensetracker.redesign.ui.ConfirmDialog
import com.roaa.expensetracker.redesign.ui.Field
import com.roaa.expensetracker.redesign.ui.FloatingButton
import com.roaa.expensetracker.redesign.ui.IconTile
import com.roaa.expensetracker.redesign.ui.Line
import com.roaa.expensetracker.redesign.ui.QUESTION_ICON
import com.roaa.expensetracker.redesign.ui.RoundButton
import com.roaa.expensetracker.redesign.ui.Segments
import com.roaa.expensetracker.redesign.ui.SmallButton
import com.roaa.expensetracker.redesign.ui.SubScreen
import com.roaa.expensetracker.redesign.ui.TileGrid
import com.roaa.expensetracker.redesign.ui.Txt
import com.roaa.expensetracker.redesign.ui.money
import com.roaa.expensetracker.redesign.ui.palette
import com.roaa.expensetracker.redesign.ui.rememberLeave
import com.roaa.expensetracker.utilities.Constants.EXPENSE
import com.roaa.expensetracker.utilities.Constants.INCOME

@Composable
fun CategoriesScreen(data: AppData, model: AppModel) {
    val nav = LocalNav.current
    var type by rememberSaveable { mutableStateOf(EXPENSE) }
    SubScreen("Categories", nav::back, spacing = 16.dp, floating = { FloatingButton("New") { nav.open(EditCategory(type = type)) } }) {
        Segments(listOf(EXPENSE to "Expense", INCOME to "Income"), type, Modifier.fillMaxWidth()) { type = it }
        key(type) {
            SortableCategories(data, data.categories.filter { it.categoryType == type }) { ids -> model.launch { model.actions.saveOrder(ids) } }
        }
    }
}

/** Rows that change places while one is held and dragged. The new order is saved when it is let go. */
@Composable
private fun SortableCategories(data: AppData, saved: List<CategoryClass>, onOrder: (List<Long>) -> Unit) {
    val nav = LocalNav.current
    val haptic = LocalHapticFeedback.current
    var list by remember(saved) { mutableStateOf(saved) }
    var draggedId by remember { mutableStateOf<Long?>(null) }
    var offset by remember { mutableFloatStateOf(0f) }
    val current by rememberUpdatedState(list)
    fun move(id: Long, by: Int): Boolean {
        val from = current.indexOfFirst { it.categoryId == id }
        val to = from + by
        if (from < 0 || to !in current.indices) return false
        list = current.toMutableList().apply { add(to, removeAt(from)) }
        return true
    }
    Column {
        list.forEach { category ->
            val id = category.categoryId
            key(id) {
                val isDragged = id == draggedId
                Column(
                    Modifier.zIndex(if (isDragged) 1f else 0f).graphicsLayer { translationY = if (isDragged) offset else 0f }
                        .background(if (isDragged) palette.card else palette.background)
                        .pointerInput(id) {
                            val drop = { draggedId = null; offset = 0f; onOrder(list.map { it.categoryId }) }
                            detectDragGesturesAfterLongPress(
                                onDragStart = { draggedId = id; offset = 0f; haptic.performHapticFeedback(HapticFeedbackType.LongPress) },
                                onDragEnd = drop, onDragCancel = drop
                            ) { change, amount ->
                                change.consume()
                                offset += amount.y
                                val row = size.height
                                if (offset > row / 2 && move(id, 1)) offset -= row
                                if (offset < -row / 2 && move(id, -1)) offset += row
                            }
                        }
                ) {
                    val limit = data.limitOf(id)?.let { "${money.format(it)} limit" } ?: if (category.categoryType == EXPENSE) "No limit" else null
                    Row(
                        Modifier.fillMaxWidth().clickable { nav.open(CategoryDetail(id, data.period.key)) }.semantics {
                            customActions = listOf(
                                CustomAccessibilityAction("Move up") { move(id, -1).also { if (it) onOrder(list.map { c -> c.categoryId }) } },
                                CustomAccessibilityAction("Move down") { move(id, 1).also { if (it) onOrder(list.map { c -> c.categoryId }) } },
                            )
                        }.heightIn(min = 53.dp).padding(vertical = 8.dp),
                        Arrangement.spacedBy(12.dp), Alignment.CenterVertically
                    ) {
                        IconTile(category.categoryIconNumber, 36.dp)
                        Txt(category.categoryName, Modifier.weight(1f), maxLines = 1)
                        if (limit != null) Txt(limit, size = 14, color = palette.muted)
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, Modifier.size(20.dp), palette.muted)
                    }
                    Line()
                }
            }
        }
    }
}

private const val FEW_ICONS = 15
private const val MAX_NAME = 30
private const val DEFAULT_ICON = 4
private const val DEFAULT_COLOR = 1

@Composable
fun EditCategoryScreen(data: AppData, model: AppModel, route: EditCategory) {
    val nav = LocalNav.current
    val old = data.category(route.id)
    val oldLimit = data.limitOf(route.id)
    var name by rememberSaveable { mutableStateOf(old?.categoryName.orEmpty()) }
    var type by rememberSaveable { mutableStateOf(route.type) }
    var icon by rememberSaveable { mutableIntStateOf(old?.categoryIconNumber ?: DEFAULT_ICON) }
    var limit by rememberSaveable { mutableStateOf(oldLimit) }
    var showsAll by rememberSaveable { mutableStateOf(false) }
    var isDeleting by remember { mutableStateOf(false) }
    val isTaken = data.categories.any { it.categoryId != route.id && it.categoryType == type && it.categoryName.equals(name.trim(), ignoreCase = true) }
    val isChanged = name != old?.categoryName.orEmpty() || icon != (old?.categoryIconNumber ?: DEFAULT_ICON) || limit != oldLimit
    val leave = rememberLeave(isChanged, name.ifBlank { "This category" }, nav::back)
    val other = data.categories.firstOrNull { it.categoryType == type && it.categoryId != route.id && it.categoryName.startsWith("Other") }

    SubScreen(if (old == null) "New category" else "Edit category", leave, actions = {
        if (old != null && other != null) RoundButton(Icons.Filled.Delete, "Delete") { isDeleting = true }
    }, bottom = {
        BigButton("Save", Modifier.fillMaxWidth(), enabled = name.isNotBlank() && !isTaken) {
            val category = CategoryClass(route.id, name.trim(), old?.categoryColorNumber ?: DEFAULT_COLOR, icon, type, true)
            model.launch { model.actions.saveCategory(category, limit.takeIf { type == EXPENSE }, data.period, oldLimit != null) }
            nav.back()
        }
    }) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.Bottom) {
            IconTile(icon, 72.dp)
            Field(
                "Name", name, "For example, Travel", Modifier.weight(1f), if (isTaken) "This name is already used" else null,
                KeyboardOptions(KeyboardCapitalization.Sentences)
            ) { name = it.take(MAX_NAME) }
        }
        // What is filed under it has a type of its own, so an existing category keeps its type
        if (old == null) Segments(listOf(EXPENSE to "Expense", INCOME to "Income"), type, Modifier.fillMaxWidth()) { type = it }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Txt("Icon", Modifier.padding(start = 4.dp), 14, color = palette.muted)
            val all = IconState.entries.map { it.number }.filter { it != QUESTION_ICON }
            val few = all.take(FEW_ICONS).let { if (icon in it || icon == QUESTION_ICON) it else it.dropLast(1) + icon }
            TileGrid(if (showsAll) all else few, 5) { ChoiceTile(it, 54.dp, it == icon, description = "Icon $it") { icon = it } }
            SmallButton(
                if (showsAll) "Show fewer" else "Show all ${all.size}", Modifier.align(Alignment.CenterHorizontally), ButtonKind.Quiet
            ) { showsAll = !showsAll }
        }
        if (type == EXPENSE) AmountField("Monthly limit, optional", limit, emptyButton = "No limit") { limit = it }
    }
    if (isDeleting && old != null && other != null) {
        val count = data.transactions.count { it.transaction.categoryId == route.id }
        val moved = when (count) {
            0 -> "Nothing is filed under it."
            1 -> "Its transaction moves to ${other.categoryName}."
            else -> "Its $count transactions move to ${other.categoryName}."
        }
        ConfirmDialog(Icons.Filled.Delete, "Delete ${old.categoryName}?", moved, "Delete", "Keep it", true, {
            model.launch { model.actions.deleteCategory(old, other) }
            nav.backTo(Categories)
        }) { isDeleting = false }
    }
}
