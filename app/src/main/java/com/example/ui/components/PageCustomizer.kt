package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.CheckBoxOutlineBlank
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.BoxConfig
import com.example.data.BoxSize
import com.example.data.BoxWidth
import com.example.data.CustomBoxKind
import com.example.data.CustomCheckItem
import com.example.data.HabitEntity
import com.example.data.PageKey
import com.example.data.PageLayoutDefaults

data class PageCustomizerCallbacks(
    val onDone: () -> Unit,
    val onMoveBox: (PageKey, String, Int) -> Unit,
    val onDeleteBox: (PageKey, String) -> Unit,
    val onCycleBoxSize: (PageKey, String) -> Unit,
    val onToggleBoxWidth: (PageKey, String) -> Unit,
    val onUpdateBox: (PageKey, BoxConfig) -> Unit,
    val onAddBuiltInBox: (PageKey, String) -> Unit,
    val onAddCustomBox: (PageKey, CustomBoxKind, String, String, Int) -> Unit,
    val onSetVisiblePageBoxes: (PageKey, Set<String>) -> Unit,
    val onResetPage: (PageKey) -> Unit,
    val onToggleHabitToday: (Long) -> Unit = {}
)

/**
 * Reusable customizable LazyColumn container for any LIFE OF MONK page.
 * Supports:
 * - Add (restore built-in boxes or create custom Note/Checklist/Counter/Habit Picker boxes)
 * - Delete (remove any box from the page)
 * - Resize (Small/Medium/Large height & padding, plus Full/Half side-by-side width)
 * - Select content per page & per box
 */
