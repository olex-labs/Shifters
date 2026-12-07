package com.turni.app.domain

import java.time.LocalDate
import java.time.LocalDateTime

object ReminderMath {
    /**
     * [shifts] sono i turni in ordine di data con il loro orario di inizio (minuti).
     * Restituisce l'indice del primo turno il cui promemoria ([leadMinutes] prima dell'inizio)
     * cade dopo [now], insieme all'ora del promemoria.
     */
    fun next(
        shifts: List<Pair<LocalDate, Int>>,
        leadMinutes: Int,
        now: LocalDateTime,
    ): Pair<Int, LocalDateTime>? {
        shifts.forEachIndexed { i, (date, start) ->
            val trigger = date.atStartOfDay().plusMinutes(start.toLong() - leadMinutes)
            if (trigger.isAfter(now)) return i to trigger
        }
        return null
    }
}
