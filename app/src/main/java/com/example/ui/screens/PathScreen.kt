package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.GoalEntity
import com.example.data.GoalHorizon
import com.example.data.PageKey
import com.example.data.PageLayoutDefaults
import com.example.ui.components.CustomizablePageContainer
import com.example.ui.components.LifeSummaryCard
import com.example.ui.components.MonkPanel
import com.example.ui.components.MonkSectionLabel
import com.example.ui.components.PageCustomizerCallbacks
import com.example.ui.components.ThinProgressBar
import com.example.ui.viewmodel.MonkUiState
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PathScreen(
    state: MonkUiState,
    editMode: Boolean,
    customizerCallbacks: PageCustomizerCallbacks,
    onAddGoal: (String, String, GoalHorizon, Long?) -> Unit,
    onUpdateGoalProgress: (GoalEntity, Int) -> Unit,
    onDeleteGoal: (Long) -> Unit,
    onAddWin: (String, String) -> Unit,
    onDeleteWin: (Long) -> Unit,
    onSaveAssessment: (Int, Int, Int, String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showAddGoal by remember { mutableStateOf(false) }
    var showAddWin by remember { mutableStateOf(false) }
    val dateFmt = remember { DateTimeFormatter.ofPattern("MMM d") }

    val currentAssessment = state.assessments.firstOrNull { it.weekStartEpochDay == state.weekStartEpochDay }
    var disciplineScore by remember(currentAssessment) { mutableIntStateOf(currentAssessment?.disciplineScore ?: 7) }
    var bodyScore by remember(currentAssessment) { mutableIntStateOf(currentAssessment?.bodyScore ?: 7) }
    var mindScore by remember(currentAssessment) { mutableIntStateOf(currentAssessment?.mindScore ?: 7) }
    var reflection by remember(currentAssessment) { mutableStateOf(currentAssessment?.reflection ?: "") }
    var nextFocus by remember(currentAssessment) { mutableStateOf(currentAssessment?.nextWeekFocus ?: "") }
    val boxes = state.prefs.layoutFor(PageKey.PATH)

    CustomizablePageContainer(
        page = PageKey.PATH,
        boxes = boxes,
        editMode = editMode,
        habits = state.habits,
        doneHabitIdsToday = state.doneHabitIdsToday,
        callbacks = customizerCallbacks,
        modifier = modifier,
        maxWidth = 760.dp,
        sectionSpacing = 20.dp,
        headerContent = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Path",
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontSize = 24.sp,
                        lineHeight = 30.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
                Text(
                    text = "Your calm life reflection, long-term goals, wins, and weekly check-in",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 14.sp,
                        lineHeight = 21.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    ) { box, pad, minH ->
        val title = PageLayoutDefaults.titleFor(PageKey.PATH, box)
        when (box.id) {
            "life_summary" -> {
                LifeSummaryCard(
                    report = state.lifeSummary,
                    box = box,
                    title = title,
                    paddingDp = pad,
                    minHeightDp = minH
                )
            }
            "goals" -> {
                MonkPanel(contentPadding = pad, minHeight = minH) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MonkSectionLabel(text = title, modifier = Modifier.weight(1f))
                        TextButton(
                            onClick = { showAddGoal = true },
                            modifier = Modifier.testTag("add_goal_button")
                        ) { Text("+ Goal") }
                    }
                    if (state.goals.isEmpty()) {
                        Text("Define calm long-term milestones linked to daily habits.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        state.goals.forEachIndexed { idx, goal ->
                            val linkedHabit = state.habits.firstOrNull { it.id == goal.linkedHabitId }
                            val horizonLabel = GoalHorizon.entries.firstOrNull { it.name == goal.horizon }?.label ?: "90 Days"
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(goal.title, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            text = buildString {
                                                append(horizonLabel)
                                                if (linkedHabit != null) append(" · Auto-synced: ${linkedHabit.title}")
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Text("${goal.progressPercent}%", style = MaterialTheme.typography.labelSmall)
                                    IconButton(onClick = { onDeleteGoal(goal.id) }) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete goal", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                    }
                                }
                                if (box.shows("description") && goal.description.isNotBlank()) {
                                    Text(goal.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (box.shows("progress_bar")) {
                                    ThinProgressBar(progress = goal.progressPercent / 100f)
                                }
                                if (box.shows("adjust_buttons")) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(onClick = { onUpdateGoalProgress(goal, goal.progressPercent - 10) }, modifier = Modifier.weight(1f)) { Text("-10%") }
                                        OutlinedButton(onClick = { onUpdateGoalProgress(goal, goal.progressPercent + 10) }, modifier = Modifier.weight(1f)) { Text("+10%") }
                                    }
                                }
                            }
                            if (idx < state.goals.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            }
                        }
                    }
                }
            }
            "wins" -> {
                MonkPanel(contentPadding = pad, minHeight = minH) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MonkSectionLabel(text = title, modifier = Modifier.weight(1f))
                        TextButton(
                            onClick = { showAddWin = true },
                            modifier = Modifier.testTag("add_win_button")
                        ) { Text("+ Win") }
                    }
                    if (state.wins.isEmpty()) {
                        Text("Log quiet victories and milestones worth remembering.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        state.wins.forEachIndexed { idx, win ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(win.title, style = MaterialTheme.typography.titleSmall)
                                    val dateStr = LocalDate.ofEpochDay(win.epochDay).format(dateFmt)
                                    Text(
                                        text = if (box.shows("detail") && win.detail.isNotBlank()) "$dateStr · ${win.detail}" else dateStr,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { onDeleteWin(win.id) }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete win", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                }
                            }
                            if (idx < state.wins.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            }
                        }
                    }
                }
            }
            "assessment" -> {
                MonkPanel(contentPadding = pad, minHeight = minH) {
                    MonkSectionLabel(
                        text = title,
                        trailing = "Week of ${LocalDate.ofEpochDay(state.weekStartEpochDay).format(dateFmt)}"
                    )
                    if (box.shows("sliders")) {
                        AssessmentSlider("Discipline", disciplineScore) { disciplineScore = it }
                        AssessmentSlider("Body", bodyScore) { bodyScore = it }
                        AssessmentSlider("Mind", mindScore) { mindScore = it }
                    }
                    if (box.shows("reflection")) {
                        OutlinedTextField(value = reflection, onValueChange = { reflection = it.take(600) }, label = { Text("What worked? What drifted?") }, minLines = 2, maxLines = 4, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = nextFocus, onValueChange = { nextFocus = it.take(300) }, label = { Text("Single adjustment for next week") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                    Button(
                        onClick = { onSaveAssessment(disciplineScore, bodyScore, mindScore, reflection, nextFocus) },
                        modifier = Modifier.fillMaxWidth().testTag("save_weekly_assessment")
                    ) { Text("Save Weekly Check-in") }

                    if (box.shows("previous_weeks")) {
                        val pastAssessments = state.assessments.filter { it.weekStartEpochDay != state.weekStartEpochDay }
                        if (pastAssessments.isNotEmpty()) {
                            HorizontalDivider(modifier = Modifier.padding(top = 6.dp), color = MaterialTheme.colorScheme.outlineVariant)
                            MonkSectionLabel(text = "Previous Weeks")
                            pastAssessments.take(3).forEach { prev ->
                                val dateStr = LocalDate.ofEpochDay(prev.weekStartEpochDay).format(dateFmt)
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("$dateStr · D:${prev.disciplineScore} B:${prev.bodyScore} M:${prev.mindScore}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    if (prev.reflection.isNotBlank()) {
                                        Text(prev.reflection, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddGoal) {
        var title by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var horizon by remember { mutableStateOf(GoalHorizon.DAYS_90) }
        var linkedHabitId by remember { mutableStateOf<Long?>(null) }

        AlertDialog(
            onDismissRequest = { showAddGoal = false },
            title = { Text("New Goal") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it.take(100) }, label = { Text("Goal") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = desc, onValueChange = { desc = it.take(240) }, label = { Text("Why / milestone definition") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        GoalHorizon.entries.forEach { h ->
                            val selected = horizon == h
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer)
                                    .border(1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                                    .clickable { horizon = h }
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) { Text(h.label, style = MaterialTheme.typography.labelLarge) }
                        }
                    }
                    if (state.habits.isNotEmpty()) {
                        Text("Link to habit (optional)", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            state.habits.take(5).forEach { habit ->
                                val selected = linkedHabitId == habit.id
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer)
                                        .border(1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                                        .clickable { linkedHabitId = if (selected) null else habit.id }
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) { Text(habit.title, style = MaterialTheme.typography.labelMedium, maxLines = 1) }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { if (title.isNotBlank()) { onAddGoal(title, desc, horizon, linkedHabitId); showAddGoal = false } }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddGoal = false }) { Text("Cancel") } }
        )
    }

    if (showAddWin) {
        var title by remember { mutableStateOf("") }
        var detail by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddWin = false },
            title = { Text("Record Win / Milestone") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it.take(120) }, label = { Text("Milestone") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = detail, onValueChange = { detail = it.take(240) }, label = { Text("Quiet note (optional)") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = { if (title.isNotBlank()) { onAddWin(title, detail); showAddWin = false } }) { Text("Record") }
            },
            dismissButton = { TextButton(onClick = { showAddWin = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun AssessmentSlider(label: String, score: Int, onChange: (Int) -> Unit) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text("$score / 10", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
        }
        Slider(value = score.toFloat(), onValueChange = { onChange(it.toInt().coerceIn(1, 10)) }, valueRange = 1f..10f, steps = 8)
    }
}
