package com.turni.app.ui.shifts

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.clickable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.turni.app.data.ShiftType
import com.turni.app.domain.ShiftMath
import com.turni.app.ui.MainViewModel
import com.turni.app.ui.common.ShiftBadge
import com.turni.app.ui.common.ShiftPalette

@Composable
fun ShiftTypesScreen(vm: MainViewModel, modifier: Modifier = Modifier) {
    val types by vm.shiftTypes.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<ShiftType?>(null) }

    Box(modifier.fillMaxSize()) {
        LazyColumn(contentPadding = PaddingValues(bottom = 88.dp)) {
            item {
                Text(
                    "Tipi di turno",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(16.dp),
                )
            }
            items(types, key = { it.id }) { t ->
                ListItem(
                    leadingContent = { ShiftBadge(t, size = 40.dp) },
                    headlineContent = { Text(t.name) },
                    supportingContent = {
                        Text(
                            if (t.isOff) "Giorno libero"
                            else buildString {
                                append("${ShiftMath.formatTime(t.startMinute)} – ${ShiftMath.formatTime(t.endMinute)}")
                                if (t.breakMinutes > 0) append(" · pausa ${t.breakMinutes} min")
                            },
                        )
                    },
                    trailingContent = {
                        if (!t.isOff) Text("${ShiftMath.formatHours(t.workedMinutes)} h")
                    },
                    modifier = Modifier.clickable { editing = t },
                )
            }
        }
        FloatingActionButton(
            onClick = {
                editing = ShiftType(
                    name = "",
                    code = "",
                    color = ShiftPalette[types.size % ShiftPalette.size],
                    startMinute = 9 * 60,
                    endMinute = 17 * 60,
                )
            },
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
        ) { Icon(Icons.Filled.Add, contentDescription = "Nuovo turno") }
    }

    editing?.let { t ->
        ShiftTypeDialog(
            initial = t,
            onSave = { vm.saveShiftType(it); editing = null },
            onDelete = if (t.id != 0L) ({ vm.deleteShiftType(t); editing = null }) else null,
            onDismiss = { editing = null },
        )
    }
}
