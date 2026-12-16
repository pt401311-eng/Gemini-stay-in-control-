package com.example.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
enum class HabitCategory(val displayName: String) {
    MIND("Mind"),
    BODY("Body"),
    FOCUS("Focus"),
    GROWTH("Growth"),
    REST("Rest")
}

@Serializable
enum class TimeOfDaySlot(val displayName: String) {
    MORNING("Morning"),
    AFTERNOON("Afternoon"),
    EVENING("Evening"),
    ANYTIME("Anytime")
}

@Serializable
enum class HabitGoalType(val displayName: String) {
    CHECK("Check-in"),
    COUNT("Target count")
}

@Serializable
enum class HabitIconKey {
    WATER,
    MEDITATE,
    WALK,
    BOOK,
    JOURNAL,
    SLEEP,
    STRETCH,
    WORKOUT,
    LEAF,
    SUN,
    HEART,
    SPARK,
    TIMER,
    MUSIC,
    APPLE
}

/**
 * Room entity representing a user habit.
 * scheduledDaysMask uses bits 1..7 corresponding to DayOfWeek.value (Monday=1 .. Sunday=7).
 * Default 0b11111110 (254) represents all 7 days active.
 */
@Entity(tableName = "habits")
data class HabitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val note: String = "",
    val category: String = HabitCategory.MIND.name,
    val timeOfDay: String = TimeOfDaySlot.ANYTIME.name,
    val goalType: String = HabitGoalType.CHECK.name,
    val targetCount: Int = 1,
    val unit: String = "",
    val iconKey: String = HabitIconKey.LEAF.name,
    val scheduledDaysMask: Int = ALL_DAYS_MASK,
    val sortOrder: Int = 0,
    val archived: Boolean = false,
    val createdAtEpochDay: Long = 0L
) {
    companion object {
        const val ALL_DAYS_MASK: Int = 0b11111110 // bits 1..7 set

        fun maskForDays(days: Set<Int>): Int {
            var mask = 0
            days.filter { it in 1..7 }.forEach { day -> mask = mask or (1 shl day) }
            return if (mask == 0) ALL_DAYS_MASK else mask
        }

        fun isScheduledOn(mask: Int, isoDayOfWeek: Int): Boolean {
            if (mask == 0) return true
            return (mask and (1 shl isoDayOfWeek)) != 0
        }

        fun daysFromMask(mask: Int): Set<Int> {
            return (1..7).filter { isScheduledOn(mask, it) }.toSet()
        }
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
    val progress: Int,
    val completed: Boolean,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Serializable
data class BackupHabit(
    val id: Long,
    val title: String,
    val note: String = "",
    val category: String = HabitCategory.MIND.name,
    val timeOfDay: String = TimeOfDaySlot.ANYTIME.name,
    val goalType: String = HabitGoalType.CHECK.name,
    val targetCount: Int = 1,
    val unit: String = "",
    val iconKey: String = HabitIconKey.LEAF.name,
    val scheduledDaysMask: Int = HabitEntity.ALL_DAYS_MASK,
    val sortOrder: Int = 0,
    val archived: Boolean = false,
    val createdAtEpochDay: Long = 0L
)

@Serializable
data class BackupLog(
    val habitId: Long,
    val epochDay: Long,
    val progress: Int,
    val completed: Boolean,
    val updatedAtMillis: Long = 0L
)

@Serializable
data class BackupPayload(
    val version: Int = 1,
    val exportedAtMillis: Long = System.currentTimeMillis(),
    val habits: List<BackupHabit>,
    val logs: List<BackupLog>
)
