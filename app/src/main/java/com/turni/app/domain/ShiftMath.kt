package com.turni.app.domain

/** Calcoli su orari dei turni. Gli orari sono minuti dalla mezzanotte (0..1439). */
object ShiftMath {
    const val MINUTES_PER_DAY = 24 * 60

    /**
     * Minuti lavorati in un turno. Se la fine è prima (o uguale) all'inizio
     * il turno passa la mezzanotte (es. 22:00 → 06:00 = 8 ore).
     */
    fun workedMinutes(startMinute: Int, endMinute: Int, breakMinutes: Int): Int {
        var duration = endMinute - startMinute
        if (duration <= 0) duration += MINUTES_PER_DAY
        return (duration - breakMinutes).coerceAtLeast(0)
    }

    /** 485 → "8:05" */
    fun formatHours(minutes: Int): String = "%d:%02d".format(minutes / 60, minutes % 60)

    /** 390 → "06:30" */
    fun formatTime(minute: Int): String = "%02d:%02d".format(minute / 60, minute % 60)
}
