package com.turni.app.domain

/** Dati minimi di un tipo di turno per calcolare i totali. */
data class ShiftInfo(val workedMinutes: Int, val isOff: Boolean)

data class MonthStats(
    val totalMinutes: Int,
    val workedDays: Int,
    val countByType: Map<Long, Int>,
)

object Stats {
    /** [assigned] contiene l'id del turno di ogni giorno del mese che ne ha uno. */
    fun compute(assigned: List<Long>, types: Map<Long, ShiftInfo>): MonthStats {
        var total = 0
        var worked = 0
        val counts = mutableMapOf<Long, Int>()
        for (id in assigned) {
            val info = types[id] ?: continue
            counts[id] = (counts[id] ?: 0) + 1
            if (!info.isOff) {
                total += info.workedMinutes
                worked++
            }
        }
        return MonthStats(total, worked, counts)
    }
}
