package com.lumen.radio.data

import android.content.Context
import org.json.JSONArray
import java.io.File

class LibraryStore(context: Context) {
    private val file = File(context.filesDir, "library.json")

    @Synchronized
    fun favorites(): List<Station> = read().favorites

    @Synchronized
    fun history(): List<Station> = read().history

    @Synchronized
    fun custom(): List<Station> = read().custom

    @Synchronized
    fun isFavorite(id: String): Boolean = read().favorites.any { it.id == id }

    @Synchronized
    fun toggleFavorite(station: Station): Boolean {
        val data = read()
        val exists = data.favorites.any { it.id == station.id }
        val next = if (exists) {
            data.favorites.filterNot { it.id == station.id }
        } else {
            listOf(station) + data.favorites
        }
        write(data.copy(favorites = next))
        return !exists
    }

    @Synchronized
    fun rememberPlayed(station: Station) {
        val data = read()
        val history = listOf(station) + data.history.filterNot { it.id == station.id }
        write(data.copy(history = history.take(40)))
    }

    @Synchronized
    fun clearHistory() {
        write(read().copy(history = emptyList()))
    }

    @Synchronized
    fun addCustom(name: String, url: String): Station {
        require(StreamUrl.isPlayable(url)) { "Enter an http or https stream URL" }
        val station = Station(
            id = "custom:${url.trim().hashCode()}",
            name = name.trim().ifBlank { "Custom station" },
            streamUrl = url.trim(),
            custom = true,
            tags = listOf("custom"),
        )
        val data = read()
        write(data.copy(custom = listOf(station) + data.custom.filterNot { it.id == station.id }))
        return station
    }

    @Synchronized
    fun removeCustom(id: String) {
        val data = read()
        write(
            data.copy(
                custom = data.custom.filterNot { it.id == id },
                favorites = data.favorites.filterNot { it.id == id },
            ),
        )
    }

    @Synchronized
    fun exportFavorites(): String {
        val array = JSONArray()
        favorites().forEach { array.put(it.toJson()) }
        return array.toString(2)
    }

    @Synchronized
    fun importFavorites(raw: String): Int {
        val array = JSONArray(raw)
        val imported = buildList {
            for (i in 0 until array.length()) {
                val station = Station.fromStored(array.getJSONObject(i))
                if (station.id.isNotBlank() && StreamUrl.isPlayable(station.streamUrl)) add(station)
            }
        }
        val data = read()
        val merged = (imported + data.favorites).distinctBy { it.id }
        write(data.copy(favorites = merged))
        return imported.size
    }

    private fun read(): LibraryData {
        if (!file.exists()) return LibraryData()
        return runCatching {
            val root = org.json.JSONObject(file.readText())
            LibraryData(
                favorites = stations(root.optJSONArray("favorites")),
                history = stations(root.optJSONArray("history")),
                custom = stations(root.optJSONArray("custom")),
            )
        }.getOrDefault(LibraryData())
    }

    private fun write(data: LibraryData) {
        val root = org.json.JSONObject()
            .put("favorites", array(data.favorites))
            .put("history", array(data.history))
            .put("custom", array(data.custom))
        runCatching { file.writeText(root.toString()) }
    }

    private fun stations(array: JSONArray?): List<Station> {
        if (array == null) return emptyList()
        return buildList {
            for (i in 0 until array.length()) add(Station.fromStored(array.getJSONObject(i)))
        }
    }

    private fun array(stations: List<Station>): JSONArray {
        val array = JSONArray()
        stations.forEach { array.put(it.toJson()) }
        return array
    }

    private data class LibraryData(
        val favorites: List<Station> = emptyList(),
        val history: List<Station> = emptyList(),
        val custom: List<Station> = emptyList(),
    )
}
