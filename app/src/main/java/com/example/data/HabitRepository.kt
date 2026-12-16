package com.example.data

import com.example.domain.HabitTemplate
import com.example.domain.StarterTemplates
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.LocalDate

class HabitRepository(
    private val dao: HabitDao,
    private val prefs: PreferencesRepository
) {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    val allHabits: Flow<List<HabitEntity>> = dao.observeAllHabits()
    val allLogs: Flow<List<HabitLogEntity>> = dao.observeAllLogs()

    fun observeHabit(habitId: Long): Flow<HabitEntity?> = dao.observeHabitById(habitId)
    fun observeLogsForHabit(habitId: Long): Flow<List<HabitLogEntity>> = dao.observeLogsForHabit(habitId)

    suspend fun ensureStarterHabitsIfNeeded() {
        val snapshot = prefs.getSnapshot()
        if (!snapshot.seededStarterHabits) {
            if (dao.countHabits() == 0) {
                val today = LocalDate.now().toEpochDay()
                val starter = StarterTemplates.all.take(5).mapIndexed { index, tpl ->
                    HabitEntity(
                        title = tpl.title,
                        note = tpl.note,
                        category = tpl.category.name,
                        timeOfDay = tpl.timeOfDay.name,
                        goalType = tpl.goalType.name,
                        targetCount = tpl.targetCount,
                        unit = tpl.unit,
                        iconKey = tpl.iconKey.name,
                        scheduledDaysMask = HabitEntity.ALL_DAYS_MASK,
                        sortOrder = index,
                        archived = false,
                        createdAtEpochDay = today
                    )
                }
                dao.insertHabits(starter)
            }
            prefs.markStarterSeeded()
        }
    }

    suspend fun createHabit(
        title: String,
        note: String,
        category: HabitCategory,
        timeOfDay: TimeOfDaySlot,
        goalType: HabitGoalType,
        targetCount: Int,
        unit: String,
        iconKey: HabitIconKey,
        scheduledDays: Set<Int>
    ): Long {
        val cleanTitle = title.trim().take(60)
        require(cleanTitle.isNotEmpty()) { "Habit title cannot be empty" }
        val normalizedTarget = if (goalType == HabitGoalType.COUNT) targetCount.coerceIn(1, 999) else 1
        val nextOrder = dao.countHabits()
        val entity = HabitEntity(
            title = cleanTitle,
            note = note.trim().take(160),
            category = category.name,
            timeOfDay = timeOfDay.name,
            goalType = goalType.name,
            targetCount = normalizedTarget,
            unit = if (goalType == HabitGoalType.COUNT) unit.trim().take(20) else "",
            iconKey = iconKey.name,
            scheduledDaysMask = HabitEntity.maskForDays(scheduledDays),
            sortOrder = nextOrder,
            archived = false,
            createdAtEpochDay = LocalDate.now().toEpochDay()
        )
        return dao.insertHabit(entity)
    }

    suspend fun createFromTemplate(template: HabitTemplate): Long {
        return createHabit(
            title = template.title,
            note = template.note,
            category = template.category,
            timeOfDay = template.timeOfDay,
            goalType = template.goalType,
            targetCount = template.targetCount,
            unit = template.unit,
            iconKey = template.iconKey,
            scheduledDays = (1..7).toSet()
        )
    }

    suspend fun updateHabit(
        existing: HabitEntity,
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
        val cleanTitle = title.trim().take(60)
        require(cleanTitle.isNotEmpty()) { "Habit title cannot be empty" }
        val normalizedTarget = if (goalType == HabitGoalType.COUNT) targetCount.coerceIn(1, 999) else 1
        dao.updateHabit(
            existing.copy(
                title = cleanTitle,
                note = note.trim().take(160),
                category = category.name,
                timeOfDay = timeOfDay.name,
                goalType = goalType.name,
                targetCount = normalizedTarget,
                unit = if (goalType == HabitGoalType.COUNT) unit.trim().take(20) else "",
                iconKey = iconKey.name,
                scheduledDaysMask = HabitEntity.maskForDays(scheduledDays)
            )
        )
    }

    suspend fun setArchived(habitId: Long, archived: Boolean) {
        dao.setArchived(habitId, archived)
    }

    suspend fun deleteHabit(habitId: Long) {
        dao.deleteHabitById(habitId)
    }

    /**
     * Toggles completion for a habit on [date] and returns the previous log (or null) for Undo support.
     */
    suspend fun toggleHabitCompletion(habit: HabitEntity, date: LocalDate): HabitLogEntity? {
        val epochDay = date.toEpochDay()
        val previous = dao.getLog(habit.id, epochDay)
        val currentlyCompleted = previous?.completed == true
        if (currentlyCompleted) {
            dao.deleteLog(habit.id, epochDay)
        } else {
            val target = habit.targetCount.coerceAtLeast(1)
            dao.upsertLog(
                HabitLogEntity(
                    habitId = habit.id,
                    epochDay = epochDay,
                    progress = target,
                    completed = true,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
        }
        return previous
    }

    /**
     * Steps progress by [delta] for measurable habits and returns previous log for Undo.
     */
    suspend fun stepHabitProgress(habit: HabitEntity, date: LocalDate, delta: Int): HabitLogEntity? {
        val epochDay = date.toEpochDay()
        val previous = dao.getLog(habit.id, epochDay)
        val current = previous?.progress ?: 0
        val target = habit.targetCount.coerceAtLeast(1)
        val next = (current + delta).coerceIn(0, target * 2)
        if (next == 0) {
            dao.deleteLog(habit.id, epochDay)
        } else {
            dao.upsertLog(
                HabitLogEntity(
                    habitId = habit.id,
                    epochDay = epochDay,
                    progress = next,
                    completed = next >= target,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
        }
        return previous
    }

    suspend fun restoreLog(habitId: Long, epochDay: Long, previous: HabitLogEntity?) {
        if (previous == null) {
            dao.deleteLog(habitId, epochDay)
        } else {
            dao.upsertLog(previous)
        }
    }

    suspend fun exportBackupJson(): String {
        val habits = dao.getAllHabitsOnce().map {
            BackupHabit(
                id = it.id,
                title = it.title,
                note = it.note,
                category = it.category,
                timeOfDay = it.timeOfDay,
                goalType = it.goalType,
                targetCount = it.targetCount,
                unit = it.unit,
                iconKey = it.iconKey,
                scheduledDaysMask = it.scheduledDaysMask,
                sortOrder = it.sortOrder,
                archived = it.archived,
                createdAtEpochDay = it.createdAtEpochDay
            )
        }
        val logs = dao.getAllLogsOnce().map {
            BackupLog(
                habitId = it.habitId,
                epochDay = it.epochDay,
                progress = it.progress,
                completed = it.completed,
                updatedAtMillis = it.updatedAtMillis
            )
        }
        return json.encodeToString(BackupPayload(habits = habits, logs = logs))
    }

    suspend fun importBackupJson(rawJson: String): Result<Int> {
        return runCatching {
            val payload = json.decodeFromString<BackupPayload>(rawJson)
            val habits = payload.habits.map {
                HabitEntity(
                    id = it.id,
                    title = it.title.trim().take(60).ifEmpty { "Habit" },
                    note = it.note.trim().take(160),
                    category = it.category,
                    timeOfDay = it.timeOfDay,
                    goalType = it.goalType,
                    targetCount = it.targetCount.coerceIn(1, 999),
                    unit = it.unit.take(20),
                    iconKey = it.iconKey,
                    scheduledDaysMask = if (it.scheduledDaysMask == 0) HabitEntity.ALL_DAYS_MASK else it.scheduledDaysMask,
                    sortOrder = it.sortOrder,
                    archived = it.archived,
                    createdAtEpochDay = it.createdAtEpochDay
                )
            }
            val logs = payload.logs.map {
                HabitLogEntity(
                    habitId = it.habitId,
                    epochDay = it.epochDay,
                    progress = it.progress.coerceAtLeast(0),
                    completed = it.completed,
                    updatedAtMillis = it.updatedAtMillis
                )
            }
            dao.replaceAllData(habits, logs)
            habits.size
        }
    }

    suspend fun clearAllAndReseedStarter() {
        dao.clearAllLogs()
        dao.clearAllHabits()
        val today = LocalDate.now().toEpochDay()
        val starter = StarterTemplates.all.take(5).mapIndexed { index, tpl ->
            HabitEntity(
                title = tpl.title,
                note = tpl.note,
                category = tpl.category.name,
                timeOfDay = tpl.timeOfDay.name,
                goalType = tpl.goalType.name,
                targetCount = tpl.targetCount,
                unit = tpl.unit,
                iconKey = tpl.iconKey.name,
                scheduledDaysMask = HabitEntity.ALL_DAYS_MASK,
                sortOrder = index,
                archived = false,
                createdAtEpochDay = today
            )
        }
        dao.insertHabits(starter)
    }

    suspend fun clearAllData() {
        dao.clearAllLogs()
        dao.clearAllHabits()
    }
}
