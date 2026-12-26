package com.roaa.expensetracker.activity

import android.content.Intent
import android.content.pm.ActivityInfo
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.roaa.expensetracker.composable.ThemeMode
import com.roaa.expensetracker.redesign.AppModel
import com.roaa.expensetracker.redesign.RedesignApp
import com.roaa.expensetracker.redesign.system.Notifier
import com.roaa.expensetracker.redesign.system.scheduleBackgroundWork
import com.roaa.expensetracker.redesign.ui.RedesignTheme
import com.roaa.expensetracker.utilities.lockScreenOrientation
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class ComposeMainActivity : ComponentActivity() {
    private val model: AppModel by viewModels()

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        splash.setKeepOnScreenCondition { model.isOnboarded.value == null }
        if (savedInstanceState == null) openFrom(intent)
        scheduleBackgroundWork(this)

        setContent {
            if (calculateWindowSizeClass(this).widthSizeClass == WindowWidthSizeClass.Compact) {
                lockScreenOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT)
            }
            val mode by model.themeMode.collectAsState()
            val isDark = when (mode) {
                ThemeMode.LIGHT.toString() -> false
                ThemeMode.NIGHT.toString() -> true
                else -> isSystemInDarkTheme()
            }
            RedesignTheme(isDark) { RedesignApp(model) }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        openFrom(intent)
    }

    override fun onStart() {
        super.onStart()
        model.lock.onForeground()
    }

    override fun onStop() {
        super.onStop()
        model.lock.onBackground()
    }

    /** Remembers what the widget or a notification asked for. */
    private fun openFrom(intent: Intent?) {
        val screen = if (intent?.getBooleanExtra("SHOW_ADD_TRANSACTION", false) == true) AppModel.OPEN_ADD
        else intent?.getStringExtra(Notifier.EXTRA_SCREEN)
        if (screen != null) model.openNext.value = screen
    }
}
