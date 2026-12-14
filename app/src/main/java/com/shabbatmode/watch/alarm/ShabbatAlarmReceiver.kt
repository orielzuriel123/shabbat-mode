package com.shabbatmode.watch.alarm

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.shabbatmode.watch.data.ShabbatPreferences
import com.shabbatmode.watch.system.SystemSettingsHelper
import com.shabbatmode.watch.ui.ShabbatActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ShabbatAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val pendingResult = goAsync()
        val prefs = ShabbatPreferences(context.applicationContext)

        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (action) {
                    ShabbatAlarmScheduler.ACTION_ENTER_SHABBAT -> {
                        prefs.setShabbatActive(true)
                        SystemSettingsHelper.disableWakeGesture(context.applicationContext, prefs)

                        val activityIntent = Intent(context, ShabbatActivity::class.java).apply {
                            addFlags(
                                Intent.FLAG_ACTIVITY_NEW_TASK or
                                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                                    Intent.FLAG_ACTIVITY_SINGLE_TOP
                            )
                        }
                        context.startActivity(activityIntent)
                    }

                    ShabbatAlarmScheduler.ACTION_EXIT_SHABBAT -> {
                        prefs.setShabbatActive(false)
                        SystemSettingsHelper.restoreWakeGesture(context.applicationContext, prefs)

                        // הודעה לסגירת מסך השבת אם פתוח
                        context.sendBroadcast(Intent(ShabbatActivity.ACTION_CLOSE_SHABBAT_UI))

                        // תזמון אוטומטי של השבת הבאה
                        val config = prefs.getConfig()
                        if (config.autoScheduleEnabled) {
                            ShabbatAlarmScheduler.scheduleNextShabbat(context.applicationContext, config)
                        }
                    }

                    Intent.ACTION_BOOT_COMPLETED,
                    AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED -> {
                        val config = prefs.getConfig()
                        if (config.autoScheduleEnabled) {
                            ShabbatAlarmScheduler.scheduleNextShabbat(context.applicationContext, config)
                        }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
