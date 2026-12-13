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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.CurriculumCatalog
import com.example.data.ExamItem
import com.example.data.StudyRepository
import com.example.data.StudyTask
import com.example.data.TimetableSlot
import com.example.ui.components.EmptyStateBanner
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.WarningAmber
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

@Composable
fun PlannerScreen(
    tasks: List<StudyTask>,
    timetable: List<TimetableSlot>,
    exams: List<ExamItem>,
    onAddTask: (title: String, subject: String, taskType: String, priority: String, dueDate: String, reminderTime: String, notes: String) -> Unit,
    onToggleTask: (String, Boolean) -> Unit,
    onDeleteTask: (String) -> Unit,
    onAddTimetableSlot: (dayOfWeek: Int, startTime: String, endTime: String, subject: String, topic: String, reminderEnabled: Boolean) -> Unit,
    onToggleSlotReminder: (String, Boolean) -> Unit,
    onDeleteSlot: (String) -> Unit,
    onAddExam: (title: String, subject: String, examDateMillis: Long, syllabusNotes: String, targetScore: Int) -> Unit,
    onDeleteExam: (String) -> Unit
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var showAddTaskDialog by remember { mutableStateOf(false) }
    var showAddSlotDialog by remember { mutableStateOf(false) }
    var showAddExamDialog by remember { mutableStateOf(false) }

    val todayDayOfWeek = remember {
        val dow = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
        if (dow == Calendar.SUNDAY) 7 else dow - 1 // 1=Mon .. 7=Sun
    }
    var selectedDay by rememberSaveable { mutableIntStateOf(todayDayOfWeek) }
    var taskFilter by rememberSaveable { mutableStateOf("ALL") }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 3-way sub-navigation: Tasks, Timetable, Exams
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Tasks", "Timetable", "Exams").forEachIndexed { idx, label ->
                    val active = selectedTab == idx
                    Surface(
                        onClick = { selectedTab = idx },
                        shape = RoundedCornerShape(14.dp),
                        color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .testTag("planner_tab_${label.lowercase()}")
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
                0 -> TasksTabContent(
                    tasks = tasks,
                    selectedFilter = taskFilter,
                    onSelectFilter = { taskFilter = it },
                    onToggleTask = onToggleTask,
                    onDeleteTask = onDeleteTask
                )
                1 -> TimetableTabContent(
                    slots = timetable,
                    selectedDay = selectedDay,
                    onSelectDay = { selectedDay = it },
                    onToggleReminder = onToggleSlotReminder,
                    onDeleteSlot = onDeleteSlot
                )
                else -> ExamsTabContent(
                    exams = exams,
                    onDeleteExam = onDeleteExam
                )
            }
        }

        FloatingActionButton(
            onClick = {
                when (selectedTab) {
                    0 -> showAddTaskDialog = true
                    1 -> showAddSlotDialog = true
                    else -> showAddExamDialog = true
                }
            },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(18.dp)
                .testTag("planner_add_fab")
        ) {
            Icon(Icons.Default.Add, contentDescription = "Add planner item")
        }
    }

    if (showAddTaskDialog) {
        AddTaskDialog(
            onDismiss = { showAddTaskDialog = false },
            onSave = { title, subject, type, priority, due, reminder, notes ->
                onAddTask(title, subject, type, priority, due, reminder, notes)
                showAddTaskDialog = false
            }
        )
    }

    if (showAddSlotDialog) {
        AddTimetableDialog(
            initialDay = selectedDay,
            onDismiss = { showAddSlotDialog = false },
            onSave = { day, start, end, subject, topic, reminder ->
                onAddTimetableSlot(day, start, end, subject, topic, reminder)
                showAddSlotDialog = false
            }
        )
    }

    if (showAddExamDialog) {
        AddExamDialog(
            onDismiss = { showAddExamDialog = false },
            onSave = { title, subject, dateMillis, syllabus, target ->
                onAddExam(title, subject, dateMillis, syllabus, target)
                showAddExamDialog = false
            }
        )
    }
}

