package com.example.domain

import com.example.data.BodyDayEntity
import com.example.data.BookCourseEntity
import com.example.data.FocusSessionEntity
import com.example.data.GoalEntity
import com.example.data.HabitEntity
import com.example.data.HabitLogEntity
import com.example.data.ImpulseResetEntity
import com.example.data.SkillEntity
import com.example.data.TaskEntity
import com.example.data.WinEntity
import java.time.LocalDate
import kotlin.math.roundToInt

enum class LifeStanding(val label: String, val headline: String, val shortTag: String) {
    PEACE(
        label = "Monk in Peace",
        headline = "Sitting calmly beside the still lake",
        shortTag = "Peace"
    ),
    STRUGGLING(
        label = "Facing Demons",
        headline = "Holding steady against inner shadows",
        shortTag = "Demons"
    ),
    SUNK(
        label = "Slow River",
        headline = "Submerged in the slow river — return to shore",
        shortTag = "River"
    )
}

data class PillarScore(
    val name: String,
    val score: Int,
    val detail: String
)

data class LifeSummaryReport(
    val standing: LifeStanding,
    val overallScore: Int,
    val trendDelta: Int, // recent 3 days vs previous 4 days
    val pillars: List<PillarScore>,
    val strongPoints: List<String>,
    val weakPoints: List<String>,
    val trajectoryTitle: String,
    val trajectoryDetail: String,
    val oneNextStep: String
)

