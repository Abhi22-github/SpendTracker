package com.roaa.expensetracker.redesign.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.roaa.expensetracker.composable.utils.IconState
import com.roaa.expensetracker.redesign.logic.KEY_DELETE
import com.roaa.expensetracker.redesign.logic.Money
import kotlinx.coroutines.launch

val LocalMoney = staticCompositionLocalOf { Money("INR", "₹", "IN") }
val money: Money @Composable get() = LocalMoney.current

val SidePadding = 16.dp
val BarHeight = 64.dp
val CardShape = RoundedCornerShape(24.dp)
val FieldShape = RoundedCornerShape(16.dp)

private val navigationBar: Dp @Composable get() = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

/** Space below the lowest element: 24dp, or a little more than a tall navigation bar. */
val bottomGap: Dp @Composable get() = (navigationBar + 8.dp).coerceAtLeast(24.dp)

/** Space below the bottom bar. */
val barGap: Dp @Composable get() = (navigationBar + 4.dp).coerceAtLeast(22.dp)

/** What a tab needs below its content so that the last row can scroll clear of the bottom bar. */
val tabBottomPadding: Dp @Composable get() = barGap + BarHeight + 24.dp

// Text

/** The only text sizes there are, with their line heights. */
private val lineHeights = mapOf(12 to 16, 13 to 18, 15 to 20, 20 to 28, 24 to 32, 34 to 40)
private fun spacing(size: Int) = if (size >= 34) (-0.02).em else if (size >= 20) (-0.01).em else 0.em

@Composable
fun Txt(
    text: String, modifier: Modifier = Modifier, size: Int = 15, weight: Int = 600, color: Color = palette.text,
    align: TextAlign? = null, maxLines: Int = Int.MAX_VALUE,
) = Text(
    text, modifier, color = color, fontSize = size.sp, fontWeight = FontWeight(weight), fontFamily = GoogleSans,
    lineHeight = lineHeights.getValue(size).sp, textAlign = align, maxLines = maxLines, letterSpacing = spacing(size),
    overflow = TextOverflow.Ellipsis,
    // Titles break into lines of about the same length
    style = if (size >= 20) LocalTextStyle.current.copy(lineBreak = LineBreak.Heading) else LocalTextStyle.current,
)

/** An amount. It stays on one line and is never cut off: a long one shrinks. */
@Composable
fun Amount(
    text: String, modifier: Modifier = Modifier, size: Int = 15, color: Color = palette.text, align: TextAlign? = null, weight: Int = 600,
) = Text(
    text, modifier, color = color, fontSize = size.sp, fontFamily = GoogleSans, fontWeight = FontWeight(weight),
    lineHeight = lineHeights.getValue(size).sp, textAlign = align, maxLines = 1, softWrap = false, letterSpacing = spacing(size),
    autoSize = if (size >= 20) TextAutoSize.StepBased(minFontSize = 13.sp, maxFontSize = size.sp) else null,
    // Digits of the same width where amounts are below each other
    style = if (size < 20) LocalTextStyle.current.copy(fontFeatureSettings = "tnum") else LocalTextStyle.current,
)

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier, size: Int = 20, color: Color = palette.text) =
    Txt(text, modifier.semantics { heading() }, size, if (size >= 20) 600 else 700, color)

