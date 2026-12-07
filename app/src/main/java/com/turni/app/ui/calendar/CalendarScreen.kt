package com.turni.app.ui.calendar

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.turni.app.data.DayEntry
import com.turni.app.data.ShiftType
import com.turni.app.domain.CalendarMath
import com.turni.app.domain.MonthStats
import com.turni.app.domain.ShiftMath
import com.turni.app.share.MonthShare
import com.turni.app.share.Sharing
import com.turni.app.ui.MainViewModel
import com.turni.app.ui.common.ShiftBadge
import com.turni.app.ui.common.onColor
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

private val ITALIAN = Locale.ITALIAN
private val WEEKDAYS = listOf("L", "M", "M", "G", "V", "S", "D")

/** Pennello attivo: null = nessuno (tocco apre il giorno), ERASER = cancella turno. */
private const val ERASER = -1L

@Composable
fun CalendarScreen(vm: MainViewModel, modifier: Modifier = Modifier) {
    val month by vm.month.collectAsStateWithLifecycle()
    val days by vm.gridDays.collectAsStateWithLifecycle()
    val types by vm.shiftTypes.collectAsStateWithLifecycle()
    val stats by vm.monthStats.collectAsStateWithLifecycle()
    val soon by vm.todayAndTomorrow.collectAsStateWithLifecycle()
    var sharing by remember { mutableStateOf(false) }
    val typesById = remember(types) { types.associateBy { it.id } }

    var brush by rememberSaveable { mutableStateOf<Long?>(null) }
    var openDay by remember { mutableStateOf<LocalDate?>(null) }

    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        TodayCard(soon, typesById)
        MonthHeader(month, stats, vm::previousMonth, vm::nextMonth, vm::goToToday) { sharing = true }
        MonthGrid(
            month = month,
            days = days,
            types = typesById,
            onSwipeLeft = vm::nextMonth,
            onSwipeRight = vm::previousMonth,
            onDayClick = { date ->
                when (val b = brush) {
                    null -> openDay = date
                    ERASER -> vm.setShift(date, null)
                    else -> vm.setShift(date, b)
                }
            },
        )
        BrushBar(types, brush) { brush = if (brush == it) null else it }
        StatsCard(stats, types)
        Spacer(Modifier.height(16.dp))
    }

    openDay?.let { date ->
        DayDialog(
            date = date,
            entry = days[date],
            types = types,
            onSave = { typeId, note, extra -> vm.setDay(date, typeId, note, extra) },
            onDismiss = { openDay = null },
        )
    }
    if (sharing) {
        ShareDialog(onDismiss = { sharing = false }, share = { vm.monthShare() })
    }
}

@Composable
private fun TodayCard(soon: Map<LocalDate, DayEntry>, types: Map<Long, ShiftType>) {
    val today = LocalDate.now()
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            listOf("Oggi" to today, "Domani" to today.plusDays(1)).forEachIndexed { i, (label, date) ->
                val type = soon[date]?.shiftTypeId?.let { types[it] }
                Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                    if (type != null) ShiftBadge(type, size = 40.dp)
                    else Box(
                        Modifier.size(40.dp).background(MaterialTheme.colorScheme.surface.copy(alpha = 0.5f), RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center,
                    ) { Text("–") }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            label,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f),
                        )
                        Text(
                            type?.name ?: "Libero",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1,
                        )
                        if (type != null && !type.isOff) {
                            Text(
                                "${ShiftMath.formatTime(type.startMinute)}–${ShiftMath.formatTime(type.endMinute)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }
                }
                if (i == 0) Spacer(Modifier.width(8.dp))
            }
        }
    }
}

@Composable
private fun ShareDialog(onDismiss: () -> Unit, share: () -> MonthShare) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Condividi il mese") },
        text = {
            Column {
                ShareOption("Immagine", "Il calendario colorato, da mandare su WhatsApp") {
                    Sharing.shareImage(context, share())
                    onDismiss()
                }
                ShareOption("Testo", "L'elenco dei turni, giorno per giorno") {
                    Sharing.shareText(context, Sharing.text(share()))
                    onDismiss()
                }
                ShareOption("File calendario (.ics)", "Si apre in Google Calendar o nel calendario dell'iPhone") {
                    Sharing.shareIcs(context, share())
                    onDismiss()
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Chiudi") } },
    )
}

@Composable
private fun ShareOption(title: String, subtitle: String, onClick: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 8.dp),
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun MonthHeader(
    month: YearMonth,
    stats: MonthStats,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onToday: () -> Unit,
    onShare: () -> Unit,
) {
    val name = month.month.getDisplayName(TextStyle.FULL_STANDALONE, ITALIAN).replaceFirstChar { it.titlecase(ITALIAN) }
    Row(
        Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 12.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onPrev) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Mese precedente")
        }
        Column(Modifier.weight(1f).clickable(onClick = onToday), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                "$name ${month.year}",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )
            Text(
                "${ShiftMath.formatHours(stats.totalMinutes)} ore · ${stats.workedDays} giorni",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        IconButton(onClick = onNext) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Mese successivo")
        }
        IconButton(onClick = onShare) {
            Icon(Icons.Filled.Share, contentDescription = "Condividi")
        }
    }
}

