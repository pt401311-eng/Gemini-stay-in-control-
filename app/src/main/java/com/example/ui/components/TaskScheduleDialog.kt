package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val timerOptions = listOf<Int?>(null, 15, 25, 45, 60)

fun formatReminderTime(millis: Long): String {
    val zone = ZoneId.systemDefault()
    val dt = Instant.ofEpochMilli(millis).atZone(zone).toLocalDateTime()
    val today = LocalDate.now(zone)
    val timeFmt = DateTimeFormatter.ofPattern("h:mm a")
    return when (dt.toLocalDate()) {
        today -> dt.format(timeFmt)
        today.plusDays(1) -> "Tomorrow ${dt.format(timeFmt)}"
        else -> dt.format(DateTimeFormatter.ofPattern("MMM d, h:mm a"))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskScheduleDialog(
    taskTitle: String,
    initialReminderMillis: Long?,
    initialAlarmSound: Boolean,
    initialTimerMinutes: Int?,
    onDismiss: () -> Unit,
    onSave: (reminderAtMillis: Long?, alarmSoundEnabled: Boolean, timerDurationMinutes: Int?) -> Unit
) {
    val context = LocalContext.current
    val zone = ZoneId.systemDefault()
    val initialLocalTime = remember(initialReminderMillis) {
        if (initialReminderMillis != null) {
            Instant.ofEpochMilli(initialReminderMillis).atZone(zone).toLocalTime()
        } else {
            LocalTime.now(zone).plusMinutes(30)
        }
    }

    var reminderEnabled by remember { mutableStateOf(initialReminderMillis != null) }
    var alarmSoundEnabled by remember { mutableStateOf(initialAlarmSound) }
    var selectedTimer by remember { mutableStateOf(initialTimerMinutes) }
    var forceTomorrow by remember {
        mutableStateOf(
            initialReminderMillis != null &&
                Instant.ofEpochMilli(initialReminderMillis).atZone(zone).toLocalDate() > LocalDate.now(zone)
        )
    }

    val timeState = rememberTimePickerState(
        initialHour = initialLocalTime.hour,
        initialMinute = initialLocalTime.minute,
        is24Hour = false
    )

    val computeTriggerMillis: () -> Long? = {
        if (!reminderEnabled) {
            null
        } else {
            val today = LocalDate.now(zone)
            val chosenTime = LocalTime.of(timeState.hour, timeState.minute)
            var candidate = LocalDateTime.of(if (forceTomorrow) today.plusDays(1) else today, chosenTime)
            if (candidate.atZone(zone).toInstant().toEpochMilli() <= System.currentTimeMillis()) {
                candidate = candidate.plusDays(1)
            }
            candidate.atZone(zone).toInstant().toEpochMilli()
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        onSave(computeTriggerMillis(), alarmSoundEnabled, selectedTimer)
        onDismiss()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Reminder, Alarm & Timer", style = MaterialTheme.typography.titleLarge)
                Text(
                    text = taskTitle.ifBlank { "New task" },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Reminder / Alarm toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Schedule Alert", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                        Text(
                            text = if (reminderEnabled) "Notify at selected time" else "No alert set",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = reminderEnabled,
                        onCheckedChange = { reminderEnabled = it },
                        modifier = Modifier.testTag("task_reminder_switch")
                    )
                }

                if (reminderEnabled) {
                    // Quick preset buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PresetChip(
                            label = "+15m",
                            modifier = Modifier.weight(1f),
                            onClick = {
                                val t = LocalDateTime.now(zone).plusMinutes(15)
                                timeState.hour = t.hour
                                timeState.minute = t.minute
                                forceTomorrow = t.toLocalDate() > LocalDate.now(zone)
                            }
                        )
                        PresetChip(
                            label = "+1h",
                            modifier = Modifier.weight(1f),
                            onClick = {
                                val t = LocalDateTime.now(zone).plusHours(1)
                                timeState.hour = t.hour
                                timeState.minute = t.minute
                                forceTomorrow = t.toLocalDate() > LocalDate.now(zone)
                            }
                        )
                        PresetChip(
                            label = "7 AM",
                            modifier = Modifier.weight(1f),
                            onClick = {
                                timeState.hour = 7
                                timeState.minute = 0
                                forceTomorrow = LocalTime.now(zone) >= LocalTime.of(7, 0)
                            }
                        )
                    }

                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        TimeInput(state = timeState)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Alarm Sound", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text(
                                text = if (alarmSoundEnabled) "Rings with alarm tone & vibrate" else "Calm gentle reminder only",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = alarmSoundEnabled,
                            onCheckedChange = { alarmSoundEnabled = it },
                            modifier = Modifier.testTag("task_alarm_sound_switch")
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // Task Timer Duration
                MonkSectionLabel(text = "Focus Timer Preset")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    timerOptions.forEach { mins ->
                        val selected = selectedTimer == mins
                        val label = mins?.let { "${it}m" } ?: "Off"
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceContainer
                                )
                                .border(
                                    1.dp,
                                    if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outlineVariant,
                                    RoundedCornerShape(8.dp)
                                )
                                .clickable { selectedTimer = mins }
                                .padding(vertical = 8.dp)
                                .testTag("task_timer_opt_${mins ?: "off"}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (initialReminderMillis != null || initialTimerMinutes != null) {
                    OutlinedButton(
                        onClick = {
                            onSave(null, false, null)
                            onDismiss()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Clear Schedule & Timer")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trigger = computeTriggerMillis()
                    if (trigger != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        val granted = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.POST_NOTIFICATIONS
                        ) == PackageManager.PERMISSION_GRANTED
                        if (!granted) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            return@Button
                        }
                    }
                    onSave(trigger, alarmSoundEnabled, selectedTimer)
                    onDismiss()
                },
                modifier = Modifier.testTag("task_schedule_save")
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun PresetChip(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
