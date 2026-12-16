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

enum class LifeStanding(
    val label: String,
    val badgeText: String,
    val headline: String,
    val shortTag: String
) {
    PEACE(
        label = "Monk in Peace",
        badgeText = "GOOD · PEACEFUL",
        headline = "Sitting calmly beside the slow tranquil lake",
        shortTag = "Good"
    ),
    STRUGGLING(
        label = "Facing Demons",
        badgeText = "AVERAGE · IN FOCUS",
        headline = "Holding steady against distractions beside the river",
        shortTag = "Average"
    ),
    SUNK(
        label = "Slow River",
        badgeText = "NEEDS RESET",
        headline = "Drifting in the slow river — one gentle step returns you to shore",
        shortTag = "Reset"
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
    val trendDelta: Int,
    val hasEnoughData: Boolean,
    val pillars: List<PillarScore>,
    val dataInsights: List<String>,
    val strongPoints: List<String>,
    val weakPoints: List<String>,
    val trajectoryTitle: String,
    val trajectoryDetail: String,
    val ifUnchanged: String,
    val ifAdjusted: String,
    val motivationTitle: String,
    val motivationMessage: String,
    val nextStepLabel: String,
    val oneNextStep: String
) {
    companion object {
        fun empty(): LifeSummaryReport = LifeSummaryReport(
            standing = LifeStanding.STRUGGLING,
            overallScore = 0,
            trendDelta = 0,
            hasEnoughData = false,
            pillars = listOf(
                PillarScore("Tasks", 0, "No tasks logged yet"),
                PillarScore("Discipline", 0, "No habits logged yet"),
                PillarScore("Body", 0, "No body logs yet"),
                PillarScore("Mind", 0, "0m focus logged")
            ),
            dataInsights = listOf(
                "No activity has been recorded in the last 7 days yet.",
                "Complete one Sacred Task, habit, or water check-in to start building your trend.",
                "Once a few days are logged, this view will track streaks, momentum, and balance."
            ),
            strongPoints = listOf("You opened your reflection page — awareness is always the first steady stone."),
            weakPoints = listOf("Not enough logged days yet to spot repeating friction points."),
            trajectoryTitle = "Fresh horizon ahead",
            trajectoryDetail = "Your slate is clean. The small rhythms you choose over the next three days will set the direction.",
            ifUnchanged = "Days remain unmeasured, making it harder to see where energy goes.",
            ifAdjusted = "Even one daily check-in builds clear visibility and calm momentum within a week.",
            motivationTitle = "Begin gently, begin small",
            motivationMessage = "You don't need a dramatic overhaul today. One honest check-in starts the river moving back toward stillness.",
            nextStepLabel = "FIRST TINY RESET",
            oneNextStep = "Pick 1 simple task for today and check it off after 15 calm minutes."
        )
    }
}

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
        val safeFocusGoal = focusGoalMinutes.coerceAtLeast(15)
        val safeWaterGoal = waterGoalMl.coerceAtLeast(500)
        val activeHabits = habits.filter { !it.archived }

        val weekTasks = tasks.filter { it.scheduledEpochDay in weekStart..todayEpoch && !it.dropped }
        val weekLogs = habitLogs.filter { it.epochDay in weekStart..todayEpoch && it.completed }
        val weekResets = impulseResets.filter { it.epochDay in weekStart..todayEpoch }
        val weekBody = bodyDays.filter { it.epochDay in weekStart..todayEpoch }
        val weekSessions = sessions.filter { it.epochDay in weekStart..todayEpoch }
        val weekWins = wins.filter { it.epochDay in weekStart..todayEpoch }

        val hasAnyData = weekTasks.isNotEmpty() ||
            weekLogs.isNotEmpty() ||
            weekResets.isNotEmpty() ||
            weekBody.any { it.waterMl > 0 || it.workoutMinutes > 0 || it.sleepHours > 0f } ||
            weekSessions.isNotEmpty() ||
            weekWins.isNotEmpty()

        if (!hasAnyData) {
            return LifeSummaryReport.empty()
        }

        // 1. Tasks (0–100) over last 7 days
        val completedTasks = weekTasks.count { it.completed }
        val sacredWeek = weekTasks.filter { it.isSacred }
        val sacredDone = sacredWeek.count { it.completed }
        val tasksScore = if (weekTasks.isEmpty()) 40 else {
            val baseRatio = safeRatio(completedTasks, weekTasks.size)
            val sacredBonus = if (sacredWeek.isNotEmpty()) safeRatio(sacredDone, sacredWeek.size) * 0.25f else 0f
            ((baseRatio * 0.85f + sacredBonus).coerceIn(0f, 1f) * 100f).roundToInt()
        }

        // 2. Discipline (0–100) over last 7 days
        val habitRate = if (activeHabits.isEmpty()) {
            0.45f
        } else {
            safeRatio(weekLogs.size, activeHabits.size * 7)
        }
        val habitPct = (habitRate * 100f).roundToInt().coerceIn(0, 100)
        val bestHabitStreak = computeBestActiveHabitStreak(todayEpoch, activeHabits, habitLogs)
        val resetPenalty = (weekResets.size * 6).coerceAtMost(24)
        val disciplineScore = (habitPct - resetPenalty).coerceIn(0, 100)

        // 3. Body (0–100) over last 7 days
        val waterAvgRatio = if (weekBody.isEmpty()) 0f else {
            val sum = weekBody.fold(0f) { acc, day ->
                val g = day.waterGoalMl.takeIf { it > 0 } ?: safeWaterGoal
                acc + safeRatio(day.waterMl, g)
            }
            (sum / weekBody.size).coerceIn(0f, 1f)
        }
        val waterPct = (waterAvgRatio * 100f).roundToInt().coerceIn(0, 100)
        val workoutDays = weekBody.count { it.workoutMinutes > 0 }
        val sleepDays = weekBody.count { it.sleepHours >= 6f }
        val bodyScore = (
            waterAvgRatio * 40f +
                (workoutDays / 4f).coerceIn(0f, 1f) * 35f +
                (sleepDays / 5f).coerceIn(0f, 1f) * 25f
            ).roundToInt().coerceIn(0, 100)

        // 4. Mind (0–100) over last 7 days
        val weekFocusMin = weekSessions.sumOf { it.durationMinutes.coerceAtLeast(0) }
        val weeklyFocusTarget = (safeFocusGoal * 5).coerceAtLeast(60)
        val focusRatio = safeRatio(weekFocusMin, weeklyFocusTarget)
        val goalAvg = if (goals.isEmpty()) 0.35f else {
            val totalPct = goals.fold(0f) { acc, g -> acc + g.progressPercent.coerceIn(0, 100) }
            (totalPct / goals.size / 100f).coerceIn(0f, 1f)
        }
        val activeLearning = if (books.isNotEmpty() || skills.isNotEmpty()) 1f else 0.3f
        val mindScore = ((focusRatio * 0.65f + goalAvg * 0.25f + activeLearning * 0.10f) * 100f)
            .roundToInt().coerceIn(0, 100)

        val pillars = listOf(
            PillarScore(
                name = "Tasks",
                score = tasksScore,
                detail = if (weekTasks.isEmpty()) "No tasks scheduled" else "$completedTasks/${weekTasks.size} done"
            ),
            PillarScore(
                name = "Discipline",
                score = disciplineScore,
                detail = if (activeHabits.isEmpty()) "No active habits" else "$habitPct% habits"
            ),
            PillarScore(
                name = "Body",
                score = bodyScore,
                detail = "${workoutDays}d move · ${sleepDays}d rest"
            ),
            PillarScore(
                name = "Mind",
                score = mindScore,
                detail = "${weekFocusMin}m focus"
            )
        )

        val overall = (
            tasksScore * 0.25f +
                disciplineScore * 0.30f +
                bodyScore * 0.25f +
                mindScore * 0.20f
            ).roundToInt().coerceIn(0, 100)

        // Trend: recent 3 days vs earlier 4 days
        val recentScore = dailyActivityIndex(
            todayEpoch - 2, todayEpoch, tasks, activeHabits, habitLogs, bodyDays, sessions, safeWaterGoal, safeFocusGoal
        )
        val earlierScore = dailyActivityIndex(
            todayEpoch - 6, todayEpoch - 3, tasks, activeHabits, habitLogs, bodyDays, sessions, safeWaterGoal, safeFocusGoal
        )
        val trendDelta = recentScore - earlierScore

        val standing = when {
            overall >= 70 -> LifeStanding.PEACE
            overall >= 40 -> LifeStanding.STRUGGLING
            else -> LifeStanding.SUNK
        }

        // Card 1: 2–3 concise, data-backed bullet points highlighting trends, streaks, and changes
        val dataInsights = buildList {
            val trendPhrase = when {
                trendDelta >= 4 -> "Momentum is climbing: your last 3 days scored +$trendDelta pts higher than earlier this week."
                trendDelta <= -4 -> "Recent pace cooled: your last 3 days dipped $trendDelta pts compared with earlier this week."
                else -> "Your daily rhythm stayed steady this week (${recentScore}/100 recent vs ${earlierScore}/100 earlier)."
            }
            add(trendPhrase)

            if (activeHabits.isNotEmpty()) {
                val streakNote = if (bestHabitStreak >= 2) " Longest active streak: $bestHabitStreak days." else ""
                add("Habit consistency reached $habitPct% (${weekLogs.size} check-ins across ${activeHabits.size} habit${if (activeHabits.size == 1) "" else "s"}).$streakNote")
            } else if (weekTasks.isNotEmpty()) {
                add("Completed $completedTasks of ${weekTasks.size} scheduled tasks${if (sacredWeek.isNotEmpty()) " ($sacredDone/${sacredWeek.size} Sacred)" else ""}.")
            }

            add("Logged ${weekFocusMin}m of deep focus (target ${weeklyFocusTarget}m), ${waterPct}% average hydration, and ${workoutDays} movement day${if (workoutDays == 1) "" else "s"}.")
        }.take(3)

        // Card 2: Strong & Weak Points
        val sortedPillars = pillars.sortedByDescending { it.score }
        val weakest = sortedPillars.last()
        val strongest = sortedPillars.first()

        val strongPoints = buildList {
            sortedPillars.take(2).filter { it.score >= 55 }.forEach { p ->
                add(
                    when (p.name) {
                        "Tasks" -> "Steady execution — $completedTasks of ${weekTasks.size} tasks completed."
                        "Discipline" -> "Habit rhythm holding — $habitPct% consistency across the last 7 days."
                        "Body" -> "Consistent self-care — $waterPct% hydration and $workoutDays active day${if (workoutDays == 1) "" else "s"}."
                        else -> "Focused mind — ${weekFocusMin}m of deliberate study logged."
                    }
                )
            }
            if (sacredDone >= 2) {
                add("Sacred Task honored — anchored $sacredDone focused day${if (sacredDone == 1) "" else "s"}.")
            }
            if (weekWins.isNotEmpty()) {
                add("${weekWins.size} milestone${if (weekWins.size == 1) "" else "s"} celebrated this week.")
            }
            if (isEmpty()) {
                add("Showing up to review your week keeps self-awareness alive.")
            }
        }.take(3)

        val weakPoints = buildList {
            sortedPillars.reversed().take(2).filter { it.score < 72 }.forEach { p ->
                add(
                    when (p.name) {
                        "Tasks" -> "Task follow-through slipped (${p.detail}) — shorten tomorrow's queue."
                        "Discipline" -> "Habit rhythm thinned (${p.detail}) — anchor one habit to waking up."
                        "Body" -> "Physical recovery dipped (${workoutDays}d movement, ${sleepDays}d restful sleep)."
                        else -> "Deep focus trailed target (${weekFocusMin}m of ${weeklyFocusTarget}m weekly goal)."
                    }
                )
            }
            if (weekResets.isNotEmpty()) {
                val topTrigger = weekResets
                    .groupingBy { it.trigger.ifBlank { "OTHER" } }
                    .eachCount()
                    .maxByOrNull { it.value }?.key
                val label = topTrigger?.lowercase()?.replaceFirstChar { it.uppercase() } ?: "Distraction"
                add("$label triggered ${weekResets.size} impulse reset${if (weekResets.size == 1) "" else "s"} this week.")
            }
            if (isEmpty()) {
                add("No major fractures detected — keep guarding your quiet focus.")
            }
        }.take(3)

        // Card 3: Where Life Is Leading (If Unchanged vs If Adjusted)
        val (trajTitle, trajDetail, ifUnchanged, ifAdjusted) = when {
            standing == LifeStanding.PEACE && trendDelta >= 0 -> Quad(
                "Rising into calm mastery",
                "Your strongest pillar (${strongest.name}, ${strongest.score}/100) is anchoring the rest of your week with quiet consistency.",
                "Even holding steady keeps your habits compounding, though overlooking ${weakest.name.lowercase()} (${weakest.score}/100) can slowly introduce complacency.",
                "Nudging ${weakest.name.lowercase()} up by 15% turns good balance into effortless, long-term steadiness."
            )
            standing == LifeStanding.PEACE -> Quad(
                "Steady beside the still lake",
                "Your foundation is strong (${overall}/100), with a slight recent cool-off (${trendDelta} pts) worth noticing early.",
                "Small dips left unattended gradually erode sleep, focus, and daily clarity over the next month.",
                "Protecting one rest boundary and tomorrow's Sacred Task quickly restores upward momentum."
            )
            standing == LifeStanding.STRUGGLING && trendDelta >= 4 -> Quad(
                "Climbing out of the mist",
                "Friction is still real, yet the last 3 days show an upward turn (+${trendDelta} pts). You are winning ground.",
                "Splitting attention across too many priorities risks pulling you back into mid-week fatigue.",
                "Concentrating on ${weakest.name.lowercase()} (${weakest.score}/100) for one week can lift you cleanly into the Peaceful zone."
            )
            standing == LifeStanding.STRUGGLING -> Quad(
                "Walking between calm and noise",
                "Your effort is sincere, but ${weakest.name.lowercase()} (${weakest.score}/100) is draining energy from your stronger habits.",
                "Repeating this pattern keeps days swinging between brief bursts of progress and tired resets.",
                "Tightening just one bottleneck — ${weakest.name.lowercase()} — stabilizes the entire week without adding stress."
            )
            else -> Quad(
                "Slow drift — still easy to turn",
                "Activity thinned over the past 7 days (${weakest.name} at ${weakest.score}/100). This is a pause, not a verdict.",
                "Waiting for motivation to return first tends to deepen overwhelm and lengthen the gap.",
                "One tiny, repeatable daily anchor breaks the inertia within 72 hours and brings you back to shore."
            )
        }

        // Card 4: State-tailored Motivation & ONE concrete next correction
        val (motivationTitle, motivationMessage, nextStepLabel, oneNextStep) = when (standing) {
            LifeStanding.PEACE -> Quad(
                "Guard the stillness you earned",
                "Calm mastery is built on ordinary days done well. Keep your standards gentle but firm so comfort never drifts into complacency.",
                "PROTECT MOMENTUM",
                when (weakest.name) {
                    "Tasks" -> "Choose tomorrow's single Sacred Task tonight and protect its first 25 minutes."
                    "Discipline" -> "Keep every core habit small enough to complete even on your busiest day."
                    "Body" -> "Lock in your bedtime 30 minutes earlier and drink 500ml of water on waking."
                    else -> "Schedule one distraction-free 30-minute reading or study block tomorrow."
                }
            )
            LifeStanding.STRUGGLING -> Quad(
                "Stay steady in the middle of the fight",
                "Facing distraction and inconsistency is real work. Stop fighting every battle at once — channel your energy into one bottleneck today.",
                "SINGLE PRIORITY CORRECTION",
                when (weakest.name) {
                    "Tasks" -> "Drop one low-value task today and finish 1 Sacred Task with a 25-minute timer."
                    "Discipline" -> "Do your single most important habit immediately after waking, before checking screens."
                    "Body" -> "Take a quiet 15-minute walk without your phone and log 500ml of water right now."
                    else -> "Run one uninterrupted 25-minute focus session on a single topic today."
                }
            )
            LifeStanding.SUNK -> Quad(
                "No guilt — just one calm breath back to shore",
                "Every monk loses rhythm sometimes. Do not carry yesterday's weight into today. Return gently with one tiny action that feels almost effortless.",
                "TINY LOW-FRICTION RESET",
                when (weakest.name) {
                    "Tasks" -> "Write down just 1 tiny 5-minute task for today and finish it now."
                    "Discipline" -> "Complete only 1 easy habit today — mark the win and let the rest wait."
                    "Body" -> "Drink one full glass of water right now and stretch gently for 3 minutes."
                    else -> "Read just 2 calm pages or sit quietly for 5 minutes with slow breathing."
                }
            )
        }

        return LifeSummaryReport(
            standing = standing,
            overallScore = overall,
            trendDelta = trendDelta,
            hasEnoughData = true,
            pillars = pillars,
            dataInsights = dataInsights,
            strongPoints = strongPoints,
            weakPoints = weakPoints,
            trajectoryTitle = trajTitle,
            trajectoryDetail = trajDetail,
            ifUnchanged = ifUnchanged,
            ifAdjusted = ifAdjusted,
            motivationTitle = motivationTitle,
            motivationMessage = motivationMessage,
            nextStepLabel = nextStepLabel,
            oneNextStep = oneNextStep
        )
    }

    private data class Quad(val a: String, val b: String, val c: String, val d: String)

    private fun safeRatio(numerator: Int, denominator: Int): Float {
        if (denominator <= 0) return 0f
        val r = numerator.toFloat() / denominator.toFloat()
        return if (r.isNaN() || r.isInfinite()) 0f else r.coerceIn(0f, 1f)
    }

    private fun computeBestActiveHabitStreak(
        todayEpoch: Long,
        activeHabits: List<HabitEntity>,
        habitLogs: List<HabitLogEntity>
    ): Int {
        if (activeHabits.isEmpty()) return 0
        val completedByHabit = habitLogs
            .filter { it.completed }
            .groupBy({ it.habitId }, { it.epochDay })
            .mapValues { it.value.toSet() }
        var best = 0
        for (habit in activeHabits) {
            val days = completedByHabit[habit.id].orEmpty()
            var streak = 0
            var cursor = if (todayEpoch in days) todayEpoch else todayEpoch - 1
            while (cursor in days && streak < 365) {
                streak++
                cursor--
            }
            if (streak > best) best = streak
        }
        return best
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
            val tScore = if (dTasks.isEmpty()) 0.35f else safeRatio(dTasks.count { it.completed }, dTasks.size)
            val hDone = habitLogs.count { it.epochDay == d && it.completed }
            val hScore = if (activeHabits.isEmpty()) 0.35f else safeRatio(hDone, activeHabits.size)
            val bDay = bodyDays.firstOrNull { it.epochDay == d }
            val bScore = if (bDay == null) 0f else {
                safeRatio(bDay.waterMl, waterGoalMl) * 0.6f +
                    if (bDay.workoutMinutes > 0) 0.4f else 0f
            }
            val fMin = sessions.filter { it.epochDay == d }.sumOf { it.durationMinutes.coerceAtLeast(0) }
            val fScore = safeRatio(fMin, focusGoalMinutes)
            total += (tScore * 25f + hScore * 30f + bScore * 25f + fScore * 20f)
        }
        val avg = total / dayCount
        return if (avg.isNaN() || avg.isInfinite()) 0 else avg.roundToInt().coerceIn(0, 100)
    }
}
