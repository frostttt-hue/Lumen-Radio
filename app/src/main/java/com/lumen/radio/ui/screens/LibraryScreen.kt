package com.lumen.radio.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lumen.radio.data.Station
import com.lumen.radio.ui.LibraryState
import com.lumen.radio.ui.components.StationRow

@Composable
fun LibraryScreen(
    state: LibraryState,
    favoriteIds: Set<String>,
    playingId: String?,
    onPlay: (Station, List<Station>) -> Unit,
    onFavorite: (Station) -> Unit,
    onDetails: (Station) -> Unit,
    onAddCustom: (String, String) -> Unit,
    onRemoveCustom: (String) -> Unit,
    onClearHistory: () -> Unit,
    onExport: () -> Unit,
    onImport: () -> Unit,
) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var showAdd by remember { mutableStateOf(false) }
    val tabs = listOf("Favorites", "History", "Custom")
    Column(Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = tab) {
            tabs.forEachIndexed { index, title ->
                Tab(selected = tab == index, onClick = { tab = index }, text = { Text(title) })
            }
        }
        val stations = when (tab) {
            1 -> state.history
            2 -> state.custom
            else -> state.favorites
        }
        LazyColumn(Modifier.fillMaxSize()) {
            item {
                Column(Modifier.padding(horizontal = 8.dp)) {
                    when (tab) {
                        0 -> {
                            TextButton(onClick = onExport) { Text("Export favorites") }
                            TextButton(onClick = onImport) { Text("Import favorites") }
                        }
                        1 -> TextButton(onClick = onClearHistory) { Text("Clear history") }
                        2 -> Button(onClick = { showAdd = true }, modifier = Modifier.padding(8.dp)) {
                            Text("Add stream URL")
                        }
                    }
                }
            }
            if (stations.isEmpty()) {
                item {
                    Text(
                        when (tab) {
                            1 -> "Stations you play will show up here."
                            2 -> "Add a direct stream if a station is missing from the directory."
                            else -> "Tap the heart on a station to save it."
                        },
                        modifier = Modifier.padding(20.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            items(stations, key = { it.id }) { station ->
                StationRow(
                    station = station,
                    favorite = station.id in favoriteIds,
                    playing = station.id == playingId,
                    onPlay = { onPlay(station, stations) },
                    onFavorite = { onFavorite(station) },
                    onMore = { onDetails(station) },
                )
                if (tab == 2) {
                    TextButton(onClick = { onRemoveCustom(station.id) }, modifier = Modifier.padding(start = 16.dp)) {
                        Text("Remove")
                    }
                }
            }
        }
    }
    if (showAdd) {
        AddStreamDialog(
            onDismiss = { showAdd = false },
            onAdd = { name, url ->
                onAddCustom(name, url)
                showAdd = false
            },
        )
    }
}

@Composable
private fun AddStreamDialog(onDismiss: () -> Unit, onAdd: (String, String) -> Unit) {
    var name by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add a stream") },
        text = {
            Column {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Station name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text("Stream URL") }, singleLine = true, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
            }
        },
        confirmButton = { TextButton(onClick = { onAdd(name, url) }) { Text("Play") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
