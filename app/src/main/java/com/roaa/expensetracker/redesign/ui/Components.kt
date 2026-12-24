package com.roaa.expensetracker.redesign.ui

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.roaa.expensetracker.R
import com.roaa.expensetracker.composable.utils.IconState
import com.roaa.expensetracker.redesign.logic.KEY_DELETE
import com.roaa.expensetracker.redesign.logic.Money

val LocalMoney = staticCompositionLocalOf { Money("INR", "₹", "IN") }
val money: Money @Composable get() = LocalMoney.current

val SidePadding = 16.dp
val BarHeight = 68.dp

/** Space below the lowest element: 20dp, or a little more than a tall navigation bar. */
val bottomGap: Dp
    @Composable get() = (WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 8.dp).coerceAtLeast(20.dp)

/** What a tab needs below its content so that the last row can scroll clear of the bottom bar. */
val tabBottomPadding: Dp @Composable get() = bottomGap + BarHeight + 24.dp

// Text

private val lineHeights = mapOf(11 to 14, 12 to 16, 14 to 20, 16 to 24, 20 to 28, 28 to 36, 36 to 44)

@Composable
fun Txt(
    text: String, modifier: Modifier = Modifier, size: Int = 16, weight: Int = 600, color: Color = palette.text,
    align: TextAlign? = null, maxLines: Int = Int.MAX_VALUE,
) = Text(
    text, modifier, color = color, fontSize = size.sp, fontWeight = FontWeight(weight), fontFamily = Manrope,
    lineHeight = (lineHeights[size] ?: (size * 5 / 4)).sp, textAlign = align, maxLines = maxLines, letterSpacing = 0.sp,
    overflow = TextOverflow.Ellipsis,
    // Titles break into lines of about the same length
    style = if (size >= 20) LocalTextStyle.current.copy(lineBreak = LineBreak.Heading) else LocalTextStyle.current,
)

/** An amount. It stays on one line and is never cut off: a long one shrinks. */
@Composable
fun Amount(
    text: String, modifier: Modifier = Modifier, size: Int = 16, color: Color = palette.text, align: TextAlign? = null,
) = Text(
    text, modifier, color = color, fontSize = size.sp, fontFamily = Outfit, fontWeight = FontWeight.Medium,
    lineHeight = (size * 5 / 4).sp, textAlign = align, maxLines = 1, softWrap = false,
    letterSpacing = if (size >= 50) (-1).sp else 0.sp,
    autoSize = if (size > 20) TextAutoSize.StepBased(minFontSize = 16.sp, maxFontSize = size.sp) else null,
)

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier, size: Int = 16, color: Color = palette.text) =
    Txt(text, modifier.semantics { heading() }, size, 700, color)

// Screen frames

/** Screen without a back button: large title with round buttons next to it. */
@Composable
fun TabHeader(title: String, actions: @Composable RowScope.() -> Unit = {}) = Row(
    Modifier.fillMaxWidth().heightIn(min = 44.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically
) {
    Txt(title, Modifier.weight(1f).semantics { heading() }, 28, 700, maxLines = 1)
    actions()
}

/**
 * Full screen opened from another one: back button, title, scrolling [content] and an optional [bottom]
 * that stays in place, above the keyboard when it is open.
 */
@Composable
fun SubScreen(
    title: String, onBack: () -> Unit, modifier: Modifier = Modifier, spacing: Dp = 20.dp,
    actions: @Composable RowScope.() -> Unit = {}, bottom: (@Composable ColumnScope.() -> Unit)? = null,
    floating: (@Composable BoxScope.() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit,
) = Box(modifier.fillMaxSize().background(palette.background)) {
    Column(Modifier.fillMaxSize().statusBarsPadding().imePadding().padding(horizontal = SidePadding)) {
        SubHeader(title, onBack, actions)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState())
                .padding(top = spacing, bottom = if (floating != null) bottomGap + 72.dp else 16.dp),
            Arrangement.spacedBy(spacing), content = content
        )
        if (bottom != null) Column(Modifier.fillMaxWidth().padding(bottom = bottomGap), Arrangement.spacedBy(8.dp), content = bottom)
    }
    if (floating != null) Box(Modifier.align(Alignment.BottomEnd).padding(end = SidePadding, bottom = bottomGap), content = floating)
}

