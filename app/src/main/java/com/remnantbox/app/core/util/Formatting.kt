package com.remnantbox.app.core.util

import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** "45 min", "1 h", "1 h 15 min". */
fun formatDuration(minutes: Int): String = when {
    minutes < 60 -> "$minutes min"
    minutes % 60 == 0 -> "${minutes / 60} h"
    else -> "${minutes / 60} h ${minutes % 60} min"
}

/** The time of day in the device's own style, for example "4:00 PM" or "16:00". */
fun formatClockTime(timeMillis: Long): String =
    DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(timeMillis))

/** "Today", "Tomorrow", otherwise a short date such as "Mon 7 Dec". */
fun formatDayLabel(timeMillis: Long, nowMillis: Long): String {
    val day = TimeWindows.startOfDay(timeMillis)
    return when (day) {
        TimeWindows.startOfDay(nowMillis) -> "Today"
        TimeWindows.startOfNextDay(nowMillis) -> "Tomorrow"
        else -> SimpleDateFormat("EEE d MMM", Locale.getDefault()).format(Date(timeMillis))
    }
}
