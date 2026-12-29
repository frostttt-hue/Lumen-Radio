package com.lumen.radio.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lumen.radio.data.Station
import com.lumen.radio.ui.DiscoverState
import com.lumen.radio.ui.components.StationRow

@Composable
fun DiscoverScreen(
    state: DiscoverState,
    favoriteIds: Set<String>,
    playingId: String?,
    onQuery: (String) -> Unit,
    onFilter: ((DiscoverState) -> DiscoverState) -> Unit,
    onLoadMore: () -> Unit,
    onPlay: (Station, List<Station>) -> Unit,
    onFavorite: (Station) -> Unit,
    onDetails: (Station) -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = state.query,
            onValueChange = onQuery,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            singleLine = true,
            placeholder = { Text("Search by station name") },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
        )
        Row(
            Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = state.sort == "clickcount",
                onClick = { onFilter { it.copy(sort = "clickcount") } },
                label = { Text("Popular") },
            )
            FilterChip(
                selected = state.sort == "votes",
                onClick = { onFilter { it.copy(sort = "votes") } },
                label = { Text("Top rated") },
            )
            FilterChip(
                selected = state.sort == "name",
                onClick = { onFilter { it.copy(sort = "name") } },
                label = { Text("A–Z") },
            )
            FilterChip(
                selected = state.codec == "MP3",
                onClick = { onFilter { it.copy(codec = if (it.codec == "MP3") "" else "MP3") } },
                label = { Text("MP3") },
            )
            FilterChip(
                selected = state.codec == "AAC",
                onClick = { onFilter { it.copy(codec = if (it.codec == "AAC") "" else "AAC") } },
                label = { Text("AAC") },
            )
            FilterChip(
                selected = state.minBitrate == 128,
                onClick = { onFilter { it.copy(minBitrate = if (it.minBitrate == 128) 0 else 128) } },
                label = { Text("128+ kbps") },
            )
        }
        if (state.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
        if (state.error != null) {
            Text(state.error, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(16.dp))
        }
        LazyColumn(Modifier.fillMaxSize()) {
            if (!state.loading && state.results.isEmpty() && state.error == null) {
                item {
                    Text(
                        "Search the worldwide directory, or filter by codec and bitrate.",
                        modifier = Modifier.padding(20.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            items(state.results, key = { it.id }) { station ->
                StationRow(
                    station = station,
                    favorite = station.id in favoriteIds,
                    playing = station.id == playingId,
                    onPlay = { onPlay(station, state.results) },
                    onFavorite = { onFavorite(station) },
                    onMore = { onDetails(station) },
                )
            }
            if (state.canLoadMore) {
                item {
                    TextButton(onClick = onLoadMore, modifier = Modifier.padding(16.dp)) {
                        Text("Load more stations")
                    }
                }
            }
        }
    }
}
