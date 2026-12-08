package com.example.security

import android.app.Activity
import android.os.Build
import android.view.MotionEvent

object AntiFloatGuard {

    fun isMultiWindowOrPipActive(activity: Activity): Boolean {
        return activity.isInMultiWindowMode || activity.isInPictureInPictureMode
    }

    fun isTouchObscured(event: MotionEvent): Boolean {
        val fullyObscured = (event.flags and MotionEvent.FLAG_WINDOW_IS_OBSCURED) != 0
        val partiallyObscured = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            (event.flags and MotionEvent.FLAG_WINDOW_IS_PARTIALLY_OBSCURED) != 0
        } else {
            false
        }
        return fullyObscured || partiallyObscured
    }
}
