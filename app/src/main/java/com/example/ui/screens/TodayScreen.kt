package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.HabitCategory
import com.example.data.TimeOfDaySlot
import com.example.domain.HabitItemUi
import com.example.ui.components.BudhaEmptyState
import com.example.ui.components.CategoryFilterRow
import com.example.ui.components.HabitCheckCard
import com.example.ui.components.ProgressRing
import com.example.ui.components.WeekStrip
import com.example.ui.viewmodel.TodayUiState
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

@Composable
fun TodayScreen(
    state: TodayUiState,
    buddyName: String,
    hapticsEnabled: Boolean,
    onSelectDate: (LocalDate) -> Unit,
    onSelectCategory: (HabitCategory?) -> Unit,
    onToggleHabit: (HabitItemUi) -> Unit,
    onStepHabit: (HabitItemUi, Int) -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    onCreateHabit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val greeting = remember {
        val hour = LocalTime.now().hour
        when {
            hour < 12 -> "Good morning"
            hour < 17 -> "Good afternoon"
            else -> "Good evening"
        }
    }
    val dateFormatter = remember { DateTimeFormatter.ofPattern("EEEE, MMM d") }
    val grouped = remember(state.filteredHabits) {
        val order = listOf(
            TimeOfDaySlot.MORNING,
            TimeOfDaySlot.AFTERNOON,
            TimeOfDaySlot.EVENING,
            TimeOfDaySlot.ANYTIME
        )
        order.mapNotNull { slot ->
            val list = state.filteredHabits.filter { it.timeOfDay == slot }
            if (list.isEmpty()) null else slot to list
        }
    }
    val completionRatio = if (state.totalCount == 0) 0f else {
        state.completedCount.toFloat() / state.totalCount.toFloat()
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .testTag("today_list"),
            contentPadding = PaddingValues(top = 12.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            item(key = "header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = state.selectedDate.format(dateFormatter),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = greeting,
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    if (state.bestActiveStreak > 0) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LocalFireDepartment,
                                    contentDescription = "Best streak",
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "${state.bestActiveStreak}d",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }
                }
            }

            // Hero Buddy Sanctuary Card
            item(key = "buddy_hero") {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    tonalElevation = 2.dp
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Image(
                            painter = painterResource(id = R.drawable.img_budha_buddy),
                            contentDescription = stringResource(R.string.cd_buddy_banner),
                            contentScale = ContentScale.Crop,
                            alpha = 0.34f,
                            modifier = Modifier.matchParentSize()
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.94f),
                                            MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.55f)
                                        )
                                    )
                                )
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            ProgressRing(
                                progress = completionRatio,
                                size = 82.dp,
                                strokeWidth = 9.dp
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "${(completionRatio * 100).toInt()}%",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "${state.completedCount}/${state.totalCount}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = buddyName,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = state.buddyMessage,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (state.selectedDate != state.today) {
                                    Text(
                                        text = "Viewing earlier day",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 7-day strip
            item(key = "week_strip") {
                WeekStrip(
                    dates = state.weekDates,
                    selectedDate = state.selectedDate,
                    today = state.today,
                    progressByDay = state.completedByDay,
                    onSelectDate = onSelectDate
                )
            }

            // Category filters
            if (state.hasAnyActiveHabit) {
                item(key = "category_chips") {
                    CategoryFilterRow(
                        selected = state.selectedCategory,
                        onSelect = onSelectCategory
                    )
                }
            }

            // Empty states or grouped habits
            if (!state.hasAnyActiveHabit) {
                item(key = "empty_all") {
                    BudhaEmptyState(
                        title = stringResource(R.string.empty_habits_title),
                        body = stringResource(R.string.empty_habits_body),
                        actionLabel = stringResource(R.string.action_new_habit),
                        onAction = onCreateHabit
                    )
                }
            } else if (grouped.isEmpty()) {
                item(key = "empty_filtered") {
                    BudhaEmptyState(
                        title = stringResource(R.string.empty_filter_title),
                        body = stringResource(R.string.empty_filter_body),
                        actionLabel = stringResource(R.string.action_new_habit),
                        onAction = onCreateHabit
                    )
                }
            } else {
                grouped.forEach { (slot, habitsInSlot) ->
                    item(key = "header_${slot.name}") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 22.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val icon = when (slot) {
                                TimeOfDaySlot.MORNING -> Icons.Rounded.WbTwilight
                                TimeOfDaySlot.AFTERNOON -> Icons.Rounded.WbSunny
                                TimeOfDaySlot.EVENING -> Icons.Outlined.Bedtime
                                TimeOfDaySlot.ANYTIME -> Icons.Outlined.Schedule
                            }
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = slot.displayName,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.weight(1f))
                            val doneInSlot = habitsInSlot.count { it.completedToday }
                            Text(
                                text = "$doneInSlot/${habitsInSlot.size}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    items(habitsInSlot, key = { it.habit.id }) { item ->
                        AnimatedVisibility(
                            visible = true,
                            enter = fadeIn(),
                            exit = fadeOut()
                        ) {
                            HabitCheckCard(
                                item = item,
                                onToggle = {
                                    if (hapticsEnabled) {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    }
                                    onToggleHabit(item)
                                },
                                onIncrement = {
                                    if (hapticsEnabled) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    onStepHabit(item, 1)
                                },
                                onDecrement = {
                                    if (hapticsEnabled) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    onStepHabit(item, -1)
                                },
                                onOpenDetail = { onOpenHabitDetail(item.habit.id) },
                                modifier = Modifier.padding(horizontal = 20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
