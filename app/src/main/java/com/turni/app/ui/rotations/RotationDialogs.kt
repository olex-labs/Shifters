package com.turni.app.ui.rotations

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.turni.app.data.Rotation
import com.turni.app.data.ShiftType
import com.turni.app.domain.Rotations
import com.turni.app.ui.common.ShiftBadge
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun RotationEditorDialog(
    initial: Rotation,
    types: List<ShiftType>,
    onSave: (Rotation) -> Unit,
    onDelete: (() -> Unit)?,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf(initial.name) }
    val steps = remember { mutableStateListOf<Long?>().apply { addAll(Rotations.decode(initial.steps)) } }
    val typesById = remember(types) { types.associateBy { it.id } }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id == 0L) "Nuova rotazione" else "Modifica rotazione") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nome") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    "Sequenza (${steps.size} giorni)",
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(top = 12.dp),
                )
                if (steps.isEmpty()) {
                    Text(
                        "Aggiungi i giorni nell'ordine toccando i turni qui sotto.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                } else {
                    StepsRow(steps.toList(), typesById, Modifier.padding(vertical = 8.dp), size = 28.dp)
                }
                Text("Aggiungi giorno", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 8.dp))
                Row(
                    Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    types.forEach { t ->
                        AssistChip(
                            onClick = { steps.add(t.id) },
                            label = { Text(t.name) },
                            leadingIcon = { ShiftBadge(t, size = 22.dp) },
                        )
                    }
                    AssistChip(onClick = { steps.add(null) }, label = { Text("Vuoto") })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { steps.removeLastOrNull() }, enabled = steps.isNotEmpty()) {
                        Text("Togli ultimo")
                    }
                    TextButton(onClick = { steps.clear() }, enabled = steps.isNotEmpty()) { Text("Svuota") }
                }
                if (onDelete != null) {
                    TextButton(onClick = onDelete) {
                        Text("Elimina rotazione", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank() && steps.isNotEmpty(),
                onClick = { onSave(initial.copy(name = name.trim(), steps = Rotations.encode(steps.toList()))) },
            ) { Text("Salva") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annulla") } },
    )
}

private val DATE_FORMAT = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ITALIAN)

private enum class Span(val label: String) { Weeks("Settimane"), Months("Mesi"), Cycles("Cicli") }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ApplyRotationDialog(
    rotation: Rotation,
    onApply: (LocalDate, Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val cycleLength = remember(rotation) { Rotations.decode(rotation.steps).size }
    var from by remember { mutableStateOf(LocalDate.now()) }
    var amountText by remember { mutableStateOf("3") }
    var unit by remember { mutableStateOf(Span.Months) }
    var pickingDate by remember { mutableStateOf(false) }

    val amount = amountText.toIntOrNull() ?: 0
    val days = when (unit) {
        Span.Weeks -> amount * 7
        Span.Months -> (from.plusMonths(amount.toLong()).toEpochDay() - from.toEpochDay()).toInt()
        Span.Cycles -> amount * cycleLength
    }
    val valid = amount in 1..999 && days > 0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Applica \"${rotation.name}\"") },
        text = {
            Column {
                OutlinedButton(onClick = { pickingDate = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("Dal ${from.format(DATE_FORMAT)}")
                }
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { v -> amountText = v.filter { it.isDigit() }.take(3) },
                    label = { Text("Per quanto") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                )
                Row(
                    Modifier.padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Span.entries.forEach { u ->
                        FilterChip(selected = unit == u, onClick = { unit = u }, label = { Text(u.label) })
                    }
                }
                if (valid) {
                    val last = from.plusDays(days.toLong() - 1)
                    Text(
                        "Fino al ${last.format(DATE_FORMAT)} ($days giorni). I turni già presenti in questi giorni " +
                            "vengono sostituiti, le note restano.",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(enabled = valid, onClick = { onApply(from, days) }) { Text("Applica") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annulla") } },
    )

    if (pickingDate) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = from.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = { pickingDate = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let {
                        from = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()
                    }
                    pickingDate = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { pickingDate = false }) { Text("Annulla") } },
        ) { DatePicker(state) }
    }
}
