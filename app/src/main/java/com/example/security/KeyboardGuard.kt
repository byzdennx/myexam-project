package com.example.security

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.view.KeyEvent
import android.view.WindowManager
import android.view.inputmethod.InputMethodManager
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat

object KeyboardGuard {

    fun allowSoftKeyboard(activity: Activity) {
        activity.window.setSoftInputMode(
            WindowManager.LayoutParams.SOFT_INPUT_STATE_UNSPECIFIED or
                WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
        )
    }

    fun lockSoftKeyboard(activity: Activity) {
        activity.window.setSoftInputMode(
            WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN
        )
        hideKeyboardNow(activity)
        clearClipboard(activity)
    }

    fun hideKeyboardNow(activity: Activity) {
        val decorView = activity.window.decorView
        val imm = activity.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        val focusedToken = activity.currentFocus?.windowToken ?: decorView.windowToken
        imm?.hideSoftInputFromWindow(focusedToken, 0)
        WindowCompat.getInsetsController(activity.window, decorView)
            .hide(WindowInsetsCompat.Type.ime())
    }

    fun clearClipboard(context: Context) {
        try {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                clipboard?.clearPrimaryClip()
            } else {
                clipboard?.setPrimaryClip(ClipData.newPlainText("", ""))
            }
        } catch (_: Exception) {
        }
    }

    fun shouldBlockExternalKeyEvent(event: KeyEvent): Boolean {
        val code = event.keyCode
        if (event.isCtrlPressed && (code == KeyEvent.KEYCODE_V || code == KeyEvent.KEYCODE_C || code == KeyEvent.KEYCODE_X || code == KeyEvent.KEYCODE_A)) {
            return true
        }
        return code == KeyEvent.KEYCODE_PASTE ||
            code == KeyEvent.KEYCODE_COPY ||
            code == KeyEvent.KEYCODE_CUT ||
            code == KeyEvent.KEYCODE_APP_SWITCH ||
            code == KeyEvent.KEYCODE_ASSIST ||
            code == KeyEvent.KEYCODE_VOICE_ASSIST
    }
}
