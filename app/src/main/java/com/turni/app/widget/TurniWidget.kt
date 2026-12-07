package com.turni.app.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalSize
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.turni.app.TurniApp
import com.turni.app.data.ShiftType
import com.turni.app.domain.ShiftMath
import com.turni.app.ui.MainActivity
import com.turni.app.ui.common.onColor
import java.time.LocalDate
import java.time.format.TextStyle as DayStyle
import java.util.Locale

/** Una riga del widget: un giorno e il suo turno (se c'è). */
internal data class WidgetDay(val date: LocalDate, val type: ShiftType?, val hasNote: Boolean)

/** Widget per la schermata home: oggi e i prossimi giorni. */
class TurniWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repo = (context.applicationContext as TurniApp).repository
        val today = LocalDate.now()
        val types = repo.allShiftTypes().associateBy { it.id }
        val days = repo.schedule(today, today.plusDays(MAX_DAYS - 1L)).map { (date, entry) ->
            WidgetDay(date, entry?.shiftTypeId?.let { types[it] }, !entry?.note.isNullOrEmpty())
        }
        provideContent {
            GlanceTheme { WidgetContent(days) }
        }
    }

    companion object {
        private const val MAX_DAYS = 7

        suspend fun refresh(context: Context) = TurniWidget().updateAll(context)
    }
}

class TurniWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TurniWidget()
}

@Composable
internal fun WidgetContent(days: List<WidgetDay>) {
    val size = LocalSize.current
    // Quante righe stanno nell'altezza del widget (intestazione ~32dp, riga ~34dp).
    val rows = ((size.height.value - 40f) / 34f).toInt().coerceIn(1, days.size)
    Column(
        GlanceModifier
            .fillMaxSize()
            .background(GlanceTheme.colors.widgetBackground)
            .cornerRadius(20.dp)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .clickable(actionStartActivity<MainActivity>()),
    ) {
        Text(
            "Turni",
            style = TextStyle(
                color = GlanceTheme.colors.primary,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
            ),
        )
        Spacer(GlanceModifier.height(6.dp))
        days.take(rows).forEachIndexed { i, day -> DayRow(day, i) }
    }
}

@Composable
private fun DayRow(day: WidgetDay, index: Int) {
    val label = when (index) {
        0 -> "Oggi"
        1 -> "Domani"
        else -> day.date.dayOfWeek.getDisplayName(DayStyle.SHORT, Locale.ITALIAN)
            .replaceFirstChar { it.titlecase(Locale.ITALIAN) } + " ${day.date.dayOfMonth}"
    }
    Row(
        GlanceModifier.fillMaxWidth().height(34.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            style = TextStyle(
                color = GlanceTheme.colors.onSurfaceVariant,
                fontSize = 13.sp,
                fontWeight = if (index == 0) FontWeight.Bold else FontWeight.Normal,
            ),
            modifier = GlanceModifier.width(64.dp),
        )
        val type = day.type
        if (type == null) {
            Text(
                "—",
                style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 13.sp),
            )
        } else {
            val bg = Color(type.color)
            Box(
                GlanceModifier.size(26.dp).background(bg).cornerRadius(7.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    type.code,
                    style = TextStyle(
                        color = ColorProvider(onColor(bg)),
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                    ),
                )
            }
            Spacer(GlanceModifier.width(8.dp))
            Text(
                if (type.isOff) type.name
                else "${type.name}  ${ShiftMath.formatTime(type.startMinute)}–${ShiftMath.formatTime(type.endMinute)}",
                style = TextStyle(
                    color = GlanceTheme.colors.onSurface,
                    fontSize = 13.sp,
                    fontWeight = if (index == 0) FontWeight.Bold else FontWeight.Normal,
                ),
                maxLines = 1,
            )
        }
        if (day.hasNote) {
            Text(" •", style = TextStyle(color = GlanceTheme.colors.primary, fontSize = 13.sp))
        }
    }
}
