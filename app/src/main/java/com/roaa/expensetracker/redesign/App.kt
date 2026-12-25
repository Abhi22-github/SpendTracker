package com.roaa.expensetracker.redesign

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.LayoutDirection
import androidx.navigation.NavDestination.Companion.hasRoute
import com.roaa.expensetracker.redesign.ui.backIn
import com.roaa.expensetracker.redesign.ui.backOut
import com.roaa.expensetracker.redesign.ui.openIn
import com.roaa.expensetracker.redesign.ui.openOut
import com.roaa.expensetracker.redesign.ui.part
import com.roaa.expensetracker.redesign.ui.riseIn
import com.roaa.expensetracker.redesign.ui.sinkOut
import com.roaa.expensetracker.redesign.ui.sinkWhenPressed
import com.roaa.expensetracker.redesign.ui.stepBack
import com.roaa.expensetracker.redesign.ui.stepForward
import com.roaa.expensetracker.redesign.ui.toPage
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.createGraph
import androidx.navigation.toRoute
import com.roaa.expensetracker.redesign.data.AppData
import com.roaa.expensetracker.redesign.logic.Period
import com.roaa.expensetracker.redesign.screens.AccountDetailScreen
import com.roaa.expensetracker.redesign.screens.AccountsScreen
import com.roaa.expensetracker.redesign.screens.AddScreen
import com.roaa.expensetracker.redesign.screens.BackupScreen
import com.roaa.expensetracker.redesign.screens.BillsScreen
import com.roaa.expensetracker.redesign.screens.BudgetTab
import com.roaa.expensetracker.redesign.screens.CategoriesScreen
import com.roaa.expensetracker.redesign.screens.CategoryDetailScreen
import com.roaa.expensetracker.redesign.screens.CreatePinScreen
import com.roaa.expensetracker.redesign.screens.EditAccountScreen
import com.roaa.expensetracker.redesign.screens.EditBudgetScreen
import com.roaa.expensetracker.redesign.screens.EditCategoryScreen
import com.roaa.expensetracker.redesign.screens.EditGoalScreen
import com.roaa.expensetracker.redesign.screens.GoalsScreen
import com.roaa.expensetracker.redesign.screens.HomeLoading
import com.roaa.expensetracker.redesign.screens.HomeTab
import com.roaa.expensetracker.redesign.screens.InsightsTab
import com.roaa.expensetracker.redesign.screens.LockFlow
import com.roaa.expensetracker.redesign.screens.PermMessagesScreen
import com.roaa.expensetracker.redesign.screens.ReviewScreen
import com.roaa.expensetracker.redesign.screens.SearchScreen
import com.roaa.expensetracker.redesign.screens.SettingsScreen
import com.roaa.expensetracker.redesign.screens.SetupBudgetScreen
import com.roaa.expensetracker.redesign.screens.SetupHelpScreen
import com.roaa.expensetracker.redesign.screens.TransactionScreen
import com.roaa.expensetracker.redesign.screens.WelcomeScreen
import com.roaa.expensetracker.redesign.system.Notifier
import com.roaa.expensetracker.redesign.ui.BarHeight
import com.roaa.expensetracker.redesign.ui.CardShape
import com.roaa.expensetracker.redesign.ui.Fade
import com.roaa.expensetracker.redesign.ui.FieldShape
import com.roaa.expensetracker.redesign.ui.LocalMoney
import com.roaa.expensetracker.redesign.ui.Lucide
import com.roaa.expensetracker.redesign.ui.RoundButton
import com.roaa.expensetracker.redesign.ui.SidePadding
import com.roaa.expensetracker.redesign.ui.TabHeader
import com.roaa.expensetracker.redesign.ui.Txt
import com.roaa.expensetracker.redesign.ui.barGap
import com.roaa.expensetracker.redesign.ui.label
import com.roaa.expensetracker.redesign.ui.palette
import com.roaa.expensetracker.redesign.ui.plusShadow
import java.time.LocalDate
import kotlinx.coroutines.delay

