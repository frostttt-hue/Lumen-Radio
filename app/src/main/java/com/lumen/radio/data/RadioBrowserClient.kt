package com.lumen.radio.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

class RadioBrowserClient(
    private val mirrors: List<String> = listOf(
        "https://de1.api.radio-browser.info",
        "https://at1.api.radio-browser.info",
        "https://nl1.api.radio-browser.info",
        "https://fi1.api.radio-browser.info",
    ),
) {
    suspend fun topStations(limit: Int = 40, hideBroken: Boolean = true): List<Station> =
        stations("/json/stations/topclick/$limit", hideBroken)

    suspend fun trending(limit: Int = 30, hideBroken: Boolean = true): List<Station> =
        search(order = "clicktrend", reverse = true, limit = limit, hideBroken = hideBroken)

    suspend fun random(limit: Int = 20, hideBroken: Boolean = true): List<Station> =
        search(order = "random", limit = limit, hideBroken = hideBroken)

    suspend fun byCountry(code: String, limit: Int = 40, hideBroken: Boolean = true): List<Station> =
        search(countryCode = code, order = "clickcount", reverse = true, limit = limit, hideBroken = hideBroken)

    suspend fun byTag(tag: String, limit: Int = 40, hideBroken: Boolean = true): List<Station> =
        search(tag = tag, tagExact = true, order = "clickcount", reverse = true, limit = limit, hideBroken = hideBroken)

    suspend fun byLanguage(language: String, limit: Int = 40, hideBroken: Boolean = true): List<Station> =
        search(language = language, order = "clickcount", reverse = true, limit = limit, hideBroken = hideBroken)

    suspend fun search(
        name: String = "",
        tag: String = "",
        tagExact: Boolean = false,
        country: String = "",
        countryCode: String = "",
        language: String = "",
        codec: String = "",
        bitrateMin: Int = 0,
        bitrateMax: Int = 0,
        order: String = "clickcount",
        reverse: Boolean = true,
        offset: Int = 0,
        limit: Int = 40,
        hideBroken: Boolean = true,
        httpsOnly: Boolean = false,
    ): List<Station> {
        val params = linkedMapOf(
            "order" to order,
            "reverse" to reverse.toString(),
            "offset" to offset.toString(),
            "limit" to limit.toString(),
            "hidebroken" to hideBroken.toString(),
        )
        if (name.isNotBlank()) params["name"] = name.trim()
        if (tag.isNotBlank()) {
            params["tag"] = tag.trim()
            params["tagExact"] = tagExact.toString()
        }
        if (country.isNotBlank()) params["country"] = country.trim()
        if (countryCode.isNotBlank()) params["countrycode"] = countryCode.trim()
        if (language.isNotBlank()) params["language"] = language.trim()
        if (codec.isNotBlank()) params["codec"] = codec.trim()
        if (bitrateMin > 0) params["bitrateMin"] = bitrateMin.toString()
        if (bitrateMax > 0) params["bitrateMax"] = bitrateMax.toString()
        if (httpsOnly) params["is_https"] = "true"
        return stations("/json/stations/search?${encode(params)}", hideBroken = false)
    }

    suspend fun tags(limit: Int = 60): List<NamedCount> =
        named("/json/tags?order=stationcount&reverse=true&hidebroken=true&limit=$limit")

    suspend fun countries(limit: Int = 80): List<NamedCount> =
        named("/json/countries?order=stationcount&reverse=true&hidebroken=true&limit=$limit", codeKey = "iso_3166_1")

    suspend fun languages(limit: Int = 60): List<NamedCount> =
        named("/json/languages?order=stationcount&reverse=true&hidebroken=true&limit=$limit")

    suspend fun countClick(stationId: String) {
        if (stationId.startsWith("custom:")) return
        runCatching { get("/json/url/$stationId") }
    }

    private suspend fun stations(path: String, hideBroken: Boolean): List<Station> {
        val body = get(path)
        val array = JSONArray(body)
        return buildList {
            for (i in 0 until array.length()) {
                val station = Station.fromApi(array.getJSONObject(i)) ?: continue
                if (hideBroken && array.getJSONObject(i).optInt("lastcheckok", 1) == 0) continue
                if (none { it.id == station.id }) add(station)
            }
        }
    }

    private suspend fun named(path: String, codeKey: String = ""): List<NamedCount> {
        val array = JSONArray(get(path))
        return buildList {
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val name = obj.optString("name").trim()
                if (name.isBlank()) continue
                add(
                    NamedCount(
                        name = name,
                        count = obj.optInt("stationcount"),
                        code = if (codeKey.isBlank()) "" else obj.optString(codeKey),
                    ),
                )
            }
        }
    }

    private suspend fun get(path: String): String = withContext(Dispatchers.IO) {
        var lastError: Exception? = null
        for (mirror in mirrors) {
            try {
                return@withContext request("$mirror$path")
            } catch (error: Exception) {
                lastError = error
            }
        }
        throw lastError ?: IllegalStateException("Radio directory is unavailable")
    }

    private fun request(url: String): String {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 12_000
            readTimeout = 15_000
            requestMethod = "GET"
            setRequestProperty("User-Agent", "LumenRadio/1.0")
            setRequestProperty("Accept", "application/json")
        }
        try {
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                throw IllegalStateException("Directory returned $code")
            }
            return body
        } finally {
            connection.disconnect()
        }
    }

    private fun encode(params: Map<String, String>): String =
        params.entries.joinToString("&") { (key, value) ->
            "${URLEncoder.encode(key, StandardCharsets.UTF_8.name())}=${URLEncoder.encode(value, StandardCharsets.UTF_8.name())}"
        }
}
