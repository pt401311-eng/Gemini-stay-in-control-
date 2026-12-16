package com.example.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.ui.components.DataVaultSheet
import com.example.ui.components.PageCustomizerCallbacks
import com.example.ui.components.QuickAddTaskDialog
import com.example.ui.screens.BodyScreen
import com.example.ui.screens.DisciplineScreen
import com.example.ui.screens.MindScreen
import com.example.ui.screens.MonkViewScreen
import com.example.ui.screens.PathScreen
import com.example.ui.screens.SanctuaryScreen
import com.example.ui.viewmodel.MonkViewModel
import kotlinx.serialization.Serializable
import java.time.format.DateTimeFormatter

@Serializable data object SanctuaryRoute
@Serializable data object DisciplineRoute
@Serializable data object BodyRoute
@Serializable data object MindRoute
@Serializable data object PathRoute

private data class DomainTab(
    val route: Any,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
)

private val domainTabs = listOf(
    DomainTab(SanctuaryRoute, R.string.nav_sanctuary, Icons.Rounded.Home, Icons.Outlined.Home, "nav_sanctuary"),
    DomainTab(DisciplineRoute, R.string.nav_discipline, Icons.Rounded.CheckCircle, Icons.Outlined.CheckCircle, "nav_discipline"),
    DomainTab(BodyRoute, R.string.nav_body, Icons.Rounded.SelfImprovement, Icons.Outlined.SelfImprovement, "nav_body"),
    DomainTab(MindRoute, R.string.nav_mind, Icons.Rounded.AutoStories, Icons.Outlined.AutoStories, "nav_mind"),
    DomainTab(PathRoute, R.string.nav_path, Icons.Rounded.Explore, Icons.Outlined.Explore, "nav_path")
)

