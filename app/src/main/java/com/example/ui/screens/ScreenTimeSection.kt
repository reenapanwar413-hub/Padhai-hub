package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.ScreenTimeManager
import com.example.core.ScreenTimeReport
import com.example.data.AppUsageGoal
import com.example.data.FocusSession
import com.example.data.StudentProfile
import com.example.data.StudyRepository
import com.example.ui.components.BarChartPoint
import com.example.ui.components.CircularGoalRing
import com.example.ui.components.EmptyStateBanner
import com.example.ui.components.MetricStatCard
import com.example.ui.components.WeeklyBarChart
import com.example.ui.components.formatHoursMinutes
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.WarningAmber

@Composable
fun ScreenTimeSection(
    profile: StudentProfile?,
    sessions: List<FocusSession>,
    report: ScreenTimeReport,
    appGoals: List<AppUsageGoal>,
    onRefresh: () -> Unit,
    onAddGoal: (appName: String, packageName: String, limitMins: Int, category: String) -> Unit,
    onToggleGoalAlert: (String, Boolean) -> Unit,
    onDeleteGoal: (String) -> Unit
) {
    val context = LocalContext.current
    var showAddDialog by remember { mutableStateOf(false) }
    var prefillAppName by remember { mutableStateOf("") }
    var prefillPkgName by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        onRefresh()
    }

    val usageByPackage = remember(report.topAppsToday) {
        report.topAppsToday.associateBy { it.packageName }
    }
    val usageByName = remember(report.topAppsToday) {
        report.topAppsToday.associateBy { it.appName.lowercase() }
    }

    val exceededAlerts = remember(appGoals, usageByPackage, usageByName) {
        appGoals.filter { goal ->
            val used = usageByPackage[goal.packageName]?.minutesToday
                ?: usageByName[goal.appName.lowercase()]?.minutesToday
                ?: 0
            goal.distractionAlertEnabled && used > goal.dailyLimitMinutes
        }
    }

    val todayKey = remember { StudyRepository.todayDateKey() }
    val todayFocusMinutes = remember(sessions, todayKey) {
        sessions.filter { it.dateKey == todayKey }.sumOf { it.durationMinutes }
    }
    val dailyGoal = (profile?.dailyGoalMinutes ?: 120).coerceAtLeast(15)
    val streakDays = profile?.currentStreakDays ?: 0
    val focusScore = remember(todayFocusMinutes, dailyGoal, streakDays, exceededAlerts.size, report.totalTodayMinutes) {
        val goalPoints = ((todayFocusMinutes.toFloat() / dailyGoal) * 65f).coerceIn(0f, 65f)
        val streakPoints = (streakDays * 5f).coerceIn(0f, 20f)
        val disciplinePoints = (15f - exceededAlerts.size * 5f).coerceIn(0f, 15f)
        (goalPoints + streakPoints + disciplinePoints).toInt().coerceIn(0, 100)
    }
    val scoreTier = when {
        focusScore >= 80 -> "Elite Deep Focus"
        focusScore >= 55 -> "Steady Momentum"
        focusScore >= 25 -> "Warming Up"
        else -> "Start a Focus Session"
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Free Pro Focus Score & Digital Wellbeing Analytics Card
        item {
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
                    CircularGoalRing(
                        progress = focusScore / 100f,
                        centerLabel = "$focusScore",
                        centerSubLabel = "Score",
                        size = 86.dp,
                        strokeWidth = 9.dp
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Daily Focus Score",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = "PRO INSIGHTS",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = scoreTier,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Studied ${formatHoursMinutes(todayFocusMinutes)} today • ${streakDays}d streak • ${exceededAlerts.size} limit alerts",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Permission banner when Android Usage Access is not yet granted
        if (!report.permissionGranted) {
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.PhoneAndroid,
                                contentDescription = "Usage access",
                                tint = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Enable Real Screen Time Tracking",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Grant Android Usage Access so Padhai Hub can read daily & weekly app screen time and warn you when distracting apps cross your limits.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.88f)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { ScreenTimeManager.openUsageAccessSettings(context) },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.testTag("grant_usage_access_button")
                            ) {
                                Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Open Usage Access")
                            }
                            FilledTonalButton(
                                onClick = onRefresh,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.testTag("refresh_screen_time_button")
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Refresh")
                            }
                        }
                    }
                }
            }
        } else {
            // Daily & Weekly Screen Time Summary
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MetricStatCard(
                        title = "Today's Screen Time",
                        value = formatHoursMinutes(report.totalTodayMinutes),
                        subtitle = "${report.topAppsToday.size} active apps",
                        icon = Icons.Default.PhoneAndroid,
                        accentColor = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.weight(1f)
                    )
                    MetricStatCard(
                        title = "7-Day Screen Time",
                        value = formatHoursMinutes(report.totalWeekMinutes),
                        subtitle = "Avg ${formatHoursMinutes(report.totalWeekMinutes / 7)}/day",
                        icon = Icons.Default.NotificationsActive,
                        accentColor = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Active Distraction Alerts Banner
            if (exceededAlerts.isNotEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = "Distraction alert",
                                tint = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Distraction Alert Triggered",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                                Text(
                                    text = "Exceeded daily limit on: ${exceededAlerts.joinToString { it.appName }}. Switch to a 25-min Pomodoro!",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                    }
                }
            }

            // Weekly Screen Time Bar Chart
            if (report.weeklyBreakdown.isNotEmpty()) {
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
                                Text(
                                    text = "Weekly Usage Report",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                IconButton(onClick = onRefresh) {
                                    Icon(Icons.Default.Refresh, contentDescription = "Refresh usage stats")
                                }
                            }
                            WeeklyBarChart(
                                points = report.weeklyBreakdown.mapIndexed { idx, pt ->
                                    BarChartPoint(
                                        label = pt.dayLabel,
                                        valueMinutes = pt.totalMinutes,
                                        highlight = idx == report.weeklyBreakdown.lastIndex
                                    )
                                },
                                barColor = MaterialTheme.colorScheme.secondary,
                                highlightColor = MaterialTheme.colorScheme.tertiary
                            )
                        }
                    }
                }
            }

            // Top Apps Today
            if (report.topAppsToday.isNotEmpty()) {
                item {
                    Text(
                        text = "App Usage Insights (Today)",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                items(report.topAppsToday.take(6), key = { it.packageName }) { app ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = app.appName.take(1).uppercase(),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = app.appName,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${formatHoursMinutes(app.minutesToday)} used today",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(
                                onClick = {
                                    prefillAppName = app.appName
                                    prefillPkgName = app.packageName
                                    showAddDialog = true
                                }
                            ) {
                                Text("Set Limit")
                            }
                        }
                    }
                }
            }
        }

        // Custom App Usage Goals Section (Always available & cloud-synced!)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Custom App Limits & Alerts",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                FilledTonalButton(
                    onClick = {
                        prefillAppName = ""
                        prefillPkgName = ""
                        showAddDialog = true
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("add_app_limit_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add Goal")
                }
            }
        }

        if (appGoals.isEmpty()) {
            item {
                EmptyStateBanner(
                    icon = Icons.Default.NotificationsActive,
                    title = "No app limits configured yet",
                    subtitle = "Add daily limits for Instagram, YouTube, or games to get distraction alerts."
                )
            }
        } else {
            items(appGoals, key = { it.id }) { goal ->
                val usedMinutes = usageByPackage[goal.packageName]?.minutesToday
                    ?: usageByName[goal.appName.lowercase()]?.minutesToday
                    ?: 0
                val ratio = (usedMinutes.toFloat() / goal.dailyLimitMinutes.coerceAtLeast(1)).coerceIn(0f, 1f)
                val exceeded = usedMinutes > goal.dailyLimitMinutes

                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = goal.appName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = if (exceeded) ErrorCrimson.copy(alpha = 0.14f)
                                        else MaterialTheme.colorScheme.surfaceVariant
                                    ) {
                                        Text(
                                            text = if (exceeded) "Limit Exceeded" else goal.category,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (exceeded) ErrorCrimson else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = if (report.permissionGranted) {
                                        "${formatHoursMinutes(usedMinutes)} / ${formatHoursMinutes(goal.dailyLimitMinutes)} daily limit"
                                    } else {
                                        "Daily Limit: ${formatHoursMinutes(goal.dailyLimitMinutes)}"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = goal.distractionAlertEnabled,
                                onCheckedChange = { onToggleGoalAlert(goal.id, it) }
                            )
                            IconButton(onClick = { onDeleteGoal(goal.id) }) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Delete app limit",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (report.permissionGranted) {
                            Spacer(modifier = Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { ratio },
                                color = when {
                                    exceeded -> ErrorCrimson
                                    ratio > 0.75f -> WarningAmber
                                    else -> MaterialTheme.colorScheme.primary
                                },
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(50))
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddAppGoalDialog(
            initialAppName = prefillAppName,
            initialPackageName = prefillPkgName,
            onDismiss = { showAddDialog = false },
            onSave = { name, pkg, limit, category ->
                onAddGoal(name, pkg, limit, category)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun AddAppGoalDialog(
    initialAppName: String,
    initialPackageName: String,
    onDismiss: () -> Unit,
    onSave: (String, String, Int, String) -> Unit
) {
    var appName by remember { mutableStateOf(initialAppName) }
    var packageName by remember { mutableStateOf(initialPackageName) }
    var limitMinutes by remember { mutableFloatStateOf(30f) }
    var category by remember { mutableStateOf("SOCIAL") }
    val categories = listOf("SOCIAL", "VIDEO", "GAMING", "STUDY", "OTHER")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add App Usage Limit") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = appName,
                    onValueChange = { appName = it },
                    label = { Text("App Name (e.g., Instagram, YouTube)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "Daily Limit: ${limitMinutes.toInt()} minutes",
                    style = MaterialTheme.typography.titleSmall
                )
                Slider(
                    value = limitMinutes,
                    onValueChange = { limitMinutes = it },
                    valueRange = 10f..180f,
                    steps = 16
                )
                Text(text = "Category", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    categories.take(3).forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.lowercase().replaceFirstChar { it.uppercase() }) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    categories.drop(3).forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.lowercase().replaceFirstChar { it.uppercase() }) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (appName.isNotBlank()) {
                        onSave(appName.trim(), packageName.trim(), limitMinutes.toInt(), category)
                    }
                },
                enabled = appName.isNotBlank()
            ) {
                Text("Save Limit")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
