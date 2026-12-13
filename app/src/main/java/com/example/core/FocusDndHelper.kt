package com.example.core

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.util.Log

/**
 * Manages Android Do-Not-Disturb (Interruption Filter) for Strict Focus Mode sessions.
 * Uses Android's standard Notification Policy Access settings (100% Play Policy compliant).
 */
object FocusDndHelper {
    private const val TAG = "FocusDndHelper"
    private var previousFilter: Int? = null

    fun hasDndAccess(context: Context): Boolean {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return false
        return nm.isNotificationPolicyAccessGranted
    }

    fun openDndAccessSettings(context: Context) {
        val intent = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).apply {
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

    fun enableFocusDnd(context: Context): Boolean {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return false
        if (!nm.isNotificationPolicyAccessGranted) return false
        return try {
            if (previousFilter == null) {
                previousFilter = nm.currentInterruptionFilter
            }
            nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY)
            true
        } catch (e: Exception) {
            Log.w(TAG, "Unable to enable Focus DND: ${e.message}")
            false
        }
    }

    fun restoreDnd(context: Context) {
        val prev = previousFilter ?: return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return
        if (!nm.isNotificationPolicyAccessGranted) {
            previousFilter = null
            return
        }
        try {
            nm.setInterruptionFilter(prev)
        } catch (e: Exception) {
            Log.w(TAG, "Unable to restore DND filter: ${e.message}")
        } finally {
            previousFilter = null
        }
    }
}
