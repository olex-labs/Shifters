package com.turni.app.ui.shifts

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.turni.app.data.ShiftType
import com.turni.app.domain.ShiftMath
import com.turni.app.ui.common.ColorDot
import com.turni.app.ui.common.ShiftPalette

@Composable
fun ShiftTypeDialog(
    initial: ShiftType,
    onSave: (ShiftType) -> Unit,
    onDelete: (() -> Unit)?,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf(initial.name) }
    var code by remember { mutableStateOf(initial.code) }
    var color by remember { mutableIntStateOf(initial.color) }
    var start by remember { mutableIntStateOf(initial.startMinute) }
    var end by remember { mutableIntStateOf(initial.endMinute) }
    var breakText by remember { mutableStateOf(if (initial.breakMinutes > 0) initial.breakMinutes.toString() else "") }
    var isOff by remember { mutableStateOf(initial.isOff) }
    var pickingStart by remember { mutableStateOf<Boolean?>(null) }

    val valid = name.isNotBlank() && code.isNotBlank()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id == 0L) "Nuovo turno" else "Modifica turno") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nome") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it.take(3).uppercase() },
                    label = { Text("Sigla (max 3 lettere)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                )
                Text("Colore", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 12.dp))
                Row(
                    Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ShiftPalette.forEach { c ->
                        ColorDot(
                            c,
                            Modifier
                                .then(
                                    if (c == color) Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                    else Modifier.border(1.dp, Color.Transparent, CircleShape),
                                )
                                .clickable { color = c },
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                    Text("Giorno libero (non conta nelle ore)", modifier = Modifier.weight(1f))
                    Switch(checked = isOff, onCheckedChange = { isOff = it })
                }
                if (!isOff) {
                    Row(Modifier.padding(top = 8.dp)) {
                        OutlinedButton(onClick = { pickingStart = true }, modifier = Modifier.weight(1f)) {
                            Text("Inizio ${ShiftMath.formatTime(start)}")
                        }
                        Spacer(Modifier.width(8.dp))
                        OutlinedButton(onClick = { pickingStart = false }, modifier = Modifier.weight(1f)) {
                            Text("Fine ${ShiftMath.formatTime(end)}")
                        }
                    }
                    OutlinedTextField(
                        value = breakText,
                        onValueChange = { v -> breakText = v.filter { it.isDigit() }.take(3) },
                        label = { Text("Pausa (minuti)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    )
                    val brk = breakText.toIntOrNull() ?: 0
                    Text(
                        "Ore lavorate: ${ShiftMath.formatHours(ShiftMath.workedMinutes(start, end, brk))}" +
                            if (end <= start) " (passa la mezzanotte)" else "",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
                if (onDelete != null) {
                    TextButton(onClick = onDelete, modifier = Modifier.padding(top = 8.dp)) {
                        Text("Elimina turno", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = valid,
                onClick = {
                    onSave(
                        initial.copy(
                            name = name.trim(),
                            code = code.trim(),
                            color = color,
                            startMinute = start,
                            endMinute = end,
                            breakMinutes = if (isOff) 0 else breakText.toIntOrNull() ?: 0,
                            isOff = isOff,
                        ),
                    )
                },
            ) { Text("Salva") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annulla") } },
    )

    pickingStart?.let { isStart ->
        TimeDialog(
            initialMinute = if (isStart) start else end,
            onConfirm = { m -> if (isStart) start = m else end = m; pickingStart = null },
            onDismiss = { pickingStart = null },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimeDialog(initialMinute: Int, onConfirm: (Int) -> Unit, onDismiss: () -> Unit) {
    val state = rememberTimePickerState(
        initialHour = initialMinute / 60,
        initialMinute = initialMinute % 60,
        is24Hour = true,
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        text = { TimeInput(state) },
        confirmButton = { TextButton(onClick = { onConfirm(state.hour * 60 + state.minute) }) { Text("OK") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annulla") } },
    )
}
