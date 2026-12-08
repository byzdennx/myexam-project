package com.example.security

import android.app.Activity
import android.os.Build
import android.view.WindowManager

class ScreenCaptureGuard {

    private var captureCallback: Any? = null

    fun enable(activity: Activity, onScreenCaptureDetected: () -> Unit) {
        activity.window.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE
        )
        registerCallbackIfSupported(activity, onScreenCaptureDetected)
    }

    fun disable(activity: Activity) {
        activity.window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        unregisterCallbackIfSupported(activity)
    }

    private fun registerCallbackIfSupported(
        activity: Activity,
        onScreenCaptureDetected: () -> Unit
    ) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return
        if (captureCallback != null) return
        try {
            val callback = Activity.ScreenCaptureCallback {
                onScreenCaptureDetected()
            }
            activity.registerScreenCaptureCallback(activity.mainExecutor, callback)
            captureCallback = callback
        } catch (_: Exception) {
        }
    }

    private fun unregisterCallbackIfSupported(activity: Activity) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return
        val callback = captureCallback as? Activity.ScreenCaptureCallback ?: return
        try {
            activity.unregisterScreenCaptureCallback(callback)
        } catch (_: Exception) {
        } finally {
            captureCallback = null
        }
    }
}
