package com.example

import android.app.Application
import com.example.alarm.TaskAlarmScheduler
import com.example.data.MonkDatabase
import com.example.data.MonkRepository
import com.example.data.PreferencesRepository

class MonkApplication : Application() {
    lateinit var preferencesRepository: PreferencesRepository
        private set

    lateinit var monkRepository: MonkRepository
        private set

    override fun onCreate() {
        super.onCreate()
        TaskAlarmScheduler.ensureChannels(this)
        val db = MonkDatabase.getInstance(this)
        preferencesRepository = PreferencesRepository(this)
        monkRepository = MonkRepository(this, db, db.monkDao(), preferencesRepository)
    }
}
