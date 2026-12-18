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
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.Color
import com.turni.app.ReminderSettings
import com.turni.app.island.IslandService
import android.content.Intent
import android.provider.Settings
import com.turni.app.gcal.CalendarSync
import com.turni.app.gcal.DeviceCalendar
import kotlinx.coroutines.launch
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
        CalendarCard(vm)
        RemindersCard(vm)
        IslandCard()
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

@Composable
private fun CalendarCard(vm: MainViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val selectedId by vm.calendarId.collectAsStateWithLifecycle()
    var calendars by remember { mutableStateOf<List<DeviceCalendar>>(emptyList()) }
    var choosing by remember { mutableStateOf(false) }

    LaunchedEffect(selectedId) {
        if (CalendarSync.hasPermission(context)) calendars = vm.deviceCalendars()
    }

    fun openChooser() = scope.launch {
        calendars = vm.deviceCalendars()
        choosing = true
    }

    val askPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        if (result.values.all { it }) openChooser()
        else Toast.makeText(context, "Serve il permesso al calendario per copiarci i turni", Toast.LENGTH_LONG).show()
    }

    val selected = calendars.firstOrNull { it.id == selectedId }

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text("Google Calendar", style = MaterialTheme.typography.titleMedium)
            Text(
                "Copia i turni in un calendario del tuo account Google e tienili aggiornati. " +
                    "Condividi quel calendario con la famiglia da Google Calendar e vedranno i tuoi turni sul loro telefono.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (selectedId != null) {
                Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(14.dp).background(Color(selected?.color ?: 0xFF00696B.toInt()), CircleShape))
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text(selected?.name ?: "Calendario scelto", style = MaterialTheme.typography.bodyLarge)
                        if (selected != null) {
                            Text(selected.account, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = {
                    if (CalendarSync.hasPermission(context)) openChooser()
                    else askPermission.launch(arrayOf(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR))
                }) { Text(if (selectedId == null) "Scegli calendario" else "Cambia") }
                if (selectedId != null) {
                    TextButton(onClick = { vm.setCalendar(null) }) { Text("Smetti di copiare") }
                }
            }
        }
    }

    if (choosing) {
        AlertDialog(
            onDismissRequest = { choosing = false },
            title = { Text("Dove copio i turni?") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        "Consiglio: crea in Google Calendar (dal computer) un calendario chiamato \"Turni\", " +
                            "condividilo con la famiglia e sceglilo qui.",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                    if (calendars.isEmpty()) Text("Nessun calendario trovato sul telefono.")
                    calendars.forEach { cal ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable {
                                    vm.setCalendar(cal.id)
                                    choosing = false
                                    Toast.makeText(context, "Copio i turni in \"${cal.name}\"", Toast.LENGTH_SHORT).show()
                                }
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(Modifier.size(14.dp).background(Color(cal.color), CircleShape))
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(cal.name, style = MaterialTheme.typography.bodyLarge)
                                Text(cal.account, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { choosing = false }) { Text("Annulla") } },
        )
    }
}

/** L'isola è un servizio di accessibilità: Android permette di accenderla solo da lì. */
@Composable
private fun IslandCard() {
    val context = LocalContext.current
    val on by IslandService.running.collectAsStateWithLifecycle()
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Isola attorno alla fotocamera", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Una pillola nera sopra tutte le app: conto alla rovescia prima del turno, " +
                            "tempo rimanente durante, una vibrazione quando inizia e quando finisce. " +
                            "Toccala per i dettagli, scorri in su per nasconderla.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(checked = on, onCheckedChange = null)
            }
            OutlinedButton(
                onClick = {
                    runCatching {
                        context.startActivity(
                            Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                        )
                    }
                },
                modifier = Modifier.padding(top = 12.dp),
            ) { Text(if (on) "Gestisci in Accessibilità" else "Attiva \u201cIsola Turni\u201d in Accessibilità") }
        }
    }
}
