package com.roaa.expensetracker.ui

import kotlinx.coroutines.flow.first
import com.roaa.expensetracker.utilities.utilityModalClass.emptyBudgetClass
import com.roaa.expensetracker.notification.workManager.cancelBudgetSchedule
import com.roaa.expensetracker.database.relations.BudgetWithDayDetails
import com.roaa.expensetracker.composable.utils.DistributionMethod
import androidx.work.WorkManager
import androidx.work.WorkInfo
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.focus.FocusDirection
import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.navigation.compose.rememberNavController
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.roaa.expensetracker.composable.components.*
import com.roaa.expensetracker.composable.navigation.NavigationManager
import com.roaa.expensetracker.composable.screens.*
import com.roaa.expensetracker.composable.statisticsComponent.*
import com.roaa.expensetracker.composable.ui.StatCard
import com.roaa.expensetracker.composable.ui.StatCardForHomeCard
import com.roaa.expensetracker.composable.utils.toPaletteWithTheme
import com.roaa.expensetracker.database.AppDatabase
import com.roaa.expensetracker.database.BankAccountRepository
import com.roaa.expensetracker.database.BudgetDayRepository
import com.roaa.expensetracker.database.BudgetRepository
import com.roaa.expensetracker.database.CategoryRepository
import com.roaa.expensetracker.database.TransactionRepository
import com.roaa.expensetracker.hilt.AllViewModel
import com.roaa.expensetracker.inMemoryDatabase
import com.roaa.expensetracker.model.uiDataModels.BarChartExpenseModel
import com.roaa.expensetracker.utilities.Constants.EXPENSE
import com.roaa.expensetracker.utilities.Constants.INCOME
import com.roaa.expensetracker.utilities.DeleteAction
import com.roaa.expensetracker.utilities.ErrorManager
import com.roaa.expensetracker.utilities.preferenceManger.PreferenceManager
import com.roaa.expensetracker.utilities.utilityModalClass.defaultBank
import com.roaa.expensetracker.utilities.utilityModalClass.defaultCategoryClass
import com.roaa.expensetracker.utilities.utilityModalClass.emptyTransactionClass
import com.roaa.expensetracker.utilities.utilityModalClass.emptyTransactionWithDetailsClass
import com.roaa.expensetracker.viewModels.*
import com.roaa.expensetracker.utilities.toLong
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.math.BigDecimal
import java.time.LocalDate

/** Components shown on their own, without the app around them. */
@OptIn(ExperimentalMaterial3Api::class)
@RunWith(AndroidJUnit4::class)
class ComponentTest {
    @get:Rule val compose = createComposeRule()

    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
    private lateinit var db: AppDatabase
    private lateinit var preferences: PreferencesViewModel
    private val palette = toPaletteWithTheme(Color.Blue, false)
    private val events = mutableListOf<Any?>()

    @Before
    fun setUp() {
        db = inMemoryDatabase(context)
        preferences = PreferencesViewModel(PreferenceManager(context))
    }

    @After
    fun tearDown() = db.close()

    private fun viewModels(): AllViewModel {
        val transactions = TransactionRepository(db.transactionDao())
        return AllViewModel(
            TransactionsViewModel(transactions), CategoryViewModel(CategoryRepository(db.categoryDao(), db.transactionDao())),
            preferences, UiViewModel(), BudgetViewModel(BudgetRepository(db.budgetDao())),
            BudgetDayViewModel(BudgetDayRepository(db.budgetDayDao())),
            BankAccountsViewModel(BankAccountRepository(db.bankAccountsDao(), db.transactionDao())),
            AnimationViewModel(transactions, PreferenceManager(context))
        )
    }

    /** toPalette() asks Hilt for this view model; finding it in the store avoids needing a Hilt activity. */
    private val owner = object : ViewModelStoreOwner {
        override val viewModelStore = ViewModelStore()
    }

    /** For content that animates forever: the clock only moves when told to. */
    private fun showEndless(content: @Composable () -> Unit) {
        compose.mainClock.autoAdvance = false
        show { Column(Modifier.verticalScroll(rememberScrollState())) { content() } }
        repeat(90) { compose.mainClock.advanceTimeBy(50); compose.waitForIdle() }
    }

