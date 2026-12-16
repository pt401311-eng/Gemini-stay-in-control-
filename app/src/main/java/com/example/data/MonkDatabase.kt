package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        TaskEntity::class,
        DayReflectionEntity::class,
        HabitEntity::class,
        HabitLogEntity::class,
        ImpulseTrackerEntity::class,
        ImpulseResetEntity::class,
        BodyDayEntity::class,
        BodyMeasurementEntity::class,
        BookCourseEntity::class,
        SkillEntity::class,
        FocusSessionEntity::class,
        NoteEntity::class,
        GoalEntity::class,
        WinEntity::class,
        WeeklyAssessmentEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class MonkDatabase : RoomDatabase() {
    abstract fun monkDao(): MonkDao

    companion object {
        @Volatile
        private var instance: MonkDatabase? = null

        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasks ADD COLUMN reminderAtMillis INTEGER")
                db.execSQL("ALTER TABLE tasks ADD COLUMN alarmSoundEnabled INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE tasks ADD COLUMN timerDurationMinutes INTEGER")
            }
        }

        fun getInstance(context: Context): MonkDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    MonkDatabase::class.java,
                    "life_of_monk.db"
                ).addMigrations(MIGRATION_1_2)
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
