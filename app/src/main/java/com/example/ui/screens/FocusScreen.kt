package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Coffee
import androidx.compose.material.icons.filled.DoNotDisturbOn
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.FocusAudioState
import com.example.core.FocusDndHelper
import com.example.core.FocusSoundscape
import com.example.core.ScreenTimeReport
import com.example.data.AppUsageGoal
import com.example.data.CurriculumCatalog
import com.example.data.FocusSchedule
import com.example.data.FocusSession
import com.example.data.StudentProfile
import com.example.data.StudyRepository
import com.example.ui.components.EmptyStateBanner
import com.example.ui.components.formatHoursMinutes
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.viewmodel.FocusTimerState
import com.example.viewmodel.PomodoroPreset
import com.example.viewmodel.TimerPhase

@Composable
fun FocusScreen(
    initialTab: Int = 0,
    profile: StudentProfile?,
    timerState: FocusTimerState,
    audioState: FocusAudioState,
    sessions: List<FocusSession>,
    screenTimeReport: ScreenTimeReport,
    appGoals: List<AppUsageGoal>,
    focusSchedules: List<FocusSchedule>,
    breakRemindersEnabled: Boolean,
    autoDndEnabled: Boolean,
    mindfulPauseSeconds: Int,
    shortsDetoxEnabled: Boolean,
    onSelectPreset: (PomodoroPreset) -> Unit,
    onUpdateCustomDurations: (Int, Int) -> Unit,
    onSelectSubject: (String) -> Unit,
    onToggleStrictMode: (Boolean) -> Unit,
    onStartOrPause: () -> Unit,
    onReset: () -> Unit,
    onCompleteEarly: () -> Unit,
    onEmergencyExitStrict: () -> Unit,
    onSwitchPhase: (TimerPhase) -> Unit,
    onToggleDistractionFree: (Boolean) -> Unit,
    onToggleBreakReminders: (Boolean) -> Unit,
    onToggleAutoDnd: (Boolean) -> Unit,
    onToggleShortsDetox: (Boolean) -> Unit,
    onSetMindfulPauseSeconds: (Int) -> Unit,
    onSelectSoundscape: (FocusSoundscape) -> Unit,
    onToggleAudioPlayPause: () -> Unit,
    onSetAudioVolume: (Float) -> Unit,
    onRefreshScreenTime: () -> Unit,
    onAddAppGoal: (String, String, Int, String) -> Unit,
    onToggleAppGoalAlert: (String, Boolean) -> Unit,
    onDeleteAppGoal: (String) -> Unit,
    onLoadStarterSchedules: () -> Unit,
    onAddSchedule: (String, String, String, String, String, String, Boolean) -> Unit,
    onToggleScheduleEnabled: (String, Boolean) -> Unit,
    onToggleScheduleStrict: (String, Boolean) -> Unit,
    onDeleteSchedule: (String) -> Unit,
    onLaunchScheduledSession: (FocusSchedule) -> Unit
) {
    var selectedSubTab by rememberSaveable(initialTab) { mutableIntStateOf(initialTab) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted -> onToggleBreakReminders(granted) }
    )

    if (timerState.distractionFreeActive) {
        StrictFocusOverlay(
            timerState = timerState,
            audioState = audioState,
            mindfulPauseSeconds = mindfulPauseSeconds,
            onStartOrPause = onStartOrPause,
            onCompleteEarly = onCompleteEarly,
            onEmergencyExitStrict = onEmergencyExitStrict,
            onExitNormal = { onToggleDistractionFree(false) },
            onSelectSoundscape = onSelectSoundscape
        )
        return
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // 3-way Sub-tab Bar: Timer, Schedules, Screen Time
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("Timer", "Schedules", "Screen Time").forEachIndexed { idx, title ->
                val active = selectedSubTab == idx
                val tag = when (idx) {
                    0 -> "focus_tab_timer"
                    1 -> "focus_tab_schedules"
                    else -> "focus_tab_screen_time"
                }
                Surface(
                    onClick = { selectedSubTab = idx },
                    shape = RoundedCornerShape(14.dp),
                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag(tag)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        when (selectedSubTab) {
            0 -> PomodoroTimerBody(
                timerState = timerState,
                audioState = audioState,
                sessions = sessions,
                breakRemindersEnabled = breakRemindersEnabled,
                autoDndEnabled = autoDndEnabled,
                onSelectPreset = onSelectPreset,
                onUpdateCustomDurations = onUpdateCustomDurations,
                onSelectSubject = onSelectSubject,
                onToggleStrictMode = onToggleStrictMode,
                onStartOrPause = onStartOrPause,
                onReset = onReset,
                onCompleteEarly = onCompleteEarly,
                onSwitchPhase = onSwitchPhase,
                onEnterDistractionFree = { onToggleDistractionFree(true) },
                onToggleBreakReminders = { enabled ->
                    if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        onToggleBreakReminders(enabled)
                    }
                },
                onToggleAutoDnd = onToggleAutoDnd,
                onSelectSoundscape = onSelectSoundscape,
                onToggleAudioPlayPause = onToggleAudioPlayPause,
                onSetAudioVolume = onSetAudioVolume
            )

            1 -> FocusSchedulesSection(
                schedules = focusSchedules,
                shortsDetoxEnabled = shortsDetoxEnabled,
                mindfulPauseSeconds = mindfulPauseSeconds,
                onToggleShortsDetox = onToggleShortsDetox,
                onSetMindfulPauseSeconds = onSetMindfulPauseSeconds,
                onLoadStarterSchedules = onLoadStarterSchedules,
                onAddSchedule = onAddSchedule,
                onToggleScheduleEnabled = onToggleScheduleEnabled,
                onToggleScheduleStrict = onToggleScheduleStrict,
                onDeleteSchedule = onDeleteSchedule,
                onLaunchScheduledSession = onLaunchScheduledSession
            )

            else -> ScreenTimeSection(
                profile = profile,
                sessions = sessions,
                report = screenTimeReport,
                appGoals = appGoals,
                onRefresh = onRefreshScreenTime,
                onAddGoal = onAddAppGoal,
                onToggleGoalAlert = onToggleAppGoalAlert,
                onDeleteGoal = onDeleteAppGoal
            )
        }
    }
}