/** Title of a group in capitals, with its total on the right. Read out and found as it is written in [title]. */
@Composable
fun GroupHeader(title: String, total: String? = null, modifier: Modifier = Modifier, totalColor: Color = palette.muted) = Row(
    modifier.fillMaxWidth().padding(horizontal = 4.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically
) {
    Text(
        title.uppercase(), Modifier.weight(1f).clearAndSetSemantics { text = AnnotatedString(title); heading() }, color = palette.muted,
        fontSize = 12.sp, fontWeight = FontWeight(700), fontFamily = GoogleSans, lineHeight = 16.sp, letterSpacing = 0.6.sp, maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
    if (total != null) Amount(total, size = 12, color = totalColor)
}

/** A titled part of a screen. */
@Composable
fun Section(title: String, total: String? = null, totalColor: Color = palette.muted, content: @Composable ColumnScope.() -> Unit) =
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        GroupHeader(title, total, totalColor = totalColor)
        content()
    }

// Screen frames

/** How far round buttons reach over the side padding, so that their icon and not their edge lines up. */
private val ButtonOverhang = 12.dp

/** Screen without a back button. [isPill] is for a button with an outline, which stays inside the side padding. */
@Composable
fun TabHeader(title: String, isPill: Boolean = false, actions: @Composable RowScope.() -> Unit = {}) = Row(
    Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically
) {
    Txt(title, Modifier.weight(1f).semantics { heading() }, 24, maxLines = 1)
    Row(Modifier.offset(x = if (isPill) 0.dp else ButtonOverhang), verticalAlignment = Alignment.CenterVertically, content = actions)
}

/**
 * Full screen opened from another one: back button, title, scrolling [content] and an optional [bottom]
 * that stays in place, above the keyboard when it is open.
 */
@Composable
fun SubScreen(
    title: String, onBack: () -> Unit, modifier: Modifier = Modifier, spacing: Dp = 16.dp,
    actions: @Composable RowScope.() -> Unit = {}, bottom: (@Composable ColumnScope.() -> Unit)? = null,
    floating: (@Composable BoxScope.() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit,
) = Box(modifier.fillMaxSize().background(palette.background)) {
    Column(Modifier.fillMaxSize().statusBarsPadding().imePadding()) {
        SubHeader(title, onBack, Modifier.padding(top = 16.dp), actions)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = SidePadding)
                .padding(top = spacing, bottom = if (floating != null) bottomGap + 68.dp else 16.dp),
            Arrangement.spacedBy(spacing), content = content
        )
        if (bottom != null) Column(
            Modifier.fillMaxWidth().padding(horizontal = SidePadding).padding(bottom = bottomGap), Arrangement.spacedBy(8.dp), content = bottom
        )
    }
    if (floating != null) {
        Fade(Modifier.align(Alignment.BottomCenter))
        Box(Modifier.align(Alignment.BottomEnd).padding(end = SidePadding, bottom = bottomGap), content = floating)
    }
}

/** Lets the content disappear into the page below a floating button or bar. */
@Composable
fun Fade(modifier: Modifier) = Box(
    modifier.fillMaxWidth().height(104.dp)
        .background(Brush.verticalGradient(0f to palette.background.copy(alpha = 0f), 0.55f to palette.background))
)

/** Has its own side padding, so it goes outside of the padded content. */
@Composable
fun SubHeader(title: String, onBack: () -> Unit, modifier: Modifier = Modifier, actions: @Composable RowScope.() -> Unit = {}) = Row(
    modifier.fillMaxWidth().padding(horizontal = SidePadding - ButtonOverhang).heightIn(min = 44.dp), Arrangement.spacedBy(4.dp),
    Alignment.CenterVertically
) {
    RoundButton(Lucide.Back, "Back", onClick = onBack)
    Txt(title, Modifier.weight(1f).semantics { heading() }, 20, maxLines = 1)
    Row(content = actions)
}

// Buttons

@Composable
fun RoundButton(icon: ImageVector, label: String, modifier: Modifier = Modifier, onClick: () -> Unit) = Box(
    modifier.size(44.dp).clip(CircleShape).clickable(role = Role.Button, onClick = onClick), Alignment.Center
) { Icon(icon, label, Modifier.size(24.dp), palette.text) }

/** Main is orange and there is one on a screen. Second has an outline, Quiet is only text. */
enum class ButtonKind { Main, Second, Quiet, Delete }

@Composable
fun BigButton(
    text: String, modifier: Modifier = Modifier, kind: ButtonKind = ButtonKind.Main, enabled: Boolean = true, onClick: () -> Unit,
) = Pill(text, modifier, kind, enabled, 52.dp, 15, 24.dp, onClick)

/** 40dp high button used inside cards. */
@Composable
fun SmallButton(text: String, modifier: Modifier = Modifier, kind: ButtonKind = ButtonKind.Second, enabled: Boolean = true, onClick: () -> Unit) =
    Pill(text, modifier, kind, enabled, 40.dp, 13, 16.dp, onClick)

