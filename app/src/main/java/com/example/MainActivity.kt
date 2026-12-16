package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.navigation.BudhaAppShell
import com.example.ui.theme.BudhaTheme
import com.example.ui.viewmodel.BudhaViewModel

class MainActivity : ComponentActivity() {
    companion object {
        const val ACTION_NEW_HABIT = "com.aistudio.budha.action.NEW_HABIT"
        const val ACTION_TODAY = "com.aistudio.budha.action.TODAY"
    }

    private var openNewHabitSignal by mutableIntStateOf(0)
    private var navigateTodaySignal by mutableIntStateOf(0)

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleShortcutIntent(intent)

        val app = application as BudhaApplication
        setContent {
            val windowSizeClass = calculateWindowSizeClass(this)
            val vm: BudhaViewModel = viewModel(
                factory = BudhaViewModel.Factory(
                    appContext = app,
                    repository = app.habitRepository,
                    preferencesRepository = app.preferencesRepository
                )
            )
            val prefs by vm.preferences.collectAsStateWithLifecycle()

            BudhaTheme(
                themeMode = prefs.themeMode,
                dynamicColor = prefs.dynamicColor
            ) {
                BudhaAppShell(
                    viewModel = vm,
                    widthSizeClass = windowSizeClass.widthSizeClass,
                    openNewHabitSignal = openNewHabitSignal,
                    navigateTodaySignal = navigateTodaySignal
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleShortcutIntent(intent)
    }

    private fun handleShortcutIntent(intent: Intent?) {
        when (intent?.action) {
            ACTION_NEW_HABIT -> openNewHabitSignal++
            ACTION_TODAY -> navigateTodaySignal++
        }
    }
}
