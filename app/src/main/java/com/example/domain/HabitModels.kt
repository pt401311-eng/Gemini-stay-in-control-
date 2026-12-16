package com.example.domain

import com.example.data.HabitCategory
import com.example.data.HabitEntity
import com.example.data.HabitGoalType
import com.example.data.HabitIconKey
import com.example.data.HabitLogEntity
import com.example.data.TimeOfDaySlot
import java.time.LocalDate

data class HabitItemUi(
    val habit: HabitEntity,
    val category: HabitCategory,
    val timeOfDay: TimeOfDaySlot,
    val goalType: HabitGoalType,
    val iconKey: HabitIconKey,
    val progressToday: Int,
    val completedToday: Boolean,
    val scheduledToday: Boolean,
    val currentStreak: Int,
    val longestStreak: Int,
    val completionRate30d: Float,
    val totalCompletions: Int
)

data class DayBarStat(
    val date: LocalDate,
    val label: String,
    val completed: Int,
    val scheduled: Int,
    val ratio: Float
)

data class HeatmapDay(
    val date: LocalDate,
    val ratio: Float,
    val completedCount: Int,
    val scheduledCount: Int
)

data class MilestoneBadge(
    val id: String,
    val title: String,
    val subtitle: String,
    val targetLabel: String,
    val unlocked: Boolean,
    val progress: Float
)

data class InsightsSummary(
    val bestActiveStreak: Int = 0,
    val longestEverStreak: Int = 0,
    val totalCompletions: Int = 0,
    val completionRate30d: Float = 0f,
    val activeHabitsCount: Int = 0,
    val weeklyBars: List<DayBarStat> = emptyList(),
    val heatmapDays: List<HeatmapDay> = emptyList(),
    val leaderboard: List<HabitItemUi> = emptyList(),
    val badges: List<MilestoneBadge> = emptyList()
)

data class HabitTemplate(
    val id: String,
    val title: String,
    val note: String,
    val category: HabitCategory,
    val timeOfDay: TimeOfDaySlot,
    val goalType: HabitGoalType,
    val targetCount: Int,
    val unit: String,
    val iconKey: HabitIconKey
)

object StarterTemplates {
    val all: List<HabitTemplate> = listOf(
        HabitTemplate(
            id = "water",
            title = "Drink water",
            note = "Stay refreshed across the day",
            category = HabitCategory.BODY,
            timeOfDay = TimeOfDaySlot.ANYTIME,
            goalType = HabitGoalType.COUNT,
            targetCount = 8,
            unit = "glasses",
            iconKey = HabitIconKey.WATER
        ),
        HabitTemplate(
            id = "breathe",
            title = "Mindful breathing",
            note = "Five quiet minutes before checking messages",
            category = HabitCategory.MIND,
            timeOfDay = TimeOfDaySlot.MORNING,
            goalType = HabitGoalType.CHECK,
            targetCount = 1,
            unit = "",
            iconKey = HabitIconKey.MEDITATE
        ),
        HabitTemplate(
            id = "walk",
            title = "Outside walk",
            note = "Fresh air and sunlight to reset energy",
            category = HabitCategory.BODY,
            timeOfDay = TimeOfDaySlot.AFTERNOON,
            goalType = HabitGoalType.COUNT,
            targetCount = 20,
            unit = "min",
            iconKey = HabitIconKey.WALK
        ),
        HabitTemplate(
            id = "read",
            title = "Read a book",
            note = "A few pages of curiosity every evening",
            category = HabitCategory.GROWTH,
            timeOfDay = TimeOfDaySlot.EVENING,
            goalType = HabitGoalType.COUNT,
            targetCount = 15,
            unit = "pages",
            iconKey = HabitIconKey.BOOK
        ),
        HabitTemplate(
            id = "gratitude",
            title = "Evening gratitude",
            note = "Write down one calm highlight from today",
            category = HabitCategory.REST,
            timeOfDay = TimeOfDaySlot.EVENING,
            goalType = HabitGoalType.CHECK,
            targetCount = 1,
            unit = "",
            iconKey = HabitIconKey.JOURNAL
        ),
        HabitTemplate(
            id = "stretch",
            title = "Gentle stretch",
            note = "Loosen neck and shoulders",
            category = HabitCategory.BODY,
            timeOfDay = TimeOfDaySlot.MORNING,
            goalType = HabitGoalType.CHECK,
            targetCount = 1,
            unit = "",
            iconKey = HabitIconKey.STRETCH
        ),
        HabitTemplate(
            id = "deep_focus",
            title = "Deep focus block",
            note = "Single-task session with phone away",
            category = HabitCategory.FOCUS,
            timeOfDay = TimeOfDaySlot.MORNING,
            goalType = HabitGoalType.COUNT,
            targetCount = 2,
            unit = "blocks",
            iconKey = HabitIconKey.TIMER
        ),
        HabitTemplate(
            id = "sleep",
            title = "Screens off early",
            note = "Wind down 30 minutes before bed",
            category = HabitCategory.REST,
            timeOfDay = TimeOfDaySlot.EVENING,
            goalType = HabitGoalType.CHECK,
            targetCount = 1,
            unit = "",
            iconKey = HabitIconKey.SLEEP
        )
    )
}

