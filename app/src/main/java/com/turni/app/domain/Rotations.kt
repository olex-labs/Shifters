package com.turni.app.domain

import java.time.LocalDate

object Rotations {
    /** Separatore e segnaposto usati per salvare la sequenza come testo. */
    private const val EMPTY = "-"

    /** [1, null, 2] → "1,-,2" */
    fun encode(steps: List<Long?>): String = steps.joinToString(",") { it?.toString() ?: EMPTY }

    /** "1,-,2" → [1, null, 2] */
    fun decode(text: String): List<Long?> =
        if (text.isBlank()) emptyList()
        else text.split(",").map { it.trim().toLongOrNull() }

    /**
     * Ripete la sequenza [steps] a partire da [from] per [days] giorni.
     * Un passo null significa "giorno senza turno".
     */
    fun plan(steps: List<Long?>, from: LocalDate, days: Int): List<Pair<LocalDate, Long?>> {
        if (steps.isEmpty() || days <= 0) return emptyList()
        return (0 until days).map { i -> from.plusDays(i.toLong()) to steps[i % steps.size] }
    }
}
