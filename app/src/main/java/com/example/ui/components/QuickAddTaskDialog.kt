package com.example.ui.components

import android.app.TimePickerDialog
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.domain.TaskSmartParser
import com.example.domain.TaskTimeBlock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun QuickAddTaskDialog(
    today: LocalDate = LocalDate.now(),
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        notes: String,
        scheduledDate: LocalDate,
        reminderAtMillis: Long?,
        alarmSound: Boolean,
        isSacred: Boolean
    ) -> Unit
) {
    val context = LocalContext.current
    val focusRequester = remember { FocusRequester() }

    var rawTitle by remember { mutableStateOf("") }
    var noteExpanded by remember { mutableStateOf(false) }
    var manualNote by remember { mutableStateOf("") }

    var manualDateOverride by remember { mutableStateOf<LocalDate?>(null) }
    var manualTimeOverride by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var timeCleared by remember { mutableStateOf(false) }
    var showTimeRow by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var alarmSound by remember { mutableStateOf(true) }

    val parsed = remember(rawTitle, today) { TaskSmartParser.parse(rawTitle, today) }
    val effectiveDate = manualDateOverride ?: parsed.detectedDate ?: today
    val effectiveTime: Pair<Int, Int>? = when {
        manualTimeOverride != null -> manualTimeOverride
        timeCleared -> null
        parsed.detectedHour != null -> parsed.detectedHour to (parsed.detectedMinute ?: 0)
        else -> null
    }
    val effectiveNote = manualNote.ifBlank { parsed.detectedNote.orEmpty() }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    fun submit(sacred: Boolean) {
        val finalTitle = parsed.cleanTitle.trim()
        if (finalTitle.isEmpty()) return
        val reminderMillis = effectiveTime?.let { (h, m) ->
            val zoned = ZonedDateTime.of(effectiveDate, java.time.LocalTime.of(h, m), ZoneId.systemDefault())
            zoned.toInstant().toEpochMilli().takeIf { it > System.currentTimeMillis() - 60_000L }
        }
        onSave(
            finalTitle.take(120),
            effectiveNote.trim().take(400),
            effectiveDate,
            reminderMillis,
            alarmSound && reminderMillis != null,
            sacred
        )
        onDismiss()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Quick Add Task", style = MaterialTheme.typography.titleLarge)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = rawTitle,
                    onValueChange = { rawTitle = it.take(220) },
                    label = { Text("What needs doing?") },
                    placeholder = { Text("e.g., Call dentist Fri 4pm - bring card") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { submit(sacred = false) }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .testTag("quick_add_title_input")
                )

                // Subtle live preview of smart-parsed fields
                AnimatedVisibility(visible = parsed.hasAnyDetection) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        val previewParts = buildList {
                            parsed.detectedDate?.let { add(TaskSmartParser.formatDateChip(it, today)) }
                            parsed.detectedTimeLabel?.let { add(it) }
                            if (!parsed.detectedNote.isNullOrBlank()) add("note")
                        }
                        Text(
                            text = "Detected: ${previewParts.joinToString(" · ")}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Date chips row
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    MonkSectionLabel(text = "Date")
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        QuickChip(
                            label = "Today",
                            selected = effectiveDate == today,
                            onClick = { manualDateOverride = today }
                        )
                        QuickChip(
                            label = "Tomorrow",
                            selected = effectiveDate == today.plusDays(1),
                            onClick = { manualDateOverride = today.plusDays(1) }
                        )
                        val isCustomDate = effectiveDate != today && effectiveDate != today.plusDays(1)
                        QuickChip(
                            label = if (isCustomDate) TaskSmartParser.formatDateChip(effectiveDate, today) else "Pick Date",
                            selected = isCustomDate,
                            icon = {
                                Icon(
                                    Icons.Outlined.CalendarToday,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                            },
                            onClick = { showDatePicker = true }
                        )
                    }
                }

                // Time & Note toggles
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    QuickChip(
                        label = effectiveTime?.let { (h, m) -> TaskSmartParser.formatTimeChip(h, m) } ?: "+ Time",
                        selected = effectiveTime != null || showTimeRow,
                        icon = {
                            Icon(
                                Icons.Outlined.Schedule,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                        },
                        onClick = { showTimeRow = !showTimeRow }
                    )
                    QuickChip(
                        label = if (effectiveNote.isNotBlank()) "Note ✓" else "+ Note",
                        selected = noteExpanded || effectiveNote.isNotBlank(),
                        icon = {
                            Icon(
                                Icons.Outlined.EditNote,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                        },
                        onClick = { noteExpanded = !noteExpanded }
                    )
                }

                AnimatedVisibility(visible = showTimeRow) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            TaskTimeBlock.entries.forEach { block ->
                                val selected = effectiveTime == (block.hour to block.minute)
                                QuickChip(
                                    label = block.label,
                                    selected = selected,
                                    onClick = {
                                        timeCleared = false
                                        manualTimeOverride = block.hour to block.minute
                                    }
                                )
                            }
                            QuickChip(
                                label = "Custom",
                                selected = false,
                                onClick = {
                                    val initH = effectiveTime?.first ?: 9
                                    val initM = effectiveTime?.second ?: 0
                                    TimePickerDialog(
                                        context,
                                        { _, h, m ->
                                            timeCleared = false
                                            manualTimeOverride = h to m
                                        },
                                        initH,
                                        initM,
                                        false
                                    ).show()
                                }
                            )
                            if (effectiveTime != null) {
                                QuickChip(
                                    label = "Clear",
                                    selected = false,
                                    icon = {
                                        Icon(
                                            Icons.Outlined.Close,
                                            contentDescription = null,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    },
                                    onClick = {
                                        manualTimeOverride = null
                                        timeCleared = true
                                    }
                                )
                            }
                        }
                        if (effectiveTime != null) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                QuickChip(
                                    label = if (alarmSound) "Alarm sound: On" else "Silent reminder",
                                    selected = alarmSound,
                                    onClick = { alarmSound = !alarmSound }
                                )
                            }
                        }
                    }
                }

                AnimatedVisibility(visible = noteExpanded || !parsed.detectedNote.isNullOrBlank()) {
                    OutlinedTextField(
                        value = manualNote,
                        onValueChange = { manualNote = it.take(400) },
                        label = { Text("Details / Note") },
                        placeholder = {
                            Text(parsed.detectedNote ?: "Quick context, checklist, or link...")
                        },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("quick_add_note_input")
                    )
                }

                // Dual action row inside content for clean narrow-screen layout
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { submit(sacred = false) },
                        enabled = rawTitle.isNotBlank(),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_add_save")
                    ) {
                        Text("Save Task")
                    }
                    OutlinedButton(
                        onClick = { submit(sacred = true) },
                        enabled = rawTitle.isNotBlank(),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_add_sacred")
                    ) {
                        Icon(
                            Icons.Outlined.StarOutline,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Set Sacred")
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )

    if (showDatePicker) {
        val initialMillis = effectiveDate.atStartOfDay(ZoneId.of("UTC")).toInstant().toEpochMilli()
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { ms ->
                            val picked = Instant.ofEpochMilli(ms).atZone(ZoneId.of("UTC")).toLocalDate()
                            manualDateOverride = picked
                        }
                        showDatePicker = false
                    }
                ) { Text("Select") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@Composable
private fun QuickChip(
    label: String,
    selected: Boolean,
    icon: (@Composable () -> Unit)? = null,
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
                width = 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(8.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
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
