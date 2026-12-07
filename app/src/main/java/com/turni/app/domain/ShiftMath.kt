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

object Durations {
    /**
     * Legge una durata scritta a mano: "1:30" o "1h30" → 90, "1,5" o "1.5" → 90 (ore),
     * "2" → 120 (ore). Restituisce null se non è valida.
     */
    fun parse(text: String): Int? {
        val t = text.trim().lowercase().replace(" ", "")
        if (t.isEmpty()) return 0
        val hm = Regex("^(\\d{1,2})[:h](\\d{0,2})m?$").find(t)
        if (hm != null) {
            val h = hm.groupValues[1].toInt()
            val m = hm.groupValues[2].ifEmpty { "0" }.toInt()
            return if (m < 60) h * 60 + m else null
        }
        val hours = t.removeSuffix("h").replace(',', '.').toDoubleOrNull() ?: return null
        if (hours < 0 || hours > 24) return null
        return Math.round(hours * 60).toInt()
    }

    /** 90 → "1:30", 0 → "" (campo vuoto). */
    fun format(minutes: Int): String = if (minutes == 0) "" else ShiftMath.formatHours(minutes)
}
