package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.FocusSchedule
import com.example.ui.components.EmptyStateBanner
import com.example.ui.theme.SuccessEmerald
import java.util.Calendar

@Composable
fun FocusSchedulesSection(
    schedules: List<FocusSchedule>,
    shortsDetoxEnabled: Boolean,
    mindfulPauseSeconds: Int,
    onToggleShortsDetox: (Boolean) -> Unit,
    onSetMindfulPauseSeconds: (Int) -> Unit,
    onLoadStarterSchedules: () -> Unit,
    onAddSchedule: (
        title: String,
        scheduleType: String,
        startTime: String,
        endTime: String,
        daysMask: String,
        blockedCategories: String,
        strictMode: Boolean
    ) -> Unit,
    onToggleScheduleEnabled: (String, Boolean) -> Unit,
    onToggleScheduleStrict: (String, Boolean) -> Unit,
    onDeleteSchedule: (String) -> Unit,
    onLaunchScheduledSession: (FocusSchedule) -> Unit
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var showMindfulPreview by remember { mutableStateOf(false) }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Short-Form Detox & Mindful Pause Guard Card (Regain Pro Feature — Free!)
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Block,
                            contentDescription = "Shorts detox",
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "Reels & Shorts Detox Guard",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = "FREE PRO",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = "Pause mindless scrolling habits with guided breathing friction",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = shortsDetoxEnabled,
                            onCheckedChange = onToggleShortsDetox,
                            modifier = Modifier.testTag("shorts_detox_switch")
                        )
                    }

                    Text(
                        text = "Mindful Pause Delay Duration",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(5, 10, 15).forEach { sec ->
                            FilterChip(
                                selected = mindfulPauseSeconds == sec,
                                onClick = { onSetMindfulPauseSeconds(sec) },
                                label = { Text("${sec}s Breath") },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = { showMindfulPreview = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("try_mindful_pause_button")
                    ) {
                        Icon(Icons.Default.SelfImprovement, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Start Mindful Pause Exercise (${mindfulPauseSeconds}s)")
                    }
                }
            }
        }

        // 2. Unlimited Automated Focus & Block Schedules Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Unlimited Focus Schedules",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Auto routines for Study Blocks, Exam Lockdown & Bedtime",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                FilledTonalButton(
                    onClick = { showCreateDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("add_focus_schedule_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("New")
                }
            }
        }

        // 3. One-Tap Starter Presets Pack if list is empty or small
        if (schedules.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Start with Proven Student Routines",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "Load Morning Deep Study, Evening Homework Shield, and Bedtime Digital Sunset in one tap — zero limits, 100% free.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                        )
                        Button(
                            onClick = onLoadStarterSchedules,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("load_starter_schedules_button")
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Load 3 Free Routine Presets")
                        }
                    }
                }
            }
            item {
                EmptyStateBanner(
                    icon = Icons.Default.Schedule,
                    title = "No custom focus schedules yet",
                    subtitle = "Create unlimited automated schedules to guard your peak study hours."
                )
            }
        } else {
            items(schedules, key = { it.id }) { schedule ->
                val isActiveNow = remember(schedule) { isScheduleActiveNow(schedule) }
                val typeIcon = when (schedule.scheduleType) {
                    "BEDTIME_SHIELD" -> Icons.Default.Bedtime
                    "EXAM_LOCKDOWN" -> Icons.Default.Lock
                    "SHORTS_DETOX" -> Icons.Default.Block
                    else -> Icons.Default.Shield
                }
                val typeLabel = when (schedule.scheduleType) {
                    "BEDTIME_SHIELD" -> "Bedtime Shield"
                    "EXAM_LOCKDOWN" -> "Exam Lockdown"
                    "SHORTS_DETOX" -> "Shorts Detox"
                    else -> "Study Block"
                }

                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = typeIcon,
                                contentDescription = typeLabel,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = schedule.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    if (isActiveNow) {
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = SuccessEmerald.copy(alpha = 0.16f)
                                        ) {
                                            Text(
                                                text = "ACTIVE NOW",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = SuccessEmerald,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = "${schedule.startTime} – ${schedule.endTime} • ${formatDaysMask(schedule.daysMask)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = schedule.enabled,
                                onCheckedChange = { onToggleScheduleEnabled(schedule.id, it) }
                            )
                            IconButton(onClick = { onDeleteSchedule(schedule.id) }) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Delete schedule",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Text(
                                        text = typeLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                                FilterChip(
                                    selected = schedule.strictMode,
                                    onClick = { onToggleScheduleStrict(schedule.id, !schedule.strictMode) },
                                    label = { Text(if (schedule.strictMode) "Strict Lock" else "Standard") },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.Lock,
                                            contentDescription = null,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                )
                            }
                            FilledTonalButton(
                                onClick = { onLaunchScheduledSession(schedule) },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Start Now", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateFocusScheduleDialog(
            onDismiss = { showCreateDialog = false },
            onSave = { title, type, start, end, days, cats, strict ->
                onAddSchedule(title, type, start, end, days, cats, strict)
                showCreateDialog = false
            }
        )
    }

    if (showMindfulPreview) {
        MindfulBreathingPauseDialog(
            durationSeconds = mindfulPauseSeconds,
            contextLabel = "Reels / Shorts / Social Feed",
            onReturnToStudy = { showMindfulPreview = false },
            onDismiss = { showMindfulPreview = false }
        )
    }
}

