package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.HabitCategory
import com.example.data.HabitEntity
import com.example.domain.HabitItemUi
import com.example.domain.HabitTemplate
import com.example.domain.StarterTemplates
import com.example.ui.components.BudhaEmptyState
import com.example.ui.components.CategoryFilterRow
import com.example.ui.components.StreakBadge
import com.example.ui.components.accentColor
import com.example.ui.components.toVector
import com.example.ui.viewmodel.HabitsLibraryState

@Composable
fun HabitsScreen(
    state: HabitsLibraryState,
    onQueryChange: (String) -> Unit,
    onToggleArchived: (Boolean) -> Unit,
    onSelectCategory: (HabitCategory?) -> Unit,
    onOpenDetail: (Long) -> Unit,
    onEditHabit: (HabitEntity) -> Unit,
    onSetArchived: (HabitEntity, Boolean) -> Unit,
    onDeleteHabit: (HabitEntity) -> Unit,
    onAddTemplate: (HabitTemplate) -> Unit,
    onCreateHabit: () -> Unit,
    modifier: Modifier = Modifier
) {
    var pendingDelete by remember { mutableStateOf<HabitEntity?>(null) }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .testTag("habits_library_list"),
            contentPadding = PaddingValues(top = 12.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "header") {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Your habits",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${state.activeCount} active · ${state.archivedCount} archived",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item(key = "search") {
                OutlinedTextField(
                    value = state.query,
                    onValueChange = onQueryChange,
                    placeholder = { Text("Search habits") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    trailingIcon = if (state.query.isNotEmpty()) {
                        {
                            IconButton(onClick = { onQueryChange("") }) {
                                Icon(
                                    Icons.Outlined.Close,
                                    contentDescription = stringResource(R.string.cd_clear_search)
                                )
                            }
                        }
                    } else null,
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .testTag("habits_search_input")
                )
            }

            item(key = "segmented") {
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                ) {
                    SegmentedButton(
                        selected = !state.showArchived,
                        onClick = { onToggleArchived(false) },
                        shape = SegmentedButtonDefaults.itemShape(0, 2),
                        modifier = Modifier.testTag("tab_active_habits")
                    ) {
                        Text("Active (${state.activeCount})")
                    }
                    SegmentedButton(
                        selected = state.showArchived,
                        onClick = { onToggleArchived(true) },
                        shape = SegmentedButtonDefaults.itemShape(1, 2),
                        modifier = Modifier.testTag("tab_archived_habits")
                    ) {
                        Text("Archived (${state.archivedCount})")
                    }
                }
            }

            item(key = "categories") {
                CategoryFilterRow(
                    selected = state.selectedCategory,
                    onSelect = onSelectCategory
                )
            }

            if (state.items.isEmpty()) {
                item(key = "empty") {
                    BudhaEmptyState(
                        title = if (state.showArchived) "No archived habits" else "No habits match",
                        body = if (state.showArchived) {
                            "Paused habits will rest here without losing their history."
                        } else {
                            "Create a habit or tap a starter idea below."
                        },
                        actionLabel = if (state.showArchived) null else stringResource(R.string.action_new_habit),
                        onAction = if (state.showArchived) null else onCreateHabit
                    )
                }
            } else {
                items(state.items, key = { it.habit.id }) { item ->
                    LibraryHabitRow(
                        item = item,
                        onOpen = { onOpenDetail(item.habit.id) },
                        onEdit = { onEditHabit(item.habit) },
                        onToggleArchive = { onSetArchived(item.habit, !item.habit.archived) },
                        onRequestDelete = { pendingDelete = item.habit },
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )
                }
            }

            if (!state.showArchived) {
                item(key = "templates_header") {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Starter ideas",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )
                }
                item(key = "templates_row") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(StarterTemplates.all, key = { it.id }) { tpl ->
                            Surface(
                                modifier = Modifier
                                    .widthIn(min = 160.dp, max = 180.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .clickable { onAddTemplate(tpl) }
                                    .testTag("template_card_${tpl.id}"),
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(tpl.category.accentColor().copy(alpha = 0.14f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = tpl.iconKey.toVector(),
                                                contentDescription = null,
                                                tint = tpl.category.accentColor(),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Icon(
                                            imageVector = Icons.Rounded.Add,
                                            contentDescription = "Add ${tpl.title}",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Text(
                                        text = tpl.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${tpl.category.displayName} · ${tpl.timeOfDay.displayName}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete habit?") },
            text = { Text("Deleting \"${target.title}\" removes its check-in history from this device.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteHabit(target)
                        pendingDelete = null
                    },
                    modifier = Modifier.testTag("confirm_delete_habit")
                ) {
                    Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun LibraryHabitRow(
    item: HabitItemUi,
    onOpen: () -> Unit,
    onEdit: () -> Unit,
    onToggleArchive: () -> Unit,
    onRequestDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    var menuOpen by remember { mutableStateOf(false) }
    val accent = item.category.accentColor()
    val scheduledDaysCount = HabitEntity.daysFromMask(item.habit.scheduledDaysMask).size
    val scheduleText = if (scheduledDaysCount == 7) "Every day" else "$scheduledDaysCount days/week"

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onOpen),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        tonalElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = item.iconKey.toVector(),
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = item.habit.title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    StreakBadge(days = item.currentStreak)
                }
                Text(
                    text = "${item.category.displayName} · $scheduleText · ${(item.completionRate30d * 100).toInt()}% (30d)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box {
                IconButton(onClick = { menuOpen = true }) {
                    Icon(
                        imageVector = Icons.Outlined.MoreVert,
                        contentDescription = stringResource(R.string.cd_more_options)
                    )
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.action_edit)) },
                        leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                        onClick = {
                            menuOpen = false
                            onEdit()
                        }
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                if (item.habit.archived) stringResource(R.string.action_restore)
                                else stringResource(R.string.action_archive)
                            )
                        },
                        leadingIcon = {
                            Icon(
                                if (item.habit.archived) Icons.Outlined.Unarchive else Icons.Outlined.Archive,
                                contentDescription = null
                            )
                        },
                        onClick = {
                            menuOpen = false
                            onToggleArchive()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.action_delete)) },
                        leadingIcon = {
                            Icon(
                                Icons.Outlined.DeleteOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error
                            )
                        },
                        onClick = {
                            menuOpen = false
                            onRequestDelete()
                        }
                    )
                }
            }
        }
    }
}
