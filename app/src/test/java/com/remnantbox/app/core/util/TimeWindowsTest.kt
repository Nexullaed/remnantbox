package com.remnantbox.app.core.util

import java.util.Calendar
import java.util.GregorianCalendar
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TimeWindowsTest {

    private val utc = TimeZone.getTimeZone("UTC")
    private val newYork = TimeZone.getTimeZone("America/New_York")

    private fun millis(zone: TimeZone, year: Int, month: Int, day: Int, hour: Int = 0, minute: Int = 0): Long =
        GregorianCalendar(zone).apply {
            clear()
            set(year, month, day, hour, minute, 0)
        }.timeInMillis

    @Test
    fun startOfDayIsMidnightInTheGivenZone() {
        val afternoon = millis(utc, 2026, Calendar.DECEMBER, 5, 15, 30)
        assertEquals(millis(utc, 2026, Calendar.DECEMBER, 5), TimeWindows.startOfDay(afternoon, utc))
        assertEquals(millis(utc, 2026, Calendar.DECEMBER, 6), TimeWindows.startOfNextDay(afternoon, utc))
    }

    @Test
    fun weekStartsOnMonday() {
        // 5 December 2026 is a Saturday, so its week began on Monday 30 November.
        val saturday = millis(utc, 2026, Calendar.DECEMBER, 5, 15, 0)
        assertEquals(millis(utc, 2026, Calendar.NOVEMBER, 30), TimeWindows.startOfWeek(saturday, utc))
        assertEquals(millis(utc, 2026, Calendar.DECEMBER, 7), TimeWindows.startOfNextWeek(saturday, utc))

        // A Monday is its own week start.
        val monday = millis(utc, 2026, Calendar.DECEMBER, 7, 9, 0)
        assertEquals(millis(utc, 2026, Calendar.DECEMBER, 7), TimeWindows.startOfWeek(monday, utc))
    }

    @Test
    fun daylightSavingDayIsOnlyTwentyThreeHoursLong() {
        // US clocks go forward on 8 March 2026.
        val noon = millis(newYork, 2026, Calendar.MARCH, 8, 12, 0)
        val length = TimeWindows.startOfNextDay(noon, newYork) - TimeWindows.startOfDay(noon, newYork)
        assertEquals(23L * 60 * 60 * 1000, length)
    }

    @Test
    fun dayStartsFromListsConsecutiveDays() {
        val first = millis(utc, 2026, Calendar.DECEMBER, 30)
        val days = TimeWindows.dayStartsFrom(first, 4, utc)
        assertEquals(
            listOf(
                millis(utc, 2026, Calendar.DECEMBER, 30),
                millis(utc, 2026, Calendar.DECEMBER, 31),
                millis(utc, 2027, Calendar.JANUARY, 1),
                millis(utc, 2027, Calendar.JANUARY, 2),
            ),
            days,
        )
    }

    @Test
    fun atTimeSetsHourAndMinuteOnThatDay() {
        val day = millis(utc, 2026, Calendar.DECEMBER, 5)
        assertEquals(millis(utc, 2026, Calendar.DECEMBER, 5, 16, 45), TimeWindows.atTime(day, 16, 45, utc))
    }

    @Test
    fun windowContainsTheMomentItWasBuiltFrom() {
        val now = millis(utc, 2026, Calendar.DECEMBER, 5, 15, 0)
        val window = TimeWindows.window(now, utc)
        assertTrue(now >= window.dayStart && now < window.dayEnd)
        assertTrue(now >= window.weekStart && now < window.weekEnd)
        assertTrue(window.weekStart <= window.dayStart && window.dayEnd <= window.weekEnd)
    }
}
