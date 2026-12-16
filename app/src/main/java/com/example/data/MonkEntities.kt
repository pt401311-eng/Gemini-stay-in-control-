package com.example.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

// ────────────────────────── ENUMS ──────────────────────────

@Serializable
enum class CaptureTarget(val label: String) {
    TASK("Task"),
    HABIT("Habit"),
    NOTE("Note")
}

@Serializable
enum class HabitFrequency(val label: String) {
    DAILY("Daily"),
    WEEKLY("Weekly")
}

@Serializable
enum class ImpulseTrigger(val label: String) {
    STRESS("Stress"),
    BOREDOM("Boredom"),
    FATIGUE("Fatigue"),
    ENVIRONMENT("Environment"),
    OTHER("Other")
}

@Serializable
enum class BreathingPattern(
    val label: String,
    val inhaleSec: Int,
    val holdAfterInhaleSec: Int,
    val exhaleSec: Int,
    val holdAfterExhaleSec: Int
) {
    BOX("Box 4-4-4-4", 4, 4, 4, 4),
    CALMING("Calming 4-7-8", 4, 7, 8, 0)
}

@Serializable
enum class LearningKind(val label: String) {
    BOOK("Book"),
    COURSE("Course")
}

@Serializable
enum class FocusMode(val label: String) {
    FOCUS("Focus"),
    READING("Reading"),
    BREATHING("Breathing")
}

@Serializable
enum class GoalHorizon(val label: String) {
    DAYS_30("30 Days"),
    DAYS_90("90 Days"),
    YEAR("1 Year")
}

// ────────────────────────── 1. SANCTUARY ──────────────────────────

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val notes: String = "",
    val isSacred: Boolean = false,
    val completed: Boolean = false,
    val dropped: Boolean = false,
    val scheduledEpochDay: Long,
    val completedAtMillis: Long? = null,
    val sortOrder: Int = 0,
    val reminderAtMillis: Long? = null,
    val alarmSoundEnabled: Boolean = false,
    val timerDurationMinutes: Int? = null
)

@Entity(tableName = "day_reflections")
data class DayReflectionEntity(
    @PrimaryKey val epochDay: Long,
    val takeaway: String = "",
    val carriedCount: Int = 0,
    val droppedCount: Int = 0,
    val closedAtMillis: Long = System.currentTimeMillis()
)

// ────────────────────────── 2. DISCIPLINE ──────────────────────────

@Entity(tableName = "habits")
data class HabitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val note: String = "",
    val frequency: String = HabitFrequency.DAILY.name,
    val targetPerWeek: Int = 7,
    val scheduledDaysMask: Int = ALL_DAYS_MASK,
    val archived: Boolean = false,
    val createdAtEpochDay: Long = 0L
) {
    companion object {
        const val ALL_DAYS_MASK: Int = 0b11111110 // ISO Mon(1)..Sun(7)
    }
}

@Entity(
    tableName = "habit_logs",
    primaryKeys = ["habitId", "epochDay"],
    foreignKeys = [
        ForeignKey(
            entity = HabitEntity::class,
            parentColumns = ["id"],
            childColumns = ["habitId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("habitId"), Index("epochDay")]
)
data class HabitLogEntity(
    val habitId: Long,
    val epochDay: Long,
    val completed: Boolean = true,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "impulse_trackers")
data class ImpulseTrackerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val cleanSinceMillis: Long,
    val longestStreakDays: Int = 0,
    val archived: Boolean = false
)

@Entity(
    tableName = "impulse_resets",
    foreignKeys = [
        ForeignKey(
            entity = ImpulseTrackerEntity::class,
            parentColumns = ["id"],
            childColumns = ["trackerId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("trackerId")]
)
data class ImpulseResetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val trackerId: Long,
    val epochDay: Long,
    val occurredAtMillis: Long,
    val trigger: String,
    val resetAction: String,
    val note: String = ""
)

// ────────────────────────── 3. BODY ──────────────────────────

@Entity(tableName = "body_days")
data class BodyDayEntity(
    @PrimaryKey val epochDay: Long,
    val waterMl: Int = 0,
    val waterGoalMl: Int = 2500,
    val workoutMinutes: Int = 0,
    val workoutNote: String = "",
    val sleepHours: Float = 0f,
    val sleepQuality: Int = 0 // 0 = unset, 1..5
)

@Entity(tableName = "body_measurements")
data class BodyMeasurementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val epochDay: Long,
    val metric: String,
    val value: Float,
    val unit: String,
    val note: String = ""
)

// ────────────────────────── 4. MIND ──────────────────────────

@Entity(tableName = "books_courses")
data class BookCourseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val authorOrSource: String = "",
    val kind: String = LearningKind.BOOK.name,
    val loggedMinutes: Int = 0,
    val targetMinutes: Int = 300,
    val completed: Boolean = false,
    val notes: String = ""
)

@Entity(tableName = "skills")
data class SkillEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val loggedMinutes: Int = 0,
    val targetMinutes: Int = 600,
    val notes: String = ""
)

@Entity(tableName = "focus_sessions")
data class FocusSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val epochDay: Long,
    val durationMinutes: Int,
    val mode: String = FocusMode.FOCUS.name,
    val linkedBookId: Long? = null,
    val linkedSkillId: Long? = null,
    val completedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val content: String,
    val tag: String = "General",
    val updatedAtMillis: Long = System.currentTimeMillis()
)

// ────────────────────────── 5. PATH ──────────────────────────

@Entity(tableName = "goals")
data class GoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val description: String = "",
    val horizon: String = GoalHorizon.DAYS_90.name,
    val linkedHabitId: Long? = null,
    val progressPercent: Int = 0,
    val completed: Boolean = false,
    val createdAtEpochDay: Long = 0L
)

