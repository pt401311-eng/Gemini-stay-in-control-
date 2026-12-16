package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.AlarmOn
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.NightlightRound
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BoxSize
import com.example.data.CaptureTarget
import com.example.data.PageKey
import com.example.data.PageLayoutDefaults
import com.example.data.TaskEntity
import com.example.ui.components.CustomizablePageContainer
import com.example.ui.components.MonkCheckBox
import com.example.ui.components.MonkPanel
import com.example.ui.components.MonkScoreBreakdownRow
import com.example.ui.components.MonkScoreRing
import com.example.ui.components.MonkSectionLabel
import com.example.ui.components.PageCustomizerCallbacks
import com.example.ui.components.SadhnaHillBanner
import com.example.ui.components.TaskScheduleDialog
import com.example.ui.components.ThinProgressBar
import com.example.ui.components.formatReminderTime
import com.example.ui.viewmodel.FocusTimerState
import com.example.ui.viewmodel.MonkUiState

@Composable
fun SanctuaryScreen(
    state: MonkUiState,
    focusTimer: FocusTimerState,
    editMode: Boolean,
    customizerCallbacks: PageCustomizerCallbacks,
    onQuickCapture: (CaptureTarget, String, Boolean, Long?, Boolean, Int?) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onUpdateTaskSchedule: (TaskEntity, Long?, Boolean, Int?) -> Unit,
    onStartTaskTimer: (TaskEntity, Int?) -> Unit,
    onToggleFocusTimer: () -> Unit,
    onClearTaskTimer: () -> Unit,
    onPromoteSacred: (TaskEntity) -> Unit,
    onDropTask: (TaskEntity) -> Unit,
    onCloseDay: (takeaway: String, carryIds: Set<Long>, dropIds: Set<Long>) -> Unit,
    onOpenMonkView: () -> Unit,
    modifier: Modifier = Modifier
) {
    var captureText by remember { mutableStateOf("") }
    var captureTarget by remember { mutableStateOf(CaptureTarget.TASK) }
    var pendingReminderMillis by remember { mutableStateOf<Long?>(null) }
    var pendingAlarmSound by remember { mutableStateOf(false) }
    var pendingTimerMinutes by remember { mutableStateOf<Int?>(null) }
    var showCaptureScheduleDialog by remember { mutableStateOf(false) }
    var editingScheduleTask by remember { mutableStateOf<TaskEntity?>(null) }
    var showCloseDayDialog by remember { mutableStateOf(false) }

    val boxes = state.prefs.layoutFor(PageKey.SANCTUARY)

    CustomizablePageContainer(
        page = PageKey.SANCTUARY,
        boxes = boxes,
        editMode = editMode,
        habits = state.habits,
        doneHabitIdsToday = state.doneHabitIdsToday,
        callbacks = customizerCallbacks,
        modifier = modifier,
        headerContent = if (focusTimer.running || focusTimer.linkedTaskId != null) {
            {
                val mins = focusTimer.remainingSeconds / 60
                val secs = focusTimer.remainingSeconds % 60
                val ratio = if (focusTimer.totalSeconds <= 0) 0f else {
                    1f - (focusTimer.remainingSeconds.toFloat() / focusTimer.totalSeconds)
                }
                MonkPanel(highlighted = true, contentPadding = 14.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            MonkSectionLabel(text = if (focusTimer.running) "Active Timer" else "Paused Timer")
                            Text(
                                text = focusTimer.linkedTaskTitle ?: "${focusTimer.mode.label} session",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1
                            )
                        }
                        Text(
                            text = "%02d:%02d".format(mins, secs),
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 10.dp)
                        )
                        IconButton(onClick = onClearTaskTimer) {
                            Icon(Icons.Outlined.Close, contentDescription = "Close active timer", modifier = Modifier.size(18.dp))
                        }
                    }
                    ThinProgressBar(progress = ratio)
                    Button(onClick = onToggleFocusTimer, modifier = Modifier.fillMaxWidth()) {
                        Text(if (focusTimer.running) "Pause Timer" else "Resume Timer")
                    }
                }
            }
        } else null
    ) { box, pad, minH ->
        val title = PageLayoutDefaults.titleFor(PageKey.SANCTUARY, box)
        when (box.id) {
            "banner" -> {
                val h = when (box.size) {
                    BoxSize.SMALL -> 108.dp
                    BoxSize.MEDIUM -> 160.dp
                    BoxSize.LARGE -> 236.dp
                }
                SadhnaHillBanner(
                    isMonkView = false,
                    height = h,
                    showOverline = box.shows("overline"),
                    showQuote = box.shows("quote")
                )
            }
            "score" -> {
                val ringSize = when (box.size) {
                    BoxSize.SMALL -> 68.dp
                    BoxSize.MEDIUM -> 88.dp
                    BoxSize.LARGE -> 104.dp
                }
                MonkPanel(contentPadding = pad, minHeight = minH) {
                    if (box.shows("ring") || box.shows("breakdown")) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            if (box.shows("ring")) {
                                MonkScoreRing(score = state.score, size = ringSize)
                            }
                            if (box.shows("breakdown")) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    MonkSectionLabel(
                                        text = title,
                                        trailing = "${state.totalFocusMinutesToday}m"
                                    )
                                    MonkScoreBreakdownRow(score = state.score)
                                }
                            }
                        }
                    } else {
                        MonkSectionLabel(text = title, trailing = "${state.score.total}/100")
                    }
                    if (box.shows("summary") || box.shows("monk_button")) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (box.shows("summary")) {
                                Text(
                                    text = "Habits ${state.doneHabitIdsToday.size}/${state.habits.size} · Water ${state.bodyToday?.waterMl ?: 0}ml",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                            } else {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                            if (box.shows("monk_button")) {
                                TextButton(onClick = onOpenMonkView) {
                                    Text("Monk View")
                                }
                            }
                        }
                    }
                }
            }
            "sacred_task" -> {
                MonkPanel(highlighted = true, contentPadding = pad, minHeight = minH) {
                    MonkSectionLabel(text = title, trailing = "Primary")
                    val sacred = state.sacredTask
                    if (sacred == null) {
                        Text(
                            text = "Choose one meaningful task to anchor the day.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            MonkCheckBox(
                                checked = sacred.completed,
                                contentDescription = "Toggle sacred task",
                                onClick = { onToggleTask(sacred) },
                                modifier = Modifier.testTag("sacred_task_toggle")
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = sacred.title,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (sacred.completed) MaterialTheme.colorScheme.onSurfaceVariant
                                    else MaterialTheme.colorScheme.onSurface,
                                    textDecoration = if (sacred.completed) TextDecoration.LineThrough else TextDecoration.None
                                )
                                if (box.shows("schedule")) {
                                    TaskScheduleSummary(task = sacred)
                                }
                                if (box.shows("notes") && sacred.notes.isNotBlank()) {
                                    Text(
                                        text = sacred.notes,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (!sacred.completed && box.shows("timer_btn")) {
                                IconButton(
                                    onClick = { onStartTaskTimer(sacred, sacred.timerDurationMinutes) },
                                    modifier = Modifier.testTag("sacred_task_timer")
                                ) {
                                    Icon(
                                        Icons.Outlined.Timer,
                                        contentDescription = stringResource(R.string.cd_start_task_timer),
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            if (!sacred.completed && box.shows("alarm_btn")) {
                                IconButton(
                                    onClick = { editingScheduleTask = sacred },
                                    modifier = Modifier.testTag("sacred_task_alarm")
                                ) {
                                    Icon(
                                        if (sacred.reminderAtMillis != null) Icons.Outlined.AlarmOn else Icons.Outlined.Alarm,
                                        contentDescription = stringResource(R.string.cd_schedule_task),
                                        tint = if (sacred.reminderAtMillis != null) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
            "quick_capture" -> {
                MonkPanel(contentPadding = pad, minHeight = minH) {
                    MonkSectionLabel(text = title)
                    if (box.shows("target_tabs")) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CaptureTarget.entries.forEach { target ->
                                val selected = captureTarget == target
                                Box(
                                    modifier = Modifier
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
                                        .clickable { captureTarget = target }
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                        .testTag("capture_target_${target.name.lowercase()}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = target.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedTextField(
                            value = captureText,
                            onValueChange = { captureText = it.take(140) },
                            placeholder = {
                                Text(
                                    when (captureTarget) {
                                        CaptureTarget.TASK -> "Add a task for today..."
                                        CaptureTarget.HABIT -> "Add a daily discipline habit..."
                                        CaptureTarget.NOTE -> "Capture a quiet thought..."
                                    }
                                )
                            },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_capture_input")
                        )
                        if (captureTarget == CaptureTarget.TASK && box.shows("schedule_btn")) {
                            IconButton(
                                onClick = { showCaptureScheduleDialog = true },
                                modifier = Modifier.testTag("quick_capture_schedule")
                            ) {
                                val hasSchedule = pendingReminderMillis != null || pendingTimerMinutes != null
                                Icon(
                                    imageVector = if (hasSchedule) Icons.Outlined.NotificationsActive else Icons.Outlined.Alarm,
                                    contentDescription = stringResource(R.string.cd_schedule_task),
                                    tint = if (hasSchedule) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    if (captureTarget == CaptureTarget.TASK && (pendingReminderMillis != null || pendingTimerMinutes != null)) {
                        val parts = buildList {
                            pendingReminderMillis?.let { ms ->
                                add("${if (pendingAlarmSound) "Alarm" else "Reminder"} · ${formatReminderTime(ms)}")
                            }
                            pendingTimerMinutes?.let { add("${it}m timer") }
                        }
                        Text(
                            text = parts.joinToString("  •  "),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                if (captureText.isNotBlank()) {
                                    onQuickCapture(
                                        captureTarget,
                                        captureText,
                                        false,
                                        if (captureTarget == CaptureTarget.TASK) pendingReminderMillis else null,
                                        if (captureTarget == CaptureTarget.TASK) pendingAlarmSound else false,
                                        if (captureTarget == CaptureTarget.TASK) pendingTimerMinutes else null
                                    )
                                    captureText = ""
                                    pendingReminderMillis = null
                                    pendingAlarmSound = false
                                    pendingTimerMinutes = null
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_capture_save")
                        ) {
                            Text("Save")
                        }
                        if (captureTarget == CaptureTarget.TASK && box.shows("set_sacred_btn")) {
                            OutlinedButton(
                                onClick = {
                                    if (captureText.isNotBlank()) {
                                        onQuickCapture(
                                            CaptureTarget.TASK,
                                            captureText,
                                            true,
                                            pendingReminderMillis,
                                            pendingAlarmSound,
                                            pendingTimerMinutes
                                        )
                                        captureText = ""
                                        pendingReminderMillis = null
                                        pendingAlarmSound = false
                                        pendingTimerMinutes = null
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Set Sacred")
                            }
                        }
                    }
                }
            }
            "secondary_tasks" -> {
                val visibleTasks = if (box.shows("completed")) state.secondaryTasks
                else state.secondaryTasks.filter { !it.completed }

                MonkPanel(contentPadding = pad, minHeight = minH) {
                    MonkSectionLabel(
                        text = title,
                        trailing = "${state.secondaryTasks.count { it.completed }}/${state.secondaryTasks.size}"
                    )
                    if (visibleTasks.isEmpty()) {
                        Text(
                            text = "No tasks queued here. Keep today light and deliberate.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        visibleTasks.forEachIndexed { idx, task ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                MonkCheckBox(
                                    checked = task.completed,
                                    contentDescription = "Toggle ${task.title}",
                                    onClick = { onToggleTask(task) }
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = task.title,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = if (task.completed) MaterialTheme.colorScheme.onSurfaceVariant
                                        else MaterialTheme.colorScheme.onSurface,
                                        textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None
                                    )
                                    if (box.shows("schedule")) {
                                        TaskScheduleSummary(task = task)
                                    }
                                }
                                if (!task.completed && box.shows("timer_btn")) {
                                    IconButton(onClick = { onStartTaskTimer(task, task.timerDurationMinutes) }) {
                                        Icon(
                                            Icons.Outlined.Timer,
                                            contentDescription = stringResource(R.string.cd_start_task_timer),
                                            tint = if (task.timerDurationMinutes != null) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                if (!task.completed && box.shows("alarm_btn")) {
                                    IconButton(onClick = { editingScheduleTask = task }) {
                                        Icon(
                                            if (task.reminderAtMillis != null) Icons.Outlined.AlarmOn else Icons.Outlined.Alarm,
                                            contentDescription = stringResource(R.string.cd_schedule_task),
                                            tint = if (task.reminderAtMillis != null) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                if (!task.completed && box.shows("promote_btn")) {
                                    IconButton(onClick = { onPromoteSacred(task) }) {
                                        Icon(
                                            Icons.Outlined.StarOutline,
                                            contentDescription = "Promote to Sacred Task",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                IconButton(onClick = { onDropTask(task) }) {
                                    Icon(
                                        Icons.Outlined.Close,
                                        contentDescription = "Drop task",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            if (idx < visibleTasks.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                            }
                        }
                    }
                }
            }
            "close_day" -> {
                MonkPanel(contentPadding = pad, minHeight = minH) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            MonkSectionLabel(text = title)
                            if (box.shows("takeaway")) {
                                val reflection = state.todayReflection
                                Text(
                                    text = if (reflection != null && reflection.takeaway.isNotBlank()) {
                                        "Takeaway: ${reflection.takeaway}"
                                    } else {
                                        "Carry forward what matters, drop the rest."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (box.shows("button")) {
                            Spacer(modifier = Modifier.size(8.dp))
                            OutlinedButton(
                                onClick = { showCloseDayDialog = true },
                                modifier = Modifier.testTag("open_close_day_button")
                            ) {
                                Icon(Icons.Outlined.NightlightRound, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.size(4.dp))
                                Text(if (state.todayReflection != null) "Review" else "Close")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCaptureScheduleDialog) {
        TaskScheduleDialog(
            taskTitle = captureText.ifBlank { "New task" },
            initialReminderMillis = pendingReminderMillis,
            initialAlarmSound = pendingAlarmSound,
            initialTimerMinutes = pendingTimerMinutes,
            onDismiss = { showCaptureScheduleDialog = false },
            onSave = { ms, isAlarm, mins ->
                pendingReminderMillis = ms
                pendingAlarmSound = isAlarm
                pendingTimerMinutes = mins
            }
        )
    }

    editingScheduleTask?.let { task ->
        TaskScheduleDialog(
            taskTitle = task.title,
            initialReminderMillis = task.reminderAtMillis,
            initialAlarmSound = task.alarmSoundEnabled,
            initialTimerMinutes = task.timerDurationMinutes,
            onDismiss = { editingScheduleTask = null },
            onSave = { ms, isAlarm, mins ->
                onUpdateTaskSchedule(task, ms, isAlarm, mins)
            }
        )
    }

    if (showCloseDayDialog) {
        val openTasks = state.todayTasks.filter { !it.completed && !it.dropped }
        var carryIds by remember(openTasks) { mutableStateOf(openTasks.map { it.id }.toSet()) }
        var dropIds by remember(openTasks) { mutableStateOf(emptySet<Long>()) }
        var takeaway by remember(state.todayReflection) {
            mutableStateOf(state.todayReflection?.takeaway ?: "")
        }

        AlertDialog(
            onDismissRequest = { showCloseDayDialog = false },
            title = { Text("Close Day Ritual") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (openTasks.isNotEmpty()) {
                        Text(
                            text = "Unfinished tasks — check to carry to tomorrow (unchecked will be dropped):",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        openTasks.forEach { task ->
                            val willCarry = task.id in carryIds
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (willCarry) {
                                            carryIds = carryIds - task.id
                                            dropIds = dropIds + task.id
                                        } else {
                                            dropIds = dropIds - task.id
                                            carryIds = carryIds + task.id
                                        }
                                    },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = willCarry,
                                    onCheckedChange = { checked ->
                                        if (checked) {
                                            carryIds = carryIds + task.id
                                            dropIds = dropIds - task.id
                                        } else {
                                            carryIds = carryIds - task.id
                                            dropIds = dropIds + task.id
                                        }
                                    }
                                )
                                Text(task.title, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            }
                        }
                    } else {
                        Text("All tasks for today are complete. Well kept.", style = MaterialTheme.typography.bodyMedium)
                    }
                    OutlinedTextField(
                        value = takeaway,
                        onValueChange = { takeaway = it.take(500) },
                        label = { Text("One takeaway from today") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onCloseDay(takeaway, carryIds, dropIds)
                    showCloseDayDialog = false
                }) { Text("Close Day") }
            },
            dismissButton = {
                TextButton(onClick = { showCloseDayDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun TaskScheduleSummary(task: TaskEntity) {
    val parts = buildList {
        task.reminderAtMillis?.let { ms ->
            add("${if (task.alarmSoundEnabled) "Alarm" else "Reminder"} · ${formatReminderTime(ms)}")
        }
        task.timerDurationMinutes?.let { add("${it}m timer") }
    }
    if (parts.isNotEmpty()) {
        Text(
            text = parts.joinToString("  •  "),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary
        )
    }
}
