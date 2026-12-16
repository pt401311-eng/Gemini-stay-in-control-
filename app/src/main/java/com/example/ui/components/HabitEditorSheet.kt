package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.HabitCategory
import com.example.data.HabitEntity
import com.example.data.HabitGoalType
import com.example.data.HabitIconKey
import com.example.data.TimeOfDaySlot
import com.example.domain.HabitEnumMapper
import com.example.domain.StarterTemplates

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HabitEditorSheet(
    editingHabit: HabitEntity?,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        note: String,
        category: HabitCategory,
        timeOfDay: TimeOfDaySlot,
        goalType: HabitGoalType,
        targetCount: Int,
        unit: String,
        iconKey: HabitIconKey,
        scheduledDays: Set<Int>
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var title by remember(editingHabit) { mutableStateOf(editingHabit?.title ?: "") }
    var note by remember(editingHabit) { mutableStateOf(editingHabit?.note ?: "") }
    var category by remember(editingHabit) {
        mutableStateOf(editingHabit?.let { HabitEnumMapper.category(it.category) } ?: HabitCategory.MIND)
    }
    var timeOfDay by remember(editingHabit) {
        mutableStateOf(editingHabit?.let { HabitEnumMapper.timeOfDay(it.timeOfDay) } ?: TimeOfDaySlot.MORNING)
    }
    var goalType by remember(editingHabit) {
        mutableStateOf(editingHabit?.let { HabitEnumMapper.goalType(it.goalType) } ?: HabitGoalType.CHECK)
    }
    var targetCountText by remember(editingHabit) {
        mutableStateOf((editingHabit?.targetCount ?: 8).toString())
    }
    var unit by remember(editingHabit) { mutableStateOf(editingHabit?.unit ?: "glasses") }
    var iconKey by remember(editingHabit) {
        mutableStateOf(editingHabit?.let { HabitEnumMapper.iconKey(it.iconKey) } ?: HabitIconKey.LEAF)
    }
    var scheduledDays by remember(editingHabit) {
        mutableStateOf(
            if (editingHabit != null) HabitEntity.daysFromMask(editingHabit.scheduledDaysMask)
            else (1..7).toSet()
        )
    }
    var showValidationError by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (editingHabit == null) "New habit" else "Edit habit",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.action_cancel))
                }
            }

            if (editingHabit == null) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Quick ideas",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(StarterTemplates.all, key = { it.id }) { tpl ->
                            SuggestionChip(
                                onClick = {
                                    title = tpl.title
                                    note = tpl.note
                                    category = tpl.category
                                    timeOfDay = tpl.timeOfDay
                                    goalType = tpl.goalType
                                    targetCountText = tpl.targetCount.toString()
                                    unit = tpl.unit
                                    iconKey = tpl.iconKey
                                    showValidationError = false
                                },
                                label = { Text(tpl.title) },
                                icon = {
                                    Icon(
                                        imageVector = tpl.iconKey.toVector(),
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it.take(60)
                        if (showValidationError && it.isNotBlank()) showValidationError = false
                    },
                    label = { Text("Habit name") },
                    placeholder = { Text("e.g., Morning walk") },
                    singleLine = true,
                    isError = showValidationError,
                    supportingText = if (showValidationError) {
                        { Text("Please give your habit a short name") }
                    } else null,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("habit_title_input")
                )

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(160) },
                    label = { Text("Buddy cue or note (optional)") },
                    placeholder = { Text("e.g., Right after pouring morning tea") },
                    maxLines = 2,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("habit_note_input")
                )

                // Goal type
                Text(
                    text = "Goal style",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    HabitGoalType.entries.forEachIndexed { index, option ->
                        SegmentedButton(
                            shape = SegmentedButtonDefaults.itemShape(index, HabitGoalType.entries.size),
                            selected = goalType == option,
                            onClick = { goalType = option },
                            modifier = Modifier.testTag("goal_type_${option.name.lowercase()}")
                        ) {
                            Text(option.displayName)
                        }
                    }
                }

                if (goalType == HabitGoalType.COUNT) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = targetCountText,
                            onValueChange = { text ->
                                targetCountText = text.filter { it.isDigit() }.take(3)
                            },
                            label = { Text("Target") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("habit_target_input")
                        )
                        OutlinedTextField(
                            value = unit,
                            onValueChange = { unit = it.take(20) },
                            label = { Text("Unit") },
                            placeholder = { Text("glasses, min, pages") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1.6f)
                                .testTag("habit_unit_input")
                        )
                    }
                }

                // Category
                Text(
                    text = "Category",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    HabitCategory.entries.forEach { option ->
                        FilterChip(
                            selected = category == option,
                            onClick = { category = option },
                            label = { Text(option.displayName) }
                        )
                    }
                }

                // Time of day
                Text(
                    text = "When",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    TimeOfDaySlot.entries.forEach { slot ->
                        FilterChip(
                            selected = timeOfDay == slot,
                            onClick = { timeOfDay = slot },
                            label = { Text(slot.displayName) }
                        )
                    }
                }

                // Days of week schedule
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Repeat days",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(
                        onClick = { scheduledDays = (1..7).toSet() }
                    ) {
                        Text("Every day")
                    }
                }
                val dayLabels = listOf(1 to "M", 2 to "T", 3 to "W", 4 to "T", 5 to "F", 6 to "S", 7 to "S")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    dayLabels.forEach { (dayNum, label) ->
                        val active = dayNum in scheduledDays
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(
                                    if (active) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceContainer
                                )
                                .clickable {
                                    scheduledDays = if (active && scheduledDays.size > 1) {
                                        scheduledDays - dayNum
                                    } else {
                                        scheduledDays + dayNum
                                    }
                                }
                                .testTag("repeat_day_$dayNum"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = if (active) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Icon Picker
                Text(
                    text = "Icon",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HabitIconKey.entries.forEach { key ->
                        val selected = key == iconKey
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceContainerLow
                                )
                                .border(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable { iconKey = key },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = key.toVector(),
                                contentDescription = key.name.lowercase(),
                                tint = if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(stringResource(R.string.action_cancel))
                    }
                    Button(
                        onClick = {
                            if (title.isBlank()) {
                                showValidationError = true
                            } else {
                                val parsedTarget = targetCountText.toIntOrNull()?.coerceIn(1, 999) ?: 1
                                onSave(
                                    title,
                                    note,
                                    category,
                                    timeOfDay,
                                    goalType,
                                    parsedTarget,
                                    unit,
                                    iconKey,
                                    scheduledDays
                                )
                            }
                        },
                        modifier = Modifier
                            .weight(2f)
                            .testTag("save_habit_button")
                    ) {
                        Text(if (editingHabit == null) "Create habit" else "Save changes")
                    }
                }
            }
        }
    }
}
