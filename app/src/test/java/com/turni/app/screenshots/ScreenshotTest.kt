package com.turni.app.screenshots

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.widget.FrameLayout
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceTheme
import androidx.glance.appwidget.ExperimentalGlanceRemoteViewsApi
import androidx.glance.appwidget.GlanceRemoteViews
import androidx.lifecycle.ViewModelProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import com.turni.app.TurniApp
import com.turni.app.data.Rotation
import com.turni.app.share.MonthImage
import com.turni.app.ui.MainActivity
import com.turni.app.ui.MainViewModel
import com.turni.app.widget.WidgetContent
import com.turni.app.widget.WidgetDay
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.LocalDate
import java.time.YearMonth

/** Foto delle schermate con dati di esempio. Gira solo con -Pscreenshots. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w392dp-h900dp-port-xxhdpi")
@OptIn(ExperimentalRoborazziApi::class)
class ScreenshotTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private val out = File("build/screens").apply { mkdirs() }
    private val app get() = rule.activity.application as TurniApp

    private fun seed() = runBlocking {
        val repo = app.repository
        val month = YearMonth.now()
        val rotation = Rotation(name = "Ciclo 8 giorni", steps = "1,1,2,2,3,3,4,4")
        repo.saveRotation(rotation)
        repo.applyRotation(rotation, month.atDay(1).minusDays(7), 50)
        val today = LocalDate.now()
        repo.setDay(today.plusDays(3), 2, "Cambio turno con Marco", 90)
        repo.setDay(today.plusDays(5), 3, "", 60)
    }

    private fun waitForShifts() {
        rule.waitUntil(10_000) { rule.onAllNodesWithText("Mattina").fetchSemanticsNodes().isNotEmpty() }
        rule.waitForIdle()
    }

    private fun shot(name: String) = rule.onRoot().captureRoboImage("build/screens/$name.png")

    private fun tab(label: String) {
        rule.onNodeWithText(label).performClick()
        rule.waitForIdle()
    }

    @Test
    fun appScreens() {
        seed()
        waitForShifts()
        shot("1-calendario")

        rule.onNodeWithContentDescription("Condividi").performClick()
        rule.waitForIdle()
        captureScreenRoboImage("build/screens/2-condividi.png")
        rule.onNodeWithText("Chiudi").performClick()
        rule.waitForIdle()

        // Immagine che si manda alla famiglia
        val vm = ViewModelProvider(rule.activity)[MainViewModel::class.java]
        savePng(MonthImage.draw(vm.monthShare()), "3-immagine-condivisa")

        tab("Turni")
        shot("4-tipi-di-turno")
        tab("Rotazioni")
        shot("5-rotazioni")
        tab("Altro")
        shot("6-altro")
    }

    @OptIn(ExperimentalGlanceRemoteViewsApi::class)
    @Test
    fun widget() {
        seed()
        waitForShifts()
        try {
            val context = rule.activity
            val days = runBlocking {
                val types = app.repository.allShiftTypes().associateBy { it.id }
                val today = LocalDate.now()
                app.repository.schedule(today, today.plusDays(6)).map { (date, entry) ->
                    WidgetDay(date, entry?.shiftTypeId?.let { types[it] }, !entry?.note.isNullOrEmpty())
                }
            }
            val size = DpSize(300.dp, 220.dp)
            val result = runBlocking {
                GlanceRemoteViews().compose(context, size) { GlanceTheme { WidgetContent(days) } }
            }
            val parent = FrameLayout(context)
            val view = result.remoteViews.apply(context, parent)
            val density = context.resources.displayMetrics.density
            val w = (size.width.value * density).toInt()
            val h = (size.height.value * density).toInt()
            view.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY))
            view.layout(0, 0, w, h)
            val pad = (24 * density).toInt()
            val bmp = Bitmap.createBitmap(w + 2 * pad, h + 2 * pad, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            canvas.drawColor(0xFF3A5A78.toInt()) // sfondo tipo schermata home
            canvas.translate(pad.toFloat(), pad.toFloat())
            view.draw(canvas)
            savePng(bmp, "7-widget")
        } catch (e: Throwable) {
            File(out, "7-widget-errore.txt").writeText(e.stackTraceToString())
        }
    }

    private fun savePng(bitmap: Bitmap, name: String) {
        File(out, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
