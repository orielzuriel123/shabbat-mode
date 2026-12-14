package com.shabbatmode.watch.system

import android.Manifest
import android.app.AlarmManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.shabbatmode.watch.data.ShabbatPreferences

object SystemSettingsHelper {

    private const val WAKE_GESTURE_KEY = "wake_gesture_enabled"

    fun hasWriteSecureSettings(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.WRITE_SECURE_SETTINGS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun canScheduleExactAlarms(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return alarmManager.canScheduleExactAlarms()
    }

    suspend fun disableWakeGesture(context: Context, prefs: ShabbatPreferences): Boolean {
        if (!hasWriteSecureSettings(context)) return false
        return try {
            val current = Settings.Secure.getInt(
                context.contentResolver,
                WAKE_GESTURE_KEY,
                1
            )
            prefs.savePreviousWakeGestureState(current)
            Settings.Secure.putInt(context.contentResolver, WAKE_GESTURE_KEY, 0)
        } catch (_: SecurityException) {
            false
        }
    }

    suspend fun restoreWakeGesture(context: Context, prefs: ShabbatPreferences): Boolean {
        if (!hasWriteSecureSettings(context)) return false
        return try {
            val previous = prefs.getConfig().previousWakeGestureState
            Settings.Secure.putInt(context.contentResolver, WAKE_GESTURE_KEY, previous)
        } catch (_: SecurityException) {
            false
        }
    }
}
