package com.lumen.radio.data

import org.json.JSONArray
import org.json.JSONObject

data class Station(
    val id: String,
    val name: String,
    val streamUrl: String,
    val homepage: String = "",
    val favicon: String = "",
    val tags: List<String> = emptyList(),
    val country: String = "",
    val countryCode: String = "",
    val language: String = "",
    val codec: String = "",
    val bitrate: Int = 0,
    val votes: Int = 0,
    val clicks: Int = 0,
    val hls: Boolean = false,
    val custom: Boolean = false,
) {
    val subtitle: String
        get() = listOfNotNull(
            country.takeIf { it.isNotBlank() },
            language.takeIf { it.isNotBlank() },
            bitrate.takeIf { it > 0 }?.let { "$it kbps" },
            codec.takeIf { it.isNotBlank() }?.uppercase(),
        ).joinToString(" · ")

    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("name", name)
        put("streamUrl", streamUrl)
        put("homepage", homepage)
        put("favicon", favicon)
        put("tags", JSONArray(tags))
        put("country", country)
        put("countryCode", countryCode)
        put("language", language)
        put("codec", codec)
        put("bitrate", bitrate)
        put("votes", votes)
        put("clicks", clicks)
        put("hls", hls)
        put("custom", custom)
    }

    companion object {
        fun fromApi(json: JSONObject): Station? {
            val id = json.optString("stationuuid").trim()
            val name = json.optString("name").trim().ifBlank { "Untitled station" }
            val resolved = json.optString("url_resolved").trim()
            val raw = json.optString("url").trim()
            val stream = when {
                StreamUrl.isPlayable(resolved) -> resolved
                StreamUrl.isPlayable(raw) -> raw
                else -> return null
            }
            if (id.isBlank()) return null
            return Station(
                id = id,
                name = name,
                streamUrl = stream,
                homepage = json.text("homepage"),
                favicon = json.text("favicon").takeIf { StreamUrl.isPlayable(it) }.orEmpty(),
                tags = json.text("tags")
                    .split(',')
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .take(8),
                country = json.text("country"),
                countryCode = json.text("countrycode"),
                language = json.text("language"),
                codec = json.text("codec"),
                bitrate = json.optInt("bitrate"),
                votes = json.optInt("votes"),
                clicks = json.optInt("clickcount"),
                hls = json.optInt("hls") == 1,
            )
        }

        fun fromStored(json: JSONObject): Station {
            val tags = json.optJSONArray("tags")
            return Station(
                id = json.optString("id"),
                name = json.optString("name"),
                streamUrl = json.optString("streamUrl"),
                homepage = json.optString("homepage"),
                favicon = json.optString("favicon"),
                tags = buildList {
                    if (tags != null) {
                        for (i in 0 until tags.length()) add(tags.optString(i))
                    }
                },
                country = json.optString("country"),
                countryCode = json.optString("countryCode"),
                language = json.optString("language"),
                codec = json.optString("codec"),
                bitrate = json.optInt("bitrate"),
                votes = json.optInt("votes"),
                clicks = json.optInt("clicks"),
                hls = json.optBoolean("hls"),
                custom = json.optBoolean("custom"),
            )
        }
    }
}

data class NamedCount(
    val name: String,
    val count: Int,
    val code: String = "",
)

object StreamUrl {
    fun isPlayable(url: String): Boolean {
        val value = url.trim()
        if (value.length < 8) return false
        val lower = value.lowercase()
        return lower.startsWith("https://") || lower.startsWith("http://")
    }
}

private fun JSONObject.text(key: String): String {
    if (isNull(key)) return ""
    val value = optString(key).trim()
    return if (value.equals("null", ignoreCase = true)) "" else value
}
