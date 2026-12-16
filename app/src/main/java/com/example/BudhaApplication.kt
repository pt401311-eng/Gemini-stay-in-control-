package com.example

import android.app.Application
import com.example.data.BudhaDatabase
import com.example.data.HabitRepository
import com.example.data.PreferencesRepository
import com.example.reminders.ReminderScheduler

class BudhaApplication : Application() {
    lateinit var preferencesRepository: PreferencesRepository
        private set

    lateinit var habitRepository: HabitRepository
        private set

    override fun onCreate() {
        super.onCreate()
        ReminderScheduler.ensureChannel(this)
        val database = BudhaDatabase.getInstance(this)
        preferencesRepository = PreferencesRepository(this)
        habitRepository = HabitRepository(database.habitDao(), preferencesRepository)
    }
}
