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
import androidx.work.workDataOf
import com.roaa.expensetracker.database.AppDatabase
import com.roaa.expensetracker.model.BudgetModelClass
import com.roaa.expensetracker.notification.createNotificationChannel
import com.roaa.expensetracker.notification.notificationChannelList
import com.roaa.expensetracker.notification.isFirstStartup
import com.roaa.expensetracker.notification.sendNotification
import com.roaa.expensetracker.notification.setFirstStartupCompleted
import com.roaa.expensetracker.notification.workManager.BudgetExpiryWorker
import com.roaa.expensetracker.notification.workManager.BudgetRemainderNotificationWorker
import com.roaa.expensetracker.notification.workManager.DailyNotificationWorker
import com.roaa.expensetracker.utilities.preferenceManger.*
import com.roaa.expensetracker.utilities.toLong
import com.roaa.expensetracker.utilities.utilityModalClass.defaultBank
import com.roaa.expensetracker.widget.minimal.MinimalWidget
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
    @get:Rule val permission: GrantPermissionRule = GrantPermissionRule.grant(Manifest.permission.POST_NOTIFICATIONS)
    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
    private val notifications = context.getSystemService(NotificationManager::class.java)

    @Before
    fun setUp() {
        hilt.inject()
        notifications.cancelAll()
        notificationChannelList.forEach { createNotificationChannel(context, it) }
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

    private fun reminder(type: Int?) = TestListenableWorkerBuilder<BudgetRemainderNotificationWorker>(context)
        .setInputData(if (type == null) workDataOf() else workDataOf("budgetNotificationType" to type))
        .build().startWork().get()

    @Test
    fun channelsAreCreated() =
        notificationChannelList.forEach { assertNotNull(notifications.getNotificationChannel(it.notificationChannelId)) }

    @Test
    fun plainNotification() {
        sendNotification(context, notificationChannelList.first(), "Hello", "World")
        assertEquals("Hello", shownTitle())
    }

    @Test
    fun dailyReminder() {
        assertEquals(ListenableWorker.Result.success(), TestListenableWorkerBuilder<DailyNotificationWorker>(context).build().startWork().get())
        assertEquals("Expense Tracker", shownTitle())
    }

    @Test
    fun budgetEndingReminder() {
        assertEquals(ListenableWorker.Result.success(), reminder(1))
        assertEquals("Budget Ending Soon!", shownTitle())
    }

    @Test
    fun budgetExpiredReminder() {
        assertEquals(ListenableWorker.Result.success(), reminder(2))
        assertEquals("Budget Expired!", shownTitle())
    }

    @Test
    fun reminderWithoutTypeFails() = assertEquals(ListenableWorker.Result.failure(), reminder(null))

    private fun expire(data: androidx.work.Data) =
        TestListenableWorkerBuilder<BudgetExpiryWorker>(context).setInputData(data).build().startWork().get()

    private suspend fun saveBudget(endDate: Long) = db.budgetDao()
        .insert(BudgetModelClass(0, BigDecimal.TEN, BigDecimal.ONE, 10, 1, endDate, 1, BigDecimal(80), true))

    @Test
    fun expiryWorkerDeactivatesTheBudget() = runBlocking {
        val id = saveBudget(endDate = 10)
        assertEquals(ListenableWorker.Result.failure(), expire(workDataOf()))
        assertEquals(ListenableWorker.Result.failure(), expire(workDataOf("budget_id" to id + 100)))
        assertEquals(ListenableWorker.Result.success(), expire(workDataOf("budget_id" to id)))
        assertFalse(db.budgetDao().getBudgetById(id)!!.isActive)
    }

    @Test
    fun expiryWorkerKeepsABudgetThatWasExtended() = runBlocking {
        val id = saveBudget(endDate = LocalDate.now().plusDays(3).toLong())
        assertEquals(ListenableWorker.Result.success(), expire(workDataOf("budget_id" to id)))
        assertTrue(db.budgetDao().getBudgetById(id)!!.isActive)
    }

    @Test
    fun firstStartupIsRemembered() {
        val prefs = context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
        assertTrue(isFirstStartup(context))
        setFirstStartupCompleted(context)
        assertFalse(isFirstStartup(context))
    }

    @Test
    fun preferencesSurviveAReload() = runBlocking {
        val prefs = PreferenceManager(context)
        prefs.saveFloatValue(12.5f, TOTAL_BUDGET_FOR_MONTH)
        prefs.saveStringValue("May", CURRENT_BUDGET_MONTH_NAME)
        prefs.saveLongValue(7, LAST_USED_BANK_ID)
        prefs.setPrimaryBankAccount(defaultBank.copy(bankName = "Main"))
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
