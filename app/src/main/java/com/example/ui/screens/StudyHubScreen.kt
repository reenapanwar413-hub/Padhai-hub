package com.example.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.LibraryAdd
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.AppThemePalette
import com.example.core.ThemeMode
import com.example.data.ChapterProgress
import com.example.data.StudentProfile
import com.example.data.StudyNote
import com.example.ui.components.EmptyStateBanner
import com.example.ui.theme.SuccessEmerald

@Composable
fun StudyHubScreen(
    initialTab: Int = 0,
    profile: StudentProfile?,
    chapters: List<ChapterProgress>,
    notes: List<StudyNote>,
    currentThemeMode: ThemeMode,
    currentThemePalette: AppThemePalette,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetThemePalette: (AppThemePalette) -> Unit,
    onLoadStarterSyllabus: (studentClass: String, board: String, stream: String) -> Unit,
    onAddChapter: (subject: String, title: String, studentClass: String, board: String) -> Unit,
    onUpdateChapterProgress: (chapterId: String, pct: Int, revCount: Int, nextDate: String) -> Unit,
    onLogRevision: (ChapterProgress) -> Unit,
    onDeleteChapter: (String) -> Unit,
    onAddNote: (title: String, subject: String, chapter: String, content: String) -> Unit,
    onToggleNotePinned: (String, Boolean) -> Unit,
    onDeleteNote: (String) -> Unit,
    onSaveProfile: (String, String, String, String, String, Int) -> Unit,
    onSignOut: () -> Unit
) {
    var selectedTab by rememberSaveable(initialTab) { mutableIntStateOf(initialTab) }
    var showAddChapterDialog by remember { mutableStateOf(false) }
    var showAddNoteDialog by remember { mutableStateOf(false) }
    var viewingNote by remember { mutableStateOf<StudyNote?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 3-way sub-tabs: Chapters (9-12), Notes Vault, Profile
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Chapters", "Notes Vault", "Profile").forEachIndexed { idx, label ->
                    val active = selectedTab == idx
                    Surface(
                        onClick = { selectedTab = idx },
                        shape = RoundedCornerShape(14.dp),
                        color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .testTag("library_tab_${idx}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            when (selectedTab) {
                0 -> ChaptersTabContent(
                    profile = profile,
                    chapters = chapters,
                    onLoadStarterSyllabus = onLoadStarterSyllabus,
                    onUpdateProgress = onUpdateChapterProgress,
                    onLogRevision = onLogRevision,
                    onDeleteChapter = onDeleteChapter
                )
                1 -> NotesTabContent(
                    notes = notes,
                    onOpenNote = { viewingNote = it },
                    onTogglePinned = onToggleNotePinned,
                    onDeleteNote = onDeleteNote
                )
                else -> ProfileSection(
                    profile = profile,
                    currentThemeMode = currentThemeMode,
                    currentThemePalette = currentThemePalette,
                    onSetThemeMode = onSetThemeMode,
                    onSetThemePalette = onSetThemePalette,
                    onSaveProfile = onSaveProfile,
                    onSignOut = onSignOut
                )
            }
        }

        if (selectedTab == 0 || selectedTab == 1) {
            FloatingActionButton(
                onClick = {
                    if (selectedTab == 0) showAddChapterDialog = true else showAddNoteDialog = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(18.dp)
                    .testTag("library_add_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add chapter or note")
            }
        }
    }

    if (showAddChapterDialog) {
        AddChapterDialog(
            defaultClass = profile?.studentClass ?: "Class 10",
            defaultBoard = profile?.board ?: "CBSE",
            onDismiss = { showAddChapterDialog = false },
            onSave = { subject, title, cls, brd ->
                onAddChapter(subject, title, cls, brd)
                showAddChapterDialog = false
            }
        )
    }

    if (showAddNoteDialog) {
        AddNoteDialog(
            onDismiss = { showAddNoteDialog = false },
            onSave = { title, subject, chapter, content ->
                onAddNote(title, subject, chapter, content)
                showAddNoteDialog = false
            }
        )
    }

    viewingNote?.let { note ->
        AlertDialog(
            onDismissRequest = { viewingNote = null },
            title = {
                Column {
                    Text(note.title, style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = "${note.subject}${if (note.chapter.isNotBlank()) " • ${note.chapter}" else ""}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(text = note.content, style = MaterialTheme.typography.bodyMedium)
                }
            },
            confirmButton = {
                TextButton(onClick = { viewingNote = null }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun ChaptersTabContent(
    profile: StudentProfile?,
    chapters: List<ChapterProgress>,
    onLoadStarterSyllabus: (String, String, String) -> Unit,
    onUpdateProgress: (String, Int, Int, String) -> Unit,
    onLogRevision: (ChapterProgress) -> Unit,
    onDeleteChapter: (String) -> Unit
) {
    val studentClass = profile?.studentClass ?: "Class 10"
    val board = profile?.board ?: "CBSE"
    val stream = profile?.stream ?: "General"

    var selectedSubject by rememberSaveable { mutableStateOf("All") }
    val subjects = remember(chapters) {
        listOf("All") + chapters.map { it.subject }.distinct().sorted()
    }
    val visibleChapters = remember(chapters, selectedSubject) {
        if (selectedSubject == "All") chapters else chapters.filter { it.subject == selectedSubject }
    }
    val avgProgress = remember(visibleChapters) {
        if (visibleChapters.isEmpty()) 0 else visibleChapters.sumOf { it.progressPercent } / visibleChapters.size
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Syllabus Summary & 1-Tap Class 9-12 Loader
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "$studentClass • $board Syllabus",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "${visibleChapters.size} chapters tracked • $avgProgress% average mastery",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        FilledTonalButton(
                            onClick = { onLoadStarterSyllabus(studentClass, board, stream) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("load_starter_syllabus_button")
                        ) {
                            Icon(Icons.Default.LibraryAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Load Syllabus")
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { avgProgress / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(50))
                    )
                }
            }
        }

        if (subjects.size > 1) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(subjects) { subj ->
                        FilterChip(
                            selected = selectedSubject == subj,
                            onClick = { selectedSubject = subj },
                            label = { Text(subj) }
                        )
                    }
                }
            }
        }

        if (visibleChapters.isEmpty()) {
            item {
                EmptyStateBanner(
                    icon = Icons.Default.AutoStories,
                    title = "Start your Class 9–12 chapter tracker",
                    subtitle = "Tap 'Load Syllabus' to import $studentClass ($board) chapters or tap + to add your own."
                )
            }
        } else {
            items(visibleChapters, key = { it.id }) { chapter ->
                ChapterCard(
                    chapter = chapter,
                    onProgressCommit = { newPct ->
                        onUpdateProgress(chapter.id, newPct, chapter.revisionCount, chapter.nextRevisionDate)
                    },
                    onLogRevision = { onLogRevision(chapter) },
                    onDelete = { onDeleteChapter(chapter.id) }
                )
            }
        }
    }
}

@Composable
private fun ChapterCard(
    chapter: ChapterProgress,
    onProgressCommit: (Int) -> Unit,
    onLogRevision: () -> Unit,
    onDelete: () -> Unit
) {
    var sliderPct by remember(chapter.id, chapter.progressPercent) {
        mutableIntStateOf(chapter.progressPercent)
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = chapter.chapterTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${chapter.subject} • ${chapter.studentClass} (${chapter.board})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (chapter.status == "REVISED" || chapter.status == "COMPLETED") {
                        SuccessEmerald.copy(alpha = 0.14f)
                    } else {
                        MaterialTheme.colorScheme.secondaryContainer
                    }
                ) {
                    Text(
                        text = "$sliderPct%",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (chapter.status == "REVISED" || chapter.status == "COMPLETED") {
                            SuccessEmerald
                        } else {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        },
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Delete chapter",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Slider(
                value = sliderPct.toFloat(),
                onValueChange = { sliderPct = (it.toInt() / 5) * 5 },
                onValueChangeFinished = { onProgressCommit(sliderPct) },
                valueRange = 0f..100f
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = buildString {
                        append("Revisions: ${chapter.revisionCount}")
                        if (chapter.nextRevisionDate.isNotBlank()) {
                            append(" • Next: ${chapter.nextRevisionDate}")
                        }
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FilledTonalButton(
                    onClick = onLogRevision,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("+1 Revision", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
private fun NotesTabContent(
    notes: List<StudyNote>,
    onOpenNote: (StudyNote) -> Unit,
    onTogglePinned: (String, Boolean) -> Unit,
    onDeleteNote: (String) -> Unit
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    val filtered = remember(notes, searchQuery) {
        if (searchQuery.isBlank()) notes
        else notes.filter {
            it.title.contains(searchQuery, ignoreCase = true) ||
                it.subject.contains(searchQuery, ignoreCase = true) ||
                it.content.contains(searchQuery, ignoreCase = true)
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search your notes & AI summaries...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateBanner(
                    icon = Icons.Default.Description,
                    title = "Your Notes Vault is empty",
                    subtitle = "Tap + to write revision notes, or tap 'Save to Notes' inside AI Study Tutor."
                )
            }
        } else {
            items(filtered, key = { it.id }) { note ->
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenNote(note) }
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = note.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${note.subject} • ${note.source.replace('_', ' ')}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(onClick = { onTogglePinned(note.id, !note.pinned) }) {
                                Icon(
                                    imageVector = if (note.pinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                    contentDescription = if (note.pinned) "Unpin note" else "Pin note",
                                    tint = if (note.pinned) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { onDeleteNote(note.id) }) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Delete note",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = note.content,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AddChapterDialog(
    defaultClass: String,
    defaultBoard: String,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String) -> Unit
) {
    var subject by remember { mutableStateOf("Physics") }
    var chapterTitle by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Syllabus Chapter") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it },
                    label = { Text("Subject") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = chapterTitle,
                    onValueChange = { chapterTitle = it },
                    label = { Text("Chapter Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(subject, chapterTitle, defaultClass, defaultBoard) },
                enabled = subject.isNotBlank() && chapterTitle.isNotBlank()
            ) { Text("Add") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun AddNoteDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf("Science") }
    var chapter by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Study Note") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Note Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = subject,
                        onValueChange = { subject = it },
                        label = { Text("Subject") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = chapter,
                        onValueChange = { chapter = it },
                        label = { Text("Chapter") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("Key Points / Formulas / Summary") },
                    minLines = 4,
                    maxLines = 8,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title, subject, chapter, content) },
                enabled = title.isNotBlank() && content.isNotBlank()
            ) { Text("Save Note") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