/** The whole app: the lock, the screens and the message bar above them. */
@Composable
fun RedesignApp(model: AppModel) {
    val isOnboarded by model.isOnboarded.collectAsState()
    val isLocked by model.lock.isLocked.collectAsState()
    val isLockOn by model.lock.isOn.collectAsState()
    val data by model.data.collectAsState()
    val controller = rememberNavController()
    val nav = remember(controller) { Nav(controller) }
    val states = rememberSaveableStateHolder()
    HideFromRecents(isLockOn)
    val startsAtMain = isOnboarded ?: return
    // Built once, so locking and unlocking does not start the navigation over
    val graph = remember(controller) { controller.createGraph(if (startsAtMain) Main else Welcome) { screens(model, nav) } }
    val currency = data?.money ?: LocalMoney.current
    CompositionLocalProvider(LocalNav provides nav, LocalMoney provides currency) {
        if (!isLocked) states.SaveableStateProvider("screens") {
            Box(Modifier.fillMaxSize().background(palette.background)) {
                NavHost(
                    controller, graph, Modifier.closeMessageOnTouch(model),
                    enterTransition = { openIn() },
                    exitTransition = { if (targetState.destination.hasRoute<Add>()) stepBack() else openOut() },
                    popEnterTransition = { if (initialState.destination.hasRoute<Add>()) stepForward() else backIn() },
                    popExitTransition = { backOut() },
                )
                MessageBar(model, Modifier.align(Alignment.BottomCenter))
            }
            OpenFromOutside(model, nav, isReady = startsAtMain && data != null)
        }
        // Covers the app at once, and fades away when it is unlocked
        AnimatedVisibility(isLocked, enter = EnterTransition.None, exit = fadeOut(part())) { LockFlow(model.lock) }
    }
}

@Composable
private fun HideFromRecents(isOn: Boolean) {
    val window = LocalActivity.current?.window
    LaunchedEffect(isOn, window) {
        if (isOn) window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE) else window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
    }
}

/** Follows a notification, the widget or the reminder once the app is unlocked. */
@Composable
private fun OpenFromOutside(model: AppModel, nav: Nav, isReady: Boolean) {
    val target by model.openNext.collectAsState()
    LaunchedEffect(target, isReady) {
        if (!isReady || target == null) return@LaunchedEffect
        nav.home()
        when (target?.substringBefore(':')) {
            Notifier.SCREEN_REVIEW -> nav.open(Review(target?.substringAfter(':', "")?.toLongOrNull() ?: 0))
            AppModel.OPEN_ADD -> nav.open(Add())
            Notifier.SCREEN_BILLS -> nav.open(Bills)
            Notifier.SCREEN_BUDGET -> model.tab.value = Tab.Budget
            Notifier.SCREEN_INSIGHTS -> {
                // The summary is about the month that just ended
                model.shown.value = model.data.value?.period?.month?.minusMonths(1)?.let { Shown(it) }
                model.openInsights(InsightsSide.Categories)
            }
        }
        model.openNext.value = null
    }
}

