package com.turni.app.share

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.core.content.FileProvider
import com.turni.app.data.DayEntry
import com.turni.app.data.ShiftType
import com.turni.app.domain.CalendarMath
import com.turni.app.domain.Ics
import com.turni.app.domain.IcsEvent
import com.turni.app.domain.MonthStats
import com.turni.app.domain.ShiftMath
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

/** Cosa serve per condividere un mese. */
class MonthShare(
    val month: YearMonth,
    val days: Map<LocalDate, DayEntry>,
    val types: Map<Long, ShiftType>,
    val stats: MonthStats,
) {
    val title: String = month.month.getDisplayName(TextStyle.FULL_STANDALONE, IT)
        .replaceFirstChar { it.titlecase(IT) } + " " + month.year

    /** Giorni del mese con un turno, in ordine. */
    val assigned: List<Pair<LocalDate, ShiftType>> =
        (1..month.lengthOfMonth()).mapNotNull { d ->
            val date = month.atDay(d)
            days[date]?.shiftTypeId?.let { types[it] }?.let { date to it }
        }

    private companion object {
        val IT: Locale = Locale.ITALIAN
    }
}

object Sharing {
    private val IT = Locale.ITALIAN

    /** Elenco leggibile da mandare in chat. */
    fun text(share: MonthShare): String = buildString {
        appendLine("I miei turni – ${share.title}")
        appendLine()
        for ((date, type) in share.assigned) {
            val day = date.dayOfWeek.getDisplayName(TextStyle.SHORT, IT).replaceFirstChar { it.titlecase(IT) }
            append("$day ${date.dayOfMonth}: ${type.name}")
            if (!type.isOff) append(" ${ShiftMath.formatTime(type.startMinute)}–${ShiftMath.formatTime(type.endMinute)}")
            val note = share.days[date]?.note.orEmpty()
            if (note.isNotEmpty()) append(" ($note)")
            appendLine()
        }
        if (share.assigned.isEmpty()) appendLine("Nessun turno inserito.")
        appendLine()
        append("Totale: ${ShiftMath.formatHours(share.stats.totalMinutes)} ore")
    }.trim()

    /** File calendario: i turni di lavoro con l'orario, i giorni liberi come eventi di tutto il giorno. */
    fun ics(share: MonthShare): String = Ics.build(
        share.assigned.map { (date, type) ->
            IcsEvent(
                date = date,
                startMinute = type.startMinute,
                endMinute = type.endMinute,
                allDay = type.isOff,
                title = "Turno: ${type.name}",
                description = share.days[date]?.note.orEmpty(),
            )
        },
        LocalDateTime.now(),
    )

    fun shareText(context: Context, text: String) {
        val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
        context.startActivity(Intent.createChooser(send, "Condividi i turni"))
    }

    fun shareIcs(context: Context, share: MonthShare) {
        val file = cacheFile(context, "turni-${share.month}.ics")
        file.writeText(ics(share))
        shareFile(context, file, "text/calendar")
    }

    fun shareImage(context: Context, share: MonthShare) {
        val file = cacheFile(context, "turni-${share.month}.png")
        val bitmap = MonthImage.draw(share)
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
        shareFile(context, file, "image/png")
    }

    private fun cacheFile(context: Context, name: String): File {
        val dir = File(context.cacheDir, "condivisi").apply { mkdirs() }
        return File(dir, name)
    }

    private fun shareFile(context: Context, file: File, mime: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
        val send = Intent(Intent.ACTION_SEND)
            .setType(mime)
            .putExtra(Intent.EXTRA_STREAM, uri)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        context.startActivity(Intent.createChooser(send, "Condividi i turni"))
    }
}

/** Disegna il mese come immagine (1080 px di larghezza), da mandare su WhatsApp ecc. */
object MonthImage {
    private const val W = 1080
    private const val PAD = 48f
    private const val GAP = 10f
    private val WEEKDAYS = listOf("Lun", "Mar", "Mer", "Gio", "Ven", "Sab", "Dom")

