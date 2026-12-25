package com.roaa.expensetracker.redesign.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.math.BigDecimal

/** Returns what a back button should do: leave, or ask first when something would be lost. */
@Composable
fun rememberLeave(isChanged: Boolean, what: String, onLeave: () -> Unit): () -> Unit {
    var isAsking by remember { mutableStateOf(false) }
    BackHandler(isChanged) { isAsking = true }
    if (isAsking) DiscardDialog(what, { isAsking = false; onLeave() }) { isAsking = false }
    return { if (isChanged) isAsking = true else onLeave() }
}

@Composable
fun DiscardDialog(what: String, onLeave: () -> Unit, onStay: () -> Unit) = ConfirmDialog(
    Lucide.Pencil, "Leave without saving?", "$what hasn’t been saved yet.", "Leave", "Keep editing", false, onLeave, onStay
)

/** Looks like a text field and opens the number pad. */
@Composable
fun AmountField(label: String, amount: BigDecimal?, modifier: Modifier = Modifier, emptyButton: String? = null, onChange: (BigDecimal?) -> Unit) {
    var isOpen by remember { mutableStateOf(false) }
    Column(modifier, Arrangement.spacedBy(8.dp)) {
        FieldLabel(label)
        FieldBox(onClick = { isOpen = true }) {
            Txt(money.format(amount ?: BigDecimal.ZERO), weight = 500, color = if (amount == null) palette.muted else palette.text, maxLines = 1)
        }
    }
    if (isOpen) AmountSheet(label, amount, { isOpen = false }, emptyButton, onDone = onChange)
}

/** The one large amount of a form. A tap opens the number pad. */
@Composable
fun BigAmount(question: String?, amount: BigDecimal?, below: String?, space: Dp = 12.dp, onChange: (BigDecimal) -> Unit) {
    var isOpen by remember { mutableStateOf(false) }
    Column(
        Modifier.fillMaxWidth().clip(CardShape).clickable(onClickLabel = "Change amount") { isOpen = true }.padding(vertical = space),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (question != null) Txt(question, color = palette.muted)
        Amount(money.format(amount ?: BigDecimal.ZERO), size = 34, color = if (amount == null) palette.muted else palette.text)
        if (below != null) Txt(below, color = if (question == null) palette.muted else palette.text, align = TextAlign.Center)
    }
    if (isOpen) AmountSheet(question ?: "Amount", amount, { isOpen = false }) { if (it != null) onChange(it) }
}