@Composable
private fun Pill(text: String, modifier: Modifier, kind: ButtonKind, enabled: Boolean, height: Dp, size: Int, side: Dp, onClick: () -> Unit) {
    val p = palette
    val hasLine = kind == ButtonKind.Second
    val (back, front) = when {
        !enabled -> (if (kind == ButtonKind.Quiet) Color.Transparent else p.track) to p.muted
        kind == ButtonKind.Main -> p.orange to p.onOrange
        hasLine -> p.card to p.text
        kind == ButtonKind.Delete -> p.delete to Color.White
        else -> Color.Transparent to p.text
    }
    val source = remember { MutableInteractionSource() }
    Box(
        modifier.sinkWhenPressed(source).heightIn(min = height).clip(CircleShape).background(back)
            .then(if (hasLine && enabled) Modifier.border(1.dp, p.fieldLine, CircleShape) else Modifier)
            .clickable(source, LocalIndication.current, enabled, role = Role.Button, onClick = onClick).padding(horizontal = side, vertical = 8.dp),
        Alignment.Center
    ) { Txt(text, size = size, color = front, align = TextAlign.Center) }
}

/** Shadow of the plus and of the buttons that add something. */
@Composable
fun Modifier.plusShadow(shape: Shape) = dropShadow(shape, Shadow(20.dp, palette.plusShadow, offset = DpOffset(0.dp, 8.dp)))

@Composable
fun FloatingButton(text: String, onClick: () -> Unit) = Row(
    Modifier.plusShadow(CircleShape).heightIn(min = 52.dp).clip(CircleShape).background(palette.orange)
        .clickable(role = Role.Button, onClick = onClick).padding(horizontal = 24.dp),
    Arrangement.spacedBy(8.dp), Alignment.CenterVertically
) {
    Icon(Lucide.Plus, null, Modifier.size(20.dp), palette.onOrange)
    Txt(text, color = palette.onOrange)
}

/** 40dp high chip with an icon on either side. Pale orange when it is [on]. */
@Composable
fun Chip(
    text: String, modifier: Modifier = Modifier, start: ImageVector? = null, end: ImageVector? = null, on: Boolean = false,
    clickLabel: String? = null, onClick: () -> Unit,
) = Row(
    modifier.heightIn(min = 40.dp).clip(CircleShape).background(if (on) palette.soft else palette.card)
        .border(if (on) 1.5.dp else 1.dp, if (on) palette.orange else palette.fieldLine, CircleShape)
        .clickable(role = Role.Button, onClickLabel = clickLabel, onClick = onClick)
        .padding(start = if (start != null) 12.dp else 16.dp, end = if (end != null) 12.dp else 16.dp),
    Arrangement.spacedBy(if (start != null) 8.dp else 4.dp), Alignment.CenterVertically
) {
    val color = if (on) palette.onSoft else palette.text
    if (start != null) Icon(start, null, Modifier.size(20.dp), palette.muted)
    Txt(text, Modifier.weight(1f, fill = false), 13, color = color, maxLines = 1)
    if (end != null) Icon(end, null, Modifier.size(20.dp), color)
}

// Choices

/** Two or three options in one track, such as Expense and Income. */
@Composable
fun <T> Segments(options: List<Pair<T, String>>, selected: T, modifier: Modifier = Modifier, height: Dp = 40.dp, onSelect: (T) -> Unit) = Box(
    modifier.clip(CircleShape).background(palette.track).padding(4.dp)
) {
    val place by animateFloatAsState(options.indexOfFirst { it.first == selected }.coerceAtLeast(0).toFloat(), part(), label = "segment")
    val direction = if (LocalLayoutDirection.current == LayoutDirection.Ltr) 1 else -1
    // The white part slides below the names
    Box(Modifier.matchParentSize()) {
        Box(
            Modifier.fillMaxWidth(1f / options.size).fillMaxHeight().graphicsLayer { translationX = place * size.width * direction }
                .dropShadow(CircleShape, Shadow(3.dp, Color(0x1F141418), offset = DpOffset(0.dp, 1.dp))).background(palette.segment, CircleShape)
        )
    }
    Row {
        options.forEach { (value, label) ->
            val on = value == selected
            val color by animateColorAsState(if (on) palette.text else palette.muted, part(), label = "segment name")
            Box(
                Modifier.weight(1f).heightIn(min = height).clip(CircleShape).selectable(on, role = Role.Tab) { onSelect(value) }, Alignment.Center
            ) { Txt(label, size = 13, color = color, maxLines = 1) }
        }
    }
}