private fun NavGraphBuilder.screens(model: AppModel, nav: Nav) {
    composable<Welcome> { WelcomeScreen(model) }
    composable<SetupBudget> { WithData(model) { SetupBudgetScreen(it, model) } }
    composable<SetupHelp> { WithData(model) { SetupHelpScreen(it, model) } }
    composable<PermMessages> { PermMessagesScreen(model) }
    composable<CreatePin> { entry ->
        CreatePinScreen(model.lock, entry.toRoute<CreatePin>().isChange, nav::back) { model.show("PIN saved"); nav.back() }
    }
    composable<Main> { Tabs(model) }
    composable<Add>(enterTransition = { riseIn() }, popExitTransition = { sinkOut() }) { entry -> WithData(model) { AddScreen(it, model, entry.toRoute()) } }
    composable<Review> { entry -> WithData(model) { ReviewScreen(it, model, entry.toRoute<Review>().change) } }
    composable<Transaction> { entry -> WithData(model) { TransactionScreen(it, model, entry.toRoute<Transaction>().id) } }
    composable<Search> { WithData(model) { SearchScreen(it, model) } }
    composable<CategoryDetail> { entry -> WithData(model) { CategoryDetailScreen(it, entry.toRoute()) } }
    composable<EditBudget> { WithData(model) { EditBudgetScreen(it, model) } }
    composable<Bills> { WithData(model) { BillsScreen(it, model) } }
    composable<Goals> { WithData(model) { GoalsScreen(it, model) } }
    composable<EditGoal> { entry -> WithData(model) { EditGoalScreen(it, model, entry.toRoute<EditGoal>().id) } }
    composable<SettingsHome> { WithData(model) { SettingsScreen(it, model) } }
    composable<Accounts> { WithData(model) { AccountsScreen(it, model) } }
    composable<AccountDetail> { entry -> WithData(model) { AccountDetailScreen(it, model, entry.toRoute<AccountDetail>().id) } }
    composable<EditAccount> { entry -> WithData(model) { EditAccountScreen(it, model, entry.toRoute<EditAccount>().id) } }
    composable<Categories> { WithData(model) { CategoriesScreen(it, model) } }
    composable<EditCategory> { entry -> WithData(model) { EditCategoryScreen(it, model, entry.toRoute()) } }
    composable<Backup> { WithData(model) { BackupScreen(it, model) } }
}

@Composable
private fun WithData(model: AppModel, content: @Composable (AppData) -> Unit) {
    val data by model.data.collectAsState()
    data?.let { content(it) }
}

private val Tab.icon: ImageVector
    get() = when (this) {
        Tab.Home -> Lucide.Home
        Tab.Budget -> Lucide.Wallet
        Tab.Insights -> Lucide.Chart
    }

@Composable
private fun Tabs(model: AppModel) {
    val nav = LocalNav.current
    val tab by model.tab.collectAsState()
    val data by model.data.collectAsState()
    val states = rememberSaveableStateHolder()
    BackHandler(tab != Tab.Home) { model.tab.value = Tab.Home }
    Box(Modifier.fillMaxSize().background(palette.background)) {
        val loaded = data
        if (loaded == null) {
            Box(Modifier.statusBarsPadding().padding(horizontal = SidePadding).padding(top = 16.dp)) {
                val today = LocalDate.now()
                TabHeader(Period.containing(today, 1).label(today)) { RoundButton(Lucide.Settings, "Settings") { nav.open(SettingsHome) } }
            }
            HomeLoading()
        } else AnimatedContent(tab, transitionSpec = { toPage(targetState > initialState) }, label = "tab") { shown ->
            states.SaveableStateProvider(shown) {
                when (shown) {
                    Tab.Home -> HomeTab(loaded, model)
                    Tab.Budget -> BudgetTab(loaded)
                    Tab.Insights -> InsightsTab(loaded, model)
                }
            }
        }
        Fade(Modifier.align(Alignment.BottomCenter))
        BottomBar(tab, Modifier.align(Alignment.BottomCenter), { model.tab.value = it }) { nav.open(Add()) }
    }
}

