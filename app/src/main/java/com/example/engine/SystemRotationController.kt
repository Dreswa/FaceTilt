package com.example.engine

import android.content.Context
import android.hardware.display.DisplayManager
import android.provider.Settings
import android.view.Display
import android.view.Surface
import com.example.model.ScreenOrientationTarget

object SystemRotationController {

    private const val PREF_NAME = "system_rotation_backup"
    private const val KEY_SAVED_AUTO_ROTATE = "saved_auto_rotate"
    private const val KEY_HAS_BACKUP = "has_backup"

    fun canWriteSettings(context: Context): Boolean {
        return Settings.System.canWrite(context)
    }

    fun getCurrentDisplayRotation(context: Context): ScreenOrientationTarget {
        val displayManager = context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
        val display = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)
        val rotation = display?.rotation ?: Surface.ROTATION_0
        return ScreenOrientationTarget.fromSurfaceRotation(rotation)
    }

    fun backupAutoRotateIfNeeded(context: Context) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        if (!prefs.getBoolean(KEY_HAS_BACKUP, false)) {
            val currentAuto = runCatching {
                Settings.System.getInt(
                    context.contentResolver,
                    Settings.System.ACCELEROMETER_ROTATION
                )
            }.getOrDefault(1)
            prefs.edit()
                .putInt(KEY_SAVED_AUTO_ROTATE, currentAuto)
                .putBoolean(KEY_HAS_BACKUP, true)
                .apply()
        }
    }

    fun applySystemRotation(context: Context, target: ScreenOrientationTarget): Boolean {
        if (!canWriteSettings(context)) return false
        return runCatching {
            backupAutoRotateIfNeeded(context)
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.ACCELEROMETER_ROTATION,
                0
            )
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.USER_ROTATION,
                target.surfaceRotation
            )
            true
        }.getOrDefault(false)
    }

    fun restoreSystemAutoRotate(context: Context) {
        if (!canWriteSettings(context)) return
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        if (prefs.getBoolean(KEY_HAS_BACKUP, false)) {
            val previous = prefs.getInt(KEY_SAVED_AUTO_ROTATE, 1)
            runCatching {
                Settings.System.putInt(
                    context.contentResolver,
                    Settings.System.ACCELEROMETER_ROTATION,
                    previous
                )
            }
            prefs.edit().remove(KEY_HAS_BACKUP).remove(KEY_SAVED_AUTO_ROTATE).apply()
        }
    }
}