/** How everything that can be chosen looks: pale orange with an orange outline when it is. */
@Composable
fun Modifier.choice(on: Boolean, shape: Shape, back: Color = palette.card, line: Color = palette.fieldLine) =
    clip(shape).background(if (on) palette.soft else back).border(if (on) 1.5.dp else 1.dp, if (on) palette.orange else line, shape)

/** Separate boxes next to each other, one of them chosen. */
@Composable
fun <T> ChoiceRow(options: List<Pair<T, String>>, selected: T?, onSelect: (T) -> Unit) = Row(
    Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)
) {
    options.forEach { (value, label) ->
        val on = value == selected
        Box(
            Modifier.weight(1f).heightIn(min = 48.dp).choice(on, FieldShape).selectable(on, role = Role.RadioButton) { onSelect(value) },
            Alignment.Center
        ) { Txt(label, color = if (on) palette.onSoft else palette.text, maxLines = 1) }
    }
}

@Composable
fun Toggle(on: Boolean, enabled: Boolean = true) {
    val track by animateColorAsState(if (on) palette.orange else palette.switchOff, label = "track")
    val side by animateDpAsState(if (on) 20.dp else 0.dp, label = "knob")
    Box(Modifier.alpha(if (enabled) 1f else 0.5f).size(48.dp, 28.dp).background(track, CircleShape).padding(4.dp)) {
        Box(Modifier.offset(x = side).size(20.dp).background(Color.White, CircleShape))
    }
}

// Cards and rows

/** White with one line around it and no shadow. */
@Composable
fun Modifier.card() = clip(CardShape).background(palette.card).border(1.dp, palette.line, CardShape)

@Composable
fun Panel(modifier: Modifier = Modifier, spacing: Dp = 0.dp, content: @Composable ColumnScope.() -> Unit) =
    Column(modifier.fillMaxWidth().card().padding(16.dp), Arrangement.spacedBy(spacing), content = content)

/** Card that holds rows with thin lines between them. */
@Composable
fun RowGroup(rows: List<@Composable () -> Unit>) = Column(Modifier.fillMaxWidth().card()) {
    rows.forEachIndexed { i, row ->
        if (i > 0) Line(Modifier.padding(horizontal = 16.dp))
        row()
    }
}

@Composable
fun Line(modifier: Modifier = Modifier) = Box(modifier.fillMaxWidth().height(1.dp).background(palette.line))

/** The layout of every row: a tile, a title with an optional second line, and what is on the right. */
@Composable
fun BaseRow(
    title: String, sub: String?, modifier: Modifier = Modifier, leading: (@Composable () -> Unit)? = null, color: Color = palette.text,
    subColor: Color = palette.muted, titleLines: Int = 1, end: @Composable RowScope.() -> Unit = {},
) = Row(
    modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 16.dp, vertical = 8.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically
) {
    leading?.invoke()
    Column(Modifier.weight(1f)) {
        Txt(title, color = color, maxLines = titleLines)
        if (sub != null) Txt(sub, size = 12, weight = 500, color = subColor, maxLines = 2)
    }
    end()
}

/** Line icon on its tile. */
@Composable
fun LineTile(icon: ImageVector, back: Color = palette.iconTile, color: Color = palette.muted) =
    Box(Modifier.size(40.dp).background(back, RoundedCornerShape(12.dp)), Alignment.Center) { Icon(icon, null, Modifier.size(20.dp), color) }

@Composable
fun RowArrow() = Icon(Lucide.ChevronRight, null, Modifier.size(20.dp), palette.muted)

/** Row inside a [RowGroup]: icon, title, optional helper line and value. */
@Composable
fun SettingRow(
    icon: ImageVector?, title: String, sub: String? = null, value: String? = null, leading: (@Composable () -> Unit)? = null,
    showArrow: Boolean = true, onClick: (() -> Unit)?,
) = BaseRow(
    title, sub, if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier, leading ?: icon?.let { { LineTile(it) } }, titleLines = 2
) {
    // Large text leaves less space for the title, so the value takes two lines there
    val isLargeText = LocalDensity.current.fontScale > 1.15f
    if (value != null) Txt(value, Modifier.widthIn(max = if (isLargeText) 110.dp else 180.dp), 13, 500, palette.muted, TextAlign.End, if (isLargeText) 2 else 1)
    if (onClick != null && showArrow) RowArrow()
}