@Composable
fun CustomizablePageContainer(
    page: PageKey,
    boxes: List<BoxConfig>,
    editMode: Boolean,
    habits: List<HabitEntity>,
    doneHabitIdsToday: Set<Long>,
    callbacks: PageCustomizerCallbacks,
    modifier: Modifier = Modifier,
    maxWidth: Dp = 680.dp,
    sectionSpacing: Dp = 14.dp,
    headerContent: (@Composable () -> Unit)? = null,
    footerContent: (@Composable () -> Unit)? = null,
    renderBuiltInBox: @Composable (box: BoxConfig, paddingDp: Dp, minHeightDp: Dp) -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var showPageItemsDialog by remember { mutableStateOf(false) }
    var editingBox by remember { mutableStateOf<BoxConfig?>(null) }

    // Group adjacent HALF-width boxes into paired rows when not editing
    val rows: List<List<Pair<Int, BoxConfig>>> = remember(boxes, editMode) {
        val indexed = boxes.mapIndexed { i, b -> i to b }
        if (editMode) {
            // Keep one box per row in edit mode so controls stay spacious and tappable
            indexed.map { listOf(it) }
        } else {
            val out = mutableListOf<List<Pair<Int, BoxConfig>>>()
            var i = 0
            while (i < indexed.size) {
                val cur = indexed[i]
                val next = indexed.getOrNull(i + 1)
                if (cur.second.width == BoxWidth.HALF && next != null && next.second.width == BoxWidth.HALF) {
                    out.add(listOf(cur, next))
                    i += 2
                } else {
                    out.add(listOf(cur))
                    i += 1
                }
            }
            out
        }
    }

    val containerMaxWidth = maxWidth
    androidx.compose.foundation.layout.BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val horizontalPad = if (this.maxWidth >= 600.dp) 24.dp else 16.dp
        LazyColumn(
            modifier = Modifier
                .widthIn(max = containerMaxWidth)
                .fillMaxSize()
                .testTag("${page.name.lowercase()}_screen"),
            contentPadding = PaddingValues(
                start = horizontalPad,
                end = horizontalPad,
                top = 16.dp,
                bottom = 28.dp
            ),
            verticalArrangement = Arrangement.spacedBy(sectionSpacing)
        ) {
            if (editMode) {
                item(key = "customize_toolbar") {
                    CustomizeToolbar(
                        pageLabel = page.label,
                        onAddBox = { showAddDialog = true },
                        onSelectPageItems = { showPageItemsDialog = true },
                        onReset = { callbacks.onResetPage(page) },
                        onDone = callbacks.onDone
                    )
                }
            }

            if (headerContent != null) {
                item(key = "page_header") {
                    headerContent()
                }
            }

            if (boxes.isEmpty()) {
                item(key = "empty_page") {
                    MonkPanel {
                        Text(
                            text = "This page is quiet and empty.",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Use Add Box to place built-in sections or custom notes, checklists, counters, and habits here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(onClick = { showAddDialog = true }) {
                            Text("+ Add Box")
                        }
                    }
                }
            } else {
                itemsIndexed(
                    items = rows,
                    key = { _, row -> row.joinToString("_") { it.second.id } }
                ) { _, row ->
                    if (row.size == 2) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            row.forEach { (_, box) ->
                                Box(modifier = Modifier.weight(1f)) {
                                    RenderSingleBox(
                                        box = box,
                                        habits = habits,
                                        doneHabitIdsToday = doneHabitIdsToday,
                                        onUpdateBox = { callbacks.onUpdateBox(page, it) },
                                        onToggleHabitToday = callbacks.onToggleHabitToday,
                                        renderBuiltInBox = renderBuiltInBox
                                    )
                                }
                            }
                        }
                    } else {
                        val (flatIndex, box) = row.first()
                        val boxTitle = PageLayoutDefaults.titleFor(page, box)
                        EditableBoxFrame(
                            title = boxTitle,
                            box = box,
                            editMode = editMode,
                            canMoveUp = flatIndex > 0,
                            canMoveDown = flatIndex < boxes.lastIndex,
                            onMoveUp = { callbacks.onMoveBox(page, box.id, -1) },
                            onMoveDown = { callbacks.onMoveBox(page, box.id, 1) },
                            onCycleSize = { callbacks.onCycleBoxSize(page, box.id) },
                            onToggleWidth = { callbacks.onToggleBoxWidth(page, box.id) },
                            onEditContent = { editingBox = box },
                            onDelete = { callbacks.onDeleteBox(page, box.id) }
                        ) {
                            RenderSingleBox(
                                box = box,
                                habits = habits,
                                doneHabitIdsToday = doneHabitIdsToday,
                                onUpdateBox = { callbacks.onUpdateBox(page, it) },
                                onToggleHabitToday = callbacks.onToggleHabitToday,
                                renderBuiltInBox = renderBuiltInBox
                            )
                        }
                    }
                }
            }

            if (editMode) {
                item(key = "add_box_footer") {
                    OutlinedButton(
                        onClick = { showAddDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("customize_add_box_button")
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("Add Box to ${page.label}")
                    }
                }
            }

            if (footerContent != null) {
                item(key = "page_footer") { footerContent() }
            }

            item(key = "bottom_space") { Spacer(modifier = Modifier.height(14.dp)) }
        }
    }

    if (showAddDialog) {
        val hiddenBuiltIns = PageLayoutDefaults.catalog[page].orEmpty()
            .filter { spec -> boxes.none { it.id == spec.id } }
        AddBoxDialog(
            pageLabel = page.label,
            hiddenBuiltIns = hiddenBuiltIns.map { it.id to "${it.title} — ${it.subtitle}" },
            onDismiss = { showAddDialog = false },
            onAddBuiltIn = { id ->
                callbacks.onAddBuiltInBox(page, id)
                showAddDialog = false
            },
            onCreateCustom = { kind, title, content, target ->
                callbacks.onAddCustomBox(page, kind, title, content, target)
                showAddDialog = false
            }
        )
    }

    if (showPageItemsDialog) {
        PageBoxesDialog(
            page = page,
            currentBoxes = boxes,
            onDismiss = { showPageItemsDialog = false },
            onSave = { selectedIds ->
                callbacks.onSetVisiblePageBoxes(page, selectedIds)
                showPageItemsDialog = false
            }
        )
    }

    editingBox?.let { target ->
        BoxContentDialog(
            page = page,
            box = target,
            allHabits = habits,
            onDismiss = { editingBox = null },
            onSave = { updated ->
                callbacks.onUpdateBox(page, updated)
                editingBox = null
            }
        )
    }
}

@Composable
private fun RenderSingleBox(
    box: BoxConfig,
    habits: List<HabitEntity>,
    doneHabitIdsToday: Set<Long>,
    onUpdateBox: (BoxConfig) -> Unit,
    onToggleHabitToday: (Long) -> Unit,
    renderBuiltInBox: @Composable (BoxConfig, Dp, Dp) -> Unit
) {
    val paddingDp = box.size.paddingDp.dp
    val minHeightDp = box.size.minHeightDp.dp
    if (box.customKind != null) {
        CustomBoxCard(
            box = box,
            habits = habits,
            doneHabitIdsToday = doneHabitIdsToday,
            paddingDp = paddingDp,
            minHeightDp = minHeightDp,
            onUpdateBox = onUpdateBox,
            onToggleHabitToday = onToggleHabitToday
        )
    } else {
        renderBuiltInBox(box, paddingDp, minHeightDp)
    }
}

