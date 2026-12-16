package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.BreathingPattern
import com.example.data.FocusMode
import com.example.ui.viewmodel.BreathingTimerState
import com.example.ui.viewmodel.FocusTimerState

@Composable
fun FocusTimerPanel(
    state: FocusTimerState,
    onToggle: () -> Unit,
    onSetPreset: (Int) -> Unit,
    onSelectMode: (FocusMode) -> Unit,
    onLogNow: () -> Unit,
    modifier: Modifier = Modifier
) {
    val minutes = state.remainingSeconds / 60
    val seconds = state.remainingSeconds % 60
    val elapsedRatio = if (state.totalSeconds <= 0) 0f else {
        1f - (state.remainingSeconds.toFloat() / state.totalSeconds)
    }

    MonkPanel(modifier = modifier) {
        MonkSectionLabel(
            text = "${state.mode.label} Timer",
            trailing = "%d min".format(state.totalSeconds / 60)
        )
        if (!state.linkedTaskTitle.isNullOrBlank()) {
            Text(
                text = "Task: ${state.linkedTaskTitle}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Medium
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(FocusMode.FOCUS, FocusMode.READING).forEach { mode ->
                val selected = state.mode == mode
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
                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                            RoundedCornerShape(8.dp)
                        )
                        .clickable { onSelectMode(mode) }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = mode.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "%02d:%02d".format(minutes, seconds),
                style = MaterialTheme.typography.displayLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.testTag("focus_timer_display")
            )
            ThinProgressBar(progress = elapsedRatio)
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(15, 25, 45, 60).forEach { preset ->
                val active = state.totalSeconds == preset * 60
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (active) MaterialTheme.colorScheme.surfaceContainerHigh
                            else MaterialTheme.colorScheme.surfaceContainerLowest
                        )
                        .border(
                            1.dp,
                            if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                            RoundedCornerShape(8.dp)
                        )
                        .clickable { onSetPreset(preset) }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${preset}m",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (active) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = onToggle,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("focus_timer_toggle")
            ) {
                Text(if (state.running) "Pause" else "Start")
            }
            if (state.remainingSeconds < state.totalSeconds) {
                OutlinedButton(
                    onClick = onLogNow,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Log & Reset")
                }
            }
        }
    }
}

@Composable
fun BreathingTimerPanel(
    state: BreathingTimerState,
    onToggle: () -> Unit,
    onSelectPattern: (BreathingPattern) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = MaterialTheme.colorScheme.primary
    val track = MaterialTheme.colorScheme.outlineVariant
    val rawScale = when (state.phaseLabel) {
        "Inhale" -> 0.55f + 0.40f * state.phaseProgress
        "Exhale" -> 0.95f - 0.40f * state.phaseProgress
        "Hold" -> 0.88f
        else -> 0.62f
    }
    val scaleFactor by animateFloatAsState(
        targetValue = rawScale,
        animationSpec = tween(durationMillis = 120, easing = LinearEasing),
        label = "breathing_scale"
    )
    val cueText = when (state.phaseLabel) {
        "Inhale" -> "Breathe in gently through the nose"
        "Hold" -> "Rest softly — no tension"
        "Exhale" -> "Release slowly and relax your shoulders"
        "Paused" -> "Take your time, resume whenever ready"
        else -> "Find a comfortable posture and begin"
    }

    MonkPanel(modifier = modifier) {
        MonkSectionLabel(
            text = "Breathing Timer",
            trailing = "${state.completedCycles} cycles"
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BreathingPattern.entries.forEach { pattern ->
                val selected = state.pattern == pattern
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
                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                            RoundedCornerShape(8.dp)
                        )
                        .clickable { onSelectPattern(pattern) }
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = pattern.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(156.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(140.dp)) {
                val baseRadius = size.minDimension / 2f - 4.dp.toPx()
                drawCircle(
                    color = track,
                    radius = baseRadius,
                    style = Stroke(width = 1.5.dp.toPx())
                )
                drawCircle(
                    color = accent.copy(alpha = 0.14f),
                    radius = baseRadius * scaleFactor
                )
                drawCircle(
                    color = accent,
                    radius = baseRadius * scaleFactor,
                    style = Stroke(width = 2.5.dp.toPx())
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = state.phaseLabel,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (state.running) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${state.phaseRemainingSec}s",
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
        Text(
            text = cueText,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = onToggle,
                modifier = Modifier
                    .weight(1f)
                    .testTag("breathing_timer_toggle")
            ) {
                Text(if (state.running) "Stop" else "Begin ${state.pattern.label}")
            }
            if (state.running || state.completedCycles > 0) {
                TextButton(onClick = { onSelectPattern(state.pattern) }) {
                    Text("Reset")
                }
            }
        }
    }
}
