package com.turni.app.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

object CalendarMath {
    const val GRID_DAYS = 42

    /** Le 42 date (6 settimane, da lunedì) che riempiono la griglia del mese. */
    fun grid(month: YearMonth): List<LocalDate> {
        val first = month.atDay(1)
        val offset = first.dayOfWeek.value - DayOfWeek.MONDAY.value
        val start = first.minusDays(offset.toLong())
        return (0 until GRID_DAYS).map { start.plusDays(it.toLong()) }
    }
}
