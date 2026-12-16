package com.example.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.MonkDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val dao = MonkDatabase.getInstance(context).monkDao()
                val active = dao.getActiveReminderTasks(System.currentTimeMillis())
                active.forEach { task -> TaskAlarmScheduler.schedule(context, task) }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
