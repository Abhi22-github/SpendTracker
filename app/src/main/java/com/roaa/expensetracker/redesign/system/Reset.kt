package com.roaa.expensetracker.redesign.system

import android.app.Activity
import android.content.Intent
import android.os.Process
import androidx.core.app.NotificationManagerCompat
import androidx.work.WorkManager
import com.roaa.expensetracker.database.AppDatabase
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent

@EntryPoint
@InstallIn(SingletonComponent::class)
interface ResetTools {
    fun database(): AppDatabase
    fun lock(): AppLock
}

/** Erases everything the app has saved on this phone and starts it again from the beginning. */
fun eraseAndRestart(activity: Activity) {
    val tools = EntryPointAccessors.fromApplication(activity.applicationContext, ResetTools::class.java)
    WorkManager.getInstance(activity).cancelAllWork()
    NotificationManagerCompat.from(activity).cancelAll()
    tools.lock().turnOff()
    val database = tools.database()
    val name = database.openHelper.databaseName
    database.close()
    activity.deleteDatabase(name)
    // Settings and receipts
    activity.filesDir.listFiles()?.forEach { it.deleteRecursively() }
    activity.cacheDir.listFiles()?.forEach { it.deleteRecursively() }
    activity.startActivity(
        activity.packageManager.getLaunchIntentForPackage(activity.packageName)!!
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
    )
    // Settings are kept in memory too, so only a new process starts clean
    Process.killProcess(Process.myPid())
}
