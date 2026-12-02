package com.turni.app.ui.calendar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.turni.app.data.DayEntry
import com.turni.app.data.ShiftType
import com.turni.app.domain.ShiftMath
import com.turni.app.ui.common.ShiftBadge
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val DAY_FORMAT = DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.ITALIAN)

@Composable
fun DayDialog(
    date: LocalDate,
    entry: DayEntry?,
    types: List<ShiftType>,
    onShift: (Long?) -> Unit,
    onNote: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var selected by remember(date) { mutableStateOf(entry?.shiftTypeId) }
    var note by remember(date) { mutableStateOf(entry?.note.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(date.format(DAY_FORMAT).replaceFirstChar { it.titlecase(Locale.ITALIAN) }) },
        text = {
            Column {
                Text("Turno", style = MaterialTheme.typography.labelLarge)
                Row(
                    Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(selected = selected == null, onClick = { selected = null }, label = { Text("Nessuno") })
                    types.forEach { t ->
                        FilterChip(
                            selected = selected == t.id,
                            onClick = { selected = t.id },
                            label = { Text(t.name) },
                            leadingIcon = { ShiftBadge(t, size = 22.dp) },
                        )
                    }
                }
                types.firstOrNull { it.id == selected }?.takeIf { !it.isOff }?.let { t ->
                    Text(
                        "${ShiftMath.formatTime(t.startMinute)} – ${ShiftMath.formatTime(t.endMinute)} · ${ShiftMath.formatHours(t.workedMinutes)} h",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Nota") },
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                    minLines = 2,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (selected != entry?.shiftTypeId) onShift(selected)
                if (note.trim() != entry?.note.orEmpty()) onNote(note)
                onDismiss()
            }) { Text("Salva") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annulla") } },
    )
}
