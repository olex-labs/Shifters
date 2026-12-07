package com.turni.app.ui.rotations

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Card
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.turni.app.data.Rotation
import com.turni.app.data.ShiftType
import com.turni.app.domain.Rotations
import com.turni.app.ui.MainViewModel
import com.turni.app.ui.common.ShiftBadge

@Composable
fun RotationsScreen(vm: MainViewModel, modifier: Modifier = Modifier) {
    val rotations by vm.rotations.collectAsStateWithLifecycle()
    val types by vm.shiftTypes.collectAsStateWithLifecycle()
    val typesById = remember(types) { types.associateBy { it.id } }
    var editing by remember { mutableStateOf<Rotation?>(null) }
    var applying by remember { mutableStateOf<Rotation?>(null) }

    Box(modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Column(Modifier.padding(vertical = 16.dp)) {
                    Text("Rotazioni", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Una sequenza di turni che si ripete, per esempio M M P P N N R R. " +
                            "La applichi da una data e riempie il calendario.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (rotations.isEmpty()) {
                item { Text("Nessuna rotazione. Creane una con il pulsante +.") }
            }
            items(rotations, key = { it.id }) { r ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text(r.name, style = MaterialTheme.typography.titleMedium)
                        val steps = Rotations.decode(r.steps)
                        Text(
                            "${steps.size} giorni per ciclo",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        StepsRow(steps, typesById, Modifier.padding(vertical = 8.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            TextButton(onClick = { editing = r }) { Text("Modifica") }
                            TextButton(onClick = { applying = r }, enabled = steps.isNotEmpty()) { Text("Applica") }
                        }
                    }
                }
            }
        }
        FloatingActionButton(
            onClick = { editing = Rotation(name = "", steps = "") },
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
        ) { Icon(Icons.Filled.Add, contentDescription = "Nuova rotazione") }
    }

    editing?.let { r ->
        RotationEditorDialog(
            initial = r,
            types = types,
            onSave = { vm.saveRotation(it); editing = null },
            onDelete = if (r.id != 0L) ({ vm.deleteRotation(r); editing = null }) else null,
            onDismiss = { editing = null },
        )
    }
    applying?.let { r ->
        ApplyRotationDialog(
            rotation = r,
            onApply = { from, days -> vm.applyRotation(r, from, days); applying = null },
            onDismiss = { applying = null },
        )
    }
}

/** Mostra la sequenza come una fila di sigle colorate; i giorni vuoti sono grigi. */
@Composable
fun StepsRow(steps: List<Long?>, types: Map<Long, ShiftType>, modifier: Modifier = Modifier, size: Dp = 32.dp) {
    Row(
        modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        steps.forEach { id ->
            val t = id?.let { types[it] }
            if (t != null) ShiftBadge(t, size = size)
            else EmptyStep(size)
        }
    }
}

@Composable
fun EmptyStep(size: Dp) {
    Box(
        Modifier.size(size).background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp)),
        contentAlignment = Alignment.Center,
    ) { Text("–", color = MaterialTheme.colorScheme.onSurfaceVariant) }
}
