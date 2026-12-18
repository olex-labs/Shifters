package com.turni.app.island

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.view.View
import com.turni.app.domain.ShiftClock
import com.turni.app.domain.ShiftMath
import com.turni.app.domain.ShiftMoment
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * La pillola nera attorno alla fotocamera. Il foro al centro resta libero, i contenuti stanno ai lati.
 * Modi: [HIDDEN], [COMPACT] (sigla del turno con anello a sinistra, tempo a destra), [NOTICE]
 * (turno iniziato / finito, per qualche secondo), [EXPANDED] (card con barra e pulsanti).
 */
@SuppressLint("ViewConstructor")
class IslandView(context: Context) : View(context) {
    var mode = HIDDEN
    var moment: ShiftMoment? = null

    /** Per [NOTICE]: true = turno finito (spunta verde), false = turno iniziato. */
    var noticeEnded = false

    var holeWidth = 0
    var closedHeight = 0
    var openness = 0f

    val hideButton = RectF()
    val openButton = RectF()
    val closeButton = RectF()

    private val d = resources.displayMetrics.density
    private val bg = Paint(Paint.ANTI_ALIAS_FLAG)
    private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND }
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD) }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rect = RectF()
    private val path = Path()

    private val color: Int get() = moment?.slot?.type?.color?.let { it or 0xFF000000.toInt() } ?: Color.WHITE

    /** Il colore del turno, schiarito se è troppo scuro per stare sul nero. */
    private val accent: Int
        get() {
            val c = color
            return if (luminance(c) < 70) blend(c, Color.WHITE, .45f) else c
        }

    /** Testo a destra della pillola chiusa: "tra 1:15" prima dell'inizio, "−5:50" durante il turno. */
    fun rightText(): String = when (val m = moment) {
        is ShiftMoment.Upcoming -> "tra " + ShiftClock.formatCountdown(m.untilStart)
        is ShiftMoment.Running -> "−" + ShiftClock.formatCountdown(m.left)
        null -> ""
    }

    fun rightWidth(): Float {
        text.textSize = 13 * d
        return text.measureText(rightText().ifEmpty { "tra 0:00" })
    }

    /** 0..1 per l'anello: si riempie avvicinandosi all'inizio, poi con il turno che passa. */
    private fun progress(): Float = when (val m = moment) {
        is ShiftMoment.Upcoming ->
            (1f - m.untilStart.seconds.toFloat() / ShiftClock.UPCOMING_WINDOW.seconds).coerceIn(.03f, 1f)
        is ShiftMoment.Running -> max(.03f, m.progress)
        null -> 0f
    }

    override fun onDraw(c: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val r = min(h / 2, 30 * d)
        bg.color = if (openness > 0f) 0xF0141416.toInt() else Color.BLACK
        rect.set(0f, 0f, w, h)
        c.drawRoundRect(rect, r, r, bg)
        val m = moment ?: return
        val a = (255 * ((openness - .55f) / .45f).coerceIn(0f, 1f)).roundToInt()
        val side = (w - holeWidth) / 2
        when {
            mode == COMPACT && openness < .05f && side > 24 * d -> {
                val cy = closedHeight / 2f
                val rr = closedHeight / 2f - 3.5f * d
                val cx = side / 2 + 3 * d
                badge(c, cx, cy, rr - 4.5f * d, m.slot.type.code, 255)
                ring(c, cx, cy, rr, 2.2f * d, 255)
                drawText(c, rightText(), w - 14 * d, cy + 4.6f * d, 13f, accent, side, right = true)
            }
            mode == NOTICE && a > 0 -> drawNotice(c, m, w, h, a)
            mode == EXPANDED && a > 0 -> drawCard(c, m, w, a)
        }
    }

    private fun drawNotice(c: Canvas, m: ShiftMoment, w: Float, h: Float, a: Int) {
        val pad = 16 * d
        val s = 52 * d
        val cx = pad + s / 2
        val cy = h / 2
        if (noticeEnded) {
            fill.color = withAlpha(0xFF30D158.toInt(), a)
            c.drawCircle(cx, cy, s / 2 - 2 * d, fill)
            ring.style = Paint.Style.STROKE
            ring.strokeWidth = 3 * d
            ring.color = withAlpha(Color.BLACK, a)
            path.reset()
            path.moveTo(pad + s * .3f, cy + s * .02f)
            path.lineTo(pad + s * .44f, cy + s * .16f)
            path.lineTo(pad + s * .7f, cy - s * .12f)
            c.drawPath(path, ring)
        } else {
            badge(c, cx, cy, s / 2 - 2 * d, m.slot.type.code, a)
        }
        val tx = pad + s + 12 * d
        val bw = 64 * d
        val bh = 32 * d
        val bx = w - bw - pad
        val by = (h - bh) / 2
        closeButton.set(bx - bh - 8 * d, by, bx - 8 * d, by + bh)
        fill.color = withAlpha(0xFF2C2C2E.toInt(), a)
        c.drawCircle(closeButton.centerX(), closeButton.centerY(), bh / 2, fill)
        ring.style = Paint.Style.STROKE
        ring.strokeWidth = 2 * d
        ring.color = withAlpha(0xCCFFFFFF.toInt(), a)
        val q = 6 * d
        c.drawLine(closeButton.centerX() - q, closeButton.centerY() - q, closeButton.centerX() + q, closeButton.centerY() + q, ring)
        c.drawLine(closeButton.centerX() - q, closeButton.centerY() + q, closeButton.centerX() + q, closeButton.centerY() - q, ring)
        val max = closeButton.left - 10 * d - tx
        val type = m.slot.type
        drawText(c, if (noticeEnded) "Turno finito" else "Turno iniziato", tx, h / 2 - 3 * d, 16f, withAlpha(Color.WHITE, a), max)
        drawText(
            c, "${type.name} · ${ShiftMath.formatTime(type.startMinute)}–${ShiftMath.formatTime(type.endMinute)}",
            tx, h / 2 + 17 * d, 13f, withAlpha(0xA6FFFFFF.toInt(), a * 65 / 100), max,
        )
        openButton.set(bx, by, bx + bw, by + bh)
        fill.color = withAlpha(0xFF0A84FF.toInt(), a)
        c.drawRoundRect(openButton, bh / 2, bh / 2, fill)
        drawText(c, "Apri", openButton.centerX(), openButton.centerY() + 5 * d, 14f, withAlpha(Color.WHITE, a), bw, center = true)
    }

    private fun drawCard(c: Canvas, m: ShiftMoment, w: Float, a: Int) {
        val pad = 16 * d
        val s = 48 * d
        val type = m.slot.type
        fill.color = withAlpha(accent, a * 15 / 100)
        c.drawCircle(pad + s / 2, pad + s / 2, s / 2, fill)
        badge(c, pad + s / 2, pad + s / 2, s / 2 - 8 * d, type.code, a)
        ring(c, pad + s / 2, pad + s / 2, s / 2 - 3.5f * d, 3 * d, a)
        val tx = pad + s + 12 * d
        val max = w - tx - pad
        val start = ShiftMath.formatTime(type.startMinute)
        val end = ShiftMath.formatTime(type.endMinute)
        drawText(c, type.name, tx, pad + 20 * d, 16f, withAlpha(Color.WHITE, a), max)
        val sub = when (m) {
            is ShiftMoment.Upcoming -> "Inizia alle $start · tra ${ShiftClock.formatCountdown(m.untilStart)}"
            is ShiftMoment.Running -> "In corso · finisce alle $end"
        }
        drawText(c, sub, tx, pad + 40 * d, 13f, withAlpha(0xA6FFFFFF.toInt(), a * 65 / 100), max)

        // Barra come YT Music: a sinistra il trascorso, a destra il rimanente.
        val by = pad + s + 24 * d
        val muted = withAlpha(0xB3FFFFFF.toInt(), a * 70 / 100)
        val (leftLabel, rightLabel) = when (m) {
            is ShiftMoment.Upcoming -> "ora" to start
            is ShiftMoment.Running -> ShiftClock.formatCountdown(m.elapsed) to "−" + ShiftClock.formatCountdown(m.left)
        }
        drawText(c, leftLabel, pad, by + 4 * d, 12f, muted, 44 * d)
        drawText(c, rightLabel, w - pad, by + 4 * d, 12f, muted, 52 * d, right = true)
        val x0 = pad + 48 * d
        val x1 = w - pad - 56 * d
        fill.color = withAlpha(Color.WHITE, a / 5)
        rect.set(x0, by - 2 * d, x1, by + 2 * d)
        c.drawRoundRect(rect, 2 * d, 2 * d, fill)
        fill.color = withAlpha(accent, a)
        rect.set(x0, by - 2 * d, x0 + (x1 - x0) * progress(), by + 2 * d)
        c.drawRoundRect(rect, 2 * d, 2 * d, fill)

        val yb = by + 22 * d
        val bh = 34 * d
        val bw = (w - 2 * pad - 10 * d) / 2
        hideButton.set(pad, yb, pad + bw, yb + bh)
        openButton.set(w - pad - bw, yb, w - pad, yb + bh)
        fill.color = withAlpha(0xFF2C2C2E.toInt(), a)
        c.drawRoundRect(hideButton, bh / 2, bh / 2, fill)
        fill.color = withAlpha(0xFF0A84FF.toInt(), a)
        c.drawRoundRect(openButton, bh / 2, bh / 2, fill)
        drawText(c, "Nascondi", hideButton.centerX(), hideButton.centerY() + 5 * d, 14f, withAlpha(Color.WHITE, a), bw, center = true)
        drawText(c, "Apri", openButton.centerX(), openButton.centerY() + 5 * d, 14f, withAlpha(Color.WHITE, a), bw, center = true)
    }

    /** Cerchio nel colore del turno con la sigla dentro. */
    private fun badge(c: Canvas, cx: Float, cy: Float, r: Float, code: String, a: Int) {
        fill.color = withAlpha(color, a)
        c.drawCircle(cx, cy, r, fill)
        val size = (r * 1.05f / d).coerceAtMost(18f) * if (code.length > 2) .75f else 1f
        drawText(
            c, code.take(3), cx, cy + size * d * .36f, size,
            withAlpha(if (luminance(color) > 160) Color.BLACK else Color.WHITE, a), r * 2, center = true,
        )
    }

    private fun ring(c: Canvas, cx: Float, cy: Float, rr: Float, stroke: Float, a: Int) {
        ring.style = Paint.Style.STROKE
        ring.strokeWidth = stroke
        ring.color = withAlpha(0x38FFFFFF, a)
        c.drawCircle(cx, cy, rr, ring)
        ring.color = withAlpha(accent, a)
        rect.set(cx - rr, cy - rr, cx + rr, cy + rr)
        c.drawArc(rect, -90f, 360 * progress(), false, ring)
    }

    private fun drawText(
        c: Canvas, t: String, x: Float, y: Float, sp: Float, color: Int, max: Float,
        right: Boolean = false, center: Boolean = false,
    ) {
        text.textSize = sp * d
        text.color = color
        text.textAlign = when {
            center -> Paint.Align.CENTER
            right -> Paint.Align.RIGHT
            else -> Paint.Align.LEFT
        }
        c.drawText(ellipsize(t, max), x, y, text)
    }

    private fun ellipsize(t: String, max: Float): String {
        if (text.measureText(t) <= max) return t
        var r = t
        while (r.length > 1 && text.measureText("$r…") > max) r = r.dropLast(1)
        return "$r…"
    }

    companion object {
        const val HIDDEN = 0
        const val COMPACT = 1
        const val NOTICE = 2
        const val EXPANDED = 3

        fun withAlpha(color: Int, a: Int): Int =
            (color and 0x00FFFFFF) or ((Color.alpha(color) * a.coerceIn(0, 255) / 255) shl 24)

        fun luminance(c: Int): Int = (Color.red(c) * 299 + Color.green(c) * 587 + Color.blue(c) * 114) / 1000

        fun blend(a: Int, b: Int, t: Float): Int = Color.rgb(
            (Color.red(a) + (Color.red(b) - Color.red(a)) * t).roundToInt(),
            (Color.green(a) + (Color.green(b) - Color.green(a)) * t).roundToInt(),
            (Color.blue(a) + (Color.blue(b) - Color.blue(a)) * t).roundToInt(),
        )
    }
}
