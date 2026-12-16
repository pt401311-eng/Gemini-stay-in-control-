package com.example.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.HabitCategory
import com.example.data.HabitEntity
import com.example.data.HabitGoalType
import com.example.data.HabitIconKey
import com.example.data.HabitLogEntity
import com.example.data.HabitRepository
import com.example.data.PreferencesRepository
import com.example.data.ThemeMode
import com.example.data.TimeOfDaySlot
import com.example.data.UserPreferences
import com.example.domain.HabitItemUi
import com.example.domain.HabitStatsCalculator
import com.example.domain.HabitTemplate
import com.example.domain.InsightsSummary
import com.example.reminders.ReminderScheduler
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

sealed interface UiFeedbackEvent {
    data class Message(
        val text: String,
        val actionLabel: String? = null,
        val onAction: (suspend () -> Unit)? = null
    ) : UiFeedbackEvent
}

data class TodayUiState(
    val selectedDate: LocalDate = LocalDate.now(),
    val today: LocalDate = LocalDate.now(),
    val selectedCategory: HabitCategory? = null,
    val weekDates: List<LocalDate> = emptyList(),
    val completedByDay: Map<LocalDate, Float> = emptyMap(),
    val scheduledHabits: List<HabitItemUi> = emptyList(),
    val filteredHabits: List<HabitItemUi> = emptyList(),
    val completedCount: Int = 0,
    val totalCount: Int = 0,
    val bestActiveStreak: Int = 0,
    val buddyMessage: String = "",
    val hasAnyActiveHabit: Boolean = false
)

data class HabitsLibraryState(
    val query: String = "",
    val showArchived: Boolean = false,
    val selectedCategory: HabitCategory? = null,
    val items: List<HabitItemUi> = emptyList(),
    val archivedCount: Int = 0,
    val activeCount: Int = 0
)

data class HabitDetailState(
    val item: HabitItemUi? = null,
    val completedEpochDays: Set<Long> = emptySet(),
    val recentLogs: List<HabitLogEntity> = emptyList(),
    val today: LocalDate = LocalDate.now()
)

