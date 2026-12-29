package com.lumen.radio.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lumen.radio.data.Station
import com.lumen.radio.ui.components.StationRow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CollectionScreen(
    title: String,
    kind: String,
    value: String,
    favoriteIds: Set<String>,
    playingId: String?,
    load: suspend (String, String) -> List<Station>,
    onBack: () -> Unit,
    onPlay: (Station, List<Station>) -> Unit,
    onFavorite: (Station) -> Unit,
    onDetails: (Station) -> Unit,
) {
    var stations by remember { mutableStateOf<List<Station>>(emptyList()) }
    var error by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(true) }
    LaunchedEffect(kind, value) {
        loading = true
        error = null
        runCatching { load(kind, value) }
            .onSuccess { stations = it }
            .onFailure { error = it.message ?: "Could not load stations" }
        loading = false
    }
    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(title) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                }
            },
        )
        when {
            loading -> CircularProgressIndicator(Modifier.padding(24.dp))
            error != null -> Text(error ?: "", color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(20.dp))
            stations.isEmpty() -> Text("No stations found.", modifier = Modifier.padding(20.dp))
            else -> LazyColumn {
                items(stations, key = { it.id }) { station ->
                    StationRow(
                        station = station,
                        favorite = station.id in favoriteIds,
                        playing = station.id == playingId,
                        onPlay = { onPlay(station, stations) },
                        onFavorite = { onFavorite(station) },
                        onMore = { onDetails(station) },
                    )
                }
            }
        }
    }
}