@Composable
fun SubHeader(title: String, onBack: () -> Unit, actions: @Composable RowScope.() -> Unit = {}) = Row(
    Modifier.fillMaxWidth().padding(top = 12.dp).heightIn(min = 44.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically
) {
    RoundButton(Icons.AutoMirrored.Filled.ArrowBack, "Back", onClick = onBack)
    Txt(title, Modifier.weight(1f).semantics { heading() }, 20, 700, maxLines = 1)
    actions()
}

// Buttons

@Composable
fun RoundButton(icon: ImageVector, label: String, modifier: Modifier = Modifier, onClick: () -> Unit) = Box(
    modifier.size(44.dp).clip(CircleShape).background(palette.card).clickable(role = Role.Button, onClick = onClick),
    Alignment.Center
) { Icon(icon, label, Modifier.size(24.dp), palette.text) }

enum class ButtonKind { Main, Second, Grey, Quiet, Delete }

@Composable
fun BigButton(
    text: String, modifier: Modifier = Modifier, kind: ButtonKind = ButtonKind.Main, enabled: Boolean = true,
    height: Dp = 56.dp, radius: Dp = 20.dp, size: Int = 16, onClick: () -> Unit,
) {
    val p = palette
    val (back, front) = when {
        !enabled -> p.field to p.muted
        kind == ButtonKind.Main -> p.orange to p.onOrange
        kind == ButtonKind.Second -> p.soft to p.onSoft
        kind == ButtonKind.Grey -> p.field to p.text
        kind == ButtonKind.Delete -> p.overCard to p.onOverCard
        else -> Color.Transparent to p.onSoft
    }
    Box(
        modifier.heightIn(min = height).clip(RoundedCornerShape(radius)).background(back)
            .clickable(enabled, role = Role.Button, onClick = onClick).padding(horizontal = 16.dp, vertical = 8.dp),
        Alignment.Center
    ) { Txt(text, size = size, weight = 700, color = front, align = TextAlign.Center) }
}

/** 44dp high button used inside cards. */
@Composable
fun SmallButton(text: String, modifier: Modifier = Modifier, kind: ButtonKind = ButtonKind.Main, enabled: Boolean = true, onClick: () -> Unit) =
    BigButton(text, modifier, kind, enabled, 44.dp, 24.dp, 14, onClick)

@Composable
fun FloatingButton(text: String, onClick: () -> Unit) = Row(
    Modifier.shadow(12.dp, RoundedCornerShape(28.dp), ambientColor = palette.shadow, spotColor = palette.shadow)
        .heightIn(min = 56.dp).clip(RoundedCornerShape(28.dp)).background(palette.orange)
        .clickable(role = Role.Button, onClick = onClick).padding(start = 18.dp, end = 24.dp),
    Arrangement.spacedBy(8.dp), Alignment.CenterVertically
) {
    Icon(Icons.Filled.Add, null, Modifier.size(24.dp), palette.onOrange)
    Txt(text, weight = 700, color = palette.onOrange)
}

// Choices

/** Two or three options in one track, such as Expense and Income. */
@Composable
fun <T> Segments(options: List<Pair<T, String>>, selected: T, modifier: Modifier = Modifier, onSelect: (T) -> Unit) = Row(
    modifier.clip(RoundedCornerShape(26.dp)).background(palette.field).padding(4.dp), Arrangement.spacedBy(4.dp)
) {
    options.forEach { (value, label) ->
        val on = value == selected
        val back by animateColorAsState(if (on) palette.soft else palette.soft.copy(alpha = 0f), label = "segment")
        Box(
            Modifier.weight(1f).heightIn(min = 44.dp).clip(RoundedCornerShape(22.dp)).background(back)
                .selectable(on, role = Role.Tab) { onSelect(value) },
            Alignment.Center
        ) { Txt(label, weight = 700, color = if (on) palette.onSoft else palette.muted, maxLines = 1) }
    }
}

/** Separate boxes next to each other, one of them chosen. */
@Composable
fun <T> ChoiceRow(options: List<Pair<T, String>>, selected: T?, onSelect: (T) -> Unit) = Row(
    Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)
) {
    options.forEach { (value, label) ->
        val on = value == selected
        Box(
            Modifier.weight(1f).heightIn(min = 48.dp).clip(RoundedCornerShape(16.dp))
                .background(if (on) palette.soft else palette.card).selectable(on, role = Role.RadioButton) { onSelect(value) },
            Alignment.Center
        ) { Txt(label, size = 14, weight = 700, color = if (on) palette.onSoft else palette.text, maxLines = 1) }
    }
}

