package com.example.domain

import com.example.data.BodyDayEntity
import com.example.data.FocusSessionEntity
import com.example.data.HabitEntity
import com.example.data.HabitLogEntity
import com.example.data.ImpulseResetEntity
import com.example.data.TaskEntity
import java.time.LocalDate

data class MonkScoreBreakdown(
    val total: Int,
    val tasksPoints: Int,
    val tasksMax: Int = 30,
    val disciplinePoints: Int,
    val disciplineMax: Int = 30,
    val bodyPoints: Int,
    val bodyMax: Int = 20,
    val mindPoints: Int,
    val mindMax: Int = 20
)

object MonkScoreCalculator {
    fun computeDailyScore(
        todayEpoch: Long,
        tasks: List<TaskEntity>,
        habits: List<HabitEntity>,
        habitLogs: List<HabitLogEntity>,
        resetsToday: List<ImpulseResetEntity>,
        bodyToday: BodyDayEntity?,
        sessionsToday: List<FocusSessionEntity>,
        focusGoalMinutes: Int
    ): MonkScoreBreakdown {
        val todayTasks = tasks.filter { it.scheduledEpochDay == todayEpoch && !it.dropped }
        val sacredTask = todayTasks.firstOrNull { it.isSacred }
        val secondaryTasks = todayTasks.filter { !it.isSacred }

        // 1. Tasks (30 pts: 20 sacred + 10 secondary)
        val sacredPts = when {
            sacredTask?.completed == true -> 20
            sacredTask == null && todayTasks.any { it.completed } -> 15
            else -> 0
        }
        val secondaryPts = if (secondaryTasks.isEmpty()) {
            if (sacredTask?.completed == true) 10 else 0
        } else {
            ((secondaryTasks.count { it.completed }.toFloat() / secondaryTasks.size) * 10f).toInt()
        }
        val tasksPts = (sacredPts + secondaryPts).coerceIn(0, 30)

        // 2. Discipline (30 pts: 25 habits + 5 calm control bonus)
        val activeHabits = habits.filter { !it.archived }
        val doneHabitIds = habitLogs.filter { it.epochDay == todayEpoch && it.completed }
            .map { it.habitId }.toSet()
        val habitPts = if (activeHabits.isEmpty()) 0 else {
            ((activeHabits.count { it.id in doneHabitIds }.toFloat() / activeHabits.size) * 25f).toInt()
        }
        val impulsePts = if (resetsToday.isEmpty()) 5 else 2 // Pause & Reset earns calm credit
        val disciplinePts = (habitPts + impulsePts).coerceIn(0, 30)

        // 3. Body (20 pts: 8 water + 7 movement + 5 sleep)
        val waterGoal = (bodyToday?.waterGoalMl ?: 2500).coerceAtLeast(500)
        val waterPts = (((bodyToday?.waterMl ?: 0).toFloat() / waterGoal) * 8f).toInt().coerceIn(0, 8)
        val movePts = (((bodyToday?.workoutMinutes ?: 0).toFloat() / 20f) * 7f).toInt().coerceIn(0, 7)
        val sleepPts = when {
            (bodyToday?.sleepHours ?: 0f) >= 6.5f -> 5
            (bodyToday?.sleepHours ?: 0f) >= 5.0f -> 3
            else -> 0
        }
        val bodyPts = (waterPts + movePts + sleepPts).coerceIn(0, 20)

        // 4. Mind / Focus (20 pts)
        val focusMinutes = sessionsToday.sumOf { it.durationMinutes }
        val goalMin = focusGoalMinutes.coerceAtLeast(15)
        val mindPts = ((focusMinutes.toFloat() / goalMin) * 20f).toInt().coerceIn(0, 20)

        val total = (tasksPts + disciplinePts + bodyPts + mindPts).coerceIn(0, 100)
        return MonkScoreBreakdown(
            total = total,
            tasksPoints = tasksPts,
            disciplinePoints = disciplinePts,
            bodyPoints = bodyPts,
            mindPoints = mindPts
        )
    }

    fun calculateHabitStreak(
        habitId: Long,
        logs: List<HabitLogEntity>,
        today: LocalDate
    ): Int {
        val completedDays = logs
            .filter { it.habitId == habitId && it.completed }
            .map { it.epochDay }
            .toSet()
        var streak = 0
        var cursor = today
        if (!completedDays.contains(cursor.toEpochDay())) {
            cursor = cursor.minusDays(1)
        }
        while (completedDays.contains(cursor.toEpochDay())) {
            streak++
            cursor = cursor.minusDays(1)
        }
        return streak
    }

    fun cleanDaysSince(cleanSinceMillis: Long, nowMillis: Long = System.currentTimeMillis()): Int {
        val diff = (nowMillis - cleanSinceMillis).coerceAtLeast(0L)
        return (diff / 86_400_000L).toInt()
    }
}