@Composable
fun SwitchRow(icon: ImageVector?, title: String, sub: String?, on: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit) = BaseRow(
    title, sub, Modifier.toggleable(on, enabled, Role.Switch, onValueChange = onChange), icon?.let { { LineTile(it) } }, titleLines = 2
) { Toggle(on, enabled) }

/** Category or account icon on its rounded tile: 40dp in rows, 56dp when it is large. */
@Composable
fun IconTile(number: Int, isLarge: Boolean = false, color: Color = palette.iconTile) = Box(
    Modifier.size(if (isLarge) 56.dp else 40.dp).background(color, RoundedCornerShape(if (isLarge) 16.dp else 12.dp)), Alignment.Center
) { CategoryIcon(number, isLarge) }

@Composable
private fun CategoryIcon(number: Int, isLarge: Boolean) {
    if (number == QUESTION_ICON) Icon(Lucide.Help, null, Modifier.size(if (isLarge) 24.dp else 20.dp), palette.muted)
    else Image(painterResource(IconState.fromNumber(number)), null, Modifier.size(if (isLarge) 32.dp else 24.dp))
}

const val QUESTION_ICON = 99

/** Icon that can be chosen. [isCard] makes the tile white with a line and puts an orange ring around the chosen one. */
@Composable
fun ChoiceTile(
    number: Int, selected: Boolean, label: String? = null, description: String? = null, isCard: Boolean = false, onClick: () -> Unit
) = Column(
    Modifier.clip(RoundedCornerShape(4.dp)).selectable(selected, role = Role.RadioButton, onClick = onClick)
        .semantics { if (description != null) contentDescription = description },
    Arrangement.spacedBy(4.dp), Alignment.CenterHorizontally
) {
    if (isCard) Box(Modifier.size(64.dp).border(2.dp, if (selected) palette.orange else Color.Transparent, RoundedCornerShape(20.dp)), Alignment.Center) {
        Box(Modifier.size(56.dp).choice(false, FieldShape, line = palette.line), Alignment.Center) { CategoryIcon(number, true) }
    } else Box(Modifier.size(56.dp).choice(selected, FieldShape, palette.iconTile, palette.iconTile), Alignment.Center) { CategoryIcon(number, true) }
    if (label != null) Txt(label, size = 12, weight = if (selected) 600 else 500, align = TextAlign.Center, maxLines = 1)
}

/** Track with the filled part drawn from the left. */
@Composable
fun Bar(share: Float, height: Dp = 8.dp, color: Color = palette.orange, track: Color = palette.track, modifier: Modifier = Modifier) {
    val grown = growth()
    val filled by animateFloatAsState(share.coerceIn(0f, 1f), part(), label = "bar")
    Box(
        modifier.fillMaxWidth().height(height).clip(CircleShape).background(track).drawBehind {
            val width = size.width * filled * grown()
            val left = if (layoutDirection == LayoutDirection.Ltr) 0f else size.width - width
            drawRoundRect(color, Offset(left, 0f), Size(width, size.height), CornerRadius(size.height / 2))
        }
    )
}

/** Row of a category with a thin bar below its name. */
@Composable
fun BarRow(number: Int, name: String, value: String, valueColor: Color, valueSize: Int, bar: @Composable () -> Unit, onClick: () -> Unit) = Row(
    Modifier.fillMaxWidth().clickable(onClick = onClick).heightIn(min = 56.dp).padding(horizontal = 16.dp, vertical = 8.dp),
    Arrangement.spacedBy(12.dp), Alignment.CenterVertically
) {
    IconTile(number)
    Column(Modifier.weight(1f), Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Txt(name, Modifier.weight(1f), maxLines = 1)
            Amount(value, size = valueSize, color = valueColor, weight = if (valueSize < 15) 500 else 600)
        }
        bar()
    }
}

/** Large round icon above the title of an explanation. */
@Composable
fun CircleIcon(icon: ImageVector) = Box(Modifier.size(80.dp).background(palette.soft, CircleShape), Alignment.Center) {
    Icon(icon, null, Modifier.size(40.dp), palette.onSoft)
}

