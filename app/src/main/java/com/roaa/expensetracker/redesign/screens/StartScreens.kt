package com.roaa.expensetracker.redesign.screens

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.roaa.expensetracker.R
import com.roaa.expensetracker.redesign.AppModel
import com.roaa.expensetracker.redesign.CreatePin
import com.roaa.expensetracker.redesign.Features
import com.roaa.expensetracker.redesign.LocalNav
import com.roaa.expensetracker.redesign.Main
import com.roaa.expensetracker.redesign.PermMessages
import com.roaa.expensetracker.redesign.SetupBudget
import com.roaa.expensetracker.redesign.SetupHelp
import com.roaa.expensetracker.redesign.data.AppActions
import com.roaa.expensetracker.redesign.data.AppData
import com.roaa.expensetracker.redesign.data.MonthlyBudget
import com.roaa.expensetracker.redesign.data.READ_BANK_MESSAGES
import com.roaa.expensetracker.redesign.logic.budgetPresets
import com.roaa.expensetracker.redesign.logic.dailyAmount
import com.roaa.expensetracker.redesign.system.REMIND_DAYS_BEFORE
import com.roaa.expensetracker.redesign.ui.BigAmount
import com.roaa.expensetracker.redesign.ui.BigButton
import com.roaa.expensetracker.redesign.ui.ButtonKind
import com.roaa.expensetracker.redesign.ui.FlowerIcon
import com.roaa.expensetracker.redesign.ui.OutlineChoiceRow
import com.roaa.expensetracker.redesign.ui.RowGroup
import com.roaa.expensetracker.redesign.ui.SettingRow
import com.roaa.expensetracker.redesign.ui.SidePadding
import com.roaa.expensetracker.redesign.ui.SubHeader
import com.roaa.expensetracker.redesign.ui.SwitchRow
import com.roaa.expensetracker.redesign.ui.Txt
import com.roaa.expensetracker.redesign.ui.bottomGap
import com.roaa.expensetracker.redesign.ui.money
import com.roaa.expensetracker.redesign.ui.palette
import com.roaa.expensetracker.redesign.ui.rememberReminderSwitch
import com.roaa.expensetracker.utilities.preferenceManger.IS_ONBOARDING_COMPLETED
import java.math.BigDecimal

private const val STEPS = 3

/** Setup page with its progress at the top and its buttons in place at the bottom. */
@Composable
private fun SetupPage(step: Int, bottom: @Composable ColumnScope.() -> Unit, content: @Composable ColumnScope.() -> Unit) = Column(
    Modifier.fillMaxSize().background(palette.background).statusBarsPadding().padding(horizontal = SidePadding).padding(top = 12.dp, bottom = bottomGap),
    Arrangement.spacedBy(16.dp)
) {
    Row(Modifier.fillMaxWidth().semantics { contentDescription = "Step $step of $STEPS" }, Arrangement.spacedBy(6.dp)) {
        (1..STEPS).forEach { Box(Modifier.weight(1f).height(4.dp).background(if (it <= step) palette.orange else palette.field, CircleShape)) }
    }
    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), Arrangement.spacedBy(16.dp), content = content)
    Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), content = bottom)
}

@Composable
private fun PageTitle(title: String, text: String) = Column(Modifier.padding(top = 16.dp), Arrangement.spacedBy(8.dp)) {
    Txt(title, Modifier.semantics { heading() }, 28, 700)
    Txt(text, weight = 500, color = palette.muted)
}

@Composable
private fun Picture(@DrawableRes image: Int, light: Color, dark: Color, height: Dp) = Box(
    Modifier.fillMaxWidth().height(height).clip(RoundedCornerShape(32.dp)).background(if (palette.isDark) dark else light), Alignment.Center
) { Image(painterResource(image), null, Modifier.fillMaxWidth().height(230.dp)) }

@Composable
fun WelcomeScreen(model: AppModel) {
    val nav = LocalNav.current
    val restore = rememberRestore(model) { nav.startAt(Main) }
    SetupPage(1, {
        BigButton("Get started", Modifier.fillMaxWidth()) { nav.open(SetupBudget) }
        BigButton("Restore a backup", Modifier.fillMaxWidth(), ButtonKind.Quiet, height = 48.dp, size = 14, onClick = restore)
    }) {
        Picture(R.drawable.onboarding_1, Color(0xFFEADCCB), Color(0xFFCDBBA5), 380.dp)
        Column(Modifier.padding(vertical = 24.dp), Arrangement.spacedBy(12.dp)) {
            Txt("Know what you can spend today", Modifier.semantics { heading() }, 36, 700)
            Txt("Set one number. The app does the maths each time you spend.", weight = 500, color = palette.muted)
        }
    }
}

