package com.example.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.example.data.MonkDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class TaskAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getLongExtra(TaskAlarmScheduler.EXTRA_TASK_ID, -1L)
        if (taskId <= 0L) return

        when (intent.action) {
            TaskAlarmScheduler.ACTION_FIRE -> {
                val title = intent.getStringExtra(TaskAlarmScheduler.EXTRA_TASK_TITLE) ?: "Scheduled task"
                val isAlarm = intent.getBooleanExtra(TaskAlarmScheduler.EXTRA_IS_ALARM, false)
                TaskAlarmScheduler.showFiredNotification(context, taskId, title, isAlarm)
            }
            TaskAlarmScheduler.ACTION_DISMISS -> {
                NotificationManagerCompat.from(context)
                    .cancel(TaskAlarmScheduler.notificationIdFor(taskId))
            }
            TaskAlarmScheduler.ACTION_MARK_DONE -> {
                NotificationManagerCompat.from(context)
                    .cancel(TaskAlarmScheduler.notificationIdFor(taskId))
                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val dao = MonkDatabase.getInstance(context).monkDao()
                        dao.getTaskById(taskId)?.let { task ->
                            dao.updateTask(
                                task.copy(
                                    completed = true,
                                    completedAtMillis = System.currentTimeMillis(),
                                    reminderAtMillis = null
                                )
                            )
                        }
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
        }
    }
}