    private fun show(content: @Composable () -> Unit) {
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            ViewModelProvider(owner, object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T = preferences as T
            })[PreferencesViewModel::class.java]
        }
        compose.setContent {
            CompositionLocalProvider(LocalViewModelStoreOwner provides owner) {
                MaterialTheme { Surface { content() } }
            }
        }
        compose.waitForIdle()
    }

    private fun scrolling(content: @Composable () -> Unit) =
        show { Column(Modifier.verticalScroll(rememberScrollState())) { content() } }

    private fun see(text: String) = compose.onAllNodesWithText(text, substring = true).onFirst().assertExists()
    private fun tap(text: String) = compose.onNodeWithText(text).performClick()

    @Test
    fun topBars() {
        show {
            Column {
                TopBar("Title", true, { events += "back" }, { events += "delete" })
                BudgetTopBar("Budget", true, { events += "budget back" }, { events += "settings" })
            }
        }
        val icons = compose.onAllNodesWithContentDescription("backIcon")
        icons[0].performClick()
        icons[1].performClick()
        compose.onNodeWithContentDescription("settings_icon").performClick()
        assertEquals(listOf("back", "delete", "settings"), events)
    }

    @Test
    fun confirmationDialog() {
        show { ConfirmationAlertDialog({ events += "no" }, { events += "yes" }, "Sure?", "Really", Icons.Default.Edit) }
        tap("Cancel")
        tap("Confirm")
        assertEquals(listOf("no", "yes"), events)
    }

    @Test
    fun errorRowShowsTheCurrentMessageOnlyWhenAsked() {
        ErrorManager.errorMessage.value = "Broken"
        var visible by mutableStateOf(false)
        show { ErrorRow(visible) }
        compose.onNodeWithText("Broken").assertDoesNotExist()
        visible = true
        compose.onNodeWithText("Broken").assertIsDisplayed()
    }

    @Test
    fun migrationIsDisabledWhenNoTargetExists() {
        show {
            Column {
                CategoryActionConfirmationBottomSheetContent(
                    Modifier, DeleteAction.DELETE, false, listOf(defaultCategoryClass), defaultCategoryClass,
                    {}, { events += it }, { events += "confirm" })
            }
        }
        tap("Delete and Migrate Transactions")
        assertTrue(events.isEmpty())
        tap("Delete All")
        tap("Confirm")
        assertEquals(listOf(DeleteAction.DELETE_ALL_WITH_TRANSACTIONS, "confirm"), events)
    }

    @Test
    fun migrationTargetsCanBeChosen() {
        val axis = defaultBank.copy(bankAccountId = 9, bankName = "Axis")
        show {
            ActionConfirmationBottomSheetContent(
                Modifier, DeleteAction.DELETE_AND_MIGRATE, true, listOf(defaultBank, axis), defaultBank,
                { events += it }, {}, {})
        }
        tap("Cash")
        tap("Axis")
        assertEquals(listOf<Any?>(axis), events)
    }

    @Test
    fun categoryMigrationTargetsCanBeChosen() {
        val food = defaultCategoryClass.copy(categoryId = 8, categoryName = "Food")
        val pets = food.copy(categoryId = 9, categoryName = "Pets")
        show {
            CategoryActionConfirmationBottomSheetContent(
                Modifier, DeleteAction.DELETE_AND_MIGRATE, true, listOf(food, pets), food, { events += it }, {}, {})
        }
        tap("Food")
        tap("Pets")
        assertEquals(listOf<Any?>(pets), events)
    }

    @Test
    fun bankMenus() {
        show {
            Column {
                DropDownBankAccountOption(true, palette, {}, { events += "primary" }, { events += "edit" }, { events += "delete" })
            }
        }
        tap("Set As Primary"); tap("Edit"); tap("Delete")
        assertEquals(listOf("primary", "edit", "delete"), events)
    }

    @Test
    fun filterDialogAndChip() {
        show {
            Column { DateInputChip("5 Mar") { events += "removed" } }
            FilterTransactionScreenDialog { }
        }
        see("Filter")
        compose.onNodeWithText("5 Mar").performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        assertEquals(listOf("removed"), events)
    }

    @Test
    fun switches() {
        show {
            Column {
                TwoOptionTextSwitch(Modifier, 0, listOf("One", "Two")) { events += it }
                ThreeOptionTextSwitch(Modifier, 1, listOf("Day", "Week", "Month")) { events += it }
                SingleItemRadioButton("LIGHT", { events += it }, "NIGHT")
            }
        }
        tap("Two"); tap("Month")
        compose.onNode(isSelectable()).performClick()
        assertEquals(listOf(1, 2, "LIGHT"), events)
    }

    @Test
    fun rangeAndTimePickers() {
        var range by mutableStateOf(true)
        show {
            if (range) DateRangePickerModal(rememberDateRangePickerState(0L, 86_400_000L), { events += it }) { range = false }
            else TimePickerDialog({ h, m -> events += h to m }, { events += "dismiss" }, 14, 30)
        }
        see("Select Budget Days")
        tap("OK")
        tap("OK")
        tap("Cancel")
        assertEquals(listOf(0L to 86_400_000L, 14 to 30, "dismiss"), events)
    }

    @Test
    fun dateTimePickerMovesBetweenMonths() {
        show {
            UpdatedDateTimePicker(Modifier, LocalDate.now().withDayOfMonth(15), 9, 5, { d, h, m -> events += Triple(d.dayOfMonth, h, m) }, { })
        }
        see("9:05 AM")
        tap("10")
        tap("Done")
        assertEquals(listOf(Triple(10, 9, 5)), events)
    }

    private val bars = (1..5).map { BarChartExpenseModel(20250300L + it, "$it Mar", BigDecimal(it * 10), BigDecimal(it * 5)) }

    @Test
    fun statCards() {
        showEndless {
            listOf(true, false).forEach { flip ->
                StatCard(value = "₹1", budget = "₹2", label = "Left", flip = flip)
                StatCardForHomeCard(value = "₹3", budget = "₹4", label = "Home", flip = flip)
            }
            listOf(BigDecimal(20), BigDecimal(200)).forEach {
                SpendsBudgetCard(budget = BigDecimal(100), spend = it)
                SpendsBudgetCardForHomeScreen(budget = BigDecimal(100), spend = it)
                Row { RestBudgetPill(it, BigDecimal(100), BigDecimal("0.9"), BigDecimal("0.5")) }
            }
            HomeStatCard(value = "77", label = EXPENSE, palette = palette)
            HomeStatCard(value = "88", label = INCOME, palette = palette)
            SummaryCard(Color.Green)
            PaymentMethodCardOld()
            SingleInfoBoxForTransactions(Modifier, "Label", "Value", Color.Red, com.roaa.expensetracker.R.drawable.icon_expense)
        }
        see("Left"); see("Home"); see("₹ 77"); see("HDFC Bank"); see("Value")
    }

    @Test
    fun expandableHomeCards() {
        showEndless {
            HomeStatCardBudget(Modifier, "1", "2", 3, "Mar", true, { events += "a" }, bars to BigDecimal(50))
            HomeStatCardNew(Modifier, "1", "2", 3, "Mar", true, { events += "b" }, bars to BigDecimal(50))
        }
        see("Budget (12th Feb - 30th March)")
        see("3 transactions")
    }

    @Test
    fun barCharts() {
        scrolling {
            BarChart(currentMonthAllDayAndDates = bars, palette = palette)
            BarChartStatisticsScreen(currentMonthAllDayAndDates = bars, palette = palette, selectedIndex = 0)
            BarChartStatisticsScreen(currentMonthAllDayAndDates = bars, palette = palette, selectedIndex = 1)
            BarChartStatisticsScreenBanks(currentMonthAllDayAndDates = bars, palette = palette, selectedIndex = 0)
            BarChartBudgetUsage(Modifier, palette, bars, BigDecimal(30), 2)
            BarChartTest(palette = palette)
            Text("end of charts")
        }
        see("end of charts")
    }

    @Test
    fun lineAndPieCharts() {
        val days = linkedMapOf("1 Mar" to 5, "2 Mar" to 9, "3 Mar" to 2)
        scrolling {
            LineChart(palette = palette, listPerDay = days)
            LineChartTest(palette = palette)
            LineChartBudgetTotalUsage(Modifier, palette, days.mapValues { it.value.toBigDecimal() }, BigDecimal(10), 2)
            StatisticsCardForCardStats(Modifier, days, days, EXPENSE, BigDecimal(16), BigDecimal(4))
            StatisticsCardForCardStats(Modifier, days, days, INCOME, BigDecimal(16), BigDecimal(4))
            AnimatedPieChart(pieDatePoints = listOf(PieData("a", 1f, Color.Red), PieData("b", 2f, Color.Blue)))
            AnimatedGapPieChart(pieDatePoints = listOf(PieData("a", 1f, Color.Red), PieData("b", 2f, Color.Blue)))
        }
        see("Total Expense"); see("Total Income")
        assertEquals(4, generateDynamicColors(4).toSet().size)
    }

    @Test
    fun animatedNumberFollowsItsValue() {
        var value by mutableStateOf("12")
        show { AnimatedNumber(value) }
        value = "345"
        compose.waitForIdle()
        see("3"); see("4"); see("5")
    }

    @Test
    fun budgetStatusLabels() {
        scrolling {
            DaileBudgetState.entries.forEach { StatusLabel(palette, it) }
            SingleColorButton(1, 1) { events += it }
            SingleColorButton(2, 1) { events += it }
        }
        compose.onAllNodes(hasClickAction())[0].performClick()
        compose.onAllNodes(hasClickAction())[1].performClick()
        assertEquals(setOf<Any?>(1, 2), events.toSet())
    }

    @Test
    fun keyboardShowsEveryDigit() {
        show { KeyBoard(Modifier) }
        (0..9).forEach { see("$it") }
    }

    @Test
    fun transactionRowsShowSignAndName() {
        val spent = emptyTransactionWithDetailsClass.copy(
            transaction = emptyTransactionClass.copy(type = EXPENSE, amount = BigDecimal(50), note = "tea"))
        val earned = emptyTransactionWithDetailsClass.copy(
            transaction = emptyTransactionClass.copy(type = INCOME, amount = BigDecimal(70), note = "gift"))
        show {
            Column {
                SingleTransaction(spent, { events += it }, true)
                SingleTransaction(earned, { events += it }, false)
                SingleTransactionNew(spent.transaction) { events += it }
            }
        }
        see("-₹50"); see("+₹70"); see("Tea")
        tap("Gift")
        assertEquals(listOf<Any?>(earned), events)
    }

    @Test
    fun olderStatisticsScreen() {
        show {
            val nav = rememberNavController()
            StatisticsScreen(nav, remember { NavigationManager(nav) })
        }
        see("last 1 month")
        listOf("Week", "Month").forEach { compose.onAllNodesWithText(it).onFirst().performClick() }
        see("Category wise analysis")
        see("Food & Expense")
    }

    @Test
    fun olderAddSheet() {
        val all = viewModels()
        show {
            Column { BottomSheetContentItemAddContentTest(Modifier, all, 300f) }
        }
        compose.waitForIdle()
        see("Add Tags")
    }

    @Test
    fun transactionDetailsScreen() {
        val all = viewModels()
        show {
            val nav = rememberNavController()
            TransactionDetailsScreen(Modifier, nav, remember { NavigationManager(nav) }, all)
        }
        see("Payment Method")
        see("Exclude from budget")
        compose.onNodeWithText("Delete").performClick()
        see("Are you sure, you want to delete this transaction")
        tap("Cancel")
    }

    @Test
    fun paymentDetailsScreen() {
        val day = LocalDate.now().toLong()
        runBlocking {
            db.transactionDao().insert(emptyTransactionClass.copy(id = 1, type = EXPENSE, amount = BigDecimal(40), note = "tea", date = day, categoryId = 1, bankAccountId = 1))
            db.transactionDao().insert(emptyTransactionClass.copy(id = 2, type = INCOME, amount = BigDecimal(90), note = "gift", date = day, categoryId = 13, bankAccountId = 1))
        }
        val all = viewModels()
        show {
            val nav = rememberNavController()
            PaymentDetailsScreen(nav, remember { NavigationManager(nav) }, all, Modifier, 1L)
        }
        compose.waitUntil(8_000) { compose.onAllNodesWithText("Card Statistics").fetchSemanticsNodes().isNotEmpty() }
        see("Total Transactions")
        compose.waitUntil(8_000) { compose.onAllNodesWithText("₹ 90").fetchSemanticsNodes().isNotEmpty() }
        compose.onAllNodes(hasScrollToNodeAction()).onFirst().performScrollToNode(hasText("Tea"))
        see("Today")
    }

    @Test
    fun changingTheEndDateReplacesTheScheduledNotifications() {
        val oldEnd = LocalDate.now().plusDays(400)
        val newEnd = oldEnd.plusDays(5)
        val work = WorkManager.getInstance(context)
        fun names(end: LocalDate): List<String> {
            fun millis(time: java.time.LocalDateTime) = time.atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
            val midnight = millis(end.plusDays(1).atStartOfDay())
            return listOf("Budget expiry $midnight", "Budget expiry (expired) $midnight") +
                listOf(17, 21).map { "Budget (will expired) ${millis(end.atTime(it, 0))}" }
        }
        fun pending(end: LocalDate) = names(end).count { name ->
            work.getWorkInfosForUniqueWork(name).get().any { it.state == WorkInfo.State.ENQUEUED }
        }
        val focus = object : FocusManager {
            override fun clearFocus(force: Boolean) = Unit
            override fun moveFocus(focusDirection: FocusDirection) = false
        }
        val models = viewModels()
        fun save(from: BudgetWithDayDetails, end: LocalDate) = SaveBudgetDetailsInDatabase(
            context, from, models, "300", BigDecimal(100), 3, end.minusDays(2).toLong(), end.toLong(),
            DistributionMethod.DEFAULT, BigDecimal(80), null, focus
        )
        fun waitFor(condition: () -> Boolean) {
            repeat(50) { if (condition()) return; Thread.sleep(100) }
            throw AssertionError("not scheduled as expected")
        }
        try {
            save(BudgetWithDayDetails(emptyBudgetClass, emptyList()), oldEnd)
            waitFor { pending(oldEnd) == 4 }
            save(runBlocking { db.budgetDao().getCurrentBudgetWithDays.first()!! }, newEnd)
            waitFor { pending(newEnd) == 4 && pending(oldEnd) == 0 }
        } finally {
            cancelBudgetSchedule(context, oldEnd)
            cancelBudgetSchedule(context, newEnd)
        }
    }
}