/** What a list shows when there is nothing in it: what it is for and what to do next. */
@Composable
fun EmptyState(
    icon: ImageVector, title: String, text: String, button: String? = null, modifier: Modifier = Modifier,
    kind: ButtonKind = ButtonKind.Main, onClick: () -> Unit = {},
) = Column(modifier.fillMaxWidth().padding(horizontal = 24.dp), Arrangement.spacedBy(8.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) {
    CircleIcon(icon)
    Txt(title, Modifier.padding(top = 16.dp).semantics { heading() }, 20, align = TextAlign.Center)
    Txt(text, weight = 500, color = palette.muted, align = TextAlign.Center)
    if (button != null) BigButton(button, Modifier.padding(top = 16.dp), kind, onClick = onClick)
}

// Input

/** Name above a field or a group of choices. */
@Composable
fun FieldLabel(text: String) = Txt(text, Modifier.padding(horizontal = 4.dp), 13, maxLines = 1)

/** [label] is only read out when [showLabel] is off, for a search box. */
@Composable
fun Field(
    label: String, value: String, placeholder: String, modifier: Modifier = Modifier, error: String? = null,
    keyboard: KeyboardOptions = KeyboardOptions.Default, actions: KeyboardActions = KeyboardActions.Default,
    transform: VisualTransformation = VisualTransformation.None, showLabel: Boolean = true,
    onChange: (String) -> Unit,
) = Column(modifier, Arrangement.spacedBy(8.dp)) {
    if (showLabel) FieldLabel(label)
    BasicTextField(
        value, onChange, Modifier.fillMaxWidth().semantics { contentDescription = label }, singleLine = true,
        textStyle = fieldStyle(), keyboardOptions = keyboard, keyboardActions = actions,
        visualTransformation = transform, cursorBrush = SolidColor(palette.orange),
    ) { inner ->
        FieldBox(if (error != null) palette.error else palette.fieldLine) {
            if (value.isEmpty()) Txt(placeholder, weight = 500, color = palette.muted, maxLines = 1)
            inner()
        }
    }
    if (error != null) Txt(error, Modifier.padding(horizontal = 4.dp), 12, 500, palette.error)
}

@Composable
fun FieldBox(line: Color = palette.fieldLine, onClick: (() -> Unit)? = null, content: @Composable BoxScope.() -> Unit) = Box(
    Modifier.fillMaxWidth().heightIn(min = 52.dp).clip(FieldShape).background(palette.card).border(1.dp, line, FieldShape)
        .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier).padding(horizontal = 16.dp, vertical = 12.dp),
    Alignment.CenterStart, content = content
)

@Composable
fun fieldStyle() = TextStyle(color = palette.text, fontSize = 15.sp, fontWeight = FontWeight(500), fontFamily = GoogleSans, letterSpacing = 0.sp)

/** Number pad used for amounts and for the PIN. Its keys have no outline when it [isPlain]. */
@Composable
fun Keypad(
    hasDot: Boolean, keyHeight: Dp = 56.dp, enabled: Boolean = true, isPlain: Boolean = false, onKey: (Char) -> Unit
) = Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    val view = LocalView.current
    listOf("123", "456", "789", (if (hasDot) "." else " ") + "0" + KEY_DELETE).forEach { row ->
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
            row.forEach { key ->
                if (key == ' ') Spacer(Modifier.weight(1f)) else Box(
                    Modifier.weight(1f).height(keyHeight).then(if (isPlain) Modifier.clip(CardShape) else Modifier.card()).clickable(enabled, role = Role.Button) {
                        view.vibrateKey()
                        onKey(key)
                    }, Alignment.Center
                ) {
                    if (key == KEY_DELETE) Icon(Lucide.Backspace, "Delete", Modifier.size(24.dp), palette.text)
                    else Txt(key.toString(), size = 24)
                }
            }
        }
    }
}

// Sheets and dialogs

private val LocalCloseSheet = staticCompositionLocalOf<() -> Unit> { error("Not in a sheet") }

/** Lets the sheet that this is in slide away and then dismisses it. */
val closeSheet: () -> Unit @Composable get() = LocalCloseSheet.current