/** Amount shortcuts with an orange outline around the chosen one. */
@Composable
fun <T> OutlineChoiceRow(options: List<Pair<T, String>>, selected: T?, onSelect: (T) -> Unit) = Row(
    Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)
) {
    options.forEach { (value, label) ->
        val on = value == selected
        Box(
            Modifier.weight(1f).heightIn(min = 48.dp).clip(RoundedCornerShape(16.dp)).background(palette.card)
                .border(2.dp, if (on) palette.orange else palette.card, RoundedCornerShape(16.dp))
                .selectable(on, role = Role.RadioButton) { onSelect(value) },
            Alignment.Center
        ) { Txt(label, weight = 700, maxLines = 1) }
    }
}

@Composable
fun Toggle(on: Boolean, enabled: Boolean = true) {
    val p = palette
    val track by animateColorAsState(if (on) p.orange else p.field, label = "track")
    Box(
        Modifier.size(52.dp, 32.dp).clip(CircleShape).background(track)
            .then(if (on) Modifier else Modifier.border(2.dp, if (enabled) p.muted else p.line, CircleShape))
            .padding(horizontal = if (on) 4.dp else 6.dp),
        if (on) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        Box(Modifier.size(if (on) 24.dp else 16.dp).background(if (on) p.onOrange else if (enabled) p.muted else p.line, CircleShape))
    }
}

// Cards and rows

@Composable
fun Panel(modifier: Modifier = Modifier, radius: Dp = 20.dp, color: Color = palette.card, padding: Dp = 16.dp, spacing: Dp = 0.dp, content: @Composable ColumnScope.() -> Unit) =
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(radius)).background(color).padding(padding), Arrangement.spacedBy(spacing), content = content)

/** Card that holds rows with thin lines between them. */
@Composable
fun RowGroup(rows: List<@Composable () -> Unit>) = Column(
    Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(palette.card)
) {
    rows.forEachIndexed { i, row ->
        if (i > 0) Line(Modifier.padding(horizontal = 16.dp))
        row()
    }
}

@Composable
fun Line(modifier: Modifier = Modifier) = Box(modifier.fillMaxWidth().height(1.dp).background(palette.line))

/** Row inside a [RowGroup]: icon, title, optional helper line and value. */
@Composable
fun SettingRow(
    icon: ImageVector?, title: String, sub: String? = null, value: String? = null, leading: (@Composable () -> Unit)? = null,
    showArrow: Boolean = true, color: Color = palette.text, onClick: (() -> Unit)?,
) = Row(
    Modifier.fillMaxWidth().then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
        .heightIn(min = 60.dp).padding(horizontal = 16.dp, vertical = 8.dp),
    Arrangement.spacedBy(12.dp), Alignment.CenterVertically
) {
    leading?.invoke()
    if (icon != null) Icon(icon, null, Modifier.size(24.dp), palette.muted)
    Column(Modifier.weight(1f)) {
        Txt(title, color = color, maxLines = 2)
        if (sub != null) Txt(sub, size = 12, color = palette.muted)
    }
    if (value != null) Txt(value, Modifier.widthIn(max = 180.dp), 14, color = palette.muted, maxLines = 1)
    if (onClick != null && showArrow) Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, Modifier.size(20.dp), palette.muted)
}

@Composable
fun SwitchRow(icon: ImageVector?, title: String, sub: String?, on: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit) = Row(
    Modifier.fillMaxWidth().toggleable(on, enabled, Role.Switch, onValueChange = onChange).heightIn(min = 64.dp).padding(horizontal = 16.dp, vertical = 8.dp),
    Arrangement.spacedBy(12.dp), Alignment.CenterVertically
) {
    if (icon != null) Icon(icon, null, Modifier.size(24.dp), palette.muted)
    Column(Modifier.weight(1f)) {
        Txt(title)
        if (sub != null) Txt(sub, size = 12, color = palette.muted)
    }
    Toggle(on, enabled)
}

/** Category or account icon on its rounded tile. The corner is 34% of the size everywhere. */
@Composable
fun IconTile(number: Int, size: Dp, modifier: Modifier = Modifier, icon: Dp = size * 0.55f, shape: Shape = RoundedCornerShape(34), color: Color = palette.iconTile) =
    Box(modifier.size(size).background(color, shape), Alignment.Center) {
        Image(painterResource(IconState.fromNumber(number)), null, Modifier.size(icon), colorFilter = if (number == QUESTION_ICON) ColorFilter.tint(Color(0xFF1F1A13)) else null)
    }

const val QUESTION_ICON = 99