@Composable
private fun TasksTabContent(
    tasks: List<StudyTask>,
    selectedFilter: String,
    onSelectFilter: (String) -> Unit,
    onToggleTask: (String, Boolean) -> Unit,
    onDeleteTask: (String) -> Unit
) {
    val filters = listOf("ALL" to "All", "HOMEWORK" to "Homework", "REVISION" to "Revision", "PENDING" to "Pending", "DONE" to "Done")
    val filtered = remember(tasks, selectedFilter) {
        when (selectedFilter) {
            "HOMEWORK" -> tasks.filter { it.taskType == "HOMEWORK" }
            "REVISION" -> tasks.filter { it.taskType == "REVISION" }
            "PENDING" -> tasks.filter { !it.completed }
            "DONE" -> tasks.filter { it.completed }
            else -> tasks
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(filters) { (key, label) ->
                    FilterChip(
                        selected = selectedFilter == key,
                        onClick = { onSelectFilter(key) },
                        label = { Text(label) }
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateBanner(
                    icon = Icons.Default.TaskAlt,
                    title = "No tasks in this view",
                    subtitle = "Tap + to add homework, revision goals, or daily assignments."
                )
            }
        } else {
            items(filtered, key = { it.id }) { task ->
                val priorityColor = when (task.priority) {
                    "HIGH" -> ErrorCrimson
                    "MEDIUM" -> WarningAmber
                    else -> MaterialTheme.colorScheme.primary
                }
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onToggleTask(task.id, !task.completed) }
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (task.completed) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                            contentDescription = "Toggle task completion",
                            tint = if (task.completed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = task.title,
                                style = MaterialTheme.typography.titleSmall,
                                textDecoration = if (task.completed) TextDecoration.LineThrough else null,
                                color = if (task.completed) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = priorityColor.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = task.priority,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = priorityColor,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                                Text(
                                    text = "${task.subject} • ${task.taskType.lowercase().replaceFirstChar { it.uppercase() }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (task.dueDate.isNotBlank() || task.reminderTime.isNotBlank()) {
                                Text(
                                    text = listOfNotNull(
                                        task.dueDate.takeIf { it.isNotBlank() }?.let { "Due: $it" },
                                        task.reminderTime.takeIf { it.isNotBlank() }?.let { "Reminder: $it" }
                                    ).joinToString(" • "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        IconButton(onClick = { onDeleteTask(task.id) }) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Delete task",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TimetableTabContent(
    slots: List<TimetableSlot>,
    selectedDay: Int,
    onSelectDay: (Int) -> Unit,
    onToggleReminder: (String, Boolean) -> Unit,
    onDeleteSlot: (String) -> Unit
) {
    val dayNames = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
    val daySlots = remember(slots, selectedDay) {
        slots.filter { it.dayOfWeek == selectedDay }.sortedBy { it.startTime }
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items((1..7).toList()) { dayIdx ->
                    FilterChip(
                        selected = selectedDay == dayIdx,
                        onClick = { onSelectDay(dayIdx) },
                        label = { Text(dayNames[dayIdx - 1]) }
                    )
                }
            }
        }

        if (daySlots.isEmpty()) {
            item {
                EmptyStateBanner(
                    icon = Icons.Default.CalendarMonth,
                    title = "No slots scheduled for ${dayNames[selectedDay - 1]}",
                    subtitle = "Tap + to build your daily and weekly study timetable."
                )
            }
        } else {
            items(daySlots, key = { it.id }) { slot ->
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = slot.startTime,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = slot.endTime,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = slot.subject,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (slot.topic.isNotBlank()) {
                                Text(
                                    text = slot.topic,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = slot.reminderEnabled,
                            onCheckedChange = { onToggleReminder(slot.id, it) }
                        )
                        IconButton(onClick = { onDeleteSlot(slot.id) }) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Delete timetable slot",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExamsTabContent(
    exams: List<ExamItem>,
    onDeleteExam: (String) -> Unit
) {
    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (exams.isEmpty()) {
            item {
                EmptyStateBanner(
                    icon = Icons.Default.Event,
                    title = "No upcoming exams yet",
                    subtitle = "Tap + to add board exams, pre-boards, or weekly tests for live countdowns."
                )
            }
        } else {
            items(exams, key = { it.id }) { exam ->
                val daysLeft = TimeUnit.MILLISECONDS.toDays(
                    (exam.examDateMillis - System.currentTimeMillis()).coerceAtLeast(0L)
                )
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "$daysLeft",
                                    style = MaterialTheme.typography.headlineLarge.copy(
                                        fontFamily = SpaceGroteskFontFamily
                                    ),
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                                Text(
                                    text = "days",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = exam.title,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "${exam.subject} • ${dateFmt.format(Date(exam.examDateMillis))} • Target ${exam.targetScore}%",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (exam.syllabusNotes.isNotBlank()) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = exam.syllabusNotes,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        IconButton(onClick = { onDeleteExam(exam.id) }) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Delete exam",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AddTaskDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf("Mathematics") }
    var taskType by remember { mutableStateOf("HOMEWORK") }
    var priority by remember { mutableStateOf("MEDIUM") }
    var dueDate by remember { mutableStateOf(StudyRepository.daysFromNowKey(1)) }
    var reminderTime by remember { mutableStateOf("18:00") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Study Task / Homework") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Task Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it },
                    label = { Text("Subject") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("HOMEWORK", "REVISION", "TASK").forEach { type ->
                        FilterChip(
                            selected = taskType == type,
                            onClick = { taskType = type },
                            label = { Text(type.lowercase().replaceFirstChar { it.uppercase() }) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("HIGH", "MEDIUM", "LOW").forEach { p ->
                        FilterChip(
                            selected = priority == p,
                            onClick = { priority = p },
                            label = { Text(p) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = dueDate,
                        onValueChange = { dueDate = it },
                        label = { Text("Due Date") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = reminderTime,
                        onValueChange = { reminderTime = it },
                        label = { Text("Reminder") },
                        singleLine = true,
                        modifier = Modifier.weight(0.8f)
                    )
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (optional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title, subject, taskType, priority, dueDate, reminderTime, notes) },
                enabled = title.isNotBlank()
            ) { Text("Add") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun AddTimetableDialog(
    initialDay: Int,
    onDismiss: () -> Unit,
    onSave: (Int, String, String, String, String, Boolean) -> Unit
) {
    var day by remember { mutableIntStateOf(initialDay) }
    var startTime by remember { mutableStateOf("06:30") }
    var endTime by remember { mutableStateOf("07:30") }
    var subject by remember { mutableStateOf("Physics") }
    var topic by remember { mutableStateOf("") }
    var reminder by remember { mutableStateOf(true) }
    val dayNames = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Timetable Slot") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items((1..7).toList()) { d ->
                        FilterChip(
                            selected = day == d,
                            onClick = { day = d },
                            label = { Text(dayNames[d - 1]) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = startTime,
                        onValueChange = { startTime = it },
                        label = { Text("Start (HH:mm)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = endTime,
                        onValueChange = { endTime = it },
                        label = { Text("End (HH:mm)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it },
                    label = { Text("Subject") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = topic,
                    onValueChange = { topic = it },
                    label = { Text("Chapter / Topic") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Study Reminder", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = reminder, onCheckedChange = { reminder = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(day, startTime, endTime, subject, topic, reminder) },
                enabled = subject.isNotBlank()
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun AddExamDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, Long, String, Int) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf("Mathematics") }
    var daysFromNow by remember { mutableFloatStateOf(21f) }
    var targetScore by remember { mutableFloatStateOf(90f) }
    var syllabus by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Exam Countdown") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Exam Name (e.g., CBSE Pre-Board)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it },
                    label = { Text("Subject") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Exam in ${daysFromNow.toInt()} days", style = MaterialTheme.typography.titleSmall)
                Slider(
                    value = daysFromNow,
                    onValueChange = { daysFromNow = it },
                    valueRange = 1f..180f
                )
                Text("Target Score: ${targetScore.toInt()}%", style = MaterialTheme.typography.titleSmall)
                Slider(
                    value = targetScore,
                    onValueChange = { targetScore = it },
                    valueRange = 40f..100f
                )
                OutlinedTextField(
                    value = syllabus,
                    onValueChange = { syllabus = it },
                    label = { Text("Syllabus Chapters (optional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val millis = System.currentTimeMillis() + TimeUnit.DAYS.toMillis(daysFromNow.toLong())
                    onSave(title, subject, millis, syllabus, targetScore.toInt())
                },
                enabled = title.isNotBlank()
            ) { Text("Add Exam") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