    fun draw(share: MonthShare): Bitmap {
        val grid = CalendarMath.grid(share.month)
        val weeks = grid.chunked(7).filter { week -> week.any { YearMonth.from(it) == share.month } }
        val cell = (W - 2 * PAD - 6 * GAP) / 7f
        val cellH = cell * 1.05f
        val legendTypes = share.types.values.filter { t -> share.assigned.any { it.second.id == t.id } }
        val gridTop = 230f
        val gridBottom = gridTop + weeks.size * (cellH + GAP)
        val height = (gridBottom + 40f + legendTypes.size * 56f + 120f).toInt()

        val bmp = Bitmap.createBitmap(W, height, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(0xFFF6F8F8.toInt())

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF1B2626.toInt() }

        // Intestazione
        paint.color = 0xFF00696B.toInt()
        c.drawRoundRect(RectF(PAD, PAD, W - PAD, 150f), 28f, 28f, paint)
        text.color = 0xFFFFFFFF.toInt()
        text.textSize = 54f
        text.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        c.drawText(share.title, PAD + 36f, 118f, text)
        text.textSize = 34f
        text.typeface = Typeface.DEFAULT
        val total = "${ShiftMath.formatHours(share.stats.totalMinutes)} ore"
        c.drawText(total, W - PAD - 36f - text.measureText(total), 114f, text)

        // Giorni della settimana
        text.color = 0xFF5A6B6B.toInt()
        text.textSize = 30f
        WEEKDAYS.forEachIndexed { i, d ->
            val x = PAD + i * (cell + GAP) + cell / 2 - text.measureText(d) / 2
            c.drawText(d, x, 205f, text)
        }

        // Griglia
        weeks.forEachIndexed { row, week ->
            week.forEachIndexed { col, date ->
                val left = PAD + col * (cell + GAP)
                val top = gridTop + row * (cellH + GAP)
                val rect = RectF(left, top, left + cell, top + cellH)
                val inMonth = YearMonth.from(date) == share.month
                val type = share.days[date]?.shiftTypeId?.let { share.types[it] }
                if (!inMonth) return@forEachIndexed
                paint.color = type?.color ?: 0xFFE3E9E9.toInt()
                c.drawRoundRect(rect, 22f, 22f, paint)
                val fg = if (type == null || isLight(type.color)) 0xFF1B2626.toInt() else 0xFFFFFFFF.toInt()
                text.color = fg
                text.textSize = 28f
                text.typeface = Typeface.DEFAULT
                c.drawText(date.dayOfMonth.toString(), left + 14f, top + 38f, text)
                if (type != null) {
                    text.textSize = 52f
                    text.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    c.drawText(type.code, left + cell / 2 - text.measureText(type.code) / 2, top + cellH * 0.78f, text)
                }
            }
        }

        // Legenda
        var y = gridBottom + 50f
        legendTypes.forEach { t ->
            paint.color = t.color
            c.drawRoundRect(RectF(PAD, y - 34f, PAD + 40f, y + 6f), 10f, 10f, paint)
            text.color = 0xFF1B2626.toInt()
            text.textSize = 32f
            text.typeface = Typeface.DEFAULT
            val hours = if (t.isOff) "" else "  ${ShiftMath.formatTime(t.startMinute)}–${ShiftMath.formatTime(t.endMinute)}"
            val count = share.stats.countByType[t.id] ?: 0
            c.drawText("${t.code}  ${t.name}$hours", PAD + 60f, y, text)
            val right = "× $count"
            c.drawText(right, W - PAD - text.measureText(right), y, text)
            y += 56f
        }
        text.color = 0xFF8A9A9A.toInt()
        text.textSize = 26f
        c.drawText("Creato con Turni", PAD, height - 40f, text)
        return bmp
    }

    private fun isLight(color: Int): Boolean {
        val r = (color shr 16) and 0xFF
        val g = (color shr 8) and 0xFF
        val b = color and 0xFF
        return (0.299 * r + 0.587 * g + 0.114 * b) > 160
    }
}
