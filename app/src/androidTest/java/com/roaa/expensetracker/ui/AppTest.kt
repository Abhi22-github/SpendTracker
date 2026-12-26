package com.roaa.expensetracker.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.rule.GrantPermissionRule
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import com.roaa.expensetracker.activity.ComposeMainActivity
import com.roaa.expensetracker.composable.ThemeMode
import com.roaa.expensetracker.database.AppDatabase
import com.roaa.expensetracker.model.BankAccountsClass
import com.roaa.expensetracker.model.TransactionClass
import com.roaa.expensetracker.redesign.data.AppActions
import com.roaa.expensetracker.redesign.data.BILL_REMINDERS
import com.roaa.expensetracker.redesign.data.INSIGHTS_SIDE
import com.roaa.expensetracker.redesign.data.LAST_INCOME_ACCOUNT
import com.roaa.expensetracker.redesign.data.MONTH_START_DAY
import com.roaa.expensetracker.redesign.data.MonthlyBudget
import com.roaa.expensetracker.redesign.data.OLD_BUDGET_CONVERTED
import com.roaa.expensetracker.redesign.data.READ_BANK_MESSAGES
import com.roaa.expensetracker.redesign.data.SUGGEST_CATEGORY
import com.roaa.expensetracker.redesign.logic.key
import com.roaa.expensetracker.utilities.Constants.EXPENSE
import com.roaa.expensetracker.utilities.preferenceManger.*
import com.roaa.expensetracker.utilities.toLong
import com.roaa.expensetracker.utilities.utilityModalClass.defaultCurrency
import dagger.hilt.android.testing.HiltAndroidRule
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject

/** Launches the real activity on an in-memory database with known preferences. */
abstract class AppTest {
    @get:Rule(order = 0) val hilt = HiltAndroidRule(this)
    @get:Rule(order = 1) val permission: GrantPermissionRule =
        GrantPermissionRule.grant(Manifest.permission.POST_NOTIFICATIONS)
    @get:Rule(order = 2) val compose = createEmptyComposeRule()

    @Inject lateinit var db: AppDatabase
    @Inject lateinit var prefs: PreferenceManager
    @Inject lateinit var actions: AppActions

    protected val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
    protected val today: LocalDate = LocalDate.now()

    @Before
    fun prepare() {
        compose.mainClock.autoAdvance = false
        hilt.inject()
        runBlocking {
            prefs.saveBooleanValue(true, IS_ONBOARDING_COMPLETED)
            prefs.saveBooleanValue(true, OLD_BUDGET_CONVERTED)
            listOf(READ_BANK_MESSAGES, BILL_REMINDERS).forEach { prefs.saveBooleanValue(false, it) }
            prefs.saveBooleanValue(true, SUGGEST_CATEGORY)
            listOf(INSIGHTS_SIDE, LAST_INCOME_ACCOUNT).forEach { prefs.saveLongValue(0, it) }
            prefs.saveLongValue(1, MONTH_START_DAY)
            prefs.saveLongValue(0, LAST_USED_BANK_ID)
            prefs.saveThemeValue(ThemeMode.SYSTEM.toString(), THEME_MODE)
            prefs.setCurrency(defaultCurrency)
        }
    }

    @After
    fun close() {
        // Waits, because an activity left behind would be restored into the next test
        val deadline = System.currentTimeMillis() + 5_000
        while (finishActivities() && System.currentTimeMillis() < deadline) Thread.sleep(50)
    }

