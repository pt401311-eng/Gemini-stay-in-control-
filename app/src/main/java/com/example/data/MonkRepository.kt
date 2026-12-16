package com.example.data

import android.content.Context
import androidx.room.withTransaction
import com.example.alarm.TaskAlarmScheduler
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.LocalDate

class MonkRepository(
    private val context: Context,
    private val db: MonkDatabase,
    private val dao: MonkDao,
    private val prefs: PreferencesRepository
) {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    val tasks: Flow<List<TaskEntity>> = dao.observeAllTasks()
    val reflections: Flow<List<DayReflectionEntity>> = dao.observeReflections()
    val habits: Flow<List<HabitEntity>> = dao.observeAllHabits()
    val habitLogs: Flow<List<HabitLogEntity>> = dao.observeAllHabitLogs()
    val impulseTrackers: Flow<List<ImpulseTrackerEntity>> = dao.observeImpulseTrackers()
    val impulseResets: Flow<List<ImpulseResetEntity>> = dao.observeImpulseResets()
    val bodyDays: Flow<List<BodyDayEntity>> = dao.observeBodyDays()
    val measurements: Flow<List<BodyMeasurementEntity>> = dao.observeMeasurements()
    val books: Flow<List<BookCourseEntity>> = dao.observeBooks()
    val skills: Flow<List<SkillEntity>> = dao.observeSkills()
    val focusSessions: Flow<List<FocusSessionEntity>> = dao.observeFocusSessions()
    val notes: Flow<List<NoteEntity>> = dao.observeNotes()
    val goals: Flow<List<GoalEntity>> = dao.observeGoals()
    val wins: Flow<List<WinEntity>> = dao.observeWins()
    val assessments: Flow<List<WeeklyAssessmentEntity>> = dao.observeAssessments()

    suspend fun ensureSeeded() {
        val snapshot = prefs.getSnapshot()
        if (!snapshot.seededStarterData) {
            if (dao.countTasks() == 0 && dao.countHabits() == 0) {
                MonkSeedData.populate(dao)
            }
            prefs.markSeeded()
        }
    }

    suspend fun resetToStarterData() {
        dao.clearAllTablesData()
        MonkSeedData.populate(dao)
        prefs.markSeeded()
    }

    suspend fun clearAllData() {
        dao.clearAllTablesData()
        prefs.markSeeded()
    }

    // ── Quick Capture & Tasks ──
    suspend fun quickCapture(
        target: CaptureTarget,
        text: String,
        makeSacred: Boolean = false,
        reminderAtMillis: Long? = null,
        alarmSoundEnabled: Boolean = false,
        timerDurationMinutes: Int? = null
    ) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val today = LocalDate.now().toEpochDay()
        when (target) {
            CaptureTarget.TASK -> {
                if (makeSacred) dao.clearSacredForDay(today)
                val task = TaskEntity(
                    title = clean.take(120),
                    isSacred = makeSacred,
                    scheduledEpochDay = today,
                    reminderAtMillis = reminderAtMillis,
                    alarmSoundEnabled = alarmSoundEnabled,
                    timerDurationMinutes = timerDurationMinutes
                )
                val insertedId = dao.insertTask(task)
                if (reminderAtMillis != null) {
                    TaskAlarmScheduler.schedule(context, task.copy(id = insertedId))
                }
            }
            CaptureTarget.HABIT -> {
                dao.insertHabit(
                    HabitEntity(
                        title = clean.take(80),
                        frequency = HabitFrequency.DAILY.name,
                        createdAtEpochDay = today
                    )
                )
            }
            CaptureTarget.NOTE -> {
                dao.insertNote(
                    NoteEntity(
                        title = clean.take(60),
                        content = clean,
                        tag = "Captured",
                        updatedAtMillis = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    suspend fun addSmartTask(
        title: String,
        notes: String,
        scheduledEpochDay: Long,
        reminderAtMillis: Long?,
        alarmSoundEnabled: Boolean,
        timerDurationMinutes: Int? = null,
        makeSacred: Boolean = false
    ) {
        val cleanTitle = title.trim().take(120)
        if (cleanTitle.isEmpty()) return
        if (makeSacred) dao.clearSacredForDay(scheduledEpochDay)
        val task = TaskEntity(
            title = cleanTitle,
            notes = notes.trim().take(400),
            isSacred = makeSacred,
            scheduledEpochDay = scheduledEpochDay,
            reminderAtMillis = reminderAtMillis,
            alarmSoundEnabled = reminderAtMillis != null && alarmSoundEnabled,
            timerDurationMinutes = timerDurationMinutes?.coerceIn(1, 180)
        )
        val insertedId = dao.insertTask(task)
        if (reminderAtMillis != null && reminderAtMillis > System.currentTimeMillis()) {
            TaskAlarmScheduler.schedule(context, task.copy(id = insertedId))
        }
    }

    suspend fun updateTaskSchedule(
        task: TaskEntity,
        reminderAtMillis: Long?,
        alarmSoundEnabled: Boolean,
        timerDurationMinutes: Int?
    ) {
        val updated = task.copy(
            reminderAtMillis = reminderAtMillis,
            alarmSoundEnabled = if (reminderAtMillis != null) alarmSoundEnabled else false,
            timerDurationMinutes = timerDurationMinutes?.coerceIn(1, 180)
        )
        dao.updateTask(updated)
        if (updated.reminderAtMillis != null && !updated.completed && !updated.dropped) {
            TaskAlarmScheduler.schedule(context, updated)
        } else {
            TaskAlarmScheduler.cancel(context, updated.id)
        }
    }

    suspend fun toggleTask(task: TaskEntity) {
        val nowDone = !task.completed
        val updated = task.copy(
            completed = nowDone,
            completedAtMillis = if (nowDone) System.currentTimeMillis() else null
        )
        dao.updateTask(updated)
        if (nowDone) {
            TaskAlarmScheduler.cancel(context, task.id)
        } else if (updated.reminderAtMillis != null && updated.reminderAtMillis > System.currentTimeMillis()) {
            TaskAlarmScheduler.schedule(context, updated)
        }
    }

    suspend fun setSacredTask(task: TaskEntity) {
        dao.setSacredTask(task.id, task.scheduledEpochDay)
    }

    suspend fun dropTask(task: TaskEntity) {
        TaskAlarmScheduler.cancel(context, task.id)
        dao.updateTask(task.copy(dropped = true, isSacred = false))
    }

    suspend fun deleteTask(taskId: Long) {
        TaskAlarmScheduler.cancel(context, taskId)
        dao.deleteTaskById(taskId)
    }

    suspend fun closeDay(
        epochDay: Long,
        takeaway: String,
        carryIds: Set<Long>,
        dropIds: Set<Long>
    ) {
        val tomorrow = epochDay + 1
        val all = dao.getAllTasksOnce().filter { it.scheduledEpochDay == epochDay && !it.completed && !it.dropped }
        var carried = 0
        var dropped = 0
        all.forEach { task ->
            when {
                task.id in carryIds -> {
                    dao.updateTask(task.copy(scheduledEpochDay = tomorrow, isSacred = false))
                    carried++
                }
                task.id in dropIds -> {
                    dao.updateTask(task.copy(dropped = true, isSacred = false))
                    dropped++
                }
            }
        }
        dao.upsertReflection(
            DayReflectionEntity(
                epochDay = epochDay,
                takeaway = takeaway.trim().take(500),
                carriedCount = carried,
                droppedCount = dropped,
                closedAtMillis = System.currentTimeMillis()
            )
        )
    }

    // ── Discipline: Habits & Impulse Reset ──
    suspend fun addHabit(title: String, note: String, frequency: HabitFrequency, targetPerWeek: Int) {
        val clean = title.trim().take(80)
        if (clean.isEmpty()) return
        dao.insertHabit(
            HabitEntity(
                title = clean,
                note = note.trim().take(160),
                frequency = frequency.name,
                targetPerWeek = targetPerWeek.coerceIn(1, 7),
                createdAtEpochDay = LocalDate.now().toEpochDay()
            )
        )
    }

    suspend fun toggleHabitLog(habitId: Long, epochDay: Long) {
        val existing = dao.getHabitLog(habitId, epochDay)
        if (existing?.completed == true) {
            dao.deleteHabitLog(habitId, epochDay)
        } else {
            dao.upsertHabitLog(HabitLogEntity(habitId, epochDay, completed = true))
        }
        syncGoalsForHabit(habitId)
    }

    private suspend fun syncGoalsForHabit(habitId: Long) {
        val linkedGoals = dao.getAllGoalsOnce().filter { it.linkedHabitId == habitId }
        if (linkedGoals.isEmpty()) return
        val today = LocalDate.now().toEpochDay()
        val logs = dao.getAllHabitLogsOnce().filter { it.habitId == habitId && it.completed }
        linkedGoals.forEach { goal ->
            val targetDays = when (goal.horizon) {
                GoalHorizon.DAYS_30.name -> 30
                GoalHorizon.DAYS_90.name -> 90
                else -> 365
            }
            val start = goal.createdAtEpochDay.takeIf { it > 0L } ?: (today - 29L)
            val count = logs.count { it.epochDay >= start && it.epochDay <= today }
            val pct = ((count.toFloat() / targetDays.coerceAtLeast(1)) * 100f).toInt().coerceIn(0, 100)
            dao.updateGoal(goal.copy(progressPercent = pct, completed = pct >= 100))
        }
    }

    private suspend fun syncGoalsForLearning(label: String, loggedMinutes: Int, targetMinutes: Int) {
        if (targetMinutes <= 0 || label.isBlank()) return
        val key = label.trim().lowercase()
        val goals = dao.getAllGoalsOnce()
        val pct = ((loggedMinutes.toFloat() / targetMinutes) * 100f).toInt().coerceIn(0, 100)
        goals.forEach { goal ->
            val gTitle = goal.title.lowercase()
            if (gTitle.contains(key) || (key.length >= 4 && key.contains(gTitle.take(8)))) {
                dao.updateGoal(goal.copy(progressPercent = pct, completed = pct >= 100))
            }
        }
    }

    suspend fun deleteHabit(habitId: Long) = dao.deleteHabitById(habitId)

    suspend fun addImpulseTracker(title: String) {
        val clean = title.trim().take(80)
        if (clean.isEmpty()) return
        dao.insertImpulseTracker(
            ImpulseTrackerEntity(
                title = clean,
                cleanSinceMillis = System.currentTimeMillis(),
                longestStreakDays = 0
            )
        )
    }

    suspend fun deleteImpulseTracker(trackerId: Long) = dao.deleteImpulseTrackerById(trackerId)

    suspend fun logPauseAndReset(
        tracker: ImpulseTrackerEntity,
        trigger: ImpulseTrigger,
        resetAction: String,
        note: String
    ) {
        val now = System.currentTimeMillis()
        val elapsedDays = ((now - tracker.cleanSinceMillis).coerceAtLeast(0L) / 86_400_000L).toInt()
        val best = maxOf(tracker.longestStreakDays, elapsedDays)
        dao.insertImpulseReset(
            ImpulseResetEntity(
                trackerId = tracker.id,
                epochDay = LocalDate.now().toEpochDay(),
                occurredAtMillis = now,
                trigger = trigger.name,
                resetAction = resetAction.trim().take(160).ifEmpty { "Paused and breathed slowly" },
                note = note.trim().take(240)
            )
        )
        dao.updateImpulseTracker(
            tracker.copy(
                cleanSinceMillis = now,
                longestStreakDays = best
            )
        )
    }

    // ── Body ──
    suspend fun addWater(deltaMl: Int, defaultGoalMl: Int) {
        val today = LocalDate.now().toEpochDay()
        val existing = dao.getBodyDay(today) ?: BodyDayEntity(epochDay = today, waterGoalMl = defaultGoalMl)
        dao.upsertBodyDay(existing.copy(waterMl = (existing.waterMl + deltaMl).coerceIn(0, 10_000)))
    }

    suspend fun addWorkout(minutes: Int, note: String, defaultGoalMl: Int) {
        val today = LocalDate.now().toEpochDay()
        val existing = dao.getBodyDay(today) ?: BodyDayEntity(epochDay = today, waterGoalMl = defaultGoalMl)
        val nextMin = (existing.workoutMinutes + minutes).coerceIn(0, 600)
        dao.upsertBodyDay(
            existing.copy(
                workoutMinutes = nextMin,
                workoutNote = note.trim().take(120).ifEmpty { existing.workoutNote }
            )
        )
    }

    suspend fun saveSleep(hours: Float, quality: Int, defaultGoalMl: Int) {
        val today = LocalDate.now().toEpochDay()
        val existing = dao.getBodyDay(today) ?: BodyDayEntity(epochDay = today, waterGoalMl = defaultGoalMl)
        dao.upsertBodyDay(
            existing.copy(
                sleepHours = hours.coerceIn(0f, 16f),
                sleepQuality = quality.coerceIn(0, 5)
            )
        )
    }

    suspend fun addMeasurement(metric: String, value: Float, unit: String, note: String) {
        val cleanMetric = metric.trim().take(40)
        if (cleanMetric.isEmpty() || value <= 0f) return
        dao.insertMeasurement(
            BodyMeasurementEntity(
                epochDay = LocalDate.now().toEpochDay(),
                metric = cleanMetric,
                value = value,
                unit = unit.trim().take(12).ifEmpty { "kg" },
                note = note.trim().take(120)
            )
        )
    }

    suspend fun deleteMeasurement(id: Long) = dao.deleteMeasurementById(id)

    // ── Mind ──
    suspend fun logFocusSession(
        durationMinutes: Int,
        mode: FocusMode,
        linkedBookId: Long? = null,
        linkedSkillId: Long? = null
    ) {
        val safeMin = durationMinutes.coerceAtLeast(1)
        dao.insertFocusSession(
            FocusSessionEntity(
                epochDay = LocalDate.now().toEpochDay(),
                durationMinutes = safeMin,
                mode = mode.name,
                linkedBookId = linkedBookId,
                linkedSkillId = linkedSkillId
            )
        )
        if (linkedBookId != null) {
            dao.getBookById(linkedBookId)?.let { book ->
                val updated = book.loggedMinutes + safeMin
                dao.updateBook(
                    book.copy(
                        loggedMinutes = updated,
                        completed = updated >= book.targetMinutes
                    )
                )
                syncGoalsForLearning(book.title, updated, book.targetMinutes)
            }
        }
        if (linkedSkillId != null) {
            dao.getSkillById(linkedSkillId)?.let { skill ->
                val updated = skill.loggedMinutes + safeMin
                dao.updateSkill(skill.copy(loggedMinutes = updated))
                syncGoalsForLearning(skill.name, updated, skill.targetMinutes)
            }
        }
    }

    suspend fun addBook(title: String, author: String, kind: LearningKind, targetHours: Int) {
        val clean = title.trim().take(100)
        if (clean.isEmpty()) return
        dao.insertBook(
            BookCourseEntity(
                title = clean,
                authorOrSource = author.trim().take(80),
                kind = kind.name,
                targetMinutes = (targetHours.coerceIn(1, 200) * 60)
            )
        )
    }

    suspend fun toggleBookCompleted(book: BookCourseEntity) {
        dao.updateBook(book.copy(completed = !book.completed))
    }

    suspend fun deleteBook(id: Long) = dao.deleteBookById(id)

    suspend fun addSkill(name: String, targetHours: Int, notes: String) {
        val clean = name.trim().take(80)
        if (clean.isEmpty()) return
        dao.insertSkill(
            SkillEntity(
                name = clean,
                targetMinutes = (targetHours.coerceIn(1, 1000) * 60),
                notes = notes.trim().take(160)
            )
        )
    }

    suspend fun logSkillMinutes(skill: SkillEntity, minutes: Int) {
        val updated = (skill.loggedMinutes + minutes).coerceAtLeast(0)
        dao.updateSkill(skill.copy(loggedMinutes = updated))
        syncGoalsForLearning(skill.name, updated, skill.targetMinutes)
    }

    suspend fun deleteSkill(id: Long) = dao.deleteSkillById(id)

    suspend fun saveNote(existingId: Long?, title: String, content: String, tag: String) {
        val cleanTitle = title.trim().take(80).ifEmpty { content.trim().take(36).ifEmpty { "Untitled" } }
        val cleanContent = content.trim().take(4000)
        if (existingId == null || existingId == 0L) {
            dao.insertNote(
                NoteEntity(
                    title = cleanTitle,
                    content = cleanContent,
                    tag = tag.trim().take(24).ifEmpty { "General" },
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
        } else {
            dao.updateNote(
                NoteEntity(
                    id = existingId,
                    title = cleanTitle,
                    content = cleanContent,
                    tag = tag.trim().take(24).ifEmpty { "General" },
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun deleteNote(id: Long) = dao.deleteNoteById(id)

    // ── Path ──
    suspend fun addGoal(title: String, desc: String, horizon: GoalHorizon, linkedHabitId: Long?) {
        val clean = title.trim().take(100)
        if (clean.isEmpty()) return
        dao.insertGoal(
            GoalEntity(
                title = clean,
                description = desc.trim().take(240),
                horizon = horizon.name,
                linkedHabitId = linkedHabitId,
                createdAtEpochDay = LocalDate.now().toEpochDay()
            )
        )
    }

    suspend fun updateGoalProgress(goal: GoalEntity, progress: Int) {
        val clamped = progress.coerceIn(0, 100)
        dao.updateGoal(goal.copy(progressPercent = clamped, completed = clamped >= 100))
    }

    suspend fun deleteGoal(id: Long) = dao.deleteGoalById(id)

    suspend fun addWin(title: String, detail: String) {
        val clean = title.trim().take(120)
        if (clean.isEmpty()) return
        dao.insertWin(
            WinEntity(
                title = clean,
                detail = detail.trim().take(240),
                epochDay = LocalDate.now().toEpochDay()
            )
        )
    }

    suspend fun deleteWin(id: Long) = dao.deleteWinById(id)

    suspend fun saveWeeklyAssessment(
        weekStartEpochDay: Long,
        discipline: Int,
        body: Int,
        mind: Int,
        reflection: String,
        nextFocus: String
    ) {
        dao.upsertAssessment(
            WeeklyAssessmentEntity(
                weekStartEpochDay = weekStartEpochDay,
                disciplineScore = discipline.coerceIn(1, 10),
                bodyScore = body.coerceIn(1, 10),
                mindScore = mind.coerceIn(1, 10),
                reflection = reflection.trim().take(600),
                nextWeekFocus = nextFocus.trim().take(300)
            )
        )
    }

    // ── JSON Data Vault Export / Import ──
    suspend fun exportVaultJson(): String {
        val payload = MonkBackupPayload(
            tasks = dao.getAllTasksOnce().map {
                BackupTask(
                    id = it.id,
                    title = it.title,
                    notes = it.notes,
                    isSacred = it.isSacred,
                    completed = it.completed,
                    dropped = it.dropped,
                    scheduledEpochDay = it.scheduledEpochDay,
                    completedAtMillis = it.completedAtMillis,
                    sortOrder = it.sortOrder,
                    reminderAtMillis = it.reminderAtMillis,
                    alarmSoundEnabled = it.alarmSoundEnabled,
                    timerDurationMinutes = it.timerDurationMinutes
                )
            },
            reflections = dao.getAllReflectionsOnce().map {
                BackupReflection(it.epochDay, it.takeaway, it.carriedCount, it.droppedCount, it.closedAtMillis)
            },
            habits = dao.getAllHabitsOnce().map {
                BackupHabit(it.id, it.title, it.note, it.frequency, it.targetPerWeek, it.scheduledDaysMask, it.archived, it.createdAtEpochDay)
            },
            habitLogs = dao.getAllHabitLogsOnce().map {
                BackupHabitLog(it.habitId, it.epochDay, it.completed, it.updatedAtMillis)
            },
            impulseTrackers = dao.getAllImpulseTrackersOnce().map {
                BackupImpulseTracker(it.id, it.title, it.cleanSinceMillis, it.longestStreakDays, it.archived)
            },
            impulseResets = dao.getAllImpulseResetsOnce().map {
                BackupImpulseReset(it.id, it.trackerId, it.epochDay, it.occurredAtMillis, it.trigger, it.resetAction, it.note)
            },
            bodyDays = dao.getAllBodyDaysOnce().map {
                BackupBodyDay(it.epochDay, it.waterMl, it.waterGoalMl, it.workoutMinutes, it.workoutNote, it.sleepHours, it.sleepQuality)
            },
            measurements = dao.getAllMeasurementsOnce().map {
                BackupMeasurement(it.id, it.epochDay, it.metric, it.value, it.unit, it.note)
            },
            books = dao.getAllBooksOnce().map {
                BackupBookCourse(it.id, it.title, it.authorOrSource, it.kind, it.loggedMinutes, it.targetMinutes, it.completed, it.notes)
            },
            skills = dao.getAllSkillsOnce().map {
                BackupSkill(it.id, it.name, it.loggedMinutes, it.targetMinutes, it.notes)
            },
            focusSessions = dao.getAllFocusSessionsOnce().map {
                BackupFocusSession(it.id, it.epochDay, it.durationMinutes, it.mode, it.linkedBookId, it.linkedSkillId, it.completedAtMillis)
            },
            notes = dao.getAllNotesOnce().map {
                BackupNote(it.id, it.title, it.content, it.tag, it.updatedAtMillis)
            },
            goals = dao.getAllGoalsOnce().map {
                BackupGoal(it.id, it.title, it.description, it.horizon, it.linkedHabitId, it.progressPercent, it.completed, it.createdAtEpochDay)
            },
            wins = dao.getAllWinsOnce().map {
                BackupWin(it.id, it.title, it.detail, it.epochDay)
            },
            assessments = dao.getAllAssessmentsOnce().map {
                BackupWeeklyAssessment(it.weekStartEpochDay, it.disciplineScore, it.bodyScore, it.mindScore, it.reflection, it.nextWeekFocus, it.savedAtMillis)
            }
        )
        return json.encodeToString(payload)
    }

    suspend fun importVaultJson(rawJson: String): Result<Int> = runCatching {
        val payload = json.decodeFromString<MonkBackupPayload>(rawJson)
        db.withTransaction {
            dao.clearAllTablesData()

            val restoredTasks = payload.tasks.map {
                TaskEntity(
                    id = it.id,
                    title = it.title,
                    notes = it.notes,
                    isSacred = it.isSacred,
                    completed = it.completed,
                    dropped = it.dropped,
                    scheduledEpochDay = it.scheduledEpochDay,
                    completedAtMillis = it.completedAtMillis,
                    sortOrder = it.sortOrder,
                    reminderAtMillis = it.reminderAtMillis,
                    alarmSoundEnabled = it.alarmSoundEnabled,
                    timerDurationMinutes = it.timerDurationMinutes
                )
            }
            dao.insertTasks(restoredTasks)
            payload.reflections.forEach {
                dao.upsertReflection(DayReflectionEntity(it.epochDay, it.takeaway, it.carriedCount, it.droppedCount, it.closedAtMillis))
            }
            dao.insertHabits(payload.habits.map {
                HabitEntity(it.id, it.title, it.note, it.frequency, it.targetPerWeek, it.scheduledDaysMask, it.archived, it.createdAtEpochDay)
            })
            dao.insertHabitLogs(payload.habitLogs.map {
                HabitLogEntity(it.habitId, it.epochDay, it.completed, it.updatedAtMillis)
            })
            dao.insertImpulseTrackers(payload.impulseTrackers.map {
                ImpulseTrackerEntity(it.id, it.title, it.cleanSinceMillis, it.longestStreakDays, it.archived)
            })
            dao.insertImpulseResets(payload.impulseResets.map {
                ImpulseResetEntity(it.id, it.trackerId, it.epochDay, it.occurredAtMillis, it.trigger, it.resetAction, it.note)
            })
            dao.insertBodyDays(payload.bodyDays.map {
                BodyDayEntity(it.epochDay, it.waterMl, it.waterGoalMl, it.workoutMinutes, it.workoutNote, it.sleepHours, it.sleepQuality)
            })
            dao.insertMeasurements(payload.measurements.map {
                BodyMeasurementEntity(it.id, it.epochDay, it.metric, it.value, it.unit, it.note)
            })
            dao.insertBooks(payload.books.map {
                BookCourseEntity(it.id, it.title, it.authorOrSource, it.kind, it.loggedMinutes, it.targetMinutes, it.completed, it.notes)
            })
            dao.insertSkills(payload.skills.map {
                SkillEntity(it.id, it.name, it.loggedMinutes, it.targetMinutes, it.notes)
            })
            dao.insertFocusSessions(payload.focusSessions.map {
                FocusSessionEntity(it.id, it.epochDay, it.durationMinutes, it.mode, it.linkedBookId, it.linkedSkillId, it.completedAtMillis)
            })
            dao.insertNotes(payload.notes.map {
                NoteEntity(it.id, it.title, it.content, it.tag, it.updatedAtMillis)
            })
            dao.insertGoals(payload.goals.map {
                GoalEntity(it.id, it.title, it.description, it.horizon, it.linkedHabitId, it.progressPercent, it.completed, it.createdAtEpochDay)
            })
            dao.insertWins(payload.wins.map {
                WinEntity(it.id, it.title, it.detail, it.epochDay)
            })
            dao.insertAssessments(payload.assessments.map {
                WeeklyAssessmentEntity(it.weekStartEpochDay, it.disciplineScore, it.bodyScore, it.mindScore, it.reflection, it.nextWeekFocus, it.savedAtMillis)
            })
        }
        payload.tasks.size + payload.habits.size + payload.notes.size + payload.goals.size
    }
}
