package com.fabiantorrestech.mycalendarwidget.widget

import com.fabiantorrestech.mycalendarwidget.data.CalendarEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.Locale

class AgendaFormatTest {

    private val zone = ZoneId.of("America/Chicago")
    private val locale = Locale.US

    private fun millis(h: Int, m: Int = 0): Long =
        LocalDateTime.of(2026, 12, 1, h, m).atZone(zone).toInstant().toEpochMilli()

    private fun event(id: Long, start: Long, end: Long, allDay: Boolean = false) = CalendarEvent(
        id = id, eventId = id, title = "e$id", dtStart = start, dtEnd = end, allDay = allDay,
        location = null, description = null, calendarId = 1, calendarColor = 0, eventColor = null,
        selfAttendeeStatus = 0, organizer = null, eventTimezone = "UTC", hasAlarm = false,
        rrule = null, meetingUrl = null, mapsQuery = null
    )

    @Test
    fun timeRange_sharesOneMarkerWhenBothEndsMatch() {
        assertEquals("9:00 – 9:15 AM", AgendaFormat.timeRange(millis(9), millis(9, 15), false, zone, false, locale))
    }

    @Test
    fun timeRange_keepsBothMarkersAcrossNoon() {
        assertEquals("11:00 AM – 2:00 PM", AgendaFormat.timeRange(millis(11), millis(14), false, zone, false, locale))
    }

    @Test
    fun timeRange_24Hour() {
        assertEquals("09:00 – 14:30", AgendaFormat.timeRange(millis(9), millis(14, 30), false, zone, true, locale))
    }

    @Test
    fun timeRange_allDay() {
        assertEquals("All day", AgendaFormat.timeRange(millis(0), millis(23), true, zone, false, locale))
    }

    @Test
    fun metaLine_joinsWhatExists() {
        assertEquals("2:00 – 3:00 PM · Avondale", AgendaFormat.metaLine("2:00 – 3:00 PM", "Avondale"))
        assertEquals("2:00 – 3:00 PM", AgendaFormat.metaLine("2:00 – 3:00 PM", null))
        assertEquals("Avondale", AgendaFormat.metaLine(null, "Avondale"))
        assertEquals("", AgendaFormat.metaLine(null, " "))
    }

    @Test
    fun isPast_onlyTimedEventsThatHaveEnded() {
        val now = millis(13, 42)
        assertTrue(AgendaFormat.isPast(event(1, millis(12), millis(13)), now))
        assertFalse(AgendaFormat.isPast(event(2, millis(13), millis(14)), now))
        assertFalse(AgendaFormat.isPast(event(3, millis(0), millis(1), allDay = true), now))
    }

    @Test
    fun nowLineIndex_beforeFirstUnfinishedTimedEvent() {
        val now = millis(13, 42)
        val day = listOf(
            event(1, millis(0), millis(23), allDay = true),
            event(2, millis(9), millis(9, 15)),
            event(3, millis(12), millis(13)),
            event(4, millis(14), millis(15)),
            event(5, millis(19), millis(21))
        )
        assertEquals(3, AgendaFormat.nowLineIndex(day, now))
    }

    @Test
    fun nowLineIndex_afterEverythingOnceTheDayIsDone() {
        val day = listOf(event(1, millis(9), millis(10)), event(2, millis(11), millis(12)))
        assertEquals(2, AgendaFormat.nowLineIndex(day, millis(22)))
    }

    @Test
    fun nowLineIndex_afterAllDayEventsBeforeAnythingStarts() {
        val day = listOf(event(1, millis(0), millis(23), allDay = true), event(2, millis(9), millis(10)))
        assertEquals(1, AgendaFormat.nowLineIndex(day, millis(7)))
    }

    @Test
    fun nowLineIndex_nullForAllDayOnlyDays() {
        assertNull(AgendaFormat.nowLineIndex(listOf(event(1, millis(0), millis(23), allDay = true)), millis(12)))
    }

    @Test
    fun weekLabel_sameAndCrossMonth() {
        assertEquals("DEC 6 – 12", AgendaFormat.weekLabel(LocalDate.of(2026, 12, 6), locale))
        assertEquals("DEC 27 – JAN 2", AgendaFormat.weekLabel(LocalDate.of(2026, 12, 27), locale))
    }

    @Test
    fun weekStart_followsFirstDayOfWeek() {
        val tue = LocalDate.of(2026, 12, 1)
        assertEquals(LocalDate.of(2026, 11, 29), AgendaFormat.weekStart(tue, DayOfWeek.SUNDAY))
        assertEquals(LocalDate.of(2026, 11, 30), AgendaFormat.weekStart(tue, DayOfWeek.MONDAY))
    }

    @Test
    fun dayHeader_alwaysCarriesTheDate() {
        val today = LocalDate.of(2026, 12, 1)
        assertEquals("TODAY" to "Tue, Dec 1", AgendaFormat.dayHeader(today, today, locale))
        assertEquals("TOMORROW" to "Wed, Dec 2", AgendaFormat.dayHeader(today.plusDays(1), today, locale))
        assertEquals("THU" to "Dec 3", AgendaFormat.dayHeader(today.plusDays(2), today, locale))
    }

    @Test
    fun monthTag() {
        assertEquals("JAN", AgendaFormat.monthTag(LocalDate.of(2027, 1, 1), locale))
    }

    @Test
    fun ink_picksTheHigherContrast() {
        val dark = AgendaFormat.INK_DARK
        val light = AgendaFormat.INK_LIGHT
        assertEquals(dark, AgendaFormat.ink(0xFFF4511E.toInt()))  // Tangerine: white was ~3.8:1
        assertEquals(dark, AgendaFormat.ink(0xFF039BE5.toInt()))  // Peacock: white was ~3.1:1
        assertEquals(dark, AgendaFormat.ink(0xFFF6BF26.toInt()))  // Banana
        assertEquals(light, AgendaFormat.ink(0xFF8E24AA.toInt())) // Grape
        assertEquals(light, AgendaFormat.ink(0xFF0B8043.toInt())) // Basil
        assertEquals(light, AgendaFormat.ink(0xFFD50000.toInt())) // Tomato
    }

    @Test
    fun mix_blendsOpaque() {
        assertEquals(0xFF999999.toInt(), AgendaFormat.mix(0xFF000000.toInt(), 0xFFFFFFFF.toInt(), 0.4f))
        assertEquals(0xFF123456.toInt(), AgendaFormat.mix(0xFF123456.toInt(), 0xFFFFFFFF.toInt(), 1f))
    }
}
