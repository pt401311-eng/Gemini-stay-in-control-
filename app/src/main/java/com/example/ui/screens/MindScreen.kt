package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.BookCourseEntity
import com.example.data.FocusMode
import com.example.data.LearningKind
import com.example.data.NoteEntity
import com.example.data.PageKey
import com.example.data.PageLayoutDefaults
import com.example.data.SkillEntity
import com.example.ui.components.CustomizablePageContainer
import com.example.ui.components.FocusTimerPanel
import com.example.ui.components.MonkCheckBox
import com.example.ui.components.MonkPanel
import com.example.ui.components.MonkSectionLabel
import com.example.ui.components.PageCustomizerCallbacks
import com.example.ui.components.ThinProgressBar
import com.example.ui.viewmodel.FocusTimerState
import com.example.ui.viewmodel.MonkUiState

@Composable
fun MindScreen(
    state: MonkUiState,
    focusTimer: FocusTimerState,
    editMode: Boolean,
    customizerCallbacks: PageCustomizerCallbacks,
    onToggleFocusTimer: () -> Unit,
    onSetFocusPreset: (Int) -> Unit,
    onSetFocusMode: (FocusMode) -> Unit,
    onSetFocusLinks: (Long?, Long?) -> Unit,
    onLogFocusNow: () -> Unit,
    onAddBook: (String, String, LearningKind, Int) -> Unit,
    onToggleBookCompleted: (BookCourseEntity) -> Unit,
    onDeleteBook: (Long) -> Unit,
    onAddSkill: (String, Int, String) -> Unit,
    onLogSkillMinutes: (SkillEntity, Int) -> Unit,
    onDeleteSkill: (Long) -> Unit,
    onSaveNote: (Long?, String, String, String) -> Unit,
    onDeleteNote: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var noteQuery by remember { mutableStateOf("") }
    var showAddBook by remember { mutableStateOf(false) }
    var showAddSkill by remember { mutableStateOf(false) }
    var editingNote by remember { mutableStateOf<NoteEntity?>(null) }
    var showNoteDialog by remember { mutableStateOf(false) }

    val filteredNotes = remember(state.notes, noteQuery) {
        val q = noteQuery.trim().lowercase()
        if (q.isEmpty()) state.notes
        else state.notes.filter {
            it.title.lowercase().contains(q) || it.content.lowercase().contains(q) || it.tag.lowercase().contains(q)
        }
    }
    val boxes = state.prefs.layoutFor(PageKey.MIND)

    CustomizablePageContainer(
        page = PageKey.MIND,
        boxes = boxes,
        editMode = editMode,
        habits = state.habits,
        doneHabitIdsToday = state.doneHabitIdsToday,
        callbacks = customizerCallbacks,
        modifier = modifier,
        headerContent = {
            Column {
                Text("Mind", style = MaterialTheme.typography.headlineLarge)
                Text(
                    text = "Deep study, skills, and quiet notes · ${state.totalFocusMinutesToday}m today",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    ) { box, pad, minH ->
        val title = PageLayoutDefaults.titleFor(PageKey.MIND, box)
        when (box.id) {
            "timer" -> {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    FocusTimerPanel(
                        state = focusTimer,
                        onToggle = onToggleFocusTimer,
                        onSetPreset = onSetFocusPreset,
                        onSelectMode = { onSetFocusMode(it) },
                        onLogNow = onLogFocusNow
                    )
                    if (box.shows("link_row") && (state.books.isNotEmpty() || state.skills.isNotEmpty())) {
                        MonkPanel(contentPadding = 12.dp) {
                            MonkSectionLabel(text = "Link Timer To")
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                item {
                                    val selected = focusTimer.linkedBookId == null && focusTimer.linkedSkillId == null
                                    LinkChip("None", selected) { onSetFocusLinks(null, null) }
                                }
                                items(state.books.filter { !it.completed }, key = { "lb_${it.id}" }) { book ->
                                    LinkChip(book.title, focusTimer.linkedBookId == book.id) {
                                        onSetFocusLinks(book.id, null)
                                    }
                                }
                                items(state.skills, key = { "ls_${it.id}" }) { skill ->
                                    LinkChip(skill.name, focusTimer.linkedSkillId == skill.id) {
                                        onSetFocusLinks(null, skill.id)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            "books" -> {
                MonkPanel(contentPadding = pad, minHeight = minH) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MonkSectionLabel(text = title, modifier = Modifier.weight(1f))
                        TextButton(onClick = { showAddBook = true }) { Text("+ Add") }
                    }
                    if (state.books.isEmpty()) {
                        Text("Add a book or course to track study hours.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        state.books.forEachIndexed { idx, book ->
                            val ratio = if (book.targetMinutes <= 0) 0f else (book.loggedMinutes.toFloat() / book.targetMinutes).coerceIn(0f, 1f)
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    MonkCheckBox(checked = book.completed, contentDescription = "Mark ${book.title} completed", onClick = { onToggleBookCompleted(book) })
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(book.title, style = MaterialTheme.typography.titleMedium, textDecoration = if (book.completed) TextDecoration.LineThrough else TextDecoration.None)
                                        Text(
                                            text = buildString {
                                                if (box.shows("author") && book.authorOrSource.isNotBlank()) append("${book.authorOrSource} · ")
                                                append("%.1f / %.1f hrs".format(book.loggedMinutes / 60f, book.targetMinutes / 60f))
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { onDeleteBook(book.id) }) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete book", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                    }
                                }
                                if (box.shows("progress_bar")) {
                                    ThinProgressBar(progress = ratio)
                                }
                            }
                            if (idx < state.books.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            }
                        }
                    }
                }
            }
            "skills" -> {
                MonkPanel(contentPadding = pad, minHeight = minH) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MonkSectionLabel(text = title, modifier = Modifier.weight(1f))
                        TextButton(onClick = { showAddSkill = true }) { Text("+ Skill") }
                    }
                    if (state.skills.isEmpty()) {
                        Text("Log deliberate hours toward craft and study.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        state.skills.forEachIndexed { idx, skill ->
                            val ratio = if (skill.targetMinutes <= 0) 0f else (skill.loggedMinutes.toFloat() / skill.targetMinutes).coerceIn(0f, 1f)
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(skill.name, style = MaterialTheme.typography.titleMedium)
                                        Text("%.1f / %.1f hrs".format(skill.loggedMinutes / 60f, skill.targetMinutes / 60f), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Row {
                                        if (box.shows("quick_log")) {
                                            TextButton(onClick = { onLogSkillMinutes(skill, 30) }) { Text("+30m") }
                                        }
                                        IconButton(onClick = { onDeleteSkill(skill.id) }) {
                                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete skill", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                                if (box.shows("progress_bar")) {
                                    ThinProgressBar(progress = ratio)
                                }
                            }
                            if (idx < state.skills.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            }
                        }
                    }
                }
            }
            "notes" -> {
                MonkPanel(contentPadding = pad, minHeight = minH) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MonkSectionLabel(text = title, modifier = Modifier.weight(1f))
                        TextButton(
                            onClick = { editingNote = null; showNoteDialog = true },
                            modifier = Modifier.testTag("add_note_button")
                        ) { Text("+ Note") }
                    }
                    if (box.shows("search_bar")) {
                        OutlinedTextField(
                            value = noteQuery,
                            onValueChange = { noteQuery = it },
                            placeholder = { Text("Search notes...") },
                            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                            trailingIcon = if (noteQuery.isNotEmpty()) {
                                { IconButton(onClick = { noteQuery = "" }) { Icon(Icons.Outlined.Close, contentDescription = "Clear search") } }
                            } else null,
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("notes_search_input")
                        )
                    }
                    if (filteredNotes.isEmpty()) {
                        Text("No matching notes.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        filteredNotes.forEachIndexed { idx, note ->
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(note.title, style = MaterialTheme.typography.titleMedium)
                                        if (box.shows("tags")) {
                                            Text(note.tag.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                    Row {
                                        IconButton(onClick = { editingNote = note; showNoteDialog = true }) {
                                            Icon(Icons.Outlined.Edit, contentDescription = "Edit note", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(onClick = { onDeleteNote(note.id) }) {
                                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete note", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                                if (box.shows("content") && note.content.isNotBlank()) {
                                    Text(note.content, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            if (idx < filteredNotes.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddBook) {
        var title by remember { mutableStateOf("") }
        var author by remember { mutableStateOf("") }
        var kind by remember { mutableStateOf(LearningKind.BOOK) }
        var hoursText by remember { mutableStateOf("6") }
        AlertDialog(
            onDismissRequest = { showAddBook = false },
            title = { Text("Add Book / Course") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it.take(100) }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = author, onValueChange = { author = it.take(80) }, label = { Text("Author / Source") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        LearningKind.entries.forEach { k -> LinkChip(k.label, kind == k) { kind = k } }
                    }
                    OutlinedTextField(value = hoursText, onValueChange = { hoursText = it.filter(Char::isDigit).take(3) }, label = { Text("Target hours") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = { if (title.isNotBlank()) { onAddBook(title, author, kind, hoursText.toIntOrNull() ?: 6); showAddBook = false } }) { Text("Add") }
            },
            dismissButton = { TextButton(onClick = { showAddBook = false }) { Text("Cancel") } }
        )
    }

    if (showAddSkill) {
        var name by remember { mutableStateOf("") }
        var hoursText by remember { mutableStateOf("20") }
        var notes by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddSkill = false },
            title = { Text("Add Skill") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it.take(80) }, label = { Text("Skill name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = hoursText, onValueChange = { hoursText = it.filter(Char::isDigit).take(4) }, label = { Text("Target hours") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = notes, onValueChange = { notes = it.take(160) }, label = { Text("Focus cue (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = { if (name.isNotBlank()) { onAddSkill(name, hoursText.toIntOrNull() ?: 20, notes); showAddSkill = false } }) { Text("Add") }
            },
            dismissButton = { TextButton(onClick = { showAddSkill = false }) { Text("Cancel") } }
        )
    }

    if (showNoteDialog) {
        var title by remember(editingNote) { mutableStateOf(editingNote?.title ?: "") }
        var tag by remember(editingNote) { mutableStateOf(editingNote?.tag ?: "General") }
        var content by remember(editingNote) { mutableStateOf(editingNote?.content ?: "") }
        AlertDialog(
            onDismissRequest = { showNoteDialog = false },
            title = { Text(if (editingNote == null) "New Note" else "Edit Note") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it.take(80) }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = tag, onValueChange = { tag = it.take(24) }, label = { Text("Tag") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = content, onValueChange = { content = it.take(4000) }, label = { Text("Content") }, minLines = 3, maxLines = 6, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = { if (title.isNotBlank() || content.isNotBlank()) { onSaveNote(editingNote?.id, title, content, tag); showNoteDialog = false } }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showNoteDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun LinkChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer)
            .border(1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
