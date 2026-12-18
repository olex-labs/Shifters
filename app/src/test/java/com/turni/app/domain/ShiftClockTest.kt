package com.turni.app.domain

import com.turni.app.data.ShiftType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime

class ShiftClockTest {
    private val morning = ShiftType(id = 1, name = "Mattina", code = "M", color = 0, startMinute = 6 * 60, endMinute = 14 * 60)
    private val night = ShiftType(id = 2, name = "Notte", code = "N", color = 0, startMinute = 22 * 60, endMinute = 6 * 60)
    private val rest = ShiftType(id = 3, name = "Riposo", code = "R", color = 0, startMinute = 0, endMinute = 0, isOff = true)
    private val day = LocalDate.of(2026, 12, 18)

    private fun at(h: Int, m: Int = 0, plusDays: Long = 0) = day.plusDays(plusDays).atTime(h, m)

    @Test
    fun upcomingWithinThreeHours() {
        val slots = ShiftClock.slots(listOf(day to morning))
        val m = ShiftClock.moment(slots, at(4, 45))
        assertTrue(m is ShiftMoment.Upcoming)
        assertEquals(Duration.ofMinutes(75), (m as ShiftMoment.Upcoming).untilStart)
        assertNull(ShiftClock.moment(slots, at(2, 59)))
    }

    @Test
    fun runningShowsTimeLeft() {
        val m = ShiftClock.moment(ShiftClock.slots(listOf(day to morning)), at(10)) as ShiftMoment.Running
        assertEquals(Duration.ofHours(4), m.left)
        assertEquals(.5f, m.progress, 0.001f)
    }

    @Test
    fun nightShiftEndsNextMorning() {
        val slots = ShiftClock.slots(listOf(day to night, day.plusDays(1) to null))
        assertEquals(at(6, plusDays = 1), slots.single().end)
        val m = ShiftClock.moment(slots, at(3, plusDays = 1)) as ShiftMoment.Running
        assertEquals(Duration.ofHours(3), m.left)
    }

    @Test
    fun restDaysAndEndedShiftsShowNothing() {
        val slots = ShiftClock.slots(listOf(day to rest, day.plusDays(1) to null))
        assertTrue(slots.isEmpty())
        assertNull(ShiftClock.moment(ShiftClock.slots(listOf(day to morning)), at(14)))
    }

    @Test
    fun countdownRoundsUpToTheMinute() {
        assertEquals("1:15", ShiftClock.formatCountdown(Duration.ofMinutes(75)))
        assertEquals("0:01", ShiftClock.formatCountdown(Duration.ofSeconds(5)))
        assertEquals("0:00", ShiftClock.formatCountdown(Duration.ZERO))
    }

    @Test
    fun keyIdentifiesTheShift() {
        val a = ShiftClock.slots(listOf(day to morning)).single()
        val b = ShiftClock.slots(listOf(day.plusDays(1) to morning)).single()
        assertTrue(a.key != b.key)
        assertEquals(LocalDateTime.of(2026, 12, 18, 6, 0), a.start)
    }
}
