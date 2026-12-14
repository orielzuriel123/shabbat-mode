package com.shabbatmode.watch.halacha

import com.kosherjava.zmanim.ComplexZmanimCalendar
import com.kosherjava.zmanim.hebrewcalendar.HebrewDateFormatter
import com.kosherjava.zmanim.hebrewcalendar.JewishCalendar
import com.kosherjava.zmanim.util.GeoLocation
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class ShabbatTimes(
    val parasha: String,
    val hebrewDate: String,
    val candleLightingMillis: Long,
    val sunsetMillis: Long,
    val havdalahMillis: Long
)

object ShabbatCalculator {

    /**
     * מחשב את זמני השבת הקרובה (או הנוכחית אם אנו כבר בתוך השבת לפני צאת השבת)
     * באופן מקומי לחלוטין באמצעות KosherJava.
     */
    fun calculateUpcomingShabbat(
        latitude: Double,
        longitude: Double,
        elevation: Double,
        candleLightingMinutes: Int = 18,
        inIsrael: Boolean = true,
        timeZone: TimeZone = TimeZone.getDefault(),
        nowMillis: Long = System.currentTimeMillis()
    ): ShabbatTimes {
        val geoLocation = GeoLocation(
            "SavedLocation",
            latitude,
            longitude,
            elevation.coerceAtLeast(0.0),
            timeZone
        )

        val fridayCal = findTargetFriday(timeZone, nowMillis)
        val saturdayCal = (fridayCal.clone() as Calendar).apply {
            add(Calendar.DAY_OF_YEAR, 1)
        }

        val zmanimFriday = ComplexZmanimCalendar(geoLocation).apply {
            calendar = fridayCal
        }
        val sunsetDate = zmanimFriday.sunset ?: Date(fridayCal.timeInMillis)
        val sunsetMillis = sunsetDate.time
        val candleLightingMillis = sunsetMillis - (candleLightingMinutes * 60_000L)

        val zmanimSaturday = ComplexZmanimCalendar(geoLocation).apply {
            calendar = saturdayCal
        }
        val havdalahDate = zmanimSaturday.tzais
            ?: Date(zmanimSaturday.sunset?.time?.plus(40 * 60_000L) ?: saturdayCal.timeInMillis)
        var havdalahMillis = havdalahDate.time

        // אם כעת מוצאי שבת אחרי צאת השבת, קופצים לשבת הבאה
        if (nowMillis > havdalahMillis) {
            fridayCal.add(Calendar.DAY_OF_YEAR, 7)
            saturdayCal.add(Calendar.DAY_OF_YEAR, 7)

            zmanimFriday.calendar = fridayCal
            val nextSunset = zmanimFriday.sunset?.time ?: fridayCal.timeInMillis
            val nextCandle = nextSunset - (candleLightingMinutes * 60_000L)

            zmanimSaturday.calendar = saturdayCal
            val nextHavdalah = zmanimSaturday.tzais?.time
                ?: (zmanimSaturday.sunset?.time?.plus(40 * 60_000L) ?: saturdayCal.timeInMillis)

            return buildResult(
                saturdayCal = saturdayCal,
                inIsrael = inIsrael,
                candleLightingMillis = nextCandle,
                sunsetMillis = nextSunset,
                havdalahMillis = nextHavdalah
            )
        }

        return buildResult(
            saturdayCal = saturdayCal,
            inIsrael = inIsrael,
            candleLightingMillis = candleLightingMillis,
            sunsetMillis = sunsetMillis,
            havdalahMillis = havdalahMillis
        )
    }

    private fun buildResult(
        saturdayCal: Calendar,
        inIsrael: Boolean,
        candleLightingMillis: Long,
        sunsetMillis: Long,
        havdalahMillis: Long
    ): ShabbatTimes {
        val jewishCal = JewishCalendar(saturdayCal).apply {
            this.inIsrael = inIsrael
        }
        val formatter = HebrewDateFormatter().apply {
            isHebrewFormat = true
        }

        val rawParasha = formatter.formatParsha(jewishCal).trim()
        val parashaText = when {
            rawParasha.isNotEmpty() -> "פרשת $rawParasha"
            else -> {
                val yomTov = formatter.formatYomTov(jewishCal).trim()
                if (yomTov.isNotEmpty()) yomTov else "שבת קודש"
            }
        }

        val hebrewDate = formatter.format(jewishCal)

        return ShabbatTimes(
            parasha = parashaText,
            hebrewDate = hebrewDate,
            candleLightingMillis = candleLightingMillis,
            sunsetMillis = sunsetMillis,
            havdalahMillis = havdalahMillis
        )
    }

    private fun findTargetFriday(timeZone: TimeZone, nowMillis: Long): Calendar {
        val cal = Calendar.getInstance(timeZone).apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.FRIDAY -> cal
            Calendar.SATURDAY -> cal.apply { add(Calendar.DAY_OF_YEAR, -1) }
            else -> {
                val daysUntilFriday = (Calendar.FRIDAY - cal.get(Calendar.DAY_OF_WEEK) + 7) % 7
                cal.apply { add(Calendar.DAY_OF_YEAR, daysUntilFriday) }
            }
        }
    }

    fun formatTime(millis: Long): String {
        val sdf = SimpleDateFormat("HH:mm", Locale.getDefault())
        return sdf.format(Date(millis))
    }
}