class BudhaViewModel(
    private val appContext: Context,
    private val repository: HabitRepository,
    private val preferencesRepository: PreferencesRepository
) : ViewModel() {

    private val todayFlow = MutableStateFlow(LocalDate.now())
    private val _selectedDate = MutableStateFlow(LocalDate.now())
    val selectedDate: StateFlow<LocalDate> = _selectedDate.asStateFlow()

    private val _todayCategoryFilter = MutableStateFlow<HabitCategory?>(null)
    private val _libraryQuery = MutableStateFlow("")
    private val _libraryShowArchived = MutableStateFlow(false)
    private val _libraryCategory = MutableStateFlow<HabitCategory?>(null)

    private val _feedback = MutableSharedFlow<UiFeedbackEvent>(extraBufferCapacity = 8)
    val feedback: SharedFlow<UiFeedbackEvent> = _feedback.asSharedFlow()

    val preferences: StateFlow<UserPreferences> = preferencesRepository.preferencesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UserPreferences()
        )

    private val allHabits: StateFlow<List<HabitEntity>> = repository.allHabits
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val allLogs: StateFlow<List<HabitLogEntity>> = repository.allLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val todayState: StateFlow<TodayUiState> = combine(
        allHabits,
        allLogs,
        _selectedDate,
        _todayCategoryFilter,
        preferences
    ) { habits, logs, selectedDate, categoryFilter, prefs ->
        val today = LocalDate.now()
        todayFlow.value = today
        val activeHabits = habits.filter { !it.archived }
        val logsByHabit = logs.groupBy { it.habitId }
        val logsByDay = logs.filter { it.completed }.groupBy { it.epochDay }

        val uiAll = activeHabits.map { habit ->
            HabitStatsCalculator.buildHabitItemUi(
                habit = habit,
                logsForHabit = logsByHabit[habit.id].orEmpty(),
                selectedDate = selectedDate,
                today = today
            )
        }
        val scheduledForSelected = uiAll.filter { it.scheduledToday || it.completedToday }
        val filtered = if (categoryFilter == null) {
            scheduledForSelected
        } else {
            scheduledForSelected.filter { it.category == categoryFilter }
        }
        val completedCount = scheduledForSelected.count { it.completedToday }
        val totalCount = scheduledForSelected.size
        val bestStreak = uiAll.maxOfOrNull { it.currentStreak } ?: 0

        // 7-day strip ending with max(today, selectedDate) or rolling window around today
        val weekDates = (6 downTo 0).map { offset -> today.minusDays(offset.toLong()) }
        val completedByDay = weekDates.associateWith { date ->
            val dayScheduled = activeHabits.filter {
                HabitEntity.isScheduledOn(it.scheduledDaysMask, date.dayOfWeek.value)
            }
            if (dayScheduled.isEmpty()) 0f else {
                val doneIds = logsByDay[date.toEpochDay()].orEmpty().map { it.habitId }.toSet()
                (dayScheduled.count { it.id in doneIds }.toFloat() / dayScheduled.size).coerceIn(0f, 1f)
            }
        }

        TodayUiState(
            selectedDate = selectedDate,
            today = today,
            selectedCategory = categoryFilter,
            weekDates = weekDates,
            completedByDay = completedByDay,
            scheduledHabits = scheduledForSelected,
            filteredHabits = filtered,
            completedCount = completedCount,
            totalCount = totalCount,
            bestActiveStreak = bestStreak,
            buddyMessage = HabitStatsCalculator.buddyMessage(
                buddyName = prefs.buddyName,
                completed = completedCount,
                total = totalCount,
                bestStreak = bestStreak,
                isViewingToday = selectedDate == today
            ),
            hasAnyActiveHabit = activeHabits.isNotEmpty()
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), TodayUiState())

    val libraryState: StateFlow<HabitsLibraryState> = combine(
        allHabits,
        allLogs,
        _libraryQuery,
        _libraryShowArchived,
        _libraryCategory
    ) { habits, logs, query, showArchived, category ->
        val today = LocalDate.now()
        val logsByHabit = logs.groupBy { it.habitId }
        val activeCount = habits.count { !it.archived }
        val archivedCount = habits.count { it.archived }
        val trimmedQuery = query.trim().lowercase()

        val mapped = habits
            .filter { it.archived == showArchived }
            .map { habit ->
                HabitStatsCalculator.buildHabitItemUi(
                    habit = habit,
                    logsForHabit = logsByHabit[habit.id].orEmpty(),
                    selectedDate = today,
                    today = today
                )
            }
            .filter { item ->
                val matchesCategory = category == null || item.category == category
                val matchesQuery = trimmedQuery.isEmpty() ||
                    item.habit.title.lowercase().contains(trimmedQuery) ||
                    item.habit.note.lowercase().contains(trimmedQuery)
                matchesCategory && matchesQuery
            }

        HabitsLibraryState(
            query = query,
            showArchived = showArchived,
            selectedCategory = category,
            items = mapped,
            archivedCount = archivedCount,
            activeCount = activeCount
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), HabitsLibraryState())

    val insightsState: StateFlow<InsightsSummary> = combine(
        allHabits,
        allLogs
    ) { habits, logs ->
        HabitStatsCalculator.buildInsights(habits, logs, LocalDate.now())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), InsightsSummary())

    init {
        viewModelScope.launch {
            repository.ensureStarterHabitsIfNeeded()
        }
    }

    fun observeHabitDetail(habitId: Long): StateFlow<HabitDetailState> = combine(
        repository.observeHabit(habitId),
        repository.observeLogsForHabit(habitId)
    ) { habit, logs ->
        val today = LocalDate.now()
        if (habit == null) {
            HabitDetailState(today = today)
        } else {
            val item = HabitStatsCalculator.buildHabitItemUi(habit, logs, today, today)
            val completedEpochs = logs.filter { it.completed }.map { it.epochDay }.toSet()
            HabitDetailState(
                item = item,
                completedEpochDays = completedEpochs,
                recentLogs = logs.take(30),
                today = today
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), HabitDetailState())

    fun selectDate(date: LocalDate) {
        _selectedDate.value = date
    }

    fun setTodayCategoryFilter(category: HabitCategory?) {
        _todayCategoryFilter.value = category
    }

    fun setLibraryQuery(query: String) {
        _libraryQuery.value = query
    }

    fun setLibraryShowArchived(showArchived: Boolean) {
        _libraryShowArchived.value = showArchived
    }

    fun setLibraryCategory(category: HabitCategory?) {
        _libraryCategory.value = category
    }

    fun toggleHabit(habit: HabitEntity, date: LocalDate = _selectedDate.value) {
        viewModelScope.launch {
            val previous = repository.toggleHabitCompletion(habit, date)
            val nowDone = previous?.completed != true
            val message = if (nowDone) "Completed \"${habit.title}\"" else "Unchecked \"${habit.title}\""
            _feedback.emit(
                UiFeedbackEvent.Message(
                    text = message,
                    actionLabel = "Undo",
                    onAction = {
                        repository.restoreLog(habit.id, date.toEpochDay(), previous)
                    }
                )
            )
        }
    }

    fun stepHabit(habit: HabitEntity, delta: Int, date: LocalDate = _selectedDate.value) {
        viewModelScope.launch {
            val previous = repository.stepHabitProgress(habit, date, delta)
            val target = habit.targetCount.coerceAtLeast(1)
            val prevCount = previous?.progress ?: 0
            val nextCount = (prevCount + delta).coerceIn(0, target * 2)
            if (prevCount < target && nextCount >= target) {
                _feedback.emit(
                    UiFeedbackEvent.Message(
                        text = "Goal reached for \"${habit.title}\"!",
                        actionLabel = "Undo",
                        onAction = {
                            repository.restoreLog(habit.id, date.toEpochDay(), previous)
                        }
                    )
                )
            }
        }
    }

    fun saveHabit(
        existing: HabitEntity?,
        title: String,
        note: String,
        category: HabitCategory,
        timeOfDay: TimeOfDaySlot,
        goalType: HabitGoalType,
        targetCount: Int,
        unit: String,
        iconKey: HabitIconKey,
        scheduledDays: Set<Int>
    ) {
        viewModelScope.launch {
            runCatching {
                if (existing == null) {
                    repository.createHabit(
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
                } else {
                    repository.updateHabit(
                        existing = existing,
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
                }
            }.onSuccess {
                _feedback.emit(
                    UiFeedbackEvent.Message(
                        if (existing == null) "Added \"$title\"" else "Updated \"$title\""
                    )
                )
            }.onFailure { err ->
                _feedback.emit(UiFeedbackEvent.Message(err.message ?: "Could not save habit"))
            }
        }
    }

    fun addTemplate(template: HabitTemplate) {
        viewModelScope.launch {
            repository.createFromTemplate(template)
            _feedback.emit(UiFeedbackEvent.Message("Added \"${template.title}\""))
        }
    }

    fun setArchived(habit: HabitEntity, archived: Boolean) {
        viewModelScope.launch {
            repository.setArchived(habit.id, archived)
            _feedback.emit(
                UiFeedbackEvent.Message(
                    text = if (archived) "Archived \"${habit.title}\"" else "Restored \"${habit.title}\"",
                    actionLabel = "Undo",
                    onAction = { repository.setArchived(habit.id, !archived) }
                )
            )
        }
    }

    fun deleteHabit(habit: HabitEntity, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteHabit(habit.id)
            onDeleted()
            _feedback.emit(UiFeedbackEvent.Message("Deleted \"${habit.title}\""))
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferencesRepository.setThemeMode(mode) }
    }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setDynamicColor(enabled) }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setHapticsEnabled(enabled) }
    }

    fun setBuddyName(name: String) {
        viewModelScope.launch {
            preferencesRepository.setBuddyName(name)
            _feedback.emit(UiFeedbackEvent.Message("Buddy name saved"))
        }
    }

    fun updateReminder(enabled: Boolean, hour: Int, minute: Int) {
        viewModelScope.launch {
            preferencesRepository.setReminderSettings(enabled, hour, minute)
            if (enabled) {
                ReminderScheduler.scheduleDaily(appContext, hour, minute)
                _feedback.emit(
                    UiFeedbackEvent.Message(
                        "Daily reminder set for %02d:%02d".format(hour, minute)
                    )
                )
            } else {
                ReminderScheduler.cancel(appContext)
                _feedback.emit(UiFeedbackEvent.Message("Daily reminder turned off"))
            }
        }
    }

    fun sendTestNotification() {
        val name = preferences.value.buddyName
        ReminderScheduler.showNotification(appContext, name)
        viewModelScope.launch {
            _feedback.emit(UiFeedbackEvent.Message("Test reminder sent"))
        }
    }

    suspend fun buildExportJson(): String = repository.exportBackupJson()

    fun importBackupJson(rawJson: String) {
        viewModelScope.launch {
            repository.importBackupJson(rawJson)
                .onSuccess { count ->
                    _feedback.emit(UiFeedbackEvent.Message("Imported $count habits"))
                }
                .onFailure {
                    _feedback.emit(UiFeedbackEvent.Message("Backup file couldn't be read"))
                }
        }
    }

    fun restoreStarterHabits() {
        viewModelScope.launch {
            repository.clearAllAndReseedStarter()
            _feedback.emit(UiFeedbackEvent.Message("Starter habits restored"))
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            repository.clearAllData()
            _feedback.emit(UiFeedbackEvent.Message("All habits cleared"))
        }
    }

    fun emitMessage(text: String) {
        viewModelScope.launch { _feedback.emit(UiFeedbackEvent.Message(text)) }
    }

    class Factory(
        private val appContext: Context,
        private val repository: HabitRepository,
        private val preferencesRepository: PreferencesRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return BudhaViewModel(appContext.applicationContext, repository, preferencesRepository) as T
        }
    }
}