object LifeSummaryAnalyzer {
    fun analyze(
        today: LocalDate,
        tasks: List<TaskEntity>,
        habits: List<HabitEntity>,
        habitLogs: List<HabitLogEntity>,
        impulseResets: List<ImpulseResetEntity>,
        bodyDays: List<BodyDayEntity>,
        sessions: List<FocusSessionEntity>,
        books: List<BookCourseEntity>,
        skills: List<SkillEntity>,
        goals: List<GoalEntity>,
        wins: List<WinEntity>,
        focusGoalMinutes: Int,
        waterGoalMl: Int
    ): LifeSummaryReport {
        val todayEpoch = today.toEpochDay()
        val weekStart = todayEpoch - 6L
        val activeHabits = habits.filter { !it.archived }

        // 1. Tasks (0–100) over last 7 days
        val weekTasks = tasks.filter { it.scheduledEpochDay in weekStart..todayEpoch && !it.dropped }
        val completedTasks = weekTasks.count { it.completed }
        val sacredWeek = weekTasks.filter { it.isSacred }
        val sacredDone = sacredWeek.count { it.completed }
        val tasksScore = if (weekTasks.isEmpty()) 45 else {
            val baseRatio = completedTasks.toFloat() / weekTasks.size
            val sacredBonus = if (sacredWeek.isNotEmpty()) (sacredDone.toFloat() / sacredWeek.size) * 0.25f else 0f
            ((baseRatio * 0.85f + sacredBonus).coerceIn(0f, 1f) * 100f).roundToInt()
        }

        // 2. Discipline (0–100) over last 7 days
        val weekLogs = habitLogs.filter { it.epochDay in weekStart..todayEpoch && it.completed }
        val habitRate = if (activeHabits.isEmpty()) 0.5f else {
            val possible = (activeHabits.size * 7).coerceAtLeast(1)
            (weekLogs.size.toFloat() / possible).coerceIn(0f, 1f)
        }
        val weekResets = impulseResets.filter { it.epochDay in weekStart..todayEpoch }
        val resetPenalty = (weekResets.size * 6).coerceAtMost(24)
        val disciplineScore = ((habitRate * 100f).roundToInt() - resetPenalty).coerceIn(0, 100)

        // 3. Body (0–100) over last 7 days
        val weekBody = bodyDays.filter { it.epochDay in weekStart..todayEpoch }
        val bodyDaysLogged = weekBody.size
        val waterAvgRatio = if (weekBody.isEmpty()) 0f else {
            weekBody.map {
                val g = it.waterGoalMl.coerceAtLeast(500)
                (it.waterMl.toFloat() / g).coerceIn(0f, 1f)
            }.average().toFloat()
        }
        val workoutDays = weekBody.count { it.workoutMinutes > 0 }
        val sleepDays = weekBody.count { it.sleepHours >= 6f }
        val bodyScore = (
            waterAvgRatio * 40f +
                (workoutDays.toFloat() / 4f).coerceIn(0f, 1f) * 35f +
                (sleepDays.toFloat() / 5f).coerceIn(0f, 1f) * 25f
            ).roundToInt().coerceIn(0, 100)

        // 4. Mind (0–100) over last 7 days
        val weekSessions = sessions.filter { it.epochDay in weekStart..todayEpoch }
        val weekFocusMin = weekSessions.sumOf { it.durationMinutes }
        val weeklyFocusTarget = (focusGoalMinutes * 5).coerceAtLeast(60)
        val focusRatio = (weekFocusMin.toFloat() / weeklyFocusTarget).coerceIn(0f, 1f)
        val goalAvg = if (goals.isEmpty()) 0.4f else {
            (goals.map { it.progressPercent }.average().toFloat() / 100f).coerceIn(0f, 1f)
        }
        val activeLearning = if (books.isNotEmpty() || skills.isNotEmpty()) 1f else 0.3f
        val mindScore = ((focusRatio * 0.65f + goalAvg * 0.25f + activeLearning * 0.10f) * 100f)
            .roundToInt().coerceIn(0, 100)

        val pillars = listOf(
            PillarScore("Tasks", tasksScore, "$completedTasks/${weekTasks.size} done"),
            PillarScore("Discipline", disciplineScore, "${(habitRate * 100).roundToInt()}% habits"),
            PillarScore("Body", bodyScore, "${workoutDays}d move · ${sleepDays}d rest"),
            PillarScore("Mind", mindScore, "${weekFocusMin}m focus")
        )

        val overall = (
            tasksScore * 0.25f +
                disciplineScore * 0.30f +
                bodyScore * 0.25f +
                mindScore * 0.20f
            ).roundToInt().coerceIn(0, 100)

        // 3-day recent vs 4-day earlier trend
        val recentScore = dailyActivityIndex(todayEpoch - 2, todayEpoch, tasks, activeHabits, habitLogs, bodyDays, sessions, waterGoalMl, focusGoalMinutes)
        val earlierScore = dailyActivityIndex(todayEpoch - 6, todayEpoch - 3, tasks, activeHabits, habitLogs, bodyDays, sessions, waterGoalMl, focusGoalMinutes)
        val trendDelta = recentScore - earlierScore

        val standing = when {
            overall >= 70 -> LifeStanding.PEACE
            overall >= 40 -> LifeStanding.STRUGGLING
            else -> LifeStanding.SUNK
        }

        // Strong & Weak Points based on real data
        val sortedPillars = pillars.sortedByDescending { it.score }
        val strongPoints = buildList {
            sortedPillars.take(2).filter { it.score >= 55 }.forEach { p ->
                add(
                    when (p.name) {
                        "Tasks" -> "Execution steady — $completedTasks of ${weekTasks.size} tasks completed"
                        "Discipline" -> "Habit rhythm holding — ${(habitRate * 100).roundToInt()}% consistency this week"
                        "Body" -> "Body tended well — ${(waterAvgRatio * 100).roundToInt()}% avg hydration, ${workoutDays} active days"
                        else -> "Mind focused — ${weekFocusMin}m deep study logged across 7 days"
                    }
                )
            }
            if (sacredDone >= 2) {
                add("Sacred Task respected — anchored $sacredDone focused days")
            }
            val recentWins = wins.count { it.epochDay in weekStart..todayEpoch }
            if (recentWins > 0) {
                add("$recentWins milestone${if (recentWins == 1) "" else "s"} recorded this week")
            }
            if (isEmpty()) {
                add("You showed up to reflect — awareness is the first steady stone")
            }
        }.take(3)

        val weakPoints = buildList {
            sortedPillars.reversed().take(2).filter { it.score < 70 }.forEach { p ->
                add(
                    when (p.name) {
                        "Tasks" -> "Task follow-through slipped (${p.detail}) — lighten the daily queue"
                        "Discipline" -> "Habit rhythm thinned (${p.detail}) — return to one non-negotiable cue"
                        "Body" -> "Physical recovery low (${bodyDaysLogged}d logged, ${workoutDays}d movement)"
                        else -> "Deep focus fell short (${weekFocusMin}m of ${weeklyFocusTarget}m weekly target)"
                    }
                )
            }
            if (weekResets.isNotEmpty()) {
                val topTrigger = weekResets.groupingBy { it.trigger }.eachCount().maxByOrNull { it.value }?.key
                val label = topTrigger?.lowercase()?.replaceFirstChar { it.uppercase() } ?: "Impulse"
                add("$label triggered ${weekResets.size} reset${if (weekResets.size == 1) "" else "s"} this week")
            }
            if (isEmpty()) {
                add("No major fractures detected — guard your calm against rushing")
            }
        }.take(3)

        val weakest = sortedPillars.last()
        val (trajTitle, trajDetail) = when {
            standing == LifeStanding.PEACE && trendDelta >= 0 ->
                "Rising into stillness" to "Your recent days are stronger than earlier this week. At this pace, discipline is turning into quiet momentum and your goals are compounding naturally."
            standing == LifeStanding.PEACE ->
                "Steady by the lake" to "Your foundation is genuinely strong, though momentum dipped slightly (${trendDelta} pts). Protect sleep and keep tomorrow simple."
            standing == LifeStanding.STRUGGLING && trendDelta > 3 ->
                "Climbing out of shadow" to "Friction is present, yet the last 3 days show upward climb (+${trendDelta} pts). Stay steady — the mist is beginning to thin."
            standing == LifeStanding.STRUGGLING ->
                "Walking between calm & noise" to "Effort is real, but ${weakest.name.lowercase()} (${weakest.score}/100) pulls your energy off center. Left unchanged, days will swing between progress and fatigue."
            else ->
                "Drifting into deeper water" to "Consistency has thinned across the last 7 days (${weakest.name} at ${weakest.score}/100). The river is slow, not final — small rhythmic steps turn the tide."
        }

        val oneNextStep = when (weakest.name) {
            "Tasks" -> "Choose just 1 Sacred Task tomorrow and set a 25-minute timer before checking anything else."
            "Discipline" -> "Pick your single easiest habit and complete it within 15 minutes of waking."
            "Body" -> "Drink 500ml of water and take a quiet 15-minute walk today without your phone."
            else -> "Sit for one uninterrupted 25-minute reading or focus block with zero switching."
        }

        return LifeSummaryReport(
            standing = standing,
            overallScore = overall,
            trendDelta = trendDelta,
            pillars = pillars,
            strongPoints = strongPoints,
            weakPoints = weakPoints,
            trajectoryTitle = trajTitle,
            trajectoryDetail = trajDetail,
            oneNextStep = oneNextStep
        )
    }

