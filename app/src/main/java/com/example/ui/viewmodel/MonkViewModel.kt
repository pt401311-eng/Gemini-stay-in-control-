package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.BodyDayEntity
import com.example.data.BodyMeasurementEntity
import com.example.data.BookCourseEntity
import com.example.data.BoxConfig
import com.example.data.BoxSize
import com.example.data.BoxWidth
import com.example.data.BreathingPattern
import com.example.data.CaptureTarget
import com.example.data.CustomBoxKind
import com.example.data.CustomCheckItem
import com.example.data.DayReflectionEntity
import com.example.data.FocusMode
import com.example.data.FocusSessionEntity
import com.example.data.GoalEntity
import com.example.data.GoalHorizon
import com.example.data.HabitEntity
import com.example.data.HabitFrequency
import com.example.data.HabitLogEntity
import com.example.data.ImpulseResetEntity
import com.example.data.ImpulseTrackerEntity
import com.example.data.ImpulseTrigger
import com.example.data.LearningKind
import com.example.data.MonkPreferences
import com.example.data.MonkRepository
import com.example.data.MonkScenicTheme
import com.example.data.NoteEntity
import com.example.data.PageKey
import com.example.data.PageLayoutDefaults
import com.example.data.PreferencesRepository
import com.example.data.SkillEntity
import com.example.data.TaskEntity
import com.example.data.ThemeMode
import com.example.data.WeeklyAssessmentEntity
import com.example.data.WinEntity
import com.example.domain.LifeStanding
import com.example.domain.LifeSummaryAnalyzer
import com.example.domain.LifeSummaryReport
import com.example.domain.MonkScoreBreakdown
import com.example.domain.MonkScoreCalculator
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

data class FocusTimerState(
    val running: Boolean = false,
    val totalSeconds: Int = 25 * 60,
    val remainingSeconds: Int = 25 * 60,
    val mode: FocusMode = FocusMode.FOCUS,
    val linkedBookId: Long? = null,
    val linkedSkillId: Long? = null,
    val linkedTaskId: Long? = null,
    val linkedTaskTitle: String? = null
)

data class BreathingTimerState(
    val running: Boolean = false,
    val pattern: BreathingPattern = BreathingPattern.BOX,
    val phaseLabel: String = "Ready",
    val phaseRemainingSec: Int = 4,
    val phaseProgress: Float = 0f,
    val completedCycles: Int = 0
)

data class MonkUiState(
    val today: LocalDate = LocalDate.now(),
    val weekStartEpochDay: Long = LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).toEpochDay(),
    val prefs: MonkPreferences = MonkPreferences(),
    val todayTasks: List<TaskEntity> = emptyList(),
    val allActiveTasks: List<TaskEntity> = emptyList(),
    val sacredTask: TaskEntity? = null,
    val secondaryTasks: List<TaskEntity> = emptyList(),
    val todayReflection: DayReflectionEntity? = null,
    val habits: List<HabitEntity> = emptyList(),
    val habitLogs: List<HabitLogEntity> = emptyList(),
    val doneHabitIdsToday: Set<Long> = emptySet(),
    val impulseTrackers: List<ImpulseTrackerEntity> = emptyList(),
    val impulseResets: List<ImpulseResetEntity> = emptyList(),
    val bodyToday: BodyDayEntity? = null,
    val bodyHistory: List<BodyDayEntity> = emptyList(),
    val measurements: List<BodyMeasurementEntity> = emptyList(),
    val books: List<BookCourseEntity> = emptyList(),
    val skills: List<SkillEntity> = emptyList(),
    val sessionsToday: List<FocusSessionEntity> = emptyList(),
    val totalFocusMinutesToday: Int = 0,
    val notes: List<NoteEntity> = emptyList(),
    val goals: List<GoalEntity> = emptyList(),
    val wins: List<WinEntity> = emptyList(),
    val assessments: List<WeeklyAssessmentEntity> = emptyList(),
    val score: MonkScoreBreakdown = MonkScoreBreakdown(0, 0, 30, 0, 30, 0, 20, 0, 20),
    val lifeSummary: LifeSummaryReport = LifeSummaryReport.empty()
)

private data class CoreSlice(
    val prefs: MonkPreferences,
    val tasks: List<TaskEntity>,
    val reflections: List<DayReflectionEntity>,
    val habits: List<HabitEntity>,
    val habitLogs: List<HabitLogEntity>
)

