package com.lumen.radio.ui.screens

import android.content.Context
import android.media.AudioManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lumen.radio.player.EqualizerPresets
import com.lumen.radio.player.NowPlaying
import com.lumen.radio.ui.components.StationArt

@Composable
fun NowPlayingScreen(
    now: NowPlaying,
    favorite: Boolean,
    onToggle: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onFavorite: () -> Unit,
    onShare: () -> Unit,
    onSleep: (Int) -> Unit,
    onCancelSleep: () -> Unit,
    onEqualizer: (String) -> Unit,
    onClose: () -> Unit,
) {
    val station = now.station
    val context = LocalContext.current
    val audio = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val maxVolume = remember { audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }
    var volume by remember {
        mutableFloatStateOf(audio.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVolume)
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = onClose) { Text("Close") }
            IconButton(onClick = onShare, enabled = station != null) {
                Icon(Icons.Outlined.Share, contentDescription = "Share station")
            }
        }
        if (station == null) {
            Spacer(Modifier.height(48.dp))
            Text("Nothing is playing", style = MaterialTheme.typography.titleLarge)
            return
        }
        StationArt(station, size = 220.dp, corner = 36.dp)
        Spacer(Modifier.height(20.dp))
        Text(station.name, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
        Text(
            now.title.ifBlank { station.subtitle.ifBlank { "Live radio" } },
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (now.artist.isNotBlank()) {
            Text(now.artist, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (now.error != null) {
            Text(now.error, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 8.dp))
        }
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            IconButton(onClick = onPrevious) { Icon(Icons.Filled.SkipPrevious, contentDescription = "Previous") }
            FilledIconButton(onClick = onToggle, modifier = Modifier.height(72.dp)) {
                Icon(
                    if (now.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = if (now.isPlaying) "Pause" else "Play",
                )
            }
            IconButton(onClick = onNext) { Icon(Icons.Filled.SkipNext, contentDescription = "Next") }
            IconButton(onClick = onFavorite) {
                Icon(
                    if (favorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = "Favorite",
                    tint = if (favorite) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurface,
                )
            }
        }
        Spacer(Modifier.height(20.dp))
        Text("Volume", modifier = Modifier.fillMaxWidth(), style = MaterialTheme.typography.titleSmall)
        Slider(
            value = volume,
            onValueChange = {
                volume = it
                audio.setStreamVolume(AudioManager.STREAM_MUSIC, (it * maxVolume).toInt(), 0)
            },
        )
        Text("Sleep timer", modifier = Modifier.fillMaxWidth(), style = MaterialTheme.typography.titleSmall)
        val remaining = now.sleepRemainingMs
        if (remaining != null) {
            val minutes = (remaining / 60000).toInt()
            val seconds = ((remaining / 1000) % 60).toInt()
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Stops in %d:%02d".format(minutes, seconds), modifier = Modifier.weight(1f))
                TextButton(onClick = onCancelSleep) { Text("Cancel") }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(15, 30, 45, 60).forEach { minutes ->
                AssistChip(onClick = { onSleep(minutes) }, label = { Text("${minutes}m") })
            }
        }
        Spacer(Modifier.height(12.dp))
        Text("Equalizer", modifier = Modifier.fillMaxWidth(), style = MaterialTheme.typography.titleSmall)
        Column(Modifier.fillMaxWidth()) {
            EqualizerPresets.names.chunked(4).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 4.dp)) {
                    row.forEach { preset ->
                        AssistChip(
                            onClick = { onEqualizer(preset) },
                            label = { Text(preset) },
                        )
                    }
                }
            }
        }
        Text(
            "Preset: ${now.equalizerPreset}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
        )
    }
}
