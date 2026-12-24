package com.roaa.expensetracker.redesign.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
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
    Icons.Filled.Edit, "Leave without saving?", "$what hasn’t been saved yet.", "Leave", "Keep editing", false, onLeave, onStay
)

/** Looks like a text field and opens the number pad. */
@Composable
fun AmountField(label: String, amount: BigDecimal?, modifier: Modifier = Modifier, emptyButton: String? = null, onChange: (BigDecimal?) -> Unit) {
    var isOpen by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(16.dp)
    Column(modifier, Arrangement.spacedBy(6.dp)) {
        Txt(label, Modifier.padding(start = 4.dp), 14, color = palette.muted, maxLines = 1)
        Box(
            Modifier.fillMaxWidth().heightIn(min = 56.dp).clip(shape).background(palette.field).border(1.dp, palette.line, shape)
                .clickable(role = Role.Button) { isOpen = true }.padding(horizontal = 16.dp, vertical = 12.dp),
            Alignment.CenterStart
        ) { Txt(money.format(amount ?: BigDecimal.ZERO), color = if (amount == null) palette.muted else palette.text, maxLines = 1) }
    }
    if (isOpen) AmountSheet(label, amount, { isOpen = false }, emptyButton, onDone = onChange)
}

/** Large amount in the middle of a form. A tap opens the number pad. */
@Composable
fun BigAmount(question: String?, amount: BigDecimal?, below: String?, size: Int = 56, onChange: (BigDecimal) -> Unit) {
    var isOpen by remember { mutableStateOf(false) }
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).clickable(onClickLabel = "Change amount") { isOpen = true }.padding(vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (question != null) Txt(question, color = palette.muted)
        Amount(money.format(amount ?: BigDecimal.ZERO), size = size, color = if (amount == null) palette.muted else palette.text)
        if (below != null) Txt(below, align = androidx.compose.ui.text.style.TextAlign.Center)
    }
    if (isOpen) AmountSheet(question ?: "Amount", amount, { isOpen = false }) { if (it != null) onChange(it) }
}
