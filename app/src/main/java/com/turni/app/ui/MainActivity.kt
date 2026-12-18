package com.turni.app.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.compose.viewModel
import com.turni.app.island.IslandSignals
import com.turni.app.ui.backup.BackupScreen
import com.turni.app.ui.calendar.CalendarScreen
import com.turni.app.ui.rotations.RotationsScreen
import com.turni.app.ui.shifts.ShiftTypesScreen
import com.turni.app.ui.theme.TurniTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TurniTheme { TurniRoot() }
        }
    }

    // L'isola si toglie di mezzo mentre l'app è sullo schermo.
    override fun onStart() {
        super.onStart()
        IslandSignals.appVisible.value = true
    }

    override fun onStop() {
        IslandSignals.appVisible.value = false
        super.onStop()
    }
}

private enum class Tab(val label: String, val icon: ImageVector) {
    Calendar("Calendario", Icons.Filled.DateRange),
    Shifts("Turni", Icons.AutoMirrored.Filled.List),
    Rotations("Rotazioni", Icons.Filled.Refresh),
    Backup("Altro", Icons.Filled.Settings),
}

@Composable
private fun TurniRoot(vm: MainViewModel = viewModel()) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    Scaffold(
        bottomBar = {
            NavigationBar {
                Tab.entries.forEachIndexed { i, t ->
                    NavigationBarItem(
                        selected = tab == i,
                        onClick = { tab = i },
                        icon = { Icon(t.icon, contentDescription = null) },
                        label = { Text(t.label) },
                    )
                }
            }
        },
    ) { padding ->
        val modifier = Modifier.padding(padding)
        when (Tab.entries[tab]) {
            Tab.Calendar -> CalendarScreen(vm, modifier)
            Tab.Shifts -> ShiftTypesScreen(vm, modifier)
            Tab.Rotations -> RotationsScreen(vm, modifier)
            Tab.Backup -> BackupScreen(vm, modifier)
        }
    }
}