object HabitEnumMapper {
    fun category(raw: String): HabitCategory =
        HabitCategory.entries.firstOrNull { it.name == raw } ?: HabitCategory.MIND

    fun timeOfDay(raw: String): TimeOfDaySlot =
        TimeOfDaySlot.entries.firstOrNull { it.name == raw } ?: TimeOfDaySlot.ANYTIME

    fun goalType(raw: String): HabitGoalType =
        HabitGoalType.entries.firstOrNull { it.name == raw } ?: HabitGoalType.CHECK

    fun iconKey(raw: String): HabitIconKey =
        HabitIconKey.entries.firstOrNull { it.name == raw } ?: HabitIconKey.LEAF
}

object HabitStatsCalculator {

    fun calculateCurrentStreak(
        habit: HabitEntity,
        completedDays: Set<Long>,
        today: LocalDate
    ): Int {
        var streak = 0
        var cursor = today
        val earliestAllowed = today.minusDays(730)

        // If today is scheduled and not completed yet, don't break streak before day ends;
        // start checking from yesterday.
        if (HabitEntity.isScheduledOn(habit.scheduledDaysMask, cursor.dayOfWeek.value) &&
            !completedDays.contains(cursor.toEpochDay())
        ) {
            cursor = cursor.minusDays(1)
        }

        while (!cursor.isBefore(earliestAllowed)) {
            val epoch = cursor.toEpochDay()
            val scheduled = HabitEntity.isScheduledOn(habit.scheduledDaysMask, cursor.dayOfWeek.value)
            if (scheduled) {
                if (completedDays.contains(epoch)) {
                    streak++
                } else {
                    break
                }
            } else if (completedDays.contains(epoch)) {
                streak++
            }
            cursor = cursor.minusDays(1)
        }
        return streak
    }

    fun calculateLongestStreak(
        habit: HabitEntity,
        completedDays: Set<Long>,
        today: LocalDate
    ): Int {
        if (completedDays.isEmpty()) return 0
        val minEpoch = completedDays.minOrNull() ?: return 0
        val start = LocalDate.ofEpochDay(minEpoch)
        val end = maxOf(today, LocalDate.ofEpochDay(completedDays.maxOrNull() ?: minEpoch))

        var current = 0
        var longest = 0
        var cursor = start
        while (!cursor.isAfter(end)) {
            val epoch = cursor.toEpochDay()
            val scheduled = HabitEntity.isScheduledOn(habit.scheduledDaysMask, cursor.dayOfWeek.value)
            if (completedDays.contains(epoch)) {
                current++
                if (current > longest) longest = current
            } else if (scheduled) {
                current = 0
            }
            cursor = cursor.plusDays(1)
        }
        return longest
    }

