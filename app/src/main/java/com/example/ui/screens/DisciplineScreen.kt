package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlinx.coroutines.delay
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.HabitFrequency
import com.example.data.ImpulseTrackerEntity
import com.example.data.ImpulseTrigger
import com.example.data.PageKey
import com.example.data.PageLayoutDefaults
import com.example.domain.MonkScoreCalculator
import com.example.ui.components.CustomizablePageContainer
import com.example.ui.components.MonkCheckBox
import com.example.ui.components.MonkPanel
import com.example.ui.components.MonkSectionLabel
import com.example.ui.components.PageCustomizerCallbacks
import com.example.ui.viewmodel.MonkUiState
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DisciplineScreen(
    state: MonkUiState,
    editMode: Boolean,
    customizerCallbacks: PageCustomizerCallbacks,
    onAddHabit: (String, String, HabitFrequency, Int) -> Unit,
    onToggleHabitToday: (Long) -> Unit,
    onDeleteHabit: (Long) -> Unit,
    onAddImpulseTracker: (String) -> Unit,
    onDeleteImpulseTracker: (Long) -> Unit,
    onPauseAndReset: (ImpulseTrackerEntity, ImpulseTrigger, String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showAddHabit by remember { mutableStateOf(false) }
    var showAddTracker by remember { mutableStateOf(false) }
    var resetTarget by remember { mutableStateOf<ImpulseTrackerEntity?>(null) }

    val dateFormatter = remember { DateTimeFormatter.ofPattern("MMM d") }
    val last7Days = remember(state.today) { (6 downTo 0).map { state.today.minusDays(it.toLong()) } }
    val boxes = state.prefs.layoutFor(PageKey.DISCIPLINE)

    CustomizablePageContainer(
        page = PageKey.DISCIPLINE,
        boxes = boxes,
        editMode = editMode,
        habits = state.habits,
        doneHabitIdsToday = state.doneHabitIdsToday,
        callbacks = customizerCallbacks,
        modifier = modifier,
        headerContent = {
            Column {
                Text("Discipline", style = MaterialTheme.typography.headlineLarge)
                Text(
                    text = "Positive habits & calm impulse control",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    ) { box, pad, minH ->
        val title = PageLayoutDefaults.titleFor(PageKey.DISCIPLINE, box)
        when (box.id) {
            "habits" -> {
                MonkPanel(contentPadding = pad, minHeight = minH) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MonkSectionLabel(text = title, modifier = Modifier.weight(1f))
                        if (box.shows("add_button")) {
                            TextButton(
                                onClick = { showAddHabit = true },
                                modifier = Modifier.testTag("add_habit_button")
                            ) {
                                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.size(4.dp))
                                Text("Habit")
                            }
                        }
                    }
                    if (state.habits.isEmpty()) {
                        Text(
                            text = "No habits yet. Add one quiet daily commitment.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        state.habits.forEachIndexed { idx, habit ->
                            val doneToday = habit.id in state.doneHabitIdsToday
                            val streak = MonkScoreCalculator.calculateHabitStreak(habit.id, state.habitLogs, state.today)
                            val completedSet = state.habitLogs
                                .filter { it.habitId == habit.id && it.completed }
                                .map { it.epochDay }.toSet()

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    MonkCheckBox(
                                        checked = doneToday,
                                        contentDescription = "Complete ${habit.title}",
                                        onClick = { onToggleHabitToday(habit.id) }
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = habit.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            textDecoration = if (doneToday) TextDecoration.LineThrough else TextDecoration.None,
                                            color = if (doneToday) MaterialTheme.colorScheme.onSurfaceVariant
                                            else MaterialTheme.colorScheme.onSurface
                                        )
                                        if (box.shows("streak")) {
                                            val freqLabel = if (habit.frequency == HabitFrequency.WEEKLY.name) "${habit.targetPerWeek}×/wk" else "Daily"
                                            Text(
                                                text = "$freqLabel · ${streak}d streak",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    IconButton(onClick = { onDeleteHabit(habit.id) }) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete habit", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                    }
                                }
                                if (box.shows("history_bar")) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(start = 8.dp),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        last7Days.forEach { day ->
                                            val completed = day.toEpochDay() in completedSet
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(6.dp)
                                                    .clip(RoundedCornerShape(3.dp))
                                                    .background(
                                                        if (completed) MaterialTheme.colorScheme.primary
                                                        else MaterialTheme.colorScheme.surfaceContainerHigh
                                                    )
                                            )
                                        }
                                    }
                                }
                            }
                            if (idx < state.habits.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            }
                        }
                    }
                }
            }
            "impulse" -> {
                MonkPanel(contentPadding = pad, minHeight = minH) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MonkSectionLabel(text = title, modifier = Modifier.weight(1f))
                        if (box.shows("add_button")) {
                            TextButton(
                                onClick = { showAddTracker = true },
                                modifier = Modifier.testTag("add_impulse_button")
                            ) { Text("+ Tracker") }
                        }
                    }
                    if (state.impulseTrackers.isEmpty()) {
                        Text(
                            text = "Track abstinence streaks calmly with zero guilt language.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        state.impulseTrackers.forEachIndexed { idx, tracker ->
                            val cleanDays = MonkScoreCalculator.cleanDaysSince(tracker.cleanSinceMillis)
                            val bestDays = maxOf(tracker.longestStreakDays, cleanDays)
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(tracker.title, style = MaterialTheme.typography.titleMedium)
                                        if (box.shows("best_streak")) {
                                            Text("Best: ${bestDays}d", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text("${cleanDays}d", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                                        Text("clear", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (box.shows("reset_button")) {
                                        OutlinedButton(
                                            onClick = { resetTarget = tracker },
                                            modifier = Modifier.weight(1f).testTag("pause_reset_${tracker.id}")
                                        ) {
                                            Text("Urge Hit · Pause & Reset", color = MaterialTheme.colorScheme.secondary)
                                        }
                                    }
                                    IconButton(onClick = { onDeleteImpulseTracker(tracker.id) }) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove tracker", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                            if (idx < state.impulseTrackers.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            }
                        }
                    }
                }
            }
            "reset_log" -> {
                MonkPanel(contentPadding = pad, minHeight = minH) {
                    MonkSectionLabel(text = title)
                    if (state.impulseResets.isEmpty()) {
                        Text(
                            text = "No resets recorded yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        state.impulseResets.take(5).forEachIndexed { idx, reset ->
                            val trackerName = state.impulseTrackers.firstOrNull { it.id == reset.trackerId }?.title ?: "Tracker"
                            val dateStr = Instant.ofEpochMilli(reset.occurredAtMillis).atZone(ZoneId.systemDefault()).toLocalDate().format(dateFormatter)
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("$trackerName · ${reset.trigger}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                                    Text(dateStr, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text("Reset: ${reset.resetAction}", style = MaterialTheme.typography.bodySmall)
                                if (box.shows("notes") && reset.note.isNotBlank()) {
                                    Text(reset.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            if (idx < minOf(4, state.impulseResets.lastIndex)) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddHabit) {
        var title by remember { mutableStateOf("") }
        var note by remember { mutableStateOf("") }
        var freq by remember { mutableStateOf(HabitFrequency.DAILY) }
        var weeklyTarget by remember { mutableIntStateOf(4) }

        AlertDialog(
            onDismissRequest = { showAddHabit = false },
            title = { Text("Add Habit") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it.take(80) }, label = { Text("Habit name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = note, onValueChange = { note = it.take(160) }, label = { Text("Cue (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HabitFrequency.entries.forEach { option ->
                            val selected = freq == option
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer)
                                    .border(1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                                    .clickable { freq = option }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) { Text(option.label, style = MaterialTheme.typography.labelLarge) }
                        }
                    }
                    if (freq == HabitFrequency.WEEKLY) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text("Sessions / week", style = MaterialTheme.typography.bodyMedium)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TextButton(onClick = { weeklyTarget = (weeklyTarget - 1).coerceAtLeast(1) }) { Text("-") }
                                Text("$weeklyTarget", style = MaterialTheme.typography.titleMedium)
                                TextButton(onClick = { weeklyTarget = (weeklyTarget + 1).coerceAtMost(7) }) { Text("+") }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.isNotBlank()) { onAddHabit(title, note, freq, weeklyTarget); showAddHabit = false }
                }) { Text("Add") }
            },
            dismissButton = { TextButton(onClick = { showAddHabit = false }) { Text("Cancel") } }
        )
    }

    if (showAddTracker) {
        var title by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddTracker = false },
            title = { Text("Add Impulse Tracker") },
            text = {
                OutlinedTextField(value = title, onValueChange = { title = it.take(80) }, label = { Text("Behavior to release") }, placeholder = { Text("e.g., Mindless scrolling") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            },
            confirmButton = {
                Button(onClick = {
                    if (title.isNotBlank()) { onAddImpulseTracker(title); showAddTracker = false }
                }) { Text("Add") }
            },
            dismissButton = { TextButton(onClick = { showAddTracker = false }) { Text("Cancel") } }
        )
    }

    resetTarget?.let { tracker ->
        var step by remember(tracker.id) { mutableIntStateOf(0) } // 0 = guided breath reset, 1 = log trigger
        var breathPhase by remember(tracker.id) { mutableStateOf("Inhale") }
        var breathSec by remember(tracker.id) { mutableIntStateOf(4) }
        var trigger by remember(tracker.id) { mutableStateOf(ImpulseTrigger.STRESS) }
        var resetAction by remember(tracker.id) { mutableStateOf("Paused for slow breathing") }
        var note by remember(tracker.id) { mutableStateOf("") }

        LaunchedEffect(step) {
            if (step == 0) {
                val phases = listOf("Inhale" to 4, "Hold" to 4, "Exhale" to 4)
                for ((label, dur) in phases) {
                    breathPhase = label
                    for (sec in dur downTo 1) {
                        breathSec = sec
                        delay(1000L)
                    }
                }
                step = 1
            }
        }

        val targetScale = when (breathPhase) {
            "Inhale" -> 0.92f
            "Hold" -> 0.92f
            else -> 0.56f
        }
        val animScale by animateFloatAsState(
            targetValue = targetScale,
            animationSpec = tween(durationMillis = if (breathPhase == "Hold") 400 else 3600),
            label = "impulse_breath_scale"
        )
        val accentColor = MaterialTheme.colorScheme.primary
        val trackColor = MaterialTheme.colorScheme.outlineVariant

        AlertDialog(
            onDismissRequest = { resetTarget = null },
            title = { Text(if (step == 0) "Pause & Breathe" else "Name the Trigger") },
            text = {
                if (step == 0) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Take one calm 12-second breath before deciding what comes next.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Box(
                            modifier = Modifier.size(136.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.size(128.dp)) {
                                val r = size.minDimension / 2f - 4.dp.toPx()
                                drawCircle(color = trackColor, radius = r, style = Stroke(width = 1.5.dp.toPx()))
                                drawCircle(color = accentColor.copy(alpha = 0.14f), radius = r * animScale)
                                drawCircle(color = accentColor, radius = r * animScale, style = Stroke(width = 2.5.dp.toPx()))
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(breathPhase, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Text("${breathSec}s", style = MaterialTheme.typography.headlineSmall, color = accentColor)
                            }
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Observe without judgment. Naming the trigger weakens the loop.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            ImpulseTrigger.entries.forEach { option ->
                                val selected = trigger == option
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainer)
                                        .border(1.dp, if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                                        .clickable { trigger = option }
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) { Text(option.label, style = MaterialTheme.typography.labelLarge) }
                            }
                        }
                        OutlinedTextField(value = resetAction, onValueChange = { resetAction = it.take(160) }, label = { Text("Chosen reset action") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = note, onValueChange = { note = it.take(240) }, label = { Text("Calm note (optional)") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                    }
                }
            },
            confirmButton = {
                if (step == 0) {
                    Button(onClick = { step = 1 }) { Text("Continue to Log") }
                } else {
                    Button(onClick = { onPauseAndReset(tracker, trigger, resetAction, note); resetTarget = null }) { Text("Record Reset") }
                }
            },
            dismissButton = { TextButton(onClick = { resetTarget = null }) { Text("Cancel") } }
        )
    }
}