@Composable
private fun PomodoroTimerBody(
    timerState: FocusTimerState,
    audioState: FocusAudioState,
    sessions: List<FocusSession>,
    breakRemindersEnabled: Boolean,
    autoDndEnabled: Boolean,
    onSelectPreset: (PomodoroPreset) -> Unit,
    onUpdateCustomDurations: (Int, Int) -> Unit,
    onSelectSubject: (String) -> Unit,
    onToggleStrictMode: (Boolean) -> Unit,
    onStartOrPause: () -> Unit,
    onReset: () -> Unit,
    onCompleteEarly: () -> Unit,
    onSwitchPhase: (TimerPhase) -> Unit,
    onEnterDistractionFree: () -> Unit,
    onToggleBreakReminders: (Boolean) -> Unit,
    onToggleAutoDnd: (Boolean) -> Unit,
    onSelectSoundscape: (FocusSoundscape) -> Unit,
    onToggleAudioPlayPause: () -> Unit,
    onSetAudioVolume: (Float) -> Unit
) {
    val context = LocalContext.current
    val todayKey = remember { StudyRepository.todayDateKey() }
    val todaySessions = remember(sessions, todayKey) { sessions.filter { it.dateKey == todayKey } }
    val todayMins = remember(todaySessions) { todaySessions.sumOf { it.durationMinutes } }
    val hasDndPermission = remember(autoDndEnabled) { FocusDndHelper.hasDndAccess(context) }

    val progress = if (timerState.preset.isStopwatch) {
        ((timerState.elapsedStopwatchSeconds % 3600).toFloat() / 3600f).coerceIn(0f, 1f)
    } else if (timerState.totalSeconds > 0) {
        (timerState.totalSeconds - timerState.remainingSeconds).toFloat() / timerState.totalSeconds.toFloat()
    } else 0f

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Extended Preset Chips: 25/5, 50/10, 90/20 Ultradian, Flow ∞ Stopwatch, Custom
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(PomodoroPreset.entries) { preset ->
                    FilterChip(
                        selected = timerState.preset == preset,
                        onClick = { onSelectPreset(preset) },
                        enabled = !timerState.running,
                        label = { Text(preset.label) },
                        modifier = Modifier.testTag("preset_${preset.modeKey.lowercase()}")
                    )
                }
            }
        }

        // Custom Duration Sliders when Custom is selected
        if (timerState.preset == PomodoroPreset.CUSTOM && !timerState.running) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "Custom Focus: ${timerState.customFocusMinutes} min  •  Break: ${timerState.customBreakMinutes} min",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Slider(
                            value = timerState.customFocusMinutes.toFloat(),
                            onValueChange = { onUpdateCustomDurations(it.toInt(), timerState.customBreakMinutes) },
                            valueRange = 5f..180f
                        )
                        Slider(
                            value = timerState.customBreakMinutes.toFloat(),
                            onValueChange = { onUpdateCustomDurations(timerState.customFocusMinutes, it.toInt()) },
                            valueRange = 1f..45f
                        )
                    }
                }
            }
        }

        // Subject Picker
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(CurriculumCatalog.commonSubjects) { subject ->
                    FilterChip(
                        selected = timerState.selectedSubject == subject,
                        onClick = { onSelectSubject(subject) },
                        label = { Text(subject) }
                    )
                }
            }
        }

        // Main Pomodoro / Flow Dial Card
        item {
            Card(
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (!timerState.preset.isStopwatch) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = timerState.phase == TimerPhase.FOCUS,
                                onClick = { onSwitchPhase(TimerPhase.FOCUS) },
                                label = { Text("Focus Session") },
                                leadingIcon = { Icon(Icons.Default.Timer, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            )
                            FilterChip(
                                selected = timerState.phase == TimerPhase.BREAK,
                                onClick = { onSwitchPhase(TimerPhase.BREAK) },
                                label = { Text("Break") },
                                leadingIcon = { Icon(Icons.Default.Coffee, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            )
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "FLOW STOPWATCH • UNLIMITED DEEP WORK",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    val ringColor = if (timerState.phase == TimerPhase.FOCUS) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.secondary
                    }
                    val trackColor = MaterialTheme.colorScheme.surfaceVariant
                    val displaySeconds = if (timerState.preset.isStopwatch) {
                        timerState.elapsedStopwatchSeconds
                    } else {
                        timerState.remainingSeconds
                    }
                    val mins = displaySeconds / 60
                    val secs = displaySeconds % 60

                    Box(
                        modifier = Modifier.size(216.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.matchParentSize()) {
                            val stroke = 14.dp.toPx()
                            val inset = stroke / 2f
                            val arcSize = Size(size.width - stroke, size.height - stroke)
                            drawArc(
                                color = trackColor,
                                startAngle = -90f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(width = stroke, cap = StrokeCap.Round)
                            )
                            drawArc(
                                color = ringColor,
                                startAngle = -90f,
                                sweepAngle = 360f * progress.coerceIn(0f, 1f),
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(width = stroke, cap = StrokeCap.Round)
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = (if (timerState.preset.isStopwatch) "+" else "") + "%02d:%02d".format(mins, secs),
                                style = MaterialTheme.typography.displayLarge.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 44.sp
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (timerState.phase == TimerPhase.FOCUS) timerState.selectedSubject else "Recharge & Stretch",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onReset,
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .testTag("timer_reset_button")
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = "Reset timer")
                        }

                        Button(
                            onClick = onStartOrPause,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .height(54.dp)
                                .width(156.dp)
                                .testTag("timer_start_pause_button")
                        ) {
                            Icon(
                                imageVector = if (timerState.running) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = null
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (timerState.running) "Pause" else "Start",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }

                        IconButton(
                            onClick = onCompleteEarly,
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer)
                                .testTag("timer_complete_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Finish and log session",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    FilledTonalButton(
                        onClick = onEnterDistractionFree,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("distraction_free_mode_button")
                    ) {
                        Icon(
                            imageVector = if (timerState.strictModeEnabled) Icons.Default.Lock else Icons.Default.DoNotDisturbOn,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            if (timerState.strictModeEnabled) "Enter Strict Lock Study Overlay"
                            else "Enter Distraction-Free Study Mode"
                        )
                    }
                }
            }
        }

        // Strict Focus Lock & Auto-DND Controls (All Free Pro Features!)
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Strict Mode Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "Strict Focus Mode",
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Strict Mode (No Early Exit)", style = MaterialTheme.typography.titleSmall)
                                Spacer(modifier = Modifier.width(6.dp))
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = "FREE PRO",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = "Locks focus overlay, disables pause & requires mindful challenge to quit early",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = timerState.strictModeEnabled,
                            onCheckedChange = onToggleStrictMode,
                            modifier = Modifier.testTag("strict_mode_switch")
                        )
                    }

                    // Auto Do Not Disturb Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.NotificationsOff,
                            contentDescription = "Auto Do Not Disturb",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Auto Do-Not-Disturb during Focus", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = if (hasDndPermission) {
                                    "Mutes phone notifications while studying & restores after"
                                } else {
                                    "Grant DND access to silence distracting alerts automatically"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (hasDndPermission) {
                            Switch(
                                checked = autoDndEnabled,
                                onCheckedChange = onToggleAutoDnd,
                                modifier = Modifier.testTag("auto_dnd_switch")
                            )
                        } else {
                            TextButton(
                                onClick = { FocusDndHelper.openDndAccessSettings(context) },
                                modifier = Modifier.testTag("grant_dnd_access_button")
                            ) {
                                Text("Allow")
                            }
                        }
                    }

                    // Break Reminders Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.NotificationsActive,
                            contentDescription = "Break reminders",
                            tint = MaterialTheme.colorScheme.tertiary
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Break & Session Reminders", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "Today: ${formatHoursMinutes(todayMins)} across ${todaySessions.size} sessions",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = breakRemindersEnabled,
                            onCheckedChange = onToggleBreakReminders
                        )
                    }
                }
            }
        }

        // Science-Backed Focus Soundscapes Player (100% Offline & Free!)
        item {
            FocusSoundscapesCard(
                audioState = audioState,
                onSelectSoundscape = onSelectSoundscape,
                onTogglePlayPause = onToggleAudioPlayPause,
                onVolumeChange = onSetAudioVolume
            )
        }

        // Session History
        item {
            Text(
                text = "Study Session History",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        if (sessions.isEmpty()) {
            item {
                EmptyStateBanner(
                    icon = Icons.Default.History,
                    title = "No completed sessions yet",
                    subtitle = "Complete your first Pomodoro or Flow session to build your study streak!"
                )
            }
        } else {
            items(sessions.take(12), key = { it.id }) { session ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = session.subject,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${session.dateKey} • ${session.mode.replace('_', ' ')}" +
                                    if (session.distractionFree) " • Strict Focus" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "+${session.durationMinutes} min",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
