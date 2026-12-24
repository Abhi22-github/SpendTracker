package com.roaa.expensetracker

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.widget.FrameLayout
import androidx.datastore.preferences.core.emptyPreferences
import androidx.glance.GlanceId
import androidx.glance.appwidget.ExperimentalGlanceRemoteViewsApi
import androidx.glance.appwidget.compose
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.rule.GrantPermissionRule
import androidx.work.ListenableWorker
import androidx.work.testing.TestListenableWorkerBuilder
import com.roaa.expensetracker.database.AppDatabase
import com.roaa.expensetracker.redesign.data.BILL_REMINDERS
import com.roaa.expensetracker.redesign.data.Bill
import com.roaa.expensetracker.redesign.data.Repeat
import com.roaa.expensetracker.redesign.system.DailyCheck
import com.roaa.expensetracker.utilities.Constants.EXPENSE
import com.roaa.expensetracker.utilities.preferenceManger.*
import com.roaa.expensetracker.utilities.toLong
import com.roaa.expensetracker.widget.minimal.MinimalWidget
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.math.BigDecimal
import java.time.LocalDate
import javax.inject.Inject

@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class BackgroundWorkTest {
    @get:Rule(order = 0) val hilt = HiltAndroidRule(this)
    @Inject lateinit var db: AppDatabase
    @Inject lateinit var prefs: PreferenceManager
    @get:Rule val permission: GrantPermissionRule = GrantPermissionRule.grant(Manifest.permission.POST_NOTIFICATIONS)
    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
    private val notifications = context.getSystemService(NotificationManager::class.java)

    @Before
    fun setUp() {
        hilt.inject()
        notifications.cancelAll()
    }

    @After
    fun tearDown() = notifications.cancelAll()

    private fun shownTitle(): String? {
        repeat(30) {
            notifications.activeNotifications.firstOrNull()?.let { return it.notification.extras.getString("android.title") }
            Thread.sleep(100)
        }
        return null
    }

    @Test
    fun dailyCheckRemindsAboutABillThatIsDue() = runBlocking {
        prefs.saveBooleanValue(true, BILL_REMINDERS)
        val tomorrow = LocalDate.now().plusDays(1)
        db.redesignDao().save(Bill(0, "Rent", BigDecimal(9000), EXPENSE, Repeat.MONTHLY.name, tomorrow.toLong(), tomorrow.dayOfMonth, 1, 1, true))
        assertEquals(ListenableWorker.Result.success(), TestListenableWorkerBuilder<DailyCheck>(context).build().startWork().get())
        assertTrue(shownTitle().orEmpty().startsWith("Rent is due on"))
        prefs.saveBooleanValue(false, BILL_REMINDERS)
    }

    @Test
    fun preferencesSurviveAReload() = runBlocking {
        val prefs = PreferenceManager(context)
        prefs.saveFloatValue(12.5f, TOTAL_BUDGET_FOR_MONTH)
        prefs.saveStringValue("May", CURRENT_BUDGET_MONTH_NAME)
        prefs.saveLongValue(7, LAST_USED_BANK_ID)
        val reloaded = PreferenceManager(context)
        assertEquals(12.5f, reloaded.getFloatValue(TOTAL_BUDGET_FOR_MONTH).first())
        assertEquals("May", reloaded.getStringValue(CURRENT_BUDGET_MONTH_NAME).first())
        assertEquals(7L, reloaded.getLongValue(LAST_USED_BANK_ID).first())
        prefs.saveLongValue(0, LAST_USED_BANK_ID)
    }

    @OptIn(ExperimentalGlanceRemoteViewsApi::class)
    @Test
    fun widgetRendersInEverySize() = runBlocking {
        // Glance has no public way to make an id for a widget that is not placed on a launcher
        val id = Class.forName("androidx.glance.appwidget.AppWidgetId").getDeclaredConstructor(Int::class.java)
            .apply { isAccessible = true }.newInstance(1) as GlanceId
        for (size in listOf(MinimalWidget.smallMode, MinimalWidget.mediumMode, MinimalWidget.largeMode)) {
            val views = MinimalWidget().compose(context, id, size = size, state = emptyPreferences())
            assertNotNull(views.apply(context, FrameLayout(context)))
        }
    }
}
