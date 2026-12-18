package com.turni.app.domain

import com.turni.app.data.ShiftType
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime

/** Un turno di lavoro nel tempo: inizio e fine veri (la fine può essere il giorno dopo). */
data class ShiftSlot(val type: ShiftType, val start: LocalDateTime, val end: LocalDateTime) {
    /** Chiave che identifica questo turno (per "nascondi fino al prossimo"). */
    val key: String get() = "${type.id}@$start"
}

/** Cosa mostra l'isola: un turno che sta per iniziare o uno in corso. */
sealed interface ShiftMoment {
    val slot: ShiftSlot

    data class Upcoming(override val slot: ShiftSlot, val untilStart: Duration) : ShiftMoment

    data class Running(override val slot: ShiftSlot, val elapsed: Duration, val left: Duration) : ShiftMoment {
        /** 0..1: quanto del turno è già passato. */
        val progress: Float
            get() {
                val total = elapsed.plus(left).seconds
                return if (total <= 0) 1f else (elapsed.seconds.toFloat() / total).coerceIn(0f, 1f)
            }
    }
}

object ShiftClock {
    /** Da quanto prima dell'inizio l'isola mostra il conto alla rovescia. */
    val UPCOMING_WINDOW: Duration = Duration.ofHours(3)

    /** I turni di lavoro (non i riposi) dei giorni dati, con orari veri. */
    fun slots(days: List<Pair<LocalDate, ShiftType?>>): List<ShiftSlot> = days.mapNotNull { (date, type) ->
        if (type == null || type.isOff) return@mapNotNull null
        val start = date.atStartOfDay().plusMinutes(type.startMinute.toLong())
        var end = date.atStartOfDay().plusMinutes(type.endMinute.toLong())
        if (!end.isAfter(start)) end = end.plusDays(1) // passa la mezzanotte
        ShiftSlot(type, start, end)
    }.sortedBy { it.start }

    /**
     * Il turno in corso adesso o, se nessuno, il prossimo che inizia entro [window].
     * Null se non c'è niente da mostrare.
     */
    fun moment(slots: List<ShiftSlot>, now: LocalDateTime, window: Duration = UPCOMING_WINDOW): ShiftMoment? {
        slots.firstOrNull { !now.isBefore(it.start) && now.isBefore(it.end) }?.let {
            return ShiftMoment.Running(it, Duration.between(it.start, now), Duration.between(now, it.end))
        }
        val next = slots.firstOrNull { it.start.isAfter(now) } ?: return null
        val until = Duration.between(now, next.start)
        return if (until <= window) ShiftMoment.Upcoming(next, until) else null
    }

    /** 4500 s → "1:15", 59 s → "0:01" (si arrotonda per eccesso al minuto). */
    fun formatCountdown(d: Duration): String {
        val minutes = (d.seconds.coerceAtLeast(0) + 59) / 60
        return ShiftMath.formatHours(minutes.toInt())
    }
}