    private fun finishActivities(): Boolean {
        var found = false
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            Stage.entries.filter { it != Stage.DESTROYED }
                .flatMap { ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(it) }
                .forEach { found = true; it.finishAndRemoveTask() }
        }
        return found
    }

    /**
     * ActivityScenario waits for the main thread to go idle, which never happens here: the splash
     * screen blocks drawing until composition ran, and composition needs the test clock to advance.
     */
    protected fun launch(edit: Intent.() -> Unit = {}) {
        context.startActivity(
            Intent(context, ComposeMainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK).apply(edit)
        )
        val deadline = System.currentTimeMillis() + 15_000
        while (!isDrawn()) {
            check(System.currentTimeMillis() < deadline) { "App did not get past the splash screen" }
            compose.mainClock.advanceTimeByFrame()
            Thread.sleep(16)
        }
        settle()
    }

    private fun activity() = ActivityLifecycleMonitorRegistry.getInstance()
        .getActivitiesInStage(Stage.RESUMED).filterIsInstance<ComposeMainActivity>().firstOrNull()

    /** False while there is no composition yet or nothing in it. */
    private fun isDrawn() = try {
        compose.onAllNodes(hasClickAction()).fetchSemanticsNodes().isNotEmpty()
    } catch (_: IllegalStateException) {
        false
    }

    protected fun seed(id: Long, amount: String, note: String, type: String = EXPENSE, categoryId: Long = 1, day: LocalDate = today, bankId: Long = 1) =
        runBlocking {
            db.transactionDao().addTransactionAndPropagateChanges(
                TransactionClass(id, type, BigDecimal(amount), note, System.currentTimeMillis(), day.toLong(), true, categoryId, bankId)
            )
        }

    protected fun seedBank(id: Long, name: String, amount: String = "1000") = runBlocking {
        db.bankAccountsDao().insert(
            BankAccountsClass(id, BigDecimal(amount), BigDecimal(amount), 20250101, 0, 20250101, 0, name, 1, 24, "PRIMARY", true)
        )
    }

    /** Runs the clock by hand: the loading animation never ends, so automatic idling could never finish. */
    protected fun until(condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + 8_000
        while (!condition()) {
            check(System.currentTimeMillis() < deadline) { "Timed out" }
            compose.mainClock.advanceTimeBy(48)
            Thread.sleep(5)
        }
    }

    /** Lets sheets, dialogs and screen changes finish their animations. */
    protected fun settle() = repeat(12) {
        compose.mainClock.advanceTimeBy(64)
        compose.waitForIdle()
    }

    protected fun waitFor(matcher: SemanticsMatcher) = try {
        until { compose.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty() }
    } catch (e: IllegalStateException) {
        throw AssertionError("Nothing matches ${matcher.description}. On screen: ${screenText()}", e)
    }

    private fun screenText() = compose.onAllNodes(hasText("", substring = true) or hasContentDescription("", substring = true))
        .fetchSemanticsNodes().map { node ->
            node.config.getOrNull(SemanticsProperties.EditableText)?.text
                ?: (node.config.getOrNull(SemanticsProperties.Text)?.joinToString()
                    ?: "[${node.config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString()}]")
        }

    protected fun see(text: String, substring: Boolean = false) = waitFor(hasText(text, substring))
    protected fun gone(text: String) =
        until { compose.onAllNodesWithText(text).fetchSemanticsNodes().isEmpty() }

    /** Uses the click action, so nodes covered by the keyboard still respond. The last match is the topmost window. */
    protected fun click(matcher: SemanticsMatcher) {
        waitFor(matcher and hasClickAction())
        compose.onAllNodes(matcher and hasClickAction()).onLast().performSemanticsAction(SemanticsActions.OnClick)
        settle()
    }

    protected fun click(text: String) = click(hasText(text))
    protected fun clickIcon(description: String) = click(hasContentDescription(description))

    protected fun type(field: Int, text: String) {
        waitFor(hasSetTextAction())
        compose.onAllNodes(hasSetTextAction())[field].performTextReplacement(text)
        settle()
    }

    /** Types on the number pad. */
    protected fun keys(amount: String) = amount.forEach { click(it.toString()) }

    protected fun seedBudget(amount: String) = runBlocking {
        actions.saveBudget(MonthlyBudget(YearMonth.from(today).key, BigDecimal(amount), AppActions.DEFAULT_ALERT), emptyMap())
    }

    protected fun openSettings(row: String) {
        clickIcon("Settings")
        click(row)
    }
}