    fun calculateCompletionRate(
        habit: HabitEntity,
        completedDays: Set<Long>,
        today: LocalDate,
        windowDays: Int = 30
    ): Float {
        var scheduledCount = 0
        var completedCount = 0
        for (offset in 0 until windowDays) {
            val day = today.minusDays(offset.toLong())
            val epoch = day.toEpochDay()
            if (habit.createdAtEpochDay > 0 && epoch < habit.createdAtEpochDay) continue
            if (HabitEntity.isScheduledOn(habit.scheduledDaysMask, day.dayOfWeek.value)) {
                scheduledCount++
                if (completedDays.contains(epoch)) completedCount++
            }
        }
        if (scheduledCount == 0) return if (completedCount > 0) 1f else 0f
        return (completedCount.toFloat() / scheduledCount.toFloat()).coerceIn(0f, 1f)
    }

    fun buildHabitItemUi(
        habit: HabitEntity,
        logsForHabit: List<HabitLogEntity>,
        selectedDate: LocalDate,
        today: LocalDate
    ): HabitItemUi {
        val completedDays = logsForHabit.filter { it.completed }.map { it.epochDay }.toSet()
        val selectedLog = logsForHabit.firstOrNull { it.epochDay == selectedDate.toEpochDay() }
        val scheduledOnSelected = HabitEntity.isScheduledOn(habit.scheduledDaysMask, selectedDate.dayOfWeek.value)
        return HabitItemUi(
            habit = habit,
            category = HabitEnumMapper.category(habit.category),
            timeOfDay = HabitEnumMapper.timeOfDay(habit.timeOfDay),
            goalType = HabitEnumMapper.goalType(habit.goalType),
            iconKey = HabitEnumMapper.iconKey(habit.iconKey),
            progressToday = selectedLog?.progress ?: 0,
            completedToday = selectedLog?.completed ?: false,
            scheduledToday = scheduledOnSelected,
            currentStreak = calculateCurrentStreak(habit, completedDays, today),
            longestStreak = calculateLongestStreak(habit, completedDays, today),
            completionRate30d = calculateCompletionRate(habit, completedDays, today, 30),
            totalCompletions = completedDays.size
        )
    }