@Entity(tableName = "wins")
data class WinEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val detail: String = "",
    val epochDay: Long
)

@Entity(tableName = "weekly_assessments")
data class WeeklyAssessmentEntity(
    @PrimaryKey val weekStartEpochDay: Long,
    val disciplineScore: Int,
    val bodyScore: Int,
    val mindScore: Int,
    val reflection: String = "",
    val nextWeekFocus: String = "",
    val savedAtMillis: Long = System.currentTimeMillis()
)

// ────────────────────────── JSON BACKUP VAULT ──────────────────────────

@Serializable
data class BackupTask(
    val id: Long,
    val title: String,
    val notes: String = "",
    val isSacred: Boolean = false,
    val completed: Boolean = false,
    val dropped: Boolean = false,
    val scheduledEpochDay: Long,
    val completedAtMillis: Long? = null,
    val sortOrder: Int = 0,
    val reminderAtMillis: Long? = null,
    val alarmSoundEnabled: Boolean = false,
    val timerDurationMinutes: Int? = null
)

@Serializable
data class BackupReflection(
    val epochDay: Long,
    val takeaway: String = "",
    val carriedCount: Int = 0,
    val droppedCount: Int = 0,
    val closedAtMillis: Long = 0L
)

@Serializable
data class BackupHabit(
    val id: Long,
    val title: String,
    val note: String = "",
    val frequency: String = HabitFrequency.DAILY.name,
    val targetPerWeek: Int = 7,
    val scheduledDaysMask: Int = HabitEntity.ALL_DAYS_MASK,
    val archived: Boolean = false,
    val createdAtEpochDay: Long = 0L
)

@Serializable
data class BackupHabitLog(
    val habitId: Long,
    val epochDay: Long,
    val completed: Boolean = true,
    val updatedAtMillis: Long = 0L
)

@Serializable
data class BackupImpulseTracker(
    val id: Long,
    val title: String,
    val cleanSinceMillis: Long,
    val longestStreakDays: Int = 0,
    val archived: Boolean = false
)

@Serializable
data class BackupImpulseReset(
    val id: Long,
    val trackerId: Long,
    val epochDay: Long,
    val occurredAtMillis: Long,
    val trigger: String,
    val resetAction: String,
    val note: String = ""
)

@Serializable
data class BackupBodyDay(
    val epochDay: Long,
    val waterMl: Int = 0,
    val waterGoalMl: Int = 2500,
    val workoutMinutes: Int = 0,
    val workoutNote: String = "",
    val sleepHours: Float = 0f,
    val sleepQuality: Int = 0
)

@Serializable
data class BackupMeasurement(
    val id: Long,
    val epochDay: Long,
    val metric: String,
    val value: Float,
    val unit: String,
    val note: String = ""
)

@Serializable
data class BackupBookCourse(
    val id: Long,
    val title: String,
    val authorOrSource: String = "",
    val kind: String = LearningKind.BOOK.name,
    val loggedMinutes: Int = 0,
    val targetMinutes: Int = 300,
    val completed: Boolean = false,
    val notes: String = ""
)

@Serializable
data class BackupSkill(
    val id: Long,
    val name: String,
    val loggedMinutes: Int = 0,
    val targetMinutes: Int = 600,
    val notes: String = ""
)

@Serializable
data class BackupFocusSession(
    val id: Long,
    val epochDay: Long,
    val durationMinutes: Int,
    val mode: String = FocusMode.FOCUS.name,
    val linkedBookId: Long? = null,
    val linkedSkillId: Long? = null,
    val completedAtMillis: Long = 0L
)

@Serializable
data class BackupNote(
    val id: Long,
    val title: String,
    val content: String,
    val tag: String = "General",
    val updatedAtMillis: Long = 0L
)

@Serializable
data class BackupGoal(
    val id: Long,
    val title: String,
    val description: String = "",
    val horizon: String = GoalHorizon.DAYS_90.name,
    val linkedHabitId: Long? = null,
    val progressPercent: Int = 0,
    val completed: Boolean = false,
    val createdAtEpochDay: Long = 0L
)

@Serializable
data class BackupWin(
    val id: Long,
    val title: String,
    val detail: String = "",
    val epochDay: Long
)

@Serializable
data class BackupWeeklyAssessment(
    val weekStartEpochDay: Long,
    val disciplineScore: Int,
    val bodyScore: Int,
    val mindScore: Int,
    val reflection: String = "",
    val nextWeekFocus: String = "",
    val savedAtMillis: Long = 0L
)

@Serializable
data class MonkBackupPayload(
    val app: String = "LIFE OF MONK",
    val version: Int = 1,
    val exportedAtMillis: Long = System.currentTimeMillis(),
    val tasks: List<BackupTask> = emptyList(),
    val reflections: List<BackupReflection> = emptyList(),
    val habits: List<BackupHabit> = emptyList(),
    val habitLogs: List<BackupHabitLog> = emptyList(),
    val impulseTrackers: List<BackupImpulseTracker> = emptyList(),
    val impulseResets: List<BackupImpulseReset> = emptyList(),
    val bodyDays: List<BackupBodyDay> = emptyList(),
    val measurements: List<BackupMeasurement> = emptyList(),
    val books: List<BackupBookCourse> = emptyList(),
    val skills: List<BackupSkill> = emptyList(),
    val focusSessions: List<BackupFocusSession> = emptyList(),
    val notes: List<BackupNote> = emptyList(),
    val goals: List<BackupGoal> = emptyList(),
    val wins: List<BackupWin> = emptyList(),
    val assessments: List<BackupWeeklyAssessment> = emptyList()
)
