package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.BoxSize
import com.example.data.BreathingPattern
import com.example.data.FocusMode
import com.example.data.PageKey
import com.example.data.PageLayoutDefaults
import com.example.ui.components.BreathingTimerPanel
import com.example.ui.components.CustomizablePageContainer
import com.example.ui.components.FocusTimerPanel
import com.example.ui.components.MonkCheckBox
import com.example.ui.components.MonkPanel
import com.example.ui.components.MonkScoreBreakdownRow
import com.example.ui.components.MonkScoreRing
import com.example.ui.components.MonkSectionLabel
import com.example.ui.components.PageCustomizerCallbacks
import com.example.ui.components.SadhnaHillBanner
import com.example.ui.viewmodel.BreathingTimerState
import com.example.ui.viewmodel.FocusTimerState
import com.example.ui.viewmodel.MonkUiState

@Composable
fun MonkViewScreen(
    state: MonkUiState,
    focusTimer: FocusTimerState,
    breathingTimer: BreathingTimerState,
    editMode: Boolean,
    customizerCallbacks: PageCustomizerCallbacks,
    onToggleTask: (com.example.data.TaskEntity) -> Unit,
    onToggleHabit: (Long) -> Unit,
    onAddWater: (Int) -> Unit,
    onToggleFocusTimer: () -> Unit,
    onSetFocusPreset: (Int) -> Unit,
    onSetFocusMode: (FocusMode) -> Unit,
    onLogFocusNow: () -> Unit,
    onToggleBreathing: () -> Unit,
    onSelectBreathingPattern: (BreathingPattern) -> Unit,
    modifier: Modifier = Modifier
) {
    var showBreathing by remember { mutableStateOf(false) }
    val sacred = state.sacredTask
    val body = state.bodyToday
    val boxes = state.prefs.layoutFor(PageKey.MONK_VIEW)

    CustomizablePageContainer(
        page = PageKey.MONK_VIEW,
        boxes = boxes,
        editMode = editMode,
        habits = state.habits,
        doneHabitIdsToday = state.doneHabitIdsToday,
        callbacks = customizerCallbacks,
        maxWidth = 760.dp,
        modifier = modifier,
        headerContent = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "HARMONY · ${state.lifeSummary.standing.badgeText}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "${state.lifeSummary.overallScore}/100",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    ) { box, pad, minH ->
        val title = PageLayoutDefaults.titleFor(PageKey.MONK_VIEW, box)
        when (box.id) {
            "banner" -> {
                val h = when (box.size) {
                    BoxSize.SMALL -> 96.dp
                    BoxSize.MEDIUM -> 128.dp
                    BoxSize.LARGE -> 196.dp
                }
                SadhnaHillBanner(
                    isMonkView = true,
                    height = h,
                    showOverline = box.shows("overline"),
                    showQuote = box.shows("quote")
                )
            }
            "sacred_task" -> {
                MonkPanel(highlighted = true, contentPadding = pad, minHeight = minH) {
                    MonkSectionLabel(text = title)
                    if (sacred != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            MonkCheckBox(
                                checked = sacred.completed,
                                contentDescription = "Complete sacred task",
                                onClick = { onToggleTask(sacred) },
                                modifier = Modifier.testTag("monk_sacred_toggle")
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = sacred.title,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = if (sacred.completed) MaterialTheme.colorScheme.onSurfaceVariant
                                    else MaterialTheme.colorScheme.onSurface,
                                    textDecoration = if (sacred.completed) TextDecoration.LineThrough else TextDecoration.None
                                )
                                if (box.shows("notes") && sacred.notes.isNotBlank()) {
                                    Text(
                                        text = sacred.notes,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        Text(
                            text = "No sacred task set. Exit Monk View to select one in Sanctuary.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            "timer" -> {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (box.shows("switcher")) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { showBreathing = false },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(if (!showBreathing) "• Focus" else "Focus")
                            }
                            OutlinedButton(
                                onClick = { showBreathing = true },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(if (showBreathing) "• Breathing" else "Breathing")
                            }
                        }
                    }
                    if (showBreathing) {
                        BreathingTimerPanel(
                            state = breathingTimer,
                            onToggle = onToggleBreathing,
                            onSelectPattern = onSelectBreathingPattern
                        )
                    } else {
                        FocusTimerPanel(
                            state = focusTimer,
                            onToggle = onToggleFocusTimer,
                            onSetPreset = onSetFocusPreset,
                            onSelectMode = { onSetFocusPreset(focusTimer.totalSeconds / 60); onSetFocusMode(it) },
                            onLogNow = onLogFocusNow
                        )
                    }
                }
            }
            "checkins" -> {
                MonkPanel(contentPadding = pad, minHeight = minH) {
                    MonkSectionLabel(
                        text = title,
                        trailing = "${state.doneHabitIdsToday.size}/${state.habits.size}"
                    )
                    if (box.shows("habits")) {
                        state.habits.forEachIndexed { idx, habit ->
                            val done = habit.id in state.doneHabitIdsToday
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MonkCheckBox(
                                    checked = done,
                                    contentDescription = "Toggle ${habit.title}",
                                    onClick = { onToggleHabit(habit.id) }
                                )
                                Text(
                                    text = habit.title,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = if (done) MaterialTheme.colorScheme.onSurfaceVariant
                                    else MaterialTheme.colorScheme.onSurface,
                                    textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (idx < state.habits.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            }
                        }
                    }
                    if (box.shows("water")) {
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 4.dp),
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("Water", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = "${body?.waterMl ?: 0} / ${body?.waterGoalMl ?: state.prefs.waterGoalMl} ml",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { onAddWater(250) }) { Text("+250") }
                                OutlinedButton(onClick = { onAddWater(500) }) { Text("+500") }
                            }
                        }
                    }
                    if (box.shows("movement_sleep")) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Move: ${body?.workoutMinutes ?: 0}m",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Sleep: ${if ((body?.sleepHours ?: 0f) > 0f) "${body?.sleepHours}h" else "—"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            "score" -> {
                val ringSize = when (box.size) {
                    BoxSize.SMALL -> 64.dp
                    BoxSize.MEDIUM -> 84.dp
                    BoxSize.LARGE -> 100.dp
                }
                MonkPanel(contentPadding = pad, minHeight = minH) {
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
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MonkSectionLabel(text = title)
                                MonkScoreBreakdownRow(score = state.score)
                            }
                        }
                    }
                }
            }
        }
    }
}
