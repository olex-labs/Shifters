package com.turni.app.domain

/**
 * Decide cosa cambiare nel calendario esterno. Le mappe vanno dal giorno (epoch day)
 * a una "impronta" dell'evento: se l'impronta è uguale l'evento resta com'è.
 * Si toccano solo i giorni dentro la finestra [from, to]: quelli più vecchi restano come storico.
 */
object CalendarDiff {
    data class Plan(val delete: List<Long>, val insert: List<Long>)

    fun plan(stored: Map<Long, String>, desired: Map<Long, String>, from: Long, to: Long): Plan {
        val delete = mutableListOf<Long>()
        val insert = mutableListOf<Long>()
        for ((day, print) in stored) {
            if (day < from || day > to) continue
            if (desired[day] != print) delete += day
        }
        for ((day, print) in desired) {
            if (day < from || day > to) continue
            if (stored[day] != print) insert += day
        }
        return Plan(delete.sorted(), insert.sorted())
    }
}
