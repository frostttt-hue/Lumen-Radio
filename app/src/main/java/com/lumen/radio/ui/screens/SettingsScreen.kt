package com.lumen.radio.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lumen.radio.data.AppSettings
import com.lumen.radio.data.ThemeMode

@Composable
fun SettingsScreen(
    settings: AppSettings,
    onChange: ((AppSettings) -> AppSettings) -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
    ) {
        Text("Appearance", style = MaterialTheme.typography.titleMedium)
        ThemeMode.entries.forEach { mode ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .selectable(selected = settings.theme == mode, onClick = { onChange { it.copy(theme = mode) } })
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(selected = settings.theme == mode, onClick = { onChange { it.copy(theme = mode) } })
                Text(
                    when (mode) {
                        ThemeMode.SYSTEM -> "Match system"
                        ThemeMode.LIGHT -> "Light"
                        ThemeMode.DARK -> "Dark"
                    },
                )
            }
        }
        ToggleRow("Material You colors", settings.dynamicColor) { checked ->
            onChange { it.copy(dynamicColor = checked) }
        }
        Text("Listening", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 16.dp))
        ToggleRow("Hide stations that failed the last check", settings.hideBroken) { checked ->
            onChange { it.copy(hideBroken = checked) }
        }
        ToggleRow("Prefer HTTPS streams", settings.httpsOnly) { checked ->
            onChange { it.copy(httpsOnly = checked) }
        }
        ToggleRow("Data saver (cap search at 96 kbps)", settings.dataSaver) { checked ->
            onChange { it.copy(dataSaver = checked) }
        }
        ToggleRow("Resume the last station on launch", settings.resumeLast) { checked ->
            onChange { it.copy(resumeLast = checked) }
        }
        Text(
            "Station lists come from the public Radio Browser directory. Playback stays on this device.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 20.dp),
        )
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChecked: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChecked)
    }
}
