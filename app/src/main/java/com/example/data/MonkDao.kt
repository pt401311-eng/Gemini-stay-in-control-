package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface MonkDao {
    // ── Tasks & Reflections ──
    @Query("SELECT * FROM tasks ORDER BY isSacred DESC, completed ASC, sortOrder ASC, id ASC")
    fun observeAllTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks")
    suspend fun getAllTasksOnce(): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE id = :id LIMIT 1")
    suspend fun getTaskById(id: Long): TaskEntity?

    @Query("SELECT * FROM tasks WHERE reminderAtMillis IS NOT NULL AND reminderAtMillis > :nowMillis AND completed = 0 AND dropped = 0")
    suspend fun getActiveReminderTasks(nowMillis: Long): List<TaskEntity>

    @Query("SELECT COUNT(*) FROM tasks")
    suspend fun countTasks(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: TaskEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTasks(tasks: List<TaskEntity>)

    @Update
    suspend fun updateTask(task: TaskEntity)

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun deleteTaskById(id: Long)

    @Query("UPDATE tasks SET isSacred = 0 WHERE scheduledEpochDay = :epochDay")
    suspend fun clearSacredForDay(epochDay: Long)

    @Query("UPDATE tasks SET isSacred = 1 WHERE id = :taskId")
    suspend fun markTaskSacred(taskId: Long)

    @Transaction
    suspend fun setSacredTask(taskId: Long, epochDay: Long) {
        clearSacredForDay(epochDay)
        markTaskSacred(taskId)
    }

    @Query("SELECT * FROM day_reflections ORDER BY epochDay DESC")
    fun observeReflections(): Flow<List<DayReflectionEntity>>

    @Query("SELECT * FROM day_reflections")
    suspend fun getAllReflectionsOnce(): List<DayReflectionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReflection(reflection: DayReflectionEntity)

    // ── Habits & Logs ──
    @Query("SELECT * FROM habits ORDER BY archived ASC, id ASC")
    fun observeAllHabits(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habits")
    suspend fun getAllHabitsOnce(): List<HabitEntity>

    @Query("SELECT COUNT(*) FROM habits")
    suspend fun countHabits(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHabit(habit: HabitEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHabits(habits: List<HabitEntity>): List<Long>

    @Update
    suspend fun updateHabit(habit: HabitEntity)

    @Query("DELETE FROM habits WHERE id = :id")
    suspend fun deleteHabitById(id: Long)

    @Query("SELECT * FROM habit_logs ORDER BY epochDay DESC")
    fun observeAllHabitLogs(): Flow<List<HabitLogEntity>>

    @Query("SELECT * FROM habit_logs")
    suspend fun getAllHabitLogsOnce(): List<HabitLogEntity>

    @Query("SELECT * FROM habit_logs WHERE habitId = :habitId AND epochDay = :epochDay LIMIT 1")
    suspend fun getHabitLog(habitId: Long, epochDay: Long): HabitLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHabitLog(log: HabitLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHabitLogs(logs: List<HabitLogEntity>)

    @Query("DELETE FROM habit_logs WHERE habitId = :habitId AND epochDay = :epochDay")
    suspend fun deleteHabitLog(habitId: Long, epochDay: Long)

    // ── Impulse Control ──
    @Query("SELECT * FROM impulse_trackers WHERE archived = 0 ORDER BY id ASC")
    fun observeImpulseTrackers(): Flow<List<ImpulseTrackerEntity>>

    @Query("SELECT * FROM impulse_trackers")
    suspend fun getAllImpulseTrackersOnce(): List<ImpulseTrackerEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertImpulseTracker(tracker: ImpulseTrackerEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertImpulseTrackers(trackers: List<ImpulseTrackerEntity>): List<Long>

    @Update
    suspend fun updateImpulseTracker(tracker: ImpulseTrackerEntity)

    @Query("DELETE FROM impulse_trackers WHERE id = :id")
    suspend fun deleteImpulseTrackerById(id: Long)

    @Query("SELECT * FROM impulse_resets ORDER BY occurredAtMillis DESC")
    fun observeImpulseResets(): Flow<List<ImpulseResetEntity>>

    @Query("SELECT * FROM impulse_resets")
    suspend fun getAllImpulseResetsOnce(): List<ImpulseResetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertImpulseReset(reset: ImpulseResetEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertImpulseResets(resets: List<ImpulseResetEntity>)

    // ── Body ──
    @Query("SELECT * FROM body_days ORDER BY epochDay DESC")
    fun observeBodyDays(): Flow<List<BodyDayEntity>>

    @Query("SELECT * FROM body_days")
    suspend fun getAllBodyDaysOnce(): List<BodyDayEntity>

    @Query("SELECT * FROM body_days WHERE epochDay = :epochDay LIMIT 1")
    suspend fun getBodyDay(epochDay: Long): BodyDayEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBodyDay(bodyDay: BodyDayEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBodyDays(days: List<BodyDayEntity>)

    @Query("SELECT * FROM body_measurements ORDER BY epochDay DESC, id DESC")
    fun observeMeasurements(): Flow<List<BodyMeasurementEntity>>

    @Query("SELECT * FROM body_measurements")
    suspend fun getAllMeasurementsOnce(): List<BodyMeasurementEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMeasurement(measurement: BodyMeasurementEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMeasurements(measurements: List<BodyMeasurementEntity>)

    @Query("DELETE FROM body_measurements WHERE id = :id")
    suspend fun deleteMeasurementById(id: Long)

    // ── Mind ──
    @Query("SELECT * FROM books_courses ORDER BY completed ASC, id DESC")
    fun observeBooks(): Flow<List<BookCourseEntity>>

    @Query("SELECT * FROM books_courses")
    suspend fun getAllBooksOnce(): List<BookCourseEntity>

    @Query("SELECT * FROM books_courses WHERE id = :id LIMIT 1")
    suspend fun getBookById(id: Long): BookCourseEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBook(book: BookCourseEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBooks(books: List<BookCourseEntity>): List<Long>

    @Update
    suspend fun updateBook(book: BookCourseEntity)

    @Query("DELETE FROM books_courses WHERE id = :id")
    suspend fun deleteBookById(id: Long)

    @Query("SELECT * FROM skills ORDER BY id ASC")
    fun observeSkills(): Flow<List<SkillEntity>>

    @Query("SELECT * FROM skills")
    suspend fun getAllSkillsOnce(): List<SkillEntity>

    @Query("SELECT * FROM skills WHERE id = :id LIMIT 1")
    suspend fun getSkillById(id: Long): SkillEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSkill(skill: SkillEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSkills(skills: List<SkillEntity>): List<Long>

    @Update
    suspend fun updateSkill(skill: SkillEntity)

    @Query("DELETE FROM skills WHERE id = :id")
    suspend fun deleteSkillById(id: Long)

    @Query("SELECT * FROM focus_sessions ORDER BY completedAtMillis DESC")
    fun observeFocusSessions(): Flow<List<FocusSessionEntity>>

    @Query("SELECT * FROM focus_sessions")
    suspend fun getAllFocusSessionsOnce(): List<FocusSessionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFocusSession(session: FocusSessionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFocusSessions(sessions: List<FocusSessionEntity>)

    @Query("SELECT * FROM notes ORDER BY updatedAtMillis DESC")
    fun observeNotes(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes")
    suspend fun getAllNotesOnce(): List<NoteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(note: NoteEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotes(notes: List<NoteEntity>)

    @Update
    suspend fun updateNote(note: NoteEntity)

    @Query("DELETE FROM notes WHERE id = :id")
    suspend fun deleteNoteById(id: Long)

    // ── Path ──
    @Query("SELECT * FROM goals ORDER BY completed ASC, id ASC")
    fun observeGoals(): Flow<List<GoalEntity>>

    @Query("SELECT * FROM goals")
    suspend fun getAllGoalsOnce(): List<GoalEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGoal(goal: GoalEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGoals(goals: List<GoalEntity>)

    @Update
    suspend fun updateGoal(goal: GoalEntity)

    @Query("DELETE FROM goals WHERE id = :id")
    suspend fun deleteGoalById(id: Long)

    @Query("SELECT * FROM wins ORDER BY epochDay DESC, id DESC")
    fun observeWins(): Flow<List<WinEntity>>

    @Query("SELECT * FROM wins")
    suspend fun getAllWinsOnce(): List<WinEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWin(win: WinEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWins(wins: List<WinEntity>)

    @Query("DELETE FROM wins WHERE id = :id")
    suspend fun deleteWinById(id: Long)

    @Query("SELECT * FROM weekly_assessments ORDER BY weekStartEpochDay DESC")
    fun observeAssessments(): Flow<List<WeeklyAssessmentEntity>>

    @Query("SELECT * FROM weekly_assessments")
    suspend fun getAllAssessmentsOnce(): List<WeeklyAssessmentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAssessment(assessment: WeeklyAssessmentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAssessments(assessments: List<WeeklyAssessmentEntity>)

    // ── Wipe helpers ──
    @Query("DELETE FROM tasks") suspend fun clearTasks()
    @Query("DELETE FROM day_reflections") suspend fun clearReflections()
    @Query("DELETE FROM habit_logs") suspend fun clearHabitLogs()
    @Query("DELETE FROM habits") suspend fun clearHabits()
    @Query("DELETE FROM impulse_resets") suspend fun clearImpulseResets()
    @Query("DELETE FROM impulse_trackers") suspend fun clearImpulseTrackers()
    @Query("DELETE FROM body_days") suspend fun clearBodyDays()
    @Query("DELETE FROM body_measurements") suspend fun clearMeasurements()
    @Query("DELETE FROM books_courses") suspend fun clearBooks()
    @Query("DELETE FROM skills") suspend fun clearSkills()
    @Query("DELETE FROM focus_sessions") suspend fun clearFocusSessions()
    @Query("DELETE FROM notes") suspend fun clearNotes()
    @Query("DELETE FROM goals") suspend fun clearGoals()
    @Query("DELETE FROM wins") suspend fun clearWins()
    @Query("DELETE FROM weekly_assessments") suspend fun clearAssessments()

    @Transaction
    suspend fun clearAllTablesData() {
        clearHabitLogs()
        clearImpulseResets()
        clearFocusSessions()
        clearTasks()
        clearReflections()
        clearHabits()
        clearImpulseTrackers()
        clearBodyDays()
        clearMeasurements()
        clearBooks()
        clearSkills()
        clearNotes()
        clearGoals()
        clearWins()
        clearAssessments()
    }
}
