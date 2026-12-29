package com.lumen.radio.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.lumen.radio.LumenApp
import com.lumen.radio.data.NamedCount
import com.lumen.radio.data.Station
import com.lumen.radio.data.StreamUrl
import com.lumen.radio.player.PlaybackHub
import com.lumen.radio.player.PlayerController
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Locale

data class HomeState(
    val loading: Boolean = true,
    val error: String? = null,
    val popular: List<Station> = emptyList(),
    val trending: List<Station> = emptyList(),
    val local: List<Station> = emptyList(),
    val genres: List<NamedCount> = emptyList(),
)

data class DiscoverState(
    val query: String = "",
    val country: String = "",
    val language: String = "",
    val codec: String = "",
    val minBitrate: Int = 0,
    val sort: String = "clickcount",
    val loading: Boolean = false,
    val error: String? = null,
    val results: List<Station> = emptyList(),
    val canLoadMore: Boolean = false,
)

data class BrowseState(
    val loading: Boolean = true,
    val error: String? = null,
    val genres: List<NamedCount> = emptyList(),
    val countries: List<NamedCount> = emptyList(),
    val languages: List<NamedCount> = emptyList(),
)

data class LibraryState(
    val favorites: List<Station> = emptyList(),
    val history: List<Station> = emptyList(),
    val custom: List<Station> = emptyList(),
)

class LumenViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as LumenApp
    val player = PlayerController(application)
    val settings = app.settings.settings
    val playback = PlaybackHub.state

    private val _home = MutableStateFlow(HomeState())
    val home: StateFlow<HomeState> = _home.asStateFlow()

    private val _discover = MutableStateFlow(DiscoverState())
    val discover: StateFlow<DiscoverState> = _discover.asStateFlow()

    private val _browse = MutableStateFlow(BrowseState())
    val browse: StateFlow<BrowseState> = _browse.asStateFlow()

    private val _library = MutableStateFlow(LibraryState())
    val library: StateFlow<LibraryState> = _library.asStateFlow()

    private val _favorites = MutableStateFlow(app.library.favorites().map { it.id }.toSet())
    val favoriteIds: StateFlow<Set<String>> = _favorites.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private var searchJob: Job? = null
    private var discoverOffset = 0

    init {
        refreshLibrary()
        refreshHome()
        refreshBrowse()
        viewModelScope.launch {
            if (app.settings.settings.value.resumeLast) {
                app.library.history().firstOrNull()?.let { play(it, app.library.history()) }
            }
        }
    }

    fun refreshLibrary() {
        _library.value = LibraryState(
            favorites = app.library.favorites(),
            history = app.library.history(),
            custom = app.library.custom(),
        )
        _favorites.value = app.library.favorites().map { it.id }.toSet()
    }

    fun refreshHome() {
        viewModelScope.launch {
            _home.value = _home.value.copy(loading = true, error = null)
            val hideBroken = settings.value.hideBroken
            val country = Locale.getDefault().country
            runCatching {
                val popular = app.radio.topStations(hideBroken = hideBroken)
                val trending = app.radio.trending(hideBroken = hideBroken)
                val local = if (country.length == 2) app.radio.byCountry(country, hideBroken = hideBroken) else emptyList()
                val genres = app.radio.tags(24)
                HomeState(loading = false, popular = popular, trending = trending, local = local, genres = genres)
            }.onSuccess { _home.value = it }
                .onFailure { _home.value = HomeState(loading = false, error = it.message ?: "Could not load stations") }
        }
    }

    fun refreshBrowse() {
        viewModelScope.launch {
            _browse.value = _browse.value.copy(loading = true, error = null)
            runCatching {
                BrowseState(
                    loading = false,
                    genres = app.radio.tags(80),
                    countries = app.radio.countries(100),
                    languages = app.radio.languages(60),
                )
            }.onSuccess { _browse.value = it }
                .onFailure { _browse.value = BrowseState(loading = false, error = it.message ?: "Could not load browse lists") }
        }
    }

    fun updateQuery(query: String) {
        _discover.value = _discover.value.copy(query = query)
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(350)
            search(reset = true)
        }
    }

    fun updateDiscover(transform: (DiscoverState) -> DiscoverState) {
        _discover.value = transform(_discover.value)
        search(reset = true)
    }

    fun search(reset: Boolean) {
        viewModelScope.launch {
            if (reset) discoverOffset = 0
            val current = _discover.value
            _discover.value = current.copy(loading = true, error = null)
            val prefs = settings.value
            val maxBitrate = if (prefs.dataSaver) 96 else 0
            val minBitrate = maxOf(current.minBitrate, 0)
            runCatching {
                app.radio.search(
                    name = current.query,
                    countryCode = current.country,
                    language = current.language,
                    codec = current.codec,
                    bitrateMin = minBitrate,
                    bitrateMax = maxBitrate,
                    order = current.sort,
                    reverse = current.sort != "name",
                    offset = discoverOffset,
                    limit = 40,
                    hideBroken = prefs.hideBroken,
                    httpsOnly = prefs.httpsOnly,
                )
            }.onSuccess { page ->
                val merged = if (reset) page else current.results + page
                discoverOffset = merged.size
                _discover.value = _discover.value.copy(
                    loading = false,
                    results = merged.distinctBy { it.id },
                    canLoadMore = page.size >= 40,
                )
            }.onFailure {
                _discover.value = _discover.value.copy(loading = false, error = it.message ?: "Search failed")
            }
        }
    }

    suspend fun stationsFor(kind: String, value: String): List<Station> {
        val hideBroken = settings.value.hideBroken
        return when (kind) {
            "genre" -> app.radio.byTag(value, hideBroken = hideBroken)
            "country" -> app.radio.byCountry(value, hideBroken = hideBroken)
            "language" -> app.radio.byLanguage(value, hideBroken = hideBroken)
            else -> emptyList()
        }
    }

    fun play(station: Station, queue: List<Station>) {
        player.play(station, queue.ifEmpty { listOf(station) })
        refreshLibrary()
    }

    fun toggleFavorite(station: Station) {
        app.library.toggleFavorite(station)
        refreshLibrary()
    }

    fun surprise() {
        viewModelScope.launch {
            runCatching { app.radio.random(hideBroken = settings.value.hideBroken) }
                .onSuccess { stations ->
                    val pick = stations.randomOrNull()
                    if (pick == null) _message.value = "No station available right now"
                    else play(pick, stations)
                }
                .onFailure { _message.value = it.message ?: "Could not pick a station" }
        }
    }

    fun addCustom(name: String, url: String) {
        if (!StreamUrl.isPlayable(url)) {
            _message.value = "Use a stream URL that starts with http or https"
            return
        }
        val station = app.library.addCustom(name, url)
        refreshLibrary()
        play(station, app.library.custom())
    }

    fun removeCustom(id: String) {
        app.library.removeCustom(id)
        refreshLibrary()
    }

    fun clearHistory() {
        app.library.clearHistory()
        refreshLibrary()
    }

    fun exportFavorites(): String = app.library.exportFavorites()

    fun importFavorites(raw: String) {
        runCatching { app.library.importFavorites(raw) }
            .onSuccess {
                refreshLibrary()
                _message.value = "Imported $it favorites"
            }
            .onFailure { _message.value = "That favorites file could not be read" }
    }

    fun consumeMessage() {
        _message.value = null
    }

    fun showMessage(text: String) {
        _message.value = text
    }
}
