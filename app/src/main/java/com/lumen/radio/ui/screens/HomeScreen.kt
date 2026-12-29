package com.lumen.radio.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Casino
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lumen.radio.data.Station
import com.lumen.radio.ui.HomeState
import com.lumen.radio.ui.components.StationArt

@Composable
fun HomeScreen(
    state: HomeState,
    recent: List<Station>,
    playingId: String?,
    onSearch: () -> Unit,
    onSurprise: () -> Unit,
    onRetry: () -> Unit,
    onPlay: (Station, List<Station>) -> Unit,
    onGenre: (String) -> Unit,
) {
    if (state.loading && state.popular.isEmpty()) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator()
            Spacer(Modifier.height(12.dp))
            Text("Tuning the dial…")
        }
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
    ) {
        item {
            Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                Text("Lumen Radio", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Live stations from around the world",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                Card(onClick = onSearch, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Outlined.Search, contentDescription = null)
                        Text(
                            "Search stations, cities, or shows",
                            modifier = Modifier.padding(start = 12.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                FilledTonalButton(onClick = onSurprise) {
                    Icon(Icons.Outlined.Casino, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Surprise me")
                }
            }
        }
        if (state.error != null) {
            item {
                Column(Modifier.padding(20.dp)) {
                    Text(state.error, color = MaterialTheme.colorScheme.error)
                    TextButton(onClick = onRetry) { Text("Try again") }
                }
            }
        }
        if (state.genres.isNotEmpty()) {
            item {
                Row(
                    Modifier
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    state.genres.forEach { genre ->
                        AssistChip(onClick = { onGenre(genre.name) }, label = { Text(genre.name) })
                    }
                }
            }
        }
        if (recent.isNotEmpty()) {
            item { SectionTitle("Recently played") }
            item { StationStrip(recent, playingId, onPlay) }
        }
        if (state.local.isNotEmpty()) {
            item { SectionTitle("Popular near you") }
            item { StationStrip(state.local, playingId, onPlay) }
        }
        if (state.trending.isNotEmpty()) {
            item { SectionTitle("Trending now") }
            item { StationStrip(state.trending, playingId, onPlay) }
        }
        if (state.popular.isNotEmpty()) {
            item { SectionTitle("Most played today") }
            items(state.popular, key = { it.id }) { station ->
                CompactStation(station, playingId == station.id) { onPlay(station, state.popular) }
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(start = 20.dp, top = 16.dp, bottom = 8.dp),
    )
}

@Composable
private fun StationStrip(
    stations: List<Station>,
    playingId: String?,
    onPlay: (Station, List<Station>) -> Unit,
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(stations, key = { it.id }) { station ->
            Card(onClick = { onPlay(station, stations) }, modifier = Modifier.width(148.dp)) {
                Column(Modifier.padding(12.dp)) {
                    StationArt(station, size = 124.dp, corner = 18.dp)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        station.name,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        color = if (playingId == station.id) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        station.country.ifBlank { "Live" },
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactStation(station: Station, playing: Boolean, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            StationArt(station, size = 48.dp)
            Column(Modifier.padding(start = 12.dp)) {
                Text(
                    station.name,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = if (playing) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    station.subtitle.ifBlank { "Live radio" },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
