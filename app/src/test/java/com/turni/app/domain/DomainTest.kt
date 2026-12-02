package com.turni.app.domain

import org.junit.Assert.assertEquals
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
        val stats = Stats.compute(listOf(1L, 1L, 2L, 99L), types)
        assertEquals(960, stats.totalMinutes)
        assertEquals(2, stats.workedDays)
        assertEquals(mapOf(1L to 2, 2L to 1), stats.countByType)
    }
}
