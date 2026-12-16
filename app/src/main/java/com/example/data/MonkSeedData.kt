package com.example.data

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

object MonkSeedData {
    suspend fun populate(dao: MonkDao) {
        val today = LocalDate.now()
        val todayEpoch = today.toEpochDay()
        val now = System.currentTimeMillis()
        val dayMs = 86_400_000L

        // 1. Sanctuary Tasks
        dao.insertTasks(
            listOf(
                TaskEntity(
                    title = "Complete 90 minutes of uninterrupted deep work",
                    notes = "Phone in another room. Single tab open.",
                    isSacred = true,
                    completed = false,
                    scheduledEpochDay = todayEpoch,
                    sortOrder = 0
                ),
                TaskEntity(
                    title = "Take a 30-minute walk without headphones",
                    notes = "Notice breathing and surroundings.",
                    scheduledEpochDay = todayEpoch,
                    sortOrder = 1
                ),
                TaskEntity(
                    title = "Write 1 page of evening reflection",
                    notes = "Record one lesson and tomorrow's sacred task.",
                    scheduledEpochDay = todayEpoch,
                    sortOrder = 2
                ),
                TaskEntity(
                    title = "Organize workspace before sleep",
                    notes = "Clear desk for tomorrow morning.",
                    completed = true,
                    scheduledEpochDay = todayEpoch,
                    completedAtMillis = now - 3_600_000L,
                    sortOrder = 3
                )
            )
        )

        // 2. Discipline Habits + 6-day calm streak history
        val habitIds = dao.insertHabits(
            listOf(
                HabitEntity(
                    title = "Morning stillness (10 min)",
                    note = "Sit quietly before touching a screen",
                    frequency = HabitFrequency.DAILY.name,
                    createdAtEpochDay = todayEpoch - 21
                ),
                HabitEntity(
                    title = "Read 20 pages",
                    note = "Deliberate non-fiction study",
                    frequency = HabitFrequency.DAILY.name,
                    createdAtEpochDay = todayEpoch - 21
                ),
                HabitEntity(
                    title = "No phone in first hour",
                    note = "Protect morning attention",
                    frequency = HabitFrequency.DAILY.name,
                    createdAtEpochDay = todayEpoch - 14
                ),
                HabitEntity(
                    title = "Strength or mobility session",
                    note = "4 sessions minimum each week",
                    frequency = HabitFrequency.WEEKLY.name,
                    targetPerWeek = 4,
                    createdAtEpochDay = todayEpoch - 21
                ),
                HabitEntity(
                    title = "Digital sunset at 10 PM",
                    note = "Screens off to protect sleep",
                    frequency = HabitFrequency.DAILY.name,
                    createdAtEpochDay = todayEpoch - 14
                )
            )
        )

        val logs = mutableListOf<HabitLogEntity>()
        habitIds.forEachIndexed { idx, hId ->
            val streakLen = when (idx) {
                0 -> 6
                1 -> 4
                2 -> 5
                3 -> 3
                else -> 2
            }
            for (d in 1..streakLen) {
                logs += HabitLogEntity(
                    habitId = hId,
                    epochDay = todayEpoch - d,
                    completed = true,
                    updatedAtMillis = now - d * dayMs
                )
            }
        }
        // Mark morning stillness completed today so score starts realistic
        if (habitIds.isNotEmpty()) {
            logs += HabitLogEntity(
                habitId = habitIds[0],
                epochDay = todayEpoch,
                completed = true,
                updatedAtMillis = now
            )
        }
        dao.insertHabitLogs(logs)

        // Impulse Control Trackers
        val trackerIds = dao.insertImpulseTrackers(
            listOf(
                ImpulseTrackerEntity(
                    title = "Mindless scrolling",
                    cleanSinceMillis = now - 11 * dayMs,
                    longestStreakDays = 18
                ),
                ImpulseTrackerEntity(
                    title = "Late-night snacking",
                    cleanSinceMillis = now - 7 * dayMs,
                    longestStreakDays = 14
                )
            )
        )
        if (trackerIds.isNotEmpty()) {
            dao.insertImpulseReset(
                ImpulseResetEntity(
                    trackerId = trackerIds[0],
                    epochDay = todayEpoch - 11,
                    occurredAtMillis = now - 11 * dayMs,
                    trigger = ImpulseTrigger.BOREDOM.name,
                    resetAction = "Closed apps and took a 10-minute walk",
                    note = "Afternoon energy dip triggered habit loop."
                )
            )
        }

        // 3. Body logs + Measurements
        dao.insertBodyDays(
            listOf(
                BodyDayEntity(
                    epochDay = todayEpoch,
                    waterMl = 1250,
                    waterGoalMl = 2500,
                    workoutMinutes = 25,
                    workoutNote = "Morning brisk walk",
                    sleepHours = 7.5f,
                    sleepQuality = 4
                ),
                BodyDayEntity(
                    epochDay = todayEpoch - 1,
                    waterMl = 2250,
                    waterGoalMl = 2500,
                    workoutMinutes = 40,
                    workoutNote = "Strength circuit",
                    sleepHours = 7.0f,
                    sleepQuality = 4
                ),
                BodyDayEntity(
                    epochDay = todayEpoch - 2,
                    waterMl = 2500,
                    waterGoalMl = 2500,
                    workoutMinutes = 30,
                    workoutNote = "Mobility flow",
                    sleepHours = 8.0f,
                    sleepQuality = 5
                )
            )
        )
        dao.insertMeasurements(
            listOf(
                BodyMeasurementEntity(
                    epochDay = todayEpoch - 14,
                    metric = "Weight",
                    value = 74.2f,
                    unit = "kg",
                    note = "Morning fasted"
                ),
                BodyMeasurementEntity(
                    epochDay = todayEpoch - 7,
                    metric = "Weight",
                    value = 73.7f,
                    unit = "kg",
                    note = "Steady week"
                ),
                BodyMeasurementEntity(
                    epochDay = todayEpoch,
                    metric = "Resting HR",
                    value = 58f,
                    unit = "bpm",
                    note = "Calm baseline"
                )
            )
        )

        // 4. Mind: Books, Skills, Focus Sessions, Notes
        val bookIds = dao.insertBooks(
            listOf(
                BookCourseEntity(
                    title = "Meditations",
                    authorOrSource = "Marcus Aurelius",
                    kind = LearningKind.BOOK.name,
                    loggedMinutes = 140,
                    targetMinutes = 360,
                    notes = "Focus on Book IV: inner citadel."
                ),
                BookCourseEntity(
                    title = "Deep Work",
                    authorOrSource = "Cal Newport",
                    kind = LearningKind.BOOK.name,
                    loggedMinutes = 210,
                    targetMinutes = 300,
                    notes = "Implement shutdown ritual daily."
                )
            )
        )
        val skillIds = dao.insertSkills(
            listOf(
                SkillEntity(
                    name = "Focused Writing",
                    loggedMinutes = 420,
                    targetMinutes = 1200,
                    notes = "Clarity through daily distillation"
                ),
                SkillEntity(
                    name = "Breathwork & Stillness",
                    loggedMinutes = 260,
                    targetMinutes = 600,
                    notes = "Box breathing and posture"
                ),
                SkillEntity(
                    name = "Systems Thinking",
                    loggedMinutes = 180,
                    targetMinutes = 900,
                    notes = "Simplify routines before scaling"
                )
            )
        )
        dao.insertFocusSessions(
            listOf(
                FocusSessionEntity(
                    epochDay = todayEpoch,
                    durationMinutes = 25,
                    mode = FocusMode.FOCUS.name,
                    linkedSkillId = skillIds.firstOrNull(),
                    completedAtMillis = now - 7_200_000L
                ),
                FocusSessionEntity(
                    epochDay = todayEpoch - 1,
                    durationMinutes = 45,
                    mode = FocusMode.READING.name,
                    linkedBookId = bookIds.firstOrNull(),
                    completedAtMillis = now - dayMs
                )
            )
        )
        dao.insertNotes(
            listOf(
                NoteEntity(
                    title = "Rule of One",
                    content = "Finish one sacred task before checking messages or optimizing secondary lists.",
                    tag = "Principles",
                    updatedAtMillis = now - 3_600_000L
                ),
                NoteEntity(
                    title = "Pause Protocol",
                    content = "When an urge rises: exhale slowly for 8 seconds, name the trigger calmly, choose a deliberate reset.",
                    tag = "Discipline",
                    updatedAtMillis = now - dayMs
                )
            )
        )

        // 5. Path: Goals, Wins, Weekly Self-Assessment
        dao.insertGoals(
            listOf(
                GoalEntity(
                    title = "Establish an unbreakable morning hour",
                    description = "Stillness, water, and zero phone for 30 consecutive mornings.",
                    horizon = GoalHorizon.DAYS_30.name,
                    linkedHabitId = habitIds.firstOrNull(),
                    progressPercent = 45,
                    createdAtEpochDay = todayEpoch - 14
                ),
                GoalEntity(
                    title = "Read 6 foundational books",
                    description = "20 pages every evening with concise notes.",
                    horizon = GoalHorizon.DAYS_90.name,
                    linkedHabitId = habitIds.getOrNull(1),
                    progressPercent = 35,
                    createdAtEpochDay = todayEpoch - 21
                ),
                GoalEntity(
                    title = "Build calm endurance",
                    description = "Move deliberately 4x per week and maintain 7h+ sleep.",
                    horizon = GoalHorizon.YEAR.name,
                    linkedHabitId = habitIds.getOrNull(3),
                    progressPercent = 28,
                    createdAtEpochDay = todayEpoch - 21
                )
            )
        )
        dao.insertWins(
            listOf(
                WinEntity(
                    title = "7 consecutive evenings without late snacking",
                    detail = "Swapped scrolling with herbal tea and a paper book.",
                    epochDay = todayEpoch - 1
                ),
                WinEntity(
                    title = "Completed 10-day morning stillness milestone",
                    detail = "Mornings feel noticeably slower and steadier.",
                    epochDay = todayEpoch - 5
                )
            )
        )
        val weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).toEpochDay()
        dao.upsertAssessment(
            WeeklyAssessmentEntity(
                weekStartEpochDay = weekStart - 7,
                disciplineScore = 8,
                bodyScore = 7,
                mindScore = 8,
                reflection = "Protected mornings well. Afternoon fatigue led to occasional distraction.",
                nextWeekFocus = "Use a 4-4-4-4 breathing reset at 3 PM instead of checking feeds."
            )
        )
    }
}
