package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.BreathingPattern
import com.example.data.PageKey
import com.example.data.PageLayoutDefaults
import com.example.ui.components.BreathingTimerPanel
import com.example.ui.components.CustomizablePageContainer
import com.example.ui.components.MonkPanel
import com.example.ui.components.MonkSectionLabel
import com.example.ui.components.PageCustomizerCallbacks
import com.example.ui.components.ThinProgressBar
import com.example.ui.viewmodel.BreathingTimerState
import com.example.ui.viewmodel.MonkUiState
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun BodyScreen(
    state: MonkUiState,
    breathingTimer: BreathingTimerState,
    editMode: Boolean,
    customizerCallbacks: PageCustomizerCallbacks,
    onAddWater: (Int) -> Unit,
    onAddWorkout: (Int, String) -> Unit,
    onSaveSleep: (Float, Int) -> Unit,
    onAddMeasurement: (String, Float, String, String) -> Unit,
    onDeleteMeasurement: (Long) -> Unit,
    onToggleBreathing: () -> Unit,
    onSelectBreathingPattern: (BreathingPattern) -> Unit,
    modifier: Modifier = Modifier
) {
    val body = state.bodyToday
    val waterMl = body?.waterMl ?: 0
    val waterGoal = (body?.waterGoalMl ?: state.prefs.waterGoalMl).coerceAtLeast(500)
    val workoutMin = body?.workoutMinutes ?: 0

    var showSleepDialog by remember { mutableStateOf(false) }
    var showMeasureDialog by remember { mutableStateOf(false) }
    var workoutNote by remember(body?.workoutNote) { mutableStateOf(body?.workoutNote ?: "") }
    val dateFmt = remember { DateTimeFormatter.ofPattern("MMM d") }
    val boxes = state.prefs.layoutFor(PageKey.BODY)

    CustomizablePageContainer(
        page = PageKey.BODY,
        boxes = boxes,
        editMode = editMode,
        habits = state.habits,
        doneHabitIdsToday = state.doneHabitIdsToday,
        callbacks = customizerCallbacks,
        modifier = modifier,
        headerContent = {
            Column {
                Text("Body", style = MaterialTheme.typography.headlineLarge)
                Text(
                    text = "Hydration, movement, rest, and steady breath",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    ) { box, pad, minH ->
        val title = PageLayoutDefaults.titleFor(PageKey.BODY, box)
        when (box.id) {
            "water" -> {
                MonkPanel(contentPadding = pad, minHeight = minH) {
                    MonkSectionLabel(
                        text = title,
                        trailing = if (box.shows("percent")) "${((waterMl.toFloat() / waterGoal) * 100).toInt()}%" else null
                    )
                    Text(
                        text = "$waterMl / $waterGoal ml",
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.Medium
                    )
                    if (box.shows("progress_bar")) {
                        ThinProgressBar(progress = waterMl.toFloat() / waterGoal)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (box.shows("minus_btn")) {
                            OutlinedButton(onClick = { onAddWater(-250) }, modifier = Modifier.weight(1f)) { Text("-250") }
                        }
                        Button(
                            onClick = { onAddWater(250) },
                            modifier = Modifier.weight(1.2f).testTag("water_add_250")
                        ) { Text("+250") }
                        Button(
                            onClick = { onAddWater(500) },
                            modifier = Modifier.weight(1.2f).testTag("water_add_500")
                        ) { Text("+500") }
                    }
                }
            }
            "workout" -> {
                MonkPanel(contentPadding = pad, minHeight = minH) {
                    MonkSectionLabel(text = title, trailing = "${workoutMin}m")
                    if (box.shows("note_field")) {
                        OutlinedTextField(
                            value = workoutNote,
                            onValueChange = { workoutNote = it.take(120) },
                            label = { Text("Activity note") },
                            placeholder = { Text("Walk, run, strength, mobility...") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (box.shows("presets")) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(15, 30, 45).forEach { min ->
                                OutlinedButton(
                                    onClick = { onAddWorkout(min, workoutNote) },
                                    modifier = Modifier.weight(1f)
                                ) { Text("+${min}m") }
                            }
                        }
                    }
                }
            }
            "sleep" -> {
                MonkPanel(contentPadding = pad, minHeight = minH) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            MonkSectionLabel(text = title)
                            val hours = body?.sleepHours ?: 0f
                            val quality = body?.sleepQuality ?: 0
                            Text(
                                text = when {
                                    hours <= 0f -> "Not logged yet"
                                    box.shows("quality") -> "%.1f hrs · Q%d/5".format(hours, quality)
                                    else -> "%.1f hrs".format(hours)
                                },
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        OutlinedButton(onClick = { showSleepDialog = true }) { Text("Log") }
                    }
                }
            }
            "breathing" -> {
                BreathingTimerPanel(
                    state = breathingTimer,
                    onToggle = onToggleBreathing,
                    onSelectPattern = onSelectBreathingPattern
                )
            }
            "measurements" -> {
                MonkPanel(contentPadding = pad, minHeight = minH) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MonkSectionLabel(text = title)
                        TextButton(onClick = { showMeasureDialog = true }) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.size(4.dp))
                            Text("Add")
                        }
                    }
                    if (state.measurements.isEmpty()) {
                        Text(
                            text = "Track weight, waist, or resting heart rate over time.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        state.measurements.take(10).forEachIndexed { idx, m ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${m.metric}: ${m.value} ${m.unit}", style = MaterialTheme.typography.titleSmall)
                                    val dayLabel = LocalDate.ofEpochDay(m.epochDay).format(dateFmt)
                                    Text(
                                        text = if (box.shows("notes") && m.note.isNotBlank()) "$dayLabel · ${m.note}" else dayLabel,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { onDeleteMeasurement(m.id) }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete measurement", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                }
                            }
                            if (idx < minOf(9, state.measurements.lastIndex)) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSleepDialog) {
        var hours by remember { mutableFloatStateOf(body?.sleepHours?.takeIf { it > 0f } ?: 7.5f) }
        var quality by remember { mutableIntStateOf(body?.sleepQuality?.takeIf { it > 0 } ?: 4) }

        AlertDialog(
            onDismissRequest = { showSleepDialog = false },
            title = { Text("Log Sleep") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Duration: %.1f hours".format(hours), style = MaterialTheme.typography.titleMedium)
                    Slider(value = hours, onValueChange = { hours = (it * 2).toInt() / 2f }, valueRange = 2f..12f)
                    Text("Quality: $quality / 5", style = MaterialTheme.typography.titleMedium)
                    Slider(value = quality.toFloat(), onValueChange = { quality = it.toInt().coerceIn(1, 5) }, valueRange = 1f..5f, steps = 3)
                }
            },
            confirmButton = {
                Button(onClick = { onSaveSleep(hours, quality); showSleepDialog = false }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showSleepDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showMeasureDialog) {
        var metric by remember { mutableStateOf("Weight") }
        var valueText by remember { mutableStateOf("") }
        var unit by remember { mutableStateOf("kg") }
        var note by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showMeasureDialog = false },
            title = { Text("Add Measurement") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = metric, onValueChange = { metric = it.take(40) }, label = { Text("Metric") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = valueText,
                            onValueChange = { valueText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                            label = { Text("Value") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(value = unit, onValueChange = { unit = it.take(12) }, label = { Text("Unit") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = note, onValueChange = { note = it.take(120) }, label = { Text("Note (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    val v = valueText.toFloatOrNull()
                    if (metric.isNotBlank() && v != null && v > 0f) {
                        onAddMeasurement(metric, v, unit, note)
                        showMeasureDialog = false
                    }
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showMeasureDialog = false }) { Text("Cancel") }
            }
        )
    }
}
