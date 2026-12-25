package com.roaa.expensetracker.redesign

import android.database.SQLException
import com.roaa.expensetracker.model.CategoryClass
import com.roaa.expensetracker.redesign.system.CategorySuggester
import java.time.LocalDate
import kotlinx.coroutines.async
import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.roaa.expensetracker.composable.ThemeMode
import com.roaa.expensetracker.model.uiDataModels.CurrencyClass
import com.roaa.expensetracker.redesign.data.AppActions
import com.roaa.expensetracker.redesign.data.AppData
import com.roaa.expensetracker.redesign.data.AppDataSource
import com.roaa.expensetracker.redesign.data.INSIGHTS_SIDE
import com.roaa.expensetracker.redesign.data.MONTH_START_DAY
import com.roaa.expensetracker.redesign.logic.Money
import com.roaa.expensetracker.redesign.system.AppLock
import com.roaa.expensetracker.redesign.system.Backup
import com.roaa.expensetracker.redesign.system.Notifier
import com.roaa.expensetracker.redesign.system.deleteUnusedReceipts
import com.roaa.expensetracker.utilities.preferenceManger.IS_ONBOARDING_COMPLETED
import com.roaa.expensetracker.utilities.preferenceManger.PreferenceManager
import com.roaa.expensetracker.utilities.preferenceManger.THEME_MODE
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.time.LocalDateTime
import java.time.YearMonth
import javax.inject.Inject

/** Short message above the bottom bar. [undo] is null when there is nothing to take back. It opens [reopen] afterwards. */
class Message(val text: String, val reopen: Add? = null, val undo: (suspend () -> Unit)? = null)

/** Either a [month] or picked [dates]. */
data class Shown(val month: YearMonth, val dates: ClosedRange<LocalDate>? = null)

@HiltViewModel
class AppModel @Inject constructor(
    private val source: AppDataSource,
    val actions: AppActions,
    private val prefs: PreferenceManager,
    val lock: AppLock,
    val backup: Backup,
    private val suggester: CategorySuggester,
    private val notifier: Notifier,
    @ApplicationContext private val context: Context,
) : ViewModel() {
    /** Null until the first load is done. */
    val data: StateFlow<AppData?> = source.data.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** Null until it has been read, so existing users never see the welcome screen for a moment. */
    val isOnboarded: StateFlow<Boolean?> =
        prefs.getBooleanValue(IS_ONBOARDING_COMPLETED).stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val themeMode = prefs.getThemeValue(THEME_MODE)
        .stateIn(viewModelScope, SharingStarted.Eagerly, ThemeMode.SYSTEM.toString())

    /** Which side of Insights is open. */
    val insightsSide = prefs.getLongValue(INSIGHTS_SIDE).map { InsightsSide.entries.getOrElse(it.toInt()) { InsightsSide.Categories } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, InsightsSide.Categories)

    /** What all sides of Insights show: a month, picked dates, or the current month when it is null. */
    val shown = MutableStateFlow<Shown?>(null)

    val tab = MutableStateFlow(Tab.Home)

    /** Screen that a notification or the widget asked for. */
    val openNext = MutableStateFlow<String?>(null)

    /** Asked for once per visit and never saved. */
    val backupPassword = MutableStateFlow("")

    val message = MutableStateFlow<Message?>(null)

    init {
        launch {
            val first = source.data.first()
            actions.convertOldBudget(first.today, first.settings.monthStartDay)
            actions.moveLeftover(source.data.first())
            deleteUnusedReceipts(context, first.transactionExtras.values)
        }
    }

    init {
        launch {
            var open = emptySet<Long>()
            data.filterNotNull().map { d -> d.pending.map { it.id }.toSet() }.distinctUntilChanged().collect { now ->
                (open - now).forEach(notifier::closeExpense)
                open = now
            }
        }
    }

    fun launch(block: suspend () -> Unit) {
        viewModelScope.launch { block() }
    }

    fun show(text: String, undo: (suspend () -> Unit)? = null) {
        message.value = Message(text, null, undo)
    }

    fun undo(message: Message) {
        this.message.value = null
        message.undo?.let { launch(it) }
    }

    /**
     * Saves a transaction, offers to undo it and warns when it brings a limit close. [entry] is what was typed,
     * for undo. Returns false when it could not be saved. It goes on when the screen is closed.
     */
    suspend fun add(entry: Add, amount: BigDecimal, at: LocalDateTime): Boolean = viewModelScope.async {
        val before = source.data.first()
        val id = try {
            actions.add(entry.type, amount, entry.note, at, entry.categoryId, entry.accountId)
        } catch (_: SQLException) {
            return@async false
        }
        val name = before.category(entry.categoryId)?.categoryName
        message.value = Message("${before.money.format(amount)} saved in $name", entry) { actions.deleteById(id) }
        launch {
            actions.rememberAccount(entry.accountId, entry.type)
            notifier.warnAboutLimits(before, source.data.first { data -> data.transactions.any { it.transaction.id == id } })
        }
        true
    }.await()

    /** Category that [note] is probably about, or null. */
    suspend fun suggestCategory(note: String, type: String): CategoryClass? = suggester.suggest(note, type, source.data.first())

    fun prepareSuggestions() = launch { suggester.prepare() }

    fun openInsights(side: InsightsSide) {
        set(INSIGHTS_SIDE, side.ordinal.toLong())
        tab.value = Tab.Insights
    }

    fun <T> set(key: Preferences.Key<T>, value: T) = launch {
        @Suppress("UNCHECKED_CAST")
        when (value) {
            is Boolean -> prefs.saveBooleanValue(value, key as Preferences.Key<Boolean>)
            is Long -> prefs.saveLongValue(value, key as Preferences.Key<Long>)
            is String -> prefs.saveStringValue(value, key as Preferences.Key<String>)
            else -> error("Unsupported setting $key")
        }
    }

    fun setCurrency(currency: CurrencyClass) = launch { prefs.setCurrency(currency) }
    fun setMonthStart(day: Int) = set(MONTH_START_DAY, day.toLong())

    companion object {
        const val OPEN_ADD = "add"
    }
}

val AppData.money: Money
    get() = settings.currency.run { Money(currencyCode, currencySymbol, Money.countryOf(flag)) }