@Composable
private fun CustomizeToolbar(
    pageLabel: String,
    onAddBox: () -> Unit,
    onSelectPageItems: () -> Unit,
    onReset: () -> Unit,
    onDone: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
            .padding(12.dp)
            .testTag("customize_toolbar"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Customizing $pageLabel",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Add, delete, resize, or pick items inside each box",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Button(
                onClick = onDone,
                modifier = Modifier.testTag("customize_done_button")
            ) {
                Text("Done")
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(onClick = onAddBox, modifier = Modifier.weight(1f)) {
                Text("+ Add")
            }
            OutlinedButton(onClick = onSelectPageItems, modifier = Modifier.weight(1.2f)) {
                Text("Page Items")
            }
            IconButton(onClick = onReset) {
                Icon(Icons.Outlined.RestartAlt, contentDescription = "Reset page to default")
            }
        }
    }
}

@Composable
private fun EditableBoxFrame(
    title: String,
    box: BoxConfig,
    editMode: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onCycleSize: () -> Unit,
    onToggleWidth: () -> Unit,
    onEditContent: () -> Unit,
    onDelete: () -> Unit,
    content: @Composable () -> Unit
) {
    if (!editMode) {
        content()
        return
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .border(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.4f))
            .padding(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                modifier = Modifier.weight(1f)
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onMoveUp, enabled = canMoveUp) {
                    Icon(Icons.Outlined.ArrowUpward, contentDescription = "Move up", modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onMoveDown, enabled = canMoveDown) {
                    Icon(Icons.Outlined.ArrowDownward, contentDescription = "Move down", modifier = Modifier.size(18.dp))
                }
                IconButton(
                    onClick = onEditContent,
                    modifier = Modifier.testTag("box_edit_${box.id}")
                ) {
                    Icon(Icons.Outlined.Tune, contentDescription = "Customize box content", modifier = Modifier.size(18.dp))
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("box_delete_${box.id}")
                ) {
                    Icon(
                        Icons.Outlined.DeleteOutline,
                        contentDescription = "Remove box",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SmallControlChip(
                label = "Size: ${box.size.label}",
                onClick = onCycleSize,
                modifier = Modifier
                    .weight(1f)
                    .testTag("box_resize_${box.id}")
            )
            SmallControlChip(
                label = "Width: ${box.width.label}",
                onClick = onToggleWidth,
                modifier = Modifier
                    .weight(1f)
                    .testTag("box_width_${box.id}")
            )
        }
        content()
    }
}

@Composable
private fun SmallControlChip(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun CustomBoxCard(
    box: BoxConfig,
    habits: List<HabitEntity>,
    doneHabitIdsToday: Set<Long>,
    paddingDp: Dp,
    minHeightDp: Dp,
    onUpdateBox: (BoxConfig) -> Unit,
    onToggleHabitToday: (Long) -> Unit
) {
    val title = box.customTitle?.takeIf { it.isNotBlank() } ?: box.customKind?.label ?: "Custom Box"
    MonkPanel(contentPadding = paddingDp, minHeight = minHeightDp) {
        MonkSectionLabel(text = title)
        when (box.customKind) {
            CustomBoxKind.TEXT -> {
                Text(
                    text = box.customText.ifBlank { "Tap edit in Customize mode to write your intention or note." },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (box.customText.isNotBlank()) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            CustomBoxKind.CHECKLIST -> {
                if (box.customItems.isEmpty()) {
                    Text(
                        text = "No items yet. Tap the tune icon in Customize mode to add items.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    box.customItems.forEach { item ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MonkCheckBox(
                                checked = item.checked,
                                contentDescription = "Toggle ${item.text}",
                                onClick = {
                                    val nextItems = box.customItems.map {
                                        if (it.id == item.id) it.copy(checked = !it.checked) else it
                                    }
                                    onUpdateBox(box.copy(customItems = nextItems))
                                }
                            )
                            Text(
                                text = item.text,
                                style = MaterialTheme.typography.bodyMedium,
                                textDecoration = if (item.checked) TextDecoration.LineThrough else TextDecoration.None,
                                color = if (item.checked) MaterialTheme.colorScheme.onSurfaceVariant
                                else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
            CustomBoxKind.COUNTER -> {
                Text(
                    text = "${box.counterValue} / ${box.counterTarget}",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                ThinProgressBar(progress = box.counterValue.toFloat() / box.counterTarget.coerceAtLeast(1))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { onUpdateBox(box.copy(counterValue = (box.counterValue - 1).coerceAtLeast(0))) },
                        modifier = Modifier.weight(1f)
                    ) { Text("-1") }
                    Button(
                        onClick = { onUpdateBox(box.copy(counterValue = box.counterValue + 1)) },
                        modifier = Modifier.weight(1f)
                    ) { Text("+1") }
                    OutlinedButton(
                        onClick = { onUpdateBox(box.copy(counterValue = 0)) },
                        modifier = Modifier.weight(1f)
                    ) { Text("0") }
                }
            }
            CustomBoxKind.HABIT_PICK -> {
                val chosen = habits.filter { it.id in box.selectedHabitIds }
                if (chosen.isEmpty()) {
                    Text(
                        text = "Select which habits belong in this box from the tune button in Customize mode.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    chosen.forEach { habit ->
                        val done = habit.id in doneHabitIdsToday
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MonkCheckBox(
                                checked = done,
                                contentDescription = "Toggle ${habit.title}",
                                onClick = { onToggleHabitToday(habit.id) }
                            )
                            Text(
                                text = habit.title,
                                style = MaterialTheme.typography.bodyMedium,
                                textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None,
                                color = if (done) MaterialTheme.colorScheme.onSurfaceVariant
                                else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
            null -> Unit
        }
    }
}

@Composable
private fun AddBoxDialog(
    pageLabel: String,
    hiddenBuiltIns: List<Pair<String, String>>,
    onDismiss: () -> Unit,
    onAddBuiltIn: (String) -> Unit,
    onCreateCustom: (CustomBoxKind, String, String, Int) -> Unit
) {
    var selectedKind by remember { mutableStateOf(CustomBoxKind.TEXT) }
    var title by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    var targetText by remember { mutableStateOf("10") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Box to $pageLabel") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (hiddenBuiltIns.isNotEmpty()) {
                    MonkSectionLabel(text = "Restore Hidden Box")
                    hiddenBuiltIns.forEach { (id, desc) ->
                        OutlinedButton(
                            onClick = { onAddBuiltIn(id) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(desc, maxLines = 1)
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }

                MonkSectionLabel(text = "Create Custom Box")
                val kindRows = remember { CustomBoxKind.entries.chunked(2) }
                kindRows.forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        pair.forEach { kind ->
                            val selected = selectedKind == kind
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
                                        if (selected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.outlineVariant,
                                        RoundedCornerShape(8.dp)
                                    )
                                    .clickable { selectedKind = kind }
                                    .padding(horizontal = 8.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(kind.label, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(48) },
                    label = { Text("Box title") },
                    placeholder = { Text(selectedKind.label) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (selectedKind == CustomBoxKind.TEXT) {
                    OutlinedTextField(
                        value = content,
                        onValueChange = { content = it.take(500) },
                        label = { Text("Calm text / intention") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else if (selectedKind == CustomBoxKind.CHECKLIST) {
                    OutlinedTextField(
                        value = content,
                        onValueChange = { content = it.take(500) },
                        label = { Text("Items (one per line)") },
                        placeholder = { Text("Stretch\nJournal 3 lines\nDrink tea") },
                        minLines = 2,
                        maxLines = 5,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else if (selectedKind == CustomBoxKind.COUNTER) {
                    OutlinedTextField(
                        value = targetText,
                        onValueChange = { targetText = it.filter(Char::isDigit).take(3) },
                        label = { Text("Daily target") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onCreateCustom(
                        selectedKind,
                        title.ifBlank { selectedKind.label },
                        content,
                        targetText.toIntOrNull() ?: 10
                    )
                }
            ) { Text("Create Box") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun PageBoxesDialog(
    page: PageKey,
    currentBoxes: List<BoxConfig>,
    onDismiss: () -> Unit,
    onSave: (Set<String>) -> Unit
) {
    val catalog = PageLayoutDefaults.catalog[page].orEmpty()
    val customBoxes = currentBoxes.filter { it.customKind != null }
    var selected by remember(currentBoxes) { mutableStateOf(currentBoxes.map { it.id }.toSet()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${page.label} Boxes") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Select which boxes appear on this page:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                catalog.forEach { spec ->
                    val checked = spec.id in selected
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                selected = if (checked) selected - spec.id else selected + spec.id
                            }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = {
                                selected = if (it) selected + spec.id else selected - spec.id
                            }
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(spec.title, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                spec.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                if (customBoxes.isNotEmpty()) {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    MonkSectionLabel(text = "Custom Boxes")
                    customBoxes.forEach { box ->
                        val checked = box.id in selected
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selected = if (checked) selected - box.id else selected + box.id
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = {
                                    selected = if (it) selected + box.id else selected - box.id
                                }
                            )
                            Text(
                                text = box.customTitle ?: box.customKind?.label ?: "Custom Box",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(selected) }) { Text("Apply") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun BoxContentDialog(
    page: PageKey,
    box: BoxConfig,
    allHabits: List<HabitEntity>,
    onDismiss: () -> Unit,
    onSave: (BoxConfig) -> Unit
) {
    val spec = PageLayoutDefaults.specFor(page, box.id)
    var titleText by remember(box) { mutableStateOf(box.customTitle ?: "") }
    var size by remember(box) { mutableStateOf(box.size) }
    var width by remember(box) { mutableStateOf(box.width) }
    var hidden by remember(box) { mutableStateOf(box.hiddenOptions) }
    var customText by remember(box) { mutableStateOf(box.customText) }
    var checklistRaw by remember(box) { mutableStateOf(box.customItems.joinToString("\n") { it.text }) }
    var counterTargetText by remember(box) { mutableStateOf(box.counterTarget.toString()) }
    var selectedHabitIds by remember(box) { mutableStateOf(box.selectedHabitIds) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Customize Box") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = titleText,
                    onValueChange = { titleText = it.take(48) },
                    label = { Text("Box title (optional)") },
                    placeholder = { Text(PageLayoutDefaults.titleFor(page, box)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                MonkSectionLabel(text = "Resize")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BoxSize.entries.forEach { s ->
                        val active = size == s
                        SmallControlChip(
                            label = if (active) "• ${s.label}" else s.label,
                            onClick = { size = s },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    SmallControlChip(
                        label = "Width: ${width.label}",
                        onClick = { width = width.toggle() },
                        modifier = Modifier.weight(1.4f)
                    )
                }

                if (spec != null && spec.options.isNotEmpty()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    MonkSectionLabel(text = "Items Inside Box")
                    spec.options.forEach { opt ->
                        val visible = opt.key !in hidden
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    hidden = if (visible) hidden + opt.key else hidden - opt.key
                                },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = visible,
                                onCheckedChange = { checked ->
                                    hidden = if (checked) hidden - opt.key else hidden + opt.key
                                }
                            )
                            Text(opt.label, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }

                when (box.customKind) {
                    CustomBoxKind.TEXT -> {
                        OutlinedTextField(
                            value = customText,
                            onValueChange = { customText = it.take(500) },
                            label = { Text("Calm text / intention") },
                            minLines = 2,
                            maxLines = 5,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    CustomBoxKind.CHECKLIST -> {
                        OutlinedTextField(
                            value = checklistRaw,
                            onValueChange = { checklistRaw = it.take(600) },
                            label = { Text("Checklist items (one per line)") },
                            minLines = 3,
                            maxLines = 6,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    CustomBoxKind.COUNTER -> {
                        OutlinedTextField(
                            value = counterTargetText,
                            onValueChange = { counterTargetText = it.filter(Char::isDigit).take(3) },
                            label = { Text("Daily target") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    CustomBoxKind.HABIT_PICK -> {
                        MonkSectionLabel(text = "Select Habits to Show")
                        if (allHabits.isEmpty()) {
                            Text(
                                text = "Add habits in Discipline first.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            allHabits.forEach { habit ->
                                val picked = habit.id in selectedHabitIds
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            selectedHabitIds = if (picked) selectedHabitIds - habit.id else selectedHabitIds + habit.id
                                        },
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = picked,
                                        onCheckedChange = {
                                            selectedHabitIds = if (it) selectedHabitIds + habit.id else selectedHabitIds - habit.id
                                        }
                                    )
                                    Text(habit.title, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                    null -> Unit
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val rebuiltItems = if (box.customKind == CustomBoxKind.CHECKLIST) {
                        val existingByText = box.customItems.associateBy { it.text }
                        checklistRaw.lines().map { it.trim() }.filter { it.isNotEmpty() }.mapIndexed { i, line ->
                            val prev = existingByText[line]
                            CustomCheckItem(
                                id = prev?.id ?: "${box.id}_$i",
                                text = line.take(80),
                                checked = prev?.checked ?: false
                            )
                        }
                    } else box.customItems
                    onSave(
                        box.copy(
                            customTitle = titleText.trim().ifBlank { null },
                            size = size,
                            width = width,
                            hiddenOptions = hidden,
                            customText = customText.trim(),
                            customItems = rebuiltItems,
                            counterTarget = counterTargetText.toIntOrNull()?.coerceIn(1, 999) ?: box.counterTarget,
                            selectedHabitIds = selectedHabitIds
                        )
                    )
                }
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
