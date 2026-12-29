package com.lumen.radio.ui

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.lumen.radio.data.Station
import com.lumen.radio.ui.components.MiniPlayer
import com.lumen.radio.ui.screens.BrowseScreen
import com.lumen.radio.ui.screens.CollectionScreen
import com.lumen.radio.ui.screens.DiscoverScreen
import com.lumen.radio.ui.screens.HomeScreen
import com.lumen.radio.ui.screens.LibraryScreen
import com.lumen.radio.ui.screens.NowPlayingScreen
import com.lumen.radio.ui.screens.SettingsScreen
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

private data class Tab(val route: String, val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector)

@Composable
fun LumenRoot(vm: LumenViewModel) {
    val nav = rememberNavController()
    val home by vm.home.collectAsStateWithLifecycle()
    val discover by vm.discover.collectAsStateWithLifecycle()
    val browse by vm.browse.collectAsStateWithLifecycle()
    val library by vm.library.collectAsStateWithLifecycle()
    val favorites by vm.favoriteIds.collectAsStateWithLifecycle()
    val playback by vm.playback.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    var details by remember { mutableStateOf<Station?>(null) }
    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route.orEmpty()
    val tabs = listOf(
        Tab("home", "Home", Icons.Outlined.Home),
        Tab("discover", "Search", Icons.Outlined.Search),
        Tab("browse", "Browse", Icons.Outlined.Explore),
        Tab("library", "Library", Icons.Outlined.LibraryMusic),
        Tab("settings", "Settings", Icons.Outlined.Settings),
    )
    val showChrome = route != "now" && !route.startsWith("collection")

    val importer = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
        if (raw != null) vm.importFavorites(raw) else vm.showMessage("Could not read that file")
    }

    LaunchedEffect(message) {
        val text = message ?: return@LaunchedEffect
        snackbar.showSnackbar(text)
        vm.consumeMessage()
    }

    LaunchedEffect(Unit) {
        if (discover.results.isEmpty()) vm.search(reset = true)
    }

    fun play(station: Station, queue: List<Station>) {
        vm.play(station, queue)
    }

    fun share(station: Station) {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, "${station.name}\n${station.streamUrl}")
        }
        context.startActivity(Intent.createChooser(send, "Share station"))
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            if (showChrome) {
                Column {
                    MiniPlayer(
                        now = playback,
                        onOpen = { nav.navigate("now") },
                        onToggle = { vm.player.toggle() },
                        onNext = { vm.player.next() },
                    )
                    NavigationBar {
                        tabs.forEach { tab ->
                            NavigationBarItem(
                                selected = route == tab.route,
                                onClick = {
                                    nav.navigate(tab.route) {
                                        popUpTo("home") { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label) },
                            )
                        }
                    }
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = nav,
            startDestination = "home",
            modifier = Modifier.padding(padding),
        ) {
            composable("home") {
                HomeScreen(
                    state = home,
                    recent = library.history,
                    playingId = playback.station?.id,
                    onSearch = { nav.navigate("discover") },
                    onSurprise = vm::surprise,
                    onRetry = vm::refreshHome,
                    onPlay = ::play,
                    onGenre = { genre ->
                        nav.navigate("collection/genre/${enc(genre)}/${enc(genre)}")
                    },
                )
            }
            composable("discover") {
                DiscoverScreen(
                    state = discover,
                    favoriteIds = favorites,
                    playingId = playback.station?.id,
                    onQuery = vm::updateQuery,
                    onFilter = vm::updateDiscover,
                    onLoadMore = { vm.search(reset = false) },
                    onPlay = ::play,
                    onFavorite = vm::toggleFavorite,
                    onDetails = { details = it },
                )
            }
            composable("browse") {
                BrowseScreen(
                    state = browse,
                    onRetry = vm::refreshBrowse,
                    onOpen = { kind, value, title ->
                        nav.navigate("collection/$kind/${enc(value)}/${enc(title)}")
                    },
                )
            }
            composable("library") {
                LibraryScreen(
                    state = library,
                    favoriteIds = favorites,
                    playingId = playback.station?.id,
                    onPlay = ::play,
                    onFavorite = vm::toggleFavorite,
                    onDetails = { details = it },
                    onAddCustom = vm::addCustom,
                    onRemoveCustom = vm::removeCustom,
                    onClearHistory = vm::clearHistory,
                    onExport = {
                        val send = Intent(Intent.ACTION_SEND).apply {
                            type = "application/json"
                            putExtra(Intent.EXTRA_TEXT, vm.exportFavorites())
                        }
                        context.startActivity(Intent.createChooser(send, "Export favorites"))
                    },
                    onImport = { importer.launch("application/json") },
                )
            }
            composable("settings") {
                SettingsScreen(settings = settings, onChange = { transform ->
                    (context.applicationContext as com.lumen.radio.LumenApp).settings.update(transform)
                })
            }
            composable("now") {
                NowPlayingScreen(
                    now = playback,
                    favorite = playback.station?.id in favorites,
                    onToggle = { vm.player.toggle() },
                    onNext = { vm.player.next() },
                    onPrevious = { vm.player.previous() },
                    onFavorite = { playback.station?.let(vm::toggleFavorite) },
                    onShare = { playback.station?.let(::share) },
                    onSleep = vm.player::sleep,
                    onCancelSleep = vm.player::cancelSleep,
                    onEqualizer = vm.player::equalizer,
                    onClose = { nav.popBackStack() },
                )
            }
            composable(
                route = "collection/{kind}/{value}/{title}",
                arguments = listOf(
                    navArgument("kind") { type = NavType.StringType },
                    navArgument("value") { type = NavType.StringType },
                    navArgument("title") { type = NavType.StringType },
                ),
            ) { entry ->
                CollectionScreen(
                    title = dec(entry.arguments?.getString("title").orEmpty()),
                    kind = entry.arguments?.getString("kind").orEmpty(),
                    value = dec(entry.arguments?.getString("value").orEmpty()),
                    favoriteIds = favorites,
                    playingId = playback.station?.id,
                    load = vm::stationsFor,
                    onBack = { nav.popBackStack() },
                    onPlay = ::play,
                    onFavorite = vm::toggleFavorite,
                    onDetails = { details = it },
                )
            }
        }
    }

    details?.let { station ->
        AlertDialog(
            onDismissRequest = { details = null },
            title = { Text(station.name) },
            text = {
                Column {
                    Text(station.subtitle.ifBlank { "Live radio" })
                    if (station.tags.isNotEmpty()) Text(station.tags.joinToString(", "))
                    if (station.homepage.isNotBlank()) Text(station.homepage)
                    Text("Votes ${station.votes} · Plays today ${station.clicks}")
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    play(station, listOf(station))
                    details = null
                }) { Text("Play") }
            },
            dismissButton = {
                TextButton(onClick = {
                    share(station)
                    details = null
                }) { Text("Share") }
            },
        )
    }
}

private fun enc(value: String): String = URLEncoder.encode(value, StandardCharsets.UTF_8.name())
private fun dec(value: String): String = URLDecoder.decode(value, StandardCharsets.UTF_8.name())
