package com.fabiantorrestech.mycalendarwidget.widget

import com.fabiantorrestech.mycalendarwidget.data.CalendarEvent
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Pure text and colour rules shared by the three list styles (Standard, GCal Style 1,
 * GCal Style 2) and the settings preview. No Android and no ambient clock: callers pass
 * the instant, zone, locale and colours, so every rule is unit-tested.
 */
internal object AgendaFormat {

    /** Text drawn on a chip whose colour is light: the theme's near-black onSurface. */
    const val INK_DARK: Int = 0xFF1D1B20.toInt()
    const val INK_LIGHT: Int = 0xFFFFFFFF.toInt()

    /** How much of an event's colour a past chip keeps; the rest is the widget background. */
    const val PAST_COLOR_WEIGHT = 0.4f

    /**
     * "9:00 – 9:15 AM" when both ends share AM/PM, "11:00 AM – 2:00 PM" when they don't,
     * "09:00 – 09:15" in 24-hour mode, "All day" for all-day events.
     */
    fun timeRange(
        startMillis: Long,
        endMillis: Long,
        allDay: Boolean,
        zone: ZoneId,
        use24Hour: Boolean,
        locale: Locale
    ): String {
        if (allDay) return "All day"
        val start = Instant.ofEpochMilli(startMillis).atZone(zone)
        val end = Instant.ofEpochMilli(endMillis).atZone(zone)
        if (use24Hour) {
            val f = DateTimeFormatter.ofPattern("HH:mm", Locale.US)
            return "${start.format(f)} – ${end.format(f)}"
        }
        val clock = DateTimeFormatter.ofPattern("h:mm", locale)
        val marker = DateTimeFormatter.ofPattern("a", locale)
        val sameMarker = (start.hour < 12) == (end.hour < 12)
        return if (sameMarker) {
            "${start.format(clock)} – ${end.format(clock)} ${end.format(marker)}"
        } else {
            "${start.format(clock)} ${start.format(marker)} – ${end.format(clock)} ${end.format(marker)}"
        }
    }

    /** The one detail line under a title: "2:00 – 3:00 PM · Avondale". Empty when there is nothing to say. */
    fun metaLine(time: String?, location: String?): String =
        listOfNotNull(time?.takeIf { it.isNotBlank() }, location?.takeIf { it.isNotBlank() })
            .joinToString(" · ")

    /** A timed event that has already ended. All-day events are never "past" during their day. */
    fun isPast(event: CalendarEvent, nowMillis: Long): Boolean =
        !event.allDay && event.dtEnd <= nowMillis

    /**
     * Where today's now line goes in [events] (already in display order): before the first
     * timed event that has not ended yet, or after everything once the day is over. Null
     * when the day has no timed events, so an all-day-only day draws no line.
     */
    fun nowLineIndex(events: List<CalendarEvent>, nowMillis: Long): Int? {
        if (events.none { !it.allDay }) return null
        val index = events.indexOfFirst { !it.allDay && it.dtEnd > nowMillis }
        return if (index >= 0) index else events.size
    }

    /** The first day of [date]'s week, by the locale's own first day of week. */
    fun weekStart(date: LocalDate, firstDayOfWeek: DayOfWeek): LocalDate =
        date.with(TemporalAdjusters.previousOrSame(firstDayOfWeek))

    /** "DEC 6 – 12", or "DEC 27 – JAN 2" when the week crosses a month. */
    fun weekLabel(weekStart: LocalDate, locale: Locale): String {
        val end = weekStart.plusDays(6)
        val month = DateTimeFormatter.ofPattern("MMM", locale)
        val startText = "${weekStart.format(month)} ${weekStart.dayOfMonth}"
        val endText = if (end.month == weekStart.month) "${end.dayOfMonth}" else "${end.format(month)} ${end.dayOfMonth}"
        return "$startText – $endText".uppercase(locale)
    }

    /** "JAN": the tag on the first day shown in a new month (GCal Style 2's date rail). */
    fun monthTag(date: LocalDate, locale: Locale): String =
        date.format(DateTimeFormatter.ofPattern("MMM", locale)).uppercase(locale)

    /**
     * The two halves of a Standard / GCal Style 1 day header: ("TODAY", "Tue, Dec 1"),
     * ("TOMORROW", "Wed, Dec 2"), otherwise ("THU", "Dec 3"). Every header carries its
     * date, so the list never hides which month it is in.
     */
    fun dayHeader(date: LocalDate, today: LocalDate, locale: Locale): Pair<String, String> {
        val weekday = DateTimeFormatter.ofPattern("EEE", locale)
        val monthDay = DateTimeFormatter.ofPattern("MMM d", locale)
        return when (date) {
            today -> "TODAY" to "${date.format(weekday)}, ${date.format(monthDay)}"
            today.plusDays(1) -> "TOMORROW" to "${date.format(weekday)}, ${date.format(monthDay)}"
            else -> date.format(weekday).uppercase(locale) to date.format(monthDay)
        }
    }

    /**
     * Text colour for a chip of colour [argb]: near-black or white, whichever has the higher
     * WCAG contrast. (The old rule, perceived brightness < 0.5, put white on Tangerine and
     * Peacock at about 3:1.)
     */
    fun ink(argb: Int): Int {
        val l = relativeLuminance(argb)
        val darkContrast = (l + 0.05) / (relativeLuminance(INK_DARK) + 0.05)
        val lightContrast = 1.05 / (l + 0.05)
        return if (darkContrast >= lightContrast) INK_DARK else INK_LIGHT
    }

    /** [fg] blended into [bg], keeping [weight] of [fg]. Opaque, so RemoteViews needs no alpha. */
    fun mix(fg: Int, bg: Int, weight: Float): Int {
        fun ch(c: Int, shift: Int) = (c shr shift) and 0xFF
        fun blend(shift: Int) = (ch(fg, shift) * weight + ch(bg, shift) * (1 - weight)).roundToInt().coerceIn(0, 255)
        return (0xFF shl 24) or (blend(16) shl 16) or (blend(8) shl 8) or blend(0)
    }

    private fun relativeLuminance(argb: Int): Double {
        fun lin(shift: Int): Double {
            val v = ((argb shr shift) and 0xFF) / 255.0
            return if (v <= 0.03928) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * lin(16) + 0.7152 * lin(8) + 0.0722 * lin(0)
    }
}
