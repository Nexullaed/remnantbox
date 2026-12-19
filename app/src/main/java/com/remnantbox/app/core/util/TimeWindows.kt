package com.remnantbox.app.core.util

import java.util.Calendar
import java.util.GregorianCalendar
import java.util.TimeZone

/** "Today" and "this week" as epoch-millisecond ranges: [start, end). */
data class DayWeekWindow(
    val dayStart: Long,
    val dayEnd: Long,
    val weekStart: Long,
    val weekEnd: Long,
)

/**
 * Calendar maths in the device's time zone. Using Calendar.add (instead of adding 24 hours)
 * keeps days correct across daylight-saving changes. Weeks start on Monday.
 */
object TimeWindows {

    private fun calendarAt(timeMillis: Long, zone: TimeZone): GregorianCalendar =
        GregorianCalendar(zone).apply { timeInMillis = timeMillis }

    private fun GregorianCalendar.clearTimeOfDay() {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }

    fun startOfDay(timeMillis: Long, zone: TimeZone = TimeZone.getDefault()): Long {
        val calendar = calendarAt(timeMillis, zone)
        calendar.clearTimeOfDay()
        return calendar.timeInMillis
    }

    fun startOfNextDay(timeMillis: Long, zone: TimeZone = TimeZone.getDefault()): Long {
        val calendar = calendarAt(timeMillis, zone)
        calendar.clearTimeOfDay()
        calendar.add(Calendar.DAY_OF_MONTH, 1)
        return calendar.timeInMillis
    }

    fun startOfWeek(timeMillis: Long, zone: TimeZone = TimeZone.getDefault()): Long {
        val calendar = calendarAt(timeMillis, zone)
        calendar.clearTimeOfDay()
        val daysSinceMonday = (calendar.get(Calendar.DAY_OF_WEEK) - Calendar.MONDAY + 7) % 7
        calendar.add(Calendar.DAY_OF_MONTH, -daysSinceMonday)
        return calendar.timeInMillis
    }

    fun startOfNextWeek(timeMillis: Long, zone: TimeZone = TimeZone.getDefault()): Long {
        val calendar = calendarAt(startOfWeek(timeMillis, zone), zone)
        calendar.add(Calendar.DAY_OF_MONTH, 7)
        return calendar.timeInMillis
    }

    /** The start of [count] consecutive days beginning with the day that starts at [firstDayStart]. */
    fun dayStartsFrom(firstDayStart: Long, count: Int, zone: TimeZone = TimeZone.getDefault()): List<Long> =
        List(count) { index ->
            val calendar = calendarAt(firstDayStart, zone)
            calendar.add(Calendar.DAY_OF_MONTH, index)
            calendar.timeInMillis
        }

    /** [hour] (0-23) and [minute] on the day that starts at [dayStart]. */
    fun atTime(dayStart: Long, hour: Int, minute: Int, zone: TimeZone = TimeZone.getDefault()): Long {
        val calendar = calendarAt(dayStart, zone)
        calendar.set(Calendar.HOUR_OF_DAY, hour)
        calendar.set(Calendar.MINUTE, minute)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        return calendar.timeInMillis
    }

    fun hourOfDay(timeMillis: Long, zone: TimeZone = TimeZone.getDefault()): Int =
        calendarAt(timeMillis, zone).get(Calendar.HOUR_OF_DAY)

    fun window(nowMillis: Long, zone: TimeZone = TimeZone.getDefault()): DayWeekWindow = DayWeekWindow(
        dayStart = startOfDay(nowMillis, zone),
        dayEnd = startOfNextDay(nowMillis, zone),
        weekStart = startOfWeek(nowMillis, zone),
        weekEnd = startOfNextWeek(nowMillis, zone),
    )
}