    fun buildInsights(
        habits: List<HabitEntity>,
        allLogs: List<HabitLogEntity>,
        today: LocalDate
    ): InsightsSummary {
        val activeHabits = habits.filter { !it.archived }
        val logsByHabit = allLogs.groupBy { it.habitId }
        val logsByDay = allLogs.filter { it.completed }.groupBy { it.epochDay }

        val uiItems = activeHabits.map { habit ->
            buildHabitItemUi(habit, logsByHabit[habit.id].orEmpty(), today, today)
        }.sortedByDescending { it.completionRate30d }

        val bestActiveStreak = uiItems.maxOfOrNull { it.currentStreak } ?: 0
        val longestEverStreak = uiItems.maxOfOrNull { it.longestStreak } ?: 0
        val totalCompletions = allLogs.count { it.completed }

        // 7-day bar chart (oldest -> today)
        val weeklyBars = (6 downTo 0).map { offset ->
            val day = today.minusDays(offset.toLong())
            val epoch = day.toEpochDay()
            val scheduledHabits = activeHabits.filter {
                HabitEntity.isScheduledOn(it.scheduledDaysMask, day.dayOfWeek.value)
            }
            val completedIds = logsByDay[epoch].orEmpty().map { it.habitId }.toSet()
            val doneCount = scheduledHabits.count { it.id in completedIds }
            val ratio = if (scheduledHabits.isEmpty()) 0f else doneCount.toFloat() / scheduledHabits.size
            val label = day.dayOfWeek.name.take(1) + day.dayOfWeek.name.drop(1).take(2).lowercase()
            DayBarStat(
                date = day,
                label = label,
                completed = doneCount,
                scheduled = scheduledHabits.size,
                ratio = ratio.coerceIn(0f, 1f)
            )
        }

        // 56-day (8 week) heatmap ending on today
        val heatmapDays = (55 downTo 0).map { offset ->
            val day = today.minusDays(offset.toLong())
            val epoch = day.toEpochDay()
            val scheduledHabits = activeHabits.filter {
                HabitEntity.isScheduledOn(it.scheduledDaysMask, day.dayOfWeek.value)
            }
            val completedIds = logsByDay[epoch].orEmpty().map { it.habitId }.toSet()
            val doneCount = scheduledHabits.count { it.id in completedIds }
            val ratio = if (scheduledHabits.isEmpty()) {
                if (completedIds.isNotEmpty()) 1f else 0f
            } else {
                (doneCount.toFloat() / scheduledHabits.size).coerceIn(0f, 1f)
            }
            HeatmapDay(day, ratio, doneCount, scheduledHabits.size)
        }

        val overallRate30d = if (uiItems.isEmpty()) 0f else {
            uiItems.map { it.completionRate30d }.average().toFloat()
        }

        val badges = listOf(
            MilestoneBadge(
                id = "first_step",
                title = "First Step",
                subtitle = "Complete your very first check-in",
                targetLabel = "$totalCompletions / 1",
                unlocked = totalCompletions >= 1,
                progress = (totalCompletions / 1f).coerceIn(0f, 1f)
            ),
            MilestoneBadge(
                id = "spark_3",
                title = "3-Day Spark",
                subtitle = "Keep any habit alive for 3 days",
                targetLabel = "$longestEverStreak / 3 days",
                unlocked = longestEverStreak >= 3,
                progress = (longestEverStreak / 3f).coerceIn(0f, 1f)
            ),
            MilestoneBadge(
                id = "rhythm_7",
                title = "Weekly Rhythm",
                subtitle = "Reach a 7-day streak",
                targetLabel = "$longestEverStreak / 7 days",
                unlocked = longestEverStreak >= 7,
                progress = (longestEverStreak / 7f).coerceIn(0f, 1f)
            ),
            MilestoneBadge(
                id = "rooted_14",
                title = "Deeply Rooted",
                subtitle = "Stay consistent for 14 days",
                targetLabel = "$longestEverStreak / 14 days",
                unlocked = longestEverStreak >= 14,
                progress = (longestEverStreak / 14f).coerceIn(0f, 1f)
            ),
            MilestoneBadge(
                id = "mastery_30",
                title = "30-Day Mastery",
                subtitle = "Make a habit second nature",
                targetLabel = "$longestEverStreak / 30 days",
                unlocked = longestEverStreak >= 30,
                progress = (longestEverStreak / 30f).coerceIn(0f, 1f)
            ),
            MilestoneBadge(
                id = "century",
                title = "Century Check-in",
                subtitle = "Log 100 total habit completions",
                targetLabel = "$totalCompletions / 100",
                unlocked = totalCompletions >= 100,
                progress = (totalCompletions / 100f).coerceIn(0f, 1f)
            )
        )

        return InsightsSummary(
            bestActiveStreak = bestActiveStreak,
            longestEverStreak = longestEverStreak,
            totalCompletions = totalCompletions,
            completionRate30d = overallRate30d,
            activeHabitsCount = activeHabits.size,
            weeklyBars = weeklyBars,
            heatmapDays = heatmapDays,
            leaderboard = uiItems,
            badges = badges
        )
    }

    fun buddyMessage(
        buddyName: String,
        completed: Int,
        total: Int,
        bestStreak: Int,
        isViewingToday: Boolean
    ): String {
        if (total == 0) {
            return "Ready when you are. Small steps add up quietly."
        }
        if (!isViewingToday) {
            return when {
                completed == total -> "Every habit complete on this day — lovely consistency."
                completed > 0 -> "$completed of $total logged on this day."
                else -> "You can gently catch up or review this day here."
            }
        }
        val ratio = completed.toFloat() / total.toFloat()
        return when {
            completed == total -> "All done today! $buddyName is proud of your rhythm."
            ratio >= 0.75f -> "Almost there — just ${total - completed} gentle step left."
            ratio >= 0.4f -> "Great momentum. Keep moving at your own pace."
            completed > 0 -> "Nice start today! Every small check-in counts."
            bestStreak >= 3 -> "You have a ${bestStreak}-day streak going. One tap keeps it warm."
            else -> "Good to see you. Pick the easiest habit first."
        }
    }
}