@Composable
private fun BottomBar(selected: Tab, modifier: Modifier, onSelect: (Tab) -> Unit, onAdd: () -> Unit) = Row(
    modifier.padding(start = SidePadding, end = SidePadding, bottom = barGap), Arrangement.spacedBy(12.dp), Alignment.CenterVertically
) {
    val place by animateFloatAsState(selected.ordinal.toFloat(), part(), label = "tab mark")
    val mark = palette.soft
    // Narrower than in the design only where the screen has no space for it
    Row(
        Modifier.weight(1f, fill = false).widthIn(max = 264.dp)
            .dropShadow(CircleShape, Shadow(28.dp, palette.barShadow, offset = DpOffset(0.dp, 10.dp)))
            .height(BarHeight).clip(CircleShape).background(palette.bar).border(1.dp, palette.barLine, CircleShape).padding(6.dp).drawBehind {
                val gap = TabGap.toPx()
                val width = (size.width - gap * (Tab.entries.size - 1)) / Tab.entries.size
                val start = place * (width + gap)
                val left = if (layoutDirection == LayoutDirection.Ltr) start else size.width - start - width
                drawRoundRect(mark, Offset(left, 0f), Size(width, size.height), CornerRadius(size.height / 2))
            },
        Arrangement.spacedBy(TabGap)
    ) {
        Tab.entries.forEach { tab ->
            val on = tab == selected
            val color by animateColorAsState(if (on) palette.onSoft else palette.muted, part(), label = "tab color")
            Column(
                Modifier.weight(1f).fillMaxHeight().clip(CircleShape)
                    .selectable(on, role = Role.Tab) { onSelect(tab) },
                Arrangement.spacedBy(2.dp, Alignment.CenterVertically), Alignment.CenterHorizontally
            ) {
                Icon(tab.icon, null, Modifier.size(22.dp), color)
                Txt(tab.name, size = 12, weight = if (on) 700 else 500, color = color, maxLines = 1)
            }
        }
    }
    val source = remember { MutableInteractionSource() }
    Box(
        Modifier.sinkWhenPressed(source).plusShadow(CardShape).size(BarHeight).clip(CardShape).background(palette.orange)
            .clickable(source, LocalIndication.current, role = Role.Button, onClick = onAdd),
        Alignment.Center
    ) { Icon(Lucide.Plus, "Add transaction", Modifier.size(24.dp), palette.onOrange) }
}

private val TabGap = 4.dp
private const val MESSAGE_MILLIS = 5_000L

/** One bar for everything that was saved, deleted or moved. */
@Composable
private fun MessageBar(model: AppModel, modifier: Modifier) {
    val nav = LocalNav.current
    val message by model.message.collectAsState()
    val accessibility = LocalAccessibilityManager.current
    LaunchedEffect(message) {
        val shown = message ?: return@LaunchedEffect
        delay(accessibility?.calculateRecommendedTimeoutMillis(MESSAGE_MILLIS, containsText = true, containsControls = shown.undo != null) ?: MESSAGE_MILLIS)
        model.message.compareAndSet(shown, null)
    }
    AnimatedVisibility(message != null, modifier, enter = slideInVertically(part()) { it / 4 } + fadeIn(part()), exit = slideOutVertically(part()) { it / 4 } + fadeOut(part())) {
        // Keeps its text while it fades out
        val shown = remember { model.message.value }.let { message ?: it } ?: return@AnimatedVisibility
        Row(
            Modifier.imePadding().padding(horizontal = SidePadding).padding(bottom = barGap + BarHeight + 12.dp).fillMaxWidth()
                .background(palette.snackbar, FieldShape).heightIn(min = 56.dp).padding(start = 16.dp, end = 8.dp)
                .semantics { liveRegion = LiveRegionMode.Polite },
            verticalAlignment = Alignment.CenterVertically
        ) {
            Txt(shown.text, Modifier.weight(1f).padding(vertical = 12.dp), 13, 500, color = palette.onSnackbar, maxLines = 2)
            if (shown.undo != null) Box(
                Modifier.heightIn(min = 44.dp).clip(FieldShape).clickable(role = Role.Button) {
                    model.undo(shown)
                    shown.reopen?.let(nav::open)
                }.padding(horizontal = 12.dp),
                Alignment.Center
            ) { Txt("Undo", size = 13, color = palette.snackbarAction) }
        }
    }
}

private fun Modifier.closeMessageOnTouch(model: AppModel) = pointerInput(model) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        model.message.value = null
    }
}