private data class DisciplineBodySlice(
    val trackers: List<ImpulseTrackerEntity>,
    val resets: List<ImpulseResetEntity>,
    val bodyDays: List<BodyDayEntity>,
    val measurements: List<BodyMeasurementEntity>
)

private data class MindPathSlice(
    val books: List<BookCourseEntity>,
    val skills: List<SkillEntity>,
    val sessions: List<FocusSessionEntity>,
    val notes: List<NoteEntity>,
    val goals: List<GoalEntity>,
    val wins: List<WinEntity>,
    val assessments: List<WeeklyAssessmentEntity>
)

class MonkViewModel(
    private val repository: MonkRepository,
    private val preferencesRepository: PreferencesRepository,
    private val onTimerFinishedNotify: (taskTitle: String?, minutes: Int) -> Unit = { _, _ -> }
) : ViewModel() {

    private val _toast = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toast: SharedFlow<String> = _toast.asSharedFlow()

    private val _focusTimer = MutableStateFlow(FocusTimerState())
    val focusTimer: StateFlow<FocusTimerState> = _focusTimer.asStateFlow()

    private val _breathingTimer = MutableStateFlow(BreathingTimerState())
    val breathingTimer: StateFlow<BreathingTimerState> = _breathingTimer.asStateFlow()

    private val _customizeMode = MutableStateFlow(false)
    val customizeMode: StateFlow<Boolean> = _customizeMode.asStateFlow()

    private var focusJob: Job? = null
    private var breathingJob: Job? = null

    private val coreSlice = combine(
        preferencesRepository.preferencesFlow,
        repository.tasks,
        repository.reflections,
        repository.habits,
        repository.habitLogs
    ) { prefs, tasks, reflections, habits, logs ->
        CoreSlice(prefs, tasks, reflections, habits, logs)
    }

    private val bodySlice = combine(
        repository.impulseTrackers,
        repository.impulseResets,
        repository.bodyDays,
        repository.measurements
    ) { trackers, resets, bodyDays, measurements ->
        DisciplineBodySlice(trackers, resets, bodyDays, measurements)
    }

    private val mindSlice = combine(
        repository.books,
        repository.skills,
        repository.focusSessions,
        repository.notes
    ) { books, skills, sessions, notes ->
        Triple(books, skills, sessions) to notes
    }

    private val pathSlice = combine(
        repository.goals,
        repository.wins,
        repository.assessments
    ) { goals, wins, assessments ->
        Triple(goals, wins, assessments)
    }

    private val mindPathSlice = combine(mindSlice, pathSlice) { (mindTriple, notes), pathTriple ->
        MindPathSlice(
            books = mindTriple.first,
            skills = mindTriple.second,
            sessions = mindTriple.third,
            notes = notes,
            goals = pathTriple.first,
            wins = pathTriple.second,
            assessments = pathTriple.third
        )
    }

    val uiState: StateFlow<MonkUiState> = combine(coreSlice, bodySlice, mindPathSlice) { core, body, mp ->
        val today = LocalDate.now()
        val todayEpoch = today.toEpochDay()
        val weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).toEpochDay()

        val todayTasks = core.tasks.filter { it.scheduledEpochDay == todayEpoch && !it.dropped }
        val sacredTask = todayTasks.firstOrNull { it.isSacred }
        val secondaryTasks = todayTasks.filter { !it.isSacred }
        val doneHabitIdsToday = core.habitLogs
            .filter { it.epochDay == todayEpoch && it.completed }
            .map { it.habitId }.toSet()
        val resetsToday = body.resets.filter { it.epochDay == todayEpoch }
        val bodyToday = body.bodyDays.firstOrNull { it.epochDay == todayEpoch }
            ?: BodyDayEntity(epochDay = todayEpoch, waterGoalMl = core.prefs.waterGoalMl)
        val sessionsToday = mp.sessions.filter { it.epochDay == todayEpoch }

        val score = MonkScoreCalculator.computeDailyScore(
            todayEpoch = todayEpoch,
            tasks = core.tasks,
            habits = core.habits,
            habitLogs = core.habitLogs,
            resetsToday = resetsToday,
            bodyToday = bodyToday,
            sessionsToday = sessionsToday,
            focusGoalMinutes = core.prefs.dailyFocusGoalMinutes
        )

        val lifeSummary = LifeSummaryAnalyzer.analyze(
            today = today,
            tasks = core.tasks,
            habits = core.habits,
            habitLogs = core.habitLogs,
            impulseResets = body.resets,
            bodyDays = body.bodyDays,
            sessions = mp.sessions,
            books = mp.books,
            skills = mp.skills,
            goals = mp.goals,
            wins = mp.wins,
            focusGoalMinutes = core.prefs.dailyFocusGoalMinutes,
            waterGoalMl = core.prefs.waterGoalMl
        )

        val allActiveTasks = core.tasks.filter { !it.dropped }
        MonkUiState(
            today = today,
            weekStartEpochDay = weekStart,
            prefs = core.prefs,
            todayTasks = todayTasks,
            allActiveTasks = allActiveTasks,
            sacredTask = sacredTask,
            secondaryTasks = secondaryTasks,
            todayReflection = core.reflections.firstOrNull { it.epochDay == todayEpoch },
            habits = core.habits.filter { !it.archived },
            habitLogs = core.habitLogs,
            doneHabitIdsToday = doneHabitIdsToday,
            impulseTrackers = body.trackers,
            impulseResets = body.resets,
            bodyToday = bodyToday,
            bodyHistory = body.bodyDays.take(7),
            measurements = body.measurements,
            books = mp.books,
            skills = mp.skills,
            sessionsToday = sessionsToday,
            totalFocusMinutesToday = sessionsToday.sumOf { it.durationMinutes },
            notes = mp.notes,
            goals = mp.goals,
            wins = mp.wins,
            assessments = mp.assessments,
            score = score,
            lifeSummary = lifeSummary
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), MonkUiState())

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
    }

    private fun notify(message: String) {
        _toast.tryEmit(message)
    }

    // ── Header / Theme / Monk View ──
    fun toggleMonkView() {
        viewModelScope.launch {
            val next = !uiState.value.prefs.monkViewActive
            preferencesRepository.setMonkViewActive(next)
        }
    }

    fun setMonkView(active: Boolean) {
        viewModelScope.launch { preferencesRepository.setMonkViewActive(active) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferencesRepository.setThemeMode(mode) }
    }

    fun setScenicTheme(theme: MonkScenicTheme) {
        viewModelScope.launch {
            preferencesRepository.setScenicTheme(theme)
            notify("Theme changed to ${theme.label}")
        }
    }

    fun setDailyGoals(focusMinutes: Int, waterMl: Int) {
        viewModelScope.launch {
            preferencesRepository.setDailyGoals(focusMinutes, waterMl)
            notify("Daily targets updated")
        }
    }

    // ── Page & Box Customization ──
    fun toggleCustomizeMode() {
        _customizeMode.update { !it }
    }

    fun setCustomizeMode(active: Boolean) {
        _customizeMode.value = active
    }

    private fun currentBoxes(page: PageKey): List<BoxConfig> = uiState.value.prefs.layoutFor(page)

    fun moveBox(page: PageKey, boxId: String, delta: Int) {
        viewModelScope.launch {
            val list = currentBoxes(page).toMutableList()
            val idx = list.indexOfFirst { it.id == boxId }
            if (idx < 0) return@launch
            val target = (idx + delta).coerceIn(0, list.lastIndex)
            if (target == idx) return@launch
            val item = list.removeAt(idx)
            list.add(target, item)
            preferencesRepository.updatePageLayout(page, list)
        }
    }

    fun deleteBox(page: PageKey, boxId: String) {
        viewModelScope.launch {
            val next = currentBoxes(page).filterNot { it.id == boxId }
            preferencesRepository.updatePageLayout(page, next)
            notify("Box removed from ${page.label}")
        }
    }

    fun cycleBoxSize(page: PageKey, boxId: String) {
        viewModelScope.launch {
            val next = currentBoxes(page).map {
                if (it.id == boxId) it.copy(size = it.size.next()) else it
            }
            preferencesRepository.updatePageLayout(page, next)
        }
    }

    fun toggleBoxWidth(page: PageKey, boxId: String) {
        viewModelScope.launch {
            val next = currentBoxes(page).map {
                if (it.id == boxId) it.copy(width = it.width.toggle()) else it
            }
            preferencesRepository.updatePageLayout(page, next)
        }
    }

    fun updateBoxConfig(page: PageKey, updated: BoxConfig) {
        viewModelScope.launch {
            val next = currentBoxes(page).map { if (it.id == updated.id) updated else it }
            preferencesRepository.updatePageLayout(page, next)
        }
    }

    fun addBuiltInBox(page: PageKey, boxId: String) {
        viewModelScope.launch {
            val list = currentBoxes(page).toMutableList()
            if (list.any { it.id == boxId }) return@launch
            val defaultSize = PageLayoutDefaults.specFor(page, boxId)?.defaultSize ?: BoxSize.MEDIUM
            list.add(BoxConfig(id = boxId, size = defaultSize))
            preferencesRepository.updatePageLayout(page, list)
            notify("Box added to ${page.label}")
        }
    }

    fun addCustomBox(
        page: PageKey,
        kind: CustomBoxKind,
        title: String,
        text: String = "",
        counterTarget: Int = 10
    ) {
        viewModelScope.launch {
            val list = currentBoxes(page).toMutableList()
            val newId = "custom_${System.currentTimeMillis()}"
            val box = BoxConfig(
                id = newId,
                customKind = kind,
                customTitle = title.trim().take(48).ifEmpty { kind.label },
                size = BoxSize.MEDIUM,
                width = BoxWidth.FULL,
                customText = text.trim().take(500),
                customItems = if (kind == CustomBoxKind.CHECKLIST && text.isNotBlank()) {
                    text.lines().map { it.trim() }.filter { it.isNotEmpty() }.mapIndexed { i, line ->
                        CustomCheckItem(id = "${newId}_$i", text = line.take(80))
                    }
                } else emptyList(),
                counterTarget = counterTarget.coerceIn(1, 999)
            )
            list.add(box)
            preferencesRepository.updatePageLayout(page, list)
            notify("Custom box added")
        }
    }

    fun setVisiblePageBoxes(page: PageKey, selectedIds: Set<String>) {
        viewModelScope.launch {
            val current = currentBoxes(page)
            val kept = current.filter { it.id in selectedIds }.toMutableList()
            val catalog = PageLayoutDefaults.catalog[page].orEmpty()
            catalog.forEach { spec ->
                if (spec.id in selectedIds && kept.none { it.id == spec.id }) {
                    kept.add(BoxConfig(id = spec.id, size = spec.defaultSize))
                }
            }
            preferencesRepository.updatePageLayout(page, kept)
            notify("Page boxes updated")
        }
    }

    fun resetPageLayout(page: PageKey) {
        viewModelScope.launch {
            preferencesRepository.resetPageLayout(page)
            notify("${page.label} reset to default")
        }
    }

    // ── Focus Timer ──
    fun setFocusPreset(minutes: Int, mode: FocusMode = _focusTimer.value.mode) {
        focusJob?.cancel()
        val secs = minutes.coerceIn(1, 180) * 60
        _focusTimer.update {
            it.copy(
                running = false,
                totalSeconds = secs,
                remainingSeconds = secs,
                mode = mode
            )
        }
    }

    fun setFocusLinks(bookId: Long?, skillId: Long?) {
        _focusTimer.update { it.copy(linkedBookId = bookId, linkedSkillId = skillId) }
    }

    fun startTaskTimer(task: TaskEntity, minutes: Int? = null) {
        val durationMin = (minutes ?: task.timerDurationMinutes ?: 25).coerceIn(1, 180)
        val secs = durationMin * 60
        focusJob?.cancel()
        _focusTimer.value = FocusTimerState(
            running = false,
            totalSeconds = secs,
            remainingSeconds = secs,
            mode = FocusMode.FOCUS,
            linkedTaskId = task.id,
            linkedTaskTitle = task.title
        )
        toggleFocusTimer()
        notify("Timer started (${durationMin}m) · ${task.title}")
    }

    fun clearLinkedTaskTimer() {
        focusJob?.cancel()
        _focusTimer.update {
            it.copy(
                running = false,
                remainingSeconds = it.totalSeconds,
                linkedTaskId = null,
                linkedTaskTitle = null
            )
        }
    }

    fun toggleFocusTimer() {
        val current = _focusTimer.value
        if (current.running) {
            focusJob?.cancel()
            _focusTimer.update { it.copy(running = false) }
        } else {
            if (current.remainingSeconds <= 0) {
                _focusTimer.update { it.copy(remainingSeconds = it.totalSeconds) }
            }
            _focusTimer.update { it.copy(running = true) }
            focusJob = viewModelScope.launch {
                while (true) {
                    delay(1000L)
                    val s = _focusTimer.value
                    if (!s.running) break
                    if (s.remainingSeconds <= 1) {
                        val loggedMin = (s.totalSeconds / 60).coerceAtLeast(1)
                        repository.logFocusSession(loggedMin, s.mode, s.linkedBookId, s.linkedSkillId)
                        val title = s.linkedTaskTitle
                        _focusTimer.update {
                            it.copy(running = false, remainingSeconds = it.totalSeconds)
                        }
                        onTimerFinishedNotify(title, loggedMin)
                        val suffix = if (!title.isNullOrBlank()) " ($title)" else ""
                        notify("Session complete$suffix · +${loggedMin}m logged")
                        break
                    } else {
                        _focusTimer.update { it.copy(remainingSeconds = it.remainingSeconds - 1) }
                    }
                }
            }
        }
    }

    fun logElapsedFocusNow() {
        val s = _focusTimer.value
        val elapsedMin = ((s.totalSeconds - s.remainingSeconds) / 60).coerceAtLeast(1)
        focusJob?.cancel()
        viewModelScope.launch {
            repository.logFocusSession(elapsedMin, s.mode, s.linkedBookId, s.linkedSkillId)
            _focusTimer.update { it.copy(running = false, remainingSeconds = it.totalSeconds) }
            notify("Logged ${elapsedMin}m ${s.mode.label.lowercase()}")
        }
    }

    // ── Breathing Timer ──
    fun setBreathingPattern(pattern: BreathingPattern) {
        breathingJob?.cancel()
        _breathingTimer.value = BreathingTimerState(
            running = false,
            pattern = pattern,
            phaseLabel = "Ready",
            phaseRemainingSec = pattern.inhaleSec,
            phaseProgress = 0f,
            completedCycles = 0
        )
    }

    fun toggleBreathingTimer() {
        val current = _breathingTimer.value
        if (current.running) {
            breathingJob?.cancel()
            _breathingTimer.update { it.copy(running = false, phaseLabel = "Paused") }
            return
        }
        val pattern = current.pattern
        val phases = buildList {
            add("Inhale" to pattern.inhaleSec)
            if (pattern.holdAfterInhaleSec > 0) add("Hold" to pattern.holdAfterInhaleSec)
            add("Exhale" to pattern.exhaleSec)
            if (pattern.holdAfterExhaleSec > 0) add("Hold" to pattern.holdAfterExhaleSec)
        }
        _breathingTimer.update { it.copy(running = true) }
        breathingJob = viewModelScope.launch {
            var phaseIndex = 0
            var elapsedInPhaseMs = 0L
            var cycles = _breathingTimer.value.completedCycles
            val tickMs = 100L
            while (true) {
                val (label, durationSec) = phases[phaseIndex]
                val durationMs = durationSec * 1000L
                val remainingSec = ((durationMs - elapsedInPhaseMs + 999L) / 1000L).toInt().coerceAtLeast(1)
                _breathingTimer.update {
                    it.copy(
                        running = true,
                        phaseLabel = label,
                        phaseRemainingSec = remainingSec,
                        phaseProgress = (elapsedInPhaseMs.toFloat() / durationMs).coerceIn(0f, 1f),
                        completedCycles = cycles
                    )
                }
                delay(tickMs)
                elapsedInPhaseMs += tickMs
                if (elapsedInPhaseMs >= durationMs) {
                    elapsedInPhaseMs = 0L
                    phaseIndex = (phaseIndex + 1) % phases.size
                    if (phaseIndex == 0) {
                        cycles++
                        if (cycles % 4 == 0) {
                            repository.logFocusSession(1, FocusMode.BREATHING)
                        }
                    }
                }
            }
        }
    }

    // ── Sanctuary Actions ──
    fun quickCapture(
        target: CaptureTarget,
        text: String,
        makeSacred: Boolean = false,
        reminderAtMillis: Long? = null,
        alarmSoundEnabled: Boolean = false,
        timerDurationMinutes: Int? = null
    ) {
        viewModelScope.launch {
            repository.quickCapture(
                target = target,
                text = text,
                makeSacred = makeSacred,
                reminderAtMillis = reminderAtMillis,
                alarmSoundEnabled = alarmSoundEnabled,
                timerDurationMinutes = timerDurationMinutes
            )
            val note = when {
                target == CaptureTarget.TASK && reminderAtMillis != null && alarmSoundEnabled -> "Task saved with alarm"
                target == CaptureTarget.TASK && reminderAtMillis != null -> "Task saved with reminder"
                else -> "Saved to ${target.label}"
            }
            notify(note)
        }
    }

    fun addSmartTask(
        title: String,
        notes: String,
        scheduledDate: LocalDate,
        reminderAtMillis: Long?,
        alarmSound: Boolean,
        isSacred: Boolean
    ) {
        viewModelScope.launch {
            repository.addSmartTask(
                title = title,
                notes = notes,
                scheduledEpochDay = scheduledDate.toEpochDay(),
                reminderAtMillis = reminderAtMillis,
                alarmSoundEnabled = alarmSound,
                makeSacred = isSacred
            )
            if (isSacred && scheduledDate == LocalDate.now()) {
                preferencesRepository.setMonkViewActive(true)
                notify("Sacred Task set · entering Monk View")
            } else {
                val whenLabel = com.example.domain.TaskSmartParser.formatDateChip(scheduledDate)
                notify(if (isSacred) "Sacred Task set for $whenLabel" else "Task saved for $whenLabel")
            }
        }
    }

    fun updateTaskSchedule(
        task: TaskEntity,
        reminderAtMillis: Long?,
        alarmSoundEnabled: Boolean,
        timerDurationMinutes: Int?
    ) {
        viewModelScope.launch {
            repository.updateTaskSchedule(task, reminderAtMillis, alarmSoundEnabled, timerDurationMinutes)
            val msg = when {
                reminderAtMillis != null && alarmSoundEnabled -> "Alarm set for task"
                reminderAtMillis != null -> "Reminder set for task"
                timerDurationMinutes != null -> "Task timer set (${timerDurationMinutes}m)"
                else -> "Schedule cleared"
            }
            notify(msg)
        }
    }

    fun toggleTask(task: TaskEntity) {
        viewModelScope.launch { repository.toggleTask(task) }
    }

    fun promoteToSacred(task: TaskEntity) {
        viewModelScope.launch {
            repository.setSacredTask(task)
            notify("Set as today's Sacred Task")
        }
    }

    fun dropTask(task: TaskEntity) {
        viewModelScope.launch {
            repository.dropTask(task)
            notify("Task intentionally dropped")
        }
    }

    fun deleteTask(id: Long) {
        viewModelScope.launch { repository.deleteTask(id) }
    }

    fun closeDay(takeaway: String, carryIds: Set<Long>, dropIds: Set<Long>) {
        viewModelScope.launch {
            repository.closeDay(LocalDate.now().toEpochDay(), takeaway, carryIds, dropIds)
            notify("Day closed with intention")
        }
    }

    // ── Discipline Actions ──
    fun addHabit(title: String, note: String, frequency: HabitFrequency, targetPerWeek: Int) {
        viewModelScope.launch {
            repository.addHabit(title, note, frequency, targetPerWeek)
            notify("Habit added")
        }
    }

    fun toggleHabitToday(habitId: Long) {
        viewModelScope.launch { repository.toggleHabitLog(habitId, LocalDate.now().toEpochDay()) }
    }

    fun deleteHabit(habitId: Long) {
        viewModelScope.launch { repository.deleteHabit(habitId) }
    }

    fun addImpulseTracker(title: String) {
        viewModelScope.launch {
            repository.addImpulseTracker(title)
            notify("Tracker added")
        }
    }

    fun deleteImpulseTracker(id: Long) {
        viewModelScope.launch { repository.deleteImpulseTracker(id) }
    }

    fun recordPauseAndReset(
        tracker: ImpulseTrackerEntity,
        trigger: ImpulseTrigger,
        resetAction: String,
        note: String
    ) {
        viewModelScope.launch {
            repository.logPauseAndReset(tracker, trigger, resetAction, note)
            notify("Reset recorded calmly. Begin again.")
        }
    }

    // ── Body Actions ──
    fun addWater(deltaMl: Int) {
        viewModelScope.launch {
            repository.addWater(deltaMl, uiState.value.prefs.waterGoalMl)
        }
    }

    fun addWorkout(minutes: Int, note: String) {
        viewModelScope.launch {
            repository.addWorkout(minutes, note, uiState.value.prefs.waterGoalMl)
            notify("Movement logged (+${minutes}m)")
        }
    }

    fun saveSleep(hours: Float, quality: Int) {
        viewModelScope.launch {
            repository.saveSleep(hours, quality, uiState.value.prefs.waterGoalMl)
            notify("Sleep recorded")
        }
    }

    fun addMeasurement(metric: String, value: Float, unit: String, note: String) {
        viewModelScope.launch {
            repository.addMeasurement(metric, value, unit, note)
            notify("Measurement logged")
        }
    }

    fun deleteMeasurement(id: Long) {
        viewModelScope.launch { repository.deleteMeasurement(id) }
    }

    // ── Mind Actions ──
    fun addBook(title: String, author: String, kind: LearningKind, targetHours: Int) {
        viewModelScope.launch {
            repository.addBook(title, author, kind, targetHours)
            notify("${kind.label} added")
        }
    }

    fun toggleBookCompleted(book: BookCourseEntity) {
        viewModelScope.launch { repository.toggleBookCompleted(book) }
    }

    fun deleteBook(id: Long) {
        viewModelScope.launch { repository.deleteBook(id) }
    }

    fun addSkill(name: String, targetHours: Int, notes: String) {
        viewModelScope.launch {
            repository.addSkill(name, targetHours, notes)
            notify("Skill added")
        }
    }

    fun logSkillMinutes(skill: SkillEntity, minutes: Int) {
        viewModelScope.launch {
            repository.logSkillMinutes(skill, minutes)
            repository.logFocusSession(minutes, FocusMode.FOCUS, linkedSkillId = skill.id)
            notify("+${minutes}m logged to ${skill.name}")
        }
    }

    fun deleteSkill(id: Long) {
        viewModelScope.launch { repository.deleteSkill(id) }
    }

    fun saveNote(existingId: Long?, title: String, content: String, tag: String) {
        viewModelScope.launch {
            repository.saveNote(existingId, title, content, tag)
            notify("Note saved")
        }
    }

    fun deleteNote(id: Long) {
        viewModelScope.launch { repository.deleteNote(id) }
    }

    // ── Path Actions ──
    fun addGoal(title: String, desc: String, horizon: GoalHorizon, linkedHabitId: Long?) {
        viewModelScope.launch {
            repository.addGoal(title, desc, horizon, linkedHabitId)
            notify("Goal created")
        }
    }

    fun updateGoalProgress(goal: GoalEntity, progress: Int) {
        viewModelScope.launch { repository.updateGoalProgress(goal, progress) }
    }

    fun deleteGoal(id: Long) {
        viewModelScope.launch { repository.deleteGoal(id) }
    }

    fun addWin(title: String, detail: String) {
        viewModelScope.launch {
            repository.addWin(title, detail)
            notify("Milestone recorded")
        }
    }

    fun deleteWin(id: Long) {
        viewModelScope.launch { repository.deleteWin(id) }
    }

    fun saveWeeklyAssessment(discipline: Int, body: Int, mind: Int, reflection: String, nextFocus: String) {
        viewModelScope.launch {
            val weekStart = uiState.value.weekStartEpochDay
            repository.saveWeeklyAssessment(weekStart, discipline, body, mind, reflection, nextFocus)
            notify("Weekly assessment saved")
        }
    }

    // ── Data Vault ──
    suspend fun exportVaultJson(): String = repository.exportVaultJson()

    fun importVaultJson(raw: String) {
        viewModelScope.launch {
            repository.importVaultJson(raw)
                .onSuccess { count -> notify("Vault restored ($count records)") }
                .onFailure { notify("Invalid backup JSON file") }
        }
    }

    fun resetToStarterData() {
        viewModelScope.launch {
            repository.resetToStarterData()
            notify("Starter data restored")
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            repository.clearAllData()
            notify("Vault cleared")
        }
    }

    fun showMessage(msg: String) {
        notify(msg)
    }

    override fun onCleared() {
        super.onCleared()
        focusJob?.cancel()
        breathingJob?.cancel()
    }

    class Factory(
        private val repository: MonkRepository,
        private val preferencesRepository: PreferencesRepository,
        private val onTimerFinishedNotify: (taskTitle: String?, minutes: Int) -> Unit = { _, _ -> }
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MonkViewModel(repository, preferencesRepository, onTimerFinishedNotify) as T
        }
    }
}
