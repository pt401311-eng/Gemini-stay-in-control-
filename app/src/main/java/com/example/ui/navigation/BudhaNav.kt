package com.example.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoGraph
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.FormatListBulleted
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.R
import com.example.data.HabitEntity
import com.example.ui.components.HabitEditorSheet
import com.example.ui.screens.HabitDetailScreen
import com.example.ui.screens.HabitsScreen
import com.example.ui.screens.InsightsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TodayScreen
import com.example.ui.viewmodel.BudhaViewModel
import com.example.ui.viewmodel.UiFeedbackEvent
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

@Serializable
data object TodayRoute

@Serializable
data object HabitsRoute

@Serializable
data object InsightsRoute

@Serializable
data object SettingsRoute

@Serializable
data class HabitDetailRoute(val habitId: Long)

private data class TopTab(
    val route: Any,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val topTabs = listOf(
    TopTab(TodayRoute, R.string.nav_today, Icons.Rounded.CheckCircle, Icons.Outlined.CheckCircle, "nav_today"),
    TopTab(HabitsRoute, R.string.nav_habits, Icons.Rounded.FormatListBulleted, Icons.Outlined.FormatListBulleted, "nav_habits"),
    TopTab(InsightsRoute, R.string.nav_insights, Icons.Rounded.AutoGraph, Icons.Outlined.AutoGraph, "nav_insights"),
    TopTab(SettingsRoute, R.string.nav_settings, Icons.Rounded.Settings, Icons.Outlined.Settings, "nav_settings")
)

@Composable
fun BudhaAppShell(
    viewModel: BudhaViewModel,
    widthSizeClass: WindowWidthSizeClass,
    openNewHabitSignal: Int,
    navigateTodaySignal: Int
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val isTopLevel = topTabs.any { currentDestination?.hasRoute(it.route::class) == true } || currentDestination == null
    val useRail = widthSizeClass != WindowWidthSizeClass.Compact

    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val todayState by viewModel.todayState.collectAsStateWithLifecycle()
    val libraryState by viewModel.libraryState.collectAsStateWithLifecycle()
    val insightsState by viewModel.insightsState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var showEditorSheet by remember { mutableStateOf(false) }
    var editingHabit by remember { mutableStateOf<HabitEntity?>(null) }

    LaunchedEffect(openNewHabitSignal) {
        if (openNewHabitSignal > 0) {
            editingHabit = null
            showEditorSheet = true
        }
    }

    LaunchedEffect(navigateTodaySignal) {
        if (navigateTodaySignal > 0) {
            navController.navigate(TodayRoute) {
                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.feedback.collect { event ->
            when (event) {
                is UiFeedbackEvent.Message -> {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    val result = snackbarHostState.showSnackbar(
                        message = event.text,
                        actionLabel = event.actionLabel,
                        duration = if (event.actionLabel != null) SnackbarDuration.Short else SnackbarDuration.Short
                    )
                    if (result == SnackbarResult.ActionPerformed && event.onAction != null) {
                        scope.launch { event.onAction.invoke() }
                    }
                }
            }
        }
    }

    val navigateToTab: (Any) -> Unit = { target ->
        navController.navigate(target) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    val openCreateSheet = {
        editingHabit = null
        showEditorSheet = true
    }

    val openEditSheet: (HabitEntity) -> Unit = { habit ->
        editingHabit = habit
        showEditorSheet = true
    }

    val showFab = currentDestination?.hasRoute(TodayRoute::class) == true ||
        currentDestination?.hasRoute(HabitsRoute::class) == true

    Row(modifier = Modifier.fillMaxSize()) {
        if (useRail && isTopLevel) {
            NavigationRail(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                header = {
                    Spacer(modifier = Modifier.height(12.dp))
                    FloatingActionButton(
                        onClick = openCreateSheet,
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("rail_add_habit_fab")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.cd_add_habit)
                        )
                    }
                },
                modifier = Modifier
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                Spacer(modifier = Modifier.height(16.dp))
                topTabs.forEach { tab ->
                    val selected = currentDestination?.hasRoute(tab.route::class) == true
                    NavigationRailItem(
                        selected = selected,
                        onClick = { navigateToTab(tab.route) },
                        icon = {
                            Icon(
                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = stringResource(tab.labelRes)
                            )
                        },
                        label = { Text(stringResource(tab.labelRes)) },
                        modifier = Modifier.testTag(tab.testTag)
                    )
                }
            }
        }

        Scaffold(
            modifier = Modifier.weight(1f),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            floatingActionButton = {
                if (showFab && !useRail) {
                    ExtendedFloatingActionButton(
                        onClick = openCreateSheet,
                        icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                        text = { Text(stringResource(R.string.action_new_habit)) },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("add_habit_fab")
                    )
                }
            },
            bottomBar = {
                if (!useRail && isTopLevel) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        topTabs.forEach { tab ->
                            val selected = currentDestination?.hasRoute(tab.route::class) == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                NavHost(
                    navController = navController,
                    startDestination = TodayRoute
                ) {
                    composable<TodayRoute> {
                        TodayScreen(
                            state = todayState,
                            buddyName = prefs.buddyName,
                            hapticsEnabled = prefs.hapticsEnabled,
                            onSelectDate = viewModel::selectDate,
                            onSelectCategory = viewModel::setTodayCategoryFilter,
                            onToggleHabit = { viewModel.toggleHabit(it.habit) },
                            onStepHabit = { item, delta -> viewModel.stepHabit(item.habit, delta) },
                            onOpenHabitDetail = { id -> navController.navigate(HabitDetailRoute(id)) },
                            onCreateHabit = openCreateSheet
                        )
                    }

                    composable<HabitsRoute> {
                        HabitsScreen(
                            state = libraryState,
                            onQueryChange = viewModel::setLibraryQuery,
                            onToggleArchived = viewModel::setLibraryShowArchived,
                            onSelectCategory = viewModel::setLibraryCategory,
                            onOpenDetail = { id -> navController.navigate(HabitDetailRoute(id)) },
                            onEditHabit = openEditSheet,
                            onSetArchived = viewModel::setArchived,
                            onDeleteHabit = { viewModel.deleteHabit(it) },
                            onAddTemplate = viewModel::addTemplate,
                            onCreateHabit = openCreateSheet
                        )
                    }

                    composable<InsightsRoute> {
                        InsightsScreen(
                            summary = insightsState,
                            onOpenHabitDetail = { id -> navController.navigate(HabitDetailRoute(id)) }
                        )
                    }

                    composable<SettingsRoute> {
                        SettingsScreen(
                            prefs = prefs,
                            onSetThemeMode = viewModel::setThemeMode,
                            onSetDynamicColor = viewModel::setDynamicColor,
                            onSetHaptics = viewModel::setHapticsEnabled,
                            onSetBuddyName = viewModel::setBuddyName,
                            onUpdateReminder = viewModel::updateReminder,
                            onTestNotification = viewModel::sendTestNotification,
                            onBuildExportJson = viewModel::buildExportJson,
                            onImportJson = viewModel::importBackupJson,
                            onRestoreStarter = viewModel::restoreStarterHabits,
                            onClearAll = viewModel::clearAllData,
                            onShowMessage = viewModel::emitMessage
                        )
                    }

                    composable<HabitDetailRoute> { entry ->
                        val route = entry.toRoute<HabitDetailRoute>()
                        val detailState by remember(route.habitId) {
                            viewModel.observeHabitDetail(route.habitId)
                        }.collectAsStateWithLifecycle()

                        HabitDetailScreen(
                            state = detailState,
                            onBack = { navController.popBackStack() },
                            onEdit = openEditSheet,
                            onToggleDate = { habit, date -> viewModel.toggleHabit(habit, date) },
                            onSetArchived = viewModel::setArchived,
                            onDelete = { habit ->
                                viewModel.deleteHabit(habit) {
                                    navController.popBackStack()
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    if (showEditorSheet) {
        HabitEditorSheet(
            editingHabit = editingHabit,
            onDismiss = { showEditorSheet = false },
            onSave = { title, note, category, timeOfDay, goalType, targetCount, unit, iconKey, scheduledDays ->
                viewModel.saveHabit(
                    existing = editingHabit,
                    title = title,
                    note = note,
                    category = category,
                    timeOfDay = timeOfDay,
                    goalType = goalType,
                    targetCount = targetCount,
                    unit = unit,
                    iconKey = iconKey,
                    scheduledDays = scheduledDays
                )
                showEditorSheet = false
            }
        )
    }
}
