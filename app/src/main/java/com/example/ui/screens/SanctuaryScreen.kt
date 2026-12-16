package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.AlarmOn
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.NightlightRound
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BoxSize
import com.example.data.CaptureTarget
import com.example.data.PageKey
import com.example.data.PageLayoutDefaults
import com.example.data.TaskEntity
import com.example.domain.TaskSmartParser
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
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

private enum class TaskDateFilter(val label: String) {
    TODAY("Today"),
    TOMORROW("Tomorrow"),
    ALL("All")
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun SanctuaryScreen(
    state: MonkUiState,
    focusTimer: FocusTimerState,
    editMode: Boolean,
    customizerCallbacks: PageCustomizerCallbacks,
    onQuickCapture: (CaptureTarget, String, Boolean, Long?, Boolean, Int?) -> Unit,
    onAddSmartTask: (String, String, LocalDate, Long?, Boolean, Boolean) -> Unit,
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
    var captureNote by remember { mutableStateOf("") }
    var captureNoteExpanded by remember { mutableStateOf(false) }
    var captureTarget by remember { mutableStateOf(CaptureTarget.TASK) }
    var manualCaptureDate by remember { mutableStateOf<LocalDate?>(null) }
    var pendingReminderMillis by remember { mutableStateOf<Long?>(null) }
    var pendingAlarmSound by remember { mutableStateOf(false) }
    var pendingTimerMinutes by remember { mutableStateOf<Int?>(null) }
    var showCaptureScheduleDialog by remember { mutableStateOf(false) }
    var showCaptureDatePicker by remember { mutableStateOf(false) }
    var editingScheduleTask by remember { mutableStateOf<TaskEntity?>(null) }
    var showCloseDayDialog by remember { mutableStateOf(false) }
    var dateFilter by remember { mutableStateOf(TaskDateFilter.TODAY) }

    val parsedCapture = remember(captureText, state.today, captureTarget) {
        if (captureTarget == CaptureTarget.TASK) TaskSmartParser.parse(captureText, state.today)
        else TaskSmartParser.parse("")
    }
    val effectiveCaptureDate = manualCaptureDate ?: parsedCapture.detectedDate ?: state.today

    fun saveCapture(sacred: Boolean) {
        if (captureText.isBlank()) return
        if (captureTarget == CaptureTarget.TASK) {
            val detectedMillis = parsedCapture.detectedHour?.let { h ->
                val m = parsedCapture.detectedMinute ?: 0
                ZonedDateTime.of(effectiveCaptureDate, LocalTime.of(h, m), ZoneId.systemDefault())
                    .toInstant().toEpochMilli()
                    .takeIf { it > System.currentTimeMillis() - 60_000L }
            }
            val finalReminder = pendingReminderMillis ?: detectedMillis
            val finalAlarm = if (pendingReminderMillis != null) pendingAlarmSound else finalReminder != null
            val finalNote = captureNote.ifBlank { parsedCapture.detectedNote.orEmpty() }
            if (pendingTimerMinutes != null && finalReminder == null && effectiveCaptureDate == state.today) {
                onQuickCapture(CaptureTarget.TASK, parsedCapture.cleanTitle, sacred, null, false, pendingTimerMinutes)
                if (sacred) onOpenMonkView()
            } else {
                onAddSmartTask(
                    parsedCapture.cleanTitle,
                    finalNote,
                    effectiveCaptureDate,
                    finalReminder,
                    finalAlarm,
                    sacred
                )
            }
        } else {
            onQuickCapture(captureTarget, captureText, false, null, false, null)
        }
        captureText = ""
        captureNote = ""
        captureNoteExpanded = false
        manualCaptureDate = null
        pendingReminderMillis = null
        pendingAlarmSound = false
        pendingTimerMinutes = null
    }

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
                val mins = (focusTimer.remainingSeconds / 60).coerceAtLeast(0)
                val secs = (focusTimer.remainingSeconds % 60).coerceAtLeast(0)
                val ratio = if (focusTimer.totalSeconds <= 0) 0f else {
                    (1f - (focusTimer.remainingSeconds.toFloat() / focusTimer.totalSeconds)).coerceIn(0f, 1f)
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
                                maxLines = 2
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
                        TaskItemLayout(
                            task = sacred,
                            today = state.today,
                            isSacred = true,
                            showSchedule = box.shows("schedule"),
                            showNotes = box.shows("notes"),
                            showTimerBtn = !sacred.completed && box.shows("timer_btn"),
                            showAlarmBtn = !sacred.completed && box.shows("alarm_btn"),
                            showPromoteBtn = false,
                            showDropBtn = false,
                            onToggle = { onToggleTask(sacred) },
                            onStartTimer = { onStartTaskTimer(sacred, sacred.timerDurationMinutes) },
                            onEditSchedule = { editingScheduleTask = sacred },
                            onPromote = {},
                            onDrop = {},
                            onFocusSacred = onOpenMonkView,
                            toggleTestTag = "sacred_task_toggle"
                        )
                    }
                }
            }
            "quick_capture" -> {
                MonkPanel(contentPadding = pad, minHeight = minH) {
                    MonkSectionLabel(text = title)
                    if (box.shows("target_tabs")) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CaptureTarget.entries.forEach { target ->
                                val selected = captureTarget == target
                                SmallFilterChip(
                                    label = target.label,
                                    selected = selected,
                                    onClick = { captureTarget = target },
                                    testTag = "capture_target_${target.name.lowercase()}"
                                )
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
                            onValueChange = { captureText = it.take(220) },
                            placeholder = {
                                Text(
                                    when (captureTarget) {
                                        CaptureTarget.TASK -> "e.g., Draft sitrep tomorrow 08:30 - notes"
                                        CaptureTarget.HABIT -> "Add a daily discipline habit..."
                                        CaptureTarget.NOTE -> "Capture a quiet thought..."
                                    }
                                )
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { saveCapture(sacred = false) }),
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

                    // Smart parser preview & quick date/note chips for Tasks
                    if (captureTarget == CaptureTarget.TASK) {
                        AnimatedVisibility(visible = parsedCapture.hasAnyDetection) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f))
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    Icons.Outlined.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                                val preview = buildList {
                                    parsedCapture.detectedDate?.let { add(TaskSmartParser.formatDateChip(it, state.today)) }
                                    parsedCapture.detectedTimeLabel?.let { add(it) }
                                    if (!parsedCapture.detectedNote.isNullOrBlank()) add("note")
                                }
                                Text(
                                    text = "Detected: ${preview.joinToString(" · ")}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            SmallFilterChip(
                                label = "Today",
                                selected = effectiveCaptureDate == state.today,
                                onClick = { manualCaptureDate = state.today }
                            )
                            SmallFilterChip(
                                label = "Tomorrow",
                                selected = effectiveCaptureDate == state.today.plusDays(1),
                                onClick = { manualCaptureDate = state.today.plusDays(1) }
                            )
                            val custom = effectiveCaptureDate != state.today && effectiveCaptureDate != state.today.plusDays(1)
                            SmallFilterChip(
                                label = if (custom) TaskSmartParser.formatDateChip(effectiveCaptureDate, state.today) else "Date",
                                selected = custom,
                                icon = {
                                    Icon(Icons.Outlined.CalendarToday, contentDescription = null, modifier = Modifier.size(13.dp))
                                },
                                onClick = { showCaptureDatePicker = true }
                            )
                            SmallFilterChip(
                                label = if (captureNote.isNotBlank() || !parsedCapture.detectedNote.isNullOrBlank()) "Note ✓" else "+ Note",
                                selected = captureNoteExpanded || captureNote.isNotBlank(),
                                icon = {
                                    Icon(Icons.Outlined.EditNote, contentDescription = null, modifier = Modifier.size(13.dp))
                                },
                                onClick = { captureNoteExpanded = !captureNoteExpanded }
                            )
                        }

                        AnimatedVisibility(visible = captureNoteExpanded) {
                            OutlinedTextField(
                                value = captureNote,
                                onValueChange = { captureNote = it.take(400) },
                                label = { Text("Details / Note") },
                                placeholder = { Text(parsedCapture.detectedNote ?: "Optional context...") },
                                minLines = 2,
                                maxLines = 4,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        if (pendingReminderMillis != null || pendingTimerMinutes != null) {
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
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { saveCapture(sacred = false) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_capture_save")
                        ) {
                            Text(if (captureTarget == CaptureTarget.TASK) "Save Task" else "Save")
                        }
                        if (captureTarget == CaptureTarget.TASK && box.shows("set_sacred_btn")) {
                            OutlinedButton(
                                onClick = { saveCapture(sacred = true) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Set Sacred")
                            }
                        }
                    }
                }
            }
            "secondary_tasks" -> {
                val filteredByDate = remember(state.allActiveTasks, state.secondaryTasks, dateFilter, state.today) {
                    val todayEpoch = state.today.toEpochDay()
                    val base = when (dateFilter) {
                        TaskDateFilter.TODAY -> state.secondaryTasks
                        TaskDateFilter.TOMORROW -> state.allActiveTasks.filter { it.scheduledEpochDay == todayEpoch + 1L }
                        TaskDateFilter.ALL -> state.allActiveTasks
                            .filter { it.scheduledEpochDay >= todayEpoch }
                            .sortedWith(compareBy<TaskEntity> { it.scheduledEpochDay }.thenBy { it.completed })
                    }
                    if (box.shows("completed")) base else base.filter { !it.completed }
                }

                MonkPanel(contentPadding = pad, minHeight = minH) {
                    MonkSectionLabel(
                        text = title,
                        trailing = "${filteredByDate.count { it.completed }}/${filteredByDate.size}"
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        TaskDateFilter.entries.forEach { f ->
                            SmallFilterChip(
                                label = f.label,
                                selected = dateFilter == f,
                                onClick = { dateFilter = f }
                            )
                        }
                    }
                    if (filteredByDate.isEmpty()) {
                        Text(
                            text = "No tasks queued for ${dateFilter.label.lowercase()}. Keep the day light and deliberate.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        filteredByDate.forEachIndexed { idx, task ->
                            TaskItemLayout(
                                task = task,
                                today = state.today,
                                isSacred = task.isSacred,
                                showSchedule = box.shows("schedule"),
                                showNotes = true,
                                showTimerBtn = !task.completed && box.shows("timer_btn"),
                                showAlarmBtn = !task.completed && box.shows("alarm_btn"),
                                showPromoteBtn = !task.completed && !task.isSacred && box.shows("promote_btn"),
                                showDropBtn = true,
                                onToggle = { onToggleTask(task) },
                                onStartTimer = { onStartTaskTimer(task, task.timerDurationMinutes) },
                                onEditSchedule = { editingScheduleTask = task },
                                onPromote = { onPromoteSacred(task) },
                                onDrop = { onDropTask(task) },
                                onFocusSacred = if (task.isSacred) onOpenMonkView else null
                            )
                            if (idx < filteredByDate.lastIndex) {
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
                            Spacer(modifier = Modifier.width(8.dp))
                            OutlinedButton(
                                onClick = { showCloseDayDialog = true },
                                modifier = Modifier.testTag("open_close_day_button")
                            ) {
                                Icon(Icons.Outlined.NightlightRound, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (state.todayReflection != null) "Review" else "Close")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCaptureDatePicker) {
        val initialMs = effectiveCaptureDate.atStartOfDay(ZoneId.of("UTC")).toInstant().toEpochMilli()
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMs)
        DatePickerDialog(
            onDismissRequest = { showCaptureDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { ms ->
                            manualCaptureDate = Instant.ofEpochMilli(ms).atZone(ZoneId.of("UTC")).toLocalDate()
                        }
                        showCaptureDatePicker = false
                    }
                ) { Text("Select") }
            },
            dismissButton = {
                TextButton(onClick = { showCaptureDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (showCaptureScheduleDialog) {
        TaskScheduleDialog(
            taskTitle = parsedCapture.cleanTitle.ifBlank { "New task" },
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

/**
 * Clean non-cramped task layout:
 * - Line 1: Full-width checkbox + wrapping task title (never squeezed beside icons)
 * - Line 2: Date, schedule, and note metadata cleanly below
 * - Line 3: Well-spaced action icon row on its own line
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TaskItemLayout(
    task: TaskEntity,
    today: LocalDate,
    isSacred: Boolean,
    showSchedule: Boolean,
    showNotes: Boolean,
    showTimerBtn: Boolean,
    showAlarmBtn: Boolean,
    showPromoteBtn: Boolean,
    showDropBtn: Boolean,
    onToggle: () -> Unit,
    onStartTimer: () -> Unit,
    onEditSchedule: () -> Unit,
    onPromote: () -> Unit,
    onDrop: () -> Unit,
    onFocusSacred: (() -> Unit)? = null,
    toggleTestTag: String? = null
) {
    val taskDate = remember(task.scheduledEpochDay) { LocalDate.ofEpochDay(task.scheduledEpochDay) }
    val showDateBadge = taskDate != today
    val hasActions = showTimerBtn || showAlarmBtn || showPromoteBtn || showDropBtn || (isSacred && onFocusSacred != null)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Line 1: Full-width Checkbox + Wrapping Title
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            MonkCheckBox(
                checked = task.completed,
                contentDescription = "Toggle ${task.title}",
                onClick = onToggle,
                modifier = if (toggleTestTag != null) Modifier.testTag(toggleTestTag) else Modifier
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(top = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = task.title,
                    style = if (isSacred) MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold)
                    else MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                    color = if (task.completed) MaterialTheme.colorScheme.onSurfaceVariant
                    else MaterialTheme.colorScheme.onSurface,
                    textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None
                )

                // Line 2: Metadata (date + reminder/timer + note)
                if (showDateBadge || (showSchedule && (task.reminderAtMillis != null || task.timerDurationMinutes != null))) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (showDateBadge) {
                            Text(
                                text = TaskSmartParser.formatDateChip(taskDate, today),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (showSchedule) {
                            TaskScheduleSummary(task = task)
                        }
                    }
                }
                if (showNotes && task.notes.isNotBlank()) {
                    Text(
                        text = task.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Line 3: Well-spaced action icon row on its own line
        if (hasActions) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 42.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isSacred && !task.completed && onFocusSacred != null) {
                    TextButton(onClick = onFocusSacred) {
                        Text("Focus Session", style = MaterialTheme.typography.labelMedium)
                    }
                }
                if (showTimerBtn) {
                    IconButton(onClick = onStartTimer) {
                        Icon(
                            Icons.Outlined.Timer,
                            contentDescription = stringResource(R.string.cd_start_task_timer),
                            tint = if (task.timerDurationMinutes != null) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
                if (showAlarmBtn) {
                    IconButton(onClick = onEditSchedule) {
                        Icon(
                            if (task.reminderAtMillis != null) Icons.Outlined.AlarmOn else Icons.Outlined.Alarm,
                            contentDescription = stringResource(R.string.cd_schedule_task),
                            tint = if (task.reminderAtMillis != null) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
                if (showPromoteBtn) {
                    IconButton(onClick = onPromote) {
                        Icon(
                            Icons.Outlined.StarOutline,
                            contentDescription = "Promote to Sacred Task",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
                if (showDropBtn) {
                    Spacer(modifier = Modifier.weight(1f))
                    IconButton(onClick = onDrop) {
                        Icon(
                            Icons.Outlined.Close,
                            contentDescription = "Drop task",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SmallFilterChip(
    label: String,
    selected: Boolean,
    icon: (@Composable () -> Unit)? = null,
    testTag: String? = null,
    onClick: () -> Unit
) {
    Row(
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
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (icon != null) icon()
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
            else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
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