/** Sheet for picking something. [sub] explains the title. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Sheet(
    title: String, onDismiss: () -> Unit, sub: String? = null, spacing: Dp = 16.dp, scrolls: Boolean = true,
    bottom: (@Composable ColumnScope.() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit,
) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    var isClosing by remember { mutableStateOf(false) }
    val close: () -> Unit = {
        if (!isClosing) {
            isClosing = true
            scope.launch { state.hide() }.invokeOnCompletion { onDismiss() }
        }
    }
    ModalBottomSheet(
        onDismiss, sheetState = state, shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp), containerColor = palette.background,
        scrimColor = palette.scrim,
        dragHandle = { Box(Modifier.padding(top = 12.dp, bottom = 16.dp).size(36.dp, 4.dp).background(palette.handle, CircleShape)) },
        contentWindowInsets = { WindowInsets(0) },
    ) {
        CompositionLocalProvider(LocalCloseSheet provides close) { Column(
            // A second tap on the way out must not pick or save again
            Modifier.then(if (isClosing) Modifier.ignoreTouch() else Modifier).imePadding().padding(horizontal = SidePadding).padding(bottom = bottomGap),
            Arrangement.spacedBy(16.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), Arrangement.spacedBy(4.dp)) {
                    SectionTitle(title)
                    if (sub != null) Txt(sub, size = 13, weight = 500, color = palette.muted)
                }
                Box(
                    Modifier.size(40.dp).clip(CircleShape).background(palette.track)
                        .clickable(role = Role.Button, onClick = close),
                    Alignment.Center
                ) { Icon(Lucide.Close, "Close", Modifier.size(20.dp), palette.text) }
            }
            Column(
                Modifier.weight(1f, fill = false).then(if (scrolls) Modifier.verticalScroll(rememberScrollState()) else Modifier),
                Arrangement.spacedBy(spacing), content = content
            )
            if (bottom != null) Column(verticalArrangement = Arrangement.spacedBy(8.dp), content = bottom)
        } }
    }
}

private fun Modifier.ignoreTouch() = pointerInput(Unit) {
    awaitPointerEventScope { while (true) awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() } }
}

/** Sheet with a plain list where a tap picks and closes. */
@Composable
fun <T> PickSheet(title: String, options: List<Pair<T, String>>, selected: T?, onDismiss: () -> Unit, onPick: (T) -> Unit) =
    Sheet(title, onDismiss) {
        val close = closeSheet
        RowGroup(options.map { (value, label) ->
            { RadioRow(label, null, value == selected) { onPick(value); close() } }
        })
    }

@Composable
fun RadioRow(title: String, sub: String?, selected: Boolean, leading: (@Composable () -> Unit)? = null, trailing: String? = null, onClick: () -> Unit) =
    BaseRow(title, sub, Modifier.selectable(selected, role = Role.RadioButton, onClick = onClick), leading) {
        if (trailing != null) Txt(trailing, size = 13, weight = 500, color = palette.muted)
        Box(Modifier.size(22.dp).border(if (selected) 7.dp else 2.dp, if (selected) palette.orange else palette.muted, CircleShape))
    }

/** Only for losing something: deleting, or leaving without saving. */
@Composable
fun ConfirmDialog(
    icon: ImageVector, title: String, text: String, confirm: String, cancel: String, isDelete: Boolean,
    onConfirm: () -> Unit, onDismiss: () -> Unit,
) = Dialog(onDismiss, DialogProperties(usePlatformDefaultWidth = false)) {
    Column(
        Modifier.padding(horizontal = 24.dp).widthIn(max = 420.dp).fillMaxWidth().clip(CardShape).background(palette.background)
            .verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 16.dp),
        Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally
    ) {
        Box(Modifier.size(56.dp, 52.dp).background(if (isDelete) palette.deleteTile else palette.soft, CardShape), Alignment.Center) {
            Icon(icon, null, Modifier.size(24.dp), if (isDelete) palette.onDeleteTile else palette.onSoft)
        }
        Txt(title, Modifier.padding(top = 8.dp).semantics { heading() }, 20, align = TextAlign.Center)
        Txt(text, Modifier.padding(bottom = 16.dp), 13, 500, palette.muted, TextAlign.Center)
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
