package com.turni.app.domain

/** Dati minimi di un tipo di turno per calcolare i totali. */
data class ShiftInfo(val workedMinutes: Int, val isOff: Boolean)

/** Un giorno del mese: turno assegnato (o nessuno) e minuti di straordinario. */
data class DayWork(val shiftTypeId: Long?, val extraMinutes: Int = 0)

data class MonthStats(
    val totalMinutes: Int,
    val workedDays: Int,
    val countByType: Map<Long, Int>,
    val extraMinutes: Int = 0,
)

object Stats {
    fun compute(days: List<DayWork>, types: Map<Long, ShiftInfo>): MonthStats {
        var total = 0
        var worked = 0
        var extra = 0
        val counts = mutableMapOf<Long, Int>()
        for (day in days) {
            extra += day.extraMinutes
            val id = day.shiftTypeId ?: continue
            val info = types[id] ?: continue
            counts[id] = (counts[id] ?: 0) + 1
            if (!info.isOff) {
                total += info.workedMinutes
                worked++
            }
        }
        return MonthStats(total + extra, worked, counts, extra)
    }
}