@Composable
private fun CreateFocusScheduleDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, String, Boolean) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var scheduleType by remember { mutableStateOf("STUDY_BLOCK") }
    var startTime by remember { mutableStateOf("06:00") }
    var endTime by remember { mutableStateOf("08:00") }
    var selectedDays by remember { mutableStateOf(setOf(1, 2, 3, 4, 5, 6)) }
    var strictMode by remember { mutableStateOf(true) }

    val dayLabels = listOf(1 to "M", 2 to "T", 3 to "W", 4 to "T", 5 to "F", 6 to "S", 7 to "S")
    val types = listOf(
        "STUDY_BLOCK" to "Study Block",
        "EXAM_LOCKDOWN" to "Exam Lockdown",
        "BEDTIME_SHIELD" to "Bedtime Shield",
        "SHORTS_DETOX" to "Shorts Detox"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Automated Schedule") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Schedule Name (e.g., Physics Deep Block)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(types) { (key, label) ->
                        FilterChip(
                            selected = scheduleType == key,
                            onClick = { scheduleType = key },
                            label = { Text(label) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = startTime,
                        onValueChange = { startTime = it.take(5) },
                        label = { Text("Start (HH:mm)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = endTime,
                        onValueChange = { endTime = it.take(5) },
                        label = { Text("End (HH:mm)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Text("Repeat Days", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(dayLabels) { (dayNum, label) ->
                        FilterChip(
                            selected = dayNum in selectedDays,
                            onClick = {
                                selectedDays = if (dayNum in selectedDays && selectedDays.size > 1) {
                                    selectedDays - dayNum
                                } else {
                                    selectedDays + dayNum
                                }
                            },
                            label = { Text(label) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Strict Mode (No Early Exit)", style = MaterialTheme.typography.titleSmall)
                    Switch(checked = strictMode, onCheckedChange = { strictMode = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val daysMask = selectedDays.sorted().joinToString(",")
                    onSave(title, scheduleType, startTime, endTime, daysMask, "SOCIAL,VIDEO,GAMING", strictMode)
                },
                enabled = title.isNotBlank()
            ) { Text("Save Schedule") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

private fun formatDaysMask(mask: String): String {
    val nums = mask.split(",").mapNotNull { it.trim().toIntOrNull() }.sorted()
    if (nums.size == 7) return "Daily"
    if (nums == listOf(1, 2, 3, 4, 5)) return "Mon–Fri"
    if (nums == listOf(1, 2, 3, 4, 5, 6)) return "Mon–Sat"
    val names = mapOf(1 to "Mon", 2 to "Tue", 3 to "Wed", 4 to "Thu", 5 to "Fri", 6 to "Sat", 7 to "Sun")
    return nums.mapNotNull { names[it] }.joinToString(", ")
}

private fun isScheduleActiveNow(schedule: FocusSchedule): Boolean {
    if (!schedule.enabled) return false
    val cal = Calendar.getInstance()
    val calDay = cal.get(Calendar.DAY_OF_WEEK) // Sun=1, Mon=2 .. Sat=7
    val isoDay = if (calDay == Calendar.SUNDAY) 7 else calDay - 1
    val days = schedule.daysMask.split(",").mapNotNull { it.trim().toIntOrNull() }
    if (isoDay !in days) return false

    val startMin = parseHhMm(schedule.startTime) ?: return false
    val endMin = parseHhMm(schedule.endTime) ?: return false
    val nowMin = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
    return if (startMin <= endMin) {
        nowMin in startMin..endMin
    } else {
        // Overnight schedule (e.g., 22:30 to 06:30)
        nowMin >= startMin || nowMin <= endMin
    }
}

private fun parseHhMm(raw: String): Int? {
    val parts = raw.trim().split(":")
    if (parts.size != 2) return null
    val h = parts[0].toIntOrNull() ?: return null
    val m = parts[1].toIntOrNull() ?: return null
    if (h !in 0..23 || m !in 0..59) return null
    return h * 60 + m
}