/** Icon that can be chosen, with an orange outline when it is. */
@Composable
fun ChoiceTile(number: Int, size: Dp, selected: Boolean, label: String? = null, description: String? = null, onClick: () -> Unit) = Column(
    Modifier.clip(RoundedCornerShape(16.dp)).selectable(selected, role = Role.RadioButton, onClick = onClick).padding(4.dp)
        .semantics { if (description != null) contentDescription = description },
    Arrangement.spacedBy(4.dp), Alignment.CenterHorizontally
) {
    Box(
        Modifier.border(BorderStroke(2.5.dp, if (selected) palette.orange else Color.Transparent), RoundedCornerShape(36)).padding(4.dp)
    ) { IconTile(number, size) }
    if (label != null) Txt(label, size = 12, weight = if (selected) 700 else 600, align = TextAlign.Center, maxLines = 1)
}

/** Track with the filled part drawn from the left. */
@Composable
fun Bar(share: Float, height: Dp, color: Color = palette.orange, track: Color = palette.field, modifier: Modifier = Modifier) =
    Box(modifier.fillMaxWidth().height(height).clip(CircleShape).background(track)) {
        Box(Modifier.fillMaxWidth(share.coerceIn(0f, 1f)).fillMaxHeight().background(color, CircleShape))
    }

/** The flower shape used behind icons and as decoration. */
@Composable
fun Flower(size: Dp, color: Color, modifier: Modifier = Modifier) =
    Image(painterResource(R.drawable.shape_soft_star_1), null, modifier.size(size), colorFilter = ColorFilter.tint(color))

@Composable
fun FlowerIcon(icon: ImageVector, size: Dp, iconSize: Dp) = Box(contentAlignment = Alignment.Center) {
    Flower(size, palette.soft)
    Icon(icon, null, Modifier.size(iconSize), palette.onSoft)
}

/** What a list shows when there is nothing in it: what it is for and what to do next. */
@Composable
fun EmptyState(
    icon: ImageVector, title: String, text: String, button: String? = null, modifier: Modifier = Modifier,
    kind: ButtonKind = ButtonKind.Main, onClick: () -> Unit = {},
) = Column(modifier.fillMaxWidth(), Arrangement.Center, Alignment.CenterHorizontally) {
    FlowerIcon(icon, 96.dp, 34.dp)
    Spacer(Modifier.height(16.dp))
    Txt(title, Modifier.semantics { heading() }, 20, 700, align = TextAlign.Center)
    Spacer(Modifier.height(4.dp))
    Txt(text, Modifier.padding(horizontal = 24.dp), color = palette.muted, align = TextAlign.Center)
    if (button != null) {
        Spacer(Modifier.height(20.dp))
        BigButton(button, Modifier.defaultMinSize(minWidth = 200.dp), kind, onClick = onClick)
    }
}

// Input

@Composable
fun Field(
    label: String, value: String, placeholder: String, modifier: Modifier = Modifier, error: String? = null,
    keyboard: KeyboardOptions = KeyboardOptions.Default, actions: KeyboardActions = KeyboardActions.Default,
    transform: VisualTransformation = VisualTransformation.None,
    onChange: (String) -> Unit,
) = Column(modifier, Arrangement.spacedBy(6.dp)) {
    Txt(label, Modifier.padding(start = 4.dp), 14, color = palette.muted, maxLines = 1)
    BasicTextField(
        value, onChange, Modifier.fillMaxWidth().semantics { contentDescription = label }, singleLine = true,
        textStyle = fieldStyle(), keyboardOptions = keyboard, keyboardActions = actions,
        visualTransformation = transform, cursorBrush = SolidColor(palette.orange),
    ) { inner ->
        Box(
            Modifier.fillMaxWidth().heightIn(min = 56.dp).clip(RoundedCornerShape(16.dp)).background(palette.field)
                .border(1.dp, if (error != null) palette.error else palette.line, RoundedCornerShape(16.dp)).padding(horizontal = 16.dp, vertical = 12.dp),
            Alignment.CenterStart
        ) {
            if (value.isEmpty()) Txt(placeholder, color = palette.muted, maxLines = 1)
            inner()
        }
    }
    if (error != null) Txt(error, Modifier.padding(start = 4.dp), 12, color = palette.error)
}

@Composable
fun fieldStyle() = TextStyle(color = palette.text, fontSize = 16.sp, fontWeight = FontWeight(600), fontFamily = Manrope, letterSpacing = 0.sp)

