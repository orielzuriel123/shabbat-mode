package com.shabbatmode.watch.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.shabbatmode.watch.data.ShabbatConfig
import com.shabbatmode.watch.halacha.ShabbatCalculator

object ShabbatAlarmScheduler {

    const val ACTION_ENTER_SHABBAT = "com.shabbatmode.watch.ACTION_ENTER_SHABBAT"
    const val ACTION_EXIT_SHABBAT = "com.shabbatmode.watch.ACTION_EXIT_SHABBAT"

    private const val REQ_ENTER = 1001
    private const val REQ_EXIT = 1002

    fun scheduleNextShabbat(context: Context, config: ShabbatConfig) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val times = ShabbatCalculator.calculateUpcomingShabbat(
            latitude = config.latitude,
            longitude = config.longitude,
            elevation = config.elevation,
            candleLightingMinutes = config.candleLightingMinutes,
            inIsrael = config.inIsrael
        )

        val now = System.currentTimeMillis()

        // תזמון כניסת שבת (אם טרם עברה)
        if (times.candleLightingMillis > now) {
            scheduleExact(
                alarmManager = alarmManager,
                triggerAtMillis = times.candleLightingMillis,
                pendingIntent = buildPendingIntent(context, ACTION_ENTER_SHABBAT, REQ_ENTER)
            )
        }

        // תזמון צאת השבת
        if (times.havdalahMillis > now) {
            scheduleExact(
                alarmManager = alarmManager,
                triggerAtMillis = times.havdalahMillis,
                pendingIntent = buildPendingIntent(context, ACTION_EXIT_SHABBAT, REQ_EXIT)
            )
        }
    }

    fun cancelAlarms(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.cancel(buildPendingIntent(context, ACTION_ENTER_SHABBAT, REQ_ENTER))
        alarmManager.cancel(buildPendingIntent(context, ACTION_EXIT_SHABBAT, REQ_EXIT))
    }

    private fun scheduleExact(
        alarmManager: AlarmManager,
        triggerAtMillis: Long,
        pendingIntent: PendingIntent
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
            return
        }
        alarmManager.setExactAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerAtMillis,
            pendingIntent
        )
    }

    private fun buildPendingIntent(
        context: Context,
        action: String,
        requestCode: Int
    ): PendingIntent {
        val intent = Intent(context, ShabbatAlarmReceiver::class.java).apply {
            this.action = action
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
