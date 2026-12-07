package com.turni.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

class DomainTest {
    @Test
    fun dayShift() = assertEquals(8 * 60, ShiftMath.workedMinutes(6 * 60, 14 * 60, 0))

    @Test
    fun nightShiftCrossesMidnight() = assertEquals(8 * 60, ShiftMath.workedMinutes(22 * 60, 6 * 60, 0))

    @Test
    fun breakIsSubtracted() = assertEquals(7 * 60 + 30, ShiftMath.workedMinutes(9 * 60, 17 * 60, 30))

    @Test
    fun formatting() {
        assertEquals("8:05", ShiftMath.formatHours(485))
        assertEquals("06:30", ShiftMath.formatTime(390))
    }

    @Test
    fun rotationRoundTrip() {
        val steps = listOf(1L, null, 2L)
        assertEquals("1,-,2", Rotations.encode(steps))
        assertEquals(steps, Rotations.decode("1,-,2"))
        assertEquals(emptyList<Long?>(), Rotations.decode(""))
    }

    @Test
    fun rotationRepeats() {
        val from = LocalDate.of(2026, 12, 30)
        val plan = Rotations.plan(listOf(1L, 2L, null), from, 5)
        assertEquals(5, plan.size)
        assertEquals(listOf(1L, 2L, null, 1L, 2L), plan.map { it.second })
        assertEquals(LocalDate.of(2027, 1, 3), plan.last().first)
    }

    @Test
    fun gridStartsOnMonday() {
        val grid = CalendarMath.grid(YearMonth.of(2026, 12))
        assertEquals(42, grid.size)
        assertEquals(DayOfWeek.MONDAY, grid.first().dayOfWeek)
        assertEquals(LocalDate.of(2026, 11, 30), grid.first())
        // Mese che inizia di lunedì: niente giorni del mese prima
        assertEquals(LocalDate.of(2027, 2, 1), CalendarMath.grid(YearMonth.of(2027, 2)).first())
    }

    @Test
    fun statsIgnoreRestDays() {
        val types = mapOf(1L to ShiftInfo(480, false), 2L to ShiftInfo(0, true))
        val days = listOf(DayWork(1L), DayWork(1L, 90), DayWork(2L), DayWork(99L), DayWork(null, 30))
        val stats = Stats.compute(days, types)
        assertEquals(960 + 120, stats.totalMinutes)
        assertEquals(120, stats.extraMinutes)
        assertEquals(2, stats.workedDays)
        assertEquals(mapOf(1L to 2, 2L to 1), stats.countByType)
    }

    @Test
    fun parseDurations() {
        assertEquals(90, Durations.parse("1:30"))
        assertEquals(90, Durations.parse("1h30"))
        assertEquals(90, Durations.parse("1,5"))
        assertEquals(120, Durations.parse("2"))
        assertEquals(0, Durations.parse(" "))
        assertEquals(null, Durations.parse("1:75"))
        assertEquals(null, Durations.parse("abc"))
        assertEquals("1:30", Durations.format(90))
        assertEquals("", Durations.format(0))
    }

    @Test
    fun nextReminderSkipsPast() {
        val d = LocalDate.of(2026, 12, 7)
        val shifts = listOf(d to 6 * 60, d.plusDays(1) to 22 * 60)
        val now = d.atTime(5, 30)
        // Il promemoria di oggi (05:00) è già passato: tocca a domani alle 21:00
        assertEquals(1 to d.plusDays(1).atTime(21, 0), ReminderMath.next(shifts, 60, now))
        assertEquals(0 to d.atTime(5, 45), ReminderMath.next(shifts, 15, now))
        assertEquals(null, ReminderMath.next(shifts, 0, d.plusDays(2).atStartOfDay()))
    }

    @Test
    fun icsNightShiftEndsNextDay() {
        val d = LocalDate.of(2026, 12, 31)
        val text = Ics.build(
            listOf(
                IcsEvent(d, 22 * 60, 6 * 60, false, "Notte, N", "porta; chiavi"),
                IcsEvent(d.plusDays(1), 0, 0, true, "Riposo"),
            ),
            d.atStartOfDay(),
        )
        assertTrue(text.contains("DTSTART:20261231T220000\r\nDTEND:20270101T060000\r\n"))
        assertTrue(text.contains("SUMMARY:Notte\\, N\r\n"))
        assertTrue(text.contains("DESCRIPTION:porta\\; chiavi\r\n"))
        assertTrue(text.contains("DTSTART;VALUE=DATE:20270101\r\nDTEND;VALUE=DATE:20270102\r\n"))
        assertTrue(text.endsWith("END:VCALENDAR\r\n"))
    }

    @Test
    fun calendarDiffOnlyTouchesChangedDaysInWindow() {
        val stored = mapOf(1L to "M", 5L to "M", 6L to "N", 7L to "R")
        val desired = mapOf(5L to "M", 6L to "P", 8L to "M")
        val plan = CalendarDiff.plan(stored, desired, from = 5, to = 10)
        // Il giorno 1 è fuori dalla finestra: resta. Il 5 è uguale: resta.
        assertEquals(listOf(6L, 7L), plan.delete)
        assertEquals(listOf(6L, 8L), plan.insert)
    }
}
