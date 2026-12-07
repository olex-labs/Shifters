package com.turni.app.ui.backup

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import android.Manifest
import android.os.Build
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Switch
import androidx.compose.ui.Alignment
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.turni.app.ReminderSettings
import com.turni.app.ui.MainViewModel
import java.time.LocalDate

@Composable
fun BackupScreen(vm: MainViewModel, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var confirmImport by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) vm.exportTo(uri) { ok ->
            Toast.makeText(context, if (ok) "Backup salvato" else "Errore nel salvataggio", Toast.LENGTH_SHORT).show()
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.importFrom(uri) { ok ->
            Toast.makeText(
                context,
                if (ok) "Backup ripristinato" else "File non valido: nessun dato modificato",
                Toast.LENGTH_LONG,
            ).show()
        }
    }

    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        RemindersCard(vm)
        Text("Backup", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 12.dp))
        Text(
            "I dati restano solo su questo telefono. Salva un backup in un file (anche su Google Drive) " +
                "per non perderli o per spostarli su un altro telefono.",
            style = MaterialTheme.typography.bodyMedium,
        )
        Button(
            onClick = { exportLauncher.launch("turni-backup-${LocalDate.now()}.json") },
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Esporta backup") }
        OutlinedButton(onClick = { confirmImport = true }, modifier = Modifier.fillMaxWidth()) {
            Text("Importa backup")
        }
    }

    if (confirmImport) {
        AlertDialog(
            onDismissRequest = { confirmImport = false },
            title = { Text("Importare un backup?") },
            text = { Text("Tutti i turni, i giorni e le rotazioni attuali verranno sostituiti da quelli del file.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmImport = false
                    importLauncher.launch(arrayOf("application/json", "text/plain", "application/octet-stream"))
                }) { Text("Scegli file") }
            },
            dismissButton = { TextButton(onClick = { confirmImport = false }) { Text("Annulla") } },
        )
    }
}

private val LEAD_OPTIONS = listOf(15 to "15 min", 30 to "30 min", 60 to "1 ora", 120 to "2 ore", 12 * 60 to "La sera prima")

@Composable
private fun RemindersCard(vm: MainViewModel) {
    val settings by vm.reminders.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val askPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        vm.setReminders(settings.copy(enabled = granted))
        if (!granted) {
            Toast.makeText(context, "Senza il permesso per le notifiche i promemoria non possono apparire", Toast.LENGTH_LONG).show()
        }
    }

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Promemoria", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Una notifica prima dell'inizio di ogni turno di lavoro",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = settings.enabled,
                    onCheckedChange = { on ->
                        if (on && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            askPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            vm.setReminders(settings.copy(enabled = on))
                        }
                    },
                )
            }
            if (settings.enabled) {
                Text("Quanto prima", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 12.dp))
                Row(
                    Modifier.horizontalScroll(rememberScrollState()).padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    LEAD_OPTIONS.forEach { (minutes, label) ->
                        FilterChip(
                            selected = settings.leadMinutes == minutes,
                            onClick = { vm.setReminders(ReminderSettings(enabled = true, leadMinutes = minutes)) },
                            label = { Text(label) },
                        )
                    }
                }
            }
        }
    }
}