/** Number pad used for amounts and for the PIN. */
@Composable
fun Keypad(keyHeight: Dp, hasDot: Boolean, enabled: Boolean = true, onKey: (Char) -> Unit) = Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    listOf("123", "456", "789", (if (hasDot) "." else " ") + "0" + KEY_DELETE).forEach { row ->
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
            row.forEach { key ->
                if (key == ' ') Spacer(Modifier.weight(1f)) else Box(
                    Modifier.weight(1f).height(keyHeight).clip(RoundedCornerShape(20.dp)).background(palette.card)
                        .clickable(enabled, role = Role.Button) { onKey(key) },
                    Alignment.Center
                ) {
                    if (key == KEY_DELETE) Icon(Icons.AutoMirrored.Filled.Backspace, "Delete", Modifier.size(24.dp), palette.text)
                    else Amount(key.toString(), size = 28)
                }
            }
        }
    }
}

// Sheets and dialogs

/** Sheet for picking something. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Sheet(
    title: String?, onDismiss: () -> Unit, spacing: Dp = 20.dp, scrolls: Boolean = true,
    bottom: (@Composable ColumnScope.() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit,
) = ModalBottomSheet(
    onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp), containerColor = palette.background, scrimColor = palette.scrim,
    dragHandle = { Box(Modifier.padding(top = 12.dp, bottom = 16.dp).size(36.dp, 4.dp).background(palette.quietBar, CircleShape)) },
    contentWindowInsets = { WindowInsets(0) },
) {
    run {
        Column(Modifier.imePadding().padding(horizontal = SidePadding).padding(bottom = bottomGap), Arrangement.spacedBy(16.dp)) {
            if (title != null) SectionTitle(title, size = 20)
            Column(
                Modifier.weight(1f, fill = false).then(if (scrolls) Modifier.verticalScroll(rememberScrollState()) else Modifier),
                Arrangement.spacedBy(spacing), content = content
            )
            bottom?.invoke(this)
        }
    }
}

/** Sheet with a plain list where a tap picks and closes. */
@Composable
fun <T> PickSheet(title: String, options: List<Pair<T, String>>, selected: T?, onDismiss: () -> Unit, onPick: (T) -> Unit) =
    Sheet(title, onDismiss) {
        RowGroup(options.map { (value, label) ->
            { RadioRow(label, null, value == selected) { onPick(value); onDismiss() } }
        })
    }

@Composable
fun RadioRow(title: String, sub: String?, selected: Boolean, leading: (@Composable () -> Unit)? = null, trailing: String? = null, onClick: () -> Unit) = Row(
    Modifier.fillMaxWidth().selectable(selected, role = Role.RadioButton, onClick = onClick).heightIn(min = 56.dp).padding(horizontal = 16.dp, vertical = 8.dp),
    Arrangement.spacedBy(12.dp), Alignment.CenterVertically
) {
    leading?.invoke()
    Column(Modifier.weight(1f)) {
        Txt(title, maxLines = 1)
        if (sub != null) Txt(sub, size = 12, color = palette.muted)
    }
    if (trailing != null) Txt(trailing, size = 14, color = palette.muted)
    Box(Modifier.size(20.dp).border(if (selected) 6.dp else 2.dp, if (selected) palette.orange else palette.muted, CircleShape))
}

/** Only for losing something: deleting, or leaving without saving. */
@Composable
fun ConfirmDialog(
    icon: ImageVector, title: String, text: String, confirm: String, cancel: String, isDelete: Boolean,
    onConfirm: () -> Unit, onDismiss: () -> Unit,
) = Dialog(onDismiss) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(palette.background)
            .verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 20.dp),
        Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally
    ) {
        val back = if (isDelete) palette.overCard else palette.soft
        Box(Modifier.size(56.dp).background(back, RoundedCornerShape(20.dp)), Alignment.Center) {
            Icon(icon, null, Modifier.size(24.dp), if (isDelete) palette.onOverCard else palette.onSoft)
        }
        Txt(title, Modifier.padding(top = 8.dp).semantics { heading() }, 20, 700, align = TextAlign.Center)
        Txt(text, size = 14, weight = 500, color = palette.muted, align = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        // The safe choice is the main button when nothing has to be deleted
        if (isDelete) {
            BigButton(confirm, Modifier.fillMaxWidth(), ButtonKind.Delete, onClick = onConfirm)
            BigButton(cancel, Modifier.fillMaxWidth(), ButtonKind.Quiet, onClick = onDismiss)
        } else {
            BigButton(cancel, Modifier.fillMaxWidth(), onClick = onDismiss)
            BigButton(confirm, Modifier.fillMaxWidth(), ButtonKind.Quiet, onClick = onConfirm)
        }
    }
}
