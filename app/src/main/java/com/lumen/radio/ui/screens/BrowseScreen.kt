package com.lumen.radio.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lumen.radio.data.NamedCount
import com.lumen.radio.ui.BrowseState

@Composable
fun BrowseScreen(
    state: BrowseState,
    onRetry: () -> Unit,
    onOpen: (kind: String, value: String, title: String) -> Unit,
) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val tabs = listOf("Genres", "Countries", "Languages")
    Column(Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = tab) {
            tabs.forEachIndexed { index, title ->
                Tab(selected = tab == index, onClick = { tab = index }, text = { Text(title) })
            }
        }
        when {
            state.loading -> Column(
                Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) { CircularProgressIndicator() }
            state.error != null -> Column(Modifier.padding(20.dp)) {
                Text(state.error, color = MaterialTheme.colorScheme.error)
                TextButton(onClick = onRetry) { Text("Try again") }
            }
            else -> {
                val items = when (tab) {
                    1 -> state.countries
                    2 -> state.languages
                    else -> state.genres
                }
                val kind = when (tab) {
                    1 -> "country"
                    2 -> "language"
                    else -> "genre"
                }
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(150.dp),
                    contentPadding = PaddingValues(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    itemsIndexed(items, key = { index, item -> "$kind-$index-${item.name}-${item.code}" }) { _, item ->
                        BrowseCard(item) {
                            val value = if (kind == "country" && item.code.isNotBlank()) item.code else item.name
                            onOpen(kind, value, item.name)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BrowseCard(item: NamedCount, onClick: () -> Unit) {
    Card(onClick = onClick) {
        Column(Modifier.padding(14.dp)) {
            Text(item.name.replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.titleSmall, maxLines = 2)
            Text(
                "${item.count} stations",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
