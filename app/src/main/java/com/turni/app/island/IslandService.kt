package com.turni.app.island

import android.accessibilityservice.AccessibilityService
import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Intent
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.graphics.Rect
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.GestureDetector
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import com.turni.app.TurniApp
import com.turni.app.domain.ShiftClock
import com.turni.app.domain.ShiftMoment
import com.turni.app.domain.ShiftSlot
import com.turni.app.ui.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalDateTime
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * L'isola dei turni: una pillola nera attorno alla fotocamera, sopra tutte le app.
 * Prima del turno mostra il conto alla rovescia, durante il turno quanto manca alla fine.
 * Avvisa con una vibrazione quando il turno inizia e quando finisce.
 * Tocco: card con barra e pulsanti; scorrimento in su: nascosta fino alla fase successiva.
 * Non legge lo schermo: disegna solo i turni salvati nell'app.
 */
class IslandService : AccessibilityService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var wm: WindowManager
    private lateinit var lp: WindowManager.LayoutParams
    private lateinit var view: IslandView
    private var anim: ValueAnimator? = null
    private var live = false

    private val hole = Rect()
    private var screenWidth = 0
    private var statusBar = 0
    private var openHeight = 0
    private val d get() = resources.displayMetrics.density

    private var slots: List<ShiftSlot> = emptyList()
    private var slotsDay: LocalDate? = null
    private var last: ShiftMoment? = null
    private var dismissed: String? = null
    private var timerJob: Job? = null
    private var appVisible = false

    @SuppressLint("ClickableViewAccessibility")
    override fun onServiceConnected() {
        wm = getSystemService(WindowManager::class.java)
        measure()
        view = IslandView(this)
        val gestures = GestureDetector(this, object : GestureDetector.SimpleOnGestureListener() {
            override fun onDown(e: MotionEvent) = true

            // Primo tocco: si apre la card; secondo tocco (o "Apri"): apre l'app.
            override fun onSingleTapUp(e: MotionEvent): Boolean {
                when (view.mode) {
                    IslandView.COMPACT -> expand()
                    IslandView.EXPANDED -> if (view.hideButton.contains(e.x, e.y)) dismiss() else openApp()
                    IslandView.NOTICE -> if (view.closeButton.contains(e.x, e.y)) afterNotice() else openApp()
                }
                return true
            }

            override fun onLongPress(e: MotionEvent) {
                if (view.mode == IslandView.COMPACT) expand()
            }

            override fun onFling(a: MotionEvent?, b: MotionEvent, vx: Float, vy: Float): Boolean {
                if (vy < -300 * d || (a != null && a.y - b.y > 24 * d)) {
                    dismiss()
                    return true
                }
                return false
            }
        })
        view.setOnTouchListener { _, e -> gestures.onTouchEvent(e) }
        lp = WindowManager.LayoutParams(
            1, 1, WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT,
        )
        lp.gravity = Gravity.TOP or Gravity.START
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
        view.visibility = View.GONE
        wm.addView(view, lp)
        live = true
        running.value = true
        scope.launch { IslandSignals.appVisible.collect { appVisible = it; shape() } }
        scope.launch { IslandSignals.changed.collect { reload(); tick() } }
        scope.launch {
            while (true) {
                if (slotsDay != LocalDate.now()) reload()
                tick()
                // Più spesso quando si vede un conto alla rovescia, di rado a riposo.
                delay(if (last != null) 15_000L else 60_000L)
            }
        }
    }

    /** Rilegge dal database i turni da ieri (notte che passa la mezzanotte) a dopodomani. */
    private suspend fun reload() {
        val repo = (applicationContext as TurniApp).repository
        val today = LocalDate.now()
        slots = runCatching {
            withContext(Dispatchers.IO) {
                val types = repo.allShiftTypes().associateBy { it.id }
                ShiftClock.slots(
                    repo.schedule(today.minusDays(1), today.plusDays(2))
                        .map { (date, entry) -> date to entry?.shiftTypeId?.let { types[it] } },
                )
            }
        }.getOrElse { slots }
        slotsDay = today
    }

    private fun tick() {
        val clock = LocalDateTime.now()
        val now = ShiftClock.moment(slots, clock)
        val before = last
        last = now
        when {
            // Il turno che si vedeva è appena iniziato.
            before is ShiftMoment.Upcoming && now is ShiftMoment.Running && now.slot.key == before.slot.key -> {
                view.moment = now
                notice(ended = false)
            }
            // Il turno in corso è finito davvero (non solo modificato nell'app).
            before is ShiftMoment.Running && (now !is ShiftMoment.Running || now.slot.key != before.slot.key) &&
                !clock.isBefore(before.slot.end.minusMinutes(1)) -> {
                view.moment = before
                notice(ended = true)
            }
            view.mode == IslandView.NOTICE -> Unit // l'avviso resta il suo tempo
            now == null -> {
                view.moment = null
                setMode(IslandView.HIDDEN)
            }
            else -> {
                view.moment = now
                when {
                    phaseKey(now) == dismissed -> setMode(IslandView.HIDDEN)
                    view.mode == IslandView.HIDDEN -> setMode(IslandView.COMPACT)
                    else -> shape()
                }
            }
        }
    }

    private fun phaseKey(m: ShiftMoment) = m.slot.key + if (m is ShiftMoment.Running) ":corso" else ":prima"

    private fun notice(ended: Boolean) {
        view.noticeEnded = ended
        setMode(IslandView.NOTICE)
        if (!appVisible) vibrate()
        restartTimer(NOTICE_MS) { afterNotice() }
    }

    /** Dopo l'avviso: torna al conto alla rovescia (se c'è) o sparisce. */
    private fun afterNotice() {
        timerJob?.cancel()
        val now = last
        view.moment = now
        setMode(if (now == null || phaseKey(now) == dismissed) IslandView.HIDDEN else IslandView.COMPACT)
    }

    private fun expand() {
        if (view.moment == null) return
        setMode(IslandView.EXPANDED)
        vibrate()
        restartTimer(EXPANDED_MS) { if (view.mode == IslandView.EXPANDED) setMode(IslandView.COMPACT) }
    }

    /** Scorrimento in su o "Nascondi": nascosta fino alla fase successiva del turno. */
    private fun dismiss() {
        last?.let { dismissed = phaseKey(it) }
        setMode(IslandView.HIDDEN)
    }

    private fun openApp() {
        setMode(if (last != null && last?.let(::phaseKey) != dismissed) IslandView.COMPACT else IslandView.HIDDEN)
        val i = Intent(this, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        runCatching { startActivity(i) }
    }

    private fun restartTimer(ms: Long, block: () -> Unit) {
        timerJob?.cancel()
        timerJob = scope.launch {
            delay(ms)
            block()
        }
    }

    private fun setMode(m: Int) {
        if (m == IslandView.HIDDEN || m == IslandView.COMPACT) timerJob?.cancel()
        view.mode = m
        shape()
    }

    /** Dove sta la fotocamera in alto: la pillola la circonda. */
    private fun measure() {
        var top: Rect? = null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val m = wm.maximumWindowMetrics
            screenWidth = m.bounds.width()
            top = m.windowInsets.displayCutout?.boundingRectTop
        } else {
            screenWidth = resources.displayMetrics.widthPixels
        }
        val r = if (top == null || top.isEmpty) {
            Rect(screenWidth / 2 - (9 * d).toInt(), (10 * d).toInt(), screenWidth / 2 + (9 * d).toInt(), (28 * d).toInt())
        } else {
            top
        }
        val radius = max((6 * d).toInt(), r.width() / 2)
        val cy = r.bottom - radius
        hole.set(r.centerX() - radius, cy - radius, r.centerX() + radius, cy + radius)
        @SuppressLint("DiscouragedApi", "InternalInsetResource")
        val id = resources.getIdentifier("status_bar_height", "dimen", "android")
        statusBar = if (id > 0) resources.getDimensionPixelSize(id) else (34 * d).toInt()
        statusBar = max(statusBar, hole.bottom + (6 * d).toInt())
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        if (!live) return
        measure()
        shape(now = true)
    }

    private fun closedHeight(): Int =
        min((40 * d).toInt(), max(hole.height() + (8 * d).toInt(), (statusBar * .66f).roundToInt()))

    /** Porta la pillola alla forma del suo modo, con una molla. */
    private fun shape(now: Boolean = false) {
        if (!live) return
        val landscape = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        val m = if (appVisible || landscape) IslandView.HIDDEN else view.mode
        val gap = hole.width() + (16 * d).toInt()
        val closed = closedHeight()
        val margin = (28 * d).toInt()
        val target = when (m) {
            IslandView.COMPACT -> intArrayOf(gap + 2 * max(closed + (6 * d).toInt(), (view.rightWidth() + 22 * d).toInt()), closed)
            IslandView.NOTICE -> intArrayOf(screenWidth - margin, (84 * d).toInt())
            IslandView.EXPANDED -> intArrayOf(screenWidth - margin, (156 * d).toInt())
            else -> intArrayOf(gap, closed)
        }
        if (m == IslandView.NOTICE || m == IslandView.EXPANDED) openHeight = target[1]
        val shown = view.visibility == View.VISIBLE
        val from = if (shown) intArrayOf(lp.width, lp.height) else intArrayOf(gap, closed)
        if (m != IslandView.HIDDEN) view.visibility = View.VISIBLE else if (!shown) return
        if (from[0] == target[0] && from[1] == target[1] && !now) {
            view.invalidate()
            return
        }
        anim?.cancel()
        if (now) {
            apply(target[0], target[1], closed)
            if (m == IslandView.HIDDEN) view.visibility = View.GONE
            return
        }
        val big = target[1] > closed || from[1] > closed
        anim = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = if (m == IslandView.HIDDEN) 260L else if (big) 520L else 320L
            interpolator = if (m == IslandView.HIDDEN) DecelerateInterpolator() else OvershootInterpolator(if (big) 1.2f else .8f)
            addUpdateListener {
                val t = it.animatedValue as Float
                apply((from[0] + (target[0] - from[0]) * t).toInt(), (from[1] + (target[1] - from[1]) * t).toInt(), closed)
                if (m == IslandView.HIDDEN && t >= 1f) view.visibility = View.GONE
            }
            start()
        }
    }

    private fun apply(w: Int, h: Int, closed: Int) {
        val top = max(0, hole.centerY() - closed / 2 - (3 * d).toInt())
        lp.width = max(1, w)
        lp.height = max(1, h)
        lp.x = hole.centerX() - lp.width / 2
        // Aperta: scende sotto la barra di stato, staccata dai bordi, come una card.
        val k = ((h - closed) / max(1, openHeight - closed).toFloat()).coerceIn(0f, 1f)
        lp.y = (top + k * (statusBar + 4 * d - top)).roundToInt()
        view.holeWidth = hole.width() + (16 * d).toInt()
        view.closedHeight = closed
        view.openness = k
        runCatching { wm.updateViewLayout(view, lp) }
        view.invalidate()
    }

    private fun vibrate() {
        runCatching {
            val v = getSystemService(Vibrator::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                v.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK))
            } else {
                v.vibrate(VibrationEffect.createOneShot(10, VibrationEffect.DEFAULT_AMPLITUDE))
            }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        live = false
        running.value = false
        anim?.cancel()
        scope.cancel()
        if (::view.isInitialized) runCatching { wm.removeView(view) }
        super.onDestroy()
    }

    companion object {
        private const val NOTICE_MS = 6_000L
        private const val EXPANDED_MS = 6_000L

        /** True mentre l'isola è attiva in Accessibilità. */
        val running = MutableStateFlow(false)
    }
}

/** Segnali dall'app all'isola (stesso processo). */
object IslandSignals {
    /** True mentre l'app è sullo schermo: lì l'isola si toglie di mezzo. */
    val appVisible = MutableStateFlow(false)

    /** I turni sono cambiati: l'isola li rilegge subito. */
    val changed = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
}
