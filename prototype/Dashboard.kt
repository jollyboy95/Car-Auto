package com.carauto.prototype

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** Preview-only dashboard. No simulated vehicle commands or live navigation. */
@Composable
fun CarAutoDashboard(rightHandDrive: Boolean = true) {
    var selected by remember { mutableStateOf("Home") }
    MaterialTheme(colorScheme = darkColorScheme()) {
        Surface(modifier = Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxSize().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                if (!rightHandDrive) Dock(selected) { selected = it }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Car-Auto", style = MaterialTheme.typography.headlineMedium)
                    Text(selected, style = MaterialTheme.typography.titleLarge)
                    if (selected == "Home") {
                        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Card(Modifier.weight(2f).fillMaxHeight()) {
                                Text("Navigation — not connected", Modifier.padding(20.dp))
                            }
                            Card(Modifier.weight(1f).fillMaxHeight()) {
                                Text("Media — not connected", Modifier.padding(20.dp))
                            }
                        }
                    } else {
                        Text("Integration pending")
                    }
                    Text("Development preview • No live vehicle data")
                }
                if (rightHandDrive) Dock(selected) { selected = it }
            }
        }
    }
}

@Composable
private fun Dock(selected: String, onSelect: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("Home", "Maps", "Media", "Settings").forEach { item ->
            if (item == selected) Button(onClick = { onSelect(item) }) { Text(item) }
            else OutlinedButton(onClick = { onSelect(item) }) { Text(item) }
        }
    }
}