@Composable
private fun MonthGrid(
    month: YearMonth,
    days: Map<LocalDate, DayEntry>,
    types: Map<Long, ShiftType>,
    onSwipeLeft: () -> Unit,
    onSwipeRight: () -> Unit,
    onDayClick: (LocalDate) -> Unit,
) {
    val grid = remember(month) { CalendarMath.grid(month) }
    val today = LocalDate.now()
    Column(
        Modifier
            .padding(horizontal = 8.dp)
            .pointerInput(Unit) {
                var total = 0f
                detectHorizontalDragGestures(
                    onDragStart = { total = 0f },
                    onDragEnd = {
                        if (total < -120f) onSwipeLeft() else if (total > 120f) onSwipeRight()
                    },
                ) { _, delta -> total += delta }
            },
    ) {
        Row(Modifier.fillMaxWidth()) {
            WEEKDAYS.forEachIndexed { i, d ->
                Text(
                    d,
                    modifier = Modifier.weight(1f).padding(vertical = 4.dp),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (i >= 5) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        grid.chunked(7).forEach { week ->
            Row(Modifier.fillMaxWidth()) {
                week.forEach { date ->
                    val entry = days[date]
                    DayCell(
                        date = date,
                        inMonth = YearMonth.from(date) == month,
                        isToday = date == today,
                        type = entry?.shiftTypeId?.let { types[it] },
                        hasNote = !entry?.note.isNullOrEmpty(),
                        hasExtra = (entry?.extraMinutes ?: 0) > 0,
                        onClick = { onDayClick(date) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun DayCell(
    date: LocalDate,
    inMonth: Boolean,
    isToday: Boolean,
    type: ShiftType?,
    hasNote: Boolean,
    hasExtra: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(10.dp)
    val weekend = date.dayOfWeek.value >= 6
    val bg = type?.let { Color(it.color) }
        ?: if (weekend) MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.35f)
        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    val fg = type?.let { onColor(bg) } ?: MaterialTheme.colorScheme.onSurface
    Box(
        modifier
            .aspectRatio(0.8f)
            .padding(2.dp)
            .alpha(if (inMonth) 1f else 0.35f)
            .background(bg, shape)
            .then(
                if (isToday) Modifier.border(BorderStroke(2.dp, MaterialTheme.colorScheme.primary), shape)
                else Modifier,
            )
            .clip(shape)
            .clickable(onClick = onClick),
    ) {
        Text(
            date.dayOfMonth.toString(),
            color = fg,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
            modifier = Modifier.align(Alignment.TopStart).padding(start = 4.dp, top = 2.dp),
        )
        if (type != null) {
            Text(
                type.code,
                color = fg,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.Center).padding(top = 6.dp),
                maxLines = 1,
            )
        }
        if (hasExtra) {
            Text(
                "+",
                color = fg,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.BottomEnd).padding(end = 4.dp, bottom = 1.dp),
            )
        }
        if (hasNote) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .size(6.dp)
                    .background(fg, CircleShape),
            )
        }
    }
}

@Composable
private fun BrushBar(types: List<ShiftType>, brush: Long?, onSelect: (Long) -> Unit) {
    Column(Modifier.padding(top = 12.dp)) {
        Text(
            if (brush == null) "Tocca un giorno per aprirlo, o scegli un turno per assegnarlo a più giorni"
            else "Tocca i giorni per assegnare. Tocca di nuovo il turno per smettere.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(types, key = { it.id }) { t ->
                FilterChip(
                    selected = brush == t.id,
                    onClick = { onSelect(t.id) },
                    label = { Text(t.name) },
                    leadingIcon = { ShiftBadge(t, size = 22.dp) },
                )
            }
            item {
                FilterChip(
                    selected = brush == ERASER,
                    onClick = { onSelect(ERASER) },
                    label = { Text("Cancella") },
                )
            }
        }
    }
}

@Composable
private fun StatsCard(stats: MonthStats, types: List<ShiftType>) {
    Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    ShiftMath.formatHours(stats.totalMinutes),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.width(8.dp))
                Text("ore nel mese", style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.weight(1f))
                Text("${stats.workedDays} giorni lavorati", style = MaterialTheme.typography.bodyMedium)
            }
            if (stats.extraMinutes > 0) {
                Text(
                    "di cui ${ShiftMath.formatHours(stats.extraMinutes)} di straordinario",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            val used = types.filter { (stats.countByType[it.id] ?: 0) > 0 }
            if (used.isNotEmpty()) {
                HorizontalDivider(Modifier.padding(vertical = 12.dp))
                used.forEach { t ->
                    val count = stats.countByType[t.id] ?: 0
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ShiftBadge(t, size = 24.dp)
                        Spacer(Modifier.width(10.dp))
                        Text(t.name, modifier = Modifier.weight(1f))
                        Text(
                            if (t.isOff) "$count" else "$count · ${ShiftMath.formatHours(count * t.workedMinutes)} h",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
        }
    }
}
