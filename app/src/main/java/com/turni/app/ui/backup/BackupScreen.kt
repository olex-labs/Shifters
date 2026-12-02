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
        modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Backup", style = MaterialTheme.typography.titleLarge)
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
