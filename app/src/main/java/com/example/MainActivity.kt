package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.alarm.TaskAlarmScheduler
import com.example.ui.navigation.MonkAppShell
import com.example.ui.theme.MonkTheme
import com.example.ui.viewmodel.MonkViewModel

class MainActivity : ComponentActivity() {
    companion object {
        const val ACTION_MONK_VIEW = "com.aistudio.lifeofmonk.action.MONK_VIEW"
        const val ACTION_SANCTUARY = "com.aistudio.lifeofmonk.action.SANCTUARY"
    }

    private var activeViewModel: MonkViewModel? = null

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as MonkApplication
        setContent {
            val windowSizeClass = calculateWindowSizeClass(this)
            val vm: MonkViewModel = viewModel(
                factory = MonkViewModel.Factory(
                    repository = app.monkRepository,
                    preferencesRepository = app.preferencesRepository,
                    onTimerFinishedNotify = { taskTitle, minutes ->
                        TaskAlarmScheduler.showTimerCompleteNotification(
                            context = applicationContext,
                            taskTitle = taskTitle,
                            minutes = minutes
                        )
                    }
                )
            )
            activeViewModel = vm
            val state by vm.uiState.collectAsStateWithLifecycle()

            MonkTheme(
                themeMode = state.prefs.themeMode,
                scenicTheme = state.prefs.scenicTheme
            ) {
                MonkAppShell(
                    viewModel = vm,
                    widthSizeClass = windowSizeClass.widthSizeClass
                )
            }
        }
        handleShortcutIntent(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleShortcutIntent(intent)
    }

    private fun handleShortcutIntent(intent: Intent?) {
        when (intent?.action) {
            ACTION_MONK_VIEW -> activeViewModel?.setMonkView(true)
            ACTION_SANCTUARY -> activeViewModel?.setMonkView(false)
        }
    }
}
