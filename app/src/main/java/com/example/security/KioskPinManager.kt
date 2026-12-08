package com.example.security

import android.app.Activity
import android.app.ActivityManager
import android.content.Context

class KioskPinManager {

    private var pinningRequested = false
    private var observedActivePinning = false

    fun isPinned(context: Context): Boolean {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            ?: return false
        return am.lockTaskModeState != ActivityManager.LOCK_TASK_MODE_NONE
    }

    fun startPinning(activity: Activity) {
        pinningRequested = true
        if (isPinned(activity)) {
            observedActivePinning = true
            return
        }
        try {
            activity.startLockTask()
            if (isPinned(activity)) {
                observedActivePinning = true
            }
        } catch (_: Exception) {
        }
    }

    fun stopPinning(activity: Activity) {
        pinningRequested = false
        observedActivePinning = false
        if (isPinned(activity)) {
            try {
                activity.stopLockTask()
            } catch (_: Exception) {
            }
        }
    }

    fun refreshPinningObservation(context: Context) {
        if (pinningRequested && isPinned(context)) {
            observedActivePinning = true
        }
    }

    fun checkUnpinnedViolation(activity: Activity, inExamRoom: Boolean): Boolean {
        if (!pinningRequested) return false
        val currentlyPinned = isPinned(activity)
        if (currentlyPinned) {
            observedActivePinning = true
            return false
        }
        return if (inExamRoom && observedActivePinning) {
            observedActivePinning = false
            true
        } else {
            false
        }
    }
}