@Composable
fun MonkAppShell(
    viewModel: MonkViewModel,
    widthSizeClass: WindowWidthSizeClass
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val focusTimer by viewModel.focusTimer.collectAsStateWithLifecycle()
    val breathingTimer by viewModel.breathingTimer.collectAsStateWithLifecycle()
    val customizeMode by viewModel.customizeMode.collectAsStateWithLifecycle()

    val customizerCallbacks = remember(viewModel) {
        PageCustomizerCallbacks(
            onDone = { viewModel.setCustomizeMode(false) },
            onMoveBox = viewModel::moveBox,
            onDeleteBox = viewModel::deleteBox,
            onCycleBoxSize = viewModel::cycleBoxSize,
            onToggleBoxWidth = viewModel::toggleBoxWidth,
            onUpdateBox = viewModel::updateBoxConfig,
            onAddBuiltInBox = viewModel::addBuiltInBox,
            onAddCustomBox = viewModel::addCustomBox,
            onSetVisiblePageBoxes = viewModel::setVisiblePageBoxes,
            onResetPage = viewModel::resetPageLayout,
            onToggleHabitToday = viewModel::toggleHabitToday
        )
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val useRail = widthSizeClass != WindowWidthSizeClass.Compact
    val monkViewActive = state.prefs.monkViewActive

    val snackbarHostState = remember { SnackbarHostState() }
    var showVault by remember { mutableStateOf(false) }
    var showQuickAdd by remember { mutableStateOf(false) }
    val dateFmt = remember { DateTimeFormatter.ofPattern("EEE, MMM d") }

    LaunchedEffect(Unit) {
        viewModel.toast.collect { message ->
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message = message, duration = SnackbarDuration.Short)
        }
    }

    val navigateToTab: (Any) -> Unit = { target ->
        navController.navigate(target) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    Row(modifier = Modifier.fillMaxSize()) {
        if (useRail && !monkViewActive) {
            NavigationRail(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                modifier = Modifier
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                Spacer(modifier = Modifier.height(16.dp))
                domainTabs.forEach { tab ->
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
                        modifier = Modifier.testTag(tab.tag)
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
                if (!monkViewActive && !customizeMode) {
                    FloatingActionButton(
                        onClick = { showQuickAdd = true },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("global_quick_add_fab")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Quick add task"
                        )
                    }
                }
            },
            topBar = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.background)
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))
                        .padding(top = 8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.brand_wordmark),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.6.sp
                                ),
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1
                            )
                            Text(
                                text = state.today.format(dateFmt),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            // Prominent Monk View Toggle in header
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        if (monkViewActive) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.surfaceContainerLowest
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = if (monkViewActive) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.outlineVariant,
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                    .clickable { viewModel.toggleMonkView() }
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                                    .testTag("monk_view_toggle"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (monkViewActive) "Exit Monk" else "Monk View",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (monkViewActive) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurface
                                )
                            }

                            IconButton(
                                onClick = { viewModel.toggleCustomizeMode() },
                                modifier = Modifier.testTag("customize_page_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Tune,
                                    contentDescription = stringResource(R.string.cd_customize_page),
                                    tint = if (customizeMode) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            IconButton(
                                onClick = { showVault = true },
                                modifier = Modifier.testTag("data_vault_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Settings,
                                    contentDescription = stringResource(R.string.cd_vault),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
                }
            },
            bottomBar = {
                if (!useRail && !monkViewActive) {
                    Column {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                            tonalElevation = 0.dp
                        ) {
                            domainTabs.forEach { tab ->
                                val selected = currentDestination?.hasRoute(tab.route::class) == true
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateToTab(tab.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = stringResource(tab.labelRes),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(tab.labelRes),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 10.sp,
                                                letterSpacing = 0.sp
                                            ),
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Clip
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.testTag(tab.tag)
                                )
                            }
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
                if (monkViewActive) {
                    MonkViewScreen(
                        state = state,
                        focusTimer = focusTimer,
                        breathingTimer = breathingTimer,
                        editMode = customizeMode,
                        customizerCallbacks = customizerCallbacks,
                        onToggleTask = viewModel::toggleTask,
                        onToggleHabit = viewModel::toggleHabitToday,
                        onAddWater = viewModel::addWater,
                        onToggleFocusTimer = viewModel::toggleFocusTimer,
                        onSetFocusPreset = { min -> viewModel.setFocusPreset(min) },
                        onSetFocusMode = { mode -> viewModel.setFocusPreset(focusTimer.totalSeconds / 60, mode) },
                        onLogFocusNow = viewModel::logElapsedFocusNow,
                        onToggleBreathing = viewModel::toggleBreathingTimer,
                        onSelectBreathingPattern = viewModel::setBreathingPattern
                    )
                } else {
                    NavHost(
                        navController = navController,
                        startDestination = SanctuaryRoute
                    ) {
                        composable<SanctuaryRoute> {
                            SanctuaryScreen(
                                state = state,
                                focusTimer = focusTimer,
                                editMode = customizeMode,
                                customizerCallbacks = customizerCallbacks,
                                onQuickCapture = viewModel::quickCapture,
                                onAddSmartTask = viewModel::addSmartTask,
                                onToggleTask = viewModel::toggleTask,
                                onUpdateTaskSchedule = viewModel::updateTaskSchedule,
                                onStartTaskTimer = viewModel::startTaskTimer,
                                onToggleFocusTimer = viewModel::toggleFocusTimer,
                                onClearTaskTimer = viewModel::clearLinkedTaskTimer,
                                onPromoteSacred = viewModel::promoteToSacred,
                                onDropTask = viewModel::dropTask,
                                onCloseDay = viewModel::closeDay,
                                onOpenMonkView = { viewModel.setMonkView(true) }
                            )
                        }
                        composable<DisciplineRoute> {
                            DisciplineScreen(
                                state = state,
                                editMode = customizeMode,
                                customizerCallbacks = customizerCallbacks,
                                onAddHabit = viewModel::addHabit,
                                onToggleHabitToday = viewModel::toggleHabitToday,
                                onDeleteHabit = viewModel::deleteHabit,
                                onAddImpulseTracker = viewModel::addImpulseTracker,
                                onDeleteImpulseTracker = viewModel::deleteImpulseTracker,
                                onPauseAndReset = viewModel::recordPauseAndReset
                            )
                        }
                        composable<BodyRoute> {
                            BodyScreen(
                                state = state,
                                breathingTimer = breathingTimer,
                                editMode = customizeMode,
                                customizerCallbacks = customizerCallbacks,
                                onAddWater = viewModel::addWater,
                                onAddWorkout = viewModel::addWorkout,
                                onSaveSleep = viewModel::saveSleep,
                                onAddMeasurement = viewModel::addMeasurement,
                                onDeleteMeasurement = viewModel::deleteMeasurement,
                                onToggleBreathing = viewModel::toggleBreathingTimer,
                                onSelectBreathingPattern = viewModel::setBreathingPattern
                            )
                        }
                        composable<MindRoute> {
                            MindScreen(
                                state = state,
                                focusTimer = focusTimer,
                                editMode = customizeMode,
                                customizerCallbacks = customizerCallbacks,
                                onToggleFocusTimer = viewModel::toggleFocusTimer,
                                onSetFocusPreset = { min -> viewModel.setFocusPreset(min) },
                                onSetFocusMode = { mode -> viewModel.setFocusPreset(focusTimer.totalSeconds / 60, mode) },
                                onSetFocusLinks = viewModel::setFocusLinks,
                                onLogFocusNow = viewModel::logElapsedFocusNow,
                                onAddBook = viewModel::addBook,
                                onToggleBookCompleted = viewModel::toggleBookCompleted,
                                onDeleteBook = viewModel::deleteBook,
                                onAddSkill = viewModel::addSkill,
                                onLogSkillMinutes = viewModel::logSkillMinutes,
                                onDeleteSkill = viewModel::deleteSkill,
                                onSaveNote = viewModel::saveNote,
                                onDeleteNote = viewModel::deleteNote
                            )
                        }
                        composable<PathRoute> {
                            PathScreen(
                                state = state,
                                editMode = customizeMode,
                                customizerCallbacks = customizerCallbacks,
                                onAddGoal = viewModel::addGoal,
                                onUpdateGoalProgress = viewModel::updateGoalProgress,
                                onDeleteGoal = viewModel::deleteGoal,
                                onAddWin = viewModel::addWin,
                                onDeleteWin = viewModel::deleteWin,
                                onSaveAssessment = viewModel::saveWeeklyAssessment
                            )
                        }
                    }
                }
            }
        }
    }

    if (showVault) {
        DataVaultSheet(
            prefs = state.prefs,
            onDismiss = { showVault = false },
            onOpenCustomize = {
                showVault = false
                viewModel.setCustomizeMode(true)
            },
            onSetThemeMode = viewModel::setThemeMode,
            onSetScenicTheme = viewModel::setScenicTheme,
            onSetDailyGoals = viewModel::setDailyGoals,
            onBuildExportJson = viewModel::exportVaultJson,
            onImportJson = viewModel::importVaultJson,
            onResetStarter = viewModel::resetToStarterData,
            onClearAll = viewModel::clearAllData,
            onShowMessage = viewModel::showMessage
        )
    }

    if (showQuickAdd) {
        QuickAddTaskDialog(
            today = state.today,
            onDismiss = { showQuickAdd = false },
            onSave = viewModel::addSmartTask
        )
    }
}
