package com.turni.app.domain

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/** Un evento da esportare. Se [allDay] è vero gli orari sono ignorati. */
data class IcsEvent(
    val date: LocalDate,
    val startMinute: Int,
    val endMinute: Int,
    val allDay: Boolean,
    val title: String,
    val description: String = "",
)

/** Crea un file calendario .ics (importabile in Google Calendar, Apple Calendario, Outlook). */
object Ics {
    private val DATE = DateTimeFormatter.ofPattern("yyyyMMdd")
    private val DATE_TIME = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss")

    fun build(events: List<IcsEvent>, stamp: LocalDateTime): String {
        val lines = mutableListOf(
            "BEGIN:VCALENDAR",
            "VERSION:2.0",
            "PRODID:-//Turni//IT",
            "CALSCALE:GREGORIAN",
            "METHOD:PUBLISH",
        )
        for (e in events) {
            lines += "BEGIN:VEVENT"
            lines += "UID:turni-${e.date.toEpochDay()}@turni.app"
            lines += "DTSTAMP:${stamp.format(DATE_TIME)}"
            if (e.allDay) {
                lines += "DTSTART;VALUE=DATE:${e.date.format(DATE)}"
                lines += "DTEND;VALUE=DATE:${e.date.plusDays(1).format(DATE)}"
            } else {
                val start = e.date.atStartOfDay().plusMinutes(e.startMinute.toLong())
                var end = e.date.atStartOfDay().plusMinutes(e.endMinute.toLong())
                if (!end.isAfter(start)) end = end.plusDays(1)
                // Orari "fluttuanti": valgono nel fuso orario di chi importa.
                lines += "DTSTART:${start.format(DATE_TIME)}"
                lines += "DTEND:${end.format(DATE_TIME)}"
            }
            lines += "SUMMARY:${escape(e.title)}"
            if (e.description.isNotBlank()) lines += "DESCRIPTION:${escape(e.description)}"
            lines += "END:VEVENT"
        }
        lines += "END:VCALENDAR"
        return lines.joinToString("\r\n", postfix = "\r\n")
    }

    fun escape(text: String): String = text
        .replace("\\", "\\\\")
        .replace(";", "\\;")
        .replace(",", "\\,")
        .replace("\r\n", "\\n")
        .replace("\n", "\\n")
}
