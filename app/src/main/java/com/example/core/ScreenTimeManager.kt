package com.example.core

import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Process
import android.provider.Settings
import java.util.Calendar
import java.util.concurrent.TimeUnit

data class AppUsageStat(
    val packageName: String,
    val appName: String,
    val minutesToday: Int,
    val lastTimeUsedMillis: Long
)

data class DailyScreenTimePoint(
    val dayLabel: String,
    val totalMinutes: Int
)

data class ScreenTimeReport(
    val permissionGranted: Boolean = false,
    val totalTodayMinutes: Int = 0,
    val totalWeekMinutes: Int = 0,
    val topAppsToday: List<AppUsageStat> = emptyList(),
    val weeklyBreakdown: List<DailyScreenTimePoint> = emptyList()
)

object ScreenTimeManager {

    fun hasUsageAccessPermission(context: Context): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun openUsageAccessSettings(context: Context) {
        val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            val fallback = Intent(Settings.ACTION_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(fallback)
        }
    }

    fun loadReport(context: Context): ScreenTimeReport {
        if (!hasUsageAccessPermission(context)) {
            return ScreenTimeReport(permissionGranted = false)
        }
        val usageStatsManager = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
            ?: return ScreenTimeReport(permissionGranted = false)

        val now = System.currentTimeMillis()
        val startOfToday = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val todayStats = try {
            usageStatsManager.queryUsageStats(
                UsageStatsManager.INTERVAL_DAILY,
                startOfToday,
                now
            ).orEmpty()
        } catch (_: SecurityException) {
            return ScreenTimeReport(permissionGranted = false)
        }

        val aggregatedToday = mutableMapOf<String, Pair<Long, Long>>()
        for (stat in todayStats) {
            val fgMs = stat.totalTimeInForeground
            if (fgMs <= 0L) continue
            val existing = aggregatedToday[stat.packageName]
            val combinedMs = (existing?.first ?: 0L) + fgMs
            val latestUse = maxOf(existing?.second ?: 0L, stat.lastTimeUsed)
            aggregatedToday[stat.packageName] = combinedMs to latestUse
        }

        val pm = context.packageManager
        val topApps = aggregatedToday.entries
            .mapNotNull { (pkg, pair) ->
                val minutes = TimeUnit.MILLISECONDS.toMinutes(pair.first).toInt()
                if (minutes <= 0) return@mapNotNull null
                val label = resolveAppLabel(pm, pkg)
                AppUsageStat(
                    packageName = pkg,
                    appName = label,
                    minutesToday = minutes,
                    lastTimeUsedMillis = pair.second
                )
            }
            .sortedByDescending { it.minutesToday }
            .take(10)

        val totalTodayMinutes = topApps.sumOf { it.minutesToday }

        // 7-day breakdown
        val dayLabels = arrayOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
        val weeklyPoints = mutableListOf<DailyScreenTimePoint>()
        var totalWeekMinutes = 0

        for (daysBack in 6 downTo 0) {
            val dayStartCal = Calendar.getInstance().apply {
                add(Calendar.DAY_OF_YEAR, -daysBack)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val dayStart = dayStartCal.timeInMillis
            val dayEnd = if (daysBack == 0) now else dayStart + TimeUnit.DAYS.toMillis(1) - 1
            val stats = try {
                usageStatsManager.queryUsageStats(
                    UsageStatsManager.INTERVAL_DAILY,
                    dayStart,
                    dayEnd
                ).orEmpty()
            } catch (_: Exception) {
                emptyList()
            }
            val dayMinutes = TimeUnit.MILLISECONDS.toMinutes(
                stats.sumOf { it.totalTimeInForeground }
            ).toInt()
            totalWeekMinutes += dayMinutes
            val label = dayLabels[dayStartCal.get(Calendar.DAY_OF_WEEK) - 1]
            weeklyPoints.add(DailyScreenTimePoint(dayLabel = label, totalMinutes = dayMinutes))
        }

        return ScreenTimeReport(
            permissionGranted = true,
            totalTodayMinutes = totalTodayMinutes,
            totalWeekMinutes = totalWeekMinutes,
            topAppsToday = topApps,
            weeklyBreakdown = weeklyPoints
        )
    }

    private fun resolveAppLabel(pm: PackageManager, packageName: String): String {
        return try {
            val appInfo = pm.getApplicationInfo(packageName, 0)
            pm.getApplicationLabel(appInfo).toString()
        } catch (_: Exception) {
            packageName.substringAfterLast('.').replaceFirstChar { it.uppercase() }
        }
    }
}