    private fun dailyActivityIndex(
        startEpoch: Long,
        endEpoch: Long,
        tasks: List<TaskEntity>,
        activeHabits: List<HabitEntity>,
        habitLogs: List<HabitLogEntity>,
        bodyDays: List<BodyDayEntity>,
        sessions: List<FocusSessionEntity>,
        waterGoalMl: Int,
        focusGoalMinutes: Int
    ): Int {
        val dayCount = (endEpoch - startEpoch + 1).coerceAtLeast(1)
        var total = 0f
        for (d in startEpoch..endEpoch) {
            val dTasks = tasks.filter { it.scheduledEpochDay == d && !it.dropped }
            val tScore = if (dTasks.isEmpty()) 0.4f else dTasks.count { it.completed }.toFloat() / dTasks.size
            val hDone = habitLogs.count { it.epochDay == d && it.completed }
            val hScore = if (activeHabits.isEmpty()) 0.4f else (hDone.toFloat() / activeHabits.size).coerceIn(0f, 1f)
            val bDay = bodyDays.firstOrNull { it.epochDay == d }
            val bScore = if (bDay == null) 0f else {
                ((bDay.waterMl.toFloat() / waterGoalMl.coerceAtLeast(500)).coerceIn(0f, 1f) * 0.6f +
                    if (bDay.workoutMinutes > 0) 0.4f else 0f)
            }
            val fMin = sessions.filter { it.epochDay == d }.sumOf { it.durationMinutes }
            val fScore = (fMin.toFloat() / focusGoalMinutes.coerceAtLeast(15)).coerceIn(0f, 1f)
            total += (tScore * 25f + hScore * 30f + bScore * 25f + fScore * 20f)
        }
        return (total / dayCount).roundToInt().coerceIn(0, 100)
    }
}