@Composable
fun SetupBudgetScreen(data: AppData, model: AppModel) {
    val nav = LocalNav.current
    val presets = budgetPresets(data.settings.currency.currencyCode)
    // Null until it is changed here, so the suggestion follows the currency
    var typed by rememberSaveable { mutableStateOf<BigDecimal?>(null) }
    val amount = typed ?: data.budgetFor(data.period)?.amount ?: presets[1]
    var isPickingCurrency by remember { mutableStateOf(false) }
    var isPickingStart by remember { mutableStateOf(false) }
    SetupPage(2, {
        BigButton("Next", Modifier.fillMaxWidth()) {
            model.launch { model.actions.saveBudget(MonthlyBudget(data.period.key, amount, AppActions.DEFAULT_ALERT), emptyMap()) }
            nav.open(SetupHelp)
        }
    }) {
        PageTitle("How much can you spend in a month?", "Include rent and EMIs. You can change it any time.")
        BigAmount(null, amount, "That is ${money.format(dailyAmount(amount, data.period.days))} a day", 72) { typed = it }
        OutlineChoiceRow(presets.map { it to money.format(it) }, presets.firstOrNull { it.compareTo(amount) == 0 }) { typed = it }
        RowGroup(listOf(
            { SettingRow(Icons.Outlined.AccountBalanceWallet, "Currency", value = data.settings.currency.label) { isPickingCurrency = true } },
            { SettingRow(Icons.Outlined.DateRange, "Month starts on", value = ordinal(data.settings.monthStartDay)) { isPickingStart = true } },
        ))
    }
    if (isPickingCurrency) CurrencySheet(data.settings.currency, { isPickingCurrency = false }) { typed = null; model.setCurrency(it) }
    if (isPickingStart) MonthStartSheet(data.settings.monthStartDay, { isPickingStart = false }) { model.setMonthStart(it) }
}

@Composable
fun SetupHelpScreen(data: AppData, model: AppModel) {
    val nav = LocalNav.current
    val isLockOn by model.lock.isOn.collectAsState()
    val setReminders = rememberReminderSwitch(model)
    SetupPage(3, {
        BigButton("Done", Modifier.fillMaxWidth()) {
            model.set(IS_ONBOARDING_COMPLETED, true)
            nav.startAt(Main)
        }
    }) {
        PageTitle("Let the app do some of the typing", "All of these are optional and live in Settings.")
        Picture(R.drawable.onboarding_4, Color(0xFFF1CD9B), Color(0xFFD3AE7C), 240.dp)
        RowGroup(listOfNotNull(
            if (!Features.bankMessages) null else ({
                SwitchRow(
                    Icons.AutoMirrored.Filled.Message, "Read bank messages", "Finds expenses. You approve each one.", data.settings.readMessages
                ) { if (it) nav.open(PermMessages) else model.set(READ_BANK_MESSAGES, false) }
            }),
            {
                SwitchRow(
                    Icons.Filled.Notifications, "Bill reminders", "$REMIND_DAYS_BEFORE days before rent, EMI and bills",
                    data.settings.billReminders, onChange = setReminders
                )
            },
            {
                SwitchRow(Icons.Filled.Lock, "Lock with fingerprint", "Asks when you open the app", isLockOn) {
                    if (it) nav.open(CreatePin()) else model.lock.turnOff()
                }
            },
        ))
    }
}

/** Explains what is read before Android asks. */
@Composable
fun PermMessagesScreen(model: AppModel) {
    val nav = LocalNav.current
    Column(
        Modifier.fillMaxSize().background(palette.background).statusBarsPadding().padding(horizontal = SidePadding).padding(bottom = bottomGap),
        Arrangement.spacedBy(16.dp)
    ) {
        SubHeader("", nav::back)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).heightIn(min = 400.dp), Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
            Alignment.CenterHorizontally
        ) {
            FlowerIcon(Icons.AutoMirrored.Filled.Message, 120.dp, 48.dp)
            Txt("Find expenses in your bank messages", Modifier.semantics { heading() }, 28, 700, align = TextAlign.Center)
            Txt("Android will ask for permission next.", weight = 500, color = palette.muted, align = TextAlign.Center)
            RowGroup(listOf(
                { SettingRow(Icons.Filled.AccountBalance, "Only bank messages are read", "Personal chats and OTPs are skipped", onClick = null) },
                { SettingRow(Icons.Filled.Lock, "Everything stays on this phone", "Messages are never uploaded", onClick = null) },
                { SettingRow(Icons.Filled.Check, "You approve each expense", "Nothing is saved by itself", onClick = null) },
            ))
        }
        // The permission itself comes with the part that reads messages, see Features
        BigButton("Continue", Modifier.fillMaxWidth()) { model.set(READ_BANK_MESSAGES, true); nav.back() }
        BigButton("Not now", Modifier.fillMaxWidth(), ButtonKind.Quiet, onClick = nav::back)
    }
}
